package dev.kingverse.domain.search

/**
 * Regroupe les résultats bruts de plusieurs sources en résultats agrégés par titre
 * (01_PRD.md US-A1). Fonction pure, sans aucune I/O : `data-search` l'appelle à chaque
 * fois qu'une source supplémentaire répond, pour ré-émettre une liste agrégée à jour
 * (recherche en streaming).
 *
 * Deux passes de regroupement :
 * 1. Exact, sur le titre normalisé ([NormalizeSearchTitleUseCase] : casse/accents/
 *    ponctuation ignorés).
 * 2. Approximatif ([SimilarTitleMatcher]), pour fusionner les groupes exacts restants
 *    dont les titres normalisés sont de simples variantes l'un de l'autre (coquille,
 *    orthographe alternative) — deux sources ne rendent pas toujours le même titre au
 *    caractère près pour la même série.
 *
 * Ordre de sortie : alphabétique sur [AggregatedSeriesResult.displayTitle], stable et
 * indépendant de l'ordre d'arrivée des sources — important puisque cette fonction est
 * ré-appelée à chaque réponse de source pendant une même recherche.
 */
class GroupSearchResultsUseCase(
    private val normalize: NormalizeSearchTitleUseCase = NormalizeSearchTitleUseCase(),
    private val areSimilar: SimilarTitleMatcher = SimilarTitleMatcher(),
) {
    operator fun invoke(hits: List<SourceSearchHit>): List<AggregatedSeriesResult> {
        val exactGroups = hits.groupBy { normalize(it.title) }
        val clusters = clusterBySimilarity(exactGroups.keys.toList())

        return clusters
            .map { normalizedTitlesInCluster ->
                val hitsInCluster = normalizedTitlesInCluster.flatMap { exactGroups.getValue(it) }
                AggregatedSeriesResult(
                    normalizedTitle = normalizedTitlesInCluster.first(),
                    displayTitle = hitsInCluster.first().title,
                    matches = hitsInCluster.map { hit ->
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

    /** Union-find simple : regroupe les titres normalisés deux à deux jugés similaires. */
    private fun clusterBySimilarity(normalizedTitles: List<String>): List<List<String>> {
        val parent = IntArray(normalizedTitles.size) { it }

        fun find(index: Int): Int {
            var current = index
            while (parent[current] != current) current = parent[current]
            return current
        }

        fun union(a: Int, b: Int) {
            val rootA = find(a)
            val rootB = find(b)
            if (rootA != rootB) parent[rootA] = rootB
        }

        for (i in normalizedTitles.indices) {
            for (j in i + 1 until normalizedTitles.size) {
                if (areSimilar(normalizedTitles[i], normalizedTitles[j])) union(i, j)
            }
        }

        return normalizedTitles.indices
            .groupBy(::find)
            .values
            .map { indices -> indices.map { normalizedTitles[it] } }
    }
}
