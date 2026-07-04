package dev.kingverse.domain.download

/** Statuts d'une tâche de téléchargement — 05_Downloads.md §2. */
enum class DownloadStatus { QUEUED, RUNNING, PAUSED, COMPLETED, FAILED, CANCELLED }

/** Catégories d'erreurs de téléchargement — 05_Downloads.md §9. */
sealed interface DownloadError {
    data object Network : DownloadError
    data object SourceUnavailable : DownloadError
    data object Storage : DownloadError
    data object Unknown : DownloadError
}

/**
 * Tâche de téléchargement d'un chapitre — modèle exact de 05_Downloads.md §2,
 * persistée immédiatement en base dès la mise en file (résilience crash, §4.1).
 */
data class DownloadTask(
    val id: String,
    val chapterId: String,
    val mangaId: String,
    val sourceId: String,
    val status: DownloadStatus,
    val priority: Int,
    val totalPages: Int,
    val downloadedPages: Int,
    val createdAtMillis: Long,
    val lastError: DownloadError? = null,
)
