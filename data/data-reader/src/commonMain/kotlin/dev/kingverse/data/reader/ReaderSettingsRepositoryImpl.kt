package dev.kingverse.data.reader

import dev.kingverse.core.common.KvError
import dev.kingverse.core.common.KvResult
import dev.kingverse.domain.reader.ReaderSettingsRepository
import dev.kingverse.domain.reader.ReadingSettings
import kotlinx.coroutines.flow.Flow

class ReaderSettingsRepositoryImpl(
    private val localDataSource: ReaderSettingsLocalDataSource,
) : ReaderSettingsRepository {

    override fun observeSettings(): Flow<ReadingSettings> = localDataSource.observe()

    override suspend fun updateSettings(settings: ReadingSettings): KvResult<Unit> =
        try {
            localDataSource.upsert(settings)
            KvResult.Success(Unit)
        } catch (t: Throwable) {
            KvResult.Failure(KvError.StorageError(message = t.message ?: "Failed to save reading settings", cause = t))
        }
}
