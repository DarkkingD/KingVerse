package dev.kingverse.domain.library

import dev.kingverse.core.common.KvResult

/** Retire une série de la bibliothèque locale de l'utilisateur. */
class RemoveFromLibraryUseCase(private val repository: MangaRepository) {
    suspend operator fun invoke(mangaId: String): KvResult<Unit> = repository.removeFromLibrary(mangaId)
}
