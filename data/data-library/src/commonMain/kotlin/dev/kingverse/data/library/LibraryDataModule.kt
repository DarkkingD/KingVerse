package dev.kingverse.data.library

import dev.kingverse.domain.library.CollectionRepository
import dev.kingverse.domain.library.MangaRepository
import org.koin.core.qualifier.named
import org.koin.dsl.module

/**
 * Module Koin de la couche data pour la feature Bibliothèque (02_Architecture.md §5).
 * NB : [ExtensionGateway] utilise ici [FixtureExtensionGateway] tant que le sandbox
 * d'extensions réel n'est pas câblé (Phase 2, voir 13_Roadmap.md) — voir le KDoc de
 * [FixtureExtensionGateway] pour le détail du crash au lancement que ce binding évite.
 */
val libraryDataModule = module {
    single<MangaRepository> { MangaRepositoryImpl(get(), get()) }
    single { MangaLocalDataSource(get(), get(named("io"))) }
    single<ExtensionGateway> { FixtureExtensionGateway() }
    single<CollectionRepository> { CollectionRepositoryImpl(get(), get(named("io"))) }
}
