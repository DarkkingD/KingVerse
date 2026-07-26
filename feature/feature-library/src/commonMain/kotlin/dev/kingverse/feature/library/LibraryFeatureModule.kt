package dev.kingverse.feature.library

import dev.kingverse.domain.library.AddMangaToCollectionUseCase
import dev.kingverse.domain.library.AddToLibraryUseCase
import dev.kingverse.domain.library.CheckForNewChaptersUseCase
import dev.kingverse.domain.library.CreateCollectionUseCase
import dev.kingverse.domain.library.DeleteCollectionUseCase
import dev.kingverse.domain.library.GetLibraryUseCase
import dev.kingverse.domain.library.MarkNewChaptersSeenUseCase
import dev.kingverse.domain.library.ObserveCollectionsUseCase
import dev.kingverse.domain.library.ObserveMangaInCollectionUseCase
import dev.kingverse.domain.library.RefreshSeriesUseCase
import dev.kingverse.domain.library.RemoveFromLibraryUseCase
import dev.kingverse.domain.library.SortLibraryEntriesUseCase
import dev.kingverse.domain.reader.GetChapterListUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import org.koin.dsl.module

/** Module Koin de la feature Bibliothèque (02_Architecture.md §5). */
val libraryFeatureModule = module {
    factory { GetLibraryUseCase(get()) }
    factory { RemoveFromLibraryUseCase(get()) }
    factory { AddToLibraryUseCase(get()) }
    factory { SortLibraryEntriesUseCase() }
    factory { CheckForNewChaptersUseCase(get()) }
    factory { MarkNewChaptersSeenUseCase(get()) }
    factory { (scope: CoroutineScope) -> LibraryViewModel(get(), get(), get(), get(), scope) }

    factory { ObserveCollectionsUseCase(get()) }
    factory { CreateCollectionUseCase(get()) }
    factory { DeleteCollectionUseCase(get()) }
    factory { AddMangaToCollectionUseCase(get()) }
    factory { ObserveMangaInCollectionUseCase(get()) }
    factory { (scope: CoroutineScope) -> CollectionsViewModel(get(), get(), get(), get(), get(), scope) }

    factory { RefreshSeriesUseCase(get()) }
    factory { GetChapterListUseCase(get()) }
    factory { (mangaId: String, scope: CoroutineScope) ->
        SeriesDetailViewModel(mangaId, get(), get(), get(), get(), scope)
    }
}

/** Scope de cycle de vie par défaut pour la feature, fourni si l'app hôte n'en injecte pas un dédié. */
internal fun defaultFeatureScope(): CoroutineScope = CoroutineScope(SupervisorJob())
