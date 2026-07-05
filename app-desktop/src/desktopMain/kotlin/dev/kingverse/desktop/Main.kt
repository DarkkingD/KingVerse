package dev.kingverse.desktop

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import dev.kingverse.core.common.initKoin
import dev.kingverse.core.database.DatabaseDriverFactory
import dev.kingverse.core.database.KingVerseDatabase
import dev.kingverse.core.ui.navigation.Route
import dev.kingverse.core.ui.theme.KingVerseTheme
import dev.kingverse.data.download.downloadDataModule
import dev.kingverse.data.extension.extensionDataModule
import dev.kingverse.data.library.libraryDataModule
import dev.kingverse.data.reader.readerDataModule
import dev.kingverse.domain.download.CancelDownloadUseCase
import dev.kingverse.domain.download.EnqueueDownloadUseCase
import dev.kingverse.domain.download.ObserveDownloadQueueUseCase
import dev.kingverse.domain.download.PauseDownloadUseCase
import dev.kingverse.domain.download.ResumeDownloadUseCase
import dev.kingverse.domain.extension.ListExtensionsUseCase
import dev.kingverse.domain.extension.ToggleExtensionUseCase
import dev.kingverse.domain.extension.UninstallExtensionUseCase
import dev.kingverse.domain.library.AddMangaToCollectionUseCase
import dev.kingverse.domain.library.AddToLibraryUseCase
import dev.kingverse.domain.library.CreateCollectionUseCase
import dev.kingverse.domain.library.DeleteCollectionUseCase
import dev.kingverse.domain.library.GetLibraryUseCase
import dev.kingverse.domain.library.Manga
import dev.kingverse.domain.library.MangaStatus
import dev.kingverse.domain.library.ObserveCollectionsUseCase
import dev.kingverse.domain.library.ObserveMangaInCollectionUseCase
import dev.kingverse.domain.library.RemoveFromLibraryUseCase
import dev.kingverse.domain.reader.ComputePreloadWindowUseCase
import dev.kingverse.domain.reader.ObserveReadingSettingsUseCase
import dev.kingverse.domain.reader.UpdateReadingSettingsUseCase
import dev.kingverse.domain.reader.GetChapterPagesUseCase
import dev.kingverse.domain.reader.PageLoader
import dev.kingverse.domain.reader.ReaderRepository
import dev.kingverse.domain.reader.SaveReadingProgressUseCase
import dev.kingverse.feature.downloads.DownloadsScreen
import dev.kingverse.feature.downloads.DownloadsViewModel
import dev.kingverse.feature.downloads.downloadsFeatureModule
import dev.kingverse.feature.extensions.ExtensionsScreen
import dev.kingverse.feature.extensions.ExtensionsViewModel
import dev.kingverse.feature.extensions.extensionsFeatureModule
import dev.kingverse.feature.library.CollectionsScreen
import dev.kingverse.feature.library.CollectionsViewModel
import dev.kingverse.feature.library.LibraryScreen
import dev.kingverse.feature.library.LibraryViewModel
import dev.kingverse.feature.library.libraryFeatureModule
import dev.kingverse.feature.reader.ReaderEvent
import dev.kingverse.feature.reader.ReaderScreen
import dev.kingverse.feature.reader.ReaderViewModel
import dev.kingverse.feature.reader.readerFeatureModule
import dev.kingverse.feature.settings.SettingsScreen
import dev.kingverse.feature.settings.SettingsViewModel
import dev.kingverse.feature.settings.settingsFeatureModule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.core.Koin
import org.koin.core.context.GlobalContext
import org.koin.dsl.module

/**
 * Point d'entrée Desktop. Livrable Phase 1 (13_Roadmap.md §3) + amorce de l'adaptation
 * Desktop de Phase 2 (03_UI_UX.md §4) : sidebar de navigation persistante et
 * raccourcis clavier du lecteur (←/→, Espace, Échap), partagé avec Android via la
 * même base SQLDelight (07_Database.md §1).
 */
private const val DEMO_CHAPTER_ID = "fixture-ch-1"
private const val DEMO_MANGA_ID = "fixture-manga-1"
private const val DEMO_SOURCE_ID = "kingverse-reference"
private const val DEMO_CHAPTER_TOTAL_PAGES = 12
private const val DEMO_MANGA_TITLE = "Chroniques de Référence"

fun main() = application {
    val desktopPlatformModule = module {
        single { DatabaseDriverFactory() }
        single { KingVerseDatabase(get<DatabaseDriverFactory>().createDriver()) }
    }

    initKoin(
        platformModules = listOf(desktopPlatformModule),
        featureModules = listOf(
            libraryDataModule,
            libraryFeatureModule,
            readerDataModule,
            readerFeatureModule,
            extensionDataModule,
            extensionsFeatureModule,
            downloadDataModule,
            downloadsFeatureModule,
            settingsFeatureModule,
        ),
    )

    Window(onCloseRequest = ::exitApplication, title = "KingVerse") {
        KingVerseTheme {
            KingVerseNavHost(koin = GlobalContext.get())
        }
    }
}

/**
 * Raccourcis clavier du lecteur (03_UI_UX.md §4) : `←`/`→` page précédente/suivante,
 * `Espace` page suivante, `Échap` retour à la bibliothèque. `Ctrl+F` (recherche) est
 * volontairement omis : `feature-search` n'est pas encore implémentée.
 *
 * Pattern confirmé par la documentation officielle Kotlin Multiplatform
 * (kotlinlang.org/docs/multiplatform/compose-desktop-keyboard.html) : les raccourcis
 * "à l'échelle de la fenêtre" s'implémentent via `Modifier.onPreviewKeyEvent` posé sur
 * un composable racine qui détient explicitement le focus (aucun champ de texte
 * n'étant naturellement focus ici, on le force via [FocusRequester]).
 */
private fun handleGlobalKeyboardShortcut(
    event: androidx.compose.ui.input.key.KeyEvent,
    currentRoute: Route,
    readerViewModel: ReaderViewModel?,
    setRoute: (Route) -> Unit,
): Boolean {
    if (event.type != KeyEventType.KeyDown) return false

    if (event.key == Key.Escape) {
        setRoute(Route.Library)
        return true
    }

    if (currentRoute is Route.Reader && readerViewModel != null) {
        when (event.key) {
            Key.DirectionLeft -> {
                readerViewModel.onEvent(ReaderEvent.PreviousPage)
                return true
            }
            Key.DirectionRight -> {
                readerViewModel.onEvent(ReaderEvent.NextPage)
                return true
            }
            Key.Spacebar -> {
                readerViewModel.onEvent(ReaderEvent.NextPage)
                return true
            }
            else -> Unit
        }
    }
    return false
}

private data class SidebarDestination(val route: Route, val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

private val SIDEBAR_DESTINATIONS = listOf(
    SidebarDestination(Route.Library, "Bibliothèque", Icons.Filled.LibraryBooks),
    SidebarDestination(Route.Collections, "Collections", Icons.Filled.Collections),
    SidebarDestination(Route.Downloads, "Téléchargements", Icons.Filled.CloudDownload),
    SidebarDestination(Route.Extensions, "Extensions", Icons.Filled.Extension),
    SidebarDestination(Route.Settings, "Paramètres", Icons.Filled.Settings),
)

/** Sidebar de navigation persistante (03_UI_UX.md §4), toujours visible sur Desktop. */
@Composable
private fun DesktopSidebar(currentRoute: Route, onNavigate: (Route) -> Unit) {
    NavigationRail(modifier = Modifier.fillMaxHeight()) {
        SIDEBAR_DESTINATIONS.forEach { destination ->
            val selected = currentRoute::class == destination.route::class
            NavigationRailItem(
                selected = selected,
                onClick = { onNavigate(destination.route) },
                icon = { Icon(destination.icon, contentDescription = destination.label) },
                label = { Text(destination.label) },
            )
        }
    }
}

@Composable
private fun KingVerseNavHost(koin: Koin) {
    var route by remember { mutableStateOf<Route>(Route.Library) }
    val composableScope = rememberCoroutineScope()
    val rootFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        rootFocusRequester.requestFocus()
    }

    // Dérivé directement de `route`, sans mutation d'état pendant la composition :
    // seule la branche Route.Reader du `when` ci-dessous instancie réellement un
    // ReaderViewModel (via `remember(chapterId)`) ; ailleurs, cette valeur est `null`.
    // Les raccourcis clavier lisent cette même variable locale à chaque frappe.
    val currentReaderViewModel: ReaderViewModel? = (route as? Route.Reader)?.let { current ->
        remember(current.chapterId) {
            ReaderViewModel(
                chapterId = current.chapterId,
                getChapterPages = koin.get<GetChapterPagesUseCase>(),
                saveReadingProgress = koin.get<SaveReadingProgressUseCase>(),
                computePreloadWindow = koin.get<ComputePreloadWindowUseCase>(),
                pageLoader = koin.get<PageLoader>(),
                repository = koin.get<ReaderRepository>(),
                observeReadingSettings = koin.get<ObserveReadingSettingsUseCase>(),
                scope = CoroutineScope(SupervisorJob()),
            )
        }
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(rootFocusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                handleGlobalKeyboardShortcut(event, route, currentReaderViewModel) { route = it }
            },
    ) {
        DesktopSidebar(currentRoute = route, onNavigate = { route = it })

        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
            when (route) {
                is Route.Library -> {
                    val viewModel = remember {
                        LibraryViewModel(
                            getLibrary = koin.get<GetLibraryUseCase>(),
                            removeFromLibrary = koin.get<RemoveFromLibraryUseCase>(),
                            scope = CoroutineScope(SupervisorJob()),
                        )
                    }
                    LibraryScreen(
                        viewModel = viewModel,
                        onOpenSeries = { /* branché en Phase 2 avec de vraies séries */ },
                        onOpenDemoReader = { route = Route.Reader(chapterId = DEMO_CHAPTER_ID) },
                        onEnqueueDemoDownload = {
                            val enqueue = koin.get<EnqueueDownloadUseCase>()
                            composableScope.launch {
                                enqueue(DEMO_CHAPTER_ID, DEMO_MANGA_ID, DEMO_SOURCE_ID, DEMO_CHAPTER_TOTAL_PAGES)
                            }
                        },
                        onAddDemoMangaToLibrary = {
                            val addToLibrary = koin.get<AddToLibraryUseCase>()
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
                        showTopBarActions = false, // la sidebar remplace ces boutons sur Desktop
                    )
                }
                is Route.Reader -> {
                    // Réutilise l'instance dérivée plus haut, n'en crée jamais une seconde.
                    currentReaderViewModel?.let {
                        ReaderScreen(viewModel = it, onBack = { route = Route.Library })
                    }
                }
                is Route.Extensions -> {
                    val viewModel = remember {
                        ExtensionsViewModel(
                            listExtensions = koin.get<ListExtensionsUseCase>(),
                            toggleExtension = koin.get<ToggleExtensionUseCase>(),
                            uninstallExtension = koin.get<UninstallExtensionUseCase>(),
                            scope = CoroutineScope(SupervisorJob()),
                        )
                    }
                    ExtensionsScreen(viewModel = viewModel, onBack = { route = Route.Library })
                }
                is Route.Downloads -> {
                    val viewModel = remember {
                        DownloadsViewModel(
                            observeQueue = koin.get<ObserveDownloadQueueUseCase>(),
                            pauseDownload = koin.get<PauseDownloadUseCase>(),
                            resumeDownload = koin.get<ResumeDownloadUseCase>(),
                            cancelDownload = koin.get<CancelDownloadUseCase>(),
                            scope = CoroutineScope(SupervisorJob()),
                        )
                    }
                    DownloadsScreen(viewModel = viewModel, onBack = { route = Route.Library })
                }
                is Route.Collections -> {
                    val viewModel = remember {
                        CollectionsViewModel(
                            observeCollections = koin.get<ObserveCollectionsUseCase>(),
                            createCollection = koin.get<CreateCollectionUseCase>(),
                            deleteCollection = koin.get<DeleteCollectionUseCase>(),
                            addMangaToCollection = koin.get<AddMangaToCollectionUseCase>(),
                            observeMangaInCollection = koin.get<ObserveMangaInCollectionUseCase>(),
                            scope = CoroutineScope(SupervisorJob()),
                        )
                    }
                    CollectionsScreen(viewModel = viewModel, onBack = { route = Route.Library })
                }
                is Route.Settings -> {
                    val viewModel = remember {
                        SettingsViewModel(
                            observeReadingSettings = koin.get<ObserveReadingSettingsUseCase>(),
                            updateReadingSettings = koin.get<UpdateReadingSettingsUseCase>(),
                            scope = CoroutineScope(SupervisorJob()),
                        )
                    }
                    SettingsScreen(viewModel = viewModel, onBack = { route = Route.Library })
                }
                else -> Unit
            }
        }
    }
}
