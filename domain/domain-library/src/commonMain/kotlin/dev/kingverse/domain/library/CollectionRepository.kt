package dev.kingverse.domain.library

import dev.kingverse.core.common.KvResult
import kotlinx.coroutines.flow.Flow

/**
 * Contrat du dépôt de collections et tags (US-B2, 01_PRD.md), implémenté par
 * `data-library`. Séparé de [MangaRepository] pour respecter la responsabilité unique
 * (12_Coding_Standards.md §3) : la bibliothèque de base et son organisation
 * personnalisée sont deux préoccupations distinctes.
 */
interface CollectionRepository {

    fun observeCollections(): Flow<List<Collection>>

    suspend fun createCollection(name: String): KvResult<Collection>

    suspend fun deleteCollection(collectionId: String): KvResult<Unit>

    suspend fun addMangaToCollection(collectionId: String, mangaId: String): KvResult<Unit>

    suspend fun removeMangaFromCollection(collectionId: String, mangaId: String): KvResult<Unit>

    fun observeMangaInCollection(collectionId: String): Flow<List<Manga>>

    fun observeAllTags(): Flow<List<Tag>>

    /** Crée le tag s'il n'existe pas encore (nom unique, 07_Database.md §3.6) et l'associe à la série. */
    suspend fun addTagToManga(mangaId: String, tagName: String): KvResult<Unit>

    suspend fun removeTagFromManga(mangaId: String, tagId: String): KvResult<Unit>

    fun observeTagsForManga(mangaId: String): Flow<List<Tag>>
}
