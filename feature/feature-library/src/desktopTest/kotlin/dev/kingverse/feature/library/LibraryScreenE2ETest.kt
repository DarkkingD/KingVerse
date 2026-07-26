package dev.kingverse.feature.library

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.kingverse.core.common.KvResult
import dev.kingverse.core.ui.theme.KingVerseTheme
import dev.kingverse.domain.library.AddToLibraryUseCase
import dev.kingverse.domain.library.CheckForNewChaptersUseCase
import dev.kingverse.domain.library.GetLibraryUseCase
import dev.kingverse.domain.library.LibraryEntry
import dev.kingverse.domain.library.Manga
import dev.kingverse.domain.library.MangaRepository
import dev.kingverse.domain.library.MangaStatus
import dev.kingverse.domain.library.RemoveFromLibraryUseCase
import dev.kingverse.domain.library.SortLibraryEntriesUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test

/**
 * Test E2E réel de [LibraryScreen] : rendu Compose complet sur JVM Desktop (aucun
 * device requis, même approche que `SettingsScreenE2ETest`), avec un faux
 * [MangaRepository] en mémoire mais un vrai [LibraryViewModel] et un vrai arbre
 * Compose — vérifie le parcours complet "bibliothèque vide -> ajout de la série de
 * démonstration -> la série apparaît dans la grille", exactement le flux câblé dans
 * `MainActivity.kt`/`Main.kt` (`onAddDemoMangaToLibrary`).
 */
class LibraryScreenE2ETest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private class InMemoryMangaRepository : MangaRepository {
        val entries = MutableStateFlow<List<LibraryEntry>>(emptyList())

        override fun observeLibrary(): Flow<List<LibraryEntry>> = entries

        override suspend fun refreshSeries(sourceId: String, mangaId: String): KvResult<Manga> =
            error("not used in this test")

        override suspend fun addToLibrary(manga: Manga): KvResult<Unit> {
            entries.value = entries.value + LibraryEntry(manga = manga, addedAt = entries.value.size.toLong())
            return KvResult.Success(Unit)
        }

        override suspend fun removeFromLibrary(mangaId: String): KvResult<Unit> {
            entries.value = entries.value.filterNot { it.manga.id == mangaId }
            return KvResult.Success(Unit)
        }

        override suspend fun checkForNewChapters(mangaId: String, sourceId: String, remoteSeriesId: String): KvResult<Int> =
            KvResult.Success(0)

        override suspend fun markNewChaptersSeen(mangaId: String): KvResult<Unit> = KvResult.Success(Unit)
    }

    @Test
    fun `adding the demo manga from the empty state makes it appear in the library grid`() {
        val repository = InMemoryMangaRepository()
        val addToLibrary = AddToLibraryUseCase(repository)
        val viewModel = LibraryViewModel(
            getLibrary = GetLibraryUseCase(repository),
            removeFromLibrary = RemoveFromLibraryUseCase(repository),
            sortLibraryEntries = SortLibraryEntriesUseCase(),
            checkForNewChapters = CheckForNewChaptersUseCase(repository),
            scope = CoroutineScope(Dispatchers.Unconfined),
        )

        val demoManga = Manga(
            id = "fixture-manga-1",
            sourceId = "kingverse-reference",
            remoteId = "fixture-manga-1",
            title = "Chroniques de Référence",
            coverUrl = null,
            coverLocalPath = null,
            description = null,
            status = MangaStatus.ONGOING,
            lastMetadataSync = 0L,
        )

        composeTestRule.setContent {
            KingVerseTheme {
                LibraryScreen(
                    viewModel = viewModel,
                    onAddDemoMangaToLibrary = {
                        // Même câblage que MainActivity.kt : le bouton de démo appelle
                        // directement le UseCase, en dehors du ViewModel (voir son KDoc).
                        kotlinx.coroutines.runBlocking { addToLibrary(demoManga) }
                    },
                )
            }
        }

        // Bibliothèque vide au démarrage : le bouton de démonstration est affiché.
        composeTestRule.onNodeWithText("Ajouter la série de démonstration à la bibliothèque").apply {
            assertExists()
            performClick()
        }

        // La grille doit maintenant afficher la série ajoutée.
        composeTestRule.waitUntil(timeoutMillis = 2_000) { repository.entries.value.isNotEmpty() }
        composeTestRule.onNodeWithText("Chroniques de Référence").assertExists()
    }
}
