package dev.kingverse.data.reader

import dev.kingverse.core.common.KvError
import dev.kingverse.core.common.KvResult
import dev.kingverse.core.database.KingVerseDatabase
import dev.kingverse.domain.reader.ChapterPage
import dev.kingverse.domain.reader.LocalFileRepository
import dev.kingverse.domain.reader.ReaderChapter
import dev.kingverse.domain.reader.ReaderRepository
import dev.kingverse.domain.reader.ReadingProgress
import kotlinx.coroutines.flow.Flow

/**
 * Implémentation Phase 1 du contrat [ReaderRepository] (02_Architecture.md §4).
 *
 * Les pages proviennent de [FixtureChapterProvider] par défaut tant que le sandbox
 * d'extensions (`data-extension`) n'est pas branché (`docs/13_Roadmap.md` §3), sauf pour
 * les chapitres identifiés comme fichiers locaux importés (`chapterId` préfixé
 * `"local:"`, voir [LocalFileRepository.isLocalChapter]), qui court-circuitent les
 * fixtures et livrent leurs vraies pages CBZ/CBR/PDF. La progression, elle, est déjà
 * persistée réellement via SQLDelight dans les deux cas : ce n'est pas un mock, c'est la
 * même base que celle utilisée en production.
 */
class ReaderRepositoryImpl(
    private val fixtures: FixtureChapterProvider,
    private val progressLocalDataSource: ReadingProgressLocalDataSource,
    private val database: KingVerseDatabase,
    private val localFiles: LocalFileRepository,
) : ReaderRepository {

    override suspend fun getChapter(chapterId: String): KvResult<ReaderChapter> {
        if (localFiles.isLocalChapter(chapterId)) {
            val chapter = localFiles.getChapter(chapterId)
                ?: return KvResult.Failure(
                    KvError.ParsingError(message = "Fichier local non importé dans cette session : $chapterId"),
                )
            return KvResult.Success(chapter)
        }

        val chapter = fixtures.getChapter(chapterId)
            ?: return KvResult.Failure(
                KvError.ParsingError(message = "Chapitre introuvable ou source ne retourne aucune page: $chapterId"),
            )
        return KvResult.Success(chapter)
    }

    override suspend fun getPages(chapterId: String): KvResult<List<ChapterPage>> {
        val pages = if (localFiles.isLocalChapter(chapterId)) {
            localFiles.getPages(chapterId)
        } else {
            fixtures.getPages(chapterId)
        }
        // 04_Reader.md §9 : chapitre avec 0 page retournée par la source -> erreur explicite.
        return if (pages.isEmpty()) {
            KvResult.Failure(
                KvError.ExtensionError(
                    message = "Aucune page retournée pour le chapitre $chapterId",
                    extensionId = if (localFiles.isLocalChapter(chapterId)) "local-file" else "fixture-provider",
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
            // Les chapitres locaux n'existent pas dans `manga_chapter` (pas de série
            // associée persistée) : marquer comme lu n'a de sens que pour un chapitre
            // réel de la bibliothèque, on l'ignore silencieusement sinon plutôt que de
            // faire échouer toute la session de lecture pour une opération non critique.
            if (!localFiles.isLocalChapter(chapterId)) {
                database.mangaChapterQueries.markAsRead(chapterId)
            }
            KvResult.Success(Unit)
        } catch (t: Throwable) {
            KvResult.Failure(KvError.StorageError(message = t.message ?: "Failed to mark as read", cause = t))
        }
}
