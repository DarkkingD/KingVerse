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
 * Extension de référence interne (06_Extensions.md §9 : *"Environnement de test local...
 * simulant le host pour valider permissions et conformité API"*).
 *
 * Implémente intégralement le contrat [ContentSource] avec des données 100% fictives,
 * générées localement — aucune donnée, URL ou logique issue d'un site tiers, conformément
 * au préambule de `06_Extensions.md`. Sert de :
 * 1. Preuve que le contrat d'API est implémentable tel quel par une extension tierce.
 * 2. Fixture stable pour les tests d'intégration du sandbox (`ExtensionLoader`,
 *    `PermissionGate`, `RateLimiter`) sans dépendre du réseau.
 *
 * Utilise volontairement [httpClient] pour au moins un appel, afin de valider que la
 * façade réseau contrôlée (permission gating + rate limiting) fonctionne de bout en bout
 * même pour une extension dont les données sont par ailleurs statiques.
 */
class ReferenceContentSource(private val httpClient: SourceHttpClient) : ContentSource {

    override val id: String = "kingverse-reference"
    override val name: String = "KingVerse Reference Extension"
    override val language: String = "en"
    override val apiVersion: Int = ExtensionSdk.HOST_API_VERSION

    private val series = listOf(
        SeriesDetail(
            id = "ref-series-1",
            title = "Chroniques de Référence",
            description = "Série de démonstration utilisée pour valider le contrat ContentSource.",
            coverUrl = "https://picsum.photos/seed/kingverse-ref-series-1/400/600",
            status = SourceSeriesStatus.ONGOING,
            tags = listOf("démonstration", "action"),
        ),
    )

    private val chaptersBySeries = mapOf(
        "ref-series-1" to (1..3).map { number ->
            ChapterRef(
                id = "ref-series-1-ch-$number",
                seriesId = "ref-series-1",
                chapterNumber = number.toDouble(),
                title = "Chapitre $number",
                publishedAtEpochMillis = null,
            )
        },
    )

    override suspend fun search(query: String, page: Int): SearchResult {
        // Validation de bout en bout du sandbox réseau : un appel factice passe bien par
        // permission gating + rate limiting, même si le résultat réel vient des fixtures.
        httpClient.get(url = "https://reference.kingverse.invalid/search?q=$query&page=$page")

        val matches = series.filter { it.title.contains(query, ignoreCase = true) || query.isBlank() }
        return SearchResult(
            items = matches.map { SeriesRef(id = it.id, title = it.title, coverUrl = it.coverUrl) },
            page = page,
            hasNextPage = false,
        )
    }

    override suspend fun getSeriesDetail(seriesId: String): SeriesDetail =
        series.firstOrNull { it.id == seriesId }
            ?: error("Reference extension: unknown seriesId=$seriesId")

    override suspend fun getChapterList(seriesId: String): List<ChapterRef> =
        chaptersBySeries[seriesId].orEmpty()

    override suspend fun getPageList(chapterId: String): List<PageRef> =
        (0 until PAGES_PER_REFERENCE_CHAPTER).map { index ->
            PageRef(index = index, imageUrl = "https://picsum.photos/seed/kingverse-$chapterId-$index/1200/1800")
        }

    private companion object {
        const val PAGES_PER_REFERENCE_CHAPTER = 8
    }
}
