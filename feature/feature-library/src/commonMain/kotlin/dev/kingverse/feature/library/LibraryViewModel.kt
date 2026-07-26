package dev.kingverse.feature.library

import dev.kingverse.domain.library.CheckForNewChaptersUseCase
import dev.kingverse.domain.library.GetLibraryUseCase
import dev.kingverse.domain.library.LibraryEntry
import dev.kingverse.domain.library.LibraryFilter
import dev.kingverse.domain.library.LibrarySortOrder
import dev.kingverse.domain.library.RemoveFromLibraryUseCase
import dev.kingverse.domain.library.SortLibraryEntriesUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

/**
 * ViewModel de l'écran Bibliothèque. N'accède jamais directement à un Repository :
 * uniquement via des UseCases (12_Coding_Standards.md §3).
 *
 * Implémenté en Kotlin pur (pas de dépendance `androidx.lifecycle.ViewModel`) afin de
 * rester directement réutilisable sur Desktop ; chaque application hôte fournit son propre
 * [CoroutineScope] de cycle de vie (voir adaptateurs `app-android` / `app-desktop`).
 */
class LibraryViewModel(
    private val getLibrary: GetLibraryUseCase,
    private val removeFromLibrary: RemoveFromLibraryUseCase,
    private val sortLibraryEntries: SortLibraryEntriesUseCase,
    private val checkForNewChapters: CheckForNewChaptersUseCase,
    private val scope: CoroutineScope,
) {
    private val _state = MutableStateFlow<LibraryUiState>(LibraryUiState.Loading)
    val state: StateFlow<LibraryUiState> = _state.asStateFlow()

    // Dernière liste brute reçue de la base (US-B4, tri/filtre appliqués en mémoire, sans
    // nouvelle requête DB — voir le KDoc de SortLibraryEntriesUseCase) ; conservée pour
    // pouvoir ré-appliquer un nouveau tri/filtre sans attendre une nouvelle émission du Flow.
    private var rawEntries: List<LibraryEntry> = emptyList()
    private var sortOrder: LibrarySortOrder = LibrarySortOrder.TITLE_ASC
    private var filter: LibraryFilter = LibraryFilter()

    init {
        getLibrary()
            .onEach { entries ->
                rawEntries = entries
                applySortAndFilter(showEmptyIfNoRawEntries = true)
            }
            .catch { _state.value = LibraryUiState.Error(type = "UNKNOWN", retry = ::reload) }
            .launchIn(scope)
    }

    fun onEvent(event: LibraryEvent) {
        when (event) {
            is LibraryEvent.RemoveFromLibrary -> scope.launch { removeFromLibrary(event.mangaId) }
            is LibraryEvent.OpenSeries -> Unit // délégué à la navigation (core-ui), hors périmètre Phase 0
            is LibraryEvent.ChangeSortOrder -> {
                sortOrder = event.sortOrder
                applySortAndFilter(showEmptyIfNoRawEntries = false)
            }
            is LibraryEvent.ToggleStatusFilter -> {
                filter = LibraryFilter(statuses = filter.statuses.toggled(event.status))
                applySortAndFilter(showEmptyIfNoRawEntries = false)
            }
            LibraryEvent.CheckForNewChapters -> scope.launch {
                // Best-effort : chaque série est vérifiée indépendamment, l'échec d'une
                // extension (désactivée, hors ligne) ne doit jamais bloquer les autres.
                rawEntries.forEach { entry ->
                    checkForNewChapters(entry.manga.id, entry.manga.sourceId, entry.manga.remoteId)
                }
            }
            LibraryEvent.Refresh -> reload()
        }
    }

    private fun applySortAndFilter(showEmptyIfNoRawEntries: Boolean) {
        if (rawEntries.isEmpty() && showEmptyIfNoRawEntries) {
            _state.value = LibraryUiState.Empty()
            return
        }
        _state.value = LibraryUiState.Content(
            entries = sortLibraryEntries(rawEntries, sortOrder, filter),
            sortOrder = sortOrder,
            filter = filter,
        )
    }

    private fun reload() {
        _state.value = LibraryUiState.Loading
        // Le Flow réactif de getLibrary() ré-émettra automatiquement depuis la DB locale.
    }
}

private fun <T> Set<T>.toggled(item: T): Set<T> = if (item in this) this - item else this + item
