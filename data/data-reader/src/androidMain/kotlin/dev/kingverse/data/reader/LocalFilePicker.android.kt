package dev.kingverse.data.reader

import dev.kingverse.core.database.AndroidContextHolder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Sélecteur de fichier Android via Storage Access Framework (voir [AndroidFilePickerBridge]
 * pour le pont avec l'`ActivityResultLauncher`).
 *
 * Une `content://` Uri SAF n'est pas un chemin de fichier exploitable par
 * `java.util.zip.ZipFile`/`junrar` (accès séquentiel par flux, pas d'accès aléatoire) :
 * le contenu est donc copié une fois vers le cache applicatif, puis toutes les lectures
 * suivantes (pages individuelles) se font directement sur ce fichier local, comme sur
 * Desktop — voir le KDoc de [LocalFilePicker] dans `commonMain`.
 */
actual class LocalFilePicker {
    actual suspend fun pickFile(): PickedFile? {
        val uri = AndroidFilePickerBridge.pickFile(SUPPORTED_LOCAL_FILE_MIME_TYPES) ?: return null
        val context = AndroidContextHolder.applicationContext

        return withContext(Dispatchers.IO) {
            val displayName = queryDisplayName(uri) ?: uri.lastPathSegment ?: "fichier"
            val importDir = File(context.cacheDir, "local-imports").apply { mkdirs() }
            val destination = File(importDir, "${System.currentTimeMillis()}_$displayName")
            context.contentResolver.openInputStream(uri)?.use { input ->
                destination.outputStream().use { output -> input.copyTo(output) }
            } ?: return@withContext null
            PickedFile(path = destination.absolutePath, displayName = displayName)
        }
    }

    private fun queryDisplayName(uri: android.net.Uri): String? {
        val context = AndroidContextHolder.applicationContext
        val projection = arrayOf(android.provider.OpenableColumns.DISPLAY_NAME)
        return context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
            val index = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
            if (index >= 0 && cursor.moveToFirst()) cursor.getString(index) else null
        }
    }
}
