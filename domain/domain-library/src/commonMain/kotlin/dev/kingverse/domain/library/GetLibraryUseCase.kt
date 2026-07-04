package dev.kingverse.domain.library

import kotlinx.coroutines.flow.Flow

/**
 * Expose le flux réactif de la bibliothèque locale de l'utilisateur.
 *
 * Voir 02_Architecture.md §3 : toute donnée affichée par l'UI provient d'un [Flow]
 * réactif issu de la base locale, jamais d'une lecture directe d'extension.
 */
class GetLibraryUseCase(private val repository: MangaRepository) {
    operator fun invoke(): Flow<List<LibraryEntry>> = repository.observeLibrary()
}
