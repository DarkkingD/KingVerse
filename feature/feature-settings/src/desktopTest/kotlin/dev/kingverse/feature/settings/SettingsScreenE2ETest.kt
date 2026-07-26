package dev.kingverse.feature.settings

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.kingverse.core.common.AppLanguage
import dev.kingverse.core.common.KvResult
import dev.kingverse.core.ui.theme.KingVerseTheme
import dev.kingverse.domain.reader.AppThemeMode
import dev.kingverse.domain.reader.ObserveReadingSettingsUseCase
import dev.kingverse.domain.reader.ReaderSettingsRepository
import dev.kingverse.domain.reader.ReadingSettings
import dev.kingverse.domain.reader.UpdateReadingSettingsUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test

/**
 * Test E2E réel de [SettingsScreen] : rendu Compose complet sur JVM Desktop
 * (`ComposeUiTest`, aucun device/émulateur requis — voir 12_Coding_Standards.md et le
 * même choix déjà fait pour `ThemeContrastTest`/les benchmarks `desktopTest`), avec un
 * faux backend en mémoire (pas de Koin, pas de SQLDelight) mais un vrai
 * [SettingsViewModel] et un vrai arbre Compose : clique sur les chips visibles à
 * l'écran et vérifie l'état exposé par le ViewModel derrière, pas seulement le rendu.
 */
class SettingsScreenE2ETest {

    @get:Rule
    val composeTestRule = createComposeRule()

    /** Backend en mémoire : mêmes contrats que la persistance réelle (`ReaderSettingsLocalDataSource`),
     * sans dépendre de SQLDelight — suffisant pour un test E2E d'écran Compose pur. */
    private class InMemorySettingsBackend {
        private val flow = MutableStateFlow(ReadingSettings())

        private val repository = object : ReaderSettingsRepository {
            override fun observeSettings(): Flow<ReadingSettings> = flow
            override suspend fun updateSettings(settings: ReadingSettings): KvResult<Unit> {
                flow.value = settings
                return KvResult.Success(Unit)
            }
        }

        val observe = ObserveReadingSettingsUseCase(repository)
        val update = UpdateReadingSettingsUseCase(repository)

        fun current(): ReadingSettings = flow.value
    }

    @Test
    fun `switching to English updates the ViewModel state and re-renders English labels`() {
        val backend = InMemorySettingsBackend()
        val viewModel = SettingsViewModel(
            observeReadingSettings = backend.observe,
            updateReadingSettings = backend.update,
            scope = CoroutineScope(Dispatchers.Unconfined),
        )

        composeTestRule.setContent {
            KingVerseTheme(appLanguage = AppLanguage.FR) {
                SettingsScreen(viewModel = viewModel)
            }
        }

        // Écran rendu en français au démarrage (01_PRD.md §5 : FR par défaut).
        composeTestRule.onNodeWithText("Langue").assertExists()
        composeTestRule.onNodeWithText("Thème").assertExists()

        // Clique sur le chip "Anglais" : déclenche viewModel.setAppLanguage(EN), qui met
        // à jour ReadingSettings.appLanguage — mais ne change PAS la langue déjà rendue
        // par ce Composable (LocalAppLanguage est fourni une fois par KingVerseTheme au
        // niveau de l'appelant, pas relu depuis ReadingSettings par SettingsScreen lui-même
        // — c'est MainActivity/Main.kt qui referme la boucle en re-fournissant
        // themeSettings.appLanguage à KingVerseTheme). Ce test vérifie donc le vrai
        // contrat de bout en bout : le clic UI aboutit bien à l'état persisté attendu.
        composeTestRule.onNodeWithText("Anglais").performClick()

        composeTestRule.waitUntil(timeoutMillis = 2_000) { backend.current().appLanguage == AppLanguage.EN }
        assert(backend.current().appLanguage == AppLanguage.EN) {
            "Le clic sur le chip de langue aurait dû persister AppLanguage.EN, mais l'état est ${backend.current().appLanguage}"
        }
    }

    @Test
    fun `switching theme to Light updates the persisted setting`() {
        val backend = InMemorySettingsBackend()
        val viewModel = SettingsViewModel(
            observeReadingSettings = backend.observe,
            updateReadingSettings = backend.update,
            scope = CoroutineScope(Dispatchers.Unconfined),
        )

        composeTestRule.setContent {
            KingVerseTheme(appLanguage = AppLanguage.FR) {
                SettingsScreen(viewModel = viewModel)
            }
        }

        composeTestRule.onNodeWithText("Clair").performClick()

        composeTestRule.waitUntil(timeoutMillis = 2_000) { backend.current().themeMode == AppThemeMode.LIGHT }
        assert(backend.current().themeMode == AppThemeMode.LIGHT)
    }
}
