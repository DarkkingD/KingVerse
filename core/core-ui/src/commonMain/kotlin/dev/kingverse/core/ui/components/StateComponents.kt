package dev.kingverse.core.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.kingverse.core.ui.theme.CoreUiStrings
import dev.kingverse.core.ui.theme.LocalAppLanguage

/**
 * État vide générique (03_UI_UX.md §2.2 `EmptyState`, §6 : tableau des messages/actions
 * par contexte — ex. bibliothèque vide, aucune extension installée). Le message et
 * l'action restent entièrement pilotés par l'appelant : ce composant ne connaît aucun
 * texte spécifique à un écran particulier.
 */
@Composable
fun EmptyState(
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            Button(onClick = onAction) { Text(actionLabel) }
        }
    }
}

/**
 * État d'erreur générique avec retry optionnel (03_UI_UX.md §2.2 `ErrorState`, §6 :
 * "Retry / Ignorer"). `onRetry` nul rend l'action masquée plutôt que désactivée,
 * pour les erreurs qui ne peuvent structurellement pas être réessayées.
 */
@Composable
fun ErrorState(
    message: String,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center,
        )
        if (onRetry != null) {
            OutlinedButton(onClick = onRetry) { Text(CoreUiStrings.retry(LocalAppLanguage.current)) }
        }
    }
}

/**
 * Squelette de chargement animé (03_UI_UX.md §3.3 : "Indicateur de chargement par
 * page (squelette gris), jamais d'écran blanc"). Un simple fondu en boucle plutôt
 * qu'un dégradé qui balaie, pour rester sobre sur des grilles denses (bibliothèque,
 * résultats de recherche) sans distraire de la lecture des couvertures déjà chargées.
 */
@Composable
fun LoadingShimmer(modifier: Modifier = Modifier, height: Dp = 160.dp) {
    val transition = rememberInfiniteTransition(label = "loading-shimmer")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.75f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "loading-shimmer-alpha",
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = alpha)),
    )
}
