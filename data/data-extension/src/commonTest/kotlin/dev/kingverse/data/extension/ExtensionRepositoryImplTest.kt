package dev.kingverse.data.extension

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import dev.kingverse.core.common.KvError
import dev.kingverse.core.common.KvResult
import dev.kingverse.core.database.KingVerseDatabase
import dev.kingverse.domain.extension.CheckApiVersionCompatibilityUseCase
import dev.kingverse.domain.extension.Extension
import dev.kingverse.domain.extension.ExtensionStatus
import dev.kingverse.domain.extension.VerifyUpdateKeyPinningUseCase
import dev.kingverse.extensionsdk.ExtensionSdk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Teste le rechargement des extensions au démarrage (`ensureAllExtensionsLoaded` /
 * `ensureReloaded`) — bug réel corrigé : seule l'extension bundlée était rechargée dans
 * l'`ExtensionRegistry` (en mémoire) à chaque démarrage, laissant toute extension du
 * catalogue ou installée manuellement invisible pour la recherche/le sandbox après un
 * redémarrage, bien que toujours listée "Active" en base.
 */
private class RecordingManualExtensionLoader : ManualExtensionLoader {
    val loadFromPathCalls = mutableListOf<String>()
    var nextResult: KvResult<Extension> = KvResult.Failure(KvError.Unknown(message = "not configured"))

    override suspend fun installFromFile(): KvResult<ManualExtensionInstall> = error("not used in this test")

    override suspend fun loadFromPath(path: String): KvResult<Extension> {
        loadFromPathCalls += path
        return nextResult
    }
}

private fun inMemoryDatabase(): KingVerseDatabase {
    val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
    KingVerseDatabase.Schema.create(driver)
    return KingVerseDatabase(driver)
}

private fun sampleExtension(id: String) = Extension(
    id = id,
    name = "Extension $id",
    version = "1.0.0",
    apiVersion = ExtensionSdk.HOST_API_VERSION,
    permissions = emptySet(),
    status = ExtensionStatus.ACTIVE,
)

class ExtensionRepositoryImplTest {

    @Test
    fun `a catalog-installed extension is reloaded into the registry on a fresh startup`() = runTest {
        val localDataSource = ExtensionLocalDataSource(inMemoryDatabase(), Dispatchers.Unconfined)
        val registry = ExtensionRegistry()
        val checkApiVersion = CheckApiVersionCompatibilityUseCase(hostSupportedRange = ExtensionSdk.SUPPORTED_API_VERSIONS)
        val loader = ExtensionLoader(registry, checkApiVersion, PackageSignatureVerifier(), VerifyUpdateKeyPinningUseCase())

        // Simule une extension du catalogue déjà installée lors d'une session précédente :
        // présente en base, mais le registre (purement en mémoire) est vide sur ce nouveau
        // process, exactement comme après un redémarrage réel de l'app.
        localDataSource.upsert(sampleExtension("kingverse-reference-2"))
        assertTrue(!registry.isRegistered("kingverse-reference-2"))

        val repository = ExtensionRepositoryImpl(
            localDataSource, registry, loader, FixtureExtensionCatalogDataSource(), RecordingManualExtensionLoader(),
        )

        repository.observeExtensions().first() // déclenche onStart -> ensureAllExtensionsLoaded()

        assertTrue(registry.isRegistered("kingverse-reference-2"))
    }

    @Test
    fun `a manually installed extension is reloaded from its persisted path on a fresh startup`() = runTest {
        val localDataSource = ExtensionLocalDataSource(inMemoryDatabase(), Dispatchers.Unconfined)
        val registry = ExtensionRegistry()
        val checkApiVersion = CheckApiVersionCompatibilityUseCase(hostSupportedRange = ExtensionSdk.SUPPORTED_API_VERSIONS)
        val loader = ExtensionLoader(registry, checkApiVersion, PackageSignatureVerifier(), VerifyUpdateKeyPinningUseCase())
        val manualLoader = RecordingManualExtensionLoader().apply {
            nextResult = KvResult.Success(sampleExtension("manual-1"))
        }

        localDataSource.upsert(sampleExtension("manual-1"))
        localDataSource.setLocalFilePath("manual-1", "/fake/path/manual-1.jar")

        val repository = ExtensionRepositoryImpl(
            localDataSource, registry, loader, FixtureExtensionCatalogDataSource(), manualLoader,
        )

        repository.observeExtensions().first()

        assertEquals(listOf("/fake/path/manual-1.jar"), manualLoader.loadFromPathCalls)
    }

    @Test
    fun `a manually installed extension that fails to reload is marked as errored, not left silently active`() = runTest {
        val localDataSource = ExtensionLocalDataSource(inMemoryDatabase(), Dispatchers.Unconfined)
        val registry = ExtensionRegistry()
        val checkApiVersion = CheckApiVersionCompatibilityUseCase(hostSupportedRange = ExtensionSdk.SUPPORTED_API_VERSIONS)
        val loader = ExtensionLoader(registry, checkApiVersion, PackageSignatureVerifier(), VerifyUpdateKeyPinningUseCase())
        val manualLoader = RecordingManualExtensionLoader().apply {
            nextResult = KvResult.Failure(KvError.ParsingError(message = "fichier déplacé/supprimé"))
        }

        localDataSource.upsert(sampleExtension("manual-1"))
        localDataSource.setLocalFilePath("manual-1", "/fake/path/manual-1.jar")

        val repository = ExtensionRepositoryImpl(
            localDataSource, registry, loader, FixtureExtensionCatalogDataSource(), manualLoader,
        )

        repository.observeExtensions().first()

        val persisted = localDataSource.observeAll().first().single { it.id == "manual-1" }
        assertEquals(ExtensionStatus.ERROR, persisted.status)
    }

    @Test
    fun `re-enabling a toggled-off extension reloads it into the registry`() = runTest {
        val localDataSource = ExtensionLocalDataSource(inMemoryDatabase(), Dispatchers.Unconfined)
        val registry = ExtensionRegistry()
        val checkApiVersion = CheckApiVersionCompatibilityUseCase(hostSupportedRange = ExtensionSdk.SUPPORTED_API_VERSIONS)
        val loader = ExtensionLoader(registry, checkApiVersion, PackageSignatureVerifier(), VerifyUpdateKeyPinningUseCase())
        localDataSource.upsert(sampleExtension("kingverse-reference-2"))
        val repository = ExtensionRepositoryImpl(
            localDataSource, registry, loader, FixtureExtensionCatalogDataSource(), RecordingManualExtensionLoader(),
        )
        repository.observeExtensions().first() // recharge l'extension bundlée + kingverse-reference-2 (déjà "Active" en base)
        assertTrue(registry.isRegistered("kingverse-reference-2")) // vérifie le pré-requis du test

        repository.setEnabled("kingverse-reference-2", false)
        assertTrue(!registry.isRegistered("kingverse-reference-2"))

        repository.setEnabled("kingverse-reference-2", true)

        assertTrue(registry.isRegistered("kingverse-reference-2"))
    }
}
