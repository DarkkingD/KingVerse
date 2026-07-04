package dev.kingverse.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

/**
 * Point d'entrée unique du thème KingVerse, partagé par toutes les `feature-*`.
 * Les tokens de couleur définitifs seront affinés dans 03_UI_UX.md ; cette implémentation
 * fournit la structure attendue par le design system pour la Phase 0.
 */
@Composable
fun KingVerseTheme(
    useDarkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (useDarkTheme) darkColorScheme() else lightColorScheme()
    MaterialTheme(colorScheme = colorScheme, content = content)
}
