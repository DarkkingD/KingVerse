package dev.kingverse.feature.extensions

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.kingverse.domain.extension.Extension
import dev.kingverse.domain.extension.ExtensionStatus

/**
 * Écran de gestion des extensions (06_Extensions.md §2 : couche `feature-extensions`,
 * \"catalogue, installation, permissions\"). Phase 1 : liste l'extension de référence
 * bundlée avec ses permissions déclarées et un contrôle activer/désactiver (§7).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExtensionsScreen(viewModel: ExtensionsViewModel, modifier: Modifier = Modifier, onBack: () -> Unit = {}) {
    val state by viewModel.state.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Extensions") },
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
            is ExtensionsUiState.Loading -> CircularProgressIndicator(modifier = Modifier.padding(padding))
            is ExtensionsUiState.Content -> ExtensionsList(
                extensions = current.extensions,
                onEvent = viewModel::onEvent,
                modifier = Modifier.fillMaxSize().padding(padding),
            )
        }
    }
}

@Composable
private fun ExtensionsList(
    extensions: List<Extension>,
    onEvent: (ExtensionsEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(modifier = modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(extensions, key = { it.id }) { extension ->
            ExtensionCard(extension, onEvent)
        }
    }
}

@Composable
private fun ExtensionCard(extension: Extension, onEvent: (ExtensionsEvent) -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().padding(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(extension.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    "v${extension.version} · API ${extension.apiVersion} · ${extension.status.label()}",
                    style = MaterialTheme.typography.bodySmall,
                )
                if (extension.permissions.isNotEmpty()) {
                    Text(
                        "Permissions : " + extension.permissions.joinToString { it.name },
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            Switch(
                checked = extension.status == ExtensionStatus.ACTIVE,
                onCheckedChange = { enabled -> onEvent(ExtensionsEvent.SetEnabled(extension.id, enabled)) },
                enabled = extension.status != ExtensionStatus.ERROR,
            )
        }
    }
}

private fun ExtensionStatus.label(): String = when (this) {
    ExtensionStatus.ACTIVE -> "Active"
    ExtensionStatus.DISABLED -> "Désactivée"
    ExtensionStatus.ERROR -> "Erreur"
}
