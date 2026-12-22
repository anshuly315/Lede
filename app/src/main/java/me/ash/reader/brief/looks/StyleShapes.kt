package me.ash.reader.brief.looks

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.pow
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

/**
 * Expressive's shape: the gradient outline in its form and turn, and two small shapes orbiting it. [sx] and the
 * colours can be pushed along by [extra] (0..1 adds a whole loop of forms, the ending's loop).
 */
internal fun DrawScope.drawExpressiveShape(c: Offset, r: Float, t: Float, colours: Pair<Color, Color>? = null, alpha: Float = 1f, extra: Float = 0f, orbit: Boolean = true, shadow: Boolean = true) {
    if (alpha <= 0f || r <= 0f) return
    var (phi, sx) = formAt(t)
    phi += extra * TAU
    sx = (sx + 3f * extra) % 3f
    val (c0, c1) = colours ?: formColours(sx)
    val path = expressivePath(c, r, sx, phi)
    // Lede (owner, 22 Dec, as the mock-up): a soft shadow under the shape and a sheen on it, so it reads soft and round.
    if (shadow) for (i in 1..4) translate(0f, r * (.05f + .045f * i)) {
        drawPath(path, Color(0xFF5B50C8), alpha = alpha * .055f)
    }
    drawPath(path, Brush.linearGradient(listOf(c0, c1), start = Offset(c.x - r, c.y - r), end = Offset(c.x + r, c.y + r)), alpha = alpha)
    drawPath(path, Brush.radialGradient(0f to Color.White.copy(alpha = .42f), .6f to Color.White.copy(alpha = 0f), center = Offset(c.x - r * .42f, c.y - r * .56f), radius = r * 2.2f), alpha = alpha)
    if (orbit) {
        val o = -t / 2600f
        val s1 = Offset(c.x + r * 1.36f * cos(o), c.y + r * 1.36f * sin(o))
        val s2 = Offset(c.x + r * 1.28f * cos(o + 2.6f), c.y + r * 1.28f * sin(o + 2.6f))
        drawPath(radialPath(s1, 60) { a -> r * .21f * (1f + .18f * cos(5f * (a + phi * 2f))) }, Color(0xFFFFB067), alpha = alpha)
        drawPath(radialPath(s2, 60) { a -> r * .15f * (1f + .22f * cos(4f * (a - phi * 2f))) }, Color(0xFFB79CFF), alpha = alpha)
    }
}

/** A page with soft corners as a radius per angle (a superellipse, half sizes [hw] and [hh]). */
private fun pageRadius(a: Float, hw: Float, hh: Float): Float {
    val ca = abs(cos(a)) / hw; val sa = abs(sin(a)) / hh
    return (ca.pow(8) + sa.pow(8)).pow(-1f / 8f)
}

/**
 * Pick your style's one shape behind the cards, at [which] (0 E-ink, 1 Expressive, 2 Classic, fractions between),
 * as the approved mock-up draws it (owner, 22 Dec): E-ink a newspaper page with its rules and three columns of set
 * lines inside an ink outline; Expressive the turning cookie in its colours with two small shapes going round it;
 * Classic a pale disc that breathes, a dashed ring turning one way and a broken white ring the other, slow rings
 * going out, an orange point on the dashed ring, a short orange rule over the card and a hairline under it. One
 * outline, blended, so it morphs as you swipe. [r] is the mock-up's 150; [cardHalf] half the card's height.
 */
internal fun DrawScope.drawPickerShape(c: Offset, r: Float, which: Float, t: Float, dark: Boolean, cardHalf: Float = 0f) {
    val we = (1f - abs(which - 0f)).coerceIn(0f, 1f)
    val wx = (1f - abs(which - 1f)).coerceIn(0f, 1f)
    val wc = (1f - abs(which - 2f)).coerceIn(0f, 1f)
    val u = r / 150f
    val phi = t / 1400f
    val breathe = 1f + .025f * sin(t / 1100f)
    fun ease(k: Float) = k * k * (3f - 2f * k)
    val ew0 = ease(we); val xw0 = ease(wx); val cw0 = ease(wc)
    val sum = (ew0 + xw0 + cw0).coerceAtLeast(.001f)
    val ew = ew0 / sum; val xw = xw0 / sum; val cw = cw0 / sum
    val path = radialPath(c, 200) { a ->
        // Lede (owner, 23 Dec): a smooth morph: the scallops turn at one steady speed (their turn used to be tied to the
        // swipe, which spun them wildly in between) and only their depth comes and goes; the weights ease.
        ew * pageRadius(a, 140f * u, 168f * u) + xw * 152f * u * (1f + .075f * xw * cos(9f * (a - phi))) + cw * 150f * u * mixf(1f, breathe, cw)
    }
    val paper = if (dark) Color(0xFF1C1A17) else Color(0xFFE9E2D4)
    val pale = if (dark) Color(0xFF1A2C55) else Color(0xFFDDE5F7)
    val xa = if (dark) .55f else .8f
    val x0 = Color(0xFF8FA2FF).copy(alpha = xa); val x1 = Color(0xFFFF9FC0).copy(alpha = xa)
    fun at(e: Color, x: Color, cl: Color) = if (which <= 1f) lerp(e, x, which.coerceIn(0f, 1f)) else lerp(x, cl, (which - 1f).coerceIn(0f, 1f))
    drawPath(path, Brush.linearGradient(listOf(at(paper, x0, pale), at(paper, x1, pale)), start = Offset(c.x - r, c.y - r), end = Offset(c.x + r, c.y + r)))
    // (owner, 23 Dec: the two small shapes that went round the Expressive one are gone.)
    // E-ink (owner, 23 Dec): the mock-up's page and three columns, with the first build's thin faint lines and a fine outline.
    if (we > .01f) {
        val ink = if (dark) WarmWhite else Ink
        clipPath(path) {
            fun rule(y: Float, h: Float) = drawRect(ink.copy(alpha = we), Offset(c.x - 140f * u, c.y + y * u), Size(280f * u, (h * u).coerceAtLeast(1f)))
            rule(-154f, .8f); rule(-130f, 2f); rule(-124f, 1f)
            for (col in 0..2) {
                val x0c = c.x + (-140f + col * 96f) * u
                var row = 0
                while (row < 22) {
                    val y = -102f + row * 12f
                    if (y > 156f) break
                    drawRect(ink.copy(alpha = .3f * we), Offset(x0c, c.y + (y - .75f) * u), Size((if (row % 5 == 4) 50f else 86f) * u, 1.5f * u))
                    row++
                }
                if (col > 0) drawRect(ink.copy(alpha = we), Offset(x0c - 6f * u, c.y - 108f * u), Size((.8f * u).coerceAtLeast(1f), 270f * u))
            }
        }
        drawPath(path, ink.copy(alpha = .7f * we), style = Stroke(1.1f * u))
    }
    // Classic: the rings, the point and the two rules.
    if (wc > .01f) {
        val line = if (dark) Color.White else Navy
        val rd = 150f * u * mixf(1f, breathe, cw)
        rotate(t / 160f, c) {
            drawCircle(line.copy(alpha = .35f * wc), rd + 9f * u, c, style = Stroke(1.5f * u, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f * u, 9f * u))))
        }
        rotate(-t / 110f, c) {
            drawCircle(Color.White.copy(alpha = (if (dark) .22f else .8f) * wc), rd - 18f * u, c, style = Stroke(2f * u, pathEffect = PathEffect.dashPathEffect(floatArrayOf(60f * u, 34f * u))))
        }
        for (i in 0..2) {
            val pp = (t / 6500f + i / 3f) % 1f
            drawCircle(line.copy(alpha = minOf(1f, pp * 4f) * (1f - pp) * .22f * wc), rd + (4f + pp * 70f) * u, c, style = Stroke(1f * u))
        }
        val th = t / 4200f
        drawCircle(Orange.copy(alpha = wc), 5f * u, Offset(c.x + (rd + 9f * u) * cos(th), c.y + (rd + 9f * u) * sin(th)))
        if (cardHalf > 0f) {
            drawRoundRect(Orange.copy(alpha = wc), Offset(c.x - 20f * u * wc, c.y - cardHalf - 10f * u), Size(40f * u * wc, 3f * u), CornerRadius(2f * u))
            drawRect((if (dark) Color(0x33FFFFFF) else Color(0xFFC9D3E6)).copy(alpha = (if (dark) .2f else 1f) * wc), Offset(24f * u, c.y + cardHalf + 6f * u), Size(size.width - 48f * u, 1f * u))
        }
    }
}

/** A feathered-edge art square's bounds when it is drawn centred at [c] and [size] wide. */
internal fun artBounds(c: Offset, size: Float) = Rect(c.x - size / 2f, c.y - size / 2f, c.x + size / 2f, c.y + size / 2f)
