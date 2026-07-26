package dev.kingverse.feature.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.kingverse.core.ui.theme.CoreUiStrings
import dev.kingverse.core.ui.theme.LocalAppLanguage
import dev.kingverse.domain.library.Collection
import dev.kingverse.domain.library.Manga

/**
 * Écran Collections (US-B2, 01_PRD.md) : liste, création, et détail d'une collection.
 * Phase 1 : pas de sélecteur de série générique (la bibliothèque n'est encore
 * alimentée que par les fixtures de démonstration, voir 13_Roadmap.md §3).
 *
 * Le bouton retour de la barre du haut a un comportement contextuel : depuis la liste
 * des collections, il ramène à la Bibliothèque ([onBack]) ; depuis le détail d'une
 * collection, il ramène à la liste des collections ([CollectionsEvent.BackToList]).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollectionsScreen(viewModel: CollectionsViewModel, modifier: Modifier = Modifier, onBack: () -> Unit = {}) {
    val state by viewModel.state.collectAsState()
    val language = LocalAppLanguage.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(LibraryStrings.collections(language)) },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (state is CollectionsUiState.DetailView) {
                                viewModel.onEvent(CollectionsEvent.BackToList)
                            } else {
                                onBack()
                            }
                        },
                    ) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = CoreUiStrings.back(language))
                    }
                },
            )
        },
        modifier = modifier,
    ) { padding ->
        when (val current = state) {
            is CollectionsUiState.Loading -> Text(LibraryStrings.loading(language), modifier = Modifier.padding(padding))
            is CollectionsUiState.ListView -> CollectionsListContent(
                collections = current.collections,
                onEvent = viewModel::onEvent,
                modifier = Modifier.fillMaxSize().padding(padding),
            )
            is CollectionsUiState.DetailView -> CollectionDetailContent(
                collection = current.collection,
                manga = current.manga,
                onEvent = viewModel::onEvent,
                modifier = Modifier.fillMaxSize().padding(padding),
            )
        }
    }
}

@Composable
private fun CollectionsListContent(
    collections: List<Collection>,
    onEvent: (CollectionsEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var newCollectionName by remember { mutableStateOf("") }
    val language = LocalAppLanguage.current

    Column(modifier = modifier.padding(16.dp)) {
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            OutlinedTextField(
                value = newCollectionName,
                onValueChange = { newCollectionName = it },
                label = { Text(LibraryStrings.newCollection(language)) },
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = {
                    if (newCollectionName.isNotBlank()) {
                        onEvent(CollectionsEvent.CreateCollection(newCollectionName.trim()))
                        newCollectionName = ""
                    }
                },
                modifier = Modifier.padding(start = 8.dp),
            ) { Text(LibraryStrings.create(language)) }
        }

        if (collections.isEmpty()) {
            Text(
                LibraryStrings.noCollectionsYet(language),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(top = 24.dp),
            )
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize().padding(top = 12.dp)) {
                items(collections, key = { it.id }) { collection ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                            .clickable { onEvent(CollectionsEvent.OpenCollection(collection)) },
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(collection.name, style = MaterialTheme.typography.titleMedium)
                        IconButton(onClick = { onEvent(CollectionsEvent.DeleteCollection(collection.id)) }) {
                            Text("✕")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CollectionDetailContent(
    collection: Collection,
    manga: List<Manga>,
    onEvent: (CollectionsEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val language = LocalAppLanguage.current
    Column(modifier = modifier.padding(16.dp)) {
        Text(collection.name, style = MaterialTheme.typography.headlineSmall)

        Button(
            onClick = { onEvent(CollectionsEvent.AddDemoMangaToCollection(collection.id)) },
            modifier = Modifier.padding(vertical = 12.dp),
        ) { Text(LibraryStrings.addDemoMangaToCollection(language)) }

        if (manga.isEmpty()) {
            Text(LibraryStrings.collectionIsEmpty(language), style = MaterialTheme.typography.bodyMedium)
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(manga, key = { it.id }) { entry ->
                    Text(entry.title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(vertical = 6.dp))
                }
            }
        }
    }
}
