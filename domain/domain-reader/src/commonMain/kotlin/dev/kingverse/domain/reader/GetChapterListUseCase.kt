package dev.kingverse.domain.reader

import dev.kingverse.core.common.KvResult

/** Récupère la liste des chapitres d'une série depuis son extension d'origine (fiche série, Phase 2). */
class GetChapterListUseCase(private val repository: ReaderRepository) {
    suspend operator fun invoke(mangaId: String, sourceId: String, remoteSeriesId: String): KvResult<List<ReaderChapter>> =
        repository.getChapterList(mangaId, sourceId, remoteSeriesId)
}
