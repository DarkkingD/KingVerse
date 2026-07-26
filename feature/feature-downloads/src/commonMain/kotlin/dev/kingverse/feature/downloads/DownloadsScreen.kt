package dev.kingverse.feature.downloads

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
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import dev.kingverse.domain.download.DownloadStatus
import dev.kingverse.domain.download.DownloadTask

/**
 * Écran Téléchargements (05_Downloads.md §5) : file d'attente, pause/reprise/annulation
 * par tâche. Phase 1 : pas de réordonnancement par glisser-déposer (hors périmètre MVP).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadsScreen(viewModel: DownloadsViewModel, modifier: Modifier = Modifier, onBack: () -> Unit = {}) {
    val state by viewModel.state.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Téléchargements") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Retour")
                    }
                },
                actions = {
                    // US-D3 : nettoyage manuel des chapitres lus, en plus du nettoyage
                    // périodique automatique (voir DownloadsViewModel.onEvent). Respecte
                    // le même seuil "jours" que celui réglé dans Paramètres — pas d'effet
                    // si l'utilisateur a choisi "Jamais".
                    TextButton(onClick = { viewModel.onEvent(DownloadsEvent.CleanupReadDownloads) }) {
                        Text("Nettoyer les chapitres lus")
                    }
                },
            )
        },
        modifier = modifier,
    ) { padding ->
        when (val current = state) {
            is DownloadsUiState.Loading -> CircularProgressIndicator(modifier = Modifier.padding(padding))
            is DownloadsUiState.Content -> DownloadsList(
                tasks = current.tasks,
                onEvent = viewModel::onEvent,
                modifier = Modifier.fillMaxSize().padding(padding),
            )
        }
    }
}

@Composable
private fun DownloadsList(tasks: List<DownloadTask>, onEvent: (DownloadsEvent) -> Unit, modifier: Modifier = Modifier) {
    if (tasks.isEmpty()) {
        Column(modifier = modifier.padding(24.dp)) {
            Text("Aucun téléchargement en cours.", style = MaterialTheme.typography.bodyLarge)
        }
        return
    }
    LazyColumn(modifier = modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(tasks, key = { it.id }) { task -> DownloadCard(task, onEvent) }
    }
}

@Composable
private fun DownloadCard(task: DownloadTask, onEvent: (DownloadsEvent) -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().padding(4.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(task.chapterId, style = MaterialTheme.typography.titleMedium)
            Text(task.status.label(), style = MaterialTheme.typography.bodySmall)

            if (task.totalPages > 0) {
                LinearProgressIndicator(
                    progress = { task.downloadedPages.toFloat() / task.totalPages },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                )
                Text(
                    "${task.downloadedPages} / ${task.totalPages} pages",
                    style = MaterialTheme.typography.labelSmall,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                when (task.status) {
                    DownloadStatus.RUNNING, DownloadStatus.QUEUED ->
                        TextButton(onClick = { onEvent(DownloadsEvent.Pause(task.id)) }) { Text("Pause") }
                    DownloadStatus.PAUSED, DownloadStatus.FAILED ->
                        TextButton(onClick = { onEvent(DownloadsEvent.Resume(task.id)) }) { Text("Reprendre") }
                    else -> Unit
                }
                if (task.status != DownloadStatus.COMPLETED) {
                    TextButton(onClick = { onEvent(DownloadsEvent.Cancel(task.id)) }) { Text("Annuler") }
                }
            }
        }
    }
}

private fun DownloadStatus.label(): String = when (this) {
    DownloadStatus.QUEUED -> "En attente"
    DownloadStatus.RUNNING -> "Téléchargement..."
    DownloadStatus.PAUSED -> "En pause"
    DownloadStatus.COMPLETED -> "Terminé"
    DownloadStatus.FAILED -> "Échec"
    DownloadStatus.CANCELLED -> "Annulé"
}
