package dev.kingverse.domain.reader

/** Mode d'affichage du chapitre — 04_Reader.md §2. */
enum class ReadingMode { PAGE, WEBTOON }

/** Sens de lecture — 04_Reader.md §8. */
enum class ReadingDirection { LTR, RTL, VERTICAL }

/** Mode d'ajustement de page — 04_Reader.md §8. */
enum class FitMode { FIT_WIDTH, FIT_HEIGHT, ORIGINAL }

/** Comportement de double page en mode Page — 04_Reader.md §2.1. */
enum class DoublePageMode { AUTO, ALWAYS, NEVER }

/** Filtre couleur applicable pendant la lecture — 04_Reader.md §8. */
enum class ColorFilter { NONE, SEPIA, GRAYSCALE, DIMMED }

/**
 * Thème visuel de l'application (03_UI_UX.md §1.4 : dark par défaut, clair disponible
 * en alternative). Rattaché à [ReadingSettings] par pragmatisme : c'est la seule table
 * de préférences utilisateur déjà persistée et partagée Android/Desktop — créer une
 * table dédiée pour un unique champ n'apporterait rien à ce stade.
 */
enum class AppThemeMode { DARK, LIGHT }

/**
 * Préférences de lecture, propres à l'utilisateur (persistées séparément des données
 * de chapitre — voir `feature-settings`, hors périmètre de ce module).
 */
data class ReadingSettings(
    val mode: ReadingMode = ReadingMode.PAGE,
    val direction: ReadingDirection = ReadingDirection.RTL,
    val fitMode: FitMode = FitMode.FIT_WIDTH,
    val doublePage: DoublePageMode = DoublePageMode.AUTO,
    val webtoonSpacingDp: Int = 0,
    val colorFilter: ColorFilter = ColorFilter.NONE,
    /** Fenêtre de préchargement : pages en avant / en arrière — 04_Reader.md §4. */
    val preloadAhead: Int = 2,
    val preloadBehind: Int = 1,
    val themeMode: AppThemeMode = AppThemeMode.DARK,
)
