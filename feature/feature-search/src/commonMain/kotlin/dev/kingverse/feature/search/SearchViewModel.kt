package dev.kingverse.feature.search

import dev.kingverse.domain.library.AddToLibraryUseCase
import dev.kingverse.domain.library.Manga
import dev.kingverse.domain.library.MangaStatus
import dev.kingverse.domain.search.ClearRecentSearchesUseCase
import dev.kingverse.domain.search.ObserveRecentSearchesUseCase
import dev.kingverse.domain.search.ObserveSearchableSourcesUseCase
import dev.kingverse.domain.search.RecordSearchUseCase
import dev.kingverse.domain.search.SearchAcrossSourcesUseCase
import dev.kingverse.domain.search.SearchFilter
import dev.kingverse.domain.search.SourceMatch
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

/**
 * ViewModel de l'écran Recherche. Kotlin pur, à l'instar de `LibraryViewModel` et
 * `ReaderViewModel` (12_Coding_Standards.md §3).
 *
 * Le job de recherche en cours est annulé à chaque nouvelle soumission (changement de
 * filtre ou nouvelle requête) — même pattern que le débounce de sauvegarde de
 * `ReaderViewModel` — pour qu'une frappe/un filtre rapide n'accumule pas plusieurs
 * recherches concurrentes sur la même requête.
 */
class SearchViewModel(
    private val searchAcrossSources: SearchAcrossSourcesUseCase,
    private val observeSearchableSources: ObserveSearchableSourcesUseCase,
    private val observeRecentSearches: ObserveRecentSearchesUseCase,
    private val recordSearch: RecordSearchUseCase,
    private val clearRecentSearches: ClearRecentSearchesUseCase,
    private val addToLibrary: AddToLibraryUseCase,
    private val scope: CoroutineScope,
) {
    private val _state = MutableStateFlow(SearchUiState())
    val state: StateFlow<SearchUiState> = _state.asStateFlow()

    private var searchJob: Job? = null

    init {
        observeSearchableSources()
            .onEach { sources -> _state.value = _state.value.copy(availableSources = sources) }
            .launchIn(scope)

        observeRecentSearches()
            .onEach { recent -> _state.value = _state.value.copy(recentSearches = recent) }
            .launchIn(scope)
    }

    fun onEvent(event: SearchEvent) {
        when (event) {
            is SearchEvent.QueryChanged -> _state.value = _state.value.copy(query = event.query)
            SearchEvent.Submit -> runSearch(recordHistory = true)
            is SearchEvent.SelectRecentSearch -> {
                _state.value = _state.value.copy(query = event.query)
                runSearch(recordHistory = true)
            }
            is SearchEvent.ToggleSourceFilter -> {
                _state.value = _state.value.copy(selectedSourceIds = _state.value.selectedSourceIds.toggled(event.sourceId))
                runSearch(recordHistory = false)
            }
            SearchEvent.SelectAllSources -> {
                _state.value = _state.value.copy(selectedSourceIds = emptySet())
                runSearch(recordHistory = false)
            }
            is SearchEvent.ToggleLanguageFilter -> {
                _state.value = _state.value.copy(selectedLanguages = _state.value.selectedLanguages.toggled(event.language))
                runSearch(recordHistory = false)
            }
            SearchEvent.ClearRecentSearches -> scope.launch { clearRecentSearches() }
            is SearchEvent.AddToLibrary -> scope.launch { addToLibrary(event.toManga()) }
        }
    }

    private fun runSearch(recordHistory: Boolean) {
        val query = _state.value.query
        searchJob?.cancel()

        if (query.isBlank()) {
            _state.value = _state.value.copy(results = emptyList(), isSearching = false)
            return
        }

        _state.value = _state.value.copy(isSearching = true)
        searchJob = scope.launch {
            if (recordHistory) recordSearch(query)
            val filter = SearchFilter(
                sourceIds = _state.value.selectedSourceIds,
                languages = _state.value.selectedLanguages,
            )
            searchAcrossSources(query, filter)
                .onEach { results -> _state.value = _state.value.copy(results = results) }
                .collect()
            _state.value = _state.value.copy(isSearching = false)
        }
    }
}

private fun Set<String>.toggled(item: String): Set<String> =
    if (item in this) this - item else this + item

private fun SearchEvent.AddToLibrary.toManga(): Manga = Manga(
    id = "${match.sourceId}:${match.remoteSeriesId}",
    sourceId = match.sourceId,
    remoteId = match.remoteSeriesId,
    title = displayTitle,
    coverUrl = match.coverUrl,
    coverLocalPath = null,
    description = null,
    status = MangaStatus.UNKNOWN,
    lastMetadataSync = 0L,
)
