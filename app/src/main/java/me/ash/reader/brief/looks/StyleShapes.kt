package me.ash.reader.brief.looks

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sin

// Lede (startup v2): the shapes behind the startup's pages, drawn from one radial outline so one form can turn into
// another without a swap (the mock-up's blob(): r(θ) = R·(1 + a·cos(n·(θ − φ)))).

/** Expressive's three forms: cookie (9 lobes), sun (8), clover (4): lobes and depth. */
private val FORMS = arrayOf(9 to .075f, 8 to .11f, 4 to .2f)

/** Each form's two colours (top-left to bottom-right). */
internal val FORM_COLOURS = arrayOf(
    Color(0xFF5B7CFA) to Color(0xFFA68CFF),
    Color(0xFFFF9A5C) to Color(0xFFFF6FA0),
    Color(0xFF22B39A) to Color(0xFF5B9BFF),
)

/** One full turn of the Expressive shape, ms. */
internal const val TURN_MS = 6000f

private const val TAU = (2 * PI).toFloat()

/**
 * Where the Expressive shape is at [t] ms: its turn (radians) and its form (0 cookie → 1 sun → 2 clover → back to
 * 0), changing form three times a turn with an ease in and out between (continuous, no snap).
 */
internal fun formAt(t: Float): Pair<Float, Float> {
    val phi = t / TURN_MS * TAU
    val u = t / TURN_MS * 3f
    val ui = floor(u)
    val sx = (ui + eIO(u - ui)) % 3f
    return phi to sx
}

/** The weight of each form at form position [sx] (0..3, wrapping). */
private fun formWeights(sx: Float): FloatArray = FloatArray(3) { i ->
    val d = abs(sx - i)
    (1f - min(d, 3f - d)).coerceAtLeast(0f)
}

/** The Expressive outline at form position [sx], turned by [phi], radius [r] around [c]. */
internal fun expressivePath(c: Offset, r: Float, sx: Float, phi: Float, steps: Int = 160): Path {
    val w = formWeights(sx)
    return radialPath(c, steps) { a ->
        var k = 0f
        for (i in 0..2) if (w[i] > 0f) k += w[i] * (1f + FORMS[i].second * cos(FORMS[i].first * (a - phi)))
        r * k
    }
}

/** The colours at form position [sx] (the same blend as the outline). */
internal fun formColours(sx: Float): Pair<Color, Color> {
    val i0 = floor(sx).toInt() % 3
    val i1 = (i0 + 1) % 3
    val f = sx - floor(sx)
    return lerp(FORM_COLOURS[i0].first, FORM_COLOURS[i1].first, f) to lerp(FORM_COLOURS[i0].second, FORM_COLOURS[i1].second, f)
}

/** A closed outline from a radius per angle. */
internal inline fun radialPath(c: Offset, steps: Int, r: (Float) -> Float): Path = Path().apply {
    for (i in 0..steps) {
        val a = i / steps.toFloat() * TAU
        val rr = r(a)
        val x = c.x + rr * cos(a)
        val y = c.y + rr * sin(a)
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

/** A rectangle's radius at angle [a] (half sizes [hw], [hh]): lets a page and a circle share one outline. */
private fun rectRadius(a: Float, hw: Float, hh: Float): Float {
    val cx = abs(cos(a)); val sy = abs(sin(a))
    return min(if (cx < 1e-4f) Float.MAX_VALUE else hw / cx, if (sy < 1e-4f) Float.MAX_VALUE else hh / sy)
}

/**
 * Expressive's shape: the gradient outline in its form and turn, and two small shapes orbiting it. [sx] and the
 * colours can be pushed along by [extra] (0..1 adds a whole loop of forms, the ending's loop).
 */
internal fun DrawScope.drawExpressiveShape(c: Offset, r: Float, t: Float, colours: Pair<Color, Color>? = null, alpha: Float = 1f, extra: Float = 0f, orbit: Boolean = true) {
    if (alpha <= 0f || r <= 0f) return
    var (phi, sx) = formAt(t)
    phi += extra * TAU
    sx = (sx + 3f * extra) % 3f
    val (c0, c1) = colours ?: formColours(sx)
    val path = expressivePath(c, r, sx, phi)
    drawPath(path, Brush.linearGradient(listOf(c0, c1), start = Offset(c.x - r, c.y - r), end = Offset(c.x + r, c.y + r)), alpha = alpha)
    if (orbit) {
        val o = -t / 2600f
        val s1 = Offset(c.x + r * 1.36f * cos(o), c.y + r * 1.36f * sin(o))
        val s2 = Offset(c.x + r * 1.28f * cos(o + 2.6f), c.y + r * 1.28f * sin(o + 2.6f))
        drawPath(radialPath(s1, 60) { a -> r * .21f * (1f + .18f * cos(5f * (a + phi * 2f))) }, Color(0xFFFFB067), alpha = alpha)
        drawPath(radialPath(s2, 60) { a -> r * .15f * (1f + .22f * cos(4f * (a - phi * 2f))) }, Color(0xFFB79CFF), alpha = alpha)
    }
}

/**
 * Pick your style's one shape behind the cards, at [which] (0 E-ink, 1 Expressive, 2 Classic, fractions between):
 * E-ink a still ruled newspaper page, Expressive the slowly turning cookie in its colours, Classic a calm pale
 * circle breathing slowly with faint thin rings. One outline, blended, so it morphs as you swipe.
 */
internal fun DrawScope.drawPickerShape(c: Offset, r: Float, which: Float, t: Float, dark: Boolean) {
    val we = (1f - abs(which - 0f)).coerceIn(0f, 1f)
    val wx = (1f - abs(which - 1f)).coerceIn(0f, 1f)
    val wc = (1f - abs(which - 2f)).coerceIn(0f, 1f)
    val (phi, _) = formAt(t)
    val breathe = 1f + .025f * sin(t / 4200f * TAU)
    val hw = r * .78f; val hh = r * 1.02f
    val path = radialPath(c, 200) { a ->
        we * rectRadius(a, hw, hh) + wx * r * (1f + .075f * cos(9f * (a - phi))) + wc * r * breathe
    }
    val paper = if (dark) Color(0xFF1C1A17) else Color(0xFFF1EADC)
    val (x0, x1) = FORM_COLOURS[0]
    val pale = if (dark) Color(0xFF1A2C55) else Color(0xFFDDE6F6)
    val top = lerp(lerp(paper, x0.copy(alpha = if (dark) .55f else .38f), wx / (we + wx).coerceAtLeast(1e-3f)), pale, wc)
    val bottom = lerp(lerp(paper, x1.copy(alpha = if (dark) .55f else .38f), wx / (we + wx).coerceAtLeast(1e-3f)), pale, wc)
    drawPath(path, Brush.linearGradient(listOf(top, bottom), start = Offset(c.x - r, c.y - r), end = Offset(c.x + r, c.y + r)))
    // E-ink: the page's rules and columns.
    if (we > .01f) clipPath(path) {
        val ink = (if (dark) WarmWhite else Ink).copy(alpha = .22f * we)
        val l = c.x - hw; val tp = c.y - hh
        drawRect(ink, Offset(l + hw * .1f, tp + hh * .12f), androidx.compose.ui.geometry.Size(hw * 1.8f, 4f))
        drawRect(ink, Offset(l + hw * .1f, tp + hh * .12f + 9f), androidx.compose.ui.geometry.Size(hw * 1.8f, 1.5f))
        var y = tp + hh * .3f
        while (y < c.y + hh * .9f) {
            drawRect(ink, Offset(l + hw * .1f, y), androidx.compose.ui.geometry.Size(hw * .82f, 1.5f))
            drawRect(ink, Offset(c.x + hw * .08f, y), androidx.compose.ui.geometry.Size(hw * .82f, 1.5f))
            y += hh * .075f
        }
        drawRect(ink, Offset(c.x - .75f, tp + hh * .3f), androidx.compose.ui.geometry.Size(1.5f, hh * 1.55f))
    }
    // Classic: faint thin rings around the circle.
    if (wc > .01f) for (i in 1..3) {
        drawCircle((if (dark) Color.White else Navy).copy(alpha = .07f * wc / i), radius = r * breathe * (1f + .16f * i), center = c, style = Stroke(1.2f * density))
    }
}

/** A feathered-edge art square's bounds when it is drawn centred at [c] and [size] wide. */
internal fun artBounds(c: Offset, size: Float) = Rect(c.x - size / 2f, c.y - size / 2f, c.x + size / 2f, c.y + size / 2f)
