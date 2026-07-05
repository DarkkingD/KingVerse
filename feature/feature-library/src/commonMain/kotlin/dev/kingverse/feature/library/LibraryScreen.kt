package dev.kingverse.feature.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.kingverse.domain.library.LibraryEntry

/**
 * Écran Bibliothèque — livrable de Phase 0 (13_Roadmap.md §2) : affiche un état vide
 * fonctionnel, branché sur le Flow réactif réel de la base locale.
 *
 * Composable pur : aucune logique métier, uniquement consommation de [LibraryUiState]
 * et émission de [LibraryEvent] (12_Coding_Standards.md §3).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    viewModel: LibraryViewModel,
    modifier: Modifier = Modifier,
    onOpenSeries: (String) -> Unit = {},
    /** Points d'entrée temporaires vers le lecteur, les téléchargements et la
     * bibliothèque en Phase 1 (pas de flux de recherche réel — 13_Roadmap.md §3). */
    onOpenDemoReader: () -> Unit = {},
    onEnqueueDemoDownload: () -> Unit = {},
    onAddDemoMangaToLibrary: () -> Unit = {},
    onOpenExtensions: () -> Unit = {},
    onOpenDownloads: () -> Unit = {},
    onOpenCollections: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    /** À `false` sur Desktop : la sidebar persistante (03_UI_UX.md §4) remplace déjà
     * ces boutons de navigation, les dupliquer dans la barre du haut serait confus. */
    showTopBarActions: Boolean = true,
) {
    val state by viewModel.state.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Bibliothèque") },
                actions = {
                    if (showTopBarActions) {
                        TextButton(onClick = onOpenCollections) { Text("Collections") }
                        TextButton(onClick = onOpenDownloads) { Text("Téléchargements") }
                        TextButton(onClick = onOpenExtensions) { Text("Extensions") }
                        TextButton(onClick = onOpenSettings) { Text("Paramètres") }
                    }
                },
            )
        },
        modifier = modifier,
    ) { padding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.Center,
        ) {
            when (val current = state) {
                is LibraryUiState.Loading -> CircularProgressIndicator()
                is LibraryUiState.Empty -> EmptyLibraryContent(
                    message = current.message,
                    onOpenDemoReader = onOpenDemoReader,
                    onEnqueueDemoDownload = onEnqueueDemoDownload,
                    onAddDemoMangaToLibrary = onAddDemoMangaToLibrary,
                )
                is LibraryUiState.Error -> Text("Une erreur est survenue (${current.type})")
                is LibraryUiState.Content -> LibraryGrid(
                    entries = current.entries,
                    onEvent = viewModel::onEvent,
                    onOpenSeries = onOpenSeries,
                )
            }
        }
    }
}

@Composable
private fun EmptyLibraryContent(
    message: String,
    onOpenDemoReader: () -> Unit,
    onEnqueueDemoDownload: () -> Unit,
    onAddDemoMangaToLibrary: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(message, style = MaterialTheme.typography.bodyLarge)
        // Démonstration du moteur de lecture, du téléchargement et de la bibliothèque
        // tant qu'aucune extension réelle ne l'alimente (Phase 2, voir 13_Roadmap.md §3-4).
        OutlinedButton(onClick = onAddDemoMangaToLibrary) {
            Text("Ajouter la série de démonstration à la bibliothèque")
        }
        OutlinedButton(onClick = onOpenDemoReader) {
            Text("Ouvrir le chapitre de démonstration")
        }
        OutlinedButton(onClick = onEnqueueDemoDownload) {
            Text("Télécharger le chapitre de démonstration")
        }
    }
}

@Composable
private fun LibraryGrid(
    entries: List<LibraryEntry>,
    onEvent: (LibraryEvent) -> Unit,
    onOpenSeries: (String) -> Unit,
) {
    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        items(entries, key = { it.manga.id }) { entry ->
            Text(
                text = entry.manga.title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier
                    .padding(vertical = 8.dp)
                    .clickable {
                        onEvent(LibraryEvent.OpenSeries(entry.manga.id))
                        onOpenSeries(entry.manga.id)
                    },
            )
        }
    }
}
