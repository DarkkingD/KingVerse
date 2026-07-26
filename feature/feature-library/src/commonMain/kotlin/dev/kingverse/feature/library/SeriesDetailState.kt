package dev.kingverse.feature.library

import dev.kingverse.domain.library.Manga
import dev.kingverse.domain.reader.ReaderChapter

/**
 * État UI de la fiche série (Route.SeriesDetail, US-B1/E1, Phase 2). [manga] provient de
 * la bibliothèque locale (offline-first : jamais lu directement depuis l'extension),
 * [chapters] est rafraîchi en direct depuis l'extension d'origine à l'ouverture de
 * l'écran (voir [SeriesDetailViewModel]).
 */
sealed interface SeriesDetailUiState {
    data object Loading : SeriesDetailUiState

    data class Content(
        val manga: Manga,
        val chapters: List<ReaderChapter>,
        val isRefreshing: Boolean,
        val errorMessage: String? = null,
    ) : SeriesDetailUiState

    /** La série n'est plus (ou pas encore) présente dans la bibliothèque locale. */
    data class NotFound(val mangaId: String) : SeriesDetailUiState
}

/** Événements émis par la fiche série vers le ViewModel. */
sealed interface SeriesDetailEvent {
    data object Refresh : SeriesDetailEvent
}
