package dev.kingverse.domain.reader

import dev.kingverse.core.common.KvResult
import kotlinx.coroutines.flow.Flow

/** Expose le flux réactif des préférences de lecture courantes. */
class ObserveReadingSettingsUseCase(private val repository: ReaderSettingsRepository) {
    operator fun invoke(): Flow<ReadingSettings> = repository.observeSettings()
}

/** Met à jour les préférences de lecture (appliquées immédiatement à toute lecture en cours). */
class UpdateReadingSettingsUseCase(private val repository: ReaderSettingsRepository) {
    suspend operator fun invoke(settings: ReadingSettings): KvResult<Unit> = repository.updateSettings(settings)
}
