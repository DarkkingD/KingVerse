package dev.kingverse.feature.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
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
import dev.kingverse.core.ui.components.EmptyState
import dev.kingverse.core.ui.components.ErrorState
import dev.kingverse.core.ui.components.MangaCard
import dev.kingverse.core.ui.theme.LocalAppLanguage
import dev.kingverse.domain.library.LibraryEntry
import dev.kingverse.domain.library.LibrarySortOrder
import dev.kingverse.domain.library.MangaStatus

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
    onOpenSearch: () -> Unit = {},
    /** Import d'un fichier local (CBZ/CBR/PDF, 04_Reader.md) — toujours visible, y compris
     * sur Desktop où la sidebar remplace la barre du haut (contrairement aux actions
     * ci-dessus, ce n'est pas un point de navigation dupliqué par la sidebar). */
    onImportLocalFile: () -> Unit = {},
    /** À `false` sur Desktop : la sidebar persistante (03_UI_UX.md §4) remplace déjà
     * ces boutons de navigation, les dupliquer dans la barre du haut serait confus. */
    showTopBarActions: Boolean = true,
) {
    val state by viewModel.state.collectAsState()
    val language = LocalAppLanguage.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(LibraryStrings.title(language)) },
                actions = {
                    // US-B3 : vérification manuelle des nouveaux chapitres, toujours
                    // visible (pas seulement showTopBarActions) — action, pas un point
                    // de navigation dupliqué par la sidebar Desktop.
                    TextButton(onClick = { viewModel.onEvent(LibraryEvent.CheckForNewChapters) }) {
                        Text(LibraryStrings.checkNewChapters(language))
                    }
                    if (showTopBarActions) {
                        TextButton(onClick = onOpenSearch) { Text(LibraryStrings.search(language)) }
                        TextButton(onClick = onOpenCollections) { Text(LibraryStrings.collections(language)) }
                        TextButton(onClick = onOpenDownloads) { Text(LibraryStrings.downloads(language)) }
                        TextButton(onClick = onOpenExtensions) { Text(LibraryStrings.extensions(language)) }
                        TextButton(onClick = onOpenSettings) { Text(LibraryStrings.settings(language)) }
                    }
                },
            )
        },
        floatingActionButton = {
            // Import de fichier local (CBZ/CBR/PDF) — persistant, indépendant de
            // showTopBarActions : c'est une action, pas un point de navigation dupliqué
            // par la sidebar Desktop.
            ExtendedFloatingActionButton(onClick = onImportLocalFile) {
                Text(LibraryStrings.importFile(language))
            }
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
                    message = LibraryStrings.emptyLibraryMessage(language),
                    onOpenDemoReader = onOpenDemoReader,
                    onEnqueueDemoDownload = onEnqueueDemoDownload,
                    onAddDemoMangaToLibrary = onAddDemoMangaToLibrary,
                )
                is LibraryUiState.Error -> ErrorState(message = LibraryStrings.errorOccurred(language, current.type))
                is LibraryUiState.Content -> Column(modifier = Modifier.fillMaxSize()) {
                    LibraryFilterRow(sortOrder = current.sortOrder, selectedStatuses = current.filter.statuses, onEvent = viewModel::onEvent)
                    LibraryGrid(
                        entries = current.entries,
                        onEvent = viewModel::onEvent,
                        onOpenSeries = onOpenSeries,
                    )
                }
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
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        // État vide standard du design system (03_UI_UX.md §2.2/§6) — le message
        // provient du ViewModel, ce composant reste générique.
        EmptyState(message = message)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Démonstration du moteur de lecture, du téléchargement et de la
            // bibliothèque tant qu'aucune extension réelle ne l'alimente
            // (Phase 2, voir 13_Roadmap.md §3-4).
            val language = LocalAppLanguage.current
            OutlinedButton(onClick = onAddDemoMangaToLibrary) {
                Text(LibraryStrings.addDemoMangaToLibrary(language))
            }
            OutlinedButton(onClick = onOpenDemoReader) {
                Text(LibraryStrings.openDemoReader(language))
            }
            OutlinedButton(onClick = onEnqueueDemoDownload) {
                Text(LibraryStrings.enqueueDemoDownload(language))
            }
        }
    }
}

/**
 * Tri + filtre par statut (US-B4). Puces simples (pas de `LazyRow`) : le nombre de
 * puces est fixe et petit (3 tris + au plus 4 statuts), inutile d'introduire une liste
 * paresseuse pour ça — même choix que `SourceFilterRow` dans `feature-search`.
 */
@Composable
private fun LibraryFilterRow(
    sortOrder: LibrarySortOrder,
    selectedStatuses: Set<MangaStatus>,
    onEvent: (LibraryEvent) -> Unit,
) {
    val language = LocalAppLanguage.current
    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = sortOrder == LibrarySortOrder.TITLE_ASC,
                onClick = { onEvent(LibraryEvent.ChangeSortOrder(LibrarySortOrder.TITLE_ASC)) },
                label = { Text(LibraryStrings.sortAZ(language)) },
            )
            FilterChip(
                selected = sortOrder == LibrarySortOrder.RECENTLY_ADDED,
                onClick = { onEvent(LibraryEvent.ChangeSortOrder(LibrarySortOrder.RECENTLY_ADDED)) },
                label = { Text(LibraryStrings.sortRecentlyAdded(language)) },
            )
            FilterChip(
                selected = sortOrder == LibrarySortOrder.STATUS,
                onClick = { onEvent(LibraryEvent.ChangeSortOrder(LibrarySortOrder.STATUS)) },
                label = { Text(LibraryStrings.sortStatus(language)) },
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
            statusFilterOptions.forEach { status ->
                FilterChip(
                    selected = status in selectedStatuses,
                    onClick = { onEvent(LibraryEvent.ToggleStatusFilter(status)) },
                    label = { Text(LibraryStrings.statusLabel(language, status)) },
                )
            }
        }
    }
}

private val statusFilterOptions = listOf(MangaStatus.ONGOING, MangaStatus.COMPLETED, MangaStatus.HIATUS)

/**
 * Grille de couvertures (03_UI_UX.md §3.1 : "mobile : 3 colonnes, desktop : adaptatif
 * selon largeur"). [GridCells.Adaptive] couvre les deux cas avec une seule déclaration :
 * une largeur minimale de carte de 120dp donne ~3 colonnes en portrait mobile et
 * davantage sur un écran desktop large, sans code spécifique par plateforme.
 */
@Composable
private fun LibraryGrid(
    entries: List<LibraryEntry>,
    onEvent: (LibraryEvent) -> Unit,
    onOpenSeries: (String) -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 120.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(entries, key = { it.manga.id }) { entry ->
            MangaCard(
                title = entry.manga.title,
                unreadCount = entry.newChaptersCount,
                coverUrl = entry.manga.coverUrl,
                onClick = {
                    onEvent(LibraryEvent.OpenSeries(entry.manga.id))
                    onOpenSeries(entry.manga.id)
                },
            )
        }
    }
}
