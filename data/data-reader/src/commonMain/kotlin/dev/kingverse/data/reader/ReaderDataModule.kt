package dev.kingverse.data.reader

import dev.kingverse.domain.reader.LocalFileRepository
import dev.kingverse.domain.reader.PageLoader
import dev.kingverse.domain.reader.ReaderRepository
import dev.kingverse.domain.reader.ReaderSettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import org.koin.core.qualifier.named
import org.koin.dsl.module

/** Module Koin de la couche data pour la feature Lecteur (02_Architecture.md §5). */
val readerDataModule = module {
    single<ReaderRepository> { ReaderRepositoryImpl(get(), get(), get(), get(), get(), get()) }
    single { RemoteChapterRegistry() }
    single<FixtureChapterProvider> { FixtureChapterProvider() }
    single<ReadingProgressLocalDataSource> { ReadingProgressLocalDataSource(get(), get(named("io"))) }
    single<LocalFilePicker> { LocalFilePicker() }
    single<LocalFileRepository> { LocalFileRepositoryImpl(get()) }
    single<PageLoader> { InMemoryPageLoader(scope = CoroutineScope(SupervisorJob()), localFiles = get()) }
    single<ReaderSettingsRepository> { ReaderSettingsRepositoryImpl(get()) }
    single<ReaderSettingsLocalDataSource> { ReaderSettingsLocalDataSource(get(), get(named("io"))) }
}
