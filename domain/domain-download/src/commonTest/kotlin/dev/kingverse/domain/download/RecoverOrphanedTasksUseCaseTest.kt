package dev.kingverse.domain.download

import kotlin.test.Test
import kotlin.test.assertEquals

private fun sampleTask(id: String, status: DownloadStatus) = DownloadTask(
    id = id, chapterId = "ch-$id", mangaId = "manga-1", sourceId = "src-1",
    status = status, priority = 0, totalPages = 10, downloadedPages = 0,
    createdAtMillis = 0L,
)

/** Vérifie la règle de recouvrement au redémarrage (05_Downloads.md §9). */
class RecoverOrphanedTasksUseCaseTest {

    private val useCase = RecoverOrphanedTasksUseCase()

    @Test
    fun `running tasks are reset to queued`() {
        val tasks = listOf(sampleTask("1", DownloadStatus.RUNNING))

        val result = useCase(tasks)

        assertEquals(DownloadStatus.QUEUED, result.single().status)
    }

    @Test
    fun `non-running tasks are left untouched`() {
        val tasks = listOf(
            sampleTask("1", DownloadStatus.QUEUED),
            sampleTask("2", DownloadStatus.PAUSED),
            sampleTask("3", DownloadStatus.COMPLETED),
            sampleTask("4", DownloadStatus.FAILED),
            sampleTask("5", DownloadStatus.CANCELLED),
        )

        val result = useCase(tasks)

        assertEquals(tasks, result)
    }

    @Test
    fun `mixed list only affects running entries`() {
        val tasks = listOf(sampleTask("1", DownloadStatus.RUNNING), sampleTask("2", DownloadStatus.QUEUED))

        val result = useCase(tasks)

        assertEquals(DownloadStatus.QUEUED, result[0].status)
        assertEquals(DownloadStatus.QUEUED, result[1].status)
    }
}
