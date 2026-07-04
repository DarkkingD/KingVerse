package dev.kingverse.domain.download

/**
 * Calcule la liste des tâches à faire repasser de RUNNING à QUEUED au redémarrage de
 * l'application (05_Downloads.md §9) : *"toute tâche RUNNING orpheline repasse en
 * QUEUED, jamais reprise automatiquement en RUNNING sans vérification d'intégrité"*.
 *
 * Fonction pure opérant sur une liste en mémoire — `data-download` l'utilise pour
 * déterminer quelles lignes réécrire en base au démarrage, sans jamais relancer
 * lui-même un téléchargement tant que la vérification d'intégrité des pages déjà
 * écrites n'a pas eu lieu (hors périmètre de ce UseCase, propre à `data-download`).
 */
class RecoverOrphanedTasksUseCase {
    operator fun invoke(tasks: List<DownloadTask>): List<DownloadTask> =
        tasks.map { task ->
            if (task.status == DownloadStatus.RUNNING) task.copy(status = DownloadStatus.QUEUED) else task
        }
}
