package me.ash.reader.brief.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.MarkEmailUnread
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Lede: the icon shown for a gesture's action (pull indicator and the sideways chip). */
fun gestureIcon(action: PullAction): ImageVector? = when (action) {
    PullAction.Star -> Icons.Outlined.StarOutline
    PullAction.UnreadBack -> Icons.Outlined.MarkEmailUnread
    PullAction.Back -> Icons.AutoMirrored.Outlined.ArrowBack
    PullAction.Share -> Icons.Outlined.IosShare
    PullAction.Browser -> Icons.Outlined.OpenInBrowser
    PullAction.Summary -> Icons.Outlined.AutoAwesome
    PullAction.FullText -> Icons.AutoMirrored.Outlined.Article
    PullAction.Listen -> Icons.Outlined.Headphones
    PullAction.Translate -> Icons.Outlined.Translate
    PullAction.Article, PullAction.Off -> null
}

/** Lede: a short name for the chip ("Mark unread & back to list" is too long beside the page). */
private fun chipLabel(action: PullAction): String = when (action) {
    PullAction.Star -> "Star"
    PullAction.UnreadBack -> "Unread"
    PullAction.Back -> "Back"
    PullAction.Browser -> "Browser"
    PullAction.Summary -> "Summary"
    PullAction.FullText -> "Full text"
    PullAction.Listen -> "Listen"
    else -> action.label
}

/**
 * Lede (12 Dec): while a sideways swipe set to an action is dragged, a round chip with the action's
 * icon shows in the gap the article leaves at the side. It fades in with the drag and fills (with a
 * haptic tick) once past the line that runs the action on release.
 */
@Composable
fun SwipeActionChip() {
    val g = LedeGestures
    val action = g.actionSwipe ?: return
    val icon = gestureIcon(action) ?: return
    val armed = g.actionArmed
    LaunchedEffect(armed) { if (armed && g.haptics) LedeHaptics.threshold() }
    val scheme = MaterialTheme.colorScheme
    Box(Modifier.fillMaxSize(), contentAlignment = if (g.pageX < 0) Alignment.CenterEnd else Alignment.CenterStart) {
        Column(
            modifier = Modifier
                .padding(horizontal = 14.dp)
                .graphicsLayer {
                    val p = (kotlin.math.abs(g.pageX) / (LedeGestures.ACTION_LINE_DP.dp.toPx())).coerceIn(0f, 1f)
                    alpha = p
                    scaleX = 0.8f + 0.2f * p
                    scaleY = 0.8f + 0.2f * p
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .background(if (armed) scheme.primary else scheme.primary.copy(alpha = 0.14f), CircleShape)
                    .border(1.5.dp, scheme.primary, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = action.label, tint = if (armed) scheme.onPrimary else scheme.primary, modifier = Modifier.size(22.dp))
            }
            Text(chipLabel(action), color = scheme.primary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
