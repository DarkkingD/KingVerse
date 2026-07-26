package dev.kingverse.domain.search

/**
 * Résultat brut d'une source pour une requête donnée — une ligne par source, avant
 * regroupement (01_PRD.md §3.3, US-A1 : "regroupe les doublons probables par titre
 * normalisé"). `domain-search` ne dépend pas de `extension-sdk` : ces champs sont une
 * copie minimale et neutre de `dev.kingverse.extensionsdk.SeriesRef`, construite par
 * `data-search` (seule couche autorisée à connaître `ContentSource`).
 */
data class SourceSearchHit(
    val sourceId: String,
    val sourceName: String,
    val sourceLanguage: String,
    val remoteSeriesId: String,
    val title: String,
    val coverUrl: String?,
)

/** Une des sources où une série a été trouvée, au sein d'un [AggregatedSeriesResult]. */
data class SourceMatch(
    val sourceId: String,
    val sourceName: String,
    val sourceLanguage: String,
    val remoteSeriesId: String,
    val coverUrl: String?,
)

/**
 * Série agrégée à travers toutes les sources actives, groupée par titre normalisé
 * (US-A1). [displayTitle] est le titre tel que retourné par la première source qui l'a
 * remonté ; [matches] porte une entrée par source où cette série a été trouvée.
 */
data class AggregatedSeriesResult(
    val normalizedTitle: String,
    val displayTitle: String,
    val matches: List<SourceMatch>,
)

/**
 * Filtre appliqué à une recherche (US-A2 : "filtrer... par source, langue"). Un
 * ensemble vide signifie "aucun filtre sur ce critère". Le filtre par statut de
 * publication n'est volontairement pas inclus ici : `ContentSource.search()` ne
 * renvoie que des `SeriesRef` (id/titre/couverture), sans statut — celui-ci n'est
 * connu qu'après `getSeriesDetail()`, hors périmètre d'une recherche multi-sources en
 * streaming (voir le KDoc de `SearchRepository.searchAcrossSources`).
 */
data class SearchFilter(
    val sourceIds: Set<String> = emptySet(),
    val languages: Set<String> = emptySet(),
) {
    fun matchesSource(sourceId: String, language: String): Boolean =
        (sourceIds.isEmpty() || sourceId in sourceIds) && (languages.isEmpty() || language in languages)
}

/** Une source disponible pour filtrer une recherche (alimente les puces de filtre de l'UI). */
data class SearchableSource(
    val sourceId: String,
    val sourceName: String,
    val language: String,
)
