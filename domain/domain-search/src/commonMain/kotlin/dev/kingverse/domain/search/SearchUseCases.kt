package dev.kingverse.domain.search

import kotlinx.coroutines.flow.Flow

/** Lance une recherche multi-sources en streaming (US-A1). */
class SearchAcrossSourcesUseCase(private val repository: SearchRepository) {
    operator fun invoke(query: String, filter: SearchFilter = SearchFilter()): Flow<List<AggregatedSeriesResult>> =
        repository.searchAcrossSources(query, filter)
}

/** Expose les sources disponibles pour les puces de filtre (US-A2). */
class ObserveSearchableSourcesUseCase(private val repository: SearchRepository) {
    operator fun invoke(): Flow<List<SearchableSource>> = repository.observeSearchableSources()
}

/** Expose l'historique des recherches récentes (US-A3). */
class ObserveRecentSearchesUseCase(private val repository: SearchRepository) {
    operator fun invoke(): Flow<List<String>> = repository.observeRecentSearches()
}

/** Enregistre une requête dans l'historique de recherche. */
class RecordSearchUseCase(private val repository: SearchRepository) {
    suspend operator fun invoke(query: String) {
        if (query.isNotBlank()) repository.recordSearch(query.trim())
    }
}

/** Vide l'historique des recherches récentes. */
class ClearRecentSearchesUseCase(private val repository: SearchRepository) {
    suspend operator fun invoke() = repository.clearRecentSearches()
}
