package dev.kingverse.feature.reader

import dev.kingverse.domain.reader.ComputePreloadWindowUseCase
import dev.kingverse.domain.reader.GetChapterPagesUseCase
import dev.kingverse.domain.reader.ObserveReadingSettingsUseCase
import dev.kingverse.domain.reader.SaveReadingProgressUseCase
import dev.kingverse.domain.reader.UpdateReadingSettingsUseCase
import kotlinx.coroutines.CoroutineScope
import org.koin.dsl.module

/**
 * Module Koin de la feature Lecteur (02_Architecture.md §5).
 * [ObserveReadingSettingsUseCase]/[UpdateReadingSettingsUseCase] sont enregistrées ici
 * (domaine `domain-reader`) mais consommées aussi bien par le lecteur lui-même que par
 * `feature-settings`, qui les édite.
 */
val readerFeatureModule = module {
    factory { GetChapterPagesUseCase(get()) }
    factory { SaveReadingProgressUseCase(get()) }
    factory { ComputePreloadWindowUseCase() }
    factory { ObserveReadingSettingsUseCase(get()) }
    factory { UpdateReadingSettingsUseCase(get()) }
    factory { (chapterId: String, scope: CoroutineScope) ->
        ReaderViewModel(
            chapterId = chapterId,
            getChapterPages = get(),
            saveReadingProgress = get(),
            computePreloadWindow = get(),
            pageLoader = get(),
            repository = get(),
            observeReadingSettings = get(),
            scope = scope,
        )
    }
}
