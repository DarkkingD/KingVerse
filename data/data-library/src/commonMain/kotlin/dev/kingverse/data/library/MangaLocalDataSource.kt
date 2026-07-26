package dev.kingverse.data.library

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import dev.kingverse.core.database.KingVerseDatabase
import dev.kingverse.domain.library.LibraryEntry
import dev.kingverse.domain.library.Manga
import dev.kingverse.domain.library.MangaStatus
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Source de données locale (SQLDelight) pour la bibliothèque.
 * Seul composant de `data-library` à connaître le schéma SQL généré par `core-database`
 * (02_Architecture.md §4 : le repository ne manipule jamais le SQL directement).
 */
class MangaLocalDataSource(
    private val database: KingVerseDatabase,
    private val ioDispatcher: CoroutineDispatcher,
) {

    /** Source unique de vérité réactive pour l'écran Bibliothèque (07_Database.md §4). */
    fun observeLibrary(): Flow<List<LibraryEntry>> =
        database.libraryEntryQueries
            .observeLibrary()
            .asFlow()
            .mapToList(ioDispatcher)
            .map { rows -> rows.map { it.toLibraryEntry() } }

    fun upsert(manga: Manga, addedAt: Long) {
        database.mangaQueries.insertOrReplace(
            id = manga.id,
            source_id = manga.sourceId,
            remote_id = manga.remoteId,
            title = manga.title,
            cover_url = manga.coverUrl,
            cover_local_path = manga.coverLocalPath,
            description = manga.description,
            status = manga.status.name,
            last_metadata_sync = manga.lastMetadataSync,
        )
        database.libraryEntryQueries.insertOrReplace(
            manga_id = manga.id,
            added_at = addedAt,
            notify_new_chapters = 1,
            auto_download = 0,
        )
    }

    fun remove(mangaId: String) {
        database.libraryEntryQueries.removeFromLibrary(mangaId)
    }

    /** Dernier nombre de chapitres connu pour cette série (0 si jamais vérifié). */
    fun selectKnownChapterCount(mangaId: String): Int =
        database.libraryEntryQueries.selectKnownChapterCount(mangaId).executeAsOneOrNull()?.toInt() ?: 0

    /** Résultat d'un CheckForNewChaptersUseCase (US-B3) : persiste le nouveau compte connu. */
    fun updateChapterCheckResult(mangaId: String, knownChapterCount: Int, newChaptersCount: Int) {
        database.libraryEntryQueries.updateChapterCheckResult(
            known_chapter_count = knownChapterCount.toLong(),
            new_chapters_count = newChaptersCount.toLong(),
            manga_id = mangaId,
        )
    }

    /** Efface le badge "nouveaux chapitres" — appelé à l'ouverture de la fiche série. */
    fun markNewChaptersSeen(mangaId: String) {
        database.libraryEntryQueries.markNewChaptersSeen(mangaId)
    }
}

/**
 * Mappe une ligne générée par la requête `observeLibrary` (manga.* + added_at)
 * vers l'entité métier [LibraryEntry]. Isole le reste du module du type généré
 * par SQLDelight (`ObserveLibrary`), qui ne doit jamais fuiter au-delà de ce fichier.
 */
private fun dev.kingverse.core.database.ObserveLibrary.toLibraryEntry(): LibraryEntry =
    LibraryEntry(
        manga = Manga(
            id = id,
            sourceId = source_id,
            remoteId = remote_id,
            title = title,
            coverUrl = cover_url,
            coverLocalPath = cover_local_path,
            description = description,
            status = runCatching { MangaStatus.valueOf(status) }.getOrDefault(MangaStatus.UNKNOWN),
            lastMetadataSync = last_metadata_sync,
        ),
        addedAt = added_at,
        newChaptersCount = new_chapters_count.toInt(),
    )
