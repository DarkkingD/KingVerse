package dev.kingverse.feature.reader

import dev.kingverse.core.common.KvResult
import dev.kingverse.domain.reader.ChapterPage
import dev.kingverse.domain.reader.ComputePreloadWindowUseCase
import dev.kingverse.domain.reader.GetChapterPagesUseCase
import dev.kingverse.domain.reader.ObserveReadingSettingsUseCase
import dev.kingverse.domain.reader.PageLoader
import dev.kingverse.domain.reader.ReaderChapter
import dev.kingverse.domain.reader.ReaderRepository
import dev.kingverse.domain.reader.ReadingProgress
import dev.kingverse.domain.reader.ReadingSettings
import dev.kingverse.domain.reader.SaveReadingProgressUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

/**
 * ViewModel de l'écran Lecteur — orchestre le préchargement (04_Reader.md §4) et la
 * sauvegarde débattue de la progression (§7 : debounce 500ms).
 *
 * Kotlin pur, sans dépendance `androidx.lifecycle` (réutilisable sur Desktop), à
 * l'instar de `LibraryViewModel` — chaque application hôte fournit son propre [scope].
 *
 * Les préférences de lecture (`ReadingSettings`) sont observées réactivement depuis
 * `feature-settings` (via la même base persistée) plutôt que codées en dur : un
 * changement de mode Page/Webtoon ou de sens de lecture depuis l'écran Paramètres
 * s'applique immédiatement à une lecture déjà en cours.
 */
class ReaderViewModel(
    private val chapterId: String,
    private val getChapterPages: GetChapterPagesUseCase,
    private val saveReadingProgress: SaveReadingProgressUseCase,
    private val computePreloadWindow: ComputePreloadWindowUseCase,
    internal val pageLoader: PageLoader,
    private val repository: ReaderRepository,
    private val observeReadingSettings: ObserveReadingSettingsUseCase,
    private val scope: CoroutineScope,
    /** Id du chapitre suivant de la série (US-C5), `null` si aucun "suivant" n'a de sens
     * (démonstration, fichier local) ou pour le dernier chapitre. */
    private val nextChapterId: String? = null,
) {
    private val _state = MutableStateFlow<ReaderUiState>(ReaderUiState.Loading)
    val state: StateFlow<ReaderUiState> = _state.asStateFlow()

    // Signal one-shot consommé par ReaderScreen (LaunchedEffect) pour naviguer vers le
    // chapitre suivant — ce ViewModel ne navigue jamais lui-même (12_Coding_Standards.md
    // §3), il se contente d'exposer l'intention, comme le reste de l'écran.
    private val _navigateToNextChapter = MutableStateFlow<String?>(null)
    val navigateToNextChapter: StateFlow<String?> = _navigateToNextChapter.asStateFlow()

    private var settings: ReadingSettings = ReadingSettings()
    private var saveProgressJob: Job? = null

    init {
        observeReadingSettings()
            .onEach { updated ->
                settings = updated
                (_state.value as? ReaderUiState.Content)?.let { current ->
                    _state.value = current.copy(settings = updated)
                }
            }
            .launchIn(scope)
        scope.launch { load() }
    }

    private suspend fun load() {
        val chapterResult = repository.getChapter(chapterId)
        val chapter = (chapterResult as? KvResult.Success)?.value
        if (chapter == null) {
            _state.value = ReaderUiState.Error(message = "Chapitre introuvable")
            return
        }

        when (val pagesResult = getChapterPages(chapterId)) {
            is KvResult.Success -> {
                val pages = pagesResult.value
                if (pages.isEmpty()) {
                    // 04_Reader.md §9 : chapitre avec 0 page retournée -> message explicite.
                    _state.value = ReaderUiState.EmptyChapter(chapterId)
                    return
                }
                val startIndex = 0
                _state.value = ReaderUiState.Content(
                    chapter = chapter,
                    pages = pages,
                    currentIndex = startIndex,
                    settings = settings,
                )
                preloadAround(startIndex, pages, chapter)
            }
            is KvResult.Failure -> {
                _state.value = ReaderUiState.EmptyChapter(chapterId)
            }
        }
    }

    fun onEvent(event: ReaderEvent) {
        val current = _state.value as? ReaderUiState.Content ?: return
        when (event) {
            is ReaderEvent.NextPage -> moveTo(current, current.currentIndex + 1)
            is ReaderEvent.PreviousPage -> moveTo(current, current.currentIndex - 1)
            is ReaderEvent.GoToPage -> moveTo(current, event.index)
            is ReaderEvent.UpdateScrollOffset -> scheduleProgressSave(current, current.currentIndex, event.ratio)
            is ReaderEvent.RetryPage -> scope.launch { pageLoader.request(current.pages[event.index]) }
        }
    }

    private fun moveTo(current: ReaderUiState.Content, targetIndex: Int) {
        if (targetIndex !in current.pages.indices) {
            // Fin de chapitre (04_Reader.md §7 : "passage automatique au chapitre
            // suivant") : seulement en dépassant la DERNIÈRE page, jamais en reculant
            // avant la première — et seulement s'il existe effectivement un suivant.
            if (targetIndex >= current.pages.size) {
                nextChapterId?.let { _navigateToNextChapter.value = it }
            }
            return
        }
        _state.value = current.copy(currentIndex = targetIndex)
        preloadAround(targetIndex, current.pages, current.chapter)
        scheduleProgressSave(current, targetIndex, scrollOffsetRatio = null)
    }

    /** Applique la fenêtre de préchargement calculée par le domaine (04_Reader.md §4). */
    private fun preloadAround(index: Int, pages: List<ChapterPage>, chapter: ReaderChapter) {
        val window = computePreloadWindow(
            currentIndex = index,
            totalPages = chapter.totalPages,
            settings = settings,
        )
        scope.launch {
            window.indicesByPriority.forEach { i -> pageLoader.request(pages[i]) }
            window.indicesToCancel.forEach { i -> pageLoader.cancel(chapter.id, i) }
        }
    }

    /** Sauvegarde débattue de 500ms (04_Reader.md §7), annulée si un nouveau changement survient. */
    private fun scheduleProgressSave(current: ReaderUiState.Content, pageIndex: Int, scrollOffsetRatio: Float?) {
        saveProgressJob?.cancel()
        saveProgressJob = scope.launch {
            delay(PROGRESS_DEBOUNCE_MS)
            saveReadingProgress(
                ReadingProgress(
                    chapterId = current.chapter.id,
                    pageIndex = pageIndex,
                    scrollOffsetRatio = scrollOffsetRatio,
                    updatedAtMillis = System.currentTimeMillis(),
                ),
            )
            saveReadingProgress.maybeMarkAsRead(
                chapterId = current.chapter.id,
                pageIndex = pageIndex,
                totalPages = current.chapter.totalPages,
                visibleHeightRatio = scrollOffsetRatio ?: 1f,
            )
        }
    }

    private companion object {
        const val PROGRESS_DEBOUNCE_MS = 500L
    }
}
