package dev.kingverse.data.extension

import dev.kingverse.core.common.KvError
import dev.kingverse.core.common.KvResult
import dev.kingverse.domain.extension.CatalogEntry
import dev.kingverse.domain.extension.ExtensionCatalogRepository
import dev.kingverse.domain.extension.ExtensionStatus
import kotlinx.coroutines.flow.Flow

/**
 * Implémentation du dépôt d'extensions (06_Extensions.md §8). Orchestre deux étapes déjà
 * réelles et indépendantes : la vérification cryptographique du package
 * ([ExtensionLoader.installFromRepository]) puis, seulement si elle réussit, le
 * chargement en sandbox et l'enregistrement ([ExtensionLoader.loadFromCatalog]) — jamais
 * l'inverse, conformément à 09_Security.md §3 (fail-safe par défaut).
 */
class ExtensionCatalogRepositoryImpl(
    private val catalogDataSource: FixtureExtensionCatalogDataSource,
    private val extensionLoader: ExtensionLoader,
    private val extensionLocalDataSource: ExtensionLocalDataSource,
    private val manualExtensionLoader: ManualExtensionLoader,
) : ExtensionCatalogRepository {

    override fun observeCatalog(): Flow<List<CatalogEntry>> = catalogDataSource.observeCatalog()

    override suspend fun installFromCatalog(catalogEntryId: String): KvResult<Unit> {
        return try {
            val manifest = catalogDataSource.manifestFor(catalogEntryId)
            val preparedPackage = catalogDataSource.preparedPackageFor(catalogEntryId)
            val contentSourceFactory = catalogDataSource.contentSourceFactoryFor(catalogEntryId)
            if (manifest == null || preparedPackage == null || contentSourceFactory == null) {
                return KvResult.Failure(
                    KvError.ExtensionError(message = "Extension inconnue du catalogue : $catalogEntryId", extensionId = catalogEntryId),
                )
            }

            val pinnedFingerprint = extensionLocalDataSource.getPinnedKeyFingerprint(catalogEntryId)
            when (
                val result = extensionLoader.installFromRepository(
                    packagePayload = preparedPackage.payload,
                    signatureBase64 = preparedPackage.signatureBase64,
                    publicKeyBase64 = preparedPackage.publicKeyBase64,
                    pinnedKeyFingerprint = pinnedFingerprint,
                )
            ) {
                is InstallResult.Rejected -> KvResult.Failure(
                    KvError.ExtensionError(message = result.reason, extensionId = catalogEntryId),
                )
                is InstallResult.Accepted -> {
                    val extension = extensionLoader.loadFromCatalog(manifest, contentSourceFactory)
                    extensionLocalDataSource.upsert(extension)
                    extensionLocalDataSource.setPinnedKeyFingerprint(catalogEntryId, result.newPinnedKeyFingerprint)
                    if (extension.status == ExtensionStatus.ERROR) {
                        KvResult.Failure(
                            KvError.ExtensionError(message = "Version d'API incompatible avec le host.", extensionId = catalogEntryId),
                        )
                    } else {
                        KvResult.Success(Unit)
                    }
                }
            }
        } catch (t: Throwable) {
            // Filet de sécurité (02_Architecture.md §8) : une erreur d'écriture en base
            // (disque plein, verrou DB) pendant l'installation ne doit jamais faire
            // planter l'app — jusqu'ici cette fonction pouvait lever une exception non
            // gérée jusqu'au ViewModel, contrairement à ExtensionRepositoryImpl qui
            // applique déjà ce filet.
            KvResult.Failure(KvError.StorageError(message = t.message ?: "Échec de l'installation depuis le catalogue", cause = t))
        }
    }

    override suspend fun installFromFile(): KvResult<Unit> = try {
        val result = manualExtensionLoader.installFromFile()
        if (result is KvResult.Failure) {
            result
        } else {
            val install = (result as KvResult.Success<ManualExtensionInstall>).value
            extensionLocalDataSource.upsert(install.extension)
            // Persisté pour que ExtensionRepositoryImpl.ensureReloaded puisse recharger
            // cette extension au prochain démarrage — sans ça, elle redevient invisible
            // pour la recherche/le sandbox dès que le process redémarre, bien que
            // toujours listée "Active" en base (bug réel corrigé ici).
            extensionLocalDataSource.setLocalFilePath(install.extension.id, install.filePath)
            if (install.extension.status == ExtensionStatus.ERROR) {
                KvResult.Failure(
                    KvError.ExtensionError(message = "Version d'API incompatible avec le host.", extensionId = install.extension.id),
                )
            } else {
                KvResult.Success(Unit)
            }
        }
    } catch (t: Throwable) {
        KvResult.Failure(KvError.StorageError(message = t.message ?: "Échec de l'installation depuis un fichier", cause = t))
    }
}
