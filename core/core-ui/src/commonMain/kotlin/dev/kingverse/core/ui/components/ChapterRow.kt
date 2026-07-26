package dev.kingverse.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.kingverse.core.ui.theme.CoreUiStrings
import dev.kingverse.core.ui.theme.KvColors
import dev.kingverse.core.ui.theme.LocalAppLanguage

/**
 * Note d'implémentation : ce composant n'utilise volontairement aucune icône du pack
 * Material étendu (`materialIconsExtended`), non déclaré comme dépendance de `core-ui`
 * (seuls `app-desktop` et les modules qui en ont explicitement besoin l'importent,
 * voir le README §"Adaptation Desktop"). Les statuts lu/téléchargé sont donc rendus
 * par de simples indicateurs de couleur plutôt que d'ajouter une dépendance à un
 * module partagé par l'ensemble du projet pour deux glyphes.
 */

/**
 * Numéro, titre, date, statut lu/téléchargé d'un chapitre (03_UI_UX.md §2.2 :
 * `ChapterRow`). Utilisé par la fiche série (§3.2) une fois les vraies séries
 * disponibles (Phase 2).
 */
@Composable
fun ChapterRow(
    chapterNumber: Double,
    title: String?,
    dateLabel: String?,
    isRead: Boolean,
    isDownloaded: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    val language = LocalAppLanguage.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            val numberText = if (chapterNumber == chapterNumber.toLong().toDouble()) {
                chapterNumber.toLong().toString()
            } else {
                chapterNumber.toString()
            }
            Text(
                text = CoreUiStrings.chapterLabel(language, numberText, title),
                style = MaterialTheme.typography.bodyLarge,
                color = if (isRead) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            dateLabel?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (isDownloaded) {
                StatusDot(color = KvColors.Gold, contentDescription = CoreUiStrings.downloaded(language))
            }
            if (isRead) {
                StatusDot(color = MaterialTheme.colorScheme.onSurfaceVariant, contentDescription = CoreUiStrings.read(language))
            }
        }
    }
}

@Composable
private fun StatusDot(color: androidx.compose.ui.graphics.Color, contentDescription: String) {
    Box(
        modifier = Modifier
            .size(8.dp)
            .clip(CircleShape)
            .background(color)
            .semantics { this.contentDescription = contentDescription },
    )
}
