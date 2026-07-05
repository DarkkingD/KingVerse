package dev.kingverse.domain.reader

import dev.kingverse.core.common.KvResult
import kotlinx.coroutines.flow.Flow

/**
 * Contrat de persistance des préférences de lecture (04_Reader.md §8), implémenté par
 * `data-reader`. Une seule ligne partagée entre Android et Desktop via la même base
 * SQLDelight (US-F2, 01_PRD.md : "mêmes réglages" sur les deux plateformes).
 */
interface ReaderSettingsRepository {
    fun observeSettings(): Flow<ReadingSettings>
    suspend fun updateSettings(settings: ReadingSettings): KvResult<Unit>
}
