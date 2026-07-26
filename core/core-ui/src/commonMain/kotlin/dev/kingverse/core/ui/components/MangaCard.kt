package dev.kingverse.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.kingverse.core.ui.theme.KvColors

/**
 * Couverture + titre + badge non-lus (03_UI_UX.md §2.2 : `MangaCard`). Utilisé par la
 * grille de la Bibliothèque (§3.1) et, plus tard, les résultats de recherche (§3.4).
 *
 * `coverUrl` n'est pas encore chargé en réseau : aucune bibliothèque de chargement
 * d'image n'est câblée dans ce module (Phase 2, en même temps que le sandbox
 * d'extensions réel fournira de vraies URLs de couverture). En attendant, un
 * placeholder dégradé violet royal → bleu nuit affiche l'initiale du titre — jamais
 * d'espace vide ou d'icône cassée.
 */
@Composable
fun MangaCard(
    title: String,
    unreadCount: Int = 0,
    coverUrl: String? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Box(modifier = Modifier.fillMaxWidth().aspectRatio(0.7f)) {
            MangaCoverPlaceholder(title = title, modifier = Modifier.fillMaxSize())
            if (unreadCount > 0) {
                UnreadBadge(count = unreadCount, modifier = Modifier.align(Alignment.TopEnd).padding(6.dp))
            }
        }
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun MangaCoverPlaceholder(title: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(listOf(KvColors.RoyalVioletDark, KvColors.MidnightBlue)),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = title.trim().firstOrNull()?.uppercase() ?: "?",
            style = MaterialTheme.typography.displayLarge,
            color = KvColors.PureWhite.copy(alpha = 0.85f),
        )
    }
}

@Composable
private fun UnreadBadge(count: Int, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(KvColors.Gold)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (count > 99) "99+" else count.toString(),
            style = MaterialTheme.typography.labelSmall,
            color = KvColors.DeepBlack,
        )
    }
}
