package dev.kingverse.darkking1.sources

import dev.kingverse.darkking1.parser.MadaraHtmlParser
import dev.kingverse.darkking1.utils.HttpUtils
import dev.kingverse.extensionsdk.ChapterRef
import dev.kingverse.extensionsdk.ContentSource
import dev.kingverse.extensionsdk.ExtensionSdk
import dev.kingverse.extensionsdk.PageRef
import dev.kingverse.extensionsdk.SearchResult
import dev.kingverse.extensionsdk.SeriesDetail
import dev.kingverse.extensionsdk.SeriesRef
import dev.kingverse.extensionsdk.SourceHttpClient

/**
 * Source KingVerse pour AsuraScans (https://asuracomic.net).
 *
 * ⚠️ URL de base NON vérifiée — placeholder à corriger avant utilisation.
 * ATTENTION : le AsuraScans le plus connu publie en anglais, pas en français (language ci-dessous mis à "en" en conséquence). Si tu vises une team francophone homonyme, remplace ce domaine.
 *
 * Générée à partir du template officiel d'extension KingVerse. Le squelette
 * compile mais les 4 fonctions parseXxx() restent des TODO() tant que le vrai
 * format HTML/JSON de AsuraScans n'a pas été vérifié à la main (ouvrir le site,
 * inspecter le DOM ou les requêtes réseau).
 *
 * Rappel : le constructeur DOIT garder exactement cette forme (SourceHttpClient)
 * — c'est ce que l'app instancie par réflexion.
 */
class AsuraScansSource(private val httpClient: SourceHttpClient) : ContentSource {

    override val id = "asura-scans"
    override val name = "AsuraScans"
    override val language = "en"
    override val apiVersion = ExtensionSdk.HOST_API_VERSION

    private val baseUrl = "https://asuracomic.net"

    // --- 1. RECHERCHE ---
    override suspend fun search(query: String, page: Int): SearchResult {
        val url = "$baseUrl/?" + HttpUtils.buildQuery(
            mapOf("s" to query, "page" to page.toString())
        )
        val response = httpClient.get(url)
        val items = parseSearchResults(response.body)
        return SearchResult(
            items = items,
            page = page,
            hasNextPage = items.isNotEmpty(),
        )
    }

    // --- 2. DÉTAIL D'UNE SÉRIE ---
    override suspend fun getSeriesDetail(seriesId: String): SeriesDetail {
        val response = httpClient.get("$baseUrl/manga/$seriesId/")
        return parseSeriesDetail(response.body, seriesId)
    }

    // --- 3. LISTE DES CHAPITRES ---
    override suspend fun getChapterList(seriesId: String): List<ChapterRef> {
        val response = httpClient.get("$baseUrl/manga/$seriesId/")
        return parseChapterList(response.body, seriesId)
    }

    // --- 4. PAGES D'UN CHAPITRE ---
    override suspend fun getPageList(chapterId: String): List<PageRef> {
        val response = httpClient.get("$baseUrl/$chapterId/")
        return parsePageList(response.body)
    }

    // --- Parsing ---
    // Point de départ : MadaraHtmlParser (utils partagés, thème WordPress "Madara"
    // très répandu chez les sites de scan FR). Vérifie que les sélecteurs collent
    // vraiment à AsuraScans avant de faire confiance à ce parsing en prod.

    private fun parseSearchResults(body: String): List<SeriesRef> =
        MadaraHtmlParser.parseSearchResults(body, baseUrl)

    private fun parseSeriesDetail(body: String, seriesId: String): SeriesDetail {
        TODO(
            "Parser la fiche série de AsuraScans ici. Exemple de valeur de retour :\n" +
            "SeriesDetail(id = seriesId, title = \"...\", description = \"...\", " +
            "coverUrl = \"...\", status = SourceSeriesStatus.ONGOING, tags = listOf(\"action\"))"
        )
    }

    private fun parseChapterList(body: String, seriesId: String): List<ChapterRef> =
        MadaraHtmlParser.parseChapterList(body, seriesId)

    private fun parsePageList(body: String): List<PageRef> {
        TODO(
            "Parser la liste des pages d'un chapitre AsuraScans ici. Exemple :\n" +
            "body.split(\",\").mapIndexed { index, url -> PageRef(index = index, imageUrl = url) }"
        )
    }
}
