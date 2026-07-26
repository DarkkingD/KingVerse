package dev.kingverse.feature.settings

import dev.kingverse.core.common.AppLanguage
import dev.kingverse.core.common.Localized
import dev.kingverse.domain.reader.AppThemeMode
import dev.kingverse.domain.reader.ColorFilter
import dev.kingverse.domain.reader.DoublePageMode
import dev.kingverse.domain.reader.FitMode
import dev.kingverse.domain.reader.ReadingDirection
import dev.kingverse.domain.reader.ReadingMode

/** Chaînes de l'écran Paramètres (i18n, 01_PRD.md §5) — voir le KDoc de [dev.kingverse.core.common.Localized]. */
object SettingsStrings {
    val title = Localized("Paramètres de lecture", "Reading settings")
    val theme = Localized("Thème", "Theme")
    val language = Localized("Langue", "Language")
    val readingMode = Localized("Mode de lecture", "Reading mode")
    val readingDirection = Localized("Sens de lecture", "Reading direction")
    val pageFit = Localized("Ajustement de page", "Page fit")
    val doublePage = Localized("Double page", "Double page")
    val colorFilter = Localized("Filtre couleur", "Color filter")
    val preloadAhead = Localized("Pages préchargées en avant", "Pages preloaded ahead")
    val preloadBehind = Localized("Pages préchargées en arrière", "Pages preloaded behind")
    val cleanupAfterDays = Localized("Nettoyage auto des téléchargements lus", "Auto-cleanup of read downloads")
    val fontScale = Localized("Taille de police", "Font size")
    val never = Localized("Jamais", "Never")

    fun cleanupDaysLabel(language: AppLanguage, days: Int): String = when {
        days <= 0 -> never(language)
        language == AppLanguage.FR -> "$days jours"
        else -> "$days days"
    }

    fun fontScaleLabel(language: AppLanguage, scale: Float): String = when (scale) {
        0.85f -> Localized("Petite", "Small")
        1f -> Localized("Normale", "Normal")
        1.15f -> Localized("Grande", "Large")
        else -> Localized("Très grande", "Extra large")
    }(language)

    fun themeModeLabel(language: AppLanguage, mode: AppThemeMode): String = when (mode) {
        AppThemeMode.DARK -> Localized("Sombre", "Dark")
        AppThemeMode.LIGHT -> Localized("Clair", "Light")
    }(language)

    fun appLanguageLabel(language: AppLanguage, value: AppLanguage): String = when (value) {
        AppLanguage.FR -> Localized("Français", "French")
        AppLanguage.EN -> Localized("Anglais", "English")
    }(language)

    fun readingModeLabel(language: AppLanguage, mode: ReadingMode): String = when (mode) {
        ReadingMode.PAGE -> Localized("Page", "Page")
        ReadingMode.WEBTOON -> Localized("Webtoon", "Webtoon")
    }(language)

    fun readingDirectionLabel(language: AppLanguage, direction: ReadingDirection): String = when (direction) {
        ReadingDirection.LTR -> Localized("Gauche → Droite", "Left → Right")
        ReadingDirection.RTL -> Localized("Droite → Gauche", "Right → Left")
        ReadingDirection.VERTICAL -> Localized("Vertical", "Vertical")
    }(language)

    fun fitModeLabel(language: AppLanguage, mode: FitMode): String = when (mode) {
        FitMode.FIT_WIDTH -> Localized("Largeur", "Width")
        FitMode.FIT_HEIGHT -> Localized("Hauteur", "Height")
        FitMode.ORIGINAL -> Localized("Taille réelle", "Original size")
    }(language)

    fun doublePageModeLabel(language: AppLanguage, mode: DoublePageMode): String = when (mode) {
        DoublePageMode.AUTO -> Localized("Auto", "Auto")
        DoublePageMode.ALWAYS -> Localized("Toujours", "Always")
        DoublePageMode.NEVER -> Localized("Jamais", "Never")
    }(language)

    fun colorFilterLabel(language: AppLanguage, filter: ColorFilter): String = when (filter) {
        ColorFilter.NONE -> Localized("Aucun", "None")
        ColorFilter.SEPIA -> Localized("Sépia", "Sepia")
        ColorFilter.GRAYSCALE -> Localized("Niveaux de gris", "Grayscale")
        ColorFilter.DIMMED -> Localized("Assombri", "Dimmed")
    }(language)
}
