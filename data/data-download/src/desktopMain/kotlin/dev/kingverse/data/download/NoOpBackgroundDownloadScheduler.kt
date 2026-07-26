package dev.kingverse.data.download

/**
 * Desktop n'a pas de cycle de vie de processus imposé par un OS mobile (pas d'équivalent
 * WorkManager nécessaire) : le [DownloadWorker] en mémoire suffit déjà à garantir
 * qu'un téléchargement se poursuit tant que l'application reste ouverte.
 */
class NoOpBackgroundDownloadScheduler : BackgroundDownloadScheduler {
    override fun schedule(taskId: String) = Unit
    override fun cancel(taskId: String) = Unit
}
