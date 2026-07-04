package dev.kingverse.feature.library

import dev.kingverse.domain.library.Collection
import dev.kingverse.domain.library.Manga

/** État UI de l'écran Collections (US-B2, 01_PRD.md). */
sealed interface CollectionsUiState {
    data object Loading : CollectionsUiState
    data class ListView(val collections: List<Collection>) : CollectionsUiState
    data class DetailView(val collection: Collection, val manga: List<Manga>) : CollectionsUiState
}

/** Événements émis par l'écran Collections vers le ViewModel. */
sealed interface CollectionsEvent {
    data class CreateCollection(val name: String) : CollectionsEvent
    data class DeleteCollection(val collectionId: String) : CollectionsEvent
    data class OpenCollection(val collection: Collection) : CollectionsEvent
    data object BackToList : CollectionsEvent
    /** Ajoute la série de démonstration à la collection actuellement ouverte (Phase 1, fixtures). */
    data class AddDemoMangaToCollection(val collectionId: String) : CollectionsEvent
}
