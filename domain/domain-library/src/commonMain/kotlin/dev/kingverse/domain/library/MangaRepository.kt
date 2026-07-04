package dev.kingverse.domain.library

import dev.kingverse.core.common.KvResult
import kotlinx.coroutines.flow.Flow

/**
 * Contrat du dépôt de séries, implémenté par `data-library` (02_Architecture.md §4).
 * L'UI ne consomme jamais cette interface directement : elle passe systématiquement
 * par un UseCase (12_Coding_Standards.md §3).
 */
interface MangaRepository {

    /** Source unique de vérité pour l'écran Bibliothèque, réactive (offline-first). */
    fun observeLibrary(): Flow<List<LibraryEntry>>

    /** Rafraîchit les métadonnées d'une série depuis sa source/extension d'origine. */
    suspend fun refreshSeries(sourceId: String, mangaId: String): KvResult<Manga>

    /** Ajoute une série à la bibliothèque locale. */
    suspend fun addToLibrary(manga: Manga): KvResult<Unit>

    /** Retire une série de la bibliothèque locale (la série elle-même reste en cache). */
    suspend fun removeFromLibrary(mangaId: String): KvResult<Unit>
}
