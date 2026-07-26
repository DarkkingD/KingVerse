package dev.kingverse.data.reader

import dev.kingverse.domain.reader.ChapterPage
import dev.kingverse.domain.reader.LocalFileRepository
import dev.kingverse.domain.reader.PageLoadStatus
import dev.kingverse.domain.reader.PageLoader
import dev.kingverse.domain.reader.PageSource
import dev.kingverse.core.common.KvResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Implémentation du [PageLoader] (04_Reader.md §3 et §5).
 *
 * Gère le cycle de vie de statut des pages (NOT_LOADED → LOADING → READY/ERROR) et
 * l'annulation des requêtes hors-fenêtre. Le décodage bitmap réel avec sous-échantillonnage
 * (`inSampleSize`, §5) reste délégué à `feature-reader` (`ImageBitmapDecoder`) — ce loader
 * ne fait que piloter l'état et fournir les octets bruts déjà extraits.
 *
 * Pour [PageSource.LocalArchive] (fichiers CBZ/CBR/PDF importés), les octets sont
 * réellement lus via [localFiles] — c'est la seule source déjà entièrement branchée de
 * bout en bout. Pour [PageSource.Remote]/[PageSource.LocalFile] (extensions réseau,
 * téléchargements), le fetch réel reste simulé par un `delay()` en attendant le
 * `SourceFetcher` de Phase 2 (04_Reader.md §3) : [observePageBytes] retourne alors
 * toujours `null`, et l'UI conserve son placeholder texte pour ces pages-là uniquement.
 *
 * Le budget mémoire (1/8 RAM, plafonné 256 Mo mobile / 512 Mo desktop, §5) sera appliqué
 * au niveau du cache de bitmaps décodés (côté `feature-reader`) ; ce composant applique
 * déjà la politique d'éviction LRU sur les *entrées de statut et d'octets*, ce qui est le
 * contrat testable indépendant de la plateforme.
 */
class InMemoryPageLoader(
    private val localFiles: LocalFileRepository,
    private val scope: CoroutineScope,
    private val maxCachedPages: Int = DEFAULT_MAX_CACHED_PAGES,
) : PageLoader {

    private val _pageStates = MutableStateFlow<Map<PageKey, PageLoadStatus>>(emptyMap())
    internal val pageStates: StateFlow<Map<PageKey, PageLoadStatus>> = _pageStates

    private val _pageBytes = mutableMapOf<PageKey, MutableStateFlow<ByteArray?>>()

    private val activeJobs = mutableMapOf<PageKey, Job>()
    private val accessOrder = mutableListOf<PageKey>() // du moins récent au plus récent

    override suspend fun request(page: ChapterPage) {
        val key = PageKey(page.chapterId, page.index)
        activeJobs[key]?.cancel()

        setStatus(key, PageLoadStatus.LOADING)
        activeJobs[key] = scope.launch {
            try {
                when (page.source) {
                    is PageSource.LocalArchive -> {
                        when (val result = localFiles.readPageBytes(page.chapterId, page.index)) {
                            is KvResult.Success -> {
                                bytesFlow(key).value = result.value
                                setStatus(key, PageLoadStatus.READY)
                            }
                            is KvResult.Failure -> setStatus(key, PageLoadStatus.ERROR)
                        }
                    }
                    is PageSource.Remote, is PageSource.LocalFile -> {
                        // Simule le fetch réel (réseau/disque) ; remplacé en Phase 2 par le vrai
                        // SourceFetcher branché sur `data-extension` (04_Reader.md §3).
                        delay(SIMULATED_FETCH_DELAY_MS)
                        setStatus(key, PageLoadStatus.READY)
                    }
                }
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
        _pageBytes.remove(key)
    }

    override fun observePageBytes(chapterId: String, pageIndex: Int): StateFlow<ByteArray?> =
        bytesFlow(PageKey(chapterId, pageIndex))

    private fun bytesFlow(key: PageKey): MutableStateFlow<ByteArray?> =
        _pageBytes.getOrPut(key) { MutableStateFlow(null) }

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
            _pageBytes.remove(oldest)
        }
    }

    internal data class PageKey(val chapterId: String, val pageIndex: Int)

    private companion object {
        const val DEFAULT_MAX_CACHED_PAGES = 4 // "au plus 4 pages décodées simultanément", §10
        const val SIMULATED_FETCH_DELAY_MS = 50L
    }
}
