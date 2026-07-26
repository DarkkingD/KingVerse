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
 * chargée dans le sandbox et persistée en base, **et recharge aussi toute extension du
 * catalogue ou installée manuellement qui était déjà active en base** — sans ceci
 * (bug réel corrigé ici), seule l'extension bundlée était rechargée à chaque démarrage :
 * une extension installée via le catalogue ou "Depuis un fichier" redevenait invisible
 * pour la recherche/le sandbox dès que le process redémarrait, tout en restant listée
 * "Active" en base (`ExtensionRegistry` est purement en mémoire, jamais persisté).
 */
class ExtensionRepositoryImpl(
    private val localDataSource: ExtensionLocalDataSource,
    private val registry: ExtensionRegistry,
    private val loader: ExtensionLoader,
    private val catalogDataSource: FixtureExtensionCatalogDataSource,
    private val manualExtensionLoader: ManualExtensionLoader,
) : ExtensionRepository {

    override fun observeExtensions(): Flow<List<Extension>> =
        localDataSource.observeAll()
            .onStart { ensureAllExtensionsLoaded() }
            .distinctUntilChanged()

    private suspend fun ensureAllExtensionsLoaded() {
        ensureBundledExtensionLoaded()
        localDataSource.selectAllOnce()
            .filter { it.id != BUNDLED_REFERENCE_ID && it.status == ExtensionStatus.ACTIVE }
            .forEach { extension -> ensureReloaded(extension) }
    }

    private fun ensureBundledExtensionLoaded() {
        if (!registry.isRegistered(BUNDLED_REFERENCE_ID)) {
            val extension = loader.loadBundledReferenceExtension()
            localDataSource.upsert(extension)
        }
    }

    /**
     * Recharge une extension déjà persistée mais absente du sandbox (redémarrage de
     * l'app). Deux origines possibles, essayées dans l'ordre :
     * 1. Une entrée connue du catalogue fixture — rechargeable uniquement à partir de
     *    son id (manifeste et fabrique de `ContentSource` déterministes, pas de fichier
     *    à relire).
     * 2. Un fichier `.jar` installé manuellement, dont le chemin a été persisté par
     *    `ExtensionCatalogRepositoryImpl.installFromFile` — rechargé via
     *    [ManualExtensionLoader.loadFromPath].
     *
     * Si ni l'un ni l'autre (extension orpheline, cas qui ne devrait pas se produire en
     * usage normal), l'extension reste simplement non enregistrée dans le sandbox : pas
     * de crash, elle échouera juste explicitement si l'utilisateur tente de l'utiliser.
     */
    private suspend fun ensureReloaded(extension: Extension) {
        if (registry.isRegistered(extension.id)) return

        val catalogManifest = catalogDataSource.manifestFor(extension.id)
        val catalogFactory = catalogDataSource.contentSourceFactoryFor(extension.id)
        if (catalogManifest != null && catalogFactory != null) {
            loader.loadFromCatalog(catalogManifest, catalogFactory)
            return
        }

        val localFilePath = localDataSource.getLocalFilePath(extension.id) ?: return
        val result = manualExtensionLoader.loadFromPath(localFilePath)
        if (result is KvResult.Failure) {
            localDataSource.setStatus(extension.id, ExtensionStatus.ERROR)
        }
    }

    override suspend fun setEnabled(extensionId: String, enabled: Boolean): KvResult<Unit> =
        try {
            val status = if (enabled) ExtensionStatus.ACTIVE else ExtensionStatus.DISABLED
            localDataSource.setStatus(extensionId, status)
            if (enabled) {
                localDataSource.selectAllOnce().firstOrNull { it.id == extensionId }?.let { ensureReloaded(it) }
            } else {
                registry.unregister(extensionId)
            }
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

    private companion object {
        const val BUNDLED_REFERENCE_ID = "kingverse-reference"
    }
}
