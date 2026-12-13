package me.ash.reader.brief.looks

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import me.ash.reader.brief.brand.LedeWordmark
import me.ash.reader.brief.brand.LogoAnchor
import me.ash.reader.brief.splash.OpeningApp
import me.ash.reader.brief.ui.style.LedeMotion
import kotlin.math.hypot

// Lede (startup v2, owner 14 Dec): each style's opening as the bridge from the first start into Feeds. It is one
// timeline in two halves: the first plays on the Startup page over the last tour page; at the split the app moves
// to Feeds and the second half carries on over it from the same frame (BriefRoot draws it), ending with the
// wordmark on the Feeds logo.

/** What the last tour page leaves for the bridge: the shared piece's centre (window px) and the idle clock. */
internal object TourHandoff {
    var centre: Offset? = null
    var clock: Float = 0f
}

/** Where each style's bridge hands over from the Startup page to the app (ms). */
internal fun StartStyle.bridgeSplit(): Float = when (this) {
    StartStyle.Classic -> CLASSIC_LEAD + 1950f
    StartStyle.Expressive -> 2100f
    StartStyle.Eink -> 1300f
}

/** And where it ends. */
internal fun StartStyle.bridgeEnd(): Float = when (this) {
    StartStyle.Classic -> CLASSIC_LEAD + 2950f
    StartStyle.Expressive -> 3150f
    StartStyle.Eink -> 1700f
}

/** Classic: the hand disc's glide to the curves' origin before Classic Signal starts. */
internal const val CLASSIC_LEAD = 500f

/** Whether [style] has its own bridge yet (the others play their later-start opening over Feeds). */
internal fun StartStyle.hasBridge(): Boolean = this != StartStyle.Eink

/**
 * One half of the bridge: its clock runs from [from] to [until] ms, then [onDone]. [start] is where the shared piece
 * left the tour (px, in this half's own space) and [tourClock] the tour's idle clock then, so the Expressive shape
 * carries on turning without a snap.
 */
@Composable
internal fun BridgeHalf(style: StartStyle, from: Float, until: Float, start: Offset?, tourClock: Float, onDone: () -> Unit) {
    val clock = remember { Animatable(from) }
    val still = style.still()
    LaunchedEffect(Unit) {
        withFrameNanos { }
        if (still) {
            // E-ink (and no animations): steps, no motion.
            kotlinx.coroutines.delay(((until - from) * LedeMotion.factor.coerceAtLeast(.5f)).toLong())
            clock.snapTo(until)
        } else {
            clock.animateTo(until, tween(((until - from) * LedeMotion.factor).toInt().coerceAtLeast(1), easing = LinearEasing))
        }
        onDone()
    }
    when (style) {
        StartStyle.Expressive -> ExpressiveBridge({ clock.value }, start, tourClock, overApp = from > 0f)
        // Classic: Classic Signal, led in by the Hold page's hand disc gliding into the orange point.
        StartStyle.Classic -> StartupTheme(StartStyle.Classic) { me.ash.reader.brief.splash.ClassicSignalBridge({ clock.value - CLASSIC_LEAD }, start, CLASSIC_LEAD) }
        else -> Unit
    }
}

// ---- Expressive ----

/**
 * The Hold shape glides to the middle behind the centred wordmark, carrying on from the same form, colour and turn;
 * it makes one loop changing form and colour, then opens as a lens onto Feeds while the wordmark goes to the top.
 */
@Composable
private fun ExpressiveBridge(ms: () -> Float, start: Offset?, tourClock: Float, overApp: Boolean) {
    val dark = startupDark()
    DisposableEffect(overApp) {
        if (overApp) { LogoAnchor.splashShowing = true; OpeningApp.scale = .92f }
        onDispose { if (overApp) { LogoAnchor.splashShowing = false; OpeningApp.scale = 1f } }
    }
    StartupTheme(StartStyle.Expressive) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val w = constraints.maxWidth.toFloat()
            val h = constraints.maxHeight.toFloat()
            Canvas(Modifier.fillMaxSize()) {
                val t = ms()
                val d = density
                val glide = eIO(seg(t, 0f, 900f))
                val loop = eIO(seg(t, 900f, 2100f))
                val lens = eIO(seg(t, 2100f, 2900f))
                // The app grows to full size under the lens.
                if (overApp) OpeningApp.scale = mixf(.92f, 1f, lens)
                val from = start ?: Offset(w / 2f, h * .2f)
                val c = Offset(mixf(from.x, w / 2f, glide), mixf(from.y, h * .42f, glide))
                val r = mixf(144f * .36f, 220f * .36f, glide) * d
                val hole = if (lens > 0f) mixf(r * .9f, hypot(w, h), lens) else 0f
                // The soft page, the lens cut out of it.
                val holePath = Path().apply { if (hole > 0f) addOval(Rect(c, hole)) }
                clipPath(holePath, ClipOp.Difference) {
                    drawSky(dark, alpha = if (overApp) 1f else seg(t, 0f, 300f))
                }
                // The shape: one loop of forms and colours, from the Hold page's pair.
                drawExpressiveShape(c, r, tourClock + t, colours = loopColours(loop), alpha = 1f - lens, extra = loop, orbit = false)
            }
            // The wordmark: in the middle over the shape, then onto the Feeds logo.
            val anchor = if (overApp && !LogoAnchor.away) LogoAnchor.bounds else null
            FlyingWordmark(ms, w, h, anchor, arrive = 300f to 900f, fly = 2200f to 3050f, centreY = .42f, restOnDark = dark)
        }
    }
}

private fun DrawScope.drawSky(dark: Boolean, alpha: Float) {
    if (alpha <= 0f) return
    if (alpha >= 1f) drawExpressiveSky(dark) else drawIntoCanvas { canvas ->
        canvas.saveLayer(Rect(Offset.Zero, size), Paint().apply { this.alpha = alpha })
        drawExpressiveSky(dark)
        canvas.restore()
    }
}

/** The loop's colours: from the Hold page's pair round the three and back. */
private fun loopColours(p: Float): Pair<Color, Color> {
    val x = (2f + 3f * p) % 3f
    val i0 = x.toInt() % 3
    val i1 = (i0 + 1) % 3
    val f = x - x.toInt()
    return lerp(FORM_COLOURS[i0].first, FORM_COLOURS[i1].first, f) to lerp(FORM_COLOURS[i0].second, FORM_COLOURS[i1].second, f)
}

/**
 * The real wordmark (light when [restOnDark]), centred at [centreY] of the screen: it rises in during [arrive], then during [fly] it
 * glides onto [anchor] (the Feeds logo) and takes the logo's own colour on the way; with no logo it fades.
 */
@Composable
internal fun FlyingWordmark(ms: () -> Float, w: Float, h: Float, anchor: Rect?, arrive: Pair<Float, Float>, fly: Pair<Float, Float>, centreY: Float, restOnDark: Boolean, restHeight: Dp = 60.dp) {
    @Composable
    fun Mark(light: Boolean) {
        val base = MaterialTheme.colorScheme
        MaterialTheme(colorScheme = if (light) base.copy(surface = NightNavy) else base) {
            Box(
                Modifier.fillMaxSize().layout { m, c ->
                    val p = m.measure(Constraints())
                    layout(c.maxWidth, c.maxHeight) {
                        p.placeWithLayer(0, 0) {
                            val t = ms()
                            val a = eIO(seg(t, arrive.first, arrive.second))
                            val k = eIO(seg(t, fly.first, fly.second))
                            val restW = p.width.toFloat()
                            val restX = (w - restW) / 2f
                            val restY = h * centreY - p.height / 2f + (1f - a) * 14.dp.toPx()
                            val endS = if (anchor != null) anchor.width / restW else 1.04f
                            val endX = anchor?.left ?: (restX - restW * .02f)
                            val endY = anchor?.top ?: restY
                            val s = mixf(1f, endS, k)
                            translationX = mixf(restX, endX, k); translationY = mixf(restY, endY, k)
                            scaleX = s; scaleY = s
                            transformOrigin = TransformOrigin(0f, 0f)
                            val colour = if (anchor == null) 0f else k
                            alpha = a * (if (anchor == null) 1f - k else 1f) * (if (!restOnDark) 1f else if (light) 1f - colour else colour)
                        }
                    }
                },
            ) { LedeWordmark(restHeight, swish = true, showTag = false) }
        }
    }
    if (restOnDark) {
        Mark(light = true)
        if (anchor != null) Mark(light = false)
    } else Mark(light = false)
}
