package dev.kingverse.domain.library

import dev.kingverse.core.common.KvResult
import kotlinx.coroutines.flow.Flow

/** Expose le flux réactif des collections de l'utilisateur (US-B2). */
class ObserveCollectionsUseCase(private val repository: CollectionRepository) {
    operator fun invoke(): Flow<List<Collection>> = repository.observeCollections()
}

/** Crée une nouvelle collection personnalisée. */
class CreateCollectionUseCase(private val repository: CollectionRepository) {
    suspend operator fun invoke(name: String): KvResult<Collection> = repository.createCollection(name)
}

/** Supprime une collection (les séries qu'elle contient restent dans la bibliothèque). */
class DeleteCollectionUseCase(private val repository: CollectionRepository) {
    suspend operator fun invoke(collectionId: String): KvResult<Unit> = repository.deleteCollection(collectionId)
}

/** Ajoute une série à une collection. */
class AddMangaToCollectionUseCase(private val repository: CollectionRepository) {
    suspend operator fun invoke(collectionId: String, mangaId: String): KvResult<Unit> =
        repository.addMangaToCollection(collectionId, mangaId)
}

/** Retire une série d'une collection. */
class RemoveMangaFromCollectionUseCase(private val repository: CollectionRepository) {
    suspend operator fun invoke(collectionId: String, mangaId: String): KvResult<Unit> =
        repository.removeMangaFromCollection(collectionId, mangaId)
}

/** Expose le flux réactif des séries d'une collection donnée. */
class ObserveMangaInCollectionUseCase(private val repository: CollectionRepository) {
    operator fun invoke(collectionId: String): Flow<List<Manga>> = repository.observeMangaInCollection(collectionId)
}
