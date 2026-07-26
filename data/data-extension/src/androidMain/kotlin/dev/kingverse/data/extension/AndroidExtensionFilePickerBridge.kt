package dev.kingverse.data.extension

import android.net.Uri
import kotlinx.coroutines.CompletableDeferred

/**
 * Pont entre l'API suspend [AndroidManualExtensionLoader.installFromFile] et
 * l'`ActivityResultLauncher` Android, qui ne peut être enregistré que depuis une
 * `ComponentActivity` (`MainActivity.kt`, `app-android`) — même pattern que
 * `dev.kingverse.data.reader.AndroidFilePickerBridge` (import de fichiers CBZ/CBR/PDF),
 * dupliqué ici plutôt que partagé pour ne pas faire dépendre `data-extension` de
 * `data-reader` pour un simple pont d'un écran vers l'autre.
 *
 * Storage Access Framework (`ACTION_OPEN_DOCUMENT`) exclusivement : aucune permission
 * `READ_EXTERNAL_STORAGE` requise.
 */
object AndroidExtensionFilePickerBridge {
    /** Renseigné par `MainActivity.onCreate()` via `registerForActivityResult`. */
    var launcher: ((Array<String>) -> Unit)? = null

    private var pending: CompletableDeferred<Uri?>? = null

    /** Appelé par le callback de l'`ActivityResultLauncher` dans `MainActivity`. */
    fun onResult(uri: Uri?) {
        pending?.complete(uri)
        pending = null
    }

    suspend fun pickFile(): Uri? {
        val launch = launcher
            ?: return null // Activité pas encore prête (ne devrait pas arriver après onCreate).
        val deferred = CompletableDeferred<Uri?>()
        pending = deferred
        launch(SUPPORTED_EXTENSION_MIME_TYPES)
        return deferred.await()
    }

    // Les gestionnaires de fichiers rapportent .jar de façon incohérente (parfois
    // application/java-archive, souvent application/octet-stream générique) — les deux
    // sont acceptés plutôt que de risquer de masquer le fichier de la liste.
    private val SUPPORTED_EXTENSION_MIME_TYPES = arrayOf("application/java-archive", "application/octet-stream")
}
