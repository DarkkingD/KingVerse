package dev.kingverse.data.extension

import dev.kingverse.domain.extension.CheckApiVersionCompatibilityUseCase
import dev.kingverse.domain.extension.ExtensionRepository
import dev.kingverse.domain.extension.VerifyUpdateKeyPinningUseCase
import dev.kingverse.extensionsdk.ExtensionSdk
import org.koin.core.qualifier.named
import org.koin.dsl.module

/** Module Koin de la couche data pour la feature Extensions (02_Architecture.md §5). */
val extensionDataModule = module {
    single<ExtensionRepository> { ExtensionRepositoryImpl(get(), get(), get()) }
    single { ExtensionLocalDataSource(get(), get(named("io"))) }
    single { ExtensionRegistry() }
    single { PackageSignatureVerifier() }
    single { VerifyUpdateKeyPinningUseCase() }
    single { ExtensionLoader(get(), get(), get(), get()) }
    single { CheckApiVersionCompatibilityUseCase(hostSupportedRange = ExtensionSdk.SUPPORTED_API_VERSIONS) }
}
