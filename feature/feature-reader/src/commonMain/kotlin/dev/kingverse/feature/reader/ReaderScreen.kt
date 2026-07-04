package dev.kingverse.feature.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import dev.kingverse.domain.reader.ChapterPage
import dev.kingverse.domain.reader.PageLoadStatus
import dev.kingverse.domain.reader.ReadingMode

/**
 * Écran Lecteur — implémente les deux modes de 04_Reader.md §2 : Page (tap gauche/droite
 * pour naviguer, §8) et Webtoon (scroll continu, liste paresseuse — §9 : jamais de
 * chargement de la liste complète des pages en mémoire UI d'un coup).
 *
 * Composable pur : aucune logique métier, uniquement consommation de [ReaderUiState] et
 * émission de [ReaderEvent] (12_Coding_Standards.md §3), comme `LibraryScreen`.
 *
 * Pas de barre de navigation permanente (lecture plein écran) : un petit bouton retour
 * semi-transparent reste visible en superposition, seule façon de quitter le lecteur
 * en dehors du bouton système Android ou de la touche Échap sur Desktop.
 */
@Composable
fun ReaderScreen(viewModel: ReaderViewModel, modifier: Modifier = Modifier, onBack: () -> Unit = {}) {
    val state by viewModel.state.collectAsState()

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        when (val current = state) {
            is ReaderUiState.Loading -> CircularProgressIndicator()
            is ReaderUiState.EmptyChapter -> EmptyChapterMessage()
            is ReaderUiState.Error -> Text("Erreur : ${current.message}")
            is ReaderUiState.Content -> when (current.settings.mode) {
                ReadingMode.PAGE -> PageModeReader(current, onEvent = viewModel::onEvent)
                ReadingMode.WEBTOON -> WebtoonModeReader(current, onEvent = viewModel::onEvent)
            }
        }

        IconButton(
            onClick = onBack,
            colors = IconButtonDefaults.iconButtonColors(containerColor = Color.Black.copy(alpha = 0.35f)),
            modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
        ) {
            Icon(Icons.Filled.ArrowBack, contentDescription = "Retour", tint = Color.White)
        }
    }
}

@Composable
private fun EmptyChapterMessage() {
    // 04_Reader.md §9 : message d'erreur explicite si la source retourne 0 page.
    Text(
        text = "Ce chapitre ne contient aucune page. Vérifiez la source ou réessayez plus tard.",
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier.padding(24.dp),
    )
}

@Composable
private fun PageModeReader(state: ReaderUiState.Content, onEvent: (ReaderEvent) -> Unit) {
    val page = state.pages[state.currentIndex]
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(state.currentIndex) {
                detectTapGestures { offset ->
                    // Zones de tap configurables (§8) : gauche=précédent, droite=suivant,
                    // inversées automatiquement en RTL (manga japonais).
                    val tappedLeft = offset.x < size.width / 2
                    val goPrevious = if (state.settings.direction == dev.kingverse.domain.reader.ReadingDirection.RTL) {
                        !tappedLeft
                    } else {
                        tappedLeft
                    }
                    onEvent(if (goPrevious) ReaderEvent.PreviousPage else ReaderEvent.NextPage)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        PageContent(page, onRetry = { onEvent(ReaderEvent.RetryPage(page.index)) })

        Text(
            text = "${state.currentIndex + 1} / ${state.pages.size}",
            modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp),
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

@Composable
private fun WebtoonModeReader(state: ReaderUiState.Content, onEvent: (ReaderEvent) -> Unit) {
    // Liste paresseuse : seules les pages proches du viewport sont composées (04_Reader.md §9).
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        items(state.pages, key = { it.index }) { page ->
            Box(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                PageContent(page, onRetry = { onEvent(ReaderEvent.RetryPage(page.index)) })
            }
        }
    }
}

@Composable
private fun PageContent(page: ChapterPage, onRetry: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        when (page.status) {
            PageLoadStatus.READY -> Text("Page ${page.index + 1}") // rendu bitmap réel branché en Phase 2
            PageLoadStatus.LOADING, PageLoadStatus.NOT_LOADED -> CircularProgressIndicator()
            PageLoadStatus.ERROR -> ErrorPagePlaceholder(onRetry)
        }
    }
}

@Composable
private fun ErrorPagePlaceholder(onRetry: () -> Unit) {
    // 04_Reader.md §9 : placeholder avec bouton retry individuel, sans bloquer les autres pages.
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Page indisponible")
        Button(onClick = onRetry) { Text("Réessayer") }
    }
}
