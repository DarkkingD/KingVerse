package dev.kingverse.domain.library

import dev.kingverse.core.common.KvResult

/** Ajoute une série à la bibliothèque locale de l'utilisateur. */
class AddToLibraryUseCase(private val repository: MangaRepository) {
    suspend operator fun invoke(manga: Manga): KvResult<Unit> = repository.addToLibrary(manga)
}
