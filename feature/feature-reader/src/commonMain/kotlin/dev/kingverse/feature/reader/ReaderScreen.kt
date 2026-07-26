package dev.kingverse.feature.reader

import androidx.compose.foundation.Image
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter as ComposeColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import dev.kingverse.core.ui.theme.CoreUiStrings
import dev.kingverse.core.ui.theme.LocalAppLanguage
import dev.kingverse.domain.reader.ChapterPage
import dev.kingverse.domain.reader.ColorFilter
import dev.kingverse.domain.reader.PageLoadStatus
import dev.kingverse.domain.reader.PageLoader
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
fun ReaderScreen(
    viewModel: ReaderViewModel,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    /** US-C5 : appelé une seule fois avec l'id du chapitre suivant dès que le lecteur
     * dépasse la dernière page — à l'appelant de recréer un ReaderViewModel pour ce
     * nouveau chapitre (même pattern que `onOpenChapter` de la fiche série). */
    onNextChapter: (String) -> Unit = {},
) {
    val state by viewModel.state.collectAsState()
    val nextChapterId by viewModel.navigateToNextChapter.collectAsState()
    val language = LocalAppLanguage.current

    LaunchedEffect(nextChapterId) {
        nextChapterId?.let(onNextChapter)
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        when (val current = state) {
            is ReaderUiState.Loading -> CircularProgressIndicator()
            is ReaderUiState.EmptyChapter -> EmptyChapterMessage(language)
            is ReaderUiState.Error -> Text(ReaderStrings.error(language, current.message))
            is ReaderUiState.Content -> when (current.settings.mode) {
                ReadingMode.PAGE -> PageModeReader(
                    current,
                    pageLoader = viewModel.pageLoader,
                    colorFilter = current.settings.colorFilter,
                    onEvent = viewModel::onEvent,
                )
                ReadingMode.WEBTOON -> WebtoonModeReader(
                    current,
                    pageLoader = viewModel.pageLoader,
                    colorFilter = current.settings.colorFilter,
                    onEvent = viewModel::onEvent,
                )
            }
        }

        IconButton(
            onClick = onBack,
            colors = IconButtonDefaults.iconButtonColors(containerColor = Color.Black.copy(alpha = 0.35f)),
            modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
        ) {
            Icon(Icons.Filled.ArrowBack, contentDescription = CoreUiStrings.back(language), tint = Color.White)
        }
    }
}

@Composable
private fun EmptyChapterMessage(language: dev.kingverse.core.common.AppLanguage) {
    // 04_Reader.md §9 : message d'erreur explicite si la source retourne 0 page.
    Text(
        text = ReaderStrings.emptyChapterMessage(language),
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier.padding(24.dp),
    )
}

@Composable
private fun PageModeReader(
    state: ReaderUiState.Content,
    pageLoader: PageLoader,
    colorFilter: ColorFilter,
    onEvent: (ReaderEvent) -> Unit,
) {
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
        PageContent(
            page,
            pageLoader = pageLoader,
            colorFilter = colorFilter,
            onRetry = { onEvent(ReaderEvent.RetryPage(page.index)) },
        )

        Text(
            text = "${state.currentIndex + 1} / ${state.pages.size}",
            modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp),
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

@Composable
private fun WebtoonModeReader(
    state: ReaderUiState.Content,
    pageLoader: PageLoader,
    colorFilter: ColorFilter,
    onEvent: (ReaderEvent) -> Unit,
) {
    // Liste paresseuse : seules les pages proches du viewport sont composées (04_Reader.md §9).
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        items(state.pages, key = { it.index }) { page ->
            Box(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                PageContent(
                    page,
                    pageLoader = pageLoader,
                    colorFilter = colorFilter,
                    onRetry = { onEvent(ReaderEvent.RetryPage(page.index)) },
                )
            }
        }
    }
}

@Composable
private fun PageContent(page: ChapterPage, pageLoader: PageLoader, colorFilter: ColorFilter, onRetry: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        when (page.status) {
            PageLoadStatus.READY -> ReadyPageContent(page, pageLoader, colorFilter)
            PageLoadStatus.LOADING, PageLoadStatus.NOT_LOADED -> CircularProgressIndicator()
            PageLoadStatus.ERROR -> ErrorPagePlaceholder(onRetry, LocalAppLanguage.current)
        }
    }
}

/**
 * Rendu d'une page prête : décode les octets réels quand disponibles (fichiers locaux
 * CBZ/CBR/PDF importés, seule source déjà branchée de bout en bout — voir le KDoc de
 * `InMemoryPageLoader`). Tant que le fetch reste simulé pour les extensions réseau
 * (Phase 2), [bytes] est `null` et l'espace réservé texte d'origine reste affiché — aucune
 * régression pour ces pages-là.
 *
 * [colorFilter] (04_Reader.md §8, réglage `ColorFilter` de `feature-settings`) est
 * appliqué directement sur l'`Image` via `androidx.compose.ui.graphics.ColorMatrix` —
 * jusqu'ici persisté mais jamais consommé par aucun écran, la préférence n'avait donc
 * aucun effet visible malgré une sélection réussie dans Paramètres.
 */
@Composable
private fun ReadyPageContent(page: ChapterPage, pageLoader: PageLoader, colorFilter: ColorFilter) {
    val language = LocalAppLanguage.current
    val bytesFlow = remember(page.chapterId, page.index) { pageLoader.observePageBytes(page.chapterId, page.index) }
    val bytes by bytesFlow.collectAsState()
    val imageBitmap = produceState<ImageBitmap?>(initialValue = null, bytes) {
        value = bytes?.let { decodeToImageBitmap(it) }
    }.value

    if (imageBitmap != null) {
        Image(
            bitmap = imageBitmap,
            contentDescription = ReaderStrings.pagePlaceholder(language, page.index + 1),
            modifier = Modifier.fillMaxWidth(),
            contentScale = ContentScale.FillWidth,
            colorFilter = colorFilter.toComposeColorFilter(),
        )
    } else {
        // Page distante simulée (Phase 2) ou décodage en échec : espace réservé texte.
        Text(ReaderStrings.pagePlaceholder(language, page.index + 1))
    }
}

/** Traduit le réglage de lecture en un filtre Compose réellement applicable à une [Image]. */
private fun ColorFilter.toComposeColorFilter(): ComposeColorFilter? = when (this) {
    ColorFilter.NONE -> null
    ColorFilter.GRAYSCALE -> ComposeColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    ColorFilter.SEPIA -> ComposeColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                0.393f, 0.769f, 0.189f, 0f, 0f,
                0.349f, 0.686f, 0.168f, 0f, 0f,
                0.272f, 0.534f, 0.131f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f,
            ),
        ),
    )
    ColorFilter.DIMMED -> ComposeColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                0.6f, 0f, 0f, 0f, 0f,
                0f, 0.6f, 0f, 0f, 0f,
                0f, 0f, 0.6f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f,
            ),
        ),
    )
}

@Composable
private fun ErrorPagePlaceholder(onRetry: () -> Unit, language: dev.kingverse.core.common.AppLanguage) {
    // 04_Reader.md §9 : placeholder avec bouton retry individuel, sans bloquer les autres pages.
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(ReaderStrings.pageUnavailable(language))
        Button(onClick = onRetry) { Text(CoreUiStrings.retry(language)) }
    }
}
