package dev.kingverse.core.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Échelle de formes KingVerse (03_UI_UX.md §2.1 : "rayons de coins 12dp pour les
 * cartes"). `medium` pilote la forme par défaut des `Card`/`OutlinedCard` de
 * Material3 — le respecter suffit donc à appliquer la règle des 12dp à toute carte
 * de l'application sans surcharge locale.
 */
val KingVerseShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)
