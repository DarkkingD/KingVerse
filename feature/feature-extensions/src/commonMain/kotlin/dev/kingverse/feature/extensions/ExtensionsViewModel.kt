package dev.kingverse.feature.extensions

import dev.kingverse.core.common.KvResult
import dev.kingverse.domain.extension.InstallExtensionFromCatalogUseCase
import dev.kingverse.domain.extension.InstallExtensionFromFileUseCase
import dev.kingverse.domain.extension.ListExtensionsUseCase
import dev.kingverse.domain.extension.ObserveExtensionCatalogUseCase
import dev.kingverse.domain.extension.ToggleExtensionUseCase
import dev.kingverse.domain.extension.UninstallExtensionUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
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
    private val observeExtensionCatalog: ObserveExtensionCatalogUseCase,
    private val installExtensionFromCatalog: InstallExtensionFromCatalogUseCase,
    private val installExtensionFromFile: InstallExtensionFromFileUseCase,
    private val scope: CoroutineScope,
) {
    private val _state = MutableStateFlow<ExtensionsUiState>(ExtensionsUiState.Loading)
    val state: StateFlow<ExtensionsUiState> = _state.asStateFlow()

    init {
        listExtensions()
            .combine(observeExtensionCatalog()) { extensions, catalog -> extensions to catalog }
            .onEach { (extensions, catalog) ->
                // Une entrée du catalogue déjà installée n'a plus rien à faire dans le
                // catalogue : elle apparaît désormais dans la liste des extensions.
                val installedIds = extensions.map { it.id }.toSet()
                val previousInstallError = (_state.value as? ExtensionsUiState.Content)?.installError
                _state.value = ExtensionsUiState.Content(
                    extensions = extensions,
                    catalog = catalog.filterNot { it.id in installedIds },
                    installError = previousInstallError,
                )
            }
            .launchIn(scope)
    }

    fun onEvent(event: ExtensionsEvent) {
        when (event) {
            is ExtensionsEvent.SetEnabled -> scope.launch { toggleExtension(event.extensionId, event.enabled) }
            is ExtensionsEvent.Uninstall -> scope.launch { uninstallExtension(event.extensionId) }
            is ExtensionsEvent.InstallFromCatalog -> scope.launch {
                when (val result = installExtensionFromCatalog(event.catalogEntryId)) {
                    is KvResult.Success -> updateInstallError(null)
                    is KvResult.Failure -> updateInstallError(result.error.message)
                }
            }
            ExtensionsEvent.InstallFromFile -> scope.launch {
                when (val result = installExtensionFromFile()) {
                    is KvResult.Success -> updateInstallError(null)
                    is KvResult.Failure -> updateInstallError(result.error.message)
                }
            }
            ExtensionsEvent.DismissInstallError -> updateInstallError(null)
        }
    }

    private fun updateInstallError(message: String?) {
        val current = _state.value as? ExtensionsUiState.Content ?: return
        _state.value = current.copy(installError = message)
    }
}
