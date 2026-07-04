package dev.kingverse.data.reader

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOneOrNull
import dev.kingverse.core.database.KingVerseDatabase
import dev.kingverse.domain.reader.ReadingProgress
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Source locale SQLDelight pour la progression de lecture (table `reading_progress`,
 * 07_Database.md §3.4). Seul composant de `data-reader` à connaître le schéma généré.
 */
class ReadingProgressLocalDataSource(
    private val database: KingVerseDatabase,
    private val ioDispatcher: CoroutineDispatcher,
) {
    fun observe(chapterId: String): Flow<ReadingProgress?> =
        database.readingProgressQueries
            .selectByChapter(chapterId)
            .asFlow()
            .mapToOneOrNull(ioDispatcher)
            .map { row -> row?.let { ReadingProgress(it.chapter_id, it.page_index.toInt(), it.scroll_offset_ratio?.toFloat(), it.updated_at) } }

    fun save(progress: ReadingProgress) {
        database.readingProgressQueries.upsert(
            chapter_id = progress.chapterId,
            page_index = progress.pageIndex.toLong(),
            scroll_offset_ratio = progress.scrollOffsetRatio?.toDouble(),
            updated_at = progress.updatedAtMillis,
        )
    }
}
