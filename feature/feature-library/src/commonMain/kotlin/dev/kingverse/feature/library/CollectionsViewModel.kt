package dev.kingverse.feature.library

import dev.kingverse.domain.library.AddMangaToCollectionUseCase
import dev.kingverse.domain.library.Collection
import dev.kingverse.domain.library.CreateCollectionUseCase
import dev.kingverse.domain.library.DeleteCollectionUseCase
import dev.kingverse.domain.library.ObserveCollectionsUseCase
import dev.kingverse.domain.library.ObserveMangaInCollectionUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

/**
 * ViewModel de l'écran Collections (US-B2). Kotlin pur, à l'instar des autres
 * ViewModels du projet (12_Coding_Standards.md §3).
 */
class CollectionsViewModel(
    private val observeCollections: ObserveCollectionsUseCase,
    private val createCollection: CreateCollectionUseCase,
    private val deleteCollection: DeleteCollectionUseCase,
    private val addMangaToCollection: AddMangaToCollectionUseCase,
    private val observeMangaInCollection: ObserveMangaInCollectionUseCase,
    private val scope: CoroutineScope,
) {
    private val _state = MutableStateFlow<CollectionsUiState>(CollectionsUiState.Loading)
    val state: StateFlow<CollectionsUiState> = _state.asStateFlow()

    init {
        observeCollections()
            .onEach { collections ->
                // Ne remplace la vue liste que si on n'est pas déjà en détail d'une collection.
                if (_state.value !is CollectionsUiState.DetailView) {
                    _state.value = CollectionsUiState.ListView(collections)
                }
            }
            .launchIn(scope)
    }

    fun onEvent(event: CollectionsEvent) {
        when (event) {
            is CollectionsEvent.CreateCollection -> scope.launch { createCollection(event.name) }
            is CollectionsEvent.DeleteCollection -> scope.launch { deleteCollection(event.collectionId) }
            is CollectionsEvent.OpenCollection -> openDetail(event.collection)
            is CollectionsEvent.BackToList -> _state.value = CollectionsUiState.ListView(emptyList())
            is CollectionsEvent.AddDemoMangaToCollection ->
                scope.launch { addMangaToCollection(event.collectionId, DEMO_MANGA_ID) }
        }
    }

    private fun openDetail(collection: Collection) {
        _state.value = CollectionsUiState.DetailView(collection, emptyList())
        observeMangaInCollection(collection.id)
            .onEach { manga -> _state.value = CollectionsUiState.DetailView(collection, manga) }
            .launchIn(scope)
    }

    private companion object {
        // Même identifiant que le manga de démonstration ajouté depuis la Bibliothèque
        // (voir MainActivity/Main.kt) — cohérent avec le reste des fixtures Phase 1.
        const val DEMO_MANGA_ID = "fixture-manga-1"
    }
}
