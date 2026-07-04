package dev.kingverse.domain.reader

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
}
