package dev.kingverse.domain.reader

import kotlinx.coroutines.flow.StateFlow

/**
 * Contrat du chargeur de pages côté domaine (04_Reader.md §3). L'implémentation réelle
 * (cache mémoire LRU, cache disque, fetch via extension) vit dans `data-reader` ; le
 * domaine ne connaît que ce contrat minimal pour piloter le préchargement.
 */
interface PageLoader {
    /** Demande le chargement prioritaire d'une page (annule les requêtes hors-fenêtre, §4). */
    suspend fun request(page: ChapterPage)

    /** Annule le chargement d'une page sortie de la fenêtre de préchargement. */
    fun cancel(chapterId: String, pageIndex: Int)

    /** Libère les ressources mémoire d'une page (bitmap) hors fenêtre (§5). */
    fun release(chapterId: String, pageIndex: Int)

    /**
     * Octets bruts (image déjà encodée) d'une page une fois son statut passé à `READY`,
     * ou `null` tant qu'elle n'est pas chargée/pour les sources dont le décodage bitmap
     * n'est pas encore branché (extensions réseau, simulées jusqu'en Phase 2 — voir le
     * KDoc de `InMemoryPageLoader`). `ByteArray` reste un type Kotlin pur : le décodage
     * en `ImageBitmap` (type Compose) est laissé à `feature-reader`, qui seul en dépend.
     */
    fun observePageBytes(chapterId: String, pageIndex: Int): StateFlow<ByteArray?>
}
