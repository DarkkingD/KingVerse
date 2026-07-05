package dev.kingverse.feature.settings

import dev.kingverse.domain.reader.ObserveReadingSettingsUseCase
import dev.kingverse.domain.reader.UpdateReadingSettingsUseCase
import kotlinx.coroutines.CoroutineScope
import org.koin.dsl.module

/**
 * Module Koin de la feature Paramètres (02_Architecture.md §5). Les UseCases
 * eux-mêmes sont déclarés dans `readerFeatureModule` (domaine `domain-reader`,
 * partagé avec le lecteur) — uniquement le ViewModel est propre à ce module.
 */
val settingsFeatureModule = module {
    factory { (scope: CoroutineScope) ->
        SettingsViewModel(
            observeReadingSettings = get<ObserveReadingSettingsUseCase>(),
            updateReadingSettings = get<UpdateReadingSettingsUseCase>(),
            scope = scope,
        )
    }
}
