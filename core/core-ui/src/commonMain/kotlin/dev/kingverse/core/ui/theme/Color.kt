package dev.kingverse.core.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Tokens de couleur bruts de l'identité visuelle KingVerse (03_UI_UX.md §2.1) :
 * noir profond, bleu nuit, violet royal, doré, blanc — palette "puissance / royauté /
 * univers premium" évoquant un lecteur haut de gamme, sombre par défaut.
 *
 * Ces constantes ne sont jamais utilisées directement par un Composable d'écran :
 * elles n'existent que pour construire les [KingVerseDarkColorScheme] /
 * [KingVerseLightColorScheme] ci-dessous, consommés via `MaterialTheme.colorScheme`.
 */
object KvColors {
    // Noir profond — fond de l'application en mode sombre (03_UI_UX.md §2.1 : base #121212,
    // approfondi ici pour un rendu plus "premium" que le gris neutre standard Material).
    val DeepBlack = Color(0xFF0A0A10)
    val DeepBlackElevated = Color(0xFF121218)

    // Bleu nuit — surfaces de cartes/panneaux, apporte de la profondeur sans utiliser
    // l'élévation par ombre (proscrite en mode sombre par 03_UI_UX.md §2.1).
    val MidnightBlue = Color(0xFF161A2E)
    val MidnightBlueLight = Color(0xFF232948)
    val MidnightBlueBorder = Color(0xFF2E3560)

    // Violet royal — couleur d'accent principale (03_UI_UX.md §2.1 : #7C4DFF par défaut).
    val RoyalViolet = Color(0xFF7C4DFF)
    val RoyalVioletLight = Color(0xFFB39DFF)
    val RoyalVioletDark = Color(0xFF4B2ECF)

    /**
     * Variante très légèrement assombrie de [RoyalViolet], utilisée uniquement comme
     * `colorScheme.primary` (voir plus bas) : audit de contraste WCAG (01_PRD.md §5,
     * accessibilité) — texte blanc sur `#7C4DFF` ne tombe qu'à 4.42:1, sous le seuil AA
     * (4.5:1 pour du texte normal). `#6B3EF0` remonte à 5.4:1, visuellement quasi
     * identique. [RoyalViolet] reste inchangé pour ses usages décoratifs existants
     * (ex. fond translucide de `SourceChip`).
     */
    val RoyalVioletAccessible = Color(0xFF6B3EF0)

    // Doré — accent secondaire, réservé aux éléments de distinction (badges premium,
    // progression complétée, mise en avant d'une collection).
    val Gold = Color(0xFFD4AF37)
    val GoldLight = Color(0xFFF2D879)
    val GoldDark = Color(0xFF9C7C1F)

    // Blanc — texte et icônes sur fond sombre.
    val PureWhite = Color(0xFFF5F5F7)
    val MutedWhite = Color(0xFFB8B9C7)

    val ErrorRed = Color(0xFFCF6679)
    val OnErrorRed = Color(0xFF1A0509)
}

/**
 * Palette sombre — thème par défaut de KingVerse (03_UI_UX.md §1.4 : "Mode sombre par
 * défaut, recommandé pour la lecture prolongée").
 */
val KingVerseDarkColorScheme = darkColorScheme(
    primary = KvColors.RoyalVioletAccessible,
    onPrimary = KvColors.PureWhite,
    primaryContainer = KvColors.RoyalVioletDark,
    onPrimaryContainer = KvColors.PureWhite,
    secondary = KvColors.Gold,
    onSecondary = KvColors.DeepBlack,
    secondaryContainer = KvColors.GoldDark,
    // DeepBlack, pas PureWhite : #9C7C1F + blanc ne tombe qu'à 3.63:1 (sous le seuil
    // AA 4.5:1) — audit de contraste. DeepBlack + GoldDark remonte à 5.0:1.
    onSecondaryContainer = KvColors.DeepBlack,
    tertiary = KvColors.RoyalVioletLight,
    onTertiary = KvColors.DeepBlack,
    background = KvColors.DeepBlack,
    onBackground = KvColors.PureWhite,
    surface = KvColors.MidnightBlue,
    onSurface = KvColors.PureWhite,
    surfaceVariant = KvColors.MidnightBlueLight,
    onSurfaceVariant = KvColors.MutedWhite,
    surfaceContainer = KvColors.DeepBlackElevated,
    surfaceContainerHigh = KvColors.MidnightBlue,
    surfaceContainerHighest = KvColors.MidnightBlueLight,
    outline = KvColors.MidnightBlueBorder,
    outlineVariant = KvColors.MidnightBlueBorder,
    error = KvColors.ErrorRed,
    onError = KvColors.OnErrorRed,
)

/** Palette claire — disponible en alternative (03_UI_UX.md §1.4), non prioritaire. */
val KingVerseLightColorScheme = lightColorScheme(
    primary = KvColors.RoyalVioletDark,
    onPrimary = KvColors.PureWhite,
    primaryContainer = KvColors.RoyalVioletLight,
    onPrimaryContainer = KvColors.DeepBlack,
    secondary = KvColors.GoldDark,
    // DeepBlack, pas PureWhite : même correctif de contraste que le thème sombre
    // ci-dessus (#9C7C1F + blanc = 3.63:1, sous le seuil AA).
    onSecondary = KvColors.DeepBlack,
    secondaryContainer = KvColors.GoldLight,
    onSecondaryContainer = KvColors.DeepBlack,
    background = Color(0xFFFAFAFC),
    onBackground = KvColors.DeepBlack,
    surface = Color(0xFFFFFFFF),
    onSurface = KvColors.DeepBlack,
    surfaceVariant = Color(0xFFE7E7EF),
    onSurfaceVariant = Color(0xFF3F3F4A),
    error = Color(0xFFB3261E),
    onError = KvColors.PureWhite,
)
