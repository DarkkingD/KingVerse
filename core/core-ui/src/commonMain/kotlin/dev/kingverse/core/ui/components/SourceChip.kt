package dev.kingverse.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.kingverse.core.ui.theme.KvColors

/**
 * Badge identifiant une extension/source (03_UI_UX.md §2.2 : `SourceChip`). Utilisé
 * dans les résultats de recherche multi-sources (§3.4) pour indiquer la provenance
 * de chaque série, et sur la fiche série pour rappeler sa source d'origine.
 */
@Composable
fun SourceChip(sourceName: String, modifier: Modifier = Modifier) {
    Text(
        text = sourceName,
        style = MaterialTheme.typography.labelMedium,
        color = KvColors.RoyalVioletLight,
        modifier = modifier
            .background(
                color = KvColors.RoyalViolet.copy(alpha = 0.16f),
                shape = RoundedCornerShape(50),
            )
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}
