package dev.kingverse.extensionsdk

/**
 * Contrat stable et versionné qu'implémente toute extension (06_Extensions.md §3).
 *
 * Aucune méthode de cette interface ne donne accès au système de fichiers, au réseau brut,
 * ou à une API sensible de l'OS : toute opération I/O autorisée transite exclusivement par
 * le [SourceHttpClient] fourni par le host au moment de l'instanciation.
 */
interface ContentSource {
    val id: String
    val name: String
    val language: String
    val apiVersion: Int

    suspend fun search(query: String, page: Int): SearchResult
    suspend fun getSeriesDetail(seriesId: String): SeriesDetail
    suspend fun getChapterList(seriesId: String): List<ChapterRef>
    suspend fun getPageList(chapterId: String): List<PageRef>
}

/**
 * Version d'API courante exposée par le host KingVerse (06_Extensions.md §3 et §7).
 * Toute extension dont `ContentSource.apiVersion` sort de [ExtensionSdk.SUPPORTED_API_VERSIONS]
 * est refusée au chargement — voir `CheckApiVersionCompatibilityUseCase` dans `domain-extension`.
 */
object ExtensionSdk {
    const val HOST_API_VERSION: Int = 3
    val SUPPORTED_API_VERSIONS: IntRange = 3..3
}
