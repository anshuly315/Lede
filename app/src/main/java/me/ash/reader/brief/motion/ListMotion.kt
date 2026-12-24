package me.ash.reader.brief.motion

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import me.ash.reader.brief.ui.style.LedeMotion
import kotlin.math.roundToInt
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.AndroidUiDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import me.ash.reader.brief.ui.adaptive.LocalLedeWindow

/**
 * Lede (8 Dec motion batch): motion for the article lists.
 *
 * - **Wave in** ([waveIn]), after AMWaveTransition by Andrea Mazzini (MIT): when a list is shown
 *   (Unread, All, Starred, a feed or a folder), the rows on screen slide in one after another. Each
 *   row waits `index / rows × 0.15 s` and moves for 0.65 s on a spring with damping 0.75, as in
 *   AMWaveTransition; here it comes from a third of the width with a fade instead of the whole width.
 * - **Layout morph** ([morphing]), after Yalantis' DisplaySwitcher (MIT): for a moment after the
 *   layout is changed in the View sheet, rows animate their height and place, so each story grows or
 *   shrinks from row to card instead of the list being redrawn.
 */
object ListMotion {
    private const val DURATION = 650
    private const val MAX_DELAY = 150
    private const val ROWS = 9

    private var lastSource: Any? = null
    private var lastSeen = 0L

    /** True for a moment after the layout was changed. */
    var morphing by mutableStateOf(false)
        private set
    private val scope = MainScope()
    private val frameScope = CoroutineScope(AndroidUiDispatcher.Main)
    private var morphJob: Job? = null

    /** Called when a list's layout is changed (ListLook.setMode). */
    /**
     * Lede (9 Dec, #23, after Material-Animations' Explode transition, lgvalle, MIT): when a story
     * opens, the rows above it slide up and the rows below slide down and fade, as if the list
     * parts around it. [partY] is the opened row's centre (in the window); [part] runs 0 → 1, and
     * goes back to 0 once the article covers the list. Advanced settings → Motion → Opening a story.
     */
    var partY by mutableStateOf(0f)
        private set
    val part = Animatable(0f)
    private var partJob: Job? = null

    fun partAround(y: Float) {
        if (MotionExtras.open != OpenStyle.Part || LedeMotion.factor <= 0f) return
        partY = y
        partJob?.cancel()
        partJob = frameScope.launch { // Lede (9 Dec): an animation needs the UI frame clock (MainScope has none: crashed opening a story)
            part.snapTo(0f)
            part.animateTo(1f, tween((380 * LedeMotion.factor).toInt().coerceAtLeast(1), easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)))
            delay((900 * LedeMotion.factor).toLong())
            part.snapTo(0f)
        }
    }

    fun layoutChanged() {
        if (LedeMotion.factor == 0f) return
        morphing = true
        morphJob?.cancel()
        morphJob = scope.launch { delay((900 * LedeMotion.factor).toLong().coerceAtLeast(300)); morphing = false }
    }

    /** When [source] (the list's paging items) first drew a row; a new list is a new source. */
    private fun firstSeen(source: Any): Long {
        if (source !== lastSource) { lastSource = source; lastSeen = SystemClock.uptimeMillis() }
        return lastSeen
    }

    /**
     * The wave for a row at [index] of the list drawn from [source]. Only rows drawn in the first
     * moment of a new list move; rows that scroll in later appear as usual.
     */
    @Composable
    fun waveIn(source: Any, index: Int): Modifier {
        if (LedeMotion.factor == 0f || LedeMotion.still) return Modifier
        val start = remember(source) { firstSeen(source) }
        val fresh = remember(source) { SystemClock.uptimeMillis() - start < 400 && index <= ROWS + 1 }
        if (!fresh) return Modifier
        val progress = remember(source) { Animatable(0f) }
        val width = with(LocalDensity.current) { LocalLedeWindow.current.widthDp.toPx() } // adaptive UI: the window's (or pane's) width
        LaunchedEffect(source) {
            delay(((index.coerceAtLeast(0).toFloat() / ROWS) * MAX_DELAY * LedeMotion.factor).toLong())
            progress.animateTo(1f, spring(dampingRatio = LedeMotion.bounce(0.75f), stiffness = Spring.StiffnessLow))
        }
        return Modifier.graphicsLayer {
            val p = progress.value
            translationX = (1f - p) * width / 3f
            alpha = p.coerceIn(0f, 1f)
        }
    }
}

/**
 * Lede (8 Dec motion batch): the motion of one article row in a lazy list: its wave when the list
 * first shows, and while the layout is changing, its height and place animating (layout morph).
 */
@Composable
fun androidx.compose.foundation.lazy.LazyItemScope.ledeRowMotion(source: Any, index: Int): Modifier {
    val wave = ListMotion.waveIn(source, index).then(partMotion())
    if (!ListMotion.morphing) return wave
    return wave
        .animateItem(fadeInSpec = null, fadeOutSpec = null, placementSpec = spring(dampingRatio = LedeMotion.bounce(0.8f), stiffness = Spring.StiffnessMediumLow))
        .animateContentSize(spring(dampingRatio = LedeMotion.bounce(0.8f), stiffness = Spring.StiffnessMediumLow))
}

/** Lede (#23): moves this row away from the story being opened (see [ListMotion.partAround]). */
@Composable
private fun partMotion(): Modifier {
    if (MotionExtras.open != OpenStyle.Part) return Modifier
    val centre = remember { floatArrayOf(Float.NaN) }
    val push = with(LocalDensity.current) { 140.dp.toPx() }
    return Modifier
        .onGloballyPositioned { c -> centre[0] = c.positionInWindow().y + c.size.height / 2f }
        .graphicsLayer {
            val p = ListMotion.part.value
            if (p > 0f && !centre[0].isNaN()) {
                val d = centre[0] - ListMotion.partY
                if (kotlin.math.abs(d) > 4f) {
                    translationY = (if (d < 0) -1f else 1f) * push * p
                    alpha = 1f - p
                }
            }
        }
}

/**
 * Lede (8 Dec motion batch): a number whose figures roll like a meter when it changes, after
 * JTNumberScrollAnimatedView by Jonathan Tribouharet (MIT): each figure scrolls through the figures
 * in between, the right-hand ones starting a little later (its `durationOffset`), easing out.
 */
@Composable
fun RollingNumber(value: Int, style: TextStyle = LocalTextStyle.current, color: Color = Color.Unspecified, fontWeight: FontWeight? = null) {
    val text = value.toString()
    // Lede (12 Dec, owner: "the gap between numbers appears uneven"): figures are drawn tabular
    // (every figure the same width, "tnum") and with no letter spacing, so 11, 104 and 1000 read
    // as evenly spaced. Each rolling figure also gets one fixed slot, the widest figure of the
    // font, centred: the slot used to be as wide as the three figures in its rolling column, so
    // a 1 next to a 0 got a different gap than a 1 next to a 7, and fonts without "tnum" still
    // came out uneven.
    val figureStyle = remember(style, fontWeight) { style.merge(TextStyle(fontFeatureSettings = "tnum", letterSpacing = 0.sp, fontWeight = fontWeight)) }
    if (LedeMotion.factor == 0f || LedeMotion.still) {
        Text(text, style = figureStyle, color = color); return
    }
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val slot = remember(figureStyle, measurer) { (0..9).maxOf { measurer.measure(it.toString(), figureStyle).size.width } }
    var previous by remember { mutableStateOf(value) }
    val up = value >= previous
    // Lede (audit, 25 Dec, TalkBack on the phone): each rolling figure is its own text, so a folder was read as
    // "Default. 3. 4. 3". A screen reader now gets the number as one.
    Row(Modifier.clearAndSetSemantics { this.text = androidx.compose.ui.text.AnnotatedString(text) }) {
        val figures = text.length
        text.forEachIndexed { i, c ->
            val place = figures - 1 - i // 0 = units, so a figure keeps its roll when the number gains a place
            val target = c - '0'
            androidx.compose.runtime.key(place) {
                RollingFigure(target, up, delayMillis = i * 70, style = figureStyle, color = color, slot = slot)
            }
        }
    }
    LaunchedEffect(value) { previous = value }
}

private val RollEase = CubicBezierEasing(0.15f, 0.7f, 0.25f, 1f)

@Composable
private fun RollingFigure(target: Int, up: Boolean, delayMillis: Int, style: TextStyle, color: Color, slot: Int) {
    // The position in figures: 0..9 wraps, so 9 → 0 rolls on to the next ten.
    val position = remember { Animatable(target.toFloat()) }
    LaunchedEffect(target) {
        val now = position.value
        val goal = if (up) { var g = target.toFloat(); while (g < now) g += 10f; g } else { var g = target.toFloat(); while (g > now) g -= 10f; g }
        if (goal == now) return@LaunchedEffect
        delay((delayMillis * LedeMotion.factor).toLong())
        position.animateTo(goal, tween(600, easing = RollEase))
        position.snapTo(((goal % 10f) + 10f) % 10f)
    }
    Box(
        Modifier.clipToBounds().layout { m, c ->
            val p = m.measure(c)
            // One figure tall; the column of figures is drawn moved by the position.
            val h = p.height / 3
            // Lede: one fixed slot per figure (the font's widest figure), the figure centred in it.
            val w = maxOf(slot, p.width)
            layout(w, h) { p.place((w - p.width) / 2, -h) }
        },
    ) {
        Column(Modifier.graphicsLayer {
            val v = position.value
            val frac = v - kotlin.math.floor(v)
            translationY = -frac * (size.height / 3f)
        }, horizontalAlignment = Alignment.CenterHorizontally) { // Lede: a narrow figure (1) sat at the left of its column
            val v = position.value
            val base = kotlin.math.floor(v).roundToInt()
            for (k in -1..1) {
                val f = (((base + k) % 10) + 10) % 10
                Text(f.toString(), style = style, color = color)
            }
        }
    }
}
