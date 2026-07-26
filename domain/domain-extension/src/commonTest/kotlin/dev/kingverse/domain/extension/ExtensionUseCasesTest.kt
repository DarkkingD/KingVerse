package dev.kingverse.domain.extension

import dev.kingverse.core.common.KvResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private class RecordingExtensionRepository(
    private val extensions: List<Extension> = emptyList(),
) : ExtensionRepository {
    var lastSetEnabled: Pair<String, Boolean>? = null
    var lastUninstalled: String? = null

    override fun observeExtensions(): Flow<List<Extension>> = flowOf(extensions)

    override suspend fun setEnabled(extensionId: String, enabled: Boolean): KvResult<Unit> {
        lastSetEnabled = extensionId to enabled
        return KvResult.Success(Unit)
    }

    override suspend fun uninstall(extensionId: String): KvResult<Unit> {
        lastUninstalled = extensionId
        return KvResult.Success(Unit)
    }
}

private fun sampleExtension(id: String) = Extension(
    id = id,
    name = "Extension $id",
    version = "1.0.0",
    apiVersion = 3,
    permissions = emptySet(),
    status = ExtensionStatus.ACTIVE,
)

class ExtensionUseCasesTest {

    @Test
    fun `ListExtensionsUseCase exposes the repository's extensions`() = runTest {
        val repository = RecordingExtensionRepository(listOf(sampleExtension("ext-1")))
        val useCase = ListExtensionsUseCase(repository)

        assertEquals(listOf(sampleExtension("ext-1")), useCase().let { flow -> var v: List<Extension>? = null; flow.collect { v = it }; v })
    }

    @Test
    fun `ToggleExtensionUseCase delegates enabled flag to the repository`() = runTest {
        val repository = RecordingExtensionRepository()
        val useCase = ToggleExtensionUseCase(repository)

        val result = useCase("ext-1", false)

        assertTrue(result is KvResult.Success)
        assertEquals("ext-1" to false, repository.lastSetEnabled)
    }

    @Test
    fun `UninstallExtensionUseCase delegates the extension id to the repository`() = runTest {
        val repository = RecordingExtensionRepository()
        val useCase = UninstallExtensionUseCase(repository)

        val result = useCase("ext-1")

        assertTrue(result is KvResult.Success)
        assertEquals("ext-1", repository.lastUninstalled)
    }
}
