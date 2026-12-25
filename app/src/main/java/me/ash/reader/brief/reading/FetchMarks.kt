package me.ash.reader.brief.reading

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import me.ash.reader.brief.motion.SkeletonParagraphs
import me.ash.reader.brief.ui.plainTitles
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.LedeMotion

/*
 * Lede (owner, 24 Dec, the "loading marks" mock-up, button choice A and page choice P1): what shows while the full
 * article is being fetched. He had Smart RSS's four turning dots in mind and asked for "something else rather than
 * four dots": the bar's page icon writes its three lines one after another, and on the page the short orange rule
 * under the headline travels along its line and back while shining lines hold the text's place. The headline and
 * the picture stay where they were. E-ink has no smooth motion, so there both move in plain steps.
 *
 * The timing is worked out in the small functions below (they have tests); the drawing follows them.
 */

/** One round of the page icon writing itself, in milliseconds: three lines in turn, a rest, then cleared. */
const val WRITE_ROUND_MS = 1500f

/** E-ink, and with motion off: one more whole line every this long (none, one, two, three, and again). */
const val WRITE_STEP_MS = 380L

/** E-ink, and with motion off: the rule hops on every this long. */
const val RULE_STEP_MS = 280L

/** The least time the writing shows once it has begun, so a quick fetch writes two lines instead of flickering. */
const val FETCH_MIN_SHOWN_MS = 600L

private fun part(x: Float, from: Float, to: Float): Float = ((x - from) / (to - from)).coerceIn(0f, 1f)

/** Slow at both ends, quick in the middle. */
private fun smooth(k: Float): Float = k * k * (3f - 2f * k)

/**
 * How much of line [line] (0, 1 or 2, top to bottom) of the page icon is written at [phase] (0 to 1) of a round:
 * each line takes a fifth of the round, one after another, and then all three rest until [linesInk] clears them.
 */
fun lineWritten(phase: Float, line: Int): Float = smooth(part(phase, line * 0.2f, line * 0.2f + 0.2f))

/** How dark the written lines are at [phase]: full until the rest is over, then gone by the end of the round. */
fun linesInk(phase: Float): Float = 1f - part(phase, 0.84f, 1f)

/** E-ink and motion off: how many whole lines show at [step] (0, 1, 2, 3, and round again). */
fun linesAtStep(step: Int): Int = step.mod(4)

/**
 * Where the rule is along its line (0 is home under the headline's start, 1 the far end), [ms] after it set off:
 * [oneWayMs] out and the same back, easing at both ends, for as long as the fetch runs.
 */
fun ruleAt(ms: Float, oneWayMs: Float): Float {
    if (oneWayMs <= 0f) return 0f
    val round = ms.coerceAtLeast(0f) % (2f * oneWayMs)
    return smooth(if (round <= oneWayMs) round / oneWayMs else 2f - round / oneWayMs)
}

/** E-ink and motion off: the rule's place at [step]: four hops out, four back. */
fun ruleAtStep(step: Int): Float {
    val s = step.mod(8)
    return (if (s <= 4) s else 8 - s) / 4f
}

/** How much longer the writing stays after the fetch ended, when it has shown for [shownForMs] so far. */
fun holdLeftMs(shownForMs: Long): Long = (FETCH_MIN_SHOWN_MS - shownForMs).coerceIn(0L, FETCH_MIN_SHOWN_MS)

/** True inside the article page while its text is being fetched: the rule under the headline travels. */
val LocalArticleFetching = compositionLocalOf { false }

/**
 * Which story's headline is on the page, so that it stays put while its full text is fetched. The page is drawn
 * anew for each state (the feed's text, fetching, the full text), and a newly drawn headline normally slides in.
 * A fetching page drawn while the same story is already showing, and the page that follows the fetching one, keep
 * the headline still instead. A story that opens straight into fetching still arrives as usual.
 */
internal object HeadlineHeld {
    private val pages = HashMap<String, Int>() // pages of a story on screen now
    private val fetching = HashMap<String, Int>() // those of them showing it being fetched
    // Seen on the emulator: one slot was not enough. The neighbouring stories' pages are drawn too (for the swipe), and
    // whichever drew last took the slot, so the open story's reading time dropped out while it was fetched.
    private class Kept<T> : LinkedHashMap<String, T>() {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, T>?): Boolean = size > 12
    }
    private val minutes = Kept<Int?>()
    private val headings = Kept<String>()

    /** Whether a page of [key] drawn now keeps its headline still. Ask before [enter]. */
    fun stays(key: String, loading: Boolean): Boolean = ((if (loading) pages else fetching)[key] ?: 0) > 0

    fun enter(key: String, loading: Boolean) {
        pages[key] = (pages[key] ?: 0) + 1
        if (loading) fetching[key] = (fetching[key] ?: 0) + 1
    }

    fun leave(key: String, loading: Boolean) {
        drop(pages, key)
        if (loading) drop(fetching, key)
    }

    private fun drop(map: HashMap<String, Int>, key: String) {
        val left = (map[key] ?: 0) - 1
        if (left > 0) map[key] = left else map.remove(key)
    }

    /** The reading time last shown for a story, so the line above the headline doesn't change while fetching. */
    fun noteMinutes(key: String, value: Int?) { minutes.remove(key); minutes[key] = value }
    fun minutesFor(key: String): Int? = minutes[key]

    /** The headline as it stood: a notice's is short while its own words say the rest, and those are gone while fetching. */
    fun noteHeading(key: String, value: String) { headings.remove(key); headings[key] = value }
    fun headingFor(key: String): String? = headings[key]

    internal fun clear() { pages.clear(); fetching.clear(); minutes.clear(); headings.clear() }
}

/** Whether the marks move in plain steps: E-ink always, and any look with the app's motion off. */
@Composable
private fun inSteps(): Boolean = BriefStyle.paper || LedeMotion.factor <= 0f

/**
 * Milliseconds of real time since this came onto the page, a frame at a time. It is not an animation, so neither
 * the app's motion speed nor the system's animator scale stretches or stops it.
 */
@Composable
private fun frameClockMs(): State<Float> = produceState(0f) {
    val start = withFrameNanos { it }
    while (true) withFrameNanos { value = (it - start) / 1_000_000f }
}

/** Counts up by one every [everyMs]. */
@Composable
private fun stepClock(everyMs: Long): State<Int> = produceState(0) {
    while (true) { delay(everyMs); value++ }
}

/**
 * True while [fetching], and for the rest of [FETCH_MIN_SHOWN_MS] once it has begun: most pages arrive within a
 * second, and a mark that came and went in a blink read as a glitch.
 */
@Composable
fun heldFetching(fetching: Boolean): Boolean {
    var shown by remember { mutableStateOf(fetching) }
    var since by remember { mutableLongStateOf(SystemClock.uptimeMillis()) }
    LaunchedEffect(fetching) {
        if (fetching) { since = SystemClock.uptimeMillis(); shown = true }
        else if (shown) { delay(holdLeftMs(SystemClock.uptimeMillis() - since)); shown = false }
    }
    return fetching || shown
}

/**
 * The bar's page icon while the full article is fetched: its outline stays and its three lines write themselves
 * in turn, rest, clear and start again (see [lineWritten]); in steps, a whole line at a time. Drawn on the icon's
 * own 24-unit grid so it sits exactly where the icon's lines are; mirrored for right-to-left, as the icon is.
 */
@Composable
internal fun WritingPageIcon(description: String, tint: Color, modifier: Modifier = Modifier) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val steps = inSteps()
    val ms = if (steps) null else frameClockMs()
    val step = if (steps) stepClock(WRITE_STEP_MS) else null
    Canvas(modifier.semantics { contentDescription = description }) {
        val u = size.minDimension / 24f
        scale(if (rtl) -1f else 1f, 1f) {
            // The page: Material's outline runs from 3 to 21 with a 2-unit line, round outside and square inside.
            drawRoundRect(tint, topLeft = Offset(4f * u, 4f * u), size = Size(16f * u, 16f * u), cornerRadius = CornerRadius(u, u), style = Stroke(2f * u))
            val phase = ms?.let { (it.value % WRITE_ROUND_MS) / WRITE_ROUND_MS }
            val ink = if (phase != null) linesInk(phase) else 1f
            val whole = step?.let { linesAtStep(it.value) } ?: 0
            for (line in 0..2) {
                val length = if (line == 2) 7f else 10f // the last line is the short one
                val done = if (phase != null) lineWritten(phase, line) else if (line < whole) 1f else 0f
                if (done > 0f && ink > 0f) drawRect(
                    tint.copy(alpha = tint.alpha * ink),
                    topLeft = Offset(7f * u, (7f + 4f * line) * u),
                    size = Size(length * done * u, 2f * u),
                )
            }
        }
    }
}

/**
 * The rule's place along its line (see [ruleAt]) while [running]; home otherwise. Read it inside a draw block, so
 * only the rule is redrawn. Classic takes its time (1.1 s each way); Expressive is brisker; E-ink hops.
 */
@Composable
fun rememberRuleTravel(running: Boolean): State<Float> {
    if (!running) return remember { mutableFloatStateOf(0f) }
    if (inSteps()) {
        val step = stepClock(RULE_STEP_MS)
        return remember { derivedStateOf { ruleAtStep(step.value) } }
    }
    val ms = frameClockMs()
    val oneWay = if (plainTitles) 1100f else 850f
    return remember(oneWay) { derivedStateOf { ruleAt(ms.value, oneWay) } }
}

/**
 * The text's place while the full article is fetched: shining lines. Expressive has no rule under its headline, so
 * there a short bar in the look's own colour travels along a soft track above the lines instead.
 */
@Composable
fun FetchingBody(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth()) {
        if (!editionLook()) {
            val at = rememberRuleTravel(true)
            val track = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
            val bar = MaterialTheme.colorScheme.primary
            Spacer(
                Modifier.fillMaxWidth().height(4.dp).drawBehind {
                    val round = CornerRadius(size.height / 2f)
                    val w = 40.dp.toPx()
                    drawRoundRect(track, cornerRadius = round)
                    drawRoundRect(bar, topLeft = Offset(at.value * (size.width - w).coerceAtLeast(0f), 0f), size = Size(w, size.height), cornerRadius = round)
                }
            )
            Spacer(Modifier.height(18.dp))
        }
        SkeletonParagraphs()
    }
}
