package dev.kingverse.feature.reader

import dev.kingverse.domain.reader.ChapterPage
import dev.kingverse.domain.reader.ReaderChapter
import dev.kingverse.domain.reader.ReadingSettings

/** État UI de l'écran Lecteur (04_Reader.md §9 : chaque cas limite a une représentation explicite). */
sealed interface ReaderUiState {
    data object Loading : ReaderUiState

    data class Content(
        val chapter: ReaderChapter,
        val pages: List<ChapterPage>,
        val currentIndex: Int,
        val settings: ReadingSettings,
    ) : ReaderUiState

    /** Chapitre avec 0 page retournée par la source — message explicite (§9). */
    data class EmptyChapter(val chapterId: String) : ReaderUiState

    data class Error(val message: String) : ReaderUiState
}

/** Événements émis par l'écran Lecteur vers le ViewModel. */
sealed interface ReaderEvent {
    data class GoToPage(val index: Int) : ReaderEvent
    data object NextPage : ReaderEvent
    data object PreviousPage : ReaderEvent
    data class UpdateScrollOffset(val ratio: Float) : ReaderEvent
    data class RetryPage(val index: Int) : ReaderEvent
}
