package dev.kingverse.core.ui.theme

import androidx.compose.ui.graphics.Color
import kotlin.math.pow

/**
 * Ratio de contraste WCAG 2.1 entre deux couleurs (accessibilité, 01_PRD.md §5 :
 * "support du contraste élevé"). Formule officielle (w3.org/TR/WCAG21/#contrast-minimum) :
 * luminance relative par canal linéarisé, puis `(L_clair + 0.05) / (L_sombre + 0.05)`.
 *
 * Utilisé par `ThemeContrastTest` pour verrouiller le contraste de
 * [KingVerseDarkColorScheme]/[KingVerseLightColorScheme] en test — seuil AA texte normal
 * = 4.5:1, AA texte large (≥18pt ou ≥14pt gras) = 3:1.
 */
fun contrastRatio(a: Color, b: Color): Double {
    val luminanceA = relativeLuminance(a)
    val luminanceB = relativeLuminance(b)
    val lighter = maxOf(luminanceA, luminanceB)
    val darker = minOf(luminanceA, luminanceB)
    return (lighter + 0.05) / (darker + 0.05)
}

private fun relativeLuminance(color: Color): Double {
    val r = linearize(color.red.toDouble())
    val g = linearize(color.green.toDouble())
    val b = linearize(color.blue.toDouble())
    return 0.2126 * r + 0.7152 * g + 0.0722 * b
}

private fun linearize(channel: Double): Double =
    if (channel <= 0.03928) channel / 12.92 else ((channel + 0.055) / 1.055).pow(2.4)
