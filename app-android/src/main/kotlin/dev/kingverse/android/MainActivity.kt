package dev.kingverse.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import dev.kingverse.core.ui.navigation.Route
import dev.kingverse.core.ui.theme.CoreUiStrings
import dev.kingverse.core.ui.theme.KingVerseTheme
import dev.kingverse.core.ui.theme.LocalAppLanguage
import dev.kingverse.core.common.KvResult
import dev.kingverse.data.extension.AndroidExtensionFilePickerBridge
import dev.kingverse.data.reader.AndroidFilePickerBridge
import dev.kingverse.domain.download.CancelDownloadUseCase
import dev.kingverse.domain.download.CleanupReadDownloadsUseCase
import dev.kingverse.domain.download.EnqueueDownloadUseCase
import dev.kingverse.domain.download.ObserveDownloadQueueUseCase
import dev.kingverse.domain.download.PauseDownloadUseCase
import dev.kingverse.domain.download.ResumeDownloadUseCase
import dev.kingverse.domain.extension.InstallExtensionFromCatalogUseCase
import dev.kingverse.domain.extension.InstallExtensionFromFileUseCase
import dev.kingverse.domain.extension.ListExtensionsUseCase
import dev.kingverse.domain.extension.ObserveExtensionCatalogUseCase
import dev.kingverse.domain.extension.ToggleExtensionUseCase
import dev.kingverse.domain.extension.UninstallExtensionUseCase
import dev.kingverse.domain.library.AddMangaToCollectionUseCase
import dev.kingverse.domain.library.AddToLibraryUseCase
import dev.kingverse.domain.library.CheckForNewChaptersUseCase
import dev.kingverse.domain.library.CreateCollectionUseCase
import dev.kingverse.domain.library.DeleteCollectionUseCase
import dev.kingverse.domain.library.GetLibraryUseCase
import dev.kingverse.domain.library.Manga
import dev.kingverse.domain.library.MangaStatus
import dev.kingverse.domain.library.MarkNewChaptersSeenUseCase
import dev.kingverse.domain.library.ObserveCollectionsUseCase
import dev.kingverse.domain.library.ObserveMangaInCollectionUseCase
import dev.kingverse.domain.library.RefreshSeriesUseCase
import dev.kingverse.domain.library.RemoveFromLibraryUseCase
import dev.kingverse.domain.library.SortLibraryEntriesUseCase
import dev.kingverse.domain.reader.AppThemeMode
import dev.kingverse.domain.reader.ComputePreloadWindowUseCase
import dev.kingverse.domain.reader.GetChapterListUseCase
import dev.kingverse.domain.reader.ObserveReadingSettingsUseCase
import dev.kingverse.domain.reader.GetChapterPagesUseCase
import dev.kingverse.domain.reader.ImportLocalFileUseCase
import dev.kingverse.domain.reader.PageLoader
import dev.kingverse.domain.reader.ReaderRepository
import dev.kingverse.domain.reader.ReadingSettings
import dev.kingverse.domain.reader.SaveReadingProgressUseCase
import dev.kingverse.domain.search.ClearRecentSearchesUseCase
import dev.kingverse.domain.search.ObserveRecentSearchesUseCase
import dev.kingverse.domain.search.ObserveSearchableSourcesUseCase
import dev.kingverse.domain.search.RecordSearchUseCase
import dev.kingverse.domain.search.SearchAcrossSourcesUseCase
import dev.kingverse.feature.downloads.DownloadsScreen
import dev.kingverse.feature.downloads.DownloadsViewModel
import dev.kingverse.feature.extensions.ExtensionsScreen
import dev.kingverse.feature.extensions.ExtensionsViewModel
import dev.kingverse.feature.library.CollectionsScreen
import dev.kingverse.feature.library.CollectionsViewModel
import dev.kingverse.feature.library.LibraryScreen
import dev.kingverse.feature.library.LibraryViewModel
import dev.kingverse.feature.library.SeriesDetailScreen
import dev.kingverse.feature.library.SeriesDetailViewModel
import dev.kingverse.feature.reader.ReaderScreen
import dev.kingverse.feature.reader.ReaderViewModel
import dev.kingverse.feature.search.SearchScreen
import dev.kingverse.feature.search.SearchViewModel
import dev.kingverse.feature.settings.SettingsScreen
import dev.kingverse.feature.settings.SettingsViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.mp.KoinPlatformTools

/**
 * Activité unique Android. Livrable Phase 1 (13_Roadmap.md §3) :
 * navigation Bibliothèque ↔ Lecteur ↔ Extensions ↔ Téléchargements ↔ Collections,
 * branchée sur les modules réels.
 */
class MainActivity : ComponentActivity() {

    // Enregistré au niveau Activity (contrainte Android : registerForActivityResult ne peut
    // être appelé qu'avant l'état STARTED), puis relayé à data-reader via AndroidFilePickerBridge
    // — voir le KDoc de ce dernier pour le détail du contrat suspend/callback.
    private val pickLocalFileLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        AndroidFilePickerBridge.onResult(uri)
    }

    // Même contrainte/pattern que pickLocalFileLauncher ci-dessus, pour l'installation
    // manuelle d'extension (.jar dexé) — un launcher distinct par bridge, un
    // ActivityResultLauncher Android ne pouvant relayer qu'un seul callback.
    private val pickExtensionFileLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        AndroidExtensionFilePickerBridge.onResult(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Filet de sécurité : garantit que Koin est démarré avant le moindre rendu
        // Compose, même si Application.onCreate() n'a pas tourné pour une raison
        // quelconque (voir le KDoc de ensureKoinStarted).
        ensureKoinStarted(applicationContext)

        AndroidFilePickerBridge.launcher = { mimeTypes -> pickLocalFileLauncher.launch(mimeTypes) }
        AndroidExtensionFilePickerBridge.launcher = { mimeTypes -> pickExtensionFileLauncher.launch(mimeTypes) }

        setContent {
            val themeSettingsFlow = remember { koinGet<ObserveReadingSettingsUseCase>()() }
            val themeSettings by themeSettingsFlow.collectAsState(initial = ReadingSettings())
            KingVerseTheme(
                useDarkTheme = themeSettings.themeMode == AppThemeMode.DARK,
                fontScale = themeSettings.fontScale,
                appLanguage = themeSettings.appLanguage,
            ) {
                KingVerseNavHost()
            }
        }
    }
}

/** Résolution Koin globale, utilisée dans les Composables sans dépendre du Context Android. */
private inline fun <reified T : Any> koinGet(): T = KoinPlatformTools.defaultContext().get().get()

/** Chapitre/série de démonstration partagés par le lecteur, les téléchargements et la
 * bibliothèque (fixtures Phase 1, cohérentes avec [dev.kingverse.data.reader.FixtureChapterProvider]
 * et [dev.kingverse.data.extension.ReferenceContentSource]). */
private const val DEMO_CHAPTER_ID = "fixture-ch-1"
private const val DEMO_MANGA_ID = "fixture-manga-1"
private const val DEMO_SOURCE_ID = "kingverse-reference"
private const val DEMO_CHAPTER_TOTAL_PAGES = 12
private const val DEMO_MANGA_TITLE = "Chroniques de Référence"

@Composable
private fun KingVerseNavHost() {
    var route by remember { mutableStateOf<Route>(Route.Library) }
    val composableScope = rememberCoroutineScope()

    // Message d'erreur du dernier import de fichier local échoué (format non reconnu,
    // fichier corrompu, permission refusée...). Avant ce correctif, un KvResult.Failure
    // ici était simplement ignoré (`is KvResult.Failure -> Unit`) : l'app avait l'air de
    // ne rien faire, sans qu'aucun message n'explique pourquoi (ex. tenter d'ouvrir un
    // .epub, format non supporté — seuls .cbz/.cbr/.pdf le sont).
    var importErrorMessage by remember { mutableStateOf<String?>(null) }

    // Bouton/geste retour système Android : ramène à la Bibliothèque plutôt que
    // de quitter l'application (aucune pile de navigation native n'étant utilisée
    // ici, sans ceci le bouton retour fermait directement l'app).
    BackHandler(enabled = route !is Route.Library) { route = Route.Library }

    importErrorMessage?.let { message ->
        val language = LocalAppLanguage.current
        AlertDialog(
            onDismissRequest = { importErrorMessage = null },
            confirmButton = { TextButton(onClick = { importErrorMessage = null }) { Text(CoreUiStrings.ok(language)) } },
            title = { Text(CoreUiStrings.importFailedTitle(language)) },
            text = { Text(message) },
        )
    }

    when (val current = route) {
        is Route.Library -> {
            val viewModel = remember {
                LibraryViewModel(
                    getLibrary = koinGet<GetLibraryUseCase>(),
                    removeFromLibrary = koinGet<RemoveFromLibraryUseCase>(),
                    sortLibraryEntries = koinGet<SortLibraryEntriesUseCase>(),
                    checkForNewChapters = koinGet<CheckForNewChaptersUseCase>(),
                    scope = CoroutineScope(SupervisorJob()),
                )
            }
            LibraryScreen(
                viewModel = viewModel,
                onOpenSeries = { mangaId -> route = Route.SeriesDetail(mangaId) },
                onOpenDemoReader = { route = Route.Reader(chapterId = DEMO_CHAPTER_ID) },
                onEnqueueDemoDownload = {
                    val enqueue = koinGet<EnqueueDownloadUseCase>()
                    composableScope.launch {
                        enqueue(DEMO_CHAPTER_ID, DEMO_MANGA_ID, DEMO_SOURCE_ID, DEMO_CHAPTER_TOTAL_PAGES)
                    }
                },
                onAddDemoMangaToLibrary = {
                    val addToLibrary = koinGet<AddToLibraryUseCase>()
                    composableScope.launch {
                        addToLibrary(
                            Manga(
                                id = DEMO_MANGA_ID,
                                sourceId = DEMO_SOURCE_ID,
                                remoteId = DEMO_MANGA_ID,
                                title = DEMO_MANGA_TITLE,
                                coverUrl = null,
                                coverLocalPath = null,
                                description = null,
                                status = MangaStatus.ONGOING,
                                lastMetadataSync = 0L,
                            ),
                        )
                    }
                },
                onOpenExtensions = { route = Route.Extensions },
                onOpenDownloads = { route = Route.Downloads },
                onOpenCollections = { route = Route.Collections },
                onOpenSettings = { route = Route.Settings },
                onOpenSearch = { route = Route.Search },
                onImportLocalFile = {
                    val importLocalFile = koinGet<ImportLocalFileUseCase>()
                    composableScope.launch {
                        when (val result = importLocalFile()) {
                            is KvResult.Success -> route = Route.Reader(chapterId = result.value.id)
                            is KvResult.Failure -> importErrorMessage = result.error.message
                        }
                    }
                },
            )
        }
        is Route.Reader -> {
            val viewModel = remember(current.chapterId) {
                ReaderViewModel(
                    chapterId = current.chapterId,
                    getChapterPages = koinGet<GetChapterPagesUseCase>(),
                    saveReadingProgress = koinGet<SaveReadingProgressUseCase>(),
                    computePreloadWindow = koinGet<ComputePreloadWindowUseCase>(),
                    pageLoader = koinGet<PageLoader>(),
                    repository = koinGet<ReaderRepository>(),
                    observeReadingSettings = koinGet<ObserveReadingSettingsUseCase>(),
                    scope = CoroutineScope(SupervisorJob()),
                    nextChapterId = current.remainingChapterIds.firstOrNull(),
                )
            }
            ReaderScreen(
                viewModel = viewModel,
                onBack = { route = Route.Library },
                onNextChapter = { nextId ->
                    route = Route.Reader(chapterId = nextId, remainingChapterIds = current.remainingChapterIds.drop(1))
                },
            )
        }
        is Route.Extensions -> {
            val viewModel = remember {
                ExtensionsViewModel(
                    listExtensions = koinGet<ListExtensionsUseCase>(),
                    toggleExtension = koinGet<ToggleExtensionUseCase>(),
                    uninstallExtension = koinGet<UninstallExtensionUseCase>(),
                    observeExtensionCatalog = koinGet<ObserveExtensionCatalogUseCase>(),
                    installExtensionFromCatalog = koinGet<InstallExtensionFromCatalogUseCase>(),
                    installExtensionFromFile = koinGet<InstallExtensionFromFileUseCase>(),
                    scope = CoroutineScope(SupervisorJob()),
                )
            }
            ExtensionsScreen(viewModel = viewModel, onBack = { route = Route.Library })
        }
        is Route.Downloads -> {
            val viewModel = remember {
                DownloadsViewModel(
                    observeQueue = koinGet<ObserveDownloadQueueUseCase>(),
                    pauseDownload = koinGet<PauseDownloadUseCase>(),
                    resumeDownload = koinGet<ResumeDownloadUseCase>(),
                    cancelDownload = koinGet<CancelDownloadUseCase>(),
                    cleanupReadDownloads = koinGet<CleanupReadDownloadsUseCase>(),
                    observeReadingSettings = koinGet<ObserveReadingSettingsUseCase>(),
                    scope = CoroutineScope(SupervisorJob()),
                )
            }
            DownloadsScreen(viewModel = viewModel, onBack = { route = Route.Library })
        }
        is Route.Collections -> {
            val viewModel = remember {
                CollectionsViewModel(
                    observeCollections = koinGet<ObserveCollectionsUseCase>(),
                    createCollection = koinGet<CreateCollectionUseCase>(),
                    deleteCollection = koinGet<DeleteCollectionUseCase>(),
                    addMangaToCollection = koinGet<AddMangaToCollectionUseCase>(),
                    observeMangaInCollection = koinGet<ObserveMangaInCollectionUseCase>(),
                    scope = CoroutineScope(SupervisorJob()),
                )
            }
            CollectionsScreen(viewModel = viewModel, onBack = { route = Route.Library })
        }
        is Route.Settings -> {
            val viewModel = remember {
                SettingsViewModel(
                    observeReadingSettings = koinGet<dev.kingverse.domain.reader.ObserveReadingSettingsUseCase>(),
                    updateReadingSettings = koinGet<dev.kingverse.domain.reader.UpdateReadingSettingsUseCase>(),
                    scope = CoroutineScope(SupervisorJob()),
                )
            }
            SettingsScreen(viewModel = viewModel, onBack = { route = Route.Library })
        }
        is Route.Search -> {
            val viewModel = remember {
                SearchViewModel(
                    searchAcrossSources = koinGet<SearchAcrossSourcesUseCase>(),
                    observeSearchableSources = koinGet<ObserveSearchableSourcesUseCase>(),
                    observeRecentSearches = koinGet<ObserveRecentSearchesUseCase>(),
                    recordSearch = koinGet<RecordSearchUseCase>(),
                    clearRecentSearches = koinGet<ClearRecentSearchesUseCase>(),
                    addToLibrary = koinGet<AddToLibraryUseCase>(),
                    scope = CoroutineScope(SupervisorJob()),
                )
            }
            SearchScreen(viewModel = viewModel, onBack = { route = Route.Library })
        }
        is Route.SeriesDetail -> {
            val viewModel = remember(current.mangaId) {
                SeriesDetailViewModel(
                    mangaId = current.mangaId,
                    getLibrary = koinGet<GetLibraryUseCase>(),
                    refreshSeries = koinGet<RefreshSeriesUseCase>(),
                    getChapterList = koinGet<GetChapterListUseCase>(),
                    markNewChaptersSeen = koinGet<MarkNewChaptersSeenUseCase>(),
                    scope = CoroutineScope(SupervisorJob()),
                )
            }
            SeriesDetailScreen(
                viewModel = viewModel,
                onBack = { route = Route.Library },
                onOpenChapter = { chapterId, remainingChapterIds ->
                    route = Route.Reader(chapterId = chapterId, remainingChapterIds = remainingChapterIds)
                },
            )
        }
    }
}
