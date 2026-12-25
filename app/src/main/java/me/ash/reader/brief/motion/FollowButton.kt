package me.ash.reader.brief.motion

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import me.ash.reader.brief.ui.style.LedeMotion
import me.ash.reader.brief.ui.BriefCircularProgress
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.LedeDuration

/**
 * Lede (8 Dec motion batch): Add feeds' Follow button, after TKSubmitTransition by Takuya Okamoto
 * (MIT): tapping Follow shrinks the button into a round spinner while Lede checks the feed, then it
 * opens out again as "Following ✓". If the feed can't be followed it opens out as Follow again with
 * a short shake. With App animations off it changes at once.
 */
@Composable
fun FollowMorphButton(
    followed: Boolean,
    busy: Boolean,
    onFollow: () -> Unit,
    onFollowedClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_follow),
) {
    val shake = remember { Animatable(0f) }
    // Lede (25 Dec): the feed reaches the list a moment after the work ends. The button took that moment for a failure:
    // it flashed Follow again, and its shake was cut off halfway, which left it standing beside its place.
    var working by remember { mutableStateOf(busy) }
    val spins = busy || working && !followed
    LaunchedEffect(busy, followed) {
        shake.snapTo(0f)
        if (busy) { working = true; return@LaunchedEffect }
        if (!working) return@LaunchedEffect
        if (!followed) delay(500)
        working = false
        if (followed) GestureHaptics.land() // #37: lands as "Following"
        else if (LedeMotion.factor > 0f) for (x in floatArrayOf(-10f, 10f, -7f, 7f, -3f, 0f)) shake.animateTo(x, tween(55))
    }
    BoxWithConstraints(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val full = maxWidth
        val width by animateDpAsState(
            if (spins) 48.dp else full,
            spring(dampingRatio = LedeMotion.bounce(0.75f), stiffness = 500f),
            label = "followWidth",
        )
        val colours = MaterialTheme.colorScheme
        Surface(
            shape = Corner.Pill, // Lede (owner, 12 Dec): nearly square in E-ink
            color = if (followed) colours.surface else colours.primary,
            contentColor = if (followed) colours.onSurface else colours.onPrimary,
            border = if (followed) BorderStroke(1.dp, colours.outline) else null,
            modifier = Modifier
                .width(width)
                .height(48.dp)
                .graphicsLayer { translationX = shake.value * density }
                .clickable(enabled = !spins) { if (followed) onFollowedClick() else onFollow() },
        ) {
            Box(contentAlignment = Alignment.Center) {
                AnimatedContent(
                    targetState = when { spins -> 1; followed -> 2; else -> 0 },
                    transitionSpec = { (fadeIn(tween(LedeDuration.Quick)) + scaleIn(initialScale = 0.8f)) togetherWith fadeOut(tween(LedeDuration.Quick)) },
                    label = "followState",
                ) { s ->
                    when (s) {
                        1 -> BriefCircularProgress(modifier = Modifier.size(22.dp), color = colours.onPrimary, strokeWidth = 2.5.dp)
                        2 -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                            Icon(Icons.Outlined.Check, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_following))
                        }
                        else -> Text(label, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
            }
        }
    }
}
