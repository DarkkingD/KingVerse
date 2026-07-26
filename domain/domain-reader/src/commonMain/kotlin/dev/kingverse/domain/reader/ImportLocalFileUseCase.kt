package dev.kingverse.domain.reader

import dev.kingverse.core.common.KvResult

/**
 * Déclenche l'import d'un fichier local (CBZ/CBR/PDF) depuis le stockage de l'appareil
 * et retourne le chapitre prêt à être ouvert dans le Reader Engine — l'écran appelant
 * n'a qu'à naviguer vers `Route.Reader(chapterId = result.value.id)` en cas de succès,
 * exactement comme pour le chapitre de démonstration (`MainActivity.kt`/`Main.kt`).
 */
class ImportLocalFileUseCase(private val repository: LocalFileRepository) {
    suspend operator fun invoke(): KvResult<ReaderChapter> = repository.pickAndOpenFile()
}
