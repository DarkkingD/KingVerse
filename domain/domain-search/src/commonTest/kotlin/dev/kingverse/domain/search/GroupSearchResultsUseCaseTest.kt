package dev.kingverse.domain.search

import kotlin.test.Test
import kotlin.test.assertEquals

/** Vérifie le regroupement des résultats de recherche par titre normalisé (US-A1). */
class GroupSearchResultsUseCaseTest {

    private val useCase = GroupSearchResultsUseCase()

    private fun hit(sourceId: String, title: String, remoteId: String = "$sourceId-$title") = SourceSearchHit(
        sourceId = sourceId,
        sourceName = "Source $sourceId",
        sourceLanguage = "en",
        remoteSeriesId = remoteId,
        title = title,
        coverUrl = null,
    )

    @Test
    fun `hits from different sources with the same normalized title are grouped`() {
        val result = useCase(
            listOf(
                hit(sourceId = "src-a", title = "One Piece"),
                hit(sourceId = "src-b", title = "ONE PIECE!"),
            ),
        )

        assertEquals(1, result.size)
        assertEquals(2, result.single().matches.size)
    }

    @Test
    fun `hits with distinct titles are not grouped`() {
        val result = useCase(
            listOf(
                hit(sourceId = "src-a", title = "One Piece"),
                hit(sourceId = "src-a", title = "Naruto"),
            ),
        )

        assertEquals(2, result.size)
    }

    @Test
    fun `results are sorted alphabetically by display title`() {
        val result = useCase(
            listOf(
                hit(sourceId = "src-a", title = "Zeta"),
                hit(sourceId = "src-a", title = "Alpha"),
            ),
        )

        assertEquals(listOf("Alpha", "Zeta"), result.map { it.displayTitle })
    }

    @Test
    fun `empty input produces empty output`() {
        assertEquals(emptyList(), useCase(emptyList()))
    }
}
