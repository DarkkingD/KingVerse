package dev.kingverse.feature.extensions

import dev.kingverse.domain.extension.Extension

/** État UI de l'écran de gestion des extensions. */
sealed interface ExtensionsUiState {
    data object Loading : ExtensionsUiState
    data class Content(val extensions: List<Extension>) : ExtensionsUiState
}

/** Événements émis par l'écran vers le ViewModel. */
sealed interface ExtensionsEvent {
    data class SetEnabled(val extensionId: String, val enabled: Boolean) : ExtensionsEvent
    data class Uninstall(val extensionId: String) : ExtensionsEvent
}
