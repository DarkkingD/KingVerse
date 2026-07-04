package dev.kingverse.domain.library

import dev.kingverse.core.common.KvResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertTrue

private class RecordingCollectionRepository : CollectionRepository {
    var lastAddedTag: Pair<String, String>? = null

    override fun observeCollections(): Flow<List<Collection>> = flowOf(emptyList())
    override suspend fun createCollection(name: String): KvResult<Collection> = error("unused")
    override suspend fun deleteCollection(collectionId: String): KvResult<Unit> = error("unused")
    override suspend fun addMangaToCollection(collectionId: String, mangaId: String): KvResult<Unit> = error("unused")
    override suspend fun removeMangaFromCollection(collectionId: String, mangaId: String): KvResult<Unit> = error("unused")
    override fun observeMangaInCollection(collectionId: String): Flow<List<Manga>> = flowOf(emptyList())
    override fun observeAllTags(): Flow<List<Tag>> = flowOf(emptyList())

    override suspend fun addTagToManga(mangaId: String, tagName: String): KvResult<Unit> {
        lastAddedTag = mangaId to tagName
        return KvResult.Success(Unit)
    }

    override suspend fun removeTagFromManga(mangaId: String, tagId: String): KvResult<Unit> = error("unused")
    override fun observeTagsForManga(mangaId: String): Flow<List<Tag>> = flowOf(emptyList())
}

/** Vérifie la validation du nom de tag (US-B2) avant délégation au repository. */
class AddTagToMangaUseCaseTest {

    @Test
    fun `trims whitespace before delegating to the repository`() = runTest {
        val repository = RecordingCollectionRepository()
        val useCase = AddTagToMangaUseCase(repository)

        useCase("manga-1", "  action  ")

        assertTrue(repository.lastAddedTag == ("manga-1" to "action"))
    }

    @Test
    fun `rejects a blank tag name without calling the repository`() = runTest {
        val repository = RecordingCollectionRepository()
        val useCase = AddTagToMangaUseCase(repository)

        val result = useCase("manga-1", "   ")

        assertTrue(result is KvResult.Failure)
        assertTrue(repository.lastAddedTag == null)
    }
}
