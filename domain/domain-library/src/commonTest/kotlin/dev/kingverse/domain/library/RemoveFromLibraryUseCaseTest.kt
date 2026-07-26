package dev.kingverse.domain.library

import dev.kingverse.core.common.KvResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private class RemovalRecordingMangaRepository : MangaRepository {
    val removed = mutableListOf<String>()

    override fun observeLibrary(): Flow<List<LibraryEntry>> = flowOf(emptyList())
    override suspend fun refreshSeries(sourceId: String, mangaId: String): KvResult<Manga> =
        error("not used in this test")
    override suspend fun addToLibrary(manga: Manga): KvResult<Unit> = KvResult.Success(Unit)

    override suspend fun removeFromLibrary(mangaId: String): KvResult<Unit> {
        removed += mangaId
        return KvResult.Success(Unit)
    }

    override suspend fun checkForNewChapters(mangaId: String, sourceId: String, remoteSeriesId: String): KvResult<Int> =
        error("not used in this test")
    override suspend fun markNewChaptersSeen(mangaId: String): KvResult<Unit> = error("not used in this test")
}

class RemoveFromLibraryUseCaseTest {

    @Test
    fun `invoke delegates to repository and returns success`() = runTest {
        val repository = RemovalRecordingMangaRepository()
        val useCase = RemoveFromLibraryUseCase(repository)

        val result = useCase("manga-1")

        assertTrue(result is KvResult.Success)
        assertEquals(listOf("manga-1"), repository.removed)
    }
}
