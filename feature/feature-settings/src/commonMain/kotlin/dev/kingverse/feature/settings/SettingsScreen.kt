package dev.kingverse.feature.settings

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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.kingverse.core.common.AppLanguage
import dev.kingverse.core.ui.theme.CoreUiStrings
import dev.kingverse.core.ui.theme.LocalAppLanguage
import dev.kingverse.domain.reader.AppThemeMode
import dev.kingverse.domain.reader.ColorFilter
import dev.kingverse.domain.reader.DoublePageMode
import dev.kingverse.domain.reader.FitMode
import dev.kingverse.domain.reader.ReadingDirection
import dev.kingverse.domain.reader.ReadingMode
import dev.kingverse.domain.reader.ReadingSettings

/**
 * Écran Paramètres (04_Reader.md §8) : édite les préférences de lecture persistées.
 * Toute modification est appliquée et sauvegardée immédiatement (pas de bouton
 * "Enregistrer" séparé), et se répercute en direct sur une lecture déjà en cours,
 * comme le fait `ReaderViewModel` en observant le même flux réactif.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: SettingsViewModel, modifier: Modifier = Modifier, onBack: () -> Unit = {}) {
    val state by viewModel.state.collectAsState()
    val language = LocalAppLanguage.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(SettingsStrings.title(language)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = CoreUiStrings.back(language))
                    }
                },
            )
        },
        modifier = modifier,
    ) { padding ->
        when (val current = state) {
            is SettingsUiState.Loading -> CircularProgressIndicator(modifier = Modifier.padding(padding))
            is SettingsUiState.Content -> SettingsContent(
                settings = current.settings,
                viewModel = viewModel,
                language = language,
                modifier = Modifier.fillMaxSize().padding(padding),
            )
        }
    }
}

@Composable
private fun SettingsContent(
    settings: ReadingSettings,
    viewModel: SettingsViewModel,
    language: AppLanguage,
    modifier: Modifier = Modifier,
) {
    LazyColumn(modifier = modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        item {
            // Langue de l'app (i18n, 01_PRD.md §5) — en tête, au même niveau que le
            // thème visuel : les deux s'appliquent à toute l'interface via
            // KingVerseTheme, pas seulement à l'écran Lecteur.
            SettingsChoiceRow(
                label = SettingsStrings.language(language),
                options = AppLanguage.entries,
                selected = settings.appLanguage,
                labelFor = { SettingsStrings.appLanguageLabel(language, it) },
                onSelect = viewModel::setAppLanguage,
            )
        }
        item {
            // Thème visuel de l'app (03_UI_UX.md §1.4) — placé en premier, distinct des
            // préférences de lecture ci-dessous (mode/sens/ajustement...) même s'il
            // partage la même ligne persistée par pragmatisme (voir AppThemeMode).
            SettingsChoiceRow(
                label = SettingsStrings.theme(language),
                options = AppThemeMode.entries,
                selected = settings.themeMode,
                labelFor = { SettingsStrings.themeModeLabel(language, it) },
                onSelect = viewModel::setThemeMode,
            )
        }
        item {
            SettingsChoiceRow(
                label = SettingsStrings.readingMode(language),
                options = ReadingMode.entries,
                selected = settings.mode,
                labelFor = { SettingsStrings.readingModeLabel(language, it) },
                onSelect = viewModel::setMode,
            )
        }
        item {
            SettingsChoiceRow(
                label = SettingsStrings.readingDirection(language),
                options = ReadingDirection.entries,
                selected = settings.direction,
                labelFor = { SettingsStrings.readingDirectionLabel(language, it) },
                onSelect = viewModel::setDirection,
            )
        }
        item {
            SettingsChoiceRow(
                label = SettingsStrings.pageFit(language),
                options = FitMode.entries,
                selected = settings.fitMode,
                labelFor = { SettingsStrings.fitModeLabel(language, it) },
                onSelect = viewModel::setFitMode,
            )
        }
        item {
            SettingsChoiceRow(
                label = SettingsStrings.doublePage(language),
                options = DoublePageMode.entries,
                selected = settings.doublePage,
                labelFor = { SettingsStrings.doublePageModeLabel(language, it) },
                onSelect = viewModel::setDoublePage,
            )
        }
        item {
            SettingsChoiceRow(
                label = SettingsStrings.colorFilter(language),
                options = ColorFilter.entries,
                selected = settings.colorFilter,
                labelFor = { SettingsStrings.colorFilterLabel(language, it) },
                onSelect = viewModel::setColorFilter,
            )
        }
        item {
            PreloadStepper(
                label = SettingsStrings.preloadAhead(language),
                value = settings.preloadAhead,
                onValueChange = viewModel::setPreloadAhead,
            )
        }
        item {
            PreloadStepper(
                label = SettingsStrings.preloadBehind(language),
                value = settings.preloadBehind,
                onValueChange = viewModel::setPreloadBehind,
            )
        }
        item {
            // US-D3 (05_Downloads.md) : rattaché à ReadingSettings par le même
            // pragmatisme que le thème visuel (voir son KDoc côté domain-reader).
            SettingsChoiceRow(
                label = SettingsStrings.cleanupAfterDays(language),
                options = CLEANUP_AFTER_DAYS_OPTIONS,
                selected = settings.cleanupAfterDays,
                labelFor = { SettingsStrings.cleanupDaysLabel(language, it) },
                onSelect = viewModel::setCleanupAfterDays,
            )
        }
        item {
            // Accessibilité (01_PRD.md §5 : "taille de police ajustable") — appliqué à
            // toute l'interface via KingVerseTheme, pas seulement à l'écran Lecteur.
            SettingsChoiceRow(
                label = SettingsStrings.fontScale(language),
                options = FONT_SCALE_OPTIONS,
                selected = settings.fontScale,
                labelFor = { SettingsStrings.fontScaleLabel(language, it) },
                onSelect = viewModel::setFontScale,
            )
        }
    }
}

private val CLEANUP_AFTER_DAYS_OPTIONS = listOf(0, 7, 30, 90)

private val FONT_SCALE_OPTIONS = listOf(0.85f, 1f, 1.15f, 1.3f)

@Composable
private fun <T> SettingsChoiceRow(
    label: String,
    options: List<T>,
    selected: T,
    labelFor: (T) -> String,
    onSelect: (T) -> Unit,
) {
    Column {
        Text(label, style = MaterialTheme.typography.titleSmall)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(top = 8.dp),
        ) {
            options.forEach { option ->
                FilterChip(
                    selected = option == selected,
                    onClick = { onSelect(option) },
                    label = { Text(labelFor(option)) },
                )
            }
        }
    }
}

@Composable
private fun PreloadStepper(label: String, value: Int, onValueChange: (Int) -> Unit) {
    Column {
        Text(label, style = MaterialTheme.typography.titleSmall)
        Row(
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(top = 8.dp),
        ) {
            IconButton(onClick = { onValueChange(value - 1) }, enabled = value > 1) { Text("−") }
            Text("$value", style = MaterialTheme.typography.bodyLarge)
            IconButton(onClick = { onValueChange(value + 1) }, enabled = value < 5) { Text("+") }
        }
    }
}
