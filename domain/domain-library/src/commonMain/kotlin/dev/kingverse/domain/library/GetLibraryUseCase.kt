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

/** Déclenche une vérification des nouveaux chapitres pour une série (US-B3). */
class CheckForNewChaptersUseCase(private val repository: MangaRepository) {
    suspend operator fun invoke(mangaId: String, sourceId: String, remoteSeriesId: String) =
        repository.checkForNewChapters(mangaId, sourceId, remoteSeriesId)
}

/** Efface le badge "nouveaux chapitres" — appelé à l'ouverture de la fiche série. */
class MarkNewChaptersSeenUseCase(private val repository: MangaRepository) {
    suspend operator fun invoke(mangaId: String) = repository.markNewChaptersSeen(mangaId)
}
