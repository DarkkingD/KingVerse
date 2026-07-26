package dev.kingverse.feature.search

import dev.kingverse.domain.search.AggregatedSeriesResult
import dev.kingverse.domain.search.SearchableSource
import dev.kingverse.domain.search.SourceMatch

/**
 * État UI de l'écran Recherche (01_PRD.md §3.3). Un seul état "plat" plutôt qu'un
 * sealed interface Loading/Content/Error : contrairement à la Bibliothèque, plusieurs
 * informations coexistent en permanence (champ de requête, historique, filtres,
 * résultats en cours de streaming) — les distinguer en sous-états séparés forcerait à
 * dupliquer les champs de filtre/historique dans chaque branche.
 */
data class SearchUiState(
    val query: String = "",
    val recentSearches: List<String> = emptyList(),
    val availableSources: List<SearchableSource> = emptyList(),
    val selectedSourceIds: Set<String> = emptySet(),
    val selectedLanguages: Set<String> = emptySet(),
    val results: List<AggregatedSeriesResult> = emptyList(),
    val isSearching: Boolean = false,
)

/** Événements émis par l'écran Recherche vers le ViewModel. */
sealed interface SearchEvent {
    data class QueryChanged(val query: String) : SearchEvent
    data object Submit : SearchEvent
    data class SelectRecentSearch(val query: String) : SearchEvent
    data object ClearRecentSearches : SearchEvent
    data class ToggleSourceFilter(val sourceId: String) : SearchEvent

    /** Cherche dans toutes les extensions actives — équivaut à ne filtrer sur aucune
     * source en particulier ([SearchUiState.selectedSourceIds] vide), mais rendu
     * explicite dans l'UI plutôt que de compter sur "aucune puce sélectionnée". */
    data object SelectAllSources : SearchEvent
    data class ToggleLanguageFilter(val language: String) : SearchEvent
    data class AddToLibrary(val displayTitle: String, val match: SourceMatch) : SearchEvent
}
