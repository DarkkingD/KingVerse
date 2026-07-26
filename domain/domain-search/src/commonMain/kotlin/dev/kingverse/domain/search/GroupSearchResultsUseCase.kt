package dev.kingverse.domain.search

/**
 * Regroupe les résultats bruts de plusieurs sources en résultats agrégés par titre
 * normalisé (01_PRD.md US-A1). Fonction pure, sans aucune I/O : `data-search` l'appelle
 * à chaque fois qu'une source supplémentaire répond, pour ré-émettre une liste agrégée
 * à jour (recherche en streaming).
 *
 * Ordre de sortie : alphabétique sur [AggregatedSeriesResult.displayTitle], stable et
 * indépendant de l'ordre d'arrivée des sources — important puisque cette fonction est
 * ré-appelée à chaque réponse de source pendant une même recherche.
 */
class GroupSearchResultsUseCase {
    operator fun invoke(hits: List<SourceSearchHit>): List<AggregatedSeriesResult> {
        val normalize = NormalizeSearchTitleUseCase()
        return hits
            .groupBy { normalize(it.title) }
            .map { (normalizedTitle, hitsForTitle) ->
                AggregatedSeriesResult(
                    normalizedTitle = normalizedTitle,
                    displayTitle = hitsForTitle.first().title,
                    matches = hitsForTitle.map { hit ->
                        SourceMatch(
                            sourceId = hit.sourceId,
                            sourceName = hit.sourceName,
                            sourceLanguage = hit.sourceLanguage,
                            remoteSeriesId = hit.remoteSeriesId,
                            coverUrl = hit.coverUrl,
                        )
                    },
                )
            }
            .sortedBy { it.displayTitle.lowercase() }
    }
}
