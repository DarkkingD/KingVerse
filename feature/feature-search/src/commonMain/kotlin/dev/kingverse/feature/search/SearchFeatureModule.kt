package dev.kingverse.feature.search

import dev.kingverse.domain.search.ClearRecentSearchesUseCase
import dev.kingverse.domain.search.ObserveRecentSearchesUseCase
import dev.kingverse.domain.search.ObserveSearchableSourcesUseCase
import dev.kingverse.domain.search.RecordSearchUseCase
import dev.kingverse.domain.search.SearchAcrossSourcesUseCase
import kotlinx.coroutines.CoroutineScope
import org.koin.dsl.module

/**
 * Module Koin de la feature Recherche (02_Architecture.md §5).
 *
 * N'enregistre pas [dev.kingverse.domain.library.AddToLibraryUseCase] : déjà fourni par
 * `libraryFeatureModule`, systématiquement chargé par les deux applications hôtes — le
 * redéclarer ici provoquerait un conflit de définition Koin (même type, même scope).
 */
val searchFeatureModule = module {
    factory { SearchAcrossSourcesUseCase(get()) }
    factory { ObserveSearchableSourcesUseCase(get()) }
    factory { ObserveRecentSearchesUseCase(get()) }
    factory { RecordSearchUseCase(get()) }
    factory { ClearRecentSearchesUseCase(get()) }
    factory { (scope: CoroutineScope) -> SearchViewModel(get(), get(), get(), get(), get(), get(), scope) }
}
