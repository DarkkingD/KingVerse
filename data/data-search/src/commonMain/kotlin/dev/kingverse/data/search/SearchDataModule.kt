package dev.kingverse.data.search

import dev.kingverse.domain.search.GroupSearchResultsUseCase
import dev.kingverse.domain.search.SearchRepository
import org.koin.core.qualifier.named
import org.koin.dsl.module

/** Module Koin de la couche data pour la feature Recherche (02_Architecture.md §5). */
val searchDataModule = module {
    single<SearchRepository> { SearchRepositoryImpl(get(), get(), get(), get(), get(named("io"))) }
    single { SearchHistoryLocalDataSource(get(), get(named("io"))) }
    single { GroupSearchResultsUseCase() }
}
