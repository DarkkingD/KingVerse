package dev.kingverse.core.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import dev.kingverse.core.common.AppLanguage

/**
 * Langue d'affichage courante (i18n, 01_PRD.md §5), lue par chaque écran `feature-*`
 * pour choisir la bonne chaîne dans son objet `XxxStrings` — voir le KDoc de
 * [dev.kingverse.core.common.Localized]. Fournie par [KingVerseTheme], jamais lue avant
 * qu'il ne soit composé (valeur par défaut [AppLanguage.FR], cohérente avec le reste du
 * thème qui est "dark/FR d'abord" par défaut).
 */
val LocalAppLanguage = compositionLocalOf { AppLanguage.FR }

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
 *
 * [fontScale] (accessibilité, 01_PRD.md §5 : "taille de police ajustable") est appliqué
 * en réécrivant [LocalDensity] plutôt qu'en dupliquant [KingVerseTypography] à plusieurs
 * échelles fixes : toutes les tailles `sp` du thème (et celles de tout Composable enfant)
 * suivent alors ce facteur automatiquement, sans dépendre d'une préférence "grande
 * police" du système d'exploitation.
 */
@Composable
fun KingVerseTheme(
    useDarkTheme: Boolean = true,
    fontScale: Float = 1f,
    appLanguage: AppLanguage = AppLanguage.FR,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (useDarkTheme) KingVerseDarkColorScheme else KingVerseLightColorScheme
    val baseDensity = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density = baseDensity.density, fontScale = baseDensity.fontScale * fontScale),
        LocalAppLanguage provides appLanguage,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KingVerseTypography,
            shapes = KingVerseShapes,
            content = content,
        )
    }
}
