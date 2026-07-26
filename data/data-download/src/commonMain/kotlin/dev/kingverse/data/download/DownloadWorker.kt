package dev.kingverse.data.download

import dev.kingverse.domain.download.ComputeRetryDelayUseCase
import dev.kingverse.domain.download.DownloadError
import dev.kingverse.domain.download.DownloadStatus
import dev.kingverse.domain.download.DownloadTask
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.util.concurrent.ConcurrentHashMap

/**
 * Exécute la file de téléchargement (05_Downloads.md §3-4). Parallélisme par défaut = 2
 * chapitres simultanés (§3), retry par page avec backoff exponentiel (§4.3, via
 * [retryPolicy]), reprise au niveau de la page — pas du chapitre entier (§5) : les pages
 * déjà comptabilisées dans `downloadedPages` ne sont jamais re-téléchargées lors d'une
 * reprise après échec.
 *
 * [activeJobs] est un [ConcurrentHashMap] (pas une simple `MutableMap`) car ce worker est
 * désormais sollicité depuis deux threads potentiellement différents : le `scope` de
 * l'UI (via [start], fire-and-forget) et le dispatcher de `ChapterDownloadWorker`
 * (Android/WorkManager, via [runToCompletion], qui attend le résultat) — `computeIfAbsent`
 * garantit qu'une même tâche n'est jamais exécutée deux fois en parallèle quel que soit
 * l'ordre d'arrivée des deux déclencheurs.
 */
class DownloadWorker(
    private val localDataSource: DownloadLocalDataSource,
    private val pageSource: DownloadPageSource,
    private val retryPolicy: ComputeRetryDelayUseCase,
    private val scope: CoroutineScope,
    maxConcurrentDownloads: Int = DEFAULT_MAX_CONCURRENT,
) {
    private val semaphore = Semaphore(maxConcurrentDownloads)
    private val activeJobs = ConcurrentHashMap<String, Deferred<Boolean>>()

    /** Démarre (ou reprend) le téléchargement d'une tâche. Idempotent si déjà en cours. */
    fun start(task: DownloadTask) {
        ensureStarted(task)
    }

    /**
     * Exécute la tâche jusqu'à complétion (ou échec définitif) et attend le résultat —
     * utilisé par `ChapterDownloadWorker` (WorkManager), qui a besoin d'un résultat
     * synchrone pour informer le système du succès/échec. Si la tâche tourne déjà en
     * mémoire (app au premier plan, démarrée via [start]), rejoint simplement ce même
     * job plutôt que de retélécharger les mêmes pages en double.
     */
    suspend fun runToCompletion(task: DownloadTask): Boolean = ensureStarted(task).await()

    private fun ensureStarted(task: DownloadTask): Deferred<Boolean> =
        activeJobs.computeIfAbsent(task.id) {
            scope.async {
                try {
                    semaphore.withPermit { runTask(task) }
                } finally {
                    activeJobs.remove(task.id)
                }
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

    private suspend fun runTask(task: DownloadTask): Boolean {
        localDataSource.updateStatus(task.id, DownloadStatus.RUNNING, error = null)

        var downloaded = task.downloadedPages
        for (pageIndex in task.downloadedPages until task.totalPages) {
            val success = downloadPageWithRetry(task, pageIndex)
            if (!success) {
                localDataSource.updateStatus(task.id, DownloadStatus.FAILED, DownloadError.Network)
                return false
            }
            downloaded += 1
            localDataSource.updateProgress(task.id, downloaded)
        }

        localDataSource.updateStatus(task.id, DownloadStatus.COMPLETED, error = null)
        return true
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
