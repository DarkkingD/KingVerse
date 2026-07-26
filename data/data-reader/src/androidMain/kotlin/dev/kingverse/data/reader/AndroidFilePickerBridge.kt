package dev.kingverse.data.reader

import android.net.Uri
import kotlinx.coroutines.CompletableDeferred

/**
 * Pont entre l'API suspend [LocalFilePicker.pickFile] (appelée depuis n'importe quel
 * ViewModel/UseCase) et l'`ActivityResultLauncher` Android, qui ne peut être enregistré
 * que depuis une `ComponentActivity` (`MainActivity.kt`, `app-android`) — même contrainte
 * de plateforme que [dev.kingverse.core.database.AndroidContextHolder] pour le `Context`.
 *
 * Utilise Storage Access Framework (`ACTION_OPEN_DOCUMENT`) exclusivement : aucune
 * permission `READ_EXTERNAL_STORAGE`/`MANAGE_EXTERNAL_STORAGE` n'est requise, l'utilisateur
 * choisit explicitement un fichier via le sélecteur système (09_Security.md — principe de
 * moindre privilège).
 */
object AndroidFilePickerBridge {
    /** Renseigné par `MainActivity.onCreate()` via `registerForActivityResult`. */
    var launcher: ((Array<String>) -> Unit)? = null

    private var pending: CompletableDeferred<Uri?>? = null

    /** Appelé par le callback de l'`ActivityResultLauncher` dans `MainActivity`. */
    fun onResult(uri: Uri?) {
        pending?.complete(uri)
        pending = null
    }

    suspend fun pickFile(mimeTypes: Array<String>): Uri? {
        val launch = launcher
            ?: return null // Activité pas encore prête (ne devrait pas arriver après onCreate).
        val deferred = CompletableDeferred<Uri?>()
        pending = deferred
        launch(mimeTypes)
        return deferred.await()
    }
}
