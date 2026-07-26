package dev.kingverse.domain.library

/**
 * Ordre de tri de la bibliothèque (01_PRD.md US-B4). [RECENTLY_ADDED] s'appuie sur
 * [LibraryEntry.addedAt] — un vrai suivi de "dernière lecture" nécessiterait de croiser
 * `reading_progress.updated_at` par série, pas encore fait (dépend du même travail de
 * persistance des chapitres qu'US-B3).
 */
enum class LibrarySortOrder { TITLE_ASC, RECENTLY_ADDED, STATUS }

/** Filtre de bibliothèque (US-B4). Ensemble vide = aucun filtre de statut. */
data class LibraryFilter(val statuses: Set<MangaStatus> = emptySet()) {
    fun matches(manga: Manga): Boolean = statuses.isEmpty() || manga.status in statuses
}

/**
 * Tri/filtre purement en mémoire sur une bibliothèque déjà chargée (même esprit que
 * `GroupSearchResultsUseCase` côté recherche) : aucune I/O, pas de nouvelle requête DB,
 * la bibliothèque tient déjà entièrement en mémoire une fois observée.
 */
class SortLibraryEntriesUseCase {
    operator fun invoke(
        entries: List<LibraryEntry>,
        sortOrder: LibrarySortOrder,
        filter: LibraryFilter = LibraryFilter(),
    ): List<LibraryEntry> {
        val filtered = entries.filter { filter.matches(it.manga) }
        return when (sortOrder) {
            LibrarySortOrder.TITLE_ASC -> filtered.sortedBy { it.manga.title.lowercase() }
            LibrarySortOrder.RECENTLY_ADDED -> filtered.sortedByDescending { it.addedAt }
            LibrarySortOrder.STATUS -> filtered.sortedBy { it.manga.status.ordinal }
        }
    }
}
