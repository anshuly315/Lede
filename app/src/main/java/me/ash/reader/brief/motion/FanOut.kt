package me.ash.reader.brief.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.launch
import me.ash.reader.brief.ui.style.LedeMotion
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** One button of a [FanOut]. */
class FanItem(val icon: ImageVector, val label: String, val onClick: () -> Unit)

/**
 * Lede (9 Dec, owner's pick from the fantastic-ios-animation left-outs): buttons that shoot out in
 * an arc above the button that was held, after AwesomeMenu by levey (MIT): each item flies past
 * its place (its `farRadius`) and springs back (`endRadius`), the next one 0.036 s later
 * (`timeOffset`), turning as it goes; tapping outside folds them back. Used by the article bar's AI
 * button (hold it) for Pocket AI's styles. Put it inside the held button's Box.
 */
@Composable
fun FanOut(
    items: List<FanItem>,
    onDismiss: () -> Unit,
    startDegrees: Double = 195.0, // 180 is left, 270 straight up
    sweepDegrees: Double = 150.0,
    radiusDp: Int = 92,
) {
    val n = items.size
    val progress = remember { List(n) { Animatable(0f) } }
    LaunchedEffect(Unit) {
        progress.forEachIndexed { i, a ->
            launch {
                kotlinx.coroutines.delay((i * 36 * LedeMotion.factor).toLong())
                a.animateTo(1f, spring(dampingRatio = LedeMotion.bounce(0.55f), stiffness = 420f))
            }
        }
    }
    val radius = radiusDp.dp
    val box = 300.dp
    Popup(
        alignment = Alignment.Center,
        offset = IntOffset(0, 0),
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        Box(Modifier.size(box), contentAlignment = Alignment.Center) {
            items.forEachIndexed { i, item ->
                // Spread over the arc above the button, from left to right.
                val angle = Math.toRadians(startDegrees + sweepDegrees * (if (n == 1) 0.5 else i / (n - 1.0)))
                val p = progress[i]
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier
                        .width(72.dp)
                        .offset {
                            val r = radius.toPx() * p.value
                            IntOffset((cos(angle) * r).roundToInt(), (sin(angle) * r).roundToInt())
                        }
                        .graphicsLayer {
                            val k = p.value.coerceIn(0f, 1.2f)
                            scaleX = 0.4f + 0.6f * k; scaleY = 0.4f + 0.6f * k
                            alpha = p.value.coerceIn(0f, 1f)
                            rotationZ = (1f - p.value) * -180f
                        },
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        shadowElevation = 6.dp,
                        modifier = Modifier.size(48.dp).clickable { onDismiss(); item.onClick() },
                    ) {
                        Box(contentAlignment = Alignment.Center) { Icon(item.icon, contentDescription = item.label, modifier = Modifier.size(22.dp)) }
                    }
                    Text(
                        item.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier
                            .graphicsLayer { alpha = ((p.value - 0.5f) * 2f).coerceIn(0f, 1f) }
                            .clickable { onDismiss(); item.onClick() },
                    )
                }
            }
        }
    }
}
