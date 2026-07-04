package dev.kingverse.feature.library

import dev.kingverse.domain.library.GetLibraryUseCase
import dev.kingverse.domain.library.RemoveFromLibraryUseCase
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
    private val scope: CoroutineScope,
) {
    private val _state = MutableStateFlow<LibraryUiState>(LibraryUiState.Loading)
    val state: StateFlow<LibraryUiState> = _state.asStateFlow()

    init {
        getLibrary()
            .onEach { entries ->
                _state.value = if (entries.isEmpty()) LibraryUiState.Empty() else LibraryUiState.Content(entries)
            }
            .catch { _state.value = LibraryUiState.Error(type = "UNKNOWN", retry = ::reload) }
            .launchIn(scope)
    }

    fun onEvent(event: LibraryEvent) {
        when (event) {
            is LibraryEvent.RemoveFromLibrary -> scope.launch { removeFromLibrary(event.mangaId) }
            is LibraryEvent.OpenSeries -> Unit // délégué à la navigation (core-ui), hors périmètre Phase 0
            LibraryEvent.Refresh -> reload()
        }
    }

    private fun reload() {
        _state.value = LibraryUiState.Loading
        // Le Flow réactif de getLibrary() ré-émettra automatiquement depuis la DB locale.
    }
}
