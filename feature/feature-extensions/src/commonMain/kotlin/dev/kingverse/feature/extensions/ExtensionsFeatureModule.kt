package dev.kingverse.feature.extensions

import dev.kingverse.domain.extension.InstallExtensionFromCatalogUseCase
import dev.kingverse.domain.extension.InstallExtensionFromFileUseCase
import dev.kingverse.domain.extension.ListExtensionsUseCase
import dev.kingverse.domain.extension.ObserveExtensionCatalogUseCase
import dev.kingverse.domain.extension.ToggleExtensionUseCase
import dev.kingverse.domain.extension.UninstallExtensionUseCase
import kotlinx.coroutines.CoroutineScope
import org.koin.dsl.module

/** Module Koin de la feature Extensions (02_Architecture.md §5). */
val extensionsFeatureModule = module {
    factory { ListExtensionsUseCase(get()) }
    factory { ToggleExtensionUseCase(get()) }
    factory { UninstallExtensionUseCase(get()) }
    factory { ObserveExtensionCatalogUseCase(get()) }
    factory { InstallExtensionFromCatalogUseCase(get()) }
    factory { InstallExtensionFromFileUseCase(get()) }
    factory { (scope: CoroutineScope) -> ExtensionsViewModel(get(), get(), get(), get(), get(), get(), scope) }
}
