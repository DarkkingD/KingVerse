package dev.kingverse.data.search

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import dev.kingverse.core.database.KingVerseDatabase
import dev.kingverse.data.extension.ExtensionRegistry
import dev.kingverse.domain.extension.Extension
import dev.kingverse.domain.extension.ExtensionRepository
import dev.kingverse.domain.extension.ExtensionStatus
import dev.kingverse.domain.search.GroupSearchResultsUseCase
import dev.kingverse.domain.search.SearchFilter
import dev.kingverse.extensionsdk.ChapterRef
import dev.kingverse.extensionsdk.ContentSource
import dev.kingverse.extensionsdk.PageRef
import dev.kingverse.extensionsdk.SearchResult
import dev.kingverse.extensionsdk.SeriesDetail
import dev.kingverse.extensionsdk.SeriesRef
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Teste l'agrégation multi-sources de bout en bout (US-A1) : plusieurs vraies instances
 * [ContentSource] fictives (contrôlables en délai/erreur), un vrai [ExtensionRegistry], et
 * une vraie base SQLDelight en mémoire pour l'historique — seul [ExtensionRepository] est
 * doublé, pour piloter directement la liste de sources actives sans dépendre de
 * `data-extension`.
 */
private class FakeExtensionRepository(private val extensions: List<Extension>) : ExtensionRepository {
    override fun observeExtensions(): Flow<List<Extension>> = flowOf(extensions)
    override suspend fun setEnabled(extensionId: String, enabled: Boolean) = error("not used in this test")
    override suspend fun uninstall(extensionId: String) = error("not used in this test")
}

private class FakeContentSource(
    override val id: String,
    override val name: String,
    override val language: String,
    private val delayMillis: Long = 0,
    private val resultTitles: List<String> = emptyList(),
    private val shouldThrow: Boolean = false,
) : ContentSource {
    override val apiVersion: Int = 1

    override suspend fun search(query: String, page: Int): SearchResult {
        if (delayMillis > 0) delay(delayMillis)
        if (shouldThrow) error("simulated source failure")
        return SearchResult(
            items = resultTitles.map { title -> SeriesRef(id = "$id-$title", title = title, coverUrl = null) },
            page = page,
            hasNextPage = false,
        )
    }

    override suspend fun getSeriesDetail(seriesId: String): SeriesDetail = error("not used in this test")
    override suspend fun getChapterList(seriesId: String): List<ChapterRef> = error("not used in this test")
    override suspend fun getPageList(chapterId: String): List<PageRef> = error("not used in this test")
}

private fun activeExtension(id: String, name: String) = Extension(
    id = id,
    name = name,
    version = "1.0",
    apiVersion = 1,
    permissions = emptySet(),
    status = ExtensionStatus.ACTIVE,
)

private fun inMemoryDatabase(): KingVerseDatabase {
    val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
    KingVerseDatabase.Schema.create(driver)
    return KingVerseDatabase(driver)
}

private fun buildRepository(
    extensions: List<Extension>,
    sources: List<ContentSource>,
    dispatcher: CoroutineDispatcher,
): SearchRepositoryImpl {
    val registry = ExtensionRegistry()
    sources.forEach { registry.register(it) }
    return SearchRepositoryImpl(
        extensionRepository = FakeExtensionRepository(extensions),
        extensionRegistry = registry,
        historyLocalDataSource = SearchHistoryLocalDataSource(inMemoryDatabase(), dispatcher),
        groupSearchResults = GroupSearchResultsUseCase(),
        ioDispatcher = dispatcher,
    )
}

class SearchRepositoryImplTest {

    @Test
    fun `aggregates matching results from multiple sources under the same title`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = buildRepository(
            extensions = listOf(activeExtension("a", "Source A"), activeExtension("b", "Source B")),
            sources = listOf(
                FakeContentSource(id = "a", name = "Source A", language = "en", resultTitles = listOf("One Piece")),
                FakeContentSource(id = "b", name = "Source B", language = "fr", resultTitles = listOf("One Piece")),
            ),
            dispatcher = dispatcher,
        )

        val results = repository.searchAcrossSources("one piece", SearchFilter()).last()

        assertEquals(1, results.size)
        assertEquals(2, results.single().matches.size)
    }

    @Test
    fun `a source stuck beyond the timeout is excluded without blocking the others`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = buildRepository(
            extensions = listOf(activeExtension("fast", "Fast"), activeExtension("slow", "Slow")),
            sources = listOf(
                FakeContentSource(id = "fast", name = "Fast", language = "en", resultTitles = listOf("Naruto")),
                FakeContentSource(id = "slow", name = "Slow", language = "en", delayMillis = 20_000, resultTitles = listOf("Naruto")),
            ),
            dispatcher = dispatcher,
        )

        val results = repository.searchAcrossSources("naruto", SearchFilter()).last()

        assertEquals(1, results.size)
        assertEquals(1, results.single().matches.size)
        assertEquals("fast", results.single().matches.single().sourceId)
    }

    @Test
    fun `a source that throws does not fail the whole search`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = buildRepository(
            extensions = listOf(activeExtension("ok", "OK"), activeExtension("broken", "Broken")),
            sources = listOf(
                FakeContentSource(id = "ok", name = "OK", language = "en", resultTitles = listOf("Bleach")),
                FakeContentSource(id = "broken", name = "Broken", language = "en", shouldThrow = true),
            ),
            dispatcher = dispatcher,
        )

        val results = repository.searchAcrossSources("bleach", SearchFilter()).last()

        assertEquals(1, results.size)
        assertEquals("Bleach", results.single().displayTitle)
    }

    @Test
    fun `filtering by source id only queries the selected source`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = buildRepository(
            extensions = listOf(activeExtension("a", "A"), activeExtension("b", "B")),
            sources = listOf(
                FakeContentSource(id = "a", name = "A", language = "en", resultTitles = listOf("Title")),
                FakeContentSource(id = "b", name = "B", language = "en", resultTitles = listOf("Title")),
            ),
            dispatcher = dispatcher,
        )

        val results = repository.searchAcrossSources("title", SearchFilter(sourceIds = setOf("a"))).last()

        assertEquals(1, results.size)
        assertEquals("a", results.single().matches.single().sourceId)
    }

    @Test
    fun `an empty query result yields no aggregated results`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = buildRepository(
            extensions = listOf(activeExtension("a", "A")),
            sources = listOf(FakeContentSource(id = "a", name = "A", language = "en", resultTitles = emptyList())),
            dispatcher = dispatcher,
        )

        val results = repository.searchAcrossSources("nothing matches", SearchFilter()).last()

        assertTrue(results.isEmpty())
    }

    @Test
    fun `recording a search makes it appear in recent searches`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = buildRepository(extensions = emptyList(), sources = emptyList(), dispatcher = dispatcher)

        repository.recordSearch("one piece")

        assertTrue(repository.observeRecentSearches().first().contains("one piece"))
    }
}
