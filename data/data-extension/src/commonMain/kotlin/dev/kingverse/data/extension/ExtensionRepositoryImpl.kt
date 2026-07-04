package dev.kingverse.data.extension

import dev.kingverse.core.common.KvError
import dev.kingverse.core.common.KvResult
import dev.kingverse.domain.extension.Extension
import dev.kingverse.domain.extension.ExtensionRepository
import dev.kingverse.domain.extension.ExtensionStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.onStart

/**
 * Implémentation Phase 1 du contrat [ExtensionRepository] (02_Architecture.md §4).
 *
 * Au premier `observeExtensions()`, s'assure que l'extension de référence bundlée est
 * chargée dans le sandbox et persistée en base — idempotent (ré-exécuté à chaque
 * démarrage de l'app sans dupliquer la ligne, grâce à `INSERT OR REPLACE`).
 */
class ExtensionRepositoryImpl(
    private val localDataSource: ExtensionLocalDataSource,
    private val registry: ExtensionRegistry,
    private val loader: ExtensionLoader,
) : ExtensionRepository {

    override fun observeExtensions(): Flow<List<Extension>> =
        localDataSource.observeAll()
            .onStart { ensureBundledExtensionLoaded() }
            .distinctUntilChanged()

    private fun ensureBundledExtensionLoaded() {
        if (!registry.isRegistered("kingverse-reference")) {
            val extension = loader.loadBundledReferenceExtension()
            localDataSource.upsert(extension)
        }
    }

    override suspend fun setEnabled(extensionId: String, enabled: Boolean): KvResult<Unit> =
        try {
            val status = if (enabled) ExtensionStatus.ACTIVE else ExtensionStatus.DISABLED
            localDataSource.setStatus(extensionId, status)
            if (!enabled) registry.unregister(extensionId)
            KvResult.Success(Unit)
        } catch (t: Throwable) {
            KvResult.Failure(KvError.StorageError(message = t.message ?: "Failed to toggle extension", cause = t))
        }

    override suspend fun uninstall(extensionId: String): KvResult<Unit> =
        try {
            registry.unregister(extensionId)
            localDataSource.delete(extensionId)
            KvResult.Success(Unit)
        } catch (t: Throwable) {
            KvResult.Failure(KvError.StorageError(message = t.message ?: "Failed to uninstall extension", cause = t))
        }
}
