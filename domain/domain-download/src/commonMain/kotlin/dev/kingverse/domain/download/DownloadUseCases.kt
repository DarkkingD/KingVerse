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

/**
 * Déclenche le recouvrement des tâches au démarrage de l'app (05_Downloads.md §9) — à
 * appeler une fois au lancement (`KoinBootstrap.kt`/`Main.kt`), avant que l'utilisateur
 * ait pu rouvrir l'écran Téléchargements. À ne pas confondre avec
 * [RecoverOrphanedTasksUseCase] (règle pure RUNNING→QUEUED, appelée en interne par
 * `DownloadRepositoryImpl`) : celui-ci est le point d'entrée côté application qui
 * déclenche aussi la reprise effective des tâches désormais QUEUED.
 */
class RecoverOrphanedDownloadsUseCase(private val repository: DownloadRepository) {
    suspend operator fun invoke(): KvResult<Unit> = repository.recoverOrphanedTasks()
}

/**
 * Déclenche le nettoyage des téléchargements lus (US-D3) — appelé au démarrage avec la
 * valeur persistée de `ReadingSettings.cleanupAfterDays`, et disponible comme action
 * manuelle depuis l'écran Téléchargements.
 */
class CleanupReadDownloadsUseCase(private val repository: DownloadRepository) {
    suspend operator fun invoke(retentionDays: Int): KvResult<Int> = repository.cleanupReadDownloads(retentionDays)
}
