package dev.kingverse.domain.reader

import dev.kingverse.core.common.KvResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private class RecordingReaderRepository : ReaderRepository {
    var markedAsRead: String? = null

    override suspend fun getChapterList(mangaId: String, sourceId: String, remoteSeriesId: String): KvResult<List<ReaderChapter>> = error("unused")
    override suspend fun getChapter(chapterId: String): KvResult<ReaderChapter> = error("unused")
    override suspend fun getPages(chapterId: String): KvResult<List<ChapterPage>> = error("unused")
    override fun observeProgress(chapterId: String): Flow<ReadingProgress?> = flowOf(null)
    override suspend fun saveProgress(progress: ReadingProgress): KvResult<Unit> = KvResult.Success(Unit)

    override suspend fun markAsRead(chapterId: String): KvResult<Unit> {
        markedAsRead = chapterId
        return KvResult.Success(Unit)
    }
}

/** Vérifie la règle de marquage "lu" : dernière page + >90% de hauteur visible (04_Reader.md §7). */
class SaveReadingProgressUseCaseTest {

    @Test
    fun `marks as read when last page is visible above 90 percent`() = runTest {
        val repository = RecordingReaderRepository()
        val useCase = SaveReadingProgressUseCase(repository)

        useCase.maybeMarkAsRead(chapterId = "c1", pageIndex = 19, totalPages = 20, visibleHeightRatio = 0.95f)

        assertTrue(repository.markedAsRead == "c1")
    }

    @Test
    fun `does not mark as read when not on last page`() = runTest {
        val repository = RecordingReaderRepository()
        val useCase = SaveReadingProgressUseCase(repository)

        useCase.maybeMarkAsRead(chapterId = "c1", pageIndex = 5, totalPages = 20, visibleHeightRatio = 0.99f)

        assertFalse(repository.markedAsRead == "c1")
    }

    @Test
    fun `does not mark as read when visible ratio is below threshold`() = runTest {
        val repository = RecordingReaderRepository()
        val useCase = SaveReadingProgressUseCase(repository)

        useCase.maybeMarkAsRead(chapterId = "c1", pageIndex = 19, totalPages = 20, visibleHeightRatio = 0.5f)

        assertFalse(repository.markedAsRead == "c1")
    }
}
