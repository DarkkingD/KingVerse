package dev.kingverse.data.download

import dev.kingverse.domain.download.ComputeRetryDelayUseCase
import dev.kingverse.domain.download.DownloadError
import dev.kingverse.domain.download.DownloadStatus
import dev.kingverse.domain.download.DownloadTask
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/**
 * Exécute la file de téléchargement (05_Downloads.md §3-4). Implémentation Phase 1 en
 * coroutines pures : la persistance/résilience via `WorkManager` (Android) et
 * l'isolation par processus (Desktop) sont des renforcements prévus en Phase 3/4
 * (13_Roadmap.md §5-6), documentés comme tels plutôt qu'improvisés ici.
 *
 * Parallélisme par défaut = 2 chapitres simultanés (§3), retry par page avec backoff
 * exponentiel (§4.3, via [retryPolicy]), reprise au niveau de la page — pas du chapitre
 * entier (§5) : les pages déjà comptabilisées dans `downloadedPages` ne sont jamais
 * re-téléchargées lors d'une reprise après échec.
 */
class DownloadWorker(
    private val localDataSource: DownloadLocalDataSource,
    private val pageSource: DownloadPageSource,
    private val retryPolicy: ComputeRetryDelayUseCase,
    private val scope: CoroutineScope,
    maxConcurrentDownloads: Int = DEFAULT_MAX_CONCURRENT,
) {
    private val semaphore = Semaphore(maxConcurrentDownloads)
    private val activeJobs = mutableMapOf<String, Job>()

    /** Démarre (ou reprend) le téléchargement d'une tâche. Idempotent si déjà en cours. */
    fun start(task: DownloadTask) {
        if (activeJobs.containsKey(task.id)) return

        activeJobs[task.id] = scope.launch {
            semaphore.withPermit {
                runTask(task)
            }
            activeJobs.remove(task.id)
        }
    }

    fun pause(taskId: String) {
        activeJobs.remove(taskId)?.cancel()
        localDataSource.updateStatus(taskId, DownloadStatus.PAUSED, error = null)
    }

    fun cancel(taskId: String) {
        activeJobs.remove(taskId)?.cancel()
        // Nettoyage des fichiers partiels (§5) : délégué à une future implémentation
        // StorageManager (05_Downloads.md §7), hors périmètre du worker Phase 1.
        localDataSource.delete(taskId)
    }

    private suspend fun runTask(task: DownloadTask) {
        localDataSource.updateStatus(task.id, DownloadStatus.RUNNING, error = null)

        var downloaded = task.downloadedPages
        for (pageIndex in task.downloadedPages until task.totalPages) {
            val success = downloadPageWithRetry(task, pageIndex)
            if (!success) {
                localDataSource.updateStatus(task.id, DownloadStatus.FAILED, DownloadError.Network)
                return
            }
            downloaded += 1
            localDataSource.updateProgress(task.id, downloaded)
        }

        localDataSource.updateStatus(task.id, DownloadStatus.COMPLETED, error = null)
    }

    private suspend fun downloadPageWithRetry(task: DownloadTask, pageIndex: Int): Boolean {
        var attempt = 1
        while (retryPolicy.hasAttemptsRemaining(attempt)) {
            val ok = pageSource.downloadPage(task.sourceId, task.chapterId, pageIndex)
            if (ok) return true

            val delayMs = retryPolicy(attempt) ?: return false
            delay(delayMs)
            attempt += 1
        }
        return false
    }

    private companion object {
        const val DEFAULT_MAX_CONCURRENT = 2 // "parallélisme configurable, défaut = 2 chapitres simultanés", §3
    }
}
