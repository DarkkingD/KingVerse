package dev.kingverse.domain.reader

import dev.kingverse.core.common.KvResult

/**
 * Sauvegarde la progression de lecture. Le debounce de 500ms exigé par 04_Reader.md §7
 * est une responsabilité du ViewModel (couche presentation), pas de ce UseCase : ce
 * dernier reste un passe-plat synchrone testable indépendamment du timing UI.
 */
class SaveReadingProgressUseCase(private val repository: ReaderRepository) {
    suspend operator fun invoke(progress: ReadingProgress): KvResult<Unit> = repository.saveProgress(progress)

    /**
     * Détermine si la dernière page a été atteinte à plus de 90% de hauteur visible
     * (04_Reader.md §7) et déclenche le marquage "lu" le cas échéant.
     */
    suspend fun maybeMarkAsRead(
        chapterId: String,
        pageIndex: Int,
        totalPages: Int,
        visibleHeightRatio: Float,
    ): KvResult<Unit> {
        val isLastPage = pageIndex == totalPages - 1
        return if (isLastPage && visibleHeightRatio > READ_THRESHOLD) {
            repository.markAsRead(chapterId)
        } else {
            dev.kingverse.core.common.KvResult.Success(Unit)
        }
    }

    private companion object {
        const val READ_THRESHOLD = 0.9f
    }
}
