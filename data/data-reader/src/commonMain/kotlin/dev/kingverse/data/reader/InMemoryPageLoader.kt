package dev.kingverse.data.reader

import dev.kingverse.domain.reader.ChapterPage
import dev.kingverse.domain.reader.PageLoadStatus
import dev.kingverse.domain.reader.PageLoader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Implémentation Phase 1 du [PageLoader] (04_Reader.md §3 et §5).
 *
 * Gère le cycle de vie de statut des pages (NOT_LOADED → LOADING → READY/ERROR) et
 * l'annulation des requêtes hors-fenêtre. Le décodage bitmap réel avec sous-échantillonnage
 * (`inSampleSize`, §5) est délégué à une plateforme spécifique (Coil sur Android, une lib
 * équivalente sur Desktop) et sera branché via un `expect/actual` en Phase 2 — ce loader
 * ne fait aujourd'hui que piloter l'état et le cache mémoire LRU des *métadonnées* de page,
 * pas encore le décodage binaire.
 *
 * Le budget mémoire (1/8 RAM, plafonné 256 Mo mobile / 512 Mo desktop, §5) sera appliqué
 * au niveau du futur cache de bitmaps réel ; ce composant applique déjà la politique
 * d'éviction LRU sur les *entrées de statut*, ce qui est le contrat testable indépendant
 * de la plateforme.
 */
class InMemoryPageLoader(
    private val scope: CoroutineScope,
    private val maxCachedPages: Int = DEFAULT_MAX_CACHED_PAGES,
) : PageLoader {

    private val _pageStates = MutableStateFlow<Map<PageKey, PageLoadStatus>>(emptyMap())
    internal val pageStates: StateFlow<Map<PageKey, PageLoadStatus>> = _pageStates

    private val activeJobs = mutableMapOf<PageKey, Job>()
    private val accessOrder = mutableListOf<PageKey>() // du moins récent au plus récent

    override suspend fun request(page: ChapterPage) {
        val key = PageKey(page.chapterId, page.index)
        activeJobs[key]?.cancel()

        setStatus(key, PageLoadStatus.LOADING)
        activeJobs[key] = scope.launch {
            try {
                // Simule le fetch réel (réseau/disque) ; remplacé en Phase 2 par le vrai
                // SourceFetcher branché sur `data-extension` (04_Reader.md §3).
                delay(SIMULATED_FETCH_DELAY_MS)
                setStatus(key, PageLoadStatus.READY)
                touch(key)
                evictIfNeeded()
            } catch (c: kotlinx.coroutines.CancellationException) {
                setStatus(key, PageLoadStatus.NOT_LOADED)
                throw c
            } catch (t: Throwable) {
                setStatus(key, PageLoadStatus.ERROR)
            }
        }
    }

    override fun cancel(chapterId: String, pageIndex: Int) {
        val key = PageKey(chapterId, pageIndex)
        activeJobs.remove(key)?.cancel()
        setStatus(key, PageLoadStatus.NOT_LOADED)
    }

    override fun release(chapterId: String, pageIndex: Int) {
        val key = PageKey(chapterId, pageIndex)
        activeJobs.remove(key)?.cancel()
        accessOrder.remove(key)
        _pageStates.update { it - key }
    }

    private fun setStatus(key: PageKey, status: PageLoadStatus) {
        _pageStates.update { it + (key to status) }
    }

    private fun touch(key: PageKey) {
        accessOrder.remove(key)
        accessOrder.add(key)
    }

    /** Politique d'éviction LRU hors fenêtre active — 04_Reader.md §5. */
    private fun evictIfNeeded() {
        while (accessOrder.size > maxCachedPages) {
            val oldest = accessOrder.removeAt(0)
            _pageStates.update { it - oldest }
        }
    }

    internal data class PageKey(val chapterId: String, val pageIndex: Int)

    private companion object {
        const val DEFAULT_MAX_CACHED_PAGES = 4 // "au plus 4 pages décodées simultanément", §10
        const val SIMULATED_FETCH_DELAY_MS = 50L
    }
}
