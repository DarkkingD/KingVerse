package dev.kingverse.data.library

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import dev.kingverse.core.common.KvError
import dev.kingverse.core.common.KvResult
import dev.kingverse.core.database.KingVerseDatabase
import dev.kingverse.domain.library.Collection
import dev.kingverse.domain.library.CollectionRepository
import dev.kingverse.domain.library.Manga
import dev.kingverse.domain.library.MangaStatus
import dev.kingverse.domain.library.Tag
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Implémentation du contrat [CollectionRepository] (US-B2, 01_PRD.md).
 * Seul composant de ce fichier à connaître le schéma SQLDelight généré pour les
 * tables `collection`, `collection_manga_cross_ref`, `manga_tag` et
 * `manga_tag_cross_ref` (07_Database.md §3.5-3.6).
 */
class CollectionRepositoryImpl(
    private val database: KingVerseDatabase,
    private val ioDispatcher: CoroutineDispatcher,
) : CollectionRepository {

    override fun observeCollections(): Flow<List<Collection>> =
        database.collectionQueries.observeAll().asFlow().mapToList(ioDispatcher)
            .map { rows -> rows.map { Collection(id = it.id, name = it.name, sortOrder = it.sort_order.toInt()) } }

    override suspend fun createCollection(name: String): KvResult<Collection> =
        try {
            val collection = Collection(id = "col-${System.currentTimeMillis()}", name = name, sortOrder = 0)
            database.collectionQueries.insertOrReplace(collection.id, collection.name, collection.sortOrder.toLong())
            KvResult.Success(collection)
        } catch (t: Throwable) {
            KvResult.Failure(KvError.StorageError(message = t.message ?: "Failed to create collection", cause = t))
        }

    override suspend fun deleteCollection(collectionId: String): KvResult<Unit> =
        try {
            database.collectionQueries.deleteById(collectionId)
            KvResult.Success(Unit)
        } catch (t: Throwable) {
            KvResult.Failure(KvError.StorageError(message = t.message ?: "Failed to delete collection", cause = t))
        }

    override suspend fun addMangaToCollection(collectionId: String, mangaId: String): KvResult<Unit> =
        try {
            database.collectionQueries.addManga(collectionId, mangaId)
            KvResult.Success(Unit)
        } catch (t: Throwable) {
            KvResult.Failure(KvError.StorageError(message = t.message ?: "Failed to add manga to collection", cause = t))
        }

    override suspend fun removeMangaFromCollection(collectionId: String, mangaId: String): KvResult<Unit> =
        try {
            database.collectionQueries.removeManga(collectionId, mangaId)
            KvResult.Success(Unit)
        } catch (t: Throwable) {
            KvResult.Failure(KvError.StorageError(message = t.message ?: "Failed to remove manga from collection", cause = t))
        }

    override fun observeMangaInCollection(collectionId: String): Flow<List<Manga>> =
        database.collectionQueries.observeMangaInCollection(collectionId).asFlow().mapToList(ioDispatcher)
            .map { rows -> rows.map { it.toManga() } }

    override fun observeAllTags(): Flow<List<Tag>> =
        database.mangaTagQueries.observeAll().asFlow().mapToList(ioDispatcher)
            .map { rows -> rows.map { Tag(id = it.id, name = it.name) } }

    override suspend fun addTagToManga(mangaId: String, tagName: String): KvResult<Unit> =
        try {
            val tagId = "tag-$tagName"
            database.mangaTagQueries.insertOrIgnore(tagId, tagName)
            database.mangaTagQueries.linkToManga(mangaId, tagId)
            KvResult.Success(Unit)
        } catch (t: Throwable) {
            KvResult.Failure(KvError.StorageError(message = t.message ?: "Failed to add tag", cause = t))
        }

    override suspend fun removeTagFromManga(mangaId: String, tagId: String): KvResult<Unit> =
        try {
            database.mangaTagQueries.unlinkFromManga(mangaId, tagId)
            KvResult.Success(Unit)
        } catch (t: Throwable) {
            KvResult.Failure(KvError.StorageError(message = t.message ?: "Failed to remove tag", cause = t))
        }

    override fun observeTagsForManga(mangaId: String): Flow<List<Tag>> =
        database.mangaTagQueries.observeTagsForManga(mangaId).asFlow().mapToList(ioDispatcher)
            .map { rows -> rows.map { Tag(id = it.id, name = it.name) } }
}

private fun dev.kingverse.core.database.Manga.toManga(): Manga =
    Manga(
        id = id,
        sourceId = source_id,
        remoteId = remote_id,
        title = title,
        coverUrl = cover_url,
        coverLocalPath = cover_local_path,
        description = description,
        status = runCatching { MangaStatus.valueOf(status) }.getOrDefault(MangaStatus.UNKNOWN),
        lastMetadataSync = last_metadata_sync,
    )
