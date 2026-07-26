package dev.kingverse.core.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

/**
 * Point d'entrée unique du thème KingVerse, partagé par toutes les `feature-*`
 * (03_UI_UX.md §2 : Design System). Applique la palette, l'échelle typographique et
 * les formes définies dans [KingVerseDarkColorScheme]/[KingVerseTypography]/
 * [KingVerseShapes].
 *
 * `useDarkTheme` vaut `true` par défaut plutôt que de suivre l'état système :
 * 03_UI_UX.md §1.4 demande explicitement un mode sombre par défaut ("Dark First"),
 * pas seulement une préférence système. Le thème clair reste disponible en le passant
 * explicitement à `false` (bascule prévue depuis l'écran Paramètres, `feature-settings`).
 */
@Composable
fun KingVerseTheme(
    useDarkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (useDarkTheme) KingVerseDarkColorScheme else KingVerseLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = KingVerseTypography,
        shapes = KingVerseShapes,
        content = content,
    )
}
