package me.ash.reader.brief.looks

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import me.ash.reader.R
import androidx.compose.ui.graphics.SolidColor

// Lede (owner, 23 Dec, opening-morph mock-up): the two seconds before the Night edition opening, on the first start
// and after an update. The app icon morphs into the Night edition's book. There is no cover and no swap: the painted
// pages (cut from the art itself) are on the icon's own three sheets from the start, bent small to fit them, and
// they unbend into the book as the sheets fan open about the spine's foot. The cream sheet becomes the upright page,
// the light blue one falls right as the lying pages, the dark blue one leans left as the back pages. The feed curves
// land on the page as its printed mark, the orange pill stretches into the ribbon, the sparkles fly out to the stars.
// Each painted piece is a bitmap mesh: every mesh point runs from its place on the icon's sheet (found with a
// thin-plate spline through the sheet's outline) to its place in the art. Drawn from the clock on the mock-up's
// 360 x 780 stage, scaled and placed so the pieces land exactly on the stage's own art.

// Lede (owner, 23 Dec): the opening does not play at one speed. The icon's arrival and the end are quick (the owner
// asked for a faster opening), but the morph itself is slowed so it can be seen properly.
private const val FAST_IN = 1.4f                     // script 0..MORPH_FROM
private const val MORPH = .75f                       // script MORPH_FROM..MORPH_TO: the sheets unbending into the book
private const val FAST_OUT = 1.2f                    // the rest
private const val MORPH_FROM = 600f
private const val MORPH_TO = 1750f
private const val REAL_A = MORPH_FROM / FAST_IN
private const val REAL_B = REAL_A + (MORPH_TO - MORPH_FROM) / MORPH
/** The script's own length (its times below are written against this). */
private const val BOOK_SCRIPT = 2000f

/** Real ms -> the script's ms. */
private fun script(t: Float): Float = when {
    t < REAL_A -> t * FAST_IN
    t < REAL_B -> MORPH_FROM + (t - REAL_A) * MORPH
    else -> MORPH_TO + (t - REAL_B) * FAST_OUT
}

/** How long the prologue runs before the Night edition opening's own clock starts. */
internal const val BOOK_MS = REAL_B + (BOOK_SCRIPT - MORPH_TO) / FAST_OUT

/** How long the prologue keeps drawing into the Night edition opening (its pieces fade as the art takes over). */
internal const val BOOK_TAIL = 1000f / FAST_OUT

/** When (prologue ms) the stage's own art fades in under the cut pieces. */
internal fun bookArtIn(t: Float): Float = scriptArtIn(script(t))
private fun scriptArtIn(t: Float): Float = eIO(seg(t, 2150f, 2750f))

private const val PI_F = PI.toFloat()
private const val RAD = PI_F / 180f
private const val ART = 240f * 1.08f                 // the art's width on the mock-up's stage
private const val AS = ART / 512f                    // art pixel -> stage, at rest
private const val AX0 = 180f - AS * 256f
private const val AY0 = 290f - AS * 256f
private const val FTX = 144f                         // the spine's foot in the art
private const val FTY = 442f
private const val DA = -23f                          // the lying pages run this way from the foot
private val DC = cos(DA * RAD)
private val DS = sin(DA * RAD)
private val RC = floatArrayOf( // the ribbon's path in the art, from its tip down to the spine
    298f, 184f, 297f, 196f, 295f, 212f, 288f, 236f, 276f, 254f, 258f, 269f, 242f, 280f, 225f, 289f, 209f, 299f,
    193f, 309f, 179f, 319f, 165f, 331f, 154f, 342f, 146f, 357f, 139f, 376f, 136f, 396f, 136f, 416f, 144f, 440f,
)
private val RW = floatArrayOf(2.5f, 2.5f, 2.5f, 6f, 8f, 10f, 11.5f, 12.5f, 12f, 12f, 12.5f, 12f, 13f, 11.5f, 8.5f, 6f, 3.5f, 2.5f) // the ribbon's half width along RC
private const val IW = 53f                           // the icon's sheet
private const val IH = 76f
private const val NL = 24                            // outline points along a long side, and a short side
private const val NS = 10
private const val GC = 20                            // the mesh
private const val GR = 24

// The painted pieces' outlines in the art (x, y pairs), traced from the pieces; each starts at the foot corner and
// runs the same way round as the icon's sheet below.
private val OUT_W = floatArrayOf(147.3f, 418.0f, 148.2f, 403.2f, 149.7f, 388.5f, 152.2f, 373.9f, 156.0f, 359.7f, 159.5f, 345.4f, 159.1f, 330.6f, 160.1f, 315.9f, 161.5f, 301.1f, 164.5f, 286.7f, 168.7f, 272.5f, 172.9f, 258.3f, 176.0f, 243.9f, 178.6f, 229.3f, 181.2f, 214.8f, 182.6f, 200.1f, 181.9f, 185.3f, 181.0f, 170.6f, 180.1f, 155.8f, 177.9f, 141.2f, 174.8f, 126.8f, 171.7f, 112.3f, 168.6f, 97.9f, 165.0f, 83.5f, 161.5f, 69.5f, 173.7f, 69.0f, 186.3f, 72.3f, 198.9f, 75.0f, 211.4f, 78.4f, 223.9f, 82.0f, 236.4f, 85.5f, 248.3f, 90.4f, 259.9f, 96.3f, 271.5f, 102.1f, 280.1f, 111.1f, 282.5f, 119.9f, 285.1f, 128.7f, 287.3f, 137.6f, 289.2f, 146.5f, 290.9f, 155.5f, 292.1f, 164.5f, 292.8f, 173.6f, 293.1f, 182.7f, 294.3f, 191.8f, 295.5f, 200.8f, 295.1f, 209.9f, 294.5f, 219.1f, 293.3f, 228.1f, 291.5f, 237.1f, 288.6f, 245.7f, 285.4f, 254.3f, 282.1f, 262.8f, 279.6f, 271.6f, 278.2f, 280.6f, 276.0f, 289.5f, 274.0f, 298.4f, 274.1f, 307.4f, 276.0f, 316.4f, 273.4f, 325.0f, 263.4f, 338.0f, 252.0f, 349.7f, 239.1f, 359.7f, 225.5f, 368.9f, 211.3f, 377.0f, 195.3f, 380.2f, 179.3f, 383.6f, 164.7f, 390.8f, 154.3f, 403.4f)
private val OUT_L = floatArrayOf(122.5f, 427.0f, 119.6f, 415.8f, 117.1f, 404.6f, 114.6f, 393.3f, 112.4f, 382.0f, 109.4f, 370.9f, 103.7f, 360.8f, 100.9f, 349.7f, 99.4f, 338.3f, 98.4f, 326.8f, 98.1f, 315.3f, 94.4f, 304.4f, 94.4f, 292.9f, 95.0f, 281.4f, 93.8f, 269.9f, 90.7f, 258.8f, 87.2f, 247.8f, 83.6f, 236.9f, 79.8f, 226.0f, 74.4f, 215.8f, 67.9f, 206.3f, 61.2f, 196.8f, 55.1f, 187.1f, 51.0f, 176.3f, 51.3f, 165.0f, 60.7f, 152.1f, 71.6f, 140.3f, 82.1f, 128.2f, 94.7f, 118.6f, 106.7f, 109.8f, 113.6f, 95.8f, 129.0f, 92.7f, 144.9f, 90.7f, 157.7f, 83.6f, 168.0f, 83.2f, 171.5f, 98.0f, 174.7f, 112.9f, 177.8f, 127.8f, 180.9f, 142.7f, 182.6f, 157.8f, 183.3f, 173.0f, 184.1f, 188.2f, 184.9f, 203.4f, 183.3f, 218.5f, 180.6f, 233.5f, 177.9f, 248.4f, 174.6f, 263.3f, 170.3f, 277.9f, 166.0f, 292.5f, 163.3f, 307.4f, 161.9f, 322.6f, 161.5f, 337.8f, 161.3f, 352.9f, 156.8f, 367.4f, 153.4f, 382.3f, 151.1f, 397.3f, 149.9f, 412.5f, 149.0f, 427.7f, 147.7f, 442.7f, 145.6f, 446.0f, 142.3f, 447.8f, 138.4f, 448.0f, 134.9f, 446.5f, 132.0f, 443.8f, 129.6f, 440.8f, 127.5f, 437.5f, 125.6f, 434.1f, 123.9f, 430.6f)
private val OUT_F = floatArrayOf(162.1f, 380.7f, 172.7f, 373.9f, 184.6f, 369.5f, 197.1f, 367.8f, 209.4f, 365.1f, 220.6f, 359.1f, 231.3f, 352.3f, 241.1f, 344.3f, 250.6f, 335.9f, 259.8f, 327.2f, 269.0f, 318.4f, 279.8f, 311.9f, 291.9f, 308.2f, 304.4f, 306.1f, 317.0f, 305.1f, 329.7f, 304.7f, 342.4f, 304.2f, 354.9f, 306.0f, 367.3f, 308.6f, 379.7f, 311.4f, 392.1f, 313.6f, 404.8f, 314.0f, 417.5f, 313.9f, 429.8f, 311.3f, 442.0f, 308.4f, 454.0f, 315.5f, 454.9f, 329.8f, 451.8f, 344.1f, 448.8f, 358.4f, 446.5f, 372.9f, 442.3f, 386.9f, 432.9f, 398.1f, 422.7f, 408.7f, 412.9f, 419.6f, 403.3f, 430.8f, 394.5f, 437.4f, 384.5f, 442.0f, 373.6f, 443.2f, 362.5f, 442.8f, 351.5f, 442.1f, 340.5f, 442.6f, 329.4f, 443.0f, 318.4f, 442.8f, 307.4f, 441.8f, 296.4f, 440.5f, 285.5f, 439.0f, 274.7f, 436.6f, 264.6f, 432.1f, 254.0f, 428.9f, 243.2f, 426.7f, 232.4f, 424.6f, 221.3f, 424.3f, 210.4f, 425.7f, 199.3f, 426.0f, 188.3f, 426.7f, 177.4f, 428.4f, 166.6f, 430.8f, 156.9f, 435.8f, 147.9f, 442.1f, 145.5f, 436.6f, 145.9f, 430.0f, 146.5f, 423.4f, 147.3f, 416.9f, 148.5f, 410.4f, 150.1f, 404.0f, 152.2f, 397.7f, 155.0f, 391.8f, 158.2f, 386.0f)

/** The icon's sheet, as outline points matching the painted outlines one for one (the foot is 0, 0; up is -y). */
private val SHEET: FloatArray = run {
    val c = floatArrayOf(0f, 0f, 0f, -IH, IW, -IH, IW, 0f)
    val n = intArrayOf(NL, NS, NL, NS)
    val out = ArrayList<Float>()
    val r = 5f
    for (e in 0 until 4) {
        val ax = c[2 * e]; val ay = c[2 * e + 1]; val bx = c[2 * ((e + 1) % 4)]; val by = c[2 * ((e + 1) % 4) + 1]
        for (i in 0 until n[e]) {
            val x = ax + (bx - ax) * i / n[e]
            val y = ay + (by - ay) * i / n[e]
            val qx = x.coerceIn(r, IW - r)
            val qy = y.coerceIn(-IH + r, -r)
            val m = hypot(x - qx, y - qy).let { if (it == 0f) 1f else it }
            out += qx + (x - qx) * r / m; out += qy + (y - qy) * r / m
        }
    }
    out.toFloatArray()
}

/** A thin-plate spline through the pairs [src] -> [dst] (x, y pairs): bends the whole plane, not only the outline. */
private class Spline(private val src: FloatArray, dst: FloatArray) {
    private val n = src.size / 2
    private val wx = DoubleArray(n + 3)
    private val wy = DoubleArray(n + 3)
    private fun u(ax: Double, ay: Double, bx: Double, by: Double): Double {
        val r = (ax - bx) * (ax - bx) + (ay - by) * (ay - by)
        return if (r < 1e-9) 0.0 else r * ln(r) * .5
    }
    init {
        val m = n + 3
        val a = Array(m) { DoubleArray(m + 2) }
        for (i in 0 until n) {
            val x = src[2 * i].toDouble(); val y = src[2 * i + 1].toDouble()
            for (k in 0 until n) a[i][k] = u(x, y, src[2 * k].toDouble(), src[2 * k + 1].toDouble()) + if (i == k) .5 else 0.0
            a[i][n] = 1.0; a[i][n + 1] = x; a[i][n + 2] = y
            a[n][i] = 1.0; a[n + 1][i] = x; a[n + 2][i] = y
            a[i][m] = dst[2 * i].toDouble(); a[i][m + 1] = dst[2 * i + 1].toDouble()
        }
        for (c in 0 until m) {
            var p = c
            for (r in c + 1 until m) if (abs(a[r][c]) > abs(a[p][c])) p = r
            val t = a[c]; a[c] = a[p]; a[p] = t
            val d = if (a[c][c] == 0.0) 1e-12 else a[c][c]
            for (r in 0 until m) {
                if (r == c) continue
                val f = a[r][c] / d
                if (f != 0.0) for (k in c until m + 2) a[r][k] -= f * a[c][k]
            }
        }
        for (i in 0 until m) { val d = if (a[i][i] == 0.0) 1e-12 else a[i][i]; wx[i] = a[i][m] / d; wy[i] = a[i][m + 1] / d }
    }
    fun at(x: Float, y: Float, out: FloatArray, o: Int) {
        var ox = wx[n] + wx[n + 1] * x + wx[n + 2] * y
        var oy = wy[n] + wy[n + 1] * x + wy[n + 2] * y
        for (i in 0 until n) {
            val k = u(x.toDouble(), y.toDouble(), src[2 * i].toDouble(), src[2 * i + 1].toDouble())
            ox += wx[i] * k; oy += wy[i] * k
        }
        out[o] = ox.toFloat(); out[o + 1] = oy.toFloat()
    }
}

/** One sheet: its painted piece cut to its outline's box, and where each mesh point sits on the icon and in the art. */
internal class Sheet(img: ImageBitmap, val turn: Float, val tilt: Float, private val outline: FloatArray) {
    private val cb = cos(-turn * RAD)
    private val sb = sin(-turn * RAD)
    /** The outline in the art, about the foot, turned upright (so the sheet only has to turn back by [turn]). */
    val rest = FloatArray(outline.size).also { for (i in 0 until outline.size / 2) local(outline[2 * i], outline[2 * i + 1], it, 2 * i) }
    private val spline = Spline(rest, SHEET)
    val bmp: Bitmap
    private val q = FloatArray((GC + 1) * (GR + 1) * 2)
    private val r = FloatArray(q.size)
    private val along = FloatArray(q.size / 2)
    private val verts = FloatArray(q.size)
    private val paint = android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG or android.graphics.Paint.ANTI_ALIAS_FLAG)

    init {
        var x0 = 512f; var x1 = 0f; var y0 = 512f; var y1 = 0f
        for (i in 0 until outline.size / 2) { x0 = min(x0, outline[2 * i]); x1 = max(x1, outline[2 * i]); y0 = min(y0, outline[2 * i + 1]); y1 = max(y1, outline[2 * i + 1]) }
        x0 = max(0f, x0 - 14f); x1 = min(512f, x1 + 14f); y0 = max(0f, y0 - 14f); y1 = min(512f, y1 + 14f)
        val src = img.asAndroidBitmap()
        val sx = src.width / 512f
        val sy = src.height / 512f
        val l = (x0 * sx).toInt(); val t = (y0 * sy).toInt()
        val w = min(src.width - l, ((x1 - x0) * sx).roundToInt()).coerceAtLeast(1)
        val h = min(src.height - t, ((y1 - y0) * sy).roundToInt()).coerceAtLeast(1)
        bmp = Bitmap.createBitmap(src, l, t, w, h)
        x0 = l / sx; y0 = t / sy; x1 = (l + w) / sx; y1 = (t + h) / sy
        for (j in 0..GR) for (i in 0..GC) {
            val k = j * (GC + 1) + i
            val ax = x0 + (x1 - x0) * i / GC
            val ay = y0 + (y1 - y0) * j / GR
            local(ax, ay, q, 2 * k)
            spline.at(q[2 * k], q[2 * k + 1], r, 2 * k)
            along[k] = (ax - FTX) * DC + (ay - FTY) * DS
        }
    }

    private fun local(ax: Float, ay: Float, out: FloatArray, o: Int) {
        val x = (ax - FTX) * AS
        val y = (ay - FTY) * AS
        out[o] = x * cb - y * sb; out[o + 1] = x * sb + y * cb
    }

    /** The outline at [shape] (0 the icon's sheet, 1 the painted outline), turned [ang] radians about the foot. */
    fun outlineAt(fx: Float, fy: Float, ang: Float, shape: Float): FloatArray {
        val ca = cos(ang); val sa = sin(ang)
        return FloatArray(rest.size).also {
            for (i in 0 until rest.size / 2) {
                val lx = mixf(SHEET[2 * i], rest[2 * i], shape)
                val ly = mixf(SHEET[2 * i + 1], rest[2 * i + 1], shape)
                it[2 * i] = fx + lx * ca - ly * sa; it[2 * i + 1] = fy + lx * sa + ly * ca
            }
        }
    }

    /** Where the art's point ([ax], [ay]) is on the bent sheet. */
    fun point(ax: Float, ay: Float, fx: Float, fy: Float, ang: Float, shape: Float): Offset {
        val a = FloatArray(4)
        local(ax, ay, a, 0); spline.at(a[0], a[1], a, 2)
        val lx = mixf(a[2], a[0], shape); val ly = mixf(a[3], a[1], shape)
        return Offset(fx + lx * cos(ang) - ly * sin(ang), fy + lx * sin(ang) + ly * cos(ang))
    }

    /** The painted piece, bent. [rip] flutters the far end of the lying pages as they land. */
    fun draw(scope: DrawScope, fx: Float, fy: Float, ang: Float, shape: Float, rip: Float) {
        val ca = cos(ang); val sa = sin(ang)
        for (k in along.indices) {
            val lx = mixf(r[2 * k], q[2 * k], shape)
            var ly = mixf(r[2 * k + 1], q[2 * k + 1], shape)
            if (rip != 0f) { val s = max(0f, along[k]) / 300f; ly += rip * s * s * 14f }
            verts[2 * k] = fx + lx * ca - ly * sa; verts[2 * k + 1] = fy + lx * sa + ly * ca
        }
        scope.drawIntoCanvas { it.nativeCanvas.drawBitmapMesh(bmp, GC, GR, verts, 0, null, 0, paint) }
    }
}

/** The art's cut pieces as bendable sheets, and the ribbon. */
internal class BookKit(page: ImageBitmap, left: ImageBitmap, flat: ImageBitmap, val ribbon: ImageBitmap) {
    val w = Sheet(page, 6.8f, -7f, OUT_W)
    val l = Sheet(left, 1.6f, 12f, OUT_L)
    val f = Sheet(flat, 69f, 5f, OUT_F)
}

@Composable
internal fun rememberBookKit(): BookKit {
    val page = ImageBitmap.imageResource(R.drawable.lede_book_page)
    val left = ImageBitmap.imageResource(R.drawable.lede_book_left)
    val flat = ImageBitmap.imageResource(R.drawable.lede_book_flat)
    val ribbon = ImageBitmap.imageResource(R.drawable.lede_book_ribbon)
    return remember(page, left, flat, ribbon) { BookKit(page, left, flat, ribbon) }
}

private val ShadeStops = arrayOf(0f to Color(0xFF06154A), .7f to Color(0x0006154A), 1f to Color(0x80FFFFFF))
private val Cream = Color(0xFFFFF4E4)

private fun shadeBrush(p: Path): Brush {
    val b = p.getBounds()
    return if (b.width < .5f || b.height < .5f) SolidColor(Color.Transparent)
    else Brush.linearGradient(*ShadeStops, start = Offset(b.left, b.bottom), end = Offset(b.right, b.top))
}

/** Draws [block] as one piece at [alpha], so its overlapping parts fade together. */
private fun DrawScope.layer(alpha: Float, block: DrawScope.() -> Unit) {
    if (alpha <= .003f) return
    if (alpha >= .999f) { block(); return }
    drawIntoCanvas { c ->
        c.saveLayer(Rect(-600f, -600f, 1200f, 1800f), Paint().apply { this.alpha = alpha.coerceIn(0f, 1f) })
        block()
        c.restore()
    }
}

private fun DrawScope.glow(c: Offset, r: Float, alpha: Float, vararg stops: Pair<Float, Color>) {
    if (alpha <= .003f || r <= .5f) return
    drawCircle(Brush.radialGradient(*stops, center = c, radius = r), r, c, alpha = alpha.coerceIn(0f, 1f))
}

/** A four-point sparkle with hollowed sides. */
private fun sparkle(x: Float, y: Float, r: Float): Path = Path().apply {
    val q = r * .15f
    moveTo(x, y - r)
    quadraticTo(x + q, y - q, x + r, y)
    quadraticTo(x + q, y + q, x, y + r)
    quadraticTo(x - q, y + q, x - r, y)
    quadraticTo(x - q, y - q, x, y - r)
    close()
}

private fun mixc(a: Color, b: Color, k: Float): Color = Color(mixf(a.red, b.red, k), mixf(a.green, b.green, k), mixf(a.blue, b.blue, k), 1f)

/** A smooth closed curve through the points (x, y pairs). */
private fun smooth(p: FloatArray): Path = Path().apply {
    val n = p.size / 2
    fun x(i: Int) = p[2 * ((i + n) % n)]
    fun y(i: Int) = p[2 * ((i + n) % n) + 1]
    moveTo(x(0), y(0))
    for (i in 0 until n) cubicTo(
        x(i) + (x(i + 1) - x(i - 1)) / 6f, y(i) + (y(i + 1) - y(i - 1)) / 6f,
        x(i + 1) - (x(i + 2) - x(i)) / 6f, y(i + 1) - (y(i + 2) - y(i)) / 6f,
        x(i + 1), y(i + 1),
    )
    close()
}

/** The pages spring a little past their shape and settle. */
private fun spring(t: Float, from: Float): Float {
    val w = seg(t, from, from + 520f)
    return .04f * sin(2f * PI_F * w) * (1f - w) * (1f - w)
}

/**
 * The prologue at [t] ms, over the Night edition stage. The stage's art rests [artW] px wide, centred on
 * ([cx], [cy]); [d] is the density, for the stars the sparkles fly out to.
 */
internal fun DrawScope.bookPrologue(kit: BookKit, t: Float, cx: Float, cy: Float, artW: Float, d: Float) {
    if (t >= BOOK_MS + BOOK_TAIL || artW <= 0f) return
    val ts = script(t)
    val u = artW / ART
    val ox = cx - 180f * u
    val oy = cy - 290f * u
    val w = size.width
    val h = size.height
    withTransform({ translate(ox, oy); scale(u, u, Offset.Zero) }) {
        bookStage(kit, ts) { i ->
            val (sx, sy, s) = STARS[i]
            floatArrayOf((sx / 360f * w + 5f * d - ox) / u, (sy / 780f * h + 5f * d - oy) / u, 5f * d * s / u)
        }
    }
}

private fun DrawScope.bookStage(kit: BookKit, t: Float, starAt: (Int) -> FloatArray) {
    val pop = eOut(seg(t, 0f, 420f))
    val g = eIO(seg(t, 520f, 960f))
    val mv = eIO(seg(t, 700f, 1700f))
    val xf = scriptArtIn(t)
    val out = eIO(seg(t, 2700f, 2980f))
    val k = .6f + .4f * pop
    val all = pop * (1f - out)
    val fx = mixf(152f, AX0 + AS * FTX, mv)
    val fy = mixf(326f, AY0 + AS * FTY, mv)
    fun tp(ax: Float, ay: Float) = Offset(fx + (ax - FTX) * AS, fy + (ay - FTY) * AS)
    // How far each sheet has turned (r) and reshaped (s), and how much of its paint shows (p).
    val rW = eIO(seg(t, 700f, 1350f)); val sW0 = eIO(seg(t, 760f, 1500f))
    val rF = eIO(seg(t, 860f, 1640f)); val sF = eIO(seg(t, 900f, 1640f))
    val rL = eIO(seg(t, 800f, 1500f)); val sL0 = eIO(seg(t, 820f, 1560f))
    val sW = sW0 + spring(t, 1440f)
    val sL = sL0 + spring(t, 1500f)
    val pW = eIO(seg(t, 900f, 1420f)); val pL = eIO(seg(t, 960f, 1480f)); val pF = eIO(seg(t, 1000f, 1500f)); val pR = eIO(seg(t, 1540f, 1840f))
    val fu = seg(t, 2060f, 2620f)
    val rip = sin(2f * PI_F * fu) * (1f - fu) * (1f - fu) * .9f
    fun ang(s: Sheet, r: Float) = (s.turn * r + s.tilt * (1f - g)) * RAD
    val aW = ang(kit.w, rW)
    val outW = kit.w.outlineAt(fx, fy, aW, sW)

    // ---- Behind everything: a blue and a warm glow that grow as the book opens.
    glow(Offset(mixf(180f, 200f, mv), mixf(290f, 285f, mv)), mixf(70f, 165f, mv), pop * (1f - xf), 0f to Color(0x805B9BFF), 1f to Color(0x005B9BFF))
    glow(Offset(mixf(180f, 215f, mv), mixf(285f, 275f, mv)), mixf(10f, 110f, mv), mv * (1f - xf), 0f to Color(0x73FFB870), 1f to Color(0x00FF9A3A))

    // One sheet: the icon's flat sheet under its painted piece; the flat one goes as the paint finishes arriving.
    fun DrawScope.sheet(s: Sheet, a: Float, shape: Float, fill: Color, p: Float, shade: Float, rip: Float, pts: FloatArray? = null, under: DrawScope.() -> Unit = {}) {
        val fo = 1f - eIO(seg(p, .7f, 1f))
        if (fo > .003f) layer(fo) {
            val path = smooth(pts ?: s.outlineAt(fx, fy, a, shape))
            drawPath(path, fill)
            drawPath(path, shadeBrush(path), alpha = shade.coerceIn(0f, 1f))
            under()
        }
        if (p > .003f) layer(p) { s.draw(this, fx, fy, a, shape, rip) }
    }

    if (all > .003f) withTransform({ translate(180f * (1f - k), 290f * (1f - k)); scale(k, k, Offset.Zero) }) {
        layer(all) {
            if (rF > 0f) drawOval(Color(0xFF020818), Offset(fx + 80f - 96f * rF, fy + 10f - 7f * rF), Size(192f * rF, 14f * rF), alpha = (.4f * rF * (1f - xf)).coerceIn(0f, 1f))
            sheet(kit.l, ang(kit.l, rL), sL, mixc(Color(0xFF2857C8), Color(0xFF3A68DE), sL0), pL, .3f, 0f)
            val lying: DrawScope.() -> Unit = { sheet(kit.f, ang(kit.f, rF), sF, mixc(Color(0xFF6F95F5), Cream, eIO(seg(sF, .15f, .75f))), pF, .25f, rip) }
            // The falling sheet starts behind the cream page and ends in front of its foot.
            if (rF <= .72f) lying()
            sheet(kit.w, aW, sW, Cream, pW, .1f * sW0, 0f, outW) {
                // The icon's two text lines ride on the page as it reshapes, until the paint brings the page's own text.
                fun lp(u: Float, v: Float): Offset {
                    val i = (v * NL).roundToInt(); val j = 2 * NL + NS - i
                    return Offset(mixf(outW[2 * i], outW[2 * j], u), mixf(outW[2 * i + 1], outW[2 * j + 1], u))
                }
                for ((u1, v) in listOf(.75f to .39f, .55f to .23f)) drawLine(Color(0xFFC9B9A0), lp(.25f, v), lp(u1, v), strokeWidth = mixf(7.6f, 11f, sW0), cap = StrokeCap.Round, alpha = 1f - pW)
            }
            if (rF > .72f) lying()

            // The AI pill stretches and bends into the ribbon: its centre line moves point by point onto the ribbon's path.
            val n = RC.size / 2
            val w0 = IW * 1.1f; val h0 = IH * .28f
            val x0 = fx - IW * .24f + w0 / 2f; val y0 = fy - IH * .87f + h0 / 2f
            val eB = eIO(seg(t, 980f, 1700f))
            val ta = -7f * (1f - g) * RAD
            val cx = FloatArray(n); val cy = FloatArray(n)
            for (j in 0 until n) {
                val px = x0 - w0 / 2f + h0 / 2f + (w0 - h0) * j / (n - 1) - fx
                val py = y0 - fy
                val e = tp(RC[2 * (n - 1 - j)], RC[2 * (n - 1 - j) + 1])
                cx[j] = mixf(fx + px * cos(ta) - py * sin(ta), e.x, eB); cy[j] = mixf(fy + px * sin(ta) + py * cos(ta), e.y, eB)
            }
            fun hw(j: Int) = mixf(h0 / 2f, RW[n - 1 - j] * AS, eB)
            val fo = 1f - eIO(seg(pR, .55f, 1f))
            if (fo > .003f) layer(fo) {
                val band = Path(); val back = ArrayList<Offset>()
                for (j in 0 until n) {
                    val a = max(0, j - 1); val b = min(n - 1, j + 1)
                    val m = hypot(cx[b] - cx[a], cy[b] - cy[a]).let { if (it == 0f) 1f else it }
                    val nx = -(cy[b] - cy[a]) / m; val ny = (cx[b] - cx[a]) / m
                    val w = hw(j)
                    if (j == 0) band.moveTo(cx[j] + nx * w, cy[j] + ny * w) else band.lineTo(cx[j] + nx * w, cy[j] + ny * w)
                    back += Offset(cx[j] - nx * w, cy[j] - ny * w)
                }
                for (j in n - 1 downTo 0) band.lineTo(back[j].x, back[j].y)
                band.close()
                val orange = Brush.horizontalGradient(listOf(Color(0xFFFFB547), Color(0xFFF2641C)), startX = cx.min() - h0 / 2f, endX = cx.max() + h0 / 2f)
                drawPath(band, orange)
                drawCircle(orange, hw(0), Offset(cx[0], cy[0]))
                drawCircle(orange, hw(n - 1), Offset(cx[n - 1], cy[n - 1]))
                val mid = Path().apply { for (j in 0 until n) { val y = cy[j] - hw(0) * .45f * (1f - eB); if (j == 0) moveTo(cx[j], y) else lineTo(cx[j], y) } }
                drawPath(mid, Color(0xFFFFE2A8), alpha = mixf(.6f, .35f, eB), style = Stroke(mixf(h0 * .2f, 1.6f, eB), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            if (pR > .003f) withTransform({ translate(fx, fy); scale(AS, AS, Offset.Zero); translate(-FTX, -FTY) }) {
                drawImage(kit.ribbon, IntOffset.Zero, IntSize(kit.ribbon.width, kit.ribbon.height), IntOffset.Zero, IntSize(512, 512), alpha = pR.coerceIn(0f, 1f), filterQuality = FilterQuality.Medium)
            }
        }
    }

    // ---- Effects on top. A soft flash as the art takes over.
    glow(Offset(205f, 285f), mixf(60f, 170f, xf), sin(PI_F * xf) * .3f, 0f to Color(0xCCFFFFFF), .35f to Color(0x66BFD8FF), 1f to Color(0x005B9BFF))

    // The signal curves hop onto the page and land on its printed feed mark, riding the page as it bends, and hand
    // over to the paint.
    run {
        val hop = eIO(seg(t, 640f, 960f))
        val b = eIO(seg(t, 880f, 1120f))
        val m = kit.w.point(195.5f, 115f, fx, fy, aW, sW0)
        fun bz(a: Float, c: Float, e: Float, v: Float) = (1f - v) * (1f - v) * a + 2f * (1f - v) * v * c + v * v * e
        val ex = mixf(bz(fx + IW + 9f, fx + IW + 16f, fx + IW * .3f, hop), m.x, b)
        val ey = mixf(bz(fy - IH * .62f, fy - IH - 22f, fy - IH * .85f, hop), m.y, b)
        val ha = mixf(45f, 69f, hop)
        val op = (pop * (1f - eIO(seg(pW, .3f, .75f)))).coerceIn(0f, 1f)
        if (op > .003f) withTransform({
            translate(ex, ey)
            rotate(mixf(0f, -42f, hop), Offset.Zero)
            val s = mixf(1.4f * k, mixf(.3f, .69f, sW0), hop)
            scale(s, s, Offset.Zero)
        }) {
            val warm = mixc(Color(0xFFFF9A3A), Color(0xFFF28A36), b)
            val outer = mixc(Color.White, Color(0xFFF28A36), max(hop * .75f, b))
            val st = Stroke(mixf(5.6f, 4.4f, hop), cap = StrokeCap.Round)
            if (hop > 0f) drawCircle(warm, 3.5f * hop, Offset.Zero, alpha = op)
            drawArc(warm, -ha, 2f * ha, false, Offset(-10.5f, -10.5f), Size(21f, 21f), alpha = op, style = st)
            drawArc(outer, -ha, 2f * ha, false, Offset(-19f, -19f), Size(38f, 38f), alpha = op, style = st)
        }
    }

    // The sparkles leave the pill and fly out to the stars' places, each with a short trail.
    for (i in STARS.indices) {
        val s = starAt(i)
        val t0 = 600f + 70f * i
        val t1 = BOOK_SCRIPT + 60f * i + 260f
        val o2 = (pop * (1f - eOut(seg(t, t1, t1 + 420f)))).coerceIn(0f, 1f)
        if (o2 <= .003f) continue
        val side = if (i % 2 == 1) 46f else -46f
        val x0 = 183f + (i % 3 - 1) * 5f
        val y0 = 270f + (i % 2) * 4f
        val fq = eIO(seg(t, t0, t1))
        val arc = sin(PI_F * fq) * side
        val x = mixf(x0, s[0], fq) + arc * .6f
        val y = mixf(y0, s[1], fq) - abs(arc) * .5f
        val r = mixf(if (i < 3) 4.2f else 1.2f, s[2], fq)
        if (fq > 0f && fq < 1f) {
            val f2 = eIO(seg(t - 38f, t0, t1))
            val a2 = sin(PI_F * f2) * side
            drawLine(Color.White, Offset(mixf(x0, s[0], f2) + a2 * .6f, mixf(y0, s[1], f2) - abs(a2) * .5f), Offset(x, y), strokeWidth = r * .5f, cap = StrokeCap.Round, alpha = o2 * .22f)
        }
        drawPath(sparkle(x, y, r), if (i % 4 == 0) Color(0xFFFFF2C2) else Color.White, alpha = o2)
    }
}
