package dev.kingverse.domain.reader

import dev.kingverse.core.common.KvResult
import kotlinx.coroutines.flow.Flow

/**
 * Contrat du dépôt du moteur de lecture, implémenté par `data-reader` (02_Architecture.md §4).
 * Pour la Phase 1 (13_Roadmap.md §3), l'implémentation s'appuie sur une source de pages
 * factice/locale (fixtures) — voir `FixturePageSourceProvider` dans `data-reader`.
 */
interface ReaderRepository {

    /**
     * Liste ordonnée des chapitres d'une série, récupérée en direct depuis son extension
     * d'origine (Phase 2, 13_Roadmap.md §3-4). [sourceId]/[remoteSeriesId] sont les mêmes
     * identifiants distants que ceux portés par `Manga.sourceId`/`Manga.remoteId`
     * (`domain-library`, non référencé ici pour ne pas coupler les deux domaines) ;
     * [mangaId] est reporté tel quel sur chaque [ReaderChapter] retourné.
     */
    suspend fun getChapterList(mangaId: String, sourceId: String, remoteSeriesId: String): KvResult<List<ReaderChapter>>

    /** Métadonnées du chapitre (nombre de pages, titre...). */
    suspend fun getChapter(chapterId: String): KvResult<ReaderChapter>

    /** Liste ordonnée des pages d'un chapitre, sans déclencher leur chargement. */
    suspend fun getPages(chapterId: String): KvResult<List<ChapterPage>>

    /** Dernière progression connue pour ce chapitre, si déjà lu une fois. */
    fun observeProgress(chapterId: String): Flow<ReadingProgress?>

    /** Sauvegarde la progression — appelé par `SaveReadingProgressUseCase`, débattu côté ViewModel. */
    suspend fun saveProgress(progress: ReadingProgress): KvResult<Unit>

    /** Marque le chapitre comme lu (04_Reader.md §7 : >90% de la dernière page visible). */
    suspend fun markAsRead(chapterId: String): KvResult<Unit>
}
