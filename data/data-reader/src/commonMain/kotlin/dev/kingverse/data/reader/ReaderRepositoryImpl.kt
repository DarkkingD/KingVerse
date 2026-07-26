package dev.kingverse.data.reader

import dev.kingverse.core.common.KvError
import dev.kingverse.core.common.KvResult
import dev.kingverse.core.database.KingVerseDatabase
import dev.kingverse.data.extension.ExtensionRegistry
import dev.kingverse.domain.reader.ChapterPage
import dev.kingverse.domain.reader.LocalFileRepository
import dev.kingverse.domain.reader.PageSource
import dev.kingverse.domain.reader.ReaderChapter
import dev.kingverse.domain.reader.ReaderRepository
import dev.kingverse.domain.reader.ReadingProgress
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow

private const val REMOTE_CHAPTER_PREFIX = "remote:"

/**
 * Implémentation du contrat [ReaderRepository] (02_Architecture.md §4).
 *
 * Trois origines de pages, distinguées par le préfixe de `chapterId` :
 * - `"local:"` ([LocalFileRepository.isLocalChapter]) : fichier CBZ/CBR/PDF importé.
 * - `"remote:<sourceId>:<rawChapterId>"` : chapitre d'une extension réelle, listé au
 *   préalable via [getChapterList] (fiche série, Phase 2 — voir [RemoteChapterRegistry]
 *   pour la mise en cache mémoire, même principe pragmatique que [LocalFileRegistry]).
 * - tout le reste : [FixtureChapterProvider] (chapitre de démonstration Phase 1).
 *
 * La progression, elle, est toujours persistée réellement via SQLDelight, quelle que
 * soit l'origine des pages : ce n'est pas un mock, c'est la même base qu'en production.
 */
class ReaderRepositoryImpl(
    private val fixtures: FixtureChapterProvider,
    private val progressLocalDataSource: ReadingProgressLocalDataSource,
    private val database: KingVerseDatabase,
    private val localFiles: LocalFileRepository,
    private val extensionRegistry: ExtensionRegistry,
    private val remoteChapters: RemoteChapterRegistry,
) : ReaderRepository {

    override suspend fun getChapterList(
        mangaId: String,
        sourceId: String,
        remoteSeriesId: String,
    ): KvResult<List<ReaderChapter>> {
        val source = extensionRegistry.get(sourceId)
            ?: return KvResult.Failure(
                KvError.ExtensionError(message = "Extension introuvable ou désactivée : $sourceId", extensionId = sourceId),
            )
        return try {
            val chapters = source.getChapterList(remoteSeriesId).map { ref ->
                ReaderChapter(
                    id = "$REMOTE_CHAPTER_PREFIX$sourceId:${ref.id}",
                    mangaId = mangaId,
                    chapterNumber = ref.chapterNumber,
                    title = ref.title,
                    // Inconnu tant que les pages n'ont pas été chargées (getChapterList ne
                    // les fournit pas) — mis à jour par getChapter() au premier accès.
                    totalPages = 0,
                )
            }
            chapters.forEach { chapter ->
                remoteChapters.register(chapter)
                // Persiste enfin une ligne manga_chapter pour ce chapitre distant — sans
                // ceci, markAsRead() et le nettoyage auto des téléchargements (US-D3)
                // n'ont jamais de ligne à mettre à jour (cette table n'était jusqu'ici
                // jamais alimentée). `mangaId` est déjà l'id réel de `manga` puisque la
                // série a été ajoutée à la bibliothèque avant l'ouverture de sa fiche.
                database.mangaChapterQueries.insertOrIgnore(
                    id = chapter.id,
                    manga_id = chapter.mangaId,
                    chapter_number = chapter.chapterNumber,
                    title = chapter.title,
                    published_at = null,
                )
            }
            KvResult.Success(chapters)
        } catch (c: CancellationException) {
            throw c
        } catch (t: Throwable) {
            KvResult.Failure(
                KvError.ExtensionError(
                    message = t.message ?: "Échec de récupération des chapitres",
                    extensionId = sourceId,
                    cause = t,
                ),
            )
        }
    }

    override suspend fun getChapter(chapterId: String): KvResult<ReaderChapter> {
        if (localFiles.isLocalChapter(chapterId)) {
            val chapter = localFiles.getChapter(chapterId)
                ?: return KvResult.Failure(
                    KvError.ParsingError(message = "Fichier local non importé dans cette session : $chapterId"),
                )
            return KvResult.Success(chapter)
        }

        if (isRemoteChapter(chapterId)) {
            val cached = remoteChapters.get(chapterId)
                ?: return KvResult.Failure(
                    KvError.ParsingError(message = "Chapitre distant non listé dans cette session : $chapterId"),
                )
            val pages = fetchAndCacheRemotePages(chapterId)
                ?: return KvResult.Failure(
                    KvError.ExtensionError(
                        message = "Échec de récupération des pages du chapitre",
                        extensionId = parseRemoteChapterId(chapterId)?.first ?: "unknown",
                    ),
                )
            return KvResult.Success(cached.copy(totalPages = pages.size))
        }

        val chapter = fixtures.getChapter(chapterId)
            ?: return KvResult.Failure(
                KvError.ParsingError(message = "Chapitre introuvable ou source ne retourne aucune page: $chapterId"),
            )
        return KvResult.Success(chapter)
    }

    override suspend fun getPages(chapterId: String): KvResult<List<ChapterPage>> {
        val pages = when {
            localFiles.isLocalChapter(chapterId) -> localFiles.getPages(chapterId)
            isRemoteChapter(chapterId) -> fetchAndCacheRemotePages(chapterId).orEmpty()
            else -> fixtures.getPages(chapterId)
        }
        // 04_Reader.md §9 : chapitre avec 0 page retournée par la source -> erreur explicite.
        return if (pages.isEmpty()) {
            KvResult.Failure(
                KvError.ExtensionError(
                    message = "Aucune page retournée pour le chapitre $chapterId",
                    extensionId = extensionIdFor(chapterId),
                ),
            )
        } else {
            KvResult.Success(pages)
        }
    }

    private fun isRemoteChapter(chapterId: String): Boolean = chapterId.startsWith(REMOTE_CHAPTER_PREFIX)

    /** `"remote:<sourceId>:<rawChapterId>"` -> `(sourceId, rawChapterId)`. */
    private fun parseRemoteChapterId(chapterId: String): Pair<String, String>? {
        val withoutPrefix = chapterId.removePrefix(REMOTE_CHAPTER_PREFIX)
        val separatorIndex = withoutPrefix.indexOf(':')
        if (separatorIndex <= 0) return null
        return withoutPrefix.substring(0, separatorIndex) to withoutPrefix.substring(separatorIndex + 1)
    }

    private suspend fun fetchAndCacheRemotePages(chapterId: String): List<ChapterPage>? {
        remoteChapters.cachedPages(chapterId)?.let { return it }
        val (sourceId, rawChapterId) = parseRemoteChapterId(chapterId) ?: return null
        val source = extensionRegistry.get(sourceId) ?: return null
        return try {
            val chapterPages = source.getPageList(rawChapterId).map { ref ->
                ChapterPage(chapterId = chapterId, index = ref.index, source = PageSource.Remote(ref.imageUrl))
            }
            remoteChapters.cachePages(chapterId, chapterPages)
            chapterPages
        } catch (c: CancellationException) {
            throw c
        } catch (t: Throwable) {
            null
        }
    }

    private fun extensionIdFor(chapterId: String): String = when {
        localFiles.isLocalChapter(chapterId) -> "local-file"
        isRemoteChapter(chapterId) -> parseRemoteChapterId(chapterId)?.first ?: "unknown"
        else -> "fixture-provider"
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
