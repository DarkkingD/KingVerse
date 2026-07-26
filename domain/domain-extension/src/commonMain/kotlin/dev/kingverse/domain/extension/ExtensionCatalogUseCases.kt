package dev.kingverse.domain.extension

import dev.kingverse.core.common.KvResult
import kotlinx.coroutines.flow.Flow

/** Expose le flux réactif des extensions disponibles au catalogue. */
class ObserveExtensionCatalogUseCase(private val repository: ExtensionCatalogRepository) {
    operator fun invoke(): Flow<List<CatalogEntry>> = repository.observeCatalog()
}

/** Installe une extension depuis le catalogue (06_Extensions.md §6, §8). */
class InstallExtensionFromCatalogUseCase(private val repository: ExtensionCatalogRepository) {
    suspend operator fun invoke(catalogEntryId: String): KvResult<Unit> = repository.installFromCatalog(catalogEntryId)
}

/** Installe une extension depuis un fichier choisi manuellement (développement/test local). */
class InstallExtensionFromFileUseCase(private val repository: ExtensionCatalogRepository) {
    suspend operator fun invoke(): KvResult<Unit> = repository.installFromFile()
}
