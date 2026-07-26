package dev.kingverse.data.download

import dev.kingverse.core.common.KvError
import dev.kingverse.core.common.KvResult
import dev.kingverse.domain.download.DownloadRepository
import dev.kingverse.domain.download.DownloadStatus
import dev.kingverse.domain.download.DownloadTask
import dev.kingverse.domain.download.RecoverOrphanedTasksUseCase
import kotlinx.coroutines.flow.Flow

/**
 * Implémentation Phase 1 du contrat [DownloadRepository] (02_Architecture.md §4).
 * Toute mutation persiste immédiatement en base avant de piloter le [DownloadWorker]
 * (05_Downloads.md §4.1 : résilience crash dès la mise en file).
 */
class DownloadRepositoryImpl(
    private val localDataSource: DownloadLocalDataSource,
    private val worker: DownloadWorker,
    private val recoverOrphanedTasks: RecoverOrphanedTasksUseCase,
    private val backgroundDownloadScheduler: BackgroundDownloadScheduler,
) : DownloadRepository {

    override fun observeQueue(): Flow<List<DownloadTask>> = localDataSource.observeQueue()

    override suspend fun enqueue(
        chapterId: String,
        mangaId: String,
        sourceId: String,
        totalPages: Int,
    ): KvResult<Unit> =
        try {
            val task = DownloadTask(
                id = "$chapterId-${System.currentTimeMillis()}",
                chapterId = chapterId,
                mangaId = mangaId,
                sourceId = sourceId,
                status = DownloadStatus.QUEUED,
                priority = 0,
                totalPages = totalPages,
                downloadedPages = 0,
                createdAtMillis = System.currentTimeMillis(),
            )
            localDataSource.upsert(task)
            worker.start(task)
            backgroundDownloadScheduler.schedule(task.id)
            KvResult.Success(Unit)
        } catch (t: Throwable) {
            KvResult.Failure(KvError.StorageError(message = t.message ?: "Failed to enqueue download", cause = t))
        }

    override suspend fun pause(taskId: String): KvResult<Unit> =
        try {
            worker.pause(taskId)
            backgroundDownloadScheduler.cancel(taskId)
            KvResult.Success(Unit)
        } catch (t: Throwable) {
            KvResult.Failure(KvError.StorageError(message = t.message ?: "Failed to pause download", cause = t))
        }

    override suspend fun resume(taskId: String): KvResult<Unit> =
        try {
            val task = localDataSource.selectAll().firstOrNull { it.id == taskId }
                ?: return KvResult.Failure(KvError.StorageError(message = "Unknown task: $taskId"))
            localDataSource.updateStatus(taskId, DownloadStatus.QUEUED, error = null)
            worker.start(task.copy(status = DownloadStatus.QUEUED))
            backgroundDownloadScheduler.schedule(taskId)
            KvResult.Success(Unit)
        } catch (t: Throwable) {
            KvResult.Failure(KvError.StorageError(message = t.message ?: "Failed to resume download", cause = t))
        }

    override suspend fun cancel(taskId: String): KvResult<Unit> =
        try {
            worker.cancel(taskId)
            backgroundDownloadScheduler.cancel(taskId)
            KvResult.Success(Unit)
        } catch (t: Throwable) {
            KvResult.Failure(KvError.StorageError(message = t.message ?: "Failed to cancel download", cause = t))
        }

    override suspend fun cleanupReadDownloads(retentionDays: Int): KvResult<Int> =
        try {
            if (retentionDays <= 0) {
                KvResult.Success(0)
            } else {
                val cutoffMillis = System.currentTimeMillis() - retentionDays * MILLIS_PER_DAY
                val candidates = localDataSource.selectCleanupCandidates(cutoffMillis)
                candidates.forEach { localDataSource.delete(it.id) }
                KvResult.Success(candidates.size)
            }
        } catch (t: Throwable) {
            KvResult.Failure(KvError.StorageError(message = t.message ?: "Failed to cleanup read downloads", cause = t))
        }

    override suspend fun recoverOrphanedTasks(): KvResult<Unit> =
        try {
            val recovered = recoverOrphanedTasks(localDataSource.selectAll())
            recovered.forEach { localDataSource.upsert(it) }
            // Reprend effectivement les tâches QUEUED (celles tout juste récupérées d'un
            // arrêt brutal, plus celles déjà en attente avant redémarrage) — sans ceci,
            // "repasser en QUEUED" ne suffit pas à faire progresser la file toute seule,
            // l'utilisateur devrait rouvrir chaque tâche manuellement (05_Downloads.md §9).
            recovered
                .filter { it.status == DownloadStatus.QUEUED }
                .forEach { task ->
                    worker.start(task)
                    backgroundDownloadScheduler.schedule(task.id)
                }
            KvResult.Success(Unit)
        } catch (t: Throwable) {
            KvResult.Failure(KvError.StorageError(message = t.message ?: "Failed to recover orphaned tasks", cause = t))
        }

    private companion object {
        const val MILLIS_PER_DAY = 24 * 60 * 60 * 1000L
    }
}
