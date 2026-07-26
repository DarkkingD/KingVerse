package dev.kingverse.feature.library

import dev.kingverse.domain.library.LibraryEntry
import dev.kingverse.domain.library.LibraryFilter
import dev.kingverse.domain.library.LibrarySortOrder
import dev.kingverse.domain.library.MangaStatus

/**
 * État UI de l'écran Bibliothèque. Un Composable ne contient aucune logique métier :
 * il consomme un [LibraryUiState] et émet des [LibraryEvent] (12_Coding_Standards.md §3).
 */
sealed interface LibraryUiState {
    data object Loading : LibraryUiState
    /** Message affiché (`LibraryStrings.emptyLibraryMessage`) choisi par l'écran, pas ici — i18n (01_PRD.md §5). */
    data object Empty : LibraryUiState

    /**
     * [entries] est déjà triée/filtrée (US-B4) — [sortOrder]/[filter] sont reportés tels
     * quels pour que l'écran sache quelle puce mettre en surbrillance.
     */
    data class Content(
        val entries: List<LibraryEntry>,
        val sortOrder: LibrarySortOrder = LibrarySortOrder.TITLE_ASC,
        val filter: LibraryFilter = LibraryFilter(),
    ) : LibraryUiState

    data class Error(val type: String, val retry: () -> Unit) : LibraryUiState
}

/** Événements émis par l'écran Bibliothèque vers le ViewModel. */
sealed interface LibraryEvent {
    data class OpenSeries(val mangaId: String) : LibraryEvent
    data class RemoveFromLibrary(val mangaId: String) : LibraryEvent
    data class ChangeSortOrder(val sortOrder: LibrarySortOrder) : LibraryEvent
    data class ToggleStatusFilter(val status: MangaStatus) : LibraryEvent
    /** Vérification manuelle des nouveaux chapitres pour toute la bibliothèque (US-B3). */
    data object CheckForNewChapters : LibraryEvent
    data object Refresh : LibraryEvent
}
