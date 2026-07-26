package dev.kingverse.data.download

/**
 * Planifie l'exécution d'un téléchargement de façon durable, capable de survivre à la
 * mise en arrière-plan ou à la fermeture du processus applicatif — renforcement
 * documenté comme prévu pour les Phases 3/4 (`13_Roadmap.md` §5-6), désormais implémenté
 * côté Android via WorkManager (`WorkManagerDownloadScheduler`, `androidMain`). Desktop
 * n'a pas d'équivalent : sans OS mobile pour tuer le processus en arrière-plan, le seul
 * [DownloadWorker] en coroutines suffit (`NoOpBackgroundDownloadScheduler`, `desktopMain`).
 *
 * [schedule] peut être appelé alors que [DownloadWorker.start] fait déjà tourner la même
 * tâche en mémoire (cas normal : l'app est au premier plan) — la déduplication se fait
 * entièrement dans [DownloadWorker] (`activeJobs`), jamais ici : ce planificateur ne fait
 * que garantir qu'un déclenchement aura lieu même si le processus actuel meurt avant la
 * fin du téléchargement.
 */
interface BackgroundDownloadScheduler {
    fun schedule(taskId: String)
    fun cancel(taskId: String)
}
