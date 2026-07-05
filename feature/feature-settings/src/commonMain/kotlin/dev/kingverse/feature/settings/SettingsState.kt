package dev.kingverse.feature.settings

import dev.kingverse.domain.reader.ReadingSettings

/** État UI de l'écran Paramètres. */
sealed interface SettingsUiState {
    data object Loading : SettingsUiState
    data class Content(val settings: ReadingSettings) : SettingsUiState
}
