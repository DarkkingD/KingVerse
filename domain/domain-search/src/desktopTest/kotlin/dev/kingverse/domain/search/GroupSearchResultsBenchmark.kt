package dev.kingverse.domain.search

import kotlin.test.Test

/**
 * Micro-benchmark JVM de [GroupSearchResultsUseCase] : le clustering par similarité est
 * volontairement O(n²) (voir son KDoc, union-find sur paires de titres normalisés
 * distincts), ré-exécuté à chaque réponse de source pendant une recherche en streaming
 * (US-A1). Ce benchmark fige un seuil de non-régression sur un volume de hits très
 * au-delà d'une recherche réelle (une extension ne renvoie typiquement que quelques
 * dizaines de résultats par requête) pour attraper une dégradation algorithmique
 * grossière, pas pour traquer un micro-écart entre deux runs.
 * Exécuté via `:domain:domain-search:desktopTest`.
 */
class GroupSearchResultsBenchmark {

    private val useCase = GroupSearchResultsUseCase()

    // Titres volontairement tous distincts (aucun ne matche `areSimilar`) : pire cas pour
    // l'union-find, qui doit alors comparer toutes les paires sans jamais fusionner.
    private val hits = (0 until 300).map { index ->
        SourceSearchHit(
            sourceId = "source-${index % 8}",
            sourceName = "Source ${index % 8}",
            sourceLanguage = "fr",
            remoteSeriesId = "remote-$index",
            title = "Chroniques Distinctes Numéro ${(index * 2654435761L).toString(36)}",
            coverUrl = null,
        )
    }

    @Test
    fun `grouping 300 distinct search hits stays well under 1500 milliseconds`() {
        repeat(2) { useCase(hits) }

        val start = System.nanoTime()
        val iterations = 10
        repeat(iterations) { useCase(hits) }
        val elapsedNanos = System.nanoTime() - start

        val avgMillis = (elapsedNanos.toDouble() / 1_000_000) / iterations
        println(
            "[benchmark] GroupSearchResultsUseCase: $iterations regroupements de ${hits.size} hits en " +
                "${elapsedNanos / 1_000_000}ms (moyenne ${"%.2f".format(avgMillis)}ms/appel)",
        )

        // Seuil large (1500ms, ~4x la moyenne observée sur une machine de développement) :
        // cette opération est O(n²) par conception (voir le KDoc de la classe), l'objectif
        // est d'attraper une dégradation algorithmique grossière, pas de borner finement
        // la performance sur un matériel donné.
        check(avgMillis < 1500.0) {
            "GroupSearchResultsUseCase a régressé : ${avgMillis}ms/appel en moyenne sur ${hits.size} hits (attendu < 1500ms)"
        }
    }
}
