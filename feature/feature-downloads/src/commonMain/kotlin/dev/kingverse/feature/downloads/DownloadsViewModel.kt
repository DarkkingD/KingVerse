package dev.kingverse.feature.downloads

import dev.kingverse.domain.download.CancelDownloadUseCase
import dev.kingverse.domain.download.CleanupReadDownloadsUseCase
import dev.kingverse.domain.download.ObserveDownloadQueueUseCase
import dev.kingverse.domain.download.PauseDownloadUseCase
import dev.kingverse.domain.download.ResumeDownloadUseCase
import dev.kingverse.domain.reader.ObserveReadingSettingsUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

/** ViewModel de l'écran Téléchargements. Kotlin pur (12_Coding_Standards.md §3). */
class DownloadsViewModel(
    private val observeQueue: ObserveDownloadQueueUseCase,
    private val pauseDownload: PauseDownloadUseCase,
    private val resumeDownload: ResumeDownloadUseCase,
    private val cancelDownload: CancelDownloadUseCase,
    private val cleanupReadDownloads: CleanupReadDownloadsUseCase,
    private val observeReadingSettings: ObserveReadingSettingsUseCase,
    private val scope: CoroutineScope,
) {
    private val _state = MutableStateFlow<DownloadsUiState>(DownloadsUiState.Loading)
    val state: StateFlow<DownloadsUiState> = _state.asStateFlow()

    init {
        observeQueue()
            .onEach { tasks -> _state.value = DownloadsUiState.Content(tasks) }
            .launchIn(scope)
    }

    fun onEvent(event: DownloadsEvent) {
        when (event) {
            is DownloadsEvent.Pause -> scope.launch { pauseDownload(event.taskId) }
            is DownloadsEvent.Resume -> scope.launch { resumeDownload(event.taskId) }
            is DownloadsEvent.Cancel -> scope.launch { cancelDownload(event.taskId) }
            DownloadsEvent.CleanupReadDownloads -> scope.launch {
                val retentionDays = observeReadingSettings().first().cleanupAfterDays
                cleanupReadDownloads(retentionDays)
            }
        }
    }
}
