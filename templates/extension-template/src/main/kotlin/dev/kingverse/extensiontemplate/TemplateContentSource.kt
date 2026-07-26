package dev.kingverse.extensiontemplate

import dev.kingverse.extensionsdk.ChapterRef
import dev.kingverse.extensionsdk.ContentSource
import dev.kingverse.extensionsdk.ExtensionSdk
import dev.kingverse.extensionsdk.PageRef
import dev.kingverse.extensionsdk.SearchResult
import dev.kingverse.extensionsdk.SeriesDetail
import dev.kingverse.extensionsdk.SeriesRef
import dev.kingverse.extensionsdk.SourceHttpClient

/**
 * Prototype d'extension KingVerse — copie/renomme ce fichier, remplace les URLs et le
 * parsing par ceux de ta source réelle. Voir le README de ce module pour la procédure
 * de compilation/installation complète.
 *
 * Le constructeur DOIT avoir exactement cette forme (un seul argument [SourceHttpClient])
 * — c'est ce que `DesktopManualExtensionLoader` (côté app) instancie par réflexion.
 */
class TemplateContentSource(private val httpClient: SourceHttpClient) : ContentSource {

    // --- Identité de l'extension --- doit correspondre à META-INF/kingverse-extension.properties
    override val id = "ma-source"
    override val name = "Ma Source"
    override val language = "fr"
    override val apiVersion = ExtensionSdk.HOST_API_VERSION

    // --- 1. RECHERCHE ---
    // Appelée quand l'utilisateur tape une requête dans l'écran Recherche.
    // `page` commence à 1. `hasNextPage` dit à l'host s'il doit proposer "page suivante".
    override suspend fun search(query: String, page: Int): SearchResult {
        val response = httpClient.get("https://TON-API.example/search?q=$query&page=$page")
        val items = parseSearchResults(response.body)
        return SearchResult(
            items = items,
            page = page,
            hasNextPage = items.isNotEmpty(), // à adapter selon ce que ton API indique réellement
        )
    }

    // --- 2. DÉTAIL D'UNE SÉRIE ---
    // Appelée quand l'utilisateur ouvre la fiche d'une série trouvée par search().
    override suspend fun getSeriesDetail(seriesId: String): SeriesDetail {
        val response = httpClient.get("https://TON-API.example/series/$seriesId")
        return parseSeriesDetail(response.body, seriesId)
    }

    // --- 3. LISTE DES CHAPITRES ---
    // Appelée juste après getSeriesDetail(), pour peupler la liste de chapitres.
    override suspend fun getChapterList(seriesId: String): List<ChapterRef> {
        val response = httpClient.get("https://TON-API.example/series/$seriesId/chapters")
        return parseChapterList(response.body, seriesId)
    }

    // --- 4. PAGES D'UN CHAPITRE ---
    // Appelée quand l'utilisateur ouvre un chapitre dans le lecteur. Chaque PageRef doit
    // pointer vers une image accessible (URL directe).
    override suspend fun getPageList(chapterId: String): List<PageRef> {
        val response = httpClient.get("https://TON-API.example/chapters/$chapterId/pages")
        return parsePageList(response.body)
    }

    // --- Parsing : à écrire selon le format réel de ta source (JSON le plus souvent) ---

    private fun parseSearchResults(body: String): List<SeriesRef> {
        // Exemple pour une réponse JSON du type :
        // { "results": [ { "id": "123", "title": "Titre", "cover": "https://..." } ] }
        //
        // Utilise kotlinx.serialization ou org.json (à ajouter en dépendance) pour un
        // vrai parsing JSON. Ci-dessous : squelette à remplir.
        TODO("Parser le JSON/HTML de ta source ici — voir le commentaire ci-dessus")
    }

    private fun parseSeriesDetail(body: String, seriesId: String): SeriesDetail {
        TODO("Parser le détail ici")
        // Exemple de ce qu'il faut retourner :
        // return SeriesDetail(
        //     id = seriesId,
        //     title = "...",
        //     description = "...",
        //     coverUrl = "...",
        //     status = SourceSeriesStatus.ONGOING,
        //     tags = listOf("action", "aventure"),
        // )
    }

    private fun parseChapterList(body: String, seriesId: String): List<ChapterRef> {
        TODO("Parser la liste de chapitres ici")
        // Exemple d'entrée attendue :
        // ChapterRef(id = "...", seriesId = seriesId, chapterNumber = 12.0, title = "...", publishedAtEpochMillis = null)
    }

    private fun parsePageList(body: String): List<PageRef> {
        TODO("Parser la liste de pages ici")
        // Exemple : body.split(",").mapIndexed { index, url -> PageRef(index = index, imageUrl = url) }
    }
}
