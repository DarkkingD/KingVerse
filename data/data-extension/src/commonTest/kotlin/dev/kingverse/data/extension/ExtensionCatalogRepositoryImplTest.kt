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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Double de test : ne dépend d'aucun vrai fichier disque, résultat piloté par le test. */
private class FakeManualExtensionLoader(
    private val installResult: KvResult<ManualExtensionInstall>,
) : ManualExtensionLoader {
    override suspend fun installFromFile(): KvResult<ManualExtensionInstall> = installResult
    override suspend fun loadFromPath(path: String): KvResult<Extension> = error("not used in this test")
}

private val NOT_USED_IN_THIS_TEST =
    FakeManualExtensionLoader(KvResult.Failure(KvError.Unknown(message = "not used in this test")))

/**
 * Teste le dépôt d'extensions de bout en bout (06_Extensions.md §8) : aucun double —
 * vraie génération de clés RSA ([FixtureExtensionCatalogDataSource]), vrai
 * [ExtensionLoader], vrai [ExtensionRegistry], et une vraie base SQLDelight en mémoire
 * pour la persistance (même pattern que `data-search/SearchRepositoryImplTest`).
 */
private fun inMemoryDatabase(): KingVerseDatabase {
    val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
    KingVerseDatabase.Schema.create(driver)
    return KingVerseDatabase(driver)
}

private fun buildRepository(
    manualExtensionLoader: ManualExtensionLoader = NOT_USED_IN_THIS_TEST,
): Triple<ExtensionCatalogRepositoryImpl, ExtensionRegistry, ExtensionLocalDataSource> {
    val registry = ExtensionRegistry()
    val checkApiVersion = CheckApiVersionCompatibilityUseCase(hostSupportedRange = ExtensionSdk.SUPPORTED_API_VERSIONS)
    val loader = ExtensionLoader(registry, checkApiVersion, PackageSignatureVerifier(), VerifyUpdateKeyPinningUseCase())
    val localDataSource = ExtensionLocalDataSource(inMemoryDatabase(), kotlinx.coroutines.Dispatchers.Unconfined)
    val repository = ExtensionCatalogRepositoryImpl(FixtureExtensionCatalogDataSource(), loader, localDataSource, manualExtensionLoader)
    return Triple(repository, registry, localDataSource)
}

class ExtensionCatalogRepositoryImplTest {

    @Test
    fun `installing an unknown catalog entry fails explicitly`() = runTest {
        val (repository, _, _) = buildRepository()

        val result = repository.installFromCatalog("does-not-exist")

        assertTrue(result is KvResult.Failure)
    }

    @Test
    fun `installing a valid catalog entry registers it and persists it as active`() = runTest {
        val (repository, registry, localDataSource) = buildRepository()

        val result = repository.installFromCatalog("kingverse-reference-2")

        assertTrue(result is KvResult.Success)
        assertTrue(registry.isRegistered("kingverse-reference-2"))
        assertTrue(localDataSource.getPinnedKeyFingerprint("kingverse-reference-2") != null)
    }

    @Test
    fun `reinstalling with the same signer succeeds again`() = runTest {
        val (repository, _, _) = buildRepository()
        repository.installFromCatalog("kingverse-reference-2")

        val result = repository.installFromCatalog("kingverse-reference-2")

        assertTrue(result is KvResult.Success)
    }

    @Test
    fun `a changed pinned key is rejected on the next install`() = runTest {
        val (repository, registry, localDataSource) = buildRepository()
        repository.installFromCatalog("kingverse-reference-2")
        localDataSource.setPinnedKeyFingerprint("kingverse-reference-2", "a-different-fingerprint")
        registry.unregister("kingverse-reference-2")

        val result = repository.installFromCatalog("kingverse-reference-2")

        assertTrue(result is KvResult.Failure)
        assertTrue(!registry.isRegistered("kingverse-reference-2"))
    }

    @Test
    fun `observeCatalog exposes the fixture entry`() = runTest {
        val (repository, _, _) = buildRepository()

        val entries = repository.observeCatalog()
        var size = -1
        entries.collect { size = it.size }

        assertEquals(1, size)
    }

    @Test
    fun `installFromFile persists a successfully loaded extension`() = runTest {
        val loadedExtension = Extension(
            id = "manual-1",
            name = "Manual Extension",
            version = "1.0.0",
            apiVersion = ExtensionSdk.HOST_API_VERSION,
            permissions = emptySet(),
            status = ExtensionStatus.ACTIVE,
        )
        val (repository, _, localDataSource) = buildRepository(
            manualExtensionLoader = FakeManualExtensionLoader(
                KvResult.Success(ManualExtensionInstall(loadedExtension, "/path/to/manual-1.jar")),
            ),
        )

        val result = repository.installFromFile()

        assertTrue(result is KvResult.Success)
        assertTrue(localDataSource.observeAll().first().any { it.id == "manual-1" })
        assertEquals("/path/to/manual-1.jar", localDataSource.getLocalFilePath("manual-1"))
    }

    @Test
    fun `installFromFile propagates a failure from the loader`() = runTest {
        val (repository, _, localDataSource) = buildRepository(
            manualExtensionLoader = FakeManualExtensionLoader(
                KvResult.Failure(KvError.Unknown(message = "fichier invalide")),
            ),
        )

        val result = repository.installFromFile()

        assertTrue(result is KvResult.Failure)
        assertTrue(localDataSource.observeAll().first().isEmpty())
    }
}
