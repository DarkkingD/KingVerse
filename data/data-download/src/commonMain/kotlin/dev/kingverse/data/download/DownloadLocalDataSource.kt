package dev.kingverse.data.download

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import dev.kingverse.core.database.KingVerseDatabase
import dev.kingverse.domain.download.DownloadError
import dev.kingverse.domain.download.DownloadStatus
import dev.kingverse.domain.download.DownloadTask
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Source locale SQLDelight pour la file de téléchargement (table `download_task`,
 * 07_Database.md §3.7). Seul composant de `data-download` à connaître le schéma généré.
 */
class DownloadLocalDataSource(
    private val database: KingVerseDatabase,
    private val ioDispatcher: CoroutineDispatcher,
) {
    fun observeQueue(): Flow<List<DownloadTask>> =
        database.downloadTaskQueries
            .observeQueue()
            .asFlow()
            .mapToList(ioDispatcher)
            .map { rows -> rows.map { it.toDownloadTask() } }

    fun selectAll(): List<DownloadTask> =
        database.downloadTaskQueries.selectAll().executeAsList().map { it.toDownloadTask() }

    fun upsert(task: DownloadTask) {
        database.downloadTaskQueries.insertOrReplace(
            id = task.id,
            chapter_id = task.chapterId,
            manga_id = task.mangaId,
            source_id = task.sourceId,
            status = task.status.name,
            priority = task.priority.toLong(),
            total_pages = task.totalPages.toLong(),
            downloaded_pages = task.downloadedPages.toLong(),
            created_at = task.createdAtMillis,
            last_error = task.lastError?.let { errorToDbString(it) },
        )
    }

    fun updateStatus(taskId: String, status: DownloadStatus, error: DownloadError?) {
        database.downloadTaskQueries.updateStatus(status.name, error?.let { errorToDbString(it) }, taskId)
    }

    fun updateProgress(taskId: String, downloadedPages: Int) {
        database.downloadTaskQueries.updateProgress(downloadedPages.toLong(), taskId)
    }

    fun delete(taskId: String) {
        database.downloadTaskQueries.deleteById(taskId)
    }

    /** Tâches COMPLETED dont le chapitre est lu, en file depuis avant [cutoffMillis] (US-D3). */
    fun selectCleanupCandidates(cutoffMillis: Long): List<DownloadTask> =
        database.downloadTaskQueries.selectCleanupCandidates(cutoffMillis).executeAsList().map { it.toDownloadTask() }
}

private fun errorToDbString(error: DownloadError): String = when (error) {
    DownloadError.Network -> "NETWORK"
    DownloadError.SourceUnavailable -> "SOURCE_UNAVAILABLE"
    DownloadError.Storage -> "STORAGE"
    DownloadError.Unknown -> "UNKNOWN"
}

private fun errorFromDbString(raw: String?): DownloadError? = when (raw) {
    "NETWORK" -> DownloadError.Network
    "SOURCE_UNAVAILABLE" -> DownloadError.SourceUnavailable
    "STORAGE" -> DownloadError.Storage
    "UNKNOWN" -> DownloadError.Unknown
    else -> null
}

private fun dev.kingverse.core.database.Download_task.toDownloadTask(): DownloadTask =
    DownloadTask(
        id = id,
        chapterId = chapter_id,
        mangaId = manga_id,
        sourceId = source_id,
        status = runCatching { DownloadStatus.valueOf(status) }.getOrDefault(DownloadStatus.FAILED),
        priority = priority.toInt(),
        totalPages = total_pages.toInt(),
        downloadedPages = downloaded_pages.toInt(),
        createdAtMillis = created_at,
        lastError = errorFromDbString(last_error),
    )
