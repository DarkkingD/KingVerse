package dev.kingverse.data.download

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import org.koin.mp.KoinPlatformTools

/**
 * Exécute un téléchargement de chapitre déclenché par WorkManager — survit à la mise en
 * arrière-plan/fermeture de l'app, contrairement à l'exécution en mémoire seule de
 * [DownloadWorker.start].
 *
 * Résout ses dépendances via le conteneur Koin global (`KoinPlatformTools`, même pattern
 * que `koinGet<T>()` dans `MainActivity.kt`) plutôt qu'une `WorkerFactory` dédiée :
 * WorkManager instancie les `Worker` par réflexion avec un constructeur fixe
 * `(Context, WorkerParameters)`, incompatible avec une injection de constructeur
 * classique — la factory par défaut de WorkManager suffit donc, aucune configuration
 * supplémentaire (`Configuration.Provider`) n'est nécessaire côté `Application`.
 */
class ChapterDownloadWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val taskId = inputData.getString(KEY_TASK_ID) ?: return Result.failure()
        val koin = KoinPlatformTools.defaultContext().get()
        val localDataSource = koin.get<DownloadLocalDataSource>()
        val downloadWorker = koin.get<DownloadWorker>()

        val task = localDataSource.selectAll().firstOrNull { it.id == taskId } ?: return Result.failure()

        return try {
            if (downloadWorker.runToCompletion(task)) Result.success() else Result.retry()
        } catch (t: Throwable) {
            Result.retry()
        }
    }

    companion object {
        const val KEY_TASK_ID = "task_id"
    }
}
