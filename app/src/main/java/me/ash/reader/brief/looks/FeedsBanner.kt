package me.ash.reader.brief.looks

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.dp
import me.ash.reader.brief.accounts.ChooserBanner

// Lede (startup v2, owner 14 Dec): "Where do your feeds live?" drawn per style on the first start. The chooser and
// its choices are today's; only its banner changes: Expressive a blue sky with clouds and a wave (a deep indigo night
// with dim clouds, stars and a crescent moon), Classic a navy banner with rings and an orange rule (darker navy with
// a pale haloed moon, stars and dimmer rings at night), E-ink square, ink on paper.

internal fun feedsBanner(style: StartStyle, dark: Boolean): ChooserBanner = when (style) {
    StartStyle.Expressive -> ChooserBanner(title = Color.White) { drawExpressiveBanner(dark) }
    StartStyle.Classic -> ChooserBanner(title = Color.White) { drawClassicBanner(dark) }
    StartStyle.Eink -> ChooserBanner(title = if (dark) WarmWhite else Ink) { drawEinkBanner(dark) }
}

/** The banner's lower edge: a gentle wave from left to right ([y0] at the left, [y1] at the right). */
private fun DrawScope.edge(y0: Float, y1: Float): Path = Path().apply {
    val w = size.width
    moveTo(0f, y0)
    cubicTo(w * .30f, y0 - (y0 - y1) * .10f, w * .55f, y0 - (y0 - y1) * .75f, w, y1)
}

private fun DrawScope.above(edge: Path): Path = Path().apply { addPath(edge); lineTo(size.width, 0f); lineTo(0f, 0f); close() }

private fun DrawScope.stars(n: Int, alpha: Float) {
    val w = size.width; val h = size.height
    for (i in 0 until n) {
        val x = ((i * 73 + 17) % 100) / 100f * w
        val y = ((i * 41 + 9) % 60) / 100f * h
        drawCircle(Color.White.copy(alpha = alpha * (.5f + (i % 3) * .25f)), radius = (1f + (i % 3) * .5f) * density, center = Offset(x, y))
    }
}

private fun DrawScope.cloud(c: Offset, s: Float, colour: Color) {
    drawCircle(colour, s * .55f, Offset(c.x - s * .55f, c.y + s * .1f))
    drawCircle(colour, s * .75f, Offset(c.x, c.y - s * .1f))
    drawCircle(colour, s * .5f, Offset(c.x + s * .6f, c.y + s * .15f))
    drawRect(colour, Offset(c.x - s * .55f, c.y + s * .1f), androidx.compose.ui.geometry.Size(s * 1.15f, s * .55f))
}

private fun DrawScope.drawExpressiveBanner(dark: Boolean) {
    val w = size.width; val h = size.height
    val e = edge(h * .95f, h * .78f)
    clipPath(above(e)) {
        if (!dark) {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF4F7BF2), Color(0xFF86A8FF), Color(0xFFB9CCFF))))
            cloud(Offset(w * .78f, h * .3f), 26.dp.toPx(), Color.White.copy(alpha = .55f))
            cloud(Offset(w * .2f, h * .62f), 20.dp.toPx(), Color.White.copy(alpha = .4f))
            cloud(Offset(w * .55f, h * .16f), 14.dp.toPx(), Color.White.copy(alpha = .35f))
        } else {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF15124A), Color(0xFF231D66), Color(0xFF2E2680))))
            stars(22, .8f)
            // The crescent moon.
            val m = Offset(w * .84f, h * .26f); val r = 16.dp.toPx()
            drawCircle(Color(0xFFF6EFD8), r, m)
            drawCircle(Color(0xFF1B1756), r * .92f, Offset(m.x + r * .45f, m.y - r * .25f))
            cloud(Offset(w * .25f, h * .6f), 20.dp.toPx(), Color.White.copy(alpha = .10f))
            cloud(Offset(w * .62f, h * .5f), 15.dp.toPx(), Color.White.copy(alpha = .08f))
        }
    }
    // The wave: a soft white band along the edge, then the orange line.
    drawPath(e, Color.White.copy(alpha = if (dark) .18f else .85f), style = Stroke(14.dp.toPx(), cap = StrokeCap.Round))
    drawPath(e, if (dark) OrangeLight else Orange, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
}

private fun DrawScope.drawClassicBanner(dark: Boolean) {
    val w = size.width; val h = size.height
    val e = edge(h * .95f, h * .76f)
    clipPath(above(e)) {
        drawRect(Brush.linearGradient(if (!dark) listOf(Color(0xFF0B1E44), Color(0xFF1D3A75)) else listOf(Color(0xFF050D22), Color(0xFF0D1C40)), start = Offset.Zero, end = Offset(w, h)))
        val ring = Offset(w * 1.02f, -h * .05f)
        for (r in listOf(.42f, .62f, .84f)) {
            drawCircle(Color.White.copy(alpha = if (dark) .02f else .035f), radius = w * r, center = ring)
            drawCircle(Color.White.copy(alpha = if (dark) .05f else .10f), radius = w * r, center = ring, style = Stroke(1.2.dp.toPx()))
        }
        if (dark) {
            stars(18, .7f)
            val m = Offset(w * .8f, h * .3f); val r = 14.dp.toPx()
            drawCircle(Brush.radialGradient(listOf(Color(0x40E9EEF9), Color(0x00E9EEF9)), center = m, radius = r * 3f), r * 3f, m)
            drawCircle(Color(0xFFE9EEF9), r, m)
        }
    }
    if (!dark) drawPath(e, Color.White.copy(alpha = .85f), style = Stroke(14.dp.toPx(), cap = StrokeCap.Round))
    drawPath(e, if (dark) OrangeLight else Orange, style = Stroke(5.dp.toPx(), cap = StrokeCap.Round))
}

private fun DrawScope.drawEinkBanner(dark: Boolean) {
    val ink = if (dark) WarmWhite else Ink
    val h = size.height
    // Square: a double rule under the title, nothing else.
    drawRect(ink, Offset(0f, h - 9.dp.toPx()), androidx.compose.ui.geometry.Size(size.width, 3.dp.toPx()))
    drawRect(ink, Offset(0f, h - 3.dp.toPx()), androidx.compose.ui.geometry.Size(size.width, 1.dp.toPx()))
}
