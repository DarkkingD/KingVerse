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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.kingverse.domain.extension.CatalogEntry
import dev.kingverse.domain.extension.Extension
import dev.kingverse.domain.extension.ExtensionStatus

/**
 * Écran de gestion des extensions (06_Extensions.md §2 : couche `feature-extensions`,
 * "catalogue, installation, permissions") : liste les extensions installées (statut,
 * permissions, activer/désactiver, §7) ainsi que le catalogue d'extensions disponibles
 * à l'installation (§8) — vérification de signature réelle avant tout chargement.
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
                actions = {
                    // Installation manuelle (développement/test local, voir le KDoc de
                    // ExtensionCatalogRepository.installFromFile) — distincte du bouton
                    // "Installer" par entrée du catalogue ci-dessous.
                    TextButton(onClick = { viewModel.onEvent(ExtensionsEvent.InstallFromFile) }) {
                        Text("Depuis un fichier")
                    }
                },
            )
        },
        modifier = modifier,
    ) { padding ->
        when (val current = state) {
            is ExtensionsUiState.Loading -> CircularProgressIndicator(modifier = Modifier.padding(padding))
            is ExtensionsUiState.Content -> ExtensionsContent(
                state = current,
                onEvent = viewModel::onEvent,
                modifier = Modifier.fillMaxSize().padding(padding),
            )
        }
    }
}

@Composable
private fun ExtensionsContent(
    state: ExtensionsUiState.Content,
    onEvent: (ExtensionsEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(modifier = modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (state.installError != null) {
            item { InstallErrorBanner(message = state.installError, onDismiss = { onEvent(ExtensionsEvent.DismissInstallError) }) }
        }
        if (state.catalog.isNotEmpty()) {
            item { Text("Catalogue", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(vertical = 4.dp)) }
            items(state.catalog, key = { "catalog-${it.id}" }) { entry ->
                CatalogEntryCard(entry, onEvent)
            }
            item { Text("Installées", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(vertical = 4.dp)) }
        }
        items(state.extensions, key = { it.id }) { extension ->
            ExtensionCard(extension, onEvent)
        }
    }
}

@Composable
private fun InstallErrorBanner(message: String, onDismiss: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            TextButton(onClick = onDismiss) { Text("OK") }
        }
    }
}

@Composable
private fun CatalogEntryCard(entry: CatalogEntry, onEvent: (ExtensionsEvent) -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().padding(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(entry.name, style = MaterialTheme.typography.titleMedium)
                Text("v${entry.version} · API ${entry.apiVersion}", style = MaterialTheme.typography.bodySmall)
                Text(entry.description, style = MaterialTheme.typography.bodySmall)
                if (entry.permissions.isNotEmpty()) {
                    Text(
                        "Permissions : " + entry.permissions.joinToString { it.name },
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            Button(onClick = { onEvent(ExtensionsEvent.InstallFromCatalog(entry.id)) }) { Text("Installer") }
        }
    }
}

@Composable
private fun ExtensionCard(extension: Extension, onEvent: (ExtensionsEvent) -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().padding(4.dp)) {
        Row(
            // mergeDescendants : sans ceci, un lecteur d'écran annonce le Switch seul
            // ("interrupteur, désactivé") sans jamais dire à quelle extension il
            // correspond — fusionner le nœud d'accessibilité de la ligne entière fait
            // lire nom + statut + interrupteur comme un seul arrêt de focus cohérent
            // (03_UI_UX.md, accessibilité : labels).
            modifier = Modifier.fillMaxWidth().padding(16.dp).semantics(mergeDescendants = true) {},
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
