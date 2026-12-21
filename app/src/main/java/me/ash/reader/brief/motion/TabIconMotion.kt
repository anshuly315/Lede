package me.ash.reader.brief.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import me.ash.reader.brief.ui.style.LedeMotion

/** What a bottom-bar icon does when its tab is picked. */
enum class TabMove { Turn, Pop, Hop }

/** The move for the bar's tab at [index] (Starred, Unread, All). */
fun tabMoveAt(index: Int): TabMove = when (index) { 0 -> TabMove.Turn; 1 -> TabMove.Pop; else -> TabMove.Hop }

/**
 * Lede (8 Dec motion batch): each bottom-bar icon moves its own way when its tab is picked, after
 * Ramotion's animated-tab-bar (MIT), whose items each carry their own animation:
 * - Starred **turns** (its RAMRotationAnimation, here two star points, 144°, with a little overshoot);
 * - Unread **pops** (RAMBounceAnimation: scale 1 → 1.4 → 0.9 → 1.15 → 0.95 → 1.02 → 1 in 0.5 s);
 * - All **hops** (a short jump and land, like its RAMTransitionItemAnimations).
 * Those three moves are Expressive's. Classic's icons only press in and settle; E-ink's do not move; nothing
 * moves with App animations off.
 */
@Composable
fun Modifier.tabIconMotion(move: TabMove, selected: Boolean): Modifier {
    val t = remember { Animatable(1f) }
    val previous = remember { booleanArrayOf(selected) }
    LaunchedEffect(selected) {
        val was = previous[0]
        previous[0] = selected
        if (selected && !was && LedeMotion.factor > 0f && !me.ash.reader.brief.ui.style.LedeMotion.still) {
            t.snapTo(0f)
            t.animateTo(1f, tween(me.ash.reader.brief.ui.LedeDuration.Emphasized, easing = LinearEasing))
        }
    }
    return this.graphicsLayer {
        val p = t.value
        if (p >= 1f) return@graphicsLayer
        val bouncy = LedeMotion.bouncy
        // Lede (owner, 19 Dec): each design moves its own way. Expressive keeps the three playful moves (the star
        // turns, Unread pops, All hops). Classic only presses in and settles, the same for every icon, with no
        // turn and no hop. E-ink does not move at all (nothing starts while LedeMotion.still).
        // Lede (owner, 21 Dec): the owner's switches (TabMarks). The press can be off; Classic's own move replaces it.
        if (!bouncy) {
            if (!TabMarks.on(TabMarks.Mark.Press) || (TabMarks.look() == "classic" && TabMarks.on(TabMarks.Mark.Own))) return@graphicsLayer
            val s = 0.86f + 0.14f * ease((p / 0.45f).coerceAtMost(1f))
            scaleX = s; scaleY = s
            return@graphicsLayer
        }
        if (!TabMarks.on(TabMarks.Mark.Own)) {
            if (!TabMarks.on(TabMarks.Mark.Press)) return@graphicsLayer
            val s = 0.86f + 0.14f * ease((p / 0.45f).coerceAtMost(1f))
            scaleX = s; scaleY = s
            return@graphicsLayer
        }
        when (move) {
            TabMove.Turn -> rotationZ = 144f * (if (bouncy) frame(p, TurnTimes, TurnValues) else ease(p)) - 144f
            TabMove.Pop -> {
                val s = if (bouncy) frame(p, PopTimes, PopValues) else 1f + 0.25f * kotlin.math.sin(Math.PI * p).toFloat()
                scaleX = s; scaleY = s
            }
            TabMove.Hop -> translationY = -8.dp.toPx() * (if (bouncy) frame(p, HopTimes, HopValues) else kotlin.math.sin(Math.PI * p).toFloat())
        }
    }
}

private fun ease(p: Float) = 1f - (1f - p) * (1f - p) * (1f - p)

private fun frame(t: Float, times: FloatArray, values: FloatArray): Float {
    val x = t.coerceIn(0f, 1f)
    for (i in 1 until times.size) {
        if (x <= times[i]) {
            val f = (x - times[i - 1]) / (times[i] - times[i - 1])
            return values[i - 1] + (values[i] - values[i - 1]) * f
        }
    }
    return values.last()
}

private val PopTimes = floatArrayOf(0f, 0.2f, 0.4f, 0.6f, 0.8f, 0.9f, 1f)
private val PopValues = floatArrayOf(1f, 1.4f, 0.9f, 1.15f, 0.95f, 1.02f, 1f)
private val TurnTimes = floatArrayOf(0f, 0.55f, 0.75f, 1f)
private val TurnValues = floatArrayOf(0f, 1.08f, 0.97f, 1f)
private val HopTimes = floatArrayOf(0f, 0.35f, 0.65f, 0.8f, 1f)
private val HopValues = floatArrayOf(0f, 1f, -0.25f, 0.1f, 0f)
