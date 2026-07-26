package dev.kingverse.data.search

import dev.kingverse.data.extension.ExtensionRegistry
import dev.kingverse.domain.extension.ExtensionRepository
import dev.kingverse.domain.extension.ExtensionStatus
import dev.kingverse.domain.search.AggregatedSeriesResult
import dev.kingverse.domain.search.GroupSearchResultsUseCase
import dev.kingverse.domain.search.SearchFilter
import dev.kingverse.domain.search.SearchRepository
import dev.kingverse.domain.search.SearchableSource
import dev.kingverse.domain.search.SourceSearchHit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Implémentation réelle de la recherche multi-sources (01_PRD.md §3.3, US-A1).
 *
 * N'a jamais recours à une extension "fixture" : les sources interrogées sont
 * exactement celles chargées dans l'[ExtensionRegistry] par `data-extension` (extension
 * de référence bundlée en Phase 1, futures extensions tierces ensuite) — ce module ne
 * connaît aucune source concrète, conformément à 00_Vision.md §8.
 */
class SearchRepositoryImpl(
    private val extensionRepository: ExtensionRepository,
    private val extensionRegistry: ExtensionRegistry,
    private val historyLocalDataSource: SearchHistoryLocalDataSource,
    private val groupSearchResults: GroupSearchResultsUseCase,
    private val ioDispatcher: CoroutineDispatcher,
) : SearchRepository {

    override fun searchAcrossSources(query: String, filter: SearchFilter): Flow<List<AggregatedSeriesResult>> =
        channelFlow {
            val sources = activeSearchableSources(filter)
            if (sources.isEmpty()) {
                send(emptyList())
                return@channelFlow
            }

            // Une entrée par source, remplie au fur et à mesure des réponses — jamais
            // retirée en cas d'échec/timeout (juste laissée vide), pour que send() ci-dessous
            // reflète toujours l'état agrégé le plus à jour sans attendre les sources lentes.
            val hitsBySource = mutableMapOf<String, List<SourceSearchHit>>()
            val mutex = Mutex()

            val jobs = sources.map { source ->
                launch(ioDispatcher) {
                    val hitsForSource = fetchFromSource(source, query)
                    mutex.withLock {
                        hitsBySource[source.sourceId] = hitsForSource
                        send(groupSearchResults(hitsBySource.values.flatten()))
                    }
                }
            }
            jobs.joinAll()
        }

    /**
     * Un timeout ou une exception de la source (§ US-A1 : "timeout par source à 8s
     * sans bloquer les autres") se traduit simplement par une liste vide pour cette
     * source, jamais par la propagation de l'erreur au reste de la recherche.
     */
    private suspend fun fetchFromSource(source: SearchableSource, query: String): List<SourceSearchHit> {
        val result = runCatching {
            withTimeoutOrNull(SEARCH_TIMEOUT_MILLIS) {
                extensionRegistry.get(source.sourceId)?.search(query, page = 1)
            }
        }.getOrNull()

        return result?.items.orEmpty().map { seriesRef ->
            SourceSearchHit(
                sourceId = source.sourceId,
                sourceName = source.sourceName,
                sourceLanguage = source.language,
                remoteSeriesId = seriesRef.id,
                title = seriesRef.title,
                coverUrl = seriesRef.coverUrl,
            )
        }
    }

    override fun observeSearchableSources(): Flow<List<SearchableSource>> =
        extensionRepository.observeExtensions().map { extensions ->
            extensions
                .filter { it.status == ExtensionStatus.ACTIVE }
                .mapNotNull { extension ->
                    extensionRegistry.get(extension.id)?.let { contentSource ->
                        SearchableSource(
                            sourceId = extension.id,
                            sourceName = extension.name,
                            language = contentSource.language,
                        )
                    }
                }
        }

    override fun observeRecentSearches(): Flow<List<String>> = historyLocalDataSource.observeRecent()

    override suspend fun recordSearch(query: String) {
        // Best-effort : un échec d'écriture de l'historique (disque plein, DB
        // verrouillée) ne doit jamais interrompre une recherche par ailleurs réussie —
        // fonctionnalité secondaire, pas de KvResult<Unit> exposé pour ça côté domaine.
        // CancellationException relancée telle quelle (jamais avalée), conformément au
        // contrat de coroutines structurées — même garde que LocalFileRepositoryImpl.
        try {
            withContext(ioDispatcher) { historyLocalDataSource.record(query) }
        } catch (c: CancellationException) {
            throw c
        } catch (t: Throwable) {
            // ignoré : voir commentaire ci-dessus.
        }
    }

    override suspend fun clearRecentSearches() {
        try {
            withContext(ioDispatcher) { historyLocalDataSource.clearAll() }
        } catch (c: CancellationException) {
            throw c
        } catch (t: Throwable) {
            // ignoré : historique non critique.
        }
    }

    private suspend fun activeSearchableSources(filter: SearchFilter): List<SearchableSource> =
        observeSearchableSources().first().filter { filter.matchesSource(it.sourceId, it.language) }

    private companion object {
        const val SEARCH_TIMEOUT_MILLIS = 8_000L
    }
}
