package dev.kingverse.data.download

import dev.kingverse.domain.download.ComputeRetryDelayUseCase
import dev.kingverse.domain.download.DownloadRepository
import dev.kingverse.domain.download.RecoverOrphanedTasksUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import org.koin.core.qualifier.named
import org.koin.dsl.module

/**
 * Module Koin de la couche data pour la feature Téléchargements (02_Architecture.md §5).
 *
 * N'enregistre pas [BackgroundDownloadScheduler] : c'est une dépendance à binding
 * spécifique par plateforme (`WorkManagerDownloadScheduler` sur Android,
 * `NoOpBackgroundDownloadScheduler` sur Desktop), fournie par le module de plateforme de
 * chaque application hôte (`KoinBootstrap.kt` / `Main.kt`) — même principe que
 * `DatabaseDriverFactory`.
 */
val downloadDataModule = module {
    single<DownloadRepository> { DownloadRepositoryImpl(get(), get(), get(), get()) }
    single { DownloadLocalDataSource(get(), get(named("io"))) }
    single<DownloadPageSource> { FixtureDownloadPageSource() }
    single { ComputeRetryDelayUseCase() }
    single { RecoverOrphanedTasksUseCase() }
    single { DownloadWorker(get(), get(), get(), scope = CoroutineScope(SupervisorJob())) }
}
