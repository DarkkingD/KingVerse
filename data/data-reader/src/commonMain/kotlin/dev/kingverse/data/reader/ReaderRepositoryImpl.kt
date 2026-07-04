package dev.kingverse.data.reader

import dev.kingverse.core.common.KvError
import dev.kingverse.core.common.KvResult
import dev.kingverse.core.database.KingVerseDatabase
import dev.kingverse.domain.reader.ChapterPage
import dev.kingverse.domain.reader.ReaderChapter
import dev.kingverse.domain.reader.ReaderRepository
import dev.kingverse.domain.reader.ReadingProgress
import kotlinx.coroutines.flow.Flow

/**
 * Implémentation Phase 1 du contrat [ReaderRepository] (02_Architecture.md §4).
 *
 * Les pages proviennent exclusivement de [FixtureChapterProvider] tant que le sandbox
 * d'extensions (`data-extension`) n'est pas branché — voir `docs/13_Roadmap.md` §3.
 * La progression, elle, est déjà persistée réellement via SQLDelight : ce n'est pas un
 * mock, c'est la même base que celle utilisée en production.
 */
class ReaderRepositoryImpl(
    private val fixtures: FixtureChapterProvider,
    private val progressLocalDataSource: ReadingProgressLocalDataSource,
    private val database: KingVerseDatabase,
) : ReaderRepository {

    override suspend fun getChapter(chapterId: String): KvResult<ReaderChapter> {
        val chapter = fixtures.getChapter(chapterId)
            ?: return KvResult.Failure(
                KvError.ParsingError(message = "Chapitre introuvable ou source ne retourne aucune page: $chapterId"),
            )
        return KvResult.Success(chapter)
    }

    override suspend fun getPages(chapterId: String): KvResult<List<ChapterPage>> {
        val pages = fixtures.getPages(chapterId)
        // 04_Reader.md §9 : chapitre avec 0 page retournée par la source -> erreur explicite.
        return if (pages.isEmpty()) {
            KvResult.Failure(
                KvError.ExtensionError(
                    message = "Aucune page retournée pour le chapitre $chapterId",
                    extensionId = "fixture-provider",
                ),
            )
        } else {
            KvResult.Success(pages)
        }
    }

    override fun observeProgress(chapterId: String): Flow<ReadingProgress?> =
        progressLocalDataSource.observe(chapterId)

    override suspend fun saveProgress(progress: ReadingProgress): KvResult<Unit> =
        try {
            progressLocalDataSource.save(progress)
            KvResult.Success(Unit)
        } catch (t: Throwable) {
            KvResult.Failure(KvError.StorageError(message = t.message ?: "Failed to save progress", cause = t))
        }

    override suspend fun markAsRead(chapterId: String): KvResult<Unit> =
        try {
            database.mangaChapterQueries.markAsRead(chapterId)
            KvResult.Success(Unit)
        } catch (t: Throwable) {
            KvResult.Failure(KvError.StorageError(message = t.message ?: "Failed to mark as read", cause = t))
        }
}
