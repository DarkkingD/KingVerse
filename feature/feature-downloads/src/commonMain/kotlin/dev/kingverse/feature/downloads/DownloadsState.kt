package dev.kingverse.feature.downloads

import dev.kingverse.domain.download.DownloadTask

/** État UI de l'écran Téléchargements. */
sealed interface DownloadsUiState {
    data object Loading : DownloadsUiState
    data class Content(val tasks: List<DownloadTask>) : DownloadsUiState
}

/** Événements émis par l'écran vers le ViewModel. */
sealed interface DownloadsEvent {
    data class Pause(val taskId: String) : DownloadsEvent
    data class Resume(val taskId: String) : DownloadsEvent
    data class Cancel(val taskId: String) : DownloadsEvent
}
