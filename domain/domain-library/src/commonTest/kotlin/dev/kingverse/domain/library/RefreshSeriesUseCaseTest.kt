package dev.kingverse.domain.library

import dev.kingverse.core.common.KvError
import dev.kingverse.core.common.KvResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private class FakeRefreshableMangaRepository(private val result: KvResult<Manga>) : MangaRepository {
    var lastSourceId: String? = null
    var lastMangaId: String? = null

    override fun observeLibrary(): Flow<List<LibraryEntry>> = flowOf(emptyList())

    override suspend fun refreshSeries(sourceId: String, mangaId: String): KvResult<Manga> {
        lastSourceId = sourceId
        lastMangaId = mangaId
        return result
    }

    override suspend fun addToLibrary(manga: Manga): KvResult<Unit> = error("not used in this test")
    override suspend fun removeFromLibrary(mangaId: String): KvResult<Unit> = error("not used in this test")
    override suspend fun checkForNewChapters(mangaId: String, sourceId: String, remoteSeriesId: String): KvResult<Int> =
        error("not used in this test")
    override suspend fun markNewChaptersSeen(mangaId: String): KvResult<Unit> = error("not used in this test")
}

class RefreshSeriesUseCaseTest {

    private val manga = Manga(
        id = "src:r1", sourceId = "src", remoteId = "r1", title = "Title",
        coverUrl = null, coverLocalPath = null, description = "Refreshed",
        status = MangaStatus.ONGOING, lastMetadataSync = 123L,
    )

    @Test
    fun `invoke forwards sourceId and remote series id to the repository`() = runTest {
        val repository = FakeRefreshableMangaRepository(KvResult.Success(manga))
        val useCase = RefreshSeriesUseCase(repository)

        val result = useCase("src", "r1")

        assertEquals("src", repository.lastSourceId)
        assertEquals("r1", repository.lastMangaId)
        assertTrue(result is KvResult.Success)
        assertEquals(manga, result.value)
    }

    @Test
    fun `invoke returns the repository failure as-is`() = runTest {
        val failure = KvResult.Failure(KvError.ExtensionError(message = "boom", extensionId = "src"))
        val useCase = RefreshSeriesUseCase(FakeRefreshableMangaRepository(failure))

        val result = useCase("src", "r1")

        assertTrue(result is KvResult.Failure)
    }
}
