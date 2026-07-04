package dev.kingverse.extensionsdk

/** Référence légère à une série dans un résultat de recherche (06_Extensions.md §3). */
data class SeriesRef(
    val id: String,
    val title: String,
    val coverUrl: String?,
)

/** Page de résultats de recherche, avec pagination explicite. */
data class SearchResult(
    val items: List<SeriesRef>,
    val page: Int,
    val hasNextPage: Boolean,
)

/** Statut de publication normalisé, tel que rapporté par l'extension. */
enum class SourceSeriesStatus { ONGOING, COMPLETED, HIATUS, UNKNOWN }

/** Détail complet d'une série tel que retourné par `ContentSource.getSeriesDetail`. */
data class SeriesDetail(
    val id: String,
    val title: String,
    val description: String?,
    val coverUrl: String?,
    val status: SourceSeriesStatus,
    val tags: List<String>,
)

/** Référence à un chapitre, sans ses pages (chargées séparément via `getPageList`). */
data class ChapterRef(
    val id: String,
    val seriesId: String,
    val chapterNumber: Double,
    val title: String?,
    val publishedAtEpochMillis: Long?,
)

/** Référence à une page individuelle d'un chapitre. */
data class PageRef(
    val index: Int,
    val imageUrl: String,
)
