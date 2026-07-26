package dev.kingverse.feature.reader

import dev.kingverse.domain.reader.ComputePreloadWindowUseCase
import dev.kingverse.domain.reader.GetChapterPagesUseCase
import dev.kingverse.domain.reader.ImportLocalFileUseCase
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
    factory<GetChapterPagesUseCase> { GetChapterPagesUseCase(get()) }
    factory<SaveReadingProgressUseCase> { SaveReadingProgressUseCase(get()) }
    factory<ComputePreloadWindowUseCase> { ComputePreloadWindowUseCase() }
    factory<ObserveReadingSettingsUseCase> { ObserveReadingSettingsUseCase(get()) }
    factory<UpdateReadingSettingsUseCase> { UpdateReadingSettingsUseCase(get()) }
    // Manquait dans le round précédent : koinGet<ImportLocalFileUseCase>() levait donc
    // une NoDefinitionFoundException dès le premier clic sur "Importer un fichier",
    // faisant planter l'app (aucun binding Koin trouvé pour ce type).
    factory<ImportLocalFileUseCase> { ImportLocalFileUseCase(get()) }
    factory { (chapterId: String, nextChapterId: String?, scope: CoroutineScope) ->
        ReaderViewModel(
            chapterId = chapterId,
            getChapterPages = get(),
            saveReadingProgress = get(),
            computePreloadWindow = get(),
            pageLoader = get(),
            repository = get(),
            observeReadingSettings = get(),
            scope = scope,
            nextChapterId = nextChapterId,
        )
    }
}
