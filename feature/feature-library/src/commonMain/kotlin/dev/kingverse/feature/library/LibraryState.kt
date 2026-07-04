package dev.kingverse.feature.library

import dev.kingverse.domain.library.LibraryEntry

/**
 * État UI de l'écran Bibliothèque. Un Composable ne contient aucune logique métier :
 * il consomme un [LibraryUiState] et émet des [LibraryEvent] (12_Coding_Standards.md §3).
 */
sealed interface LibraryUiState {
    data object Loading : LibraryUiState
    data class Empty(val message: String = "Votre bibliothèque est vide pour le moment.") : LibraryUiState
    data class Content(val entries: List<LibraryEntry>) : LibraryUiState
    data class Error(val type: String, val retry: () -> Unit) : LibraryUiState
}

/** Événements émis par l'écran Bibliothèque vers le ViewModel. */
sealed interface LibraryEvent {
    data class OpenSeries(val mangaId: String) : LibraryEvent
    data class RemoveFromLibrary(val mangaId: String) : LibraryEvent
    data object Refresh : LibraryEvent
}
