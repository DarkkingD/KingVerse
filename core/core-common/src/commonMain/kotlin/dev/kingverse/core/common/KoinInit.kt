package dev.kingverse.core.common

import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module

/**
 * Point d'agrégation unique des modules Koin, appelé par `app-android` et `app-desktop`
 * (02_Architecture.md §5). Chaque application hôte fournit ses modules spécifiques
 * (drivers, contexte Android...) via [platformModules] et les fait suivre ici.
 */
fun initKoin(platformModules: List<Module>, featureModules: List<Module>) {
    startKoin {
        modules(coreCommonModule, *platformModules.toTypedArray(), *featureModules.toTypedArray())
    }
}

/** Qualifiers de dispatchers nommés, partagés par toutes les couches data. */
val coreCommonModule = module {
    single(named("io")) { kotlinx.coroutines.Dispatchers.IO }
    single(named("default")) { kotlinx.coroutines.Dispatchers.Default }
    single(named("main")) { kotlinx.coroutines.Dispatchers.Main }
}
