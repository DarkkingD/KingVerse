package dev.kingverse.domain.search

/**
 * Similarité approximative entre deux titres déjà normalisés (US-A1 : "regroupe les
 * doublons probables"). Complète [NormalizeSearchTitleUseCase] + le regroupement exact
 * de [GroupSearchResultsUseCase], qui ne couvre que les variantes de casse/accents/
 * ponctuation : deux sources peuvent donner des titres réellement différents pour la
 * même série (coquille, orthographe alternative d'un même mot).
 *
 * Distance de Levenshtein normalisée par la longueur du plus long des deux titres,
 * comparée à un seuil conservateur — volontairement strict pour éviter de fusionner
 * deux séries réellement distinctes dont les titres se ressemblent par hasard (ex.
 * deux titres courts d'un seul mot). Les titres trop courts pour qu'une comparaison
 * floue soit fiable ([MIN_LENGTH_FOR_FUZZY_MATCH]) ne sont jamais fusionnés par cette
 * voie — seul le regroupement exact s'applique alors.
 */
class SimilarTitleMatcher(private val threshold: Double = DEFAULT_THRESHOLD) {

    operator fun invoke(a: String, b: String): Boolean {
        if (a == b) return true
        if (a.length < MIN_LENGTH_FOR_FUZZY_MATCH || b.length < MIN_LENGTH_FOR_FUZZY_MATCH) return false

        val maxLength = maxOf(a.length, b.length)
        val similarity = 1.0 - levenshteinDistance(a, b).toDouble() / maxLength
        return similarity >= threshold
    }

    /** Distance d'édition classique, calcul itératif à deux lignes (pas de récursion). */
    private fun levenshteinDistance(a: String, b: String): Int {
        var previousRow = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            val currentRow = IntArray(b.length + 1)
            currentRow[0] = i
            for (j in 1..b.length) {
                val substitutionCost = if (a[i - 1] == b[j - 1]) 0 else 1
                currentRow[j] = minOf(
                    currentRow[j - 1] + 1,
                    previousRow[j] + 1,
                    previousRow[j - 1] + substitutionCost,
                )
            }
            previousRow = currentRow
        }
        return previousRow[b.length]
    }

    private companion object {
        const val DEFAULT_THRESHOLD = 0.84
        const val MIN_LENGTH_FOR_FUZZY_MATCH = 4
    }
}
