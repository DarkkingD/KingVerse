package dev.kingverse.domain.search

import kotlinx.coroutines.flow.Flow

/**
 * Contrat du dépôt de recherche multi-sources, implémenté par `data-search`
 * (01_PRD.md §3.3). L'UI ne consomme jamais cette interface directement : uniquement
 * via les UseCases de `SearchUseCases.kt` (12_Coding_Standards.md §3).
 */
interface SearchRepository {

    /**
     * Interroge toutes les sources actives (filtrées par [filter]) en parallèle et
     * ré-émet la liste agrégée à jour à chaque réponse de source (US-A1 : "affiche les
     * résultats au fur et à mesure (streaming UI)"). Une source qui dépasse son
     * timeout (8s, US-A1) ou échoue est simplement absente du résultat, sans bloquer
     * ni faire échouer les autres. La dernière valeur émise correspond à l'état une
     * fois toutes les sources retournées ou expirées.
     */
    fun searchAcrossSources(query: String, filter: SearchFilter): Flow<List<AggregatedSeriesResult>>

    /** Sources actives éligibles à une recherche, pour alimenter les puces de filtre. */
    fun observeSearchableSources(): Flow<List<SearchableSource>>

    /** Historique des recherches récentes (US-A3), plus récente en premier. */
    fun observeRecentSearches(): Flow<List<String>>

    /** Enregistre [query] dans l'historique ; une requête déjà présente remonte en tête. */
    suspend fun recordSearch(query: String)

    suspend fun clearRecentSearches()
}
