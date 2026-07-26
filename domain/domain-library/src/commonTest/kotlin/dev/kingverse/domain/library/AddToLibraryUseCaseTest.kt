package dev.kingverse.domain.library

import dev.kingverse.core.common.KvResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private class RecordingMangaRepository : MangaRepository {
    val added = mutableListOf<Manga>()

    override fun observeLibrary(): Flow<List<LibraryEntry>> = flowOf(emptyList())
    override suspend fun refreshSeries(sourceId: String, mangaId: String): KvResult<Manga> =
        error("not used in this test")

    override suspend fun addToLibrary(manga: Manga): KvResult<Unit> {
        added += manga
        return KvResult.Success(Unit)
    }

    override suspend fun removeFromLibrary(mangaId: String): KvResult<Unit> = KvResult.Success(Unit)
    override suspend fun checkForNewChapters(mangaId: String, sourceId: String, remoteSeriesId: String): KvResult<Int> =
        error("not used in this test")
    override suspend fun markNewChaptersSeen(mangaId: String): KvResult<Unit> = error("not used in this test")
}

class AddToLibraryUseCaseTest {

    @Test
    fun `invoke delegates to repository and returns success`() = runTest {
        val repository = RecordingMangaRepository()
        val useCase = AddToLibraryUseCase(repository)
        val manga = Manga(
            id = "m1", sourceId = "src", remoteId = "r1", title = "Title",
            coverUrl = null, coverLocalPath = null, description = null,
            status = MangaStatus.UNKNOWN, lastMetadataSync = 0L,
        )

        val result = useCase(manga)

        assertTrue(result is KvResult.Success)
        assertEquals(listOf(manga), repository.added)
    }
}
