package dev.kingverse.feature.library

import dev.kingverse.core.common.KvResult
import dev.kingverse.domain.library.GetLibraryUseCase
import dev.kingverse.domain.library.Manga
import dev.kingverse.domain.library.MarkNewChaptersSeenUseCase
import dev.kingverse.domain.library.RefreshSeriesUseCase
import dev.kingverse.domain.reader.GetChapterListUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

/**
 * ViewModel de la fiche série (Phase 2, US-B1/E1) : affiche une série déjà présente dans
 * la bibliothèque locale, avec ses métadonnées et sa liste de chapitres rafraîchies en
 * direct depuis l'extension d'origine.
 *
 * [manga] est toujours lu depuis [getLibrary] (offline-first, 02_Architecture.md §3) :
 * [refreshSeries] met à jour la base en arrière-plan, jamais l'état affiché directement —
 * la ré-émission réactive de [getLibrary] s'en charge.
 */
class SeriesDetailViewModel(
    private val mangaId: String,
    private val getLibrary: GetLibraryUseCase,
    private val refreshSeries: RefreshSeriesUseCase,
    private val getChapterList: GetChapterListUseCase,
    private val markNewChaptersSeen: MarkNewChaptersSeenUseCase,
    private val scope: CoroutineScope,
) {
    private val _state = MutableStateFlow<SeriesDetailUiState>(SeriesDetailUiState.Loading)
    val state: StateFlow<SeriesDetailUiState> = _state.asStateFlow()

    private var refreshedOnce = false

    init {
        getLibrary()
            .onEach { entries -> onLibraryUpdated(entries.firstOrNull { it.manga.id == mangaId }?.manga) }
            .launchIn(scope)
        // US-B3 : ouvrir la fiche série équivaut à avoir vu les nouveaux chapitres —
        // efface le badge de la Bibliothèque sans attendre une lecture effective.
        scope.launch { markNewChaptersSeen(mangaId) }
    }

    fun onEvent(event: SeriesDetailEvent) {
        when (event) {
            SeriesDetailEvent.Refresh -> (_state.value as? SeriesDetailUiState.Content)?.let { refresh(it.manga) }
        }
    }

    private fun onLibraryUpdated(manga: Manga?) {
        if (manga == null) {
            _state.value = SeriesDetailUiState.NotFound(mangaId)
            return
        }
        val current = _state.value as? SeriesDetailUiState.Content
        _state.value = SeriesDetailUiState.Content(
            manga = manga,
            chapters = current?.chapters.orEmpty(),
            isRefreshing = current?.isRefreshing ?: true,
        )
        // Un seul rafraîchissement automatique à l'ouverture : les ré-émissions suivantes
        // de getLibrary() (déclenchées par ce même rafraîchissement écrivant en base) ne
        // doivent pas relancer un nouvel appel à l'extension en boucle.
        if (!refreshedOnce) {
            refreshedOnce = true
            refresh(manga)
        }
    }

    private fun refresh(manga: Manga) {
        (_state.value as? SeriesDetailUiState.Content)?.let { _state.value = it.copy(isRefreshing = true) }
        scope.launch {
            val refreshResult = refreshSeries(manga.sourceId, manga.remoteId)
            val chaptersResult = getChapterList(mangaId, manga.sourceId, manga.remoteId)
            val errorMessage = (refreshResult as? KvResult.Failure)?.error?.message
                ?: (chaptersResult as? KvResult.Failure)?.error?.message
            val chapters = (chaptersResult as? KvResult.Success)?.value

            val current = _state.value as? SeriesDetailUiState.Content
            _state.value = SeriesDetailUiState.Content(
                manga = current?.manga ?: manga,
                chapters = chapters ?: current?.chapters.orEmpty(),
                isRefreshing = false,
                errorMessage = errorMessage,
            )
        }
    }
}
