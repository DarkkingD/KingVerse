package dev.kingverse.data.extension

import dev.kingverse.core.network.ExtensionHttpClient
import dev.kingverse.domain.extension.CheckApiVersionCompatibilityUseCase
import dev.kingverse.domain.extension.ExtensionCatalogRepository
import dev.kingverse.domain.extension.ExtensionRepository
import dev.kingverse.domain.extension.VerifyUpdateKeyPinningUseCase
import dev.kingverse.extensionsdk.ExtensionSdk
import org.koin.core.qualifier.named
import org.koin.dsl.module

/**
 * Module Koin de la couche data pour la feature Extensions (02_Architecture.md §5).
 *
 * N'enregistre pas [ManualExtensionLoader] : binding spécifique par plateforme
 * (`DesktopManualExtensionLoader` vs `AndroidManualExtensionLoader`), fourni par le
 * module de plateforme de chaque application hôte — même principe que
 * `BackgroundDownloadScheduler` dans `data-download`.
 */
val extensionDataModule = module {
    single<ExtensionRepository> { ExtensionRepositoryImpl(get(), get(), get(), get(), get()) }
    single<ExtensionCatalogRepository> { ExtensionCatalogRepositoryImpl(get(), get(), get(), get()) }
    single { FixtureExtensionCatalogDataSource() }
    single { ExtensionLocalDataSource(get(), get(named("io"))) }
    single { ExtensionRegistry() }
    single { PackageSignatureVerifier() }
    single { VerifyUpdateKeyPinningUseCase() }
    single { ExtensionLoader(get(), get(), get(), get(), get<ExtensionHttpClient>()::fetch) }
    single { CheckApiVersionCompatibilityUseCase(hostSupportedRange = ExtensionSdk.SUPPORTED_API_VERSIONS) }
}
