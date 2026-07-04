package dev.kingverse.domain.library

import dev.kingverse.core.common.KvResult
import kotlinx.coroutines.flow.Flow

/** Expose le flux réactif de tous les tags existants (pour suggestion/autocomplétion UI). */
class ObserveAllTagsUseCase(private val repository: CollectionRepository) {
    operator fun invoke(): Flow<List<Tag>> = repository.observeAllTags()
}

/** Assigne un tag à une série, en le créant s'il n'existe pas encore. */
class AddTagToMangaUseCase(private val repository: CollectionRepository) {
    suspend operator fun invoke(mangaId: String, tagName: String): KvResult<Unit> {
        val trimmed = tagName.trim()
        if (trimmed.isEmpty()) {
            return KvResult.Failure(
                dev.kingverse.core.common.KvError.Unknown(message = "Le nom du tag ne peut pas être vide"),
            )
        }
        return repository.addTagToManga(mangaId, trimmed)
    }
}

/** Retire un tag d'une série (le tag lui-même reste disponible pour d'autres séries). */
class RemoveTagFromMangaUseCase(private val repository: CollectionRepository) {
    suspend operator fun invoke(mangaId: String, tagId: String): KvResult<Unit> =
        repository.removeTagFromManga(mangaId, tagId)
}

/** Expose le flux réactif des tags d'une série donnée. */
class ObserveTagsForMangaUseCase(private val repository: CollectionRepository) {
    operator fun invoke(mangaId: String): Flow<List<Tag>> = repository.observeTagsForManga(mangaId)
}
