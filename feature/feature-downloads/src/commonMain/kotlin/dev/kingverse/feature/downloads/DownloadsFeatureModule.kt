package dev.kingverse.feature.downloads

import dev.kingverse.domain.download.CancelDownloadUseCase
import dev.kingverse.domain.download.CleanupReadDownloadsUseCase
import dev.kingverse.domain.download.EnqueueDownloadUseCase
import dev.kingverse.domain.download.ObserveDownloadQueueUseCase
import dev.kingverse.domain.download.PauseDownloadUseCase
import dev.kingverse.domain.download.RecoverOrphanedDownloadsUseCase
import dev.kingverse.domain.download.ResumeDownloadUseCase
import kotlinx.coroutines.CoroutineScope
import org.koin.dsl.module

/** Module Koin de la feature Téléchargements (02_Architecture.md §5). */
val downloadsFeatureModule = module {
    factory { ObserveDownloadQueueUseCase(get()) }
    factory { EnqueueDownloadUseCase(get()) }
    factory { PauseDownloadUseCase(get()) }
    factory { ResumeDownloadUseCase(get()) }
    factory { CancelDownloadUseCase(get()) }
    factory { RecoverOrphanedDownloadsUseCase(get()) }
    factory { CleanupReadDownloadsUseCase(get()) }
    factory { (scope: CoroutineScope) -> DownloadsViewModel(get(), get(), get(), get(), get(), get(), scope) }
}
