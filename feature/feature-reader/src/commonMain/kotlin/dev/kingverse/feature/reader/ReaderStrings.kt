package dev.kingverse.feature.reader

import dev.kingverse.core.common.AppLanguage
import dev.kingverse.core.common.Localized

/** Chaînes de l'écran Lecteur (i18n, 01_PRD.md §5) — voir le KDoc de [dev.kingverse.core.common.Localized]. */
object ReaderStrings {
    val chapterNotFound = Localized("Chapitre introuvable", "Chapter not found")
    val emptyChapterMessage = Localized(
        "Ce chapitre ne contient aucune page. Vérifiez la source ou réessayez plus tard.",
        "This chapter has no pages. Check the source or try again later.",
    )
    val pageUnavailable = Localized("Page indisponible", "Page unavailable")

    fun error(language: AppLanguage, message: String): String = when (language) {
        AppLanguage.FR -> "Erreur : $message"
        AppLanguage.EN -> "Error: $message"
    }

    fun pagePlaceholder(language: AppLanguage, pageNumber: Int): String = when (language) {
        AppLanguage.FR -> "Page $pageNumber"
        AppLanguage.EN -> "Page $pageNumber"
    }
}
