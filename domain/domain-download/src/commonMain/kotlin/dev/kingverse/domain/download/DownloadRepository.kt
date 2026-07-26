package dev.kingverse.domain.download

import dev.kingverse.core.common.KvResult
import kotlinx.coroutines.flow.Flow

/**
 * Contrat du dépôt de téléchargements, implémenté par `data-download`
 * (02_Architecture.md §4). Phase 1 (13_Roadmap.md §3) : système basique sans
 * priorisation avancée — le réordonnancement manuel par glisser-déposer (§5) et les
 * contraintes réseau (wifi uniquement, throttling, §6) restent hors périmètre.
 */
interface DownloadRepository {

    /** Source unique de vérité pour l'écran Téléchargements, triée priorité puis FIFO. */
    fun observeQueue(): Flow<List<DownloadTask>>

    /** Ajoute un chapitre à la file — persisté immédiatement en statut QUEUED (§4.1). */
    suspend fun enqueue(chapterId: String, mangaId: String, sourceId: String, totalPages: Int): KvResult<Unit>

    suspend fun pause(taskId: String): KvResult<Unit>

    suspend fun resume(taskId: String): KvResult<Unit>

    /** Annule la tâche et nettoie les fichiers partiels déjà écrits (§5). */
    suspend fun cancel(taskId: String): KvResult<Unit>

    /**
     * Recouvrement au démarrage de l'app (§9) : toute tâche RUNNING orpheline (laissée
     * par un arrêt brutal) repasse en QUEUED, jamais reprise automatiquement sans
     * vérification d'intégrité des pages déjà écrites.
     */
    suspend fun recoverOrphanedTasks(): KvResult<Unit>

    /**
     * Supprime de la file les tâches terminées dont le chapitre est lu depuis plus de
     * [retentionDays] jours (US-D3). `retentionDays <= 0` désactive le nettoyage.
     * Retourne le nombre de tâches supprimées.
     */
    suspend fun cleanupReadDownloads(retentionDays: Int): KvResult<Int>
}
