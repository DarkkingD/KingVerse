package dev.kingverse.domain.reader

import dev.kingverse.core.common.KvResult

/** Récupère la liste ordonnée des pages d'un chapitre (04_Reader.md §9 : gère le cas 0 page). */
class GetChapterPagesUseCase(private val repository: ReaderRepository) {
    suspend operator fun invoke(chapterId: String): KvResult<List<ChapterPage>> =
        repository.getPages(chapterId)
}
