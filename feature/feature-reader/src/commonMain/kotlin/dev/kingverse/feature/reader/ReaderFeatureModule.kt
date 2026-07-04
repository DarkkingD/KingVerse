package dev.kingverse.feature.reader

import dev.kingverse.domain.reader.ComputePreloadWindowUseCase
import dev.kingverse.domain.reader.GetChapterPagesUseCase
import dev.kingverse.domain.reader.SaveReadingProgressUseCase
import kotlinx.coroutines.CoroutineScope
import org.koin.dsl.module

/** Module Koin de la feature Lecteur (02_Architecture.md §5). */
val readerFeatureModule = module {
    factory { GetChapterPagesUseCase(get()) }
    factory { SaveReadingProgressUseCase(get()) }
    factory { ComputePreloadWindowUseCase() }
    factory { (chapterId: String, scope: CoroutineScope) ->
        ReaderViewModel(
            chapterId = chapterId,
            getChapterPages = get(),
            saveReadingProgress = get(),
            computePreloadWindow = get(),
            pageLoader = get(),
            repository = get(),
            scope = scope,
        )
    }
}
