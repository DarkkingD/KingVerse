package dev.kingverse.data.extension

import dev.kingverse.core.common.KvError
import dev.kingverse.core.common.KvResult
import dev.kingverse.core.common.map
import dev.kingverse.domain.extension.Extension
import dev.kingverse.extensionsdk.ContentSource
import dev.kingverse.extensionsdk.ExtensionManifest
import dev.kingverse.extensionsdk.Permission
import dev.kingverse.extensionsdk.SourceHttpClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URLClassLoader
import java.util.Properties
import java.util.jar.JarFile
import javax.swing.JFileChooser
import javax.swing.SwingUtilities
import javax.swing.filechooser.FileNameExtensionFilter

/**
 * Charge une extension Desktop depuis un `.jar` choisi manuellement (développement/test
 * local, 06_Extensions.md §6/§8). Le jar doit contenir :
 * - une classe implémentant [ContentSource], avec un constructeur public prenant un seul
 *   argument [SourceHttpClient] (même convention que [ReferenceContentSource]) ;
 * - un fichier `META-INF/kingverse-extension.properties` déclarant son manifeste :
 *   ```
 *   id=ma-source
 *   name=Ma Source
 *   version=1.0.0
 *   apiVersion=3
 *   permissions=NETWORK,STORAGE_CACHE_ONLY
 *   contentSourceClass=com.example.MaSource
 *   ```
 *
 * Aucune vérification de signature ici (voir le KDoc de
 * [dev.kingverse.domain.extension.ExtensionCatalogRepository.installFromFile]) — le
 * chargement en sandbox lui-même (permission gating, rate limiting, enregistrement)
 * reste identique à toute autre extension via [ExtensionLoader.loadFromCatalog].
 */
class DesktopManualExtensionLoader(private val extensionLoader: ExtensionLoader) : ManualExtensionLoader {

    override suspend fun installFromFile(): KvResult<ManualExtensionInstall> = withContext(Dispatchers.IO) {
        try {
            val file = pickJarFile()
                ?: return@withContext KvResult.Failure(KvError.Unknown(message = "Sélection annulée par l'utilisateur"))

            loadFromFile(file).map { extension -> ManualExtensionInstall(extension, file.absolutePath) }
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
                        "(id/name/apiVersion/contentSourceClass requis).",
                ),
            )
        return KvResult.Success(extensionLoader.loadFromCatalog(manifest, contentSourceFactory))
    }

    private fun pickJarFile(): File? {
        var result: File? = null
        // Même pattern que LocalFilePicker.desktop.kt : JFileChooser doit s'exécuter sur
        // l'Event Dispatch Thread Swing.
        SwingUtilities.invokeAndWait {
            val chooser = JFileChooser().apply {
                dialogTitle = "Installer une extension (.jar)"
                fileFilter = FileNameExtensionFilter("Extension KingVerse (*.jar)", "jar")
            }
            if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
                result = chooser.selectedFile
            }
        }
        return result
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

            // Classloader dédié au jar sélectionné, avec le classloader hôte comme parent
            // (donne accès à extension-sdk sans le dupliquer) — jamais mis en cache ni
            // réutilisé entre deux installations, une nouvelle sélection de fichier
            // recharge toujours une classe fraîche.
            val classLoader = URLClassLoader(arrayOf(file.toURI().toURL()), ContentSource::class.java.classLoader)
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
