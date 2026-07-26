package dev.kingverse.data.library

import dev.kingverse.domain.library.CollectionRepository
import dev.kingverse.domain.library.MangaRepository
import org.koin.core.qualifier.named
import org.koin.dsl.module

/**
 * Module Koin de la couche data pour la feature Bibliothèque (02_Architecture.md §5).
 * [ExtensionGateway] est désormais branché sur le sandbox d'extensions réel via
 * [RegistryExtensionGateway] (Phase 2, voir 13_Roadmap.md §3-4).
 */
val libraryDataModule = module {
    single<MangaRepository> { MangaRepositoryImpl(get(), get(), get()) }
    single { MangaLocalDataSource(get(), get(named("io"))) }
    single<ExtensionGateway> { RegistryExtensionGateway(get()) }
    single<CollectionRepository> { CollectionRepositoryImpl(get(), get(named("io"))) }
}
