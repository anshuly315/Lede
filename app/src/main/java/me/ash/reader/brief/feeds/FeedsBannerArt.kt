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
    val loop = remember { Animatable(0f) }
    LaunchedEffect(pulse) {
        if (pulse > 0 && LedeMotion.factor > 0f) {
            loop.snapTo(0f)
            loop.animateTo(1f, tween(5000, easing = LinearEasing))
            loop.snapTo(0f)
        }
    }
    Canvas(modifier.fillMaxSize().graphicsLayer { alpha = if (glass) 0.72f else 1f }) {
        val t = loop.value
        val wave = sin(t * 2f * PI.toFloat()) // 0 at rest and at the end of the loop
        val centre = Offset(size.width - 62.dp.toPx(), 26.dp.toPx())
        if (classic) classicArt(night, centre, t, wave, accent) else expressiveArt(night, centre, t, wave)
        if (glass) {
            // The glass's own light: a line along the top edge, and one slow, faint sheen per tap.
            drawLine(Color.White.copy(alpha = if (night) 0.14f else 0.6f), Offset(24.dp.toPx(), 0.5.dp.toPx()), Offset(size.width - 24.dp.toPx(), 0.5.dp.toPx()), 1.dp.toPx())
            if (t > 0f && t < 0.45f) {
                val x = (t / 0.45f) * (size.width + 160.dp.toPx()) - 80.dp.toPx()
                val peak = if (night) 0.07f else 0.18f
                drawRect(
                    Brush.linearGradient(
                        listOf(Color.Transparent, Color.White.copy(alpha = peak), Color.Transparent),
                        start = Offset(x - 60.dp.toPx(), 0f), end = Offset(x + 60.dp.toPx(), size.height),
                    ),
                )
            }
        }
    }
}

private fun DrawScope.classicArt(night: Boolean, c: Offset, t: Float, wave: Float, accent: Color) {
    val r = 24.dp.toPx()
    val ring = if (night) Color(0xFFE9E4D0) else Color(0xFFFFB53F)
    // Rings centred on the sun or moon; during the loop each swells a little, one after the other.
    for (k in 1..4) {
        val swell = sin((t * 2f * PI.toFloat()) - k * 0.6f).coerceAtLeast(0f) * (if (t > 0f) 4.dp.toPx() else 0f)
        drawCircle(ring.copy(alpha = (if (night) 0.16f else 0.26f) - k * 0.03f), radius = r + k * 15.dp.toPx() + swell, center = c, style = Stroke(1.dp.toPx()))
    }
    // The thin orange arc of the Classic banner: whole at rest, redrawn once during the loop.
    val sweep = if (t > 0f && t < 0.5f) 70f * (t / 0.5f) else 70f
    val ar = r + 86.dp.toPx()
    drawArc(accent.copy(alpha = if (night) 0.7f else 0.9f), startAngle = 118f, sweepAngle = sweep, useCenter = false, topLeft = Offset(c.x - ar, c.y - ar), size = Size(ar * 2, ar * 2), style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round))
    if (night) {
        stars(t)
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFFBEA).copy(alpha = 0.22f + 0.08f * wave.coerceAtLeast(0f)), Color.Transparent), center = c, radius = r * 2.4f), radius = r * 2.4f, center = c)
        moon(c, r)
    } else {
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFC857).copy(alpha = 0.45f), Color.Transparent), center = c, radius = r * 2.2f), radius = r * 2.2f, center = c)
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE48F), Color(0xFFFFB53F), Color(0xFFFF7A1A)), center = Offset(c.x - r * 0.3f, c.y - r * 0.3f), radius = r * 1.5f), radius = r, center = c)
    }
}

private fun DrawScope.expressiveArt(night: Boolean, c: Offset, t: Float, wave: Float) {
    val r = 30.dp.toPx()
    // The wave along the bottom: a soft lighter band whose crest flows across once during the loop.
    val base = size.height - 14.dp.toPx()
    val amp = 6.dp.toPx()
    val phase = t * 2f * PI.toFloat()
    val path = Path().apply {
        moveTo(0f, size.height)
        lineTo(0f, base)
        var x = 0f
        val step = 8.dp.toPx()
        while (x <= size.width + step) {
            lineTo(x, base - amp * sin(x / size.width * 2f * PI.toFloat() + phase))
            x += step
        }
        lineTo(size.width, size.height)
        close()
    }
    drawPath(path, Color.White.copy(alpha = if (night) 0.05f else 0.28f))
    if (night) stars(t)
    // The cookie: nine lobes, a golden sun by day, dark and holding the moon at night; it turns one lobe per loop.
    val turn = t * (2f * PI.toFloat() / 9f)
    val cookie = Path().apply {
        val n = 72
        for (i in 0..n) {
            val a = i * 2f * PI.toFloat() / n
            val rr = r * (1f + 0.085f * cos(9f * a))
            val x = c.x + rr * cos(a + turn)
            val y = c.y + rr * sin(a + turn)
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
    if (night) {
        drawPath(cookie, Color(0xFF1B1F3D))
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFFBEA).copy(alpha = 0.18f + 0.08f * wave.coerceAtLeast(0f)), Color.Transparent), center = c, radius = r * 1.9f), radius = r * 1.9f, center = c)
        moon(c, r * 0.62f)
    } else {
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFC857).copy(alpha = 0.4f), Color.Transparent), center = c, radius = r * 1.9f), radius = r * 1.9f, center = c)
        drawPath(cookie, Brush.radialGradient(listOf(Color(0xFFFFE48F), Color(0xFFFFB53F), Color(0xFFFF8A2A)), center = Offset(c.x - r * 0.3f, c.y - r * 0.3f), radius = r * 1.6f))
    }
}

/** A whole, round moon (the owner's rule: never a crescent), pale in every app colour. */
private fun DrawScope.moon(c: Offset, r: Float) {
    drawCircle(Brush.radialGradient(listOf(Color(0xFFFFFBEA), Color(0xFFEFE8D2), Color(0xFFDCD2B6)), center = Offset(c.x - r * 0.25f, c.y - r * 0.25f), radius = r * 1.3f), radius = r, center = c)
    val crater = Color(0xFFCFC2A6).copy(alpha = 0.55f)
    for ((dx, dy, cr) in listOf(Triple(-0.30f, -0.22f, 0.18f), Triple(0.34f, 0.28f, 0.13f), Triple(0.40f, -0.34f, 0.08f), Triple(-0.12f, 0.46f, 0.07f)))
        drawCircle(crater, radius = r * cr, center = Offset(c.x + r * dx, c.y + r * dy))
}

/** A few stars toward the right half (away from the words); they twinkle during the loop. */
private fun DrawScope.stars(t: Float) {
    val spots = listOf(0.52f to 0.22f, 0.60f to 0.62f, 0.68f to 0.30f, 0.74f to 0.78f, 0.93f to 0.70f, 0.97f to 0.28f, 0.47f to 0.80f)
    spots.forEachIndexed { i, (fx, fy) ->
        val tw = if (t > 0f) 0.5f + 0.5f * sin(t * 6f * PI.toFloat() + i * 1.7f) else 0.7f
        drawCircle(Color.White.copy(alpha = 0.25f + 0.45f * tw), radius = (if (i % 3 == 0) 1.4f else 1f).dp.toPx(), center = Offset(size.width * fx, size.height * fy))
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
fun FeedsBannerIcon(icon: ImageVector, onTap: () -> Unit) {
    val press = LocalPressFeel.current
    val scheme = MaterialTheme.colorScheme
    val paper = BriefStyle.paper
    val fill = if (paper) scheme.onSurface else scheme.primary
    val ink = if (paper) scheme.surface else scheme.onPrimary
    val pop = remember { Animatable(1f) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val still = LedeMotion.factor == 0f
    Box(
        modifier = Modifier.size(40.dp)
            .graphicsLayer { rotationZ = press?.turn ?: 0f; scaleX = pop.value; scaleY = pop.value }
            .clip(if (BriefStyle.design == DesignStyle.Classic) CircleShape else MaterialShapes.Cookie9Sided.toShape())
            .background(fill)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button) {
                onTap()
                if (!still) scope.launch {
                    pop.animateTo(1.12f, tween(90))
                    pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 380f))
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = -(press?.turn ?: 0f) })
    }
}
