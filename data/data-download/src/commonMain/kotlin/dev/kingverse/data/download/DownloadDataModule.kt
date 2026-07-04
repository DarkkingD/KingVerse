package dev.kingverse.data.download

import dev.kingverse.domain.download.ComputeRetryDelayUseCase
import dev.kingverse.domain.download.DownloadRepository
import dev.kingverse.domain.download.RecoverOrphanedTasksUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import org.koin.core.qualifier.named
import org.koin.dsl.module

/** Module Koin de la couche data pour la feature Téléchargements (02_Architecture.md §5). */
val downloadDataModule = module {
    single<DownloadRepository> { DownloadRepositoryImpl(get(), get(), get()) }
    single { DownloadLocalDataSource(get(), get(named("io"))) }
    single<DownloadPageSource> { FixtureDownloadPageSource() }
    single { ComputeRetryDelayUseCase() }
    single { RecoverOrphanedTasksUseCase() }
    single { DownloadWorker(get(), get(), get(), scope = CoroutineScope(SupervisorJob())) }
}
