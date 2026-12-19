package me.ash.reader.brief.motion

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import me.ash.reader.brief.ui.LedeHaptics
import kotlin.math.roundToInt

/**
 * Lede (9 Dec, #34, after nanihadesuka's LazyColumnScrollbar, MIT): a scroll thumb on the right
 * edge of a long list that you can grab and drag to fly through it. While it's held, a bubble
 * beside it names the day you're on ([dayAt] for an item index), and a light tick marks each new
 * day. The thumb shows while the list moves and fades a moment after it stops; the thumb alone is
 * kept out of Android's back gesture, so a swipe from the edge still goes back. Lists shorter than
 * [minItems] don't get one.
 */
@Composable
fun DateScroller(
    state: LazyListState,
    dayAt: (Int) -> String?,
    modifier: Modifier = Modifier,
    minItems: Int = 40,
) {
    val total by remember { derivedStateOf { state.layoutInfo.totalItemsCount } }
    if (total < minItems) return
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    var shown by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val moving = state.isScrollInProgress
    LaunchedEffect(moving, dragging) {
        if (moving || dragging) shown = true
        else { delay(1200); shown = false }
    }
    val alpha by animateFloatAsState(if (shown) 1f else 0f, tween(if (shown) 120 else 300), label = "thumb")
    val listFraction by remember {
        derivedStateOf {
            val info = state.layoutInfo
            val visible = info.visibleItemsInfo.size.coerceAtLeast(1)
            val last = (info.totalItemsCount - visible).coerceAtLeast(1)
            (state.firstVisibleItemIndex.toFloat() / last).coerceIn(0f, 1f)
        }
    }
    val fraction = if (dragging) dragFraction else listFraction
    var day by remember { mutableStateOf<String?>(null) }

    BoxWithConstraints(modifier.fillMaxHeight().width(160.dp).padding(top = 96.dp, bottom = 150.dp)) {
        val trackPx = with(LocalDensity.current) { (maxHeight - 48.dp).toPx() }
        val y = (fraction * trackPx).roundToInt()
        // The bubble, to the left of the thumb.
        AnimatedVisibility(
            visible = dragging && day != null,
            enter = fadeIn(tween(me.ash.reader.brief.ui.LedeDuration.Quick)) + scaleIn(initialScale = 0.8f),
            exit = fadeOut(tween(me.ash.reader.brief.ui.LedeDuration.Quick)) + scaleOut(targetScale = 0.8f),
            modifier = Modifier.align(Alignment.TopEnd).offset { IntOffset(-36.dp.roundToPx(), y + 6.dp.roundToPx()) },
        ) {
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.primary, shadowElevation = 4.dp) {
                Text(day.orEmpty(), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
            }
        }
        // The thumb: a 48 dp tall touch area around a thin bar.
        Box(
            Modifier.align(Alignment.TopEnd).offset { IntOffset(0, y) }.size(28.dp, 48.dp)
                .graphicsLayer { this.alpha = alpha }
                .systemGestureExclusion()
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = { dragging = true; dragFraction = listFraction; LedeHaptics.tick() },
                        onDragEnd = { dragging = false },
                        onDragCancel = { dragging = false },
                    ) { change, amount ->
                        change.consume()
                        dragFraction = (dragFraction + amount / trackPx).coerceIn(0f, 1f)
                        val info = state.layoutInfo
                        val visible = info.visibleItemsInfo.size.coerceAtLeast(1)
                        val index = (dragFraction * (info.totalItemsCount - visible).coerceAtLeast(0)).roundToInt()
                        val label = dayAt(index)
                        if (label != null && label != day) {
                            if (day != null) LedeHaptics.tick()
                            day = label
                        }
                        scope.launch { state.scrollToItem(index) }
                    }
                },
            contentAlignment = Alignment.CenterEnd,
        ) {
            Box(
                Modifier.padding(end = 4.dp).size(if (dragging) 8.dp else 5.dp, 40.dp)
                    .background(
                        if (dragging) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        RoundedCornerShape(4.dp),
                    )
            )
        }
    }
}
