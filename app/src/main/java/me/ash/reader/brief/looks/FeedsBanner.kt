package me.ash.reader.brief.looks

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import me.ash.reader.brief.accounts.ChooserBanner
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.graphics.Matrix

// Lede (startup v2, owner 14 Dec; redrawn 23 Dec to the approved mock-up, which the owner asked to have back):
// "Where do your feeds live?" drawn per style on the first start. The chooser and its choices are today's; only its
// banner changes. All are drawn on the mock-up's 360 x 196 grid, stretched to the banner.
// - Classic: navy down to a straight orange rule with a thin navy rule under it; rings round the top right corner,
//   where an orange sun sits by day and a pale haloed moon with stars by night.
// - Expressive: a blue sky over a wave (white band, orange line) with clouds and a faint cookie sun; at night a deep
//   indigo sky with stars and a crescent moon.
// - E-ink: an ink banner with a slanted edge and an orange line.

internal fun feedsBanner(style: StartStyle, dark: Boolean): ChooserBanner = when (style) {
    StartStyle.Expressive -> ChooserBanner(title = Color.White) { drawExpressiveBanner(dark) }
    StartStyle.Classic -> ChooserBanner(title = Color.White) { drawClassicBanner(dark) }
    StartStyle.Eink -> ChooserBanner(title = if (dark) Ink else Paper) { drawEinkBanner(dark) }
}

private const val GRID_W = 360f
private const val GRID_H = 196f

/** A path given on the 360 x 196 grid, stretched to this banner. */
private fun DrawScope.grid(d: String): Path = PathParser().parsePathString(d).toPath().apply {
    transform(Matrix().apply { scale(size.width / GRID_W, size.height / GRID_H) })
}

private fun DrawScope.above(edge: Path): Path = Path().apply { addPath(edge); lineTo(size.width, 0f); lineTo(0f, 0f); close() }

/** Stars at fixed places (grid x, y, radius). */
private fun DrawScope.stars(alpha: Float) {
    val u = size.width / GRID_W; val v = size.height / GRID_H
    listOf(Triple(40f, 30f, 1.4f), Triple(96f, 58f, 1f), Triple(150f, 22f, 1.6f), Triple(204f, 70f, 1f), Triple(238f, 34f, 1.3f), Triple(286f, 96f, 1.1f)).forEachIndexed { i, (x, y, r) ->
        drawCircle(Color.White.copy(alpha = alpha * (.55f + (i % 3) * .2f)), r * u, Offset(x * u, y * v))
    }
}

private val CLOUD = "M10 40 a18 18 0 0 1 14-24 a24 24 0 0 1 44-6 a18 18 0 0 1 26 14 a14 14 0 0 1-4 26 H14 a12 12 0 0 1-4-10z"

private fun DrawScope.cloud(x: Float, y: Float, s: Float, colour: Color) {
    val u = size.width / GRID_W; val v = size.height / GRID_H
    val p = PathParser().parsePathString(CLOUD).toPath()
    withTransform({ translate(x * u, y * v); scale(s * u, s * u, Offset.Zero) }) { drawPath(p, colour) }
}

/** A soft scalloped disc (the Expressive cookie). */
private fun DrawScope.cookie(c: Offset, r: Float, colour: Color) {
    val p = Path()
    for (i in 0..120) {
        val a = i / 120f * 2f * PI.toFloat()
        val rr = r * (1f + .07f * cos(a * 9f))
        if (i == 0) p.moveTo(c.x + rr * cos(a), c.y + rr * sin(a)) else p.lineTo(c.x + rr * cos(a), c.y + rr * sin(a))
    }
    p.close()
    drawPath(p, colour)
}

private fun DrawScope.drawExpressiveBanner(dark: Boolean) {
    val u = size.width / GRID_W; val v = size.height / GRID_H
    val wave = grid("M0 172 C70 192,150 198,220 178 S330 140,360 150")
    clipPath(above(wave)) {
        if (!dark) {
            drawRect(Brush.linearGradient(listOf(Color(0xFF2E46C4), Color(0xFF7D96FF)), start = Offset.Zero, end = Offset(size.width, size.height)))
            cookie(Offset(330f * u, 20f * v), 88f * u, Color.White.copy(alpha = .12f))
            cookie(Offset(330f * u, 20f * v), 54f * u, Color(0xFFFFE3A8).copy(alpha = .9f)) // a warm sun inside the faint one
            cloud(-6f, 148f, .45f, Color.White.copy(alpha = .5f))
            cloud(214f, 128f, .62f, Color.White.copy(alpha = .6f))
            cloud(296f, 108f, .5f, Color.White.copy(alpha = .45f))
            cloud(262f, 12f, .42f, Color.White.copy(alpha = .35f))
        } else {
            drawRect(Brush.linearGradient(listOf(Color(0xFF15123A), Color(0xFF3B3A96)), start = Offset.Zero, end = Offset(size.width, size.height)))
            stars(.85f)
            // The crescent moon.
            drawCircle(Color(0xFFF6EFD8), 20f * u, Offset(318f * u, 46f * v))
            drawCircle(Color(0xFF2C2A78), 18f * u, Offset(327f * u, 46f * v - 6f * u))
            cloud(214f, 128f, .62f, Color.White.copy(alpha = .09f))
            cloud(-6f, 148f, .45f, Color.White.copy(alpha = .07f))
        }
    }
    // The wave: a soft white band along the edge, then the orange line.
    drawPath(wave, Color.White.copy(alpha = if (dark) .16f else .9f), style = Stroke(12f * u, cap = StrokeCap.Round))
    drawPath(wave, if (dark) OrangeLight else Orange, style = Stroke(4.5f * u, cap = StrokeCap.Round))
}

private fun DrawScope.drawClassicBanner(dark: Boolean) {
    val u = size.width / GRID_W; val v = size.height / GRID_H
    val w = size.width
    val rule = 168f * v
    val corner = Offset(w, 0f)
    clipRect(bottom = rule) {
        drawRect(Brush.linearGradient(if (!dark) listOf(Color(0xFF0A1B40), Color(0xFF1B3E7E)) else listOf(Color(0xFF050B1C), Color(0xFF0F2247)), start = Offset.Zero, end = Offset(w, rule)))
        // The rings round the corner, as the wordmark's curves.
        val radii = listOf(64f, 104f, 146f, 190f, 236f)
        val widths = listOf(10f, 9f, 8f, 7f, 6f)
        val alphas = listOf(.16f, .12f, .09f, .07f, .05f)
        radii.forEachIndexed { i, r -> drawCircle(Color.White.copy(alpha = alphas[i] * (if (dark) .7f else 1f)), r * u, corner, style = Stroke(widths[i] * u)) }
        // Lede (owner, 23 Dec): the sun was very small (34); it is 52 now with a soft glow round it, and the moon likewise.
        if (!dark) {
            drawCircle(Brush.radialGradient(listOf(OrangeLight.copy(alpha = .45f), OrangeLight.copy(alpha = 0f)), center = corner, radius = 96f * u), 96f * u, corner)
            drawCircle(Brush.radialGradient(listOf(OrangeLight, Orange), center = corner, radius = 52f * u), 52f * u, corner)
        } else {
            stars(.75f)
            drawCircle(Brush.radialGradient(listOf(Color(0x40E9EEF8), Color(0x00E9EEF8)), center = corner, radius = 96f * u), 96f * u, corner)
            drawCircle(Color(0xFFE9EEF8).copy(alpha = .28f), 66f * u, corner, style = Stroke(1.5f * u))
            drawCircle(Color(0xFFE9EEF8), 52f * u, corner)
        }
    }
    // The straight orange rule and the thin navy one under it.
    drawRect(if (dark) Color(0xFFC2440A) else Orange, Offset(0f, rule), Size(w, 4f * u))
    drawRect(if (dark) Color(0xFF33456E) else Navy, Offset(0f, 176f * v), Size(w, 1.2f * u))
}

private fun DrawScope.drawEinkBanner(dark: Boolean) {
    val u = size.width / GRID_W
    // Lede (owner, 23 Dec): a straight edge, not a curve.
    val y = size.height * 168f / GRID_H
    drawRect(if (dark) WarmWhite else Ink, Offset.Zero, Size(size.width, y))
    drawRect(Orange, Offset(0f, y), Size(size.width, 3f * u))
}
