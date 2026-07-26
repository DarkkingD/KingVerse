package dev.kingverse.domain.library

import dev.kingverse.core.common.KvResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Double de test in-memory respectant le contrat [MangaRepository].
 * Évite tout framework de mocking pour rester 100% multiplateforme (12_Coding_Standards.md §7).
 */
private class FakeMangaRepository(
    private val library: List<LibraryEntry> = emptyList(),
) : MangaRepository {
    override fun observeLibrary(): Flow<List<LibraryEntry>> = flowOf(library)
    override suspend fun refreshSeries(sourceId: String, mangaId: String): KvResult<Manga> =
        error("not used in this test")
    override suspend fun addToLibrary(manga: Manga): KvResult<Unit> = KvResult.Success(Unit)
    override suspend fun removeFromLibrary(mangaId: String): KvResult<Unit> = KvResult.Success(Unit)
    override suspend fun checkForNewChapters(mangaId: String, sourceId: String, remoteSeriesId: String): KvResult<Int> =
        error("not used in this test")
    override suspend fun markNewChaptersSeen(mangaId: String): KvResult<Unit> = error("not used in this test")
}

private fun sampleManga(id: String) = Manga(
    id = id,
    sourceId = "src-1",
    remoteId = "remote-$id",
    title = "Sample $id",
    coverUrl = null,
    coverLocalPath = null,
    description = null,
    status = MangaStatus.ONGOING,
    lastMetadataSync = 0L,
)

class GetLibraryUseCaseTest {

    @Test
    fun `invoke returns empty list when library is empty`() = runTest {
        val useCase = GetLibraryUseCase(FakeMangaRepository(emptyList()))

        val result = useCase().let { flow ->
            var emitted: List<LibraryEntry>? = null
            flow.collect { emitted = it }
            emitted
        }

        assertEquals(emptyList(), result)
    }

    @Test
    fun `invoke returns entries provided by repository`() = runTest {
        val entry = LibraryEntry(manga = sampleManga("m1"), addedAt = 123L)
        val useCase = GetLibraryUseCase(FakeMangaRepository(listOf(entry)))

        val result = useCase().let { flow ->
            var emitted: List<LibraryEntry>? = null
            flow.collect { emitted = it }
            emitted
        }

        assertEquals(listOf(entry), result)
    }
}
