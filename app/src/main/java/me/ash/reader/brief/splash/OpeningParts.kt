package me.ash.reader.brief.splash

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.dp
import me.ash.reader.brief.splash.OpeningMath.TAU
import me.ash.reader.brief.splash.OpeningMath.ease
import me.ash.reader.brief.splash.OpeningMath.eio
import me.ash.reader.brief.splash.OpeningMath.hump
import me.ash.reader.brief.splash.OpeningMath.mix
import me.ash.reader.brief.splash.OpeningMath.span
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

// Lede (owner, 26 Dec, his pick from the playable mock-ups, "Every part goes on"): the first second of Expressive's
// opening. The launch icon does not go away: its tile takes the ring's scalloped shape and opens from the middle, the
// orange ring sweeps round its edge, the front page's two lines grow into the L, and the three pages jump out and land
// as the three stickers. From [PARTS_WHOLE] on the opening is as it was, with the stickers already in their places.

// ---- The stickers (owner, 24 Dec) ----

internal val StickerInk = Color(0xFF0E244D)

/** One sticker: its place, its shape (0 a pill, 1 a scalloped cookie, 2 a rounded square), its two soft colours and its words. */
internal class Sticker(val spot: StickerSpot, val kind: Int, pair: Pair<Color, Color>, val big: TextLayoutResult?, val small: TextLayoutResult) {
    /** The shape round its own middle. */
    val path: Path = pagePath(kind, spot.halfW, spot.halfH, corner, 1f)

    /** The corners' radius once it is a sticker. */
    val corner: Float get() = when (kind) { 0 -> spot.halfH; 1 -> spot.halfW; else -> spot.halfW * .52f }

    /** The look's shape colours, softened so the dark words read on them in the light and the dark theme. */
    val fill: Brush = Brush.linearGradient(
        listOf(lerp(pair.first, Color.White, .66f), lerp(pair.second, Color.White, .66f)),
        Offset(-spot.halfW, -spot.halfH), Offset(spot.halfW, spot.halfH),
    )
}

/** A sticker's words, round its own middle. */
internal fun DrawScope.drawWords(s: Sticker, ink: Float) {
    if (ink <= 0f) return
    val hw = s.spot.halfW
    fun line(t: TextLayoutResult, y: Float, room: Float) {
        val fit = min(1f, room / t.size.width)
        withTransform({ scale(fit, fit, Offset(0f, y)) }) { drawText(t, topLeft = Offset(-t.size.width / 2f, y - t.size.height / 2f), alpha = ink) }
    }
    when (s.kind) {
        0 -> line(s.small, 0f, hw * 1.7f)
        1 -> { s.big?.let { line(it, -hw * .16f, hw * 1.3f) }; line(s.small, hw * .42f, hw * 1.2f) }
        else -> { s.big?.let { line(it, -hw * .2f, hw * 1.4f) }; line(s.small, hw * .46f, hw * 1.6f) }
    }
}

/** Draws in a sticker's own space: at [size] of its own size, then grown and turned as its window opens by [open]. [block] gets the scale. */
internal fun DrawScope.atSticker(s: Sticker, size: Float, open: Float, block: DrawScope.(Float) -> Unit) {
    val k = size * (1f + 2.6f * open)
    if (k <= 0f) return
    withTransform({
        translate(s.spot.cx, s.spot.cy)
        rotate(s.spot.tilt * size + 25f * open, Offset.Zero)
        scale(k, k, Offset.Zero)
    }) { block(k) }
}

// ---- The pages on their way ----

/** One of the icon's pages: its middle from the pages' own pivot and its half size (the icon's units), and how it flies: its height over the straight way (dp) and its extra turn (degrees). */
private class IconPage(val x: Float, val y: Float, val halfW: Float, val halfH: Float, val arc: Float, val spin: Float)

/** In the stickers' order: the back page becomes the date, the front one the new stories, the middle one the topics. */
private val PAGES = arrayOf(
    IconPage(20f + 19f - 45f, 33f + 26f - 54f, 19f, 26f, -30f, -14f),
    IconPage(26f + 19f - 45f, 27f + 27f - 54f, 19f, 27f, 34f, 22f),
    IconPage(22f + 19f - 45f, 31f + 26f - 54f, 19f, 26f, 30f, 24f),
)
private const val PAGE_TILT = -7f

/** How far a rounded box's edge is from its middle in the direction [a]. */
internal fun boxReach(halfW: Float, halfH: Float, corner: Float, a: Float): Float {
    val dx = abs(cos(a)); val dy = abs(sin(a))
    val r = min(corner, min(halfW, halfH))
    val side = if (dx > 1e-6f) halfW / dx else Float.MAX_VALUE
    if (side * dy <= halfH - r) return side
    val top = if (dy > 1e-6f) halfH / dy else Float.MAX_VALUE
    if (top * dx <= halfW - r) return top
    val x = halfW - r; val y = halfH - r
    val b = dx * x + dy * y
    return b + sqrt(max(0f, b * b - (x * x + y * y - r * r)))
}

/** A page's outline on its way to a sticker of [kind]: a rounded box; the cookie's nine scallops come in with [shaped]. */
internal fun pagePath(kind: Int, halfW: Float, halfH: Float, corner: Float, shaped: Float): Path = Path().apply {
    val r = min(corner, min(halfW, halfH))
    if (kind != 1) { addRoundRect(RoundRect(-halfW, -halfH, halfW, halfH, r, r)); return@apply }
    val depth = .09f * shaped
    for (i in 0..180) {
        val a = i / 180f * TAU
        val q = boxReach(halfW, halfH, r, a) * (1f + depth * cos(9f * a)) / (1f + depth)
        if (i == 0) moveTo(q, 0f) else lineTo(q * cos(a), q * sin(a))
    }
    close()
}

/** Where a page is [u] seconds in and what it looks like; from [PAGES_LAND] on it is the sticker, in its place. */
internal class PageFlight(i: Int, u: Float, icon: Offset, unit: Float, dp1: Float, sticker: Sticker) {
    /** 0 on the icon, 1 landed. */
    val way: Float = span(u, PAGES_LEAVE[i], PAGES_LAND[i])
    /** 0 a page, 1 a sticker. */
    val turned: Float = ease(span(way, .10f, .85f))
    val at: Offset
    val degrees: Float
    val path: Path
    /** A little too big as it lands. */
    val size: Float = 1f + .10f * hump(span(u, PAGES_LAND[i] - .10f, PAGES_LAND[i] + .16f))

    init {
        val page = PAGES[i]
        val from = pageAt(page, icon, unit)
        val e = 1f - (1f - way).pow(2.6f)
        at = Offset(mix(from.x, sticker.spot.cx, e), mix(from.y, sticker.spot.cy, e) + page.arc * dp1 * hump(way))
        // The pill lies on its side, so its page turns a quarter on the way: its long side stays its long side.
        val pill = sticker.kind == 0
        val w0 = (if (pill) page.halfH else page.halfW) * unit
        val h0 = (if (pill) page.halfW else page.halfH) * unit
        degrees = mix(if (pill) PAGE_TILT + 90f else PAGE_TILT, sticker.spot.tilt, ease(way)) + page.spin * hump(way)
        path = pagePath(
            sticker.kind, mix(w0, sticker.spot.halfW, turned), mix(h0, sticker.spot.halfH, turned),
            mix(7f * unit, sticker.corner, turned), ease(span(turned, .45f, 1f)),
        )
    }
}

/** The middle of [page] on the icon round [icon], a page's unit being [unit] px. */
private fun pageAt(page: IconPage, icon: Offset, unit: Float): Offset {
    val a = Math.toRadians(PAGE_TILT.toDouble())
    val c = cos(a).toFloat(); val s = sin(a).toFloat()
    return Offset(icon.x + unit * (45f + 6f - 54f + page.x * c - page.y * s), icon.y + unit * (page.x * s + page.y * c - 1.5f))
}

/** Soft shadows under the flying pages, one paint for all of them. */
internal class PageShadow {
    private val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    fun under(scope: DrawScope, path: Path, colour: Color, ink: Float, dp1: Float) = scope.drawIntoCanvas { c ->
        paint.color = colour.toArgb()
        paint.setShadowLayer(10f * dp1, 0f, 4f * dp1, IconColours.SheetShadow.copy(alpha = ink).toArgb())
        c.nativeCanvas.drawPath(path.asAndroidPath(), paint)
    }
}

/** Where the first second's picture goes, all in px. */
internal class PartsPlace(
    /** The window's middle, where the launch icon is, and half its tile's width. */
    val icon: Offset, val half: Float,
    /** The middle of the ring that ends round the L, its radius and its line. */
    val ring: Offset, val radius: Float, val line: Float,
    /** The mark's units there: the L stands a little larger than in the name. */
    val lUnit: Float,
)

/**
 * The first second, over the page: [stickers] in their own order (null: that one is left out, and its page goes with
 * the tile), [ink] the name's colour, [letter] draws the L itself once its strokes are in place.
 */
internal fun DrawScope.drawFirstSecond(
    f: FirstSecond, p: PartsPlace, colours: IconColours, stickers: List<Sticker?>, ink: Color, orange: Pair<Color, Color>, shadow: PageShadow, letter: DrawScope.() -> Unit,
) {
    val dp1 = 1.dp.toPx()
    val u = f.u
    val unit = pageUnit(p.half * 2f)
    val middle = Offset(mix(p.icon.x, p.ring.x, f.glide), mix(p.icon.y, p.ring.y, f.glide))
    val radius = mix(p.half, p.radius, f.grown)

    // The tile, opening from its middle.
    if (f.open < 1f) {
        val r = (radius + dp1 * f.round) * f.bump
        val hole = (radius + 2f * dp1) * f.open
        val shape = outlinePath(middle.x, middle.y, r, f.round, f.depth, f.turn)
        if (hole > dp1) { outlinePath(middle.x, middle.y, hole, 1f, f.depth, f.turn, to = shape); shape.fillType = PathFillType.EvenOdd }
        drawIconTile(colours, middle, r, shape, 1f, f.light)
    }

    // The orange ring, sweeping round the tile's edge from the top.
    if (f.swept > 0f) {
        val n = (OUTLINE_POINTS * f.swept).roundToInt()
        val top = OUTLINE_POINTS * 3 / 4 // the point at twelve o'clock
        val ring = Path()
        for (i in 0..n) {
            val a = (top + i) * TAU / OUTLINE_POINTS
            val q = radius * outlineAt(top + i, f.round, f.depth, f.turn)
            val x = middle.x + q * cos(a); val y = middle.y + q * sin(a)
            if (i == 0) ring.moveTo(x, y) else ring.lineTo(x, y)
        }
        if (n >= OUTLINE_POINTS) ring.close()
        drawPath(
            ring, Brush.linearGradient(listOf(orange.first, orange.second), Offset(middle.x, middle.y - radius), Offset(middle.x + radius, middle.y)),
            style = Stroke(mix(4f * dp1, p.line, f.thick), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }

    // The pages, the one at the back first.
    val flights = arrayOfNulls<PageFlight>(3)
    val pageColours = arrayOf(colours.back, IconColours.Sheet, colours.middle)
    for (i in intArrayOf(0, 2, 1)) {
        val s = stickers.getOrNull(i)
        if (s == null) { drawPageLeftBehind(i, u, p, middle, unit, pageColours[i]); continue }
        val g = PageFlight(i, u, p.icon, unit, dp1, s).also { flights[i] = it }
        if (g.way < 1f) {
            // On the icon the front page throws the icon's own small, hard shadow; in the air every page has a soft one.
            val left = ease(span(g.way, 0f, .2f))
            val placed = g.placed()
            if (i == 1 && left < 1f) drawPath(placed.moved(1.8f * unit, 2.3f * unit), IconColours.SheetShadow, alpha = .3f * (1f - left))
            shadow.under(this, placed, pageColours[i], (.22f * (1f - g.turned) + .05f) * left, dp1)
        }
        withTransform({
            translate(g.at.x, g.at.y)
            rotate(g.degrees, Offset.Zero)
            scale(g.size, g.size, Offset.Zero)
        }) {
            if (i == 2 && g.turned < 1f) for (y in floatArrayOf(1f, 8f, 15f)) roundBox(-16f * unit, y * unit, 9f * unit, 3.6f * unit, 1.8f * unit, colours.middleLines, 1f - g.turned)
            if (g.turned > 0f) drawPath(g.path, s.fill, alpha = g.turned)
            drawWords(s, stickerSaid(i, u))
        }
    }

    // The L: pale on the tile, dark on the front page while that is still there and where the tile has opened.
    if (f.open >= 1f) { letter(); return }
    drawStrokes(u, p, middle, unit, IconColours.Sheet)
    val onSheet = lerp(IconColours.SheetLines, IconColours.Edge, ease(span(u, .26f, .55f)))
    val front = flights[1]
    if (front == null) { if (leftBehind(1, u) > 0f) clipPath(sheetLeftBehind(1, u, p, middle, unit)) { drawStrokes(u, p, middle, unit, onSheet) } }
    else if (front.way < 1f) clipPath(front.placed()) { drawStrokes(u, p, middle, unit, onSheet) }
    if (f.open > 0f) clipPath(outlinePath(middle.x, middle.y, (radius + 2f * dp1) * f.open, 1f, f.depth, f.turn)) { drawStrokes(u, p, middle, unit, ink) }
}

/** The page's outline where it is now. */
private fun PageFlight.placed(): Path = Path().apply {
    addPath(path)
    transform(Matrix().apply { translate(at.x, at.y); rotateZ(degrees); scale(size, size) })
}

private fun Path.moved(dx: Float, dy: Float): Path = Path().also { it.addPath(this, Offset(dx, dy)) }

/**
 * The two lines on the front page grow into the L's two strokes: the first stands up into its stem, the second becomes
 * its foot, as the page they were written on straightens and glides to the ring's middle.
 */
private fun DrawScope.drawStrokes(u: Float, p: PartsPlace, middle: Offset, unit: Float, colour: Color) {
    val grown = eio(span(u, .28f, .74f))
    val sheet = sheetMiddle(u, p, middle, unit)
    val l = p.lUnit
    fun bar(x: Float, y: Float, w: Float, h: Float, tx: Float, ty: Float, tw: Float, th: Float) {
        val nw = mix(w * unit, tw * l, grown); val nh = mix(h * unit, th * l, grown)
        roundBox(mix(x * unit, (tx - L_MIDDLE_X) * l, grown), mix(y * unit, (ty - L_MIDDLE_Y) * l, grown), nw, nh, min(mix(2.75f * unit, 7.4f * l, grown), min(nw, nh) / 2f), colour)
    }
    withTransform({
        translate(sheet.x, sheet.y)
        rotate(PAGE_TILT * (1f - straightened(u)), Offset.Zero)
    }) {
        bar(-12f, 3f, 24f, 5.5f, 52.7f, 53.2f, 29.5f, 136.8f)
        bar(-12f, 12f, 16f, 5.5f, 52.7f, 163.6f, 94.1f, 26.4f)
    }
}

/** How far the front page has straightened, and where its middle is: from its place on the icon to the ring's middle. */
private fun straightened(u: Float): Float = ease(span(u, .12f, .50f))
private fun sheetMiddle(u: Float, p: PartsPlace, middle: Offset, unit: Float): Offset {
    val k = straightened(u)
    return Offset(mix(p.icon.x + unit * (45f + 6f - 54f), middle.x, k), mix(p.icon.y - 1.5f * unit, middle.y, k))
}

/** The middle of the L, in the mark's units. */
internal const val L_MIDDLE_X = 99.15f
internal const val L_MIDDLE_Y = 121.6f

// ---- A page with no sticker to become (no number yet, or no room on the screen) ----

/** Its ink: the back pages go early, the front one with the tile's colour. */
private fun leftBehind(i: Int, u: Float): Float = 1f - if (i == 1) ease(span(u, .62f, .92f)) else ease(span(u, .12f, .40f))

private fun sheetLeftBehind(i: Int, u: Float, p: PartsPlace, middle: Offset, unit: Float): Path = Path().apply {
    val page = PAGES[i]
    val at = sheetMiddle(u, p, middle, unit)
    addRoundRect(RoundRect((page.x - page.halfW) * unit, (page.y - page.halfH) * unit, (page.x + page.halfW) * unit, (page.y + page.halfH) * unit, 7f * unit, 7f * unit))
    transform(Matrix().apply { translate(at.x, at.y); rotateZ(PAGE_TILT * (1f - straightened(u))) })
}

private fun DrawScope.drawPageLeftBehind(i: Int, u: Float, p: PartsPlace, middle: Offset, unit: Float, colour: Color) {
    val ink = leftBehind(i, u)
    if (ink <= 0f) return
    val path = sheetLeftBehind(i, u, p, middle, unit)
    if (i == 1) drawPath(path.moved(1.8f * unit, 2.3f * unit), IconColours.SheetShadow, alpha = .3f * ink)
    drawPath(path, colour, alpha = ink)
}
