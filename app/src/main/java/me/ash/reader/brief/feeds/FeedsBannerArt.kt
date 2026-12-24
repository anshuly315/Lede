package me.ash.reader.brief.feeds

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import me.ash.reader.brief.ui.LocalPressFeel
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle
import me.ash.reader.brief.ui.style.LedeMotion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import android.content.Context
import android.os.Build
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.glass.BriefGlass

/**
 * Lede (owner, 14 Dec): the Feeds page's top card (Unread / Starred / All) gets artwork behind its words, in the
 * family of the Settings banner: Classic a sun by day with warm rings and a thin orange arc, a full moon with a
 * halo and a few stars at night; Expressive a scalloped (nine-lobed) sun over a soft wave by day, a dark cookie
 * holding a full moon at night. With Glass on the same art shows softened under the card's frost, with a light
 * line along the top edge. E-ink has no art.
 *
 * [pulse] goes up by one each time the big icon is tapped: the art then plays ONE slow loop (about five seconds:
 * the rings ripple and the arc redraws; the sun turns one lobe and the wave flows; the stars twinkle), and on
 * glass a faint sheen passes once. Nothing moves in E-ink or with the app's animations off.
 */
@Composable
fun FeedsBannerArt(pulse: Int, modifier: Modifier = Modifier) {
    if (BriefStyle.paper) return
    val classic = BriefStyle.design == DesignStyle.Classic
    val glass = BriefStyle.glass
    val night = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val accent = MaterialTheme.colorScheme.tertiary
    val waveColour = MaterialTheme.colorScheme.primary.copy(alpha = if (night) 0.16f else 0.10f)
    val loop = remember { Animatable(0f) }
    LaunchedEffect(pulse) {
        if (pulse > 0 && LedeMotion.factor > 0f) {
            loop.snapTo(0f)
            loop.animateTo(1f, tween(5000, easing = LinearEasing))
            loop.snapTo(0f)
        }
    }
    // Lede (owner, 21 Dec, note 6, board 3): with Glass on the art is no longer faded. A frosty glass look (Soft,
    // Frosted) lays a frosted pane over it, so the art shows softly through (A); a clear one (Crystal, Liquid) keeps
    // the art sharp and the glass shows as light on its edges (B).
    val frosted = glass && frostedGlass(LocalContext.current)
    val blurPx = with(LocalDensity.current) { 14.dp.toPx() }
    val cornerPx = with(LocalDensity.current) { Corner.Banner.toPx() }
    Box(modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize().graphicsLayer {
            if (frosted && Build.VERSION.SDK_INT >= 31) {
                renderEffect = BlurEffect(blurPx, blurPx, TileMode.Clamp)
            }
        }) {
            val t = loop.value
            val wave = sin(t * 2f * PI.toFloat()) // 0 at rest and at the end of the loop
            // Lede (owner, 15 Dec: match the approved mock-up): the mock-up draws the art in a 300 x 90 box pinned to the
            // card's top right and scaled to cover it; [u] is one unit of that box.
            val u = maxOf(size.width / 300f, size.height / 90f)
            if (classic) classicArt(night, u, t, wave, accent) else expressiveArt(night, u, t, wave, waveColour)
        }
        if (glass) Canvas(Modifier.fillMaxSize()) { glassLight(night, loop.value, frosted, cornerPx) }
    }
}

/** Lede (owner, 21 Dec): a frosty glass look (Soft, Frosted, or a custom one with as much frost) gets the frosted pane. */
private fun frostedGlass(context: Context): Boolean {
    BriefGlass.init(context)
    return BriefGlass.frostPct() >= 25f
}

/**
 * Lede (owner, 21 Dec, note 6, board 3): the glass's own light on the top card. [frosted]: a milky pane over the art, a
 * soft gloss at the top left and a bright rim (A). Otherwise clear glass: a light from the top, light caught on the
 * edges, brightest along the top, and a shade underneath (B). One clear sheen crosses while [t] runs from 0 to 0.45.
 * No grain any more: on the phone it showed as specks.
 */
private fun DrawScope.glassLight(night: Boolean, t: Float, frosted: Boolean, cornerPx: Float) {
    val corner = CornerRadius(cornerPx, cornerPx)
    val w = size.width
    val h = size.height
    if (frosted) {
        drawRect(Brush.linearGradient(
            0f to Color.White.copy(alpha = if (night) 0.16f else 0.55f),
            0.45f to Color.White.copy(alpha = if (night) 0.06f else 0.22f),
            1f to Color.White.copy(alpha = if (night) 0.03f else 0.10f),
            start = Offset(0f, 0f), end = Offset(w, h),
        ))
        val g = Offset(w * 0.2f, -h * 0.1f)
        drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = if (night) 0.12f else 0.45f), Color.Transparent), center = g, radius = w * 0.45f), radius = w * 0.45f, center = g)
        drawRoundRect(Color.White.copy(alpha = if (night) 0.14f else 0.70f), cornerRadius = corner, style = Stroke(1.2.dp.toPx()))
    } else {
        drawRect(Brush.verticalGradient(0f to Color.White.copy(alpha = if (night) 0.10f else 0.35f), 0.4f to Color.Transparent))
        drawRoundRect(
            Brush.verticalGradient(0f to Color.White.copy(alpha = if (night) 0.35f else 1f), 1f to Color.White.copy(alpha = if (night) 0.10f else 0.45f)),
            cornerRadius = corner, style = Stroke(2.dp.toPx()),
        )
    }
    // the shade underneath, inside the bottom edge
    drawRect(Brush.verticalGradient(0.78f to Color.Transparent, 1f to Color.Black.copy(alpha = if (night) 0.25f else 0.12f)))
    // the bright line along the top
    drawLine(Color.White.copy(alpha = if (night) 0.35f else 1f), Offset(cornerPx, 0.75.dp.toPx()), Offset(w - cornerPx, 0.75.dp.toPx()), 1.5.dp.toPx())
    if (t > 0f && t < 0.45f) {
        val x = (t / 0.45f) * (w + 160.dp.toPx()) - 80.dp.toPx()
        drawRect(
            Brush.linearGradient(
                listOf(Color.Transparent, Color.White.copy(alpha = if (night) 0.15f else 0.50f), Color.Transparent),
                start = Offset(x - 60.dp.toPx(), 0f), end = Offset(x + 60.dp.toPx(), h),
            ),
        )
    }
}

/**
 * Lede (owner, 20 Dec): the same glass light for the top card's other two looks (Greeting and Plain), which have no
 * artwork. Draws nothing unless Glass is on; one sheen passes each time [pulse] goes up.
 */
@Composable
fun CardGlassLight(pulse: Int, modifier: Modifier = Modifier) {
    if (BriefStyle.paper || !BriefStyle.glass) return
    val night = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val loop = remember { Animatable(0f) }
    LaunchedEffect(pulse) {
        if (pulse > 0 && LedeMotion.factor > 0f) {
            loop.snapTo(0f)
            loop.animateTo(1f, tween(5000, easing = LinearEasing))
            loop.snapTo(0f)
        }
    }
    val frosted = frostedGlass(LocalContext.current)
    val cornerPx = with(LocalDensity.current) { Corner.Banner.toPx() }
    Canvas(modifier.fillMaxSize()) { glassLight(night, loop.value, frosted, cornerPx) }
}

/** A point of the mock-up's 300 x 90 box (pinned top right, unit [u]) on the card. */
private fun DrawScope.box(x: Float, y: Float, u: Float) = Offset(size.width - (300f - x) * u, y * u)

private fun DrawScope.classicArt(night: Boolean, u: Float, t: Float, wave: Float, accent: Color) {
    // As the mock-up: the sun or moon at (238, 14), half out of the top edge, four rings round it, and the long orange
    // arc hugging the corner from the top edge down past the right edge.
    val c = box(238f, 14f, u)
    val ring = if (night) Color(0xFFE9E4D2) else Color(0xFFE8862F)
    val top = if (night) 0.22f else 0.40f
    listOf(44f, 64f, 86f, 110f).forEachIndexed { i, rr ->
        // During the loop each ring swells and fades a little, one after the other (the mock-up's ripple).
        val ph = (t * 2f - i * 0.1f).coerceIn(0f, 2f) % 1f
        val swell = if (t > 0f) sin(ph * PI.toFloat()) else 0f
        drawCircle(ring.copy(alpha = (top - i * top / 5f) * (1f - 0.65f * swell)), radius = rr * u * (1f + 0.18f * swell), center = c, style = Stroke(1.2f * u))
    }
    // The arc: centre (288.7, -19.6), radius 140, from 85.4 to 171.9 degrees; it is redrawn once during the loop.
    val ac = box(288.7f, -19.6f, u)
    val ar = 140f * u
    val full = 86.5f
    val sweep = when {
        t <= 0f -> full
        t < 0.45f -> full * (1f - t / 0.45f)
        t < 0.5f -> 0f
        t < 0.95f -> full * ((t - 0.5f) / 0.45f)
        else -> full
    }
    if (sweep > 0f) drawArc(accent.copy(alpha = if (night) 0.45f else 0.70f), startAngle = 171.9f - sweep, sweepAngle = sweep, useCenter = false, topLeft = Offset(ac.x - ar, ac.y - ar), size = Size(ar * 2, ar * 2), style = Stroke((if (night) 1.4f else 1.6f) * u, cap = StrokeCap.Round))
    val glow = wave.coerceAtLeast(0f)
    if (night) {
        stars(t, listOf(150f to 20f, 195f to 60f, 120f to 60f, 290f to 70f, 170f to 40f), u)
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF6D6).copy(alpha = 0.10f + 0.20f * glow), Color.Transparent), center = c, radius = 46f * u), radius = 46f * u, center = c)
        moon(c, 26f * u * (1f + 0.08f * glow))
    } else {
        val r = 28f * u * (1f + 0.15f * glow)
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFB53F).copy(alpha = 0.45f * glow), Color.Transparent), center = c, radius = r * 1.6f), radius = r * 1.6f, center = c)
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF1B8), Color(0xFFFFC24A), Color(0xFFFF7A1A)), center = Offset(c.x - r * 0.2f, c.y - r * 0.2f), radius = r * 1.4f), radius = r, center = c)
    }
}

private fun DrawScope.expressiveArt(night: Boolean, u: Float, t: Float, wave: Float, waveColour: Color) {
    // As the mock-up: a solid wave band along the bottom (34 dp, crests 6 to 22 dp down) that flows once per tap...
    val band = 34.dp.toPx()
    val period = 340.dp.toPx()
    // Lede (owner, 21 Dec, note 7): one whole repeat per loop. It moved half a repeat three times and snapped back,
    // but the wave's two halves differ, so it jumped at each snap and at the end of the loop.
    val shift = -(t % 1f) * period * (if (t > 0f) 1f else 0f)
    val y0 = size.height - band
    val path = Path().apply {
        moveTo(0f, size.height)
        var x = shift - period
        lineTo(x, y0 + 22.dp.toPx())
        while (x < size.width + period) {
            val h = period / 2f
            cubicTo(x + h * 0.235f, y0 + 34.dp.toPx(), x + h * 0.5f, y0 + 6.dp.toPx(), x + h, y0 + 16.dp.toPx())
            cubicTo(x + h * 1.5f, y0 + 26.dp.toPx(), x + h * 1.5f, y0 + 34.dp.toPx(), x + period, y0 + 22.dp.toPx())
            x += period
        }
        lineTo(size.width + period, size.height)
        close()
    }
    drawPath(path, waveColour)
    if (night) stars(t, listOf(40f to 14f, 110f to 10f, 160f to 22f, 200f to 60f, 90f to 40f), u, stretch = true)
    // ...and the big nine-lobed cookie at the top right, partly off the top edge (centre 82 dp from the right, 15 dp
    // down, radius 46 dp): a golden sun by day, a deep blue cookie holding the full moon at night. A tap spins it
    // once round (growing a little at the start), as in the mock-up.
    val c = Offset(size.width - 82.dp.toPx(), 15.dp.toPx())
    val e = if (t <= 0f) 0f else FastOutSlowInEasing.transform((t / 0.96f).coerceAtMost(1f))
    val turn = e * 2f * PI.toFloat()
    val grow = 1f + 0.08f * sin((e.coerceAtMost(0.5f) / 0.5f) * PI.toFloat())
    val r = 46.dp.toPx() * grow
    val cookie = Path().apply {
        val n = 180
        for (i in 0..n) {
            val a = i * 2f * PI.toFloat() / n
            val rr = r * (1f + (5f / 46f) * cos(9f * a))
            val x = c.x + rr * cos(a + turn)
            val y = c.y + rr * sin(a + turn)
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
    val glow = wave.coerceAtLeast(0f)
    if (night) {
        drawPath(cookie, Color(0xFF3A4685))
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF6D6).copy(alpha = 0.25f * glow), Color.Transparent), center = c, radius = 40.dp.toPx()), radius = 40.dp.toPx(), center = c)
        moon(c, 26.dp.toPx() * (1f + 0.08f * glow))
    } else {
        drawPath(cookie, Brush.radialGradient(listOf(Color(0xFFFFF1B8), Color(0xFFFFC24A), Color(0xFFFF7A1A)), center = Offset(c.x - r * 0.2f, c.y - r * 0.2f), radius = r * 1.4f))
    }
}

/** A whole, round moon (the owner's rule: never a crescent), pale in every app colour. */
private fun DrawScope.moon(c: Offset, r: Float) {
    drawCircle(Brush.radialGradient(listOf(Color(0xFFFFFBEA), Color(0xFFEFE8D2), Color(0xFFDCD2B6)), center = Offset(c.x - r * 0.25f, c.y - r * 0.25f), radius = r * 1.3f), radius = r, center = c)
    val crater = Color(0xFFCFC2A6).copy(alpha = 0.55f)
    for ((dx, dy, cr) in listOf(Triple(-0.30f, -0.22f, 0.18f), Triple(0.34f, 0.28f, 0.13f), Triple(0.40f, -0.34f, 0.08f), Triple(-0.12f, 0.46f, 0.07f)))
        drawCircle(crater, radius = r * cr, center = Offset(c.x + r * dx, c.y + r * dy))
}

/** The mock-up's five stars (points of its 300 x 90 box, unit [u]; [stretch] spreads them over the whole card as
 *  Expressive's do); they twinkle during the loop. */
private fun DrawScope.stars(t: Float, spots: List<Pair<Float, Float>>, u: Float, stretch: Boolean = false) {
    spots.forEachIndexed { i, (x, y) ->
        val tw = if (t > 0f) 0.5f + 0.5f * sin(t * 10f * PI.toFloat() + i * 1.7f) else 0f
        val at = if (stretch) Offset(size.width * x / 300f, size.height * y / 90f) else box(x, y, u)
        drawCircle(Color.White.copy(alpha = 0.5f + 0.5f * tw), radius = (if (i % 2 == 0) 1.2f else 1f) * u * (1f + 0.6f * tw), center = at)
    }
}

/**
 * Lede (owner, 14 Dec): the top card's big icon as a SOLID tile, so the symbol reads clearly on the art: the main
 * colour with its own "on" colour (in dark schemes that is a light tile with a dark symbol), ink on paper in E-ink.
 * The shape is the one it always had (a circle in Classic, the nine-lobed cookie otherwise). A tap pops it and
 * calls [onTap] (which plays the art's loop); the card's own tap is untouched.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FeedsBannerIcon(icon: ImageVector, popKey: Int = 0, onTap: () -> Unit) {
    val press = LocalPressFeel.current
    val scheme = MaterialTheme.colorScheme
    val paper = BriefStyle.paper
    val fill = if (paper) scheme.onSurface else scheme.primary
    val ink = if (paper) scheme.surface else scheme.onPrimary
    val pop = remember { Animatable(1f) }
    val tilt = remember { Animatable(0f) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val still = LedeMotion.factor == 0f
    // Lede (owner, 15 Dec: as the mock-up): up to 1.22 with a small tilt, a dip to 0.94, back, in 550 ms.
    val bounce: suspend () -> Unit = {
        kotlinx.coroutines.coroutineScope {
            tilt.snapTo(0f)
            launch { tilt.animateTo(0f, androidx.compose.animation.core.keyframes { durationMillis = 550; -6f at 165; 2f at 330 }) }
            pop.animateTo(1f, androidx.compose.animation.core.keyframes { durationMillis = 550; 1.22f at 165; 0.94f at 330 })
        }
    }
    // Lede (owner, 19 Dec): [popKey] goes up when a sync starts; the icon then pops as if tapped.
    LaunchedEffect(popKey) { if (popKey > 0 && !still) bounce() }
    Box(
        modifier = Modifier.size(40.dp)
            .graphicsLayer { rotationZ = (press?.turn ?: 0f) + tilt.value; scaleX = pop.value; scaleY = pop.value }
            .clip(me.ash.reader.brief.list.ledeBadgeShape(MaterialShapes.Cookie9Sided.toShape()))
            .background(fill)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button) {
                onTap()
                if (!still) scope.launch { bounce() }
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = -(press?.turn ?: 0f) })
    }
}
