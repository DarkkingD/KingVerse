package dev.kingverse.data.download

import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import dev.kingverse.core.database.AndroidContextHolder

/**
 * Planifie l'exécution durable d'un téléchargement via WorkManager — survit à la mise en
 * arrière-plan/fermeture de l'app, contrairement au [DownloadWorker] en coroutines seul.
 *
 * `enqueueUniqueWork` avec [ExistingWorkPolicy.KEEP] : si un travail pour cette tâche est
 * déjà planifié (ex. double-clic sur "reprendre"), il n'est jamais dupliqué — la
 * déduplication d'exécution elle-même reste de toute façon garantie par
 * [DownloadWorker.runToCompletion] (voir son KDoc).
 *
 * Réutilise [AndroidContextHolder] (déjà renseigné par `KingVerseApplication.onCreate`,
 * `core-database`) plutôt que d'exiger une injection de `Context` dédiée — même pattern
 * que `DatabaseDriverFactory.android.kt`.
 */
class WorkManagerDownloadScheduler : BackgroundDownloadScheduler {

    override fun schedule(taskId: String) {
        val request = OneTimeWorkRequestBuilder<ChapterDownloadWorker>()
            .setInputData(workDataOf(ChapterDownloadWorker.KEY_TASK_ID to taskId))
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()

        WorkManager.getInstance(AndroidContextHolder.applicationContext)
            .enqueueUniqueWork(uniqueWorkName(taskId), ExistingWorkPolicy.KEEP, request)
    }

    override fun cancel(taskId: String) {
        WorkManager.getInstance(AndroidContextHolder.applicationContext).cancelUniqueWork(uniqueWorkName(taskId))
    }

    private fun uniqueWorkName(taskId: String) = "download-$taskId"
}
