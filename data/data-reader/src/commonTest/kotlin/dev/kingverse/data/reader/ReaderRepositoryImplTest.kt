package dev.kingverse.data.reader

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import dev.kingverse.core.common.KvResult
import dev.kingverse.core.database.KingVerseDatabase
import dev.kingverse.data.extension.ExtensionRegistry
import dev.kingverse.domain.reader.ChapterPage
import dev.kingverse.domain.reader.LocalFileRepository
import dev.kingverse.domain.reader.PageSource
import dev.kingverse.domain.reader.ReaderChapter
import dev.kingverse.extensionsdk.ChapterRef
import dev.kingverse.extensionsdk.ContentSource
import dev.kingverse.extensionsdk.PageRef
import dev.kingverse.extensionsdk.SearchResult
import dev.kingverse.extensionsdk.SeriesDetail
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Teste le routage des chapitres distants (Phase 2, 13_Roadmap.md §3-4) : une vraie
 * instance [ContentSource] fictive (contrôlable) et un vrai [ExtensionRegistry] — même
 * esprit que `SearchRepositoryImplTest` (`data-search`). Les fichiers locaux/fixtures ne
 * sont pas ré-exercés ici (déjà couverts par les tests d'intégration manuels du Reader
 * Engine, aucune régression touchée par ce changement).
 */
private class FakeLocalFileRepository : LocalFileRepository {
    override suspend fun pickAndOpenFile(): KvResult<ReaderChapter> = error("not used in this test")
    override suspend fun getChapter(chapterId: String): ReaderChapter? = null
    override suspend fun getPages(chapterId: String): List<ChapterPage> = error("not used in this test")
    override suspend fun readPageBytes(chapterId: String, pageIndex: Int): KvResult<ByteArray> = error("not used in this test")
    override fun isLocalChapter(chapterId: String): Boolean = false
}

private class FakeContentSource(
    override val id: String,
    private val chapters: List<ChapterRef> = emptyList(),
    private val pagesByChapterId: Map<String, List<PageRef>> = emptyMap(),
    private val shouldThrowOnPages: Boolean = false,
) : ContentSource {
    override val name: String = id
    override val language: String = "fr"
    override val apiVersion: Int = 1

    override suspend fun search(query: String, page: Int): SearchResult = error("not used in this test")
    override suspend fun getSeriesDetail(seriesId: String): SeriesDetail = error("not used in this test")
    override suspend fun getChapterList(seriesId: String): List<ChapterRef> = chapters
    override suspend fun getPageList(chapterId: String): List<PageRef> {
        if (shouldThrowOnPages) error("simulated source failure")
        return pagesByChapterId[chapterId].orEmpty()
    }
}

private fun inMemoryDatabase(): KingVerseDatabase {
    val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
    KingVerseDatabase.Schema.create(driver)
    return KingVerseDatabase(driver)
}

private fun buildRepository(registry: ExtensionRegistry): ReaderRepositoryImpl {
    val database = inMemoryDatabase()
    return ReaderRepositoryImpl(
        fixtures = FixtureChapterProvider(),
        progressLocalDataSource = ReadingProgressLocalDataSource(database, Dispatchers.Unconfined),
        database = database,
        localFiles = FakeLocalFileRepository(),
        extensionRegistry = registry,
        remoteChapters = RemoteChapterRegistry(),
    )
}

class ReaderRepositoryImplTest {

    @Test
    fun `getChapterList maps chapter refs from the real extension into prefixed reader chapters`() = runTest {
        val registry = ExtensionRegistry()
        registry.register(
            FakeContentSource(
                id = "src-a",
                chapters = listOf(ChapterRef(id = "ch-1", seriesId = "series-1", chapterNumber = 1.0, title = "Début", publishedAtEpochMillis = null)),
            ),
        )
        val repository = buildRepository(registry)

        val result = repository.getChapterList(mangaId = "src-a:series-1", sourceId = "src-a", remoteSeriesId = "series-1")

        assertTrue(result is KvResult.Success)
        val chapter = result.value.single()
        assertEquals("remote:src-a:ch-1", chapter.id)
        assertEquals("src-a:series-1", chapter.mangaId)
        assertEquals("Début", chapter.title)
    }

    @Test
    fun `getChapterList fails explicitly when the extension is not registered`() = runTest {
        val repository = buildRepository(ExtensionRegistry())

        val result = repository.getChapterList(mangaId = "missing:series-1", sourceId = "missing", remoteSeriesId = "series-1")

        assertTrue(result is KvResult.Failure)
    }

    @Test
    fun `getChapter and getPages fetch and cache real pages from the extension`() = runTest {
        val registry = ExtensionRegistry()
        registry.register(
            FakeContentSource(
                id = "src-a",
                chapters = listOf(ChapterRef(id = "ch-1", seriesId = "series-1", chapterNumber = 1.0, title = null, publishedAtEpochMillis = null)),
                pagesByChapterId = mapOf("ch-1" to listOf(PageRef(index = 0, imageUrl = "https://example.invalid/1.jpg"), PageRef(index = 1, imageUrl = "https://example.invalid/2.jpg"))),
            ),
        )
        val repository = buildRepository(registry)
        repository.getChapterList(mangaId = "src-a:series-1", sourceId = "src-a", remoteSeriesId = "series-1")

        val chapterResult = repository.getChapter("remote:src-a:ch-1")
        val pagesResult = repository.getPages("remote:src-a:ch-1")

        assertTrue(chapterResult is KvResult.Success)
        assertEquals(2, chapterResult.value.totalPages)
        assertTrue(pagesResult is KvResult.Success)
        assertEquals(
            listOf(PageSource.Remote("https://example.invalid/1.jpg"), PageSource.Remote("https://example.invalid/2.jpg")),
            pagesResult.value.map(ChapterPage::source),
        )
    }

    @Test
    fun `getPages fails explicitly when the extension throws while fetching pages`() = runTest {
        val registry = ExtensionRegistry()
        registry.register(FakeContentSource(id = "src-a", shouldThrowOnPages = true))
        val repository = buildRepository(registry)

        val result = repository.getPages("remote:src-a:ch-1")

        assertTrue(result is KvResult.Failure)
    }
}
