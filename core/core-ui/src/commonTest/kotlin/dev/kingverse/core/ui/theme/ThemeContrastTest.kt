package dev.kingverse.core.ui.theme

import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Verrouille le contraste WCAG AA (4.5:1, texte normal) des couples texte/fond des deux
 * palettes du thème (accessibilité, 01_PRD.md §5). Calcul réel ([contrastRatio]), pas une
 * capture d'écran ou une inspection manuelle — un futur changement de couleur qui
 * réintroduirait un couple sous le seuil fera échouer ce test avant toute revue visuelle.
 */
class ThemeContrastTest {

    private val darkPairs = listOf(
        "onBackground/background" to (KingVerseDarkColorScheme.onBackground to KingVerseDarkColorScheme.background),
        "onSurface/surface" to (KingVerseDarkColorScheme.onSurface to KingVerseDarkColorScheme.surface),
        "onSurfaceVariant/surfaceVariant" to (KingVerseDarkColorScheme.onSurfaceVariant to KingVerseDarkColorScheme.surfaceVariant),
        "onPrimary/primary" to (KingVerseDarkColorScheme.onPrimary to KingVerseDarkColorScheme.primary),
        "onPrimaryContainer/primaryContainer" to (KingVerseDarkColorScheme.onPrimaryContainer to KingVerseDarkColorScheme.primaryContainer),
        "onSecondary/secondary" to (KingVerseDarkColorScheme.onSecondary to KingVerseDarkColorScheme.secondary),
        "onSecondaryContainer/secondaryContainer" to (KingVerseDarkColorScheme.onSecondaryContainer to KingVerseDarkColorScheme.secondaryContainer),
        "onTertiary/tertiary" to (KingVerseDarkColorScheme.onTertiary to KingVerseDarkColorScheme.tertiary),
        "onError/error" to (KingVerseDarkColorScheme.onError to KingVerseDarkColorScheme.error),
    )

    private val lightPairs = listOf(
        "onBackground/background" to (KingVerseLightColorScheme.onBackground to KingVerseLightColorScheme.background),
        "onSurface/surface" to (KingVerseLightColorScheme.onSurface to KingVerseLightColorScheme.surface),
        "onSurfaceVariant/surfaceVariant" to (KingVerseLightColorScheme.onSurfaceVariant to KingVerseLightColorScheme.surfaceVariant),
        "onPrimary/primary" to (KingVerseLightColorScheme.onPrimary to KingVerseLightColorScheme.primary),
        "onPrimaryContainer/primaryContainer" to (KingVerseLightColorScheme.onPrimaryContainer to KingVerseLightColorScheme.primaryContainer),
        "onSecondary/secondary" to (KingVerseLightColorScheme.onSecondary to KingVerseLightColorScheme.secondary),
        "onSecondaryContainer/secondaryContainer" to (KingVerseLightColorScheme.onSecondaryContainer to KingVerseLightColorScheme.secondaryContainer),
        "onError/error" to (KingVerseLightColorScheme.onError to KingVerseLightColorScheme.error),
    )

    @Test
    fun `dark theme text-background pairs meet WCAG AA (4point5 to 1)`() {
        darkPairs.forEach { (name, pair) ->
            val ratio = contrastRatio(pair.first, pair.second)
            assertTrue(ratio >= AA_NORMAL_TEXT_THRESHOLD, "$name is only $ratio:1, below $AA_NORMAL_TEXT_THRESHOLD:1")
        }
    }

    @Test
    fun `light theme text-background pairs meet WCAG AA (4point5 to 1)`() {
        lightPairs.forEach { (name, pair) ->
            val ratio = contrastRatio(pair.first, pair.second)
            assertTrue(ratio >= AA_NORMAL_TEXT_THRESHOLD, "$name is only $ratio:1, below $AA_NORMAL_TEXT_THRESHOLD:1")
        }
    }

    private companion object {
        const val AA_NORMAL_TEXT_THRESHOLD = 4.5
    }
}
