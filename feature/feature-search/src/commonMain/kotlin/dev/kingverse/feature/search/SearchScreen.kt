package dev.kingverse.feature.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import dev.kingverse.core.ui.components.EmptyState
import dev.kingverse.core.ui.components.SourceChip
import dev.kingverse.core.ui.theme.CoreUiStrings
import dev.kingverse.core.ui.theme.LocalAppLanguage
import dev.kingverse.domain.search.AggregatedSeriesResult
import dev.kingverse.domain.search.SourceMatch

/**
 * Écran Recherche multi-sources (01_PRD.md §3.3, US-A1/A2/A3) : interroge toutes les
 * extensions actives en parallèle, affiche les résultats au fur et à mesure qu'ils
 * arrivent, regroupés par titre normalisé, avec filtres par source/langue et
 * historique des recherches récentes.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(viewModel: SearchViewModel, modifier: Modifier = Modifier, onBack: () -> Unit = {}) {
    val state by viewModel.state.collectAsState()
    val language = LocalAppLanguage.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(SearchStrings.title(language)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = CoreUiStrings.back(language))
                    }
                },
            )
        },
        modifier = modifier,
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                value = state.query,
                onValueChange = { viewModel.onEvent(SearchEvent.QueryChanged(it)) },
                label = { Text(SearchStrings.titleField(language)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { viewModel.onEvent(SearchEvent.Submit) }),
                modifier = Modifier.fillMaxWidth().padding(12.dp),
            )

            if (state.isSearching) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            if (state.availableSources.isNotEmpty()) {
                SourceFilterRow(state = state, onEvent = viewModel::onEvent)
            }

            when {
                state.query.isBlank() && state.recentSearches.isNotEmpty() ->
                    RecentSearchesSection(recentSearches = state.recentSearches, onEvent = viewModel::onEvent)
                state.results.isEmpty() && state.query.isNotBlank() && !state.isSearching ->
                    EmptyState(message = SearchStrings.noResultsFor(language, state.query))
                else ->
                    ResultsList(results = state.results, onEvent = viewModel::onEvent)
            }
        }
    }
}

@Composable
private fun SourceFilterRow(state: SearchUiState, onEvent: (SearchEvent) -> Unit) {
    val language = LocalAppLanguage.current
    val languages = state.availableSources.map { it.language }.distinct()
    Column(modifier = Modifier.padding(horizontal = 12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // "Toutes" : cherche dans toutes les extensions actives en une seule fois
            // (US-A1) — rend explicite ce qui équivaut sinon à "aucune puce
            // sélectionnée", pas évident pour l'utilisateur sans ce chip dédié.
            FilterChip(
                selected = state.selectedSourceIds.isEmpty(),
                onClick = { onEvent(SearchEvent.SelectAllSources) },
                label = { Text(SearchStrings.allSources(language)) },
            )
            state.availableSources.forEach { source ->
                FilterChip(
                    selected = source.sourceId in state.selectedSourceIds,
                    onClick = { onEvent(SearchEvent.ToggleSourceFilter(source.sourceId)) },
                    label = { Text(source.sourceName) },
                )
            }
        }
        if (languages.size > 1) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                languages.forEach { language ->
                    FilterChip(
                        selected = language in state.selectedLanguages,
                        onClick = { onEvent(SearchEvent.ToggleLanguageFilter(language)) },
                        label = { Text(language.uppercase()) },
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentSearchesSection(recentSearches: List<String>, onEvent: (SearchEvent) -> Unit) {
    val language = LocalAppLanguage.current
    Column(modifier = Modifier.padding(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(SearchStrings.recentSearches(language), style = MaterialTheme.typography.titleSmall)
            TextButton(onClick = { onEvent(SearchEvent.ClearRecentSearches) }) { Text(SearchStrings.clear(language)) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
            recentSearches.forEach { query ->
                FilterChip(
                    selected = false,
                    onClick = { onEvent(SearchEvent.SelectRecentSearch(query)) },
                    label = { Text(query) },
                )
            }
        }
    }
}

@Composable
private fun ResultsList(results: List<AggregatedSeriesResult>, onEvent: (SearchEvent) -> Unit) {
    LazyColumn(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(results, key = { it.normalizedTitle }) { result ->
            ResultCard(result = result, onEvent = onEvent)
        }
    }
}

@Composable
private fun ResultCard(result: AggregatedSeriesResult, onEvent: (SearchEvent) -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(result.displayTitle, style = MaterialTheme.typography.titleMedium)
            result.matches.forEach { match ->
                SourceMatchRow(match = match, onAdd = { onEvent(SearchEvent.AddToLibrary(result.displayTitle, match)) })
            }
        }
    }
}

@Composable
private fun SourceMatchRow(match: SourceMatch, onAdd: () -> Unit) {
    val language = LocalAppLanguage.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SourceChip(sourceName = "${match.sourceName} · ${match.sourceLanguage.uppercase()}")
        TextButton(onClick = onAdd) { Text(SearchStrings.add(language)) }
    }
}
