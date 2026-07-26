package dev.kingverse.core.ui.theme

import dev.kingverse.core.common.AppLanguage
import dev.kingverse.core.common.Localized

/**
 * Chaînes des composants partagés de `core-ui` (i18n, 01_PRD.md §5) — voir le KDoc de
 * [dev.kingverse.core.common.Localized]. Les écrans `feature-*` ont chacun leur propre
 * objet `XxxStrings` ; celui-ci couvre uniquement `components/` (`ChapterRow`,
 * `StateComponents`), utilisé par plusieurs features à la fois.
 */
object CoreUiStrings {
    val retry = Localized("Réessayer", "Retry")
    val downloaded = Localized("Téléchargé", "Downloaded")
    val read = Localized("Lu", "Read")
    /** `contentDescription` du bouton retour, partagé par toutes les `TopAppBar` des écrans secondaires. */
    val back = Localized("Retour", "Back")
    val ok = Localized("OK", "OK")
    val importFailedTitle = Localized("Import impossible", "Import failed")

    fun chapterLabel(language: AppLanguage, chapterNumber: String, title: String?): String {
        val numberLabel = when (language) {
            AppLanguage.FR -> "Chapitre $chapterNumber"
            AppLanguage.EN -> "Chapter $chapterNumber"
        }
        return if (title.isNullOrBlank()) numberLabel else "$numberLabel — $title"
    }

    fun readingProgress(language: AppLanguage, percent: Int): String = when (language) {
        AppLanguage.FR -> "Progression de lecture : $percent%"
        AppLanguage.EN -> "Reading progress: $percent%"
    }
}
