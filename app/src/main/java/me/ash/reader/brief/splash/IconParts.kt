package me.ash.reader.brief.splash

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import me.ash.reader.brief.splash.OpeningMath.TAU
import me.ash.reader.brief.splash.OpeningMath.mix
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

// Lede (owner, 26 Dec: "in the opening in eink by style the icon that comes on screen becomes a part of the opening but in
// classic and expressive it disappears"): the launch page's icon taken apart, for the two openings that now grow out of
// it. The numbers are the icon's own (res/drawable/lede_splash_icon_*.xml, 108 units, the tile being the middle 72):
// at its start a part stands exactly where and as the launch page shows it.

/** The icon's colours: the blue tile of the light looks, the violet one of the dark looks (as the launcher's icon). */
internal class IconColours private constructor(
    val tileFrom: Color,
    val tileTo: Color,
    /** The soft light at the tile's top left; the violet tile has none. */
    val glow: Color?,
    val sheen: Float,
    /** The page at the very back, the one before it, and that one's three short lines. */
    val back: Color,
    val middle: Color,
    val middleLines: Color,
) {
    companion object {
        private val Day = IconColours(Color(0xFF2B62EE), Color(0xFF0B2577), Color(0xFF7FA6FF), .10f, Color(0xFF6F95F5), Color(0xFFC3D3FF), Color(0xFF6F8FE6))
        private val Night = IconColours(Color(0xFF4A2A9A), Color(0xFF170B40), null, .06f, Color(0xFF7A5BE0), Color(0xFFB9A6F5), Color(0xFF6E52D6))

        fun of(dark: Boolean): IconColours = if (dark) Night else Day

        /** The front page, its two lines and the shadow it throws; the same on both tiles. */
        val Sheet = Color(0xFFFFF4E4)
        val SheetLines = Color(0xFFC9B9A0)
        val SheetShadow = Color(0xFF06154A)
        /** The outline the pages get where there is no tile behind them. */
        val Edge = Color(0xFF0E244D)
    }
}

// ---- The tile and what its edge becomes ----

/** An outline is drawn through this many points, from three o'clock on, clockwise. */
internal const val OUTLINE_POINTS = 240

/** The tile's rounded square: how far its edge is from its middle at each of the points, 1 being half its width. */
private val tileEdge: FloatArray by lazy {
    val sides = arrayOf(
        floatArrayOf(54f, 18f, 80f, 18f, 90f, 28f, 90f, 54f), floatArrayOf(90f, 54f, 90f, 80f, 80f, 90f, 54f, 90f),
        floatArrayOf(54f, 90f, 28f, 90f, 18f, 80f, 18f, 54f), floatArrayOf(18f, 54f, 18f, 28f, 28f, 18f, 54f, 18f),
    )
    val found = ArrayList<Pair<Float, Float>>(240)
    for (s in sides) for (i in 0 until 60) {
        val t = i / 60f
        val m = 1f - t
        val x = m * m * m * s[0] + 3 * m * m * t * s[2] + 3 * m * t * t * s[4] + t * t * t * s[6] - 54f
        val y = m * m * m * s[1] + 3 * m * m * t * s[3] + 3 * m * t * t * s[5] + t * t * t * s[7] - 54f
        found += atan2(y, x) to hypot(x, y) / 36f
    }
    found.sortBy { it.first }
    FloatArray(OUTLINE_POINTS) { i ->
        var a = i * TAU / OUTLINE_POINTS
        if (a > PI.toFloat()) a -= TAU
        val after = found.indexOfFirst { it.first >= a }
        if (after <= 0) found[if (after < 0) found.lastIndex else 0].second
        else {
            val (a0, r0) = found[after - 1]
            val (a1, r1) = found[after]
            mix(r0, r1, (a - a0) / (a1 - a0))
        }
    }
}

/**
 * How far the outline is from its middle at point [i], 1 being its half width: the launch icon's tile with [round] 0,
 * a ring of nine soft scallops [depth] deep and turned by [turn] with 1 (a plain circle with no depth).
 */
internal fun outlineAt(i: Int, round: Float, depth: Float = 0f, turn: Float = 0f): Float {
    val a = i * TAU / OUTLINE_POINTS
    val ring = (1f + depth * cos(9f * (a + turn))) / (1f + depth)
    return mix(tileEdge[Math.floorMod(i, OUTLINE_POINTS)], ring, round)
}

/** [outlineAt] as a closed path [r] to its edge round ([cx], [cy]), added to [to]. */
internal fun outlinePath(cx: Float, cy: Float, r: Float, round: Float, depth: Float = 0f, turn: Float = 0f, to: Path = Path()): Path {
    for (i in 0 until OUTLINE_POINTS) {
        val a = i * TAU / OUTLINE_POINTS
        val q = r * outlineAt(i, round, depth, turn)
        val x = cx + q * cos(a); val y = cy + q * sin(a)
        if (i == 0) to.moveTo(x, y) else to.lineTo(x, y)
    }
    to.close()
    return to
}

/**
 * The tile in [outline], whose half width is [r] round [middle]: its colour at [ink], and on it the launch icon's own
 * light at [light] (which goes first: it belongs to the tile's old shape).
 */
internal fun DrawScope.drawIconTile(colours: IconColours, middle: Offset, r: Float, outline: Path, ink: Float, light: Float) {
    if (ink <= 0f) return
    val reach = Offset(r * 1.5f, r * 1.5f) // the icon's colours run over its whole 108 units, of which the tile is the middle 72
    drawPath(outline, Brush.linearGradient(listOf(colours.tileFrom, colours.tileTo), middle - reach, middle + reach), alpha = ink)
    if (light > 0f) clipPath(outline) {
        withTransform({
            translate(middle.x, middle.y)
            scale(r / 36f, r / 36f, Offset.Zero)
            translate(-54f, -54f)
        }) { drawTileLight(colours, light * ink) }
    }
}

/** The light on the tile, in the icon's 108 units. */
internal fun DrawScope.drawTileLight(colours: IconColours, ink: Float = 1f) {
    colours.glow?.let { glow ->
        drawRect(Brush.radialGradient(listOf(glow.copy(alpha = .349f), glow.copy(alpha = 0f)), center = Offset(34.56f, 30.24f), radius = 64.8f), topLeft = Offset.Zero, size = Size(108f, 108f), alpha = ink)
    }
    drawPath(Path().apply { moveTo(0f, 0f); lineTo(80f, 0f); lineTo(40f, 60f); lineTo(0f, 60f); close() }, Color.White, alpha = colours.sheen * ink)
}

// ---- The pages ----

/** The pages turn and fan about this point. */
private val PagesPivot = Offset(45f, 54f)

/** The space the pages are drawn in: the icon's 108 units, a little smaller and to the right. */
internal inline fun DrawScope.inIconPages(crossinline block: DrawScope.() -> Unit) = withTransform({
    scale(0.8f, 0.8f, Offset(54f, 54f))
    translate(6f, -1.5f)
}) { block() }

/** Pixels to one unit of the pages with the icon [side] px wide. */
internal fun pageUnit(side: Float): Float = side / 72f * .8f

/** Where the point ([x], [y]) of the pages' space lands with the icon [side] px wide round [middle]. */
internal fun iconPoint(middle: Offset, side: Float, x: Float, y: Float): Offset =
    pageUnit(side).let { k -> Offset(middle.x + k * (x + 6f - 54f), middle.y + k * (y - 1.5f - 54f)) }

/**
 * The three pages, in their own space ([inIconPages]). The two at the back start hidden behind the front one (all at
 * -7 degrees) and fan out to 12 and 4 with [fan]. [edge] outlines them for a page of the app without the tile behind.
 * [onFront] draws on the front page, in its own turn.
 */
internal fun DrawScope.drawIconSheets(colours: IconColours, fan: Float, edge: Float = 0f, ink: Float = 1f, onFront: DrawScope.() -> Unit = {}) {
    fun sheet(x: Float, y: Float, w: Float, h: Float, colour: Color) {
        roundBox(x, y, w, h, 7f, colour, ink)
        if (edge > 0f) drawRoundRect(IconColours.Edge, Offset(x, y), Size(w, h), CornerRadius(7f, 7f), Stroke(1.3f), alpha = edge * ink)
    }
    rotate(mix(-7f, 12f, fan), PagesPivot) { sheet(20f, 33f, 38f, 52f, colours.back) }
    rotate(mix(-7f, 4f, fan), PagesPivot) {
        sheet(22f, 31f, 38f, 52f, colours.middle)
        for (y in floatArrayOf(58f, 65f, 72f)) roundBox(25f, y, 9f, 3.6f, 1.8f, colours.middleLines, ink)
    }
    rotate(-7f, PagesPivot) {
        roundBox(27.5f, 29.5f, 38f, 54f, 7f, IconColours.SheetShadow, 0.3f * (1f - edge) * ink)
        sheet(26f, 27f, 38f, 54f, IconColours.Sheet)
        roundBox(33f, 57f, 24f, 5.5f, 2.75f, IconColours.SheetLines, ink)
        roundBox(33f, 66f, 16f, 5.5f, 2.75f, IconColours.SheetLines, ink)
        onFront()
    }
}

/** The pages alone, as they lie on the launch icon when that is [side] px wide round [middle]. */
internal fun DrawScope.drawIconPages(colours: IconColours, middle: Offset, side: Float, fan: Float, edge: Float, ink: Float) {
    if (side <= .5f || ink <= 0f) return
    withTransform({
        translate(middle.x, middle.y)
        scale(side / 72f, side / 72f, Offset.Zero)
        translate(-54f, -54f)
    }) { inIconPages { drawIconSheets(colours, fan, edge, ink) } }
}

internal fun DrawScope.roundBox(x: Float, y: Float, w: Float, h: Float, r: Float, colour: Color, ink: Float = 1f) =
    drawRoundRect(colour, topLeft = Offset(x, y), size = Size(w, h), cornerRadius = CornerRadius(r, r), alpha = ink)
