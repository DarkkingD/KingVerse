package dev.kingverse.darkking1.parser

import dev.kingverse.darkking1.utils.HttpUtils
import dev.kingverse.extensionsdk.ChapterRef
import dev.kingverse.extensionsdk.PageRef
import dev.kingverse.extensionsdk.SeriesDetail
import dev.kingverse.extensionsdk.SeriesRef
import dev.kingverse.extensionsdk.SourceSeriesStatus
import org.jsoup.Jsoup
import org.jsoup.nodes.Element

/**
 * Beaucoup de sites de scan francophones (ScanManga, MangasOrigines, RaijinScans,
 * SolarisScans, SushiScan, PhenixScans...) tournent sur le thème WordPress "Madara",
 * qui expose une structure HTML très reconnaissable et largement documentée dans
 * l'écosystème des lecteurs manga open source (classes `.page-item-detail`,
 * `.summary_image img`, `.wp-manga-chapter`, etc.).
 *
 * Ces helpers sont un point de départ générique — les sélecteurs exacts varient
 * légèrement d'un site à l'autre (personnalisations de thème). Chaque classe dans
 * sources/ doit vérifier/adapter ces sélecteurs avec les vraies pages avant usage
 * en production ; rien ici n'est garanti fonctionner tel quel.
 *
 * Si un site ne correspond pas au thème Madara (API JSON custom, thème différent...),
 * ignore ce helper et écris un parsing dédié dans la classe de la source concernée.
 */
object MadaraHtmlParser {

    /** Sélecteur typique Madara pour une carte de résultat de recherche. */
    private const val SEARCH_RESULT_ITEM = "div.c-tabs-item__content, div.page-item-detail"

    fun parseSearchResults(html: String, baseUrl: String): List<SeriesRef> {
        val doc = Jsoup.parse(html)
        return doc.select(SEARCH_RESULT_ITEM).mapNotNull { item ->
            val linkEl = item.selectFirst("a[href]") ?: return@mapNotNull null
            val href = linkEl.attr("href")
            val title = item.selectFirst("h3, h4, .post-title")?.text()?.trim()
                ?: linkEl.attr("title").ifBlank { null }
                ?: return@mapNotNull null
            val cover = item.selectFirst("img")?.let { extractImageUrl(it) }

            SeriesRef(
                id = slugFromUrl(href),
                title = title,
                coverUrl = cover?.let { HttpUtils.resolve(baseUrl, it) },
            )
        }
    }

    fun parseChapterList(html: String, seriesId: String): List<ChapterRef> {
        val doc = Jsoup.parse(html)
        return doc.select("li.wp-manga-chapter, .listing-chapters_wrap li").mapNotNull { item ->
            val linkEl = item.selectFirst("a[href]") ?: return@mapNotNull null
            val chapterTitle = linkEl.text().trim()
            val chapterNumber = Regex("""(\d+(\.\d+)?)""")
                .find(chapterTitle)?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0

            ChapterRef(
                id = slugFromUrl(linkEl.attr("href")),
                seriesId = seriesId,
                chapterNumber = chapterNumber,
                title = chapterTitle,
                publishedAtEpochMillis = null, // à brancher sur DateParser.parseFrenchRelative(...)
            )
        }
    }

    /**
     * Fiche détail d'une série (§2 : description, statut, tags). Sélecteurs génériques du
     * thème Madara — comme pour [parseSearchResults]/[parseChapterList], à vérifier
     * contre les vraies pages avant usage en production (voir le README du module).
     */
    fun parseSeriesDetail(html: String, seriesId: String, baseUrl: String): SeriesDetail {
        val doc = Jsoup.parse(html)
        val title = doc.selectFirst("div.post-title h1, h1.entry-title")?.text()?.trim() ?: seriesId
        val description = doc.selectFirst("div.summary__content, div.description-summary")?.text()?.trim()
        val cover = doc.selectFirst("div.summary_image img")?.let { extractImageUrl(it) }
        val statusText = doc.selectFirst(
            "div.post-content_item:contains(Status) + div.summary-content, .post-status .summary-content",
        )?.text()?.trim().orEmpty()
        val tags = doc.select("div.genres-content a").mapNotNull { it.text().trim().ifBlank { null } }

        return SeriesDetail(
            id = seriesId,
            title = title,
            description = description,
            coverUrl = cover?.let { HttpUtils.resolve(baseUrl, it) },
            status = parseMadaraStatus(statusText),
            tags = tags,
        )
    }

    /**
     * Liste des images d'un chapitre (§3), dans l'ordre du DOM. Les thèmes Madara
     * rendent généralement chaque page comme un `<img>` dans `div.reading-content` — même
     * lazy-load `data-src`/`data-lazy-src` que pour les couvertures, voir [extractImageUrl].
     */
    fun parsePageList(html: String, baseUrl: String): List<PageRef> {
        val doc = Jsoup.parse(html)
        return doc.select("div.reading-content img, div.page-break img")
            .mapIndexedNotNull { index, img ->
                val url = extractImageUrl(img)?.trim()?.ifBlank { null } ?: return@mapIndexedNotNull null
                PageRef(index = index, imageUrl = HttpUtils.resolve(baseUrl, url))
            }
    }

    /** Texte libre ("OnGoing", "Completed"...) -> statut normalisé du SDK. */
    private fun parseMadaraStatus(text: String): SourceSeriesStatus = when {
        text.contains("ongoing", ignoreCase = true) -> SourceSeriesStatus.ONGOING
        text.contains("completed", ignoreCase = true) || text.contains("terminé", ignoreCase = true) ->
            SourceSeriesStatus.COMPLETED
        text.contains("hiatus", ignoreCase = true) || text.contains("pause", ignoreCase = true) ->
            SourceSeriesStatus.HIATUS
        else -> SourceSeriesStatus.UNKNOWN
    }

    /** Les thèmes Madara font souvent du lazy-load : l'URL réelle est dans data-src. */
    private fun extractImageUrl(img: Element): String? =
        img.attr("data-src").ifBlank { null }
            ?: img.attr("data-lazy-src").ifBlank { null }
            ?: img.attr("src").ifBlank { null }

    /** Extrait un identifiant exploitable depuis une URL de type .../manga/<slug>/ */
    private fun slugFromUrl(url: String): String =
        url.trimEnd('/').substringAfterLast('/')
}
