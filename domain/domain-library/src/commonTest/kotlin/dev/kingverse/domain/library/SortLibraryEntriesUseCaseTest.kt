package dev.kingverse.domain.library

import kotlin.test.Test
import kotlin.test.assertEquals

class SortLibraryEntriesUseCaseTest {

    private val useCase = SortLibraryEntriesUseCase()

    private fun entry(title: String, addedAt: Long, status: MangaStatus = MangaStatus.UNKNOWN) = LibraryEntry(
        manga = Manga(
            id = title, sourceId = "src", remoteId = title, title = title,
            coverUrl = null, coverLocalPath = null, description = null,
            status = status, lastMetadataSync = 0L,
        ),
        addedAt = addedAt,
    )

    @Test
    fun `sorts alphabetically ignoring case`() {
        val entries = listOf(entry("zeta", 1L), entry("Alpha", 2L))

        val result = useCase(entries, LibrarySortOrder.TITLE_ASC)

        assertEquals(listOf("Alpha", "zeta"), result.map { it.manga.title })
    }

    @Test
    fun `sorts by most recently added first`() {
        val entries = listOf(entry("old", addedAt = 1L), entry("new", addedAt = 100L))

        val result = useCase(entries, LibrarySortOrder.RECENTLY_ADDED)

        assertEquals(listOf("new", "old"), result.map { it.manga.title })
    }

    @Test
    fun `filters out entries not matching the selected statuses`() {
        val entries = listOf(
            entry("ongoing", 1L, MangaStatus.ONGOING),
            entry("completed", 2L, MangaStatus.COMPLETED),
        )

        val result = useCase(entries, LibrarySortOrder.TITLE_ASC, LibraryFilter(statuses = setOf(MangaStatus.ONGOING)))

        assertEquals(listOf("ongoing"), result.map { it.manga.title })
    }

    @Test
    fun `an empty filter keeps every entry`() {
        val entries = listOf(entry("a", 1L, MangaStatus.ONGOING), entry("b", 2L, MangaStatus.HIATUS))

        val result = useCase(entries, LibrarySortOrder.TITLE_ASC, LibraryFilter())

        assertEquals(2, result.size)
    }
}
