package dev.kingverse.feature.downloads

import dev.kingverse.core.common.AppLanguage
import dev.kingverse.core.common.Localized
import dev.kingverse.domain.download.DownloadStatus

/** Chaînes de l'écran Téléchargements (i18n, 01_PRD.md §5) — voir le KDoc de [dev.kingverse.core.common.Localized]. */
object DownloadsStrings {
    val title = Localized("Téléchargements", "Downloads")
    val cleanupReadDownloads = Localized("Nettoyer les chapitres lus", "Clean up read chapters")
    val noDownloadsInProgress = Localized("Aucun téléchargement en cours.", "No downloads in progress.")
    val pause = Localized("Pause", "Pause")
    val resume = Localized("Reprendre", "Resume")
    val cancel = Localized("Annuler", "Cancel")

    fun pagesProgress(language: AppLanguage, downloaded: Int, total: Int): String = when (language) {
        AppLanguage.FR -> "$downloaded / $total pages"
        AppLanguage.EN -> "$downloaded / $total pages"
    }

    fun statusLabel(language: AppLanguage, status: DownloadStatus): String = when (status) {
        DownloadStatus.QUEUED -> Localized("En attente", "Queued")
        DownloadStatus.RUNNING -> Localized("Téléchargement...", "Downloading...")
        DownloadStatus.PAUSED -> Localized("En pause", "Paused")
        DownloadStatus.COMPLETED -> Localized("Terminé", "Completed")
        DownloadStatus.FAILED -> Localized("Échec", "Failed")
        DownloadStatus.CANCELLED -> Localized("Annulé", "Cancelled")
    }(language)
}
