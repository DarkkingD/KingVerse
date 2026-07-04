package dev.kingverse.domain.download

import dev.kingverse.core.common.KvResult
import kotlinx.coroutines.flow.Flow

/** Expose le flux réactif de la file de téléchargement. */
class ObserveDownloadQueueUseCase(private val repository: DownloadRepository) {
    operator fun invoke(): Flow<List<DownloadTask>> = repository.observeQueue()
}

/** Met un chapitre en file de téléchargement (05_Downloads.md §4.1). */
class EnqueueDownloadUseCase(private val repository: DownloadRepository) {
    suspend operator fun invoke(
        chapterId: String,
        mangaId: String,
        sourceId: String,
        totalPages: Int,
    ): KvResult<Unit> = repository.enqueue(chapterId, mangaId, sourceId, totalPages)
}

/** Met en pause une tâche individuelle (05_Downloads.md §5). */
class PauseDownloadUseCase(private val repository: DownloadRepository) {
    suspend operator fun invoke(taskId: String): KvResult<Unit> = repository.pause(taskId)
}

/** Reprend une tâche en pause. */
class ResumeDownloadUseCase(private val repository: DownloadRepository) {
    suspend operator fun invoke(taskId: String): KvResult<Unit> = repository.resume(taskId)
}

/** Annule une tâche et nettoie les fichiers partiels (05_Downloads.md §5). */
class CancelDownloadUseCase(private val repository: DownloadRepository) {
    suspend operator fun invoke(taskId: String): KvResult<Unit> = repository.cancel(taskId)
}
