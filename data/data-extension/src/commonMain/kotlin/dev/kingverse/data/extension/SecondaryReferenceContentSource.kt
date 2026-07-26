package dev.kingverse.data.extension

import dev.kingverse.extensionsdk.ChapterRef
import dev.kingverse.extensionsdk.ContentSource
import dev.kingverse.extensionsdk.ExtensionSdk
import dev.kingverse.extensionsdk.PageRef
import dev.kingverse.extensionsdk.SearchResult
import dev.kingverse.extensionsdk.SeriesDetail
import dev.kingverse.extensionsdk.SeriesRef
import dev.kingverse.extensionsdk.SourceHttpClient
import dev.kingverse.extensionsdk.SourceSeriesStatus

/**
 * Deuxième extension de démonstration, installable depuis le catalogue (contrairement à
 * [ReferenceContentSource], bundlée dès le premier lancement) — voir
 * `FixtureExtensionCatalogDataSource`. Sert deux buts :
 * 1. Preuve que le dépôt d'extensions (06_Extensions.md §8) fonctionne de bout en bout
 *    avec une vraie vérification de signature, pas seulement l'extension bundlée.
 * 2. Une fois installée, donne enfin à la Recherche multi-sources (`feature-search`)
 *    une deuxième source réelle à agréger — jusqu'ici, une seule extension n'existait
 *    jamais qu'en un seul exemplaire (`kingverse-reference`).
 *
 * Données 100% fictives, aucune logique ni URL issue d'un site tiers (00_Vision.md §8).
 * Un titre partagé avec `ReferenceContentSource` ("Chroniques de Référence") permet de
 * vérifier visuellement le regroupement par titre normalisé une fois les deux sources
 * actives ; un second titre lui est exclusif.
 */
class SecondaryReferenceContentSource(private val httpClient: SourceHttpClient) : ContentSource {

    override val id: String = "kingverse-reference-2"
    override val name: String = "KingVerse Reference Extension 2"
    override val language: String = "fr"
    override val apiVersion: Int = ExtensionSdk.HOST_API_VERSION

    private val series = listOf(
        SeriesDetail(
            id = "ref2-series-1",
            title = "Chroniques de Référence",
            description = "Même série que l'extension bundlée, vue depuis une deuxième source.",
            coverUrl = "https://picsum.photos/seed/kingverse-ref2-series-1/400/600",
            status = SourceSeriesStatus.ONGOING,
            tags = listOf("démonstration", "catalogue"),
        ),
        SeriesDetail(
            id = "ref2-series-2",
            title = "Légendes du Second Dépôt",
            description = "Série exclusive à cette extension, pour tester la recherche multi-sources.",
            coverUrl = "https://picsum.photos/seed/kingverse-ref2-series-2/400/600",
            status = SourceSeriesStatus.ONGOING,
            tags = listOf("démonstration"),
        ),
    )

    private val chaptersBySeries = series.associate { detail ->
        detail.id to (1..2).map { number ->
            ChapterRef(
                id = "${detail.id}-ch-$number",
                seriesId = detail.id,
                chapterNumber = number.toDouble(),
                title = "Chapitre $number",
                publishedAtEpochMillis = null,
            )
        }
    }

    override suspend fun search(query: String, page: Int): SearchResult {
        httpClient.get(url = "https://reference2.kingverse.invalid/search?q=$query&page=$page")

        val matches = series.filter { it.title.contains(query, ignoreCase = true) || query.isBlank() }
        return SearchResult(
            items = matches.map { SeriesRef(id = it.id, title = it.title, coverUrl = it.coverUrl) },
            page = page,
            hasNextPage = false,
        )
    }

    override suspend fun getSeriesDetail(seriesId: String): SeriesDetail =
        series.firstOrNull { it.id == seriesId }
            ?: error("Secondary reference extension: unknown seriesId=$seriesId")

    override suspend fun getChapterList(seriesId: String): List<ChapterRef> =
        chaptersBySeries[seriesId].orEmpty()

    override suspend fun getPageList(chapterId: String): List<PageRef> =
        (0 until PAGES_PER_CHAPTER).map { index ->
            PageRef(index = index, imageUrl = "https://picsum.photos/seed/kingverse-$chapterId-$index/1200/1800")
        }

    private companion object {
        const val PAGES_PER_CHAPTER = 6
    }
}
