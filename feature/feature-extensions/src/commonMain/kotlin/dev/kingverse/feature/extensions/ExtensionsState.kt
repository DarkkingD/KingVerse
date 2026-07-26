package dev.kingverse.feature.extensions

import dev.kingverse.domain.extension.CatalogEntry
import dev.kingverse.domain.extension.Extension

/** État UI de l'écran de gestion des extensions. */
sealed interface ExtensionsUiState {
    data object Loading : ExtensionsUiState

    /**
     * @param catalog extensions disponibles à l'installation (06_Extensions.md §8), en
     *   excluant celles déjà installées.
     * @param installError message d'échec de la dernière tentative d'installation, ou
     *   `null` — affiché une seule fois puis effacé (voir `ExtensionsEvent.DismissInstallError`).
     */
    data class Content(
        val extensions: List<Extension>,
        val catalog: List<CatalogEntry>,
        val installError: String? = null,
    ) : ExtensionsUiState
}

/** Événements émis par l'écran vers le ViewModel. */
sealed interface ExtensionsEvent {
    data class SetEnabled(val extensionId: String, val enabled: Boolean) : ExtensionsEvent
    data class Uninstall(val extensionId: String) : ExtensionsEvent
    data class InstallFromCatalog(val catalogEntryId: String) : ExtensionsEvent
    data object InstallFromFile : ExtensionsEvent
    data object DismissInstallError : ExtensionsEvent
}
