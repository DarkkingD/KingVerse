package dev.kingverse.feature.settings

import dev.kingverse.core.common.AppLanguage
import dev.kingverse.domain.reader.AppThemeMode
import dev.kingverse.domain.reader.ColorFilter
import dev.kingverse.domain.reader.DoublePageMode
import dev.kingverse.domain.reader.FitMode
import dev.kingverse.domain.reader.ObserveReadingSettingsUseCase
import dev.kingverse.domain.reader.ReadingDirection
import dev.kingverse.domain.reader.ReadingMode
import dev.kingverse.domain.reader.UpdateReadingSettingsUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

/**
 * ViewModel de l'écran Paramètres. Kotlin pur (12_Coding_Standards.md §3), comme les
 * autres ViewModels du projet. Chaque mutation persiste immédiatement (§7-8 de
 * 04_Reader.md) et s'applique en direct à une lecture éventuellement en cours, via le
 * flux réactif partagé avec `ReaderViewModel`.
 */
class SettingsViewModel(
    private val observeReadingSettings: ObserveReadingSettingsUseCase,
    private val updateReadingSettings: UpdateReadingSettingsUseCase,
    private val scope: CoroutineScope,
) {
    private val _state = MutableStateFlow<SettingsUiState>(SettingsUiState.Loading)
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    init {
        observeReadingSettings()
            .onEach { settings -> _state.value = SettingsUiState.Content(settings) }
            .launchIn(scope)
    }

    private fun update(transform: (dev.kingverse.domain.reader.ReadingSettings) -> dev.kingverse.domain.reader.ReadingSettings) {
        val current = (_state.value as? SettingsUiState.Content)?.settings ?: return
        scope.launch { updateReadingSettings(transform(current)) }
    }

    fun setMode(mode: ReadingMode) = update { it.copy(mode = mode) }
    fun setDirection(direction: ReadingDirection) = update { it.copy(direction = direction) }
    fun setFitMode(fitMode: FitMode) = update { it.copy(fitMode = fitMode) }
    fun setDoublePage(doublePage: DoublePageMode) = update { it.copy(doublePage = doublePage) }
    fun setColorFilter(colorFilter: ColorFilter) = update { it.copy(colorFilter = colorFilter) }
    fun setPreloadAhead(value: Int) = update { it.copy(preloadAhead = value.coerceIn(1, 5)) }
    fun setPreloadBehind(value: Int) = update { it.copy(preloadBehind = value.coerceIn(1, 5)) }
    fun setThemeMode(themeMode: AppThemeMode) = update { it.copy(themeMode = themeMode) }
    fun setCleanupAfterDays(days: Int) = update { it.copy(cleanupAfterDays = days) }
    fun setFontScale(scale: Float) = update { it.copy(fontScale = scale) }
    fun setAppLanguage(language: AppLanguage) = update { it.copy(appLanguage = language) }
}
