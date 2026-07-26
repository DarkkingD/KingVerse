package dev.kingverse.data.extension

import dalvik.system.DexClassLoader
import dev.kingverse.core.common.KvError
import dev.kingverse.core.common.KvResult
import dev.kingverse.core.common.map
import dev.kingverse.core.database.AndroidContextHolder
import dev.kingverse.domain.extension.Extension
import dev.kingverse.extensionsdk.ContentSource
import dev.kingverse.extensionsdk.ExtensionManifest
import dev.kingverse.extensionsdk.Permission
import dev.kingverse.extensionsdk.SourceHttpClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Properties
import java.util.jar.JarFile

/**
 * Charge une extension Android depuis un `.jar` choisi manuellement (développement/test
 * local, 06_Extensions.md §6/§8). Contrairement à Desktop, ART n'exécute jamais de
 * bytecode `.class` JVM classique : le jar doit contenir `classes.dex` (voir la tâche
 * Gradle `dexJar` de `templates/extension-template`, qui invoque `d8` du SDK Android)
 * plutôt que des `.class` bruts — le [DexClassLoader] utilisé ici l'exige.
 *
 * Le manifeste (`META-INF/kingverse-extension.properties`) reste un fichier zip standard
 * à l'intérieur du jar, lisible directement via [JarFile] même si le reste du contenu
 * est du DEX (un `.jar`/`.apk` est toujours un conteneur zip valide, quel que soit le
 * format des classes qu'il transporte).
 *
 * Le fichier choisi via Storage Access Framework est copié une fois vers le stockage
 * interne de l'app (`filesDir/extensions/`, PAS le cache — doit survivre aux
 * redémarrages) : son chemin est ensuite persisté par
 * [dev.kingverse.domain.extension.ExtensionCatalogRepository] pour permettre
 * [loadFromPath] de recharger l'extension à chaque démarrage.
 */
class AndroidManualExtensionLoader(private val extensionLoader: ExtensionLoader) : ManualExtensionLoader {

    override suspend fun installFromFile(): KvResult<ManualExtensionInstall> = withContext(Dispatchers.IO) {
        try {
            val uri = AndroidExtensionFilePickerBridge.pickFile()
                ?: return@withContext KvResult.Failure(KvError.Unknown(message = "Sélection annulée par l'utilisateur"))

            val context = AndroidContextHolder.applicationContext
            val displayName = queryDisplayName(uri) ?: uri.lastPathSegment ?: "extension.jar"
            val extensionsDir = File(context.filesDir, "extensions").apply { mkdirs() }
            val destination = File(extensionsDir, "${System.currentTimeMillis()}_$displayName")
            context.contentResolver.openInputStream(uri)?.use { input ->
                destination.outputStream().use { output -> input.copyTo(output) }
            } ?: return@withContext KvResult.Failure(KvError.Unknown(message = "Impossible de lire le fichier sélectionné"))

            loadFromFile(destination).map { extension -> ManualExtensionInstall(extension, destination.absolutePath) }
        } catch (t: Throwable) {
            KvResult.Failure(
                KvError.ExtensionError(message = "Échec du chargement de l'extension : ${t.message}", extensionId = "unknown", cause = t),
            )
        }
    }

    override suspend fun loadFromPath(path: String): KvResult<Extension> = withContext(Dispatchers.IO) {
        try {
            loadFromFile(File(path))
        } catch (t: Throwable) {
            KvResult.Failure(
                KvError.ExtensionError(message = "Rechargement de l'extension échoué : ${t.message}", extensionId = "unknown", cause = t),
            )
        }
    }

    private fun loadFromFile(file: File): KvResult<Extension> {
        if (!file.exists()) {
            return KvResult.Failure(KvError.ParsingError(message = "Fichier introuvable : ${file.absolutePath}"))
        }
        val (manifest, contentSourceFactory) = readManifestAndFactory(file)
            ?: return KvResult.Failure(
                KvError.ParsingError(
                    message = "Jar invalide : META-INF/kingverse-extension.properties manquant ou incomplet " +
                        "(id/name/apiVersion/contentSourceClass requis), ou classes.dex absent (voir la tâche " +
                        "Gradle dexJar du template).",
                ),
            )
        return KvResult.Success(extensionLoader.loadFromCatalog(manifest, contentSourceFactory))
    }

    private fun queryDisplayName(uri: android.net.Uri): String? {
        val context = AndroidContextHolder.applicationContext
        val projection = arrayOf(android.provider.OpenableColumns.DISPLAY_NAME)
        return context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
            val index = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
            if (index >= 0 && cursor.moveToFirst()) cursor.getString(index) else null
        }
    }

    private fun readManifestAndFactory(file: File): Pair<ExtensionManifest, (SourceHttpClient) -> ContentSource>? {
        JarFile(file).use { jar ->
            val entry = jar.getEntry("META-INF/kingverse-extension.properties") ?: return null
            val props = Properties().apply { jar.getInputStream(entry).use { load(it) } }

            val id = props.getProperty("id") ?: return null
            val name = props.getProperty("name") ?: return null
            val apiVersion = props.getProperty("apiVersion")?.toIntOrNull() ?: return null
            val className = props.getProperty("contentSourceClass") ?: return null
            val version = props.getProperty("version") ?: "1.0.0"
            val permissions = props.getProperty("permissions", "")
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .mapNotNull { runCatching { Permission.valueOf(it) }.getOrNull() }
                .toSet()

            val context = AndroidContextHolder.applicationContext
            // optimizedDirectory : ignoré par ART depuis Android N+ (l'OS gère son propre
            // cache d'optimisation) mais toujours requis par la signature du constructeur —
            // le cache de code de l'app convient, jamais réutilisé pour autre chose.
            val classLoader = DexClassLoader(
                file.absolutePath,
                context.codeCacheDir.absolutePath,
                null,
                ContentSource::class.java.classLoader,
            )
            val clazz = Class.forName(className, true, classLoader)
            val constructor = clazz.getConstructor(SourceHttpClient::class.java)

            val manifest = ExtensionManifest(
                id = id,
                name = name,
                version = version,
                apiVersion = apiVersion,
                permissions = permissions,
            )
            val factory: (SourceHttpClient) -> ContentSource = { httpClient ->
                constructor.newInstance(httpClient) as ContentSource
            }
            return manifest to factory
        }
    }
}
