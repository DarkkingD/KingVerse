package dev.kingverse.android

import android.app.Application
import android.util.Log

/**
 * Application Android — point d'entrée normal de l'initialisation Koin
 * (02_Architecture.md §5). La logique elle-même vit dans [ensureKoinStarted]
 * (`KoinBootstrap.kt`), partagée avec [MainActivity] comme filet de sécurité —
 * voir le KDoc de cette fonction pour le contexte du crash que ce partage évite.
 */
class KingVerseApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        try {
            ensureKoinStarted(this)
        } catch (t: Throwable) {
            Log.e(TAG, "Échec de l'initialisation de l'application (Koin/base de données)", t)
            throw t
        }
    }

    private companion object {
        const val TAG = "KingVerseApplication"
    }
}
