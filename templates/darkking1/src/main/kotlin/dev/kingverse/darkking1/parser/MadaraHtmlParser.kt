package dev.kingverse.darkking1.parser

import dev.kingverse.darkking1.utils.HttpUtils
import dev.kingverse.extensionsdk.ChapterRef
import dev.kingverse.extensionsdk.SeriesRef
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

    /** Les thèmes Madara font souvent du lazy-load : l'URL réelle est dans data-src. */
    private fun extractImageUrl(img: Element): String? =
        img.attr("data-src").ifBlank { null }
            ?: img.attr("data-lazy-src").ifBlank { null }
            ?: img.attr("src").ifBlank { null }

    /** Extrait un identifiant exploitable depuis une URL de type .../manga/<slug>/ */
    private fun slugFromUrl(url: String): String =
        url.trimEnd('/').substringAfterLast('/')
}
