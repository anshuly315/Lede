package me.ash.reader.brief.motion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import me.ash.reader.brief.ui.style.LedeMotion

/**
 * Lede (8 Dec motion batch): AI text that shines in, after RQShineLabel by gk (MIT): every letter
 * fades in after its own random wait, so a summary that has just arrived lights up all over
 * instead of appearing at once. While the AI is still writing, each new piece shines in the same
 * way as it arrives. A summary opened later (already written) shines in once as a whole.
 *
 * Use: `val shine = rememberShine()`, then for each block of text in reading order
 * `shine.apply(annotated, ink)`; [ShineState.begin] at the start of each pass.
 */
class ShineState internal constructor() {
    /** When each letter (counted across all blocks, in reading order) first appeared. */
    private val born = ArrayList<Long>()
    internal var now by mutableLongStateOf(0L)
    private var offset = 0
    internal val lastBorn: Long get() = if (born.isEmpty()) 0L else born.last()

    fun begin() { offset = 0 }

    fun apply(text: AnnotatedString, ink: Color): AnnotatedString {
        val factor = LedeMotion.factor
        val start = offset
        offset += text.length
        if (factor == 0f || ink == Color.Unspecified) return text
        val t = System.nanoTime() / 1_000_000L
        while (born.size < offset) born.add(t)
        val wait = MAX_WAIT * factor
        val fade = FADE * factor
        val clock = if (now == 0L) t else now
        var builder: AnnotatedString.Builder? = null
        var runStart = -1
        var runLevel = -1
        fun flush(end: Int) {
            if (runStart >= 0 && runLevel < LEVELS) {
                val b = builder ?: AnnotatedString.Builder(text).also { builder = it }
                b.addStyle(SpanStyle(color = ink.copy(alpha = ink.alpha * runLevel / LEVELS.toFloat())), runStart, end)
            }
        }
        for (i in text.indices) {
            val g = start + i
            val since = clock - born[g] - rnd(g) * wait
            val a = (since / fade).coerceIn(0f, 1f)
            val level = (a * LEVELS).toInt().coerceIn(0, LEVELS)
            if (level != runLevel) { flush(i); runStart = i; runLevel = level }
        }
        flush(text.length)
        return builder?.toAnnotatedString() ?: text
    }

    internal fun busy(t: Long): Boolean = born.isNotEmpty() && t - lastBorn < (MAX_WAIT + FADE) * LedeMotion.factor + 50

    private fun rnd(i: Int): Float {
        var x = i * 374761393 + 668265263
        x = (x xor (x ushr 13)) * 1274126177
        return ((x xor (x ushr 16)) and 0xFFFF) / 65535f
    }

    private companion object {
        const val MAX_WAIT = 900f
        const val FADE = 380f
        const val LEVELS = 8
    }
}

/** A [ShineState] that redraws while letters are still fading in. */
@Composable
fun rememberShine(): ShineState {
    val state = remember { ShineState() }
    LaunchedEffect(state) {
        while (true) {
            val t = withFrameNanos { it / 1_000_000L }
            if (state.busy(System.nanoTime() / 1_000_000L)) state.now = t
            else kotlinx.coroutines.delay(120)
        }
    }
    return state
}
