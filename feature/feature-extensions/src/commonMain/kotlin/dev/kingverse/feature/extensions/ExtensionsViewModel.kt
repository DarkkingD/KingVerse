package dev.kingverse.feature.extensions

import dev.kingverse.domain.extension.ListExtensionsUseCase
import dev.kingverse.domain.extension.ToggleExtensionUseCase
import dev.kingverse.domain.extension.UninstallExtensionUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

/**
 * ViewModel de l'écran Extensions. Kotlin pur, à l'instar de `LibraryViewModel` et
 * `ReaderViewModel` (12_Coding_Standards.md §3).
 */
class ExtensionsViewModel(
    private val listExtensions: ListExtensionsUseCase,
    private val toggleExtension: ToggleExtensionUseCase,
    private val uninstallExtension: UninstallExtensionUseCase,
    private val scope: CoroutineScope,
) {
    private val _state = MutableStateFlow<ExtensionsUiState>(ExtensionsUiState.Loading)
    val state: StateFlow<ExtensionsUiState> = _state.asStateFlow()

    init {
        listExtensions()
            .onEach { extensions -> _state.value = ExtensionsUiState.Content(extensions) }
            .launchIn(scope)
    }

    fun onEvent(event: ExtensionsEvent) {
        when (event) {
            is ExtensionsEvent.SetEnabled -> scope.launch { toggleExtension(event.extensionId, event.enabled) }
            is ExtensionsEvent.Uninstall -> scope.launch { uninstallExtension(event.extensionId) }
        }
    }
}
