package dev.kingverse.feature.library

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.kingverse.core.ui.components.ChapterRow
import dev.kingverse.core.ui.components.EmptyState
import dev.kingverse.core.ui.components.ErrorState
import dev.kingverse.domain.library.Manga
import dev.kingverse.domain.library.MangaStatus
import dev.kingverse.domain.reader.ReaderChapter

/**
 * Fiche série (Route.SeriesDetail, US-B1/E1, Phase 2) : métadonnées et liste de
 * chapitres d'une série déjà présente dans la bibliothèque locale, rafraîchies en
 * direct depuis son extension d'origine. [onOpenChapter] navigue vers le Lecteur avec
 * l'id de chapitre déjà préfixé/résolu par `ReaderRepositoryImpl` (voir son KDoc), et la
 * liste ordonnée des chapitres suivants (US-C5 : passage automatique en fin de lecture).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeriesDetailScreen(
    viewModel: SeriesDetailViewModel,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onOpenChapter: (chapterId: String, remainingChapterIds: List<String>) -> Unit = { _, _ -> },
) {
    val state by viewModel.state.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text((state as? SeriesDetailUiState.Content)?.manga?.title.orEmpty()) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Retour")
                    }
                },
            )
        },
        modifier = modifier,
    ) { padding ->
        when (val current = state) {
            is SeriesDetailUiState.Loading -> CircularProgressIndicator(modifier = Modifier.padding(padding))
            is SeriesDetailUiState.NotFound -> ErrorState(
                message = "Cette série n'est plus dans la bibliothèque.",
                modifier = Modifier.fillMaxSize().padding(padding),
            )
            is SeriesDetailUiState.Content -> SeriesDetailContent(
                state = current,
                onOpenChapter = onOpenChapter,
                onRetry = { viewModel.onEvent(SeriesDetailEvent.Refresh) },
                modifier = Modifier.fillMaxSize().padding(padding),
            )
        }
    }
}

@Composable
private fun SeriesDetailContent(
    state: SeriesDetailUiState.Content,
    onOpenChapter: (chapterId: String, remainingChapterIds: List<String>) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        if (state.isRefreshing) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        MangaHeader(manga = state.manga)

        when {
            state.errorMessage != null && state.chapters.isEmpty() -> ErrorState(
                message = state.errorMessage,
                onRetry = onRetry,
                modifier = Modifier.fillMaxSize(),
            )
            state.chapters.isEmpty() && !state.isRefreshing -> EmptyState(
                message = "Aucun chapitre disponible pour cette série.",
                modifier = Modifier.fillMaxSize(),
            )
            else -> {
                // Ordre de lecture = numéro de chapitre croissant (même convention que
                // MangaChapter.sq: ORDER BY chapter_number ASC) — la liste retournée par
                // l'extension n'est pas garantie déjà triée dans cet ordre.
                val orderedChapters = state.chapters.sortedBy { it.chapterNumber }
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    itemsIndexed(orderedChapters, key = { _, chapter -> chapter.id }) { index, chapter ->
                        ChapterRow(
                            chapterNumber = chapter.chapterNumber,
                            title = chapter.title,
                            dateLabel = null,
                            isRead = false,
                            isDownloaded = false,
                            onClick = {
                                val remaining = orderedChapters.drop(index + 1).map { it.id }
                                onOpenChapter(chapter.id, remaining)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MangaHeader(manga: Manga) {
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        Text(statusLabel(manga.status), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        manga.description?.takeIf { it.isNotBlank() }?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
        }
    }
}

private fun statusLabel(status: MangaStatus): String = when (status) {
    MangaStatus.ONGOING -> "En cours"
    MangaStatus.COMPLETED -> "Terminé"
    MangaStatus.HIATUS -> "En pause"
    MangaStatus.UNKNOWN -> "Statut inconnu"
}
