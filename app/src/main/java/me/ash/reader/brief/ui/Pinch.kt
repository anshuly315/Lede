package me.ash.reader.brief.ui

import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.core.content.edit
import kotlinx.coroutines.launch
import me.ash.reader.brief.ui.style.LedeMotion
import me.ash.reader.brief.backup.ledePrefs
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import me.ash.reader.brief.ui.style.BriefStyle

/**
 * Lede (owner, 9 Dec, pinch mock-up): how roomy the Feeds tree is. Pinch the Feeds page to step
 * between them (pinch out = roomier, in = tighter), or pick one in the Feeds hold options.
 * - Compact: small 18 dp icons, slim 36 dp rows, counts only;
 * - Standard: as before;
 * - Roomy: 36 dp icon tiles, taller rows, the unread count on its own line under the name.
 */
object FeedDensity {
    private const val FILE = "lede_feed_density"
    private var ready = false
    val names = listOf("Compact", "Standard", "Roomy")

    /** 0 Compact, 1 Standard, 2 Roomy. */
    var level by mutableIntStateOf(1)
        private set

    /** Lede (26 Dec, LookReset): reads the settings file again. */
    internal fun readAgain(context: Context) { ready = false; init(context) }

    fun init(context: Context) {
        if (ready) return
        level = context.applicationContext.ledePrefs(FILE).getInt("level", 1).coerceIn(0, 2)
        ready = true
    }

    fun set(context: Context, value: Int) {
        init(context)
        level = value.coerceIn(0, 2)
        context.applicationContext.ledePrefs(FILE).edit { putInt("level", level) }
    }

    val compact get() = level == 0
    val roomy get() = level == 2

    /** The feed icon's size: 18, 20 (as before) or 28 dp. */
    val iconSize: Dp get() = when (level) { 0 -> 18.dp; 2 -> 28.dp; else -> 20.dp }
    /** The box the icon sits in (the width of the folder's tile above it). */
    val iconBox: Dp get() = if (level == 2) 36.dp else 36.dp
    /** Space above and below a feed row. */
    val rowPad: Dp get() = when (level) { 0 -> 4.dp; 2 -> 12.dp; else -> 8.dp }
    /** Space above and below a folder row. */
    val groupPad: Dp get() = when (level) { 0 -> 6.dp; 2 -> 16.dp; else -> 12.dp }
}

/**
 * Lede (owner, 9 Dec): a two-finger pinch on [this] steps a choice one place per gesture: pinching
 * out past ~1.15x calls [onStep] (+1), pinching in past ~0.87x calls it with -1. One finger is
 * never touched (scrolling, taps and holds go through), and nothing is consumed until a second
 * finger is down. While pinching, the content stretches a little with the fingers and then settles
 * back: springy in Expressive, smooth in Classic, at once in E-ink or with motion Off.
 */
/*
 * Lede (owner, 19 Dec, Settings pinch mock-up): with [commitOnRelease] the step is only previewed while the fingers are
 * down ([onPreview] with the direction, or 0 when the pinch falls back short of a step) and made when they lift; letting
 * go short of it springs back with no change. Where [canStep] says there is no step that way (the first or last look),
 * the page resists the fingers and [onPreview] gets the direction with allowed = false (the pill nudges).
 */
@Composable
fun Modifier.pinchToStep(
    commitOnRelease: Boolean = false,
    canStep: (Int) -> Boolean = { true },
    onPreview: (dir: Int, allowed: Boolean) -> Unit = { _, _ -> },
    onStep: (Int) -> Unit,
): Modifier {
    val scope = rememberCoroutineScope()
    val live = remember { Animatable(1f) }
    return this
        .pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                var zoom = 1f
                var stepped = false
                var pinching = false
                var pending = 0
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val down = event.changes.count { it.pressed }
                    if (down == 0) break
                    if (down >= 2) {
                        pinching = true
                        zoom *= event.calculateZoom()
                        event.changes.forEach { it.consume() } // the list does not scroll under two fingers
                        if (commitOnRelease) {
                            val dir = when { zoom > 1.10f -> 1; zoom < 0.91f -> -1; else -> 0 }
                            val allowed = dir == 0 || canStep(dir)
                            val shown = if (allowed) zoom.coerceIn(0.88f, 1.14f) else 1f + (zoom - 1f).coerceIn(-0.25f, 0.25f) * 0.2f
                            scope.launch { live.snapTo(shown) }
                            if (dir != pending) {
                                pending = dir
                                if (dir != 0 && allowed) LedeHaptics.tick()
                                onPreview(dir, allowed)
                            }
                        } else if (!stepped) {
                            scope.launch { live.snapTo((zoom).coerceIn(0.9f, 1.12f)) }
                            val dir = when { zoom > 1.15f -> 1; zoom < 0.87f -> -1; else -> 0 }
                            if (dir != 0) { stepped = true; LedeHaptics.tick(); onStep(dir) }
                        }
                    }
                }
                if (commitOnRelease && pending != 0 && canStep(pending)) onStep(pending)
                if (pinching) scope.launch {
                    if (LedeMotion.factor == 0f) live.snapTo(1f)
                    else live.animateTo(1f, if (LedeMotion.bouncy) spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow) else tween(LedeDuration.Standard))
                }
            }
        }
        .graphicsLayer {
            scaleY = live.value
            transformOrigin = TransformOrigin(0.5f, 0f)
        }
}

/**
 * Lede (owner, 12 Dec): the small pill that says where a pinch landed ("Settings look 2 of 4",
 * "Feeds 3 of 5"). [show] sets the text; [PinchStepPill] draws it near the bottom for about a second.
 */
object PinchStep {
    var text by androidx.compose.runtime.mutableStateOf<String?>(null)
        private set
    var shownAt by androidx.compose.runtime.mutableLongStateOf(0L)
        private set
    /** Lede (19 Dec): which step the pill marks (-1: no dots) of how many, and a count that makes the pill nudge. */
    var step by androidx.compose.runtime.mutableIntStateOf(-1)
        private set
    var steps by androidx.compose.runtime.mutableIntStateOf(0)
        private set
    var nudges by androidx.compose.runtime.mutableIntStateOf(0)
        private set
    fun show(text: String, step: Int = -1, steps: Int = 0) {
        this.text = text
        this.step = step
        this.steps = steps
        shownAt = System.currentTimeMillis()
    }
    /** The end stop: the pill shakes a little (there is no further step that way). */
    fun nudge() { nudges++; shownAt = System.currentTimeMillis() }
}

/** Draws [PinchStep]'s pill in a Box, at the bottom centre, for about a second after each step. */
@Composable
fun androidx.compose.foundation.layout.BoxScope.PinchStepPill(bottom: Dp = 96.dp) {
    var visible by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    val at = PinchStep.shownAt
    androidx.compose.runtime.LaunchedEffect(at) {
        if (at == 0L || System.currentTimeMillis() - at > 1500) return@LaunchedEffect
        visible = true
        kotlinx.coroutines.delay(1100)
        visible = false
    }
    val shake = remember { Animatable(0f) }
    androidx.compose.runtime.LaunchedEffect(PinchStep.nudges) {
        if (PinchStep.nudges == 0 || LedeMotion.factor == 0f) return@LaunchedEffect
        for (x in listOf(8f, -6f, 4f, -2f, 0f)) shake.animateTo(x, tween(45))
    }
    androidx.compose.animation.AnimatedVisibility(
        visible = visible,
        enter = androidx.compose.animation.fadeIn(),
        exit = androidx.compose.animation.fadeOut(),
        modifier = Modifier.align(Alignment.BottomCenter)
            .navigationBarsPadding().padding(bottom = bottom)
            .graphicsLayer { translationX = shake.value * density },
    ) {
        val paper = BriefStyle.paper
        Surface(
            shape = if (paper) RoundedCornerShape(2.dp) else Corner.Full,
            color = if (paper) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.inverseSurface,
            contentColor = if (paper) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.inverseOnSurface,
            border = if (paper) BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface) else null,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(PinchStep.text.orEmpty(), style = MaterialTheme.typography.labelLarge)
                if (PinchStep.steps > 1 && PinchStep.step >= 0) {
                    Spacer(Modifier.width(10.dp))
                    val ink = LocalContentColor.current
                    repeat(PinchStep.steps) { i ->
                        if (i > 0) Spacer(Modifier.width(5.dp))
                        Box(
                            Modifier.size(6.dp)
                                .clip(if (paper) RoundedCornerShape(1.dp) else CircleShape)
                                .background(ink.copy(alpha = if (i == PinchStep.step) 1f else 0.35f))
                        )
                    }
                }
            }
        }
    }
}
