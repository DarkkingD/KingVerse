package dev.kingverse.domain.reader

import kotlinx.coroutines.flow.Flow

/** Permet la reprise automatique à la position exacte (04_Reader.md §7). */
class ObserveReadingProgressUseCase(private val repository: ReaderRepository) {
    operator fun invoke(chapterId: String): Flow<ReadingProgress?> = repository.observeProgress(chapterId)
}
