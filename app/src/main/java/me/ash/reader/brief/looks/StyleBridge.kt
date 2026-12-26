package me.ash.reader.brief.looks

import me.ash.reader.ui.ext.currentAccountId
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import me.ash.reader.brief.ui.GoogleSansFontFamily
import me.ash.reader.brief.ui.NewsreaderFontFamily
import kotlin.math.hypot
import me.ash.reader.brief.backup.ledePrefs
import android.content.Context
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import dagger.hilt.android.EntryPointAccessors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import me.ash.reader.brief.brand.MAST_RATIO
import me.ash.reader.brief.feeds.NewSinceRefresh
import me.ash.reader.brief.list.OlderCountDependencies
import me.ash.reader.brief.splash.ClassicSignalBridge
import me.ash.reader.brief.splash.EinkIcon
import me.ash.reader.brief.splash.LOOP_REST_MS
import me.ash.reader.brief.splash.LaunchIcon
import me.ash.reader.brief.splash.OpeningPlay
import me.ash.reader.brief.ui.LedeText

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
    StartStyle.Expressive -> 3500f // Lede (owner, 15 Dec): the approved mock-up's timing (was 2100)
    StartStyle.Eink -> EINK_SPLIT
}

/** And where it ends. */
internal fun StartStyle.bridgeEnd(): Float = when (this) {
    StartStyle.Classic -> CLASSIC_LEAD + 2950f
    StartStyle.Expressive -> 4400f // (was 3150)
    StartStyle.Eink -> EINK_SPLIT + EINK_FADE
}

/** Classic: the hand disc's glide to the curves' origin before Classic Signal starts. */
internal const val CLASSIC_LEAD = 830f // Lede (owner, 22 Dec): the approved mock-up's (was 500): the curves start at 1050 ms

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
        if (style == StartStyle.Eink) {
            // Lede (owner, 23 Dec): E-ink keeps real time: its page prints, stays, and fades softly (nothing moves).
            clock.fadeTo(until, (until - from).toInt())
        } else if (still) {
            // No animations: steps, no motion.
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
        StartStyle.Eink -> EinkBridge({ clock.value }, overApp = from > 0f)
        StartStyle.Classic -> StartupTheme(StartStyle.Classic) { ClassicSignalBridge({ clock.value - CLASSIC_LEAD }, start, CLASSIC_LEAD, overApp = from > 0f) }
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
                // Lede (owner, 15 Dec): the approved mock-up's timing and sizes: glide 150-1350 ms, one loop to
                // 3500 ms, the lens 3500-4300 ms; the shape grows from 144 to 250 dp, centred just below the wordmark.
                val glide = eIO(seg(t, 150f, 1350f))
                val loop = eIO(seg(t, 1350f, 3500f))
                val lens = eIO(seg(t, 3500f, 4300f))
                // The app grows to full size under the lens.
                if (overApp) OpeningApp.scale = mixf(.92f, 1f, lens)
                val from = start ?: Offset(w / 2f, h * .2f)
                // Lede (owner, 22 Dec): the mock-up's placement: the shape and the wordmark share one centre (.482 of
                // the height); in the lens the shape grows on and fades late, as it did there.
                val c = Offset(mixf(from.x, w / 2f, glide), mixf(from.y, h * .482f, glide))
                val r = mixf(mixf(144f * .36f, 250f * .36f, glide), 1500f * .36f, lens) * d
                val hole = if (lens > 0f) mixf(250f * .36f * d * .9f, hypot(w, h), lens) else 0f
                // The soft page, the lens cut out of it.
                val holePath = Path().apply { if (hole > 0f) addOval(Rect(c, hole)) }
                clipPath(holePath, ClipOp.Difference) {
                    drawSky(dark, alpha = if (overApp) 1f else seg(t, 0f, 300f))
                }
                // The shape: one loop of forms and colours, from the Hold page's pair.
                drawExpressiveShape(c, r, tourClock + t, colours = loopColours(loop), alpha = 1f - seg(t, 3750f, 4300f), extra = loop) // (owner, 23 Dec) the two small shapes come to the middle with it
            }
            // The wordmark: in the middle over the shape, then onto the Feeds logo.
            val anchor = if (overApp && !LogoAnchor.away) LogoAnchor.bounds else null
            // It comes from the tour's small mark at the top left and grows to 223 dp wide, centred on the shape.
            val topPx = WindowInsets.statusBars.getTop(LocalDensity.current).toFloat()
            val dd = LocalDensity.current.density
            FlyingWordmark(ms, w, h, anchor, arrive = 250f to 1350f, fly = 3500f to 4300f, centreY = .482f, restOnDark = dark, restHeight = 90.dp, arriveFrom = Offset(22f * dd, topPx + 28f * dd) to 32f * dd)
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
internal fun FlyingWordmark(ms: () -> Float, w: Float, h: Float, anchor: Rect?, arrive: Pair<Float, Float>, fly: Pair<Float, Float>, centreY: Float, restOnDark: Boolean, restHeight: Dp = 60.dp, arriveFrom: Pair<Offset, Float>? = null) {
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
                            val restY0 = h * centreY - p.height / 2f
                            // [arriveFrom]: where it starts (left and top, px) and its height there; else it rises in.
                            val s0 = arriveFrom?.let { it.second / p.height } ?: 1f
                            val restS = mixf(s0, 1f, a)
                            val restXa = arriveFrom?.let { mixf(it.first.x, restX, a) } ?: restX
                            val restY = arriveFrom?.let { mixf(it.first.y, restY0, a) } ?: (restY0 + (1f - a) * 14.dp.toPx())
                            val endS = if (anchor != null) anchor.width / restW else 1.04f
                            val endX = anchor?.left ?: (restXa - restW * .02f)
                            val endY = anchor?.top ?: restY
                            val s = mixf(restS, endS, k)
                            translationX = mixf(restXa, endX, k); translationY = mixf(restY, endY, k)
                            scaleX = s; scaleY = s
                            transformOrigin = TransformOrigin(0f, 0f)
                            val colour = if (anchor == null) 0f else k
                            alpha = (if (arriveFrom != null) 1f else a) * (if (anchor == null) 1f - k else 1f) * (if (!restOnDark) 1f else if (light) 1f - colour else colour)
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

// ---- E-ink ----

// Lede (owner, 23 Dec, the "soft fade" he picked): E-ink changes pages with a calm fade through paper, no flicker and
// no movement. The ending's paper page prints all the way, stays a moment, and only then gives way to Feeds.
private const val EINK_FADE = 700f
/** The ending: the page fades in to 500, prints 600-2200, stays to here, then fades out over Feeds. */
private const val EINK_SPLIT = 3700f // Lede (owner, 23 Dec): a good second with the whole page there (two felt long)
/** Later starts: the masthead prints to 1750 ms, stays to here, then fades. */
private const val MAST_HOLD = 4000f // (owner, 23 Dec) a good two seconds with the whole masthead there (was one)

/**
 * The end of the E-ink first start, as the approved mock-up (owner, 23 Dec: the plain page before was not it): a
 * framed paper page, 316 x 500 on the mock-up's grid. Lede, in navy with its orange curves, comes from the tour's
 * header to the page's masthead beside the sun; the page then sets itself piece by piece (the rules, the date line,
 * the hatched pictures and every line of both columns); it stays about two seconds whole, then fades, and Lede goes
 * to the top of Feeds.
 */
@Composable
private fun EinkBridge(ms: () -> Float, overApp: Boolean) {
    DisposableEffect(overApp) {
        if (overApp) LogoAnchor.splashShowing = true
        onDispose { if (overApp) LogoAnchor.splashShowing = false }
    }
    StartupTheme(StartStyle.Eink) {
        val scheme = MaterialTheme.colorScheme
        val ink = scheme.onSurface
        val dark = startupDark()
        val density = LocalDensity.current
        val top = WindowInsets.statusBars.getTop(density).toFloat()
        val letters = remember(dark) { me.ash.reader.brief.brand.ledeMastLetters(if (dark) WarmWhite else Navy) }
        val waves = remember { me.ash.reader.brief.brand.ledeMastWaves(null) }
        val anchor = if (overApp && !LogoAnchor.away) LogoAnchor.bounds else null
        val date = remember { SimpleDateFormat("EEEE d MMMM", Locale.getDefault()).format(Date()).uppercase() }
        // Each piece's ink: faint, then set, 50 ms after the one before (30 pieces), from 300 ms in.
        fun pieceAlpha(i: Int): Float = .1f + .8f * eIO(seg(ms() - 300f, 200f + i * 50f, 380f + i * 50f))
        fun page(): Float = seg(ms(), 0f, 600f) * (1f - seg(ms(), EINK_SPLIT, EINK_SPLIT + EINK_FADE))
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val w = constraints.maxWidth.toFloat()
            val h = constraints.maxHeight.toFloat()
            val u = minOf(w / 360f, (h - top) / 756f)
            val px = (w - 316f * u) / 2f
            val py = top + (h - top - 500f * u) * .45f
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = page() }.background(scheme.surface))
            Canvas(Modifier.fillMaxSize().graphicsLayer { alpha = page() }) {
                drawRect(ink, Offset(px, py), Size(316f * u, 500f * u), style = Stroke(1.5f * u))
                val x = px + 16f * u
                val iw = 284f * u
                // The masthead's sun (Lede is the flying wordmark), the heavy double rule, the hairline under the date.
                drawPaperSun(Offset(x + 11f * u, py + 16f * u + 8f * u), 100f * u, ink.copy(alpha = pieceAlpha(0)))
                val ry = py + 16f * u + 66f * u + 8f * u
                drawRect(ink.copy(alpha = pieceAlpha(1)), Offset(x, ry), Size(iw, 4f * u))
                drawRect(ink.copy(alpha = pieceAlpha(1)), Offset(x, ry + 9f * u), Size(iw, 1.5f * u))
                val dy = ry + 10.5f * u + 6f * u + 17f * u
                drawRect(ink.copy(alpha = pieceAlpha(3)), Offset(x, dy), Size(iw, 1f * u))
                val gy = dy + 13f * u
                drawPlateBody(x, gy, iw, py + 500f * u - 18f * u - gy, u, big = true, ink = ink, first = 4, alphaOf = ::pieceAlpha)
            }
            // The date line.
            Row(
                Modifier.layout { m, c ->
                    val p = m.measure(Constraints.fixedWidth((284f * u).toInt()))
                    layout(c.maxWidth, c.maxHeight) { p.place((px + 16f * u).toInt(), (py + (16f + 66f + 8f + 10.5f + 6f + 2f) * u).toInt()) }
                }.graphicsLayer { alpha = page() * pieceAlpha(2) },
            ) {
                val st = edLabel.copy(fontSize = 9.5.sp, letterSpacing = 1.2.sp)
                Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_no_1), style = st, color = ink, maxLines = 1)
                Spacer(Modifier.weight(1f))
                Text(date, style = st, color = ink, maxLines = 1)
                Spacer(Modifier.weight(1f))
                Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_your_edition), style = st, color = ink, maxLines = 1)
            }
            // Lede: from the tour's header to the masthead (0-1 s), and at the end onto the Feeds logo.
            Box(
                Modifier.layout { m, c ->
                    val mw = (150f * u).toInt()
                    val p = m.measure(Constraints.fixed(mw, (mw / MAST_RATIO).toInt()))
                    layout(c.maxWidth, c.maxHeight) {
                        p.placeWithLayer(0, 0) {
                            val t = ms()
                            val a = eIO(seg(t, 0f, 1000f))
                            val k = eIO(seg(t, EINK_SPLIT, EINK_SPLIT + EINK_FADE))
                            val restX = px + (16f + 11f + 112f) * u
                            val restY = py + 16f * u + (66f * u - p.height) / 2f
                            val s0 = 26.dp.toPx() / p.height
                            var x = mixf(22.dp.toPx(), restX, a)
                            var y = mixf(top + 17.dp.toPx(), restY, a)
                            var s = mixf(s0, 1f, a)
                            if (anchor != null) { x = mixf(x, anchor.left, k); y = mixf(y, anchor.top, k); s = mixf(s, anchor.width / p.width, k) }
                            transformOrigin = TransformOrigin(0f, 0f)
                            translationX = x; translationY = y; scaleX = s; scaleY = s
                            alpha = if (anchor != null) 1f else 1f - k
                        }
                    }
                },
            ) {
                Image(letters, "Lede", Modifier.matchParentSize())
                Image(waves, null, Modifier.matchParentSize())
            }
        }
    }
}

private val edLabel = TextStyle(fontFamily = GoogleSansFontFamily, fontWeight = FontWeight.Medium, fontSize = LedeText.Floor, letterSpacing = .10.em)

/** Whether a part of the masthead has printed by now (parts appear whole, one after another). */
private fun Modifier.printedAt(at: () -> Float, from: Float): Modifier = graphicsLayer { alpha = if (at() >= from) 1f else 0f }

/**
 * A paper front page: the sun and Lede masthead, a double rule with a date line, and (optionally) columns, which
 * print from the top down as [print] goes 0..1. With [vol] it is the later-start masthead, whose parts print one
 * after another on [at] (ms): rules, Lede's letters in eight steps, its curves, the ears, the sun and date, the tagline.
 */
@Composable
internal fun PaperEdition(
    top: @Composable () -> Unit,
    topRight: @Composable () -> Unit,
    columns: Boolean,
    ears: Pair<Triple<String, String, String>?, Triple<String, String, String>?> = null to null,
    vol: String? = null,
    print: () -> Float = { 1f },
    at: () -> Float = { 1e9f },
    /** Lede (owner, 24 Dec): the icon, in ink, travels at the head of the name as it prints, and is gone when the name is whole. */
    headIcon: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val ink = scheme.onSurface
    val dark = startupDark()
    val date = remember(vol) { SimpleDateFormat(if (vol == null) "EEE d MMM" else "EEEE d MMMM yyyy", Locale.getDefault()).format(Date()).uppercase() }
    Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 22.dp, vertical = 24.dp).widthIn(max = 560.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (vol != null) {
            Spacer(Modifier.weight(.42f)) // the masthead sits a little above the middle, as in the mock-up
            Row(Modifier.fillMaxWidth().printedAt(at, 100f)) {
                Text(vol, style = edLabel, color = ink)
                Spacer(Modifier.weight(1f))
                Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_est_2026), style = edLabel, color = ink)
            }
            Spacer(Modifier.height(6.dp))
            Box(Modifier.fillMaxWidth().height(4.dp).printedAt(at, 100f).background(ink))
            Spacer(Modifier.height(16.dp))
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Ear(ears.first, Modifier.weight(1f).printedAt(at, 1250f))
            if (vol == null) {
                Canvas(Modifier.size(54.dp, 32.dp)) { drawWoodcutSun(Offset(size.width / 2f, size.height * .95f), size.height * .7f, ink, 1.2f.dp.toPx()) }
                Spacer(Modifier.width(8.dp))
                LedeWordmark(54.dp, swish = true, showTag = false)
            } else {
                // The chosen masthead: Lede in its own colours (navy letters, orange curves; ink-light letters at night).
                // The letters run off the press in eight steps, then the curves come.
                val letters = remember(dark) { me.ash.reader.brief.brand.ledeMastLetters(if (dark) WarmWhite else Navy) }
                val waves = remember { me.ash.reader.brief.brand.ledeMastWaves(null) }
                Box(Modifier.padding(horizontal = 8.dp).height(46.dp).aspectRatio(MAST_RATIO)) {
                    Image(letters, "Lede", Modifier.matchParentSize().drawWithContent {
                        val q = kotlin.math.floor(seg(at(), 250f, 950f) * 8f) / 8f
                        if (q >= 1f) drawContent() else if (q > 0f) clipRect(right = size.width * .84f * q) { this@drawWithContent.drawContent() }
                    })
                    Image(waves, null, Modifier.matchParentSize().graphicsLayer { alpha = seg(at(), 950f, 1450f) })
                    if (headIcon) {
                        val paperColour = scheme.surface
                        Canvas(Modifier.matchParentSize()) {
                            val a = at()
                            if (a < 0f || a >= 950f) return@Canvas
                            val q = kotlin.math.floor(seg(a, 250f, 950f) * 8f) / 8f
                            val side = size.height * 1.5f
                            with(EinkIcon) { draw(Offset(size.width * .84f * q + side * .56f, size.height / 2f), side, dark, 5, ink, paperColour) }
                        }
                    }
                }
            }
            Ear(ears.second, Modifier.weight(1f).printedAt(at, 1250f))
        }
        if (vol != null) {
            Spacer(Modifier.height(6.dp))
            Canvas(Modifier.size(64.dp, 32.dp).printedAt(at, 1500f)) { drawPaperSun(Offset.Zero, size.width, ink) }
        }
        Spacer(Modifier.height(10.dp))
        Column(Modifier.printedAt(at, 100f)) { EinkDoubleRule() }
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp).printedAt(at, 1500f)) {
            top()
            if (vol == null) Spacer(Modifier.weight(1f))
            Text(date, style = edLabel, color = ink, maxLines = 1)
            Spacer(Modifier.weight(1f))
            topRight()
        }
        Box(Modifier.fillMaxWidth().height(1.dp).printedAt(at, 100f).background(ink))
        if (columns) {
            Spacer(Modifier.height(16.dp))
            Canvas(Modifier.fillMaxWidth().weight(1f)) {
                val w = size.width; val h = size.height
                // Printed from the top down, a band at a time.
                val q = kotlin.math.floor(print() * 16f) / 16f
                if (q > 0f) clipRect(bottom = h * q) {
                    drawHatch(Rect(0f, 0f, w * .55f, h * .4f), ink, 5.dp.toPx())
                    var y = 0f
                    while (y < h * .4f) { drawRect(ink.copy(alpha = .7f), Offset(w * .6f, y), Size(w * .4f, 1.dp.toPx())); y += 7.dp.toPx() }
                    drawRect(ink, Offset(w / 2f - .5.dp.toPx(), h * .46f), Size(1.dp.toPx(), h * .54f))
                    y = h * .46f
                    while (y < h) {
                        drawRect(ink.copy(alpha = .7f), Offset(0f, y), Size(w * .46f, 1.dp.toPx()))
                        drawRect(ink.copy(alpha = .7f), Offset(w * .54f, y), Size(w * .46f, 1.dp.toPx()))
                        y += 7.dp.toPx()
                    }
                }
            }
        } else {
            Spacer(Modifier.height(18.dp))
            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_news_understood_2), style = TextStyle(fontFamily = NewsreaderFontFamily, fontStyle = FontStyle.Italic, fontSize = 17.sp), color = ink, modifier = Modifier.printedAt(at, 1750f))
            Spacer(Modifier.weight(.58f))
        }
    }
}

/** An ear beside the masthead: a small ruled box with a label, a bold number and what it counts. */
@Composable
private fun Ear(parts: Triple<String, String, String>?, modifier: Modifier) {
    val ink = MaterialTheme.colorScheme.onSurface
    Box(modifier) {
        if (parts != null) Column(
            Modifier.fillMaxWidth().border(1.dp, ink).padding(horizontal = 4.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val small = edLabel.copy(lineHeight = 13.sp)
            Text(parts.first.uppercase(), style = small, color = ink, textAlign = TextAlign.Center)
            Text(parts.second, style = TextStyle(fontFamily = NewsreaderFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 19.sp), color = ink)
            Text(parts.third.uppercase(), style = small, color = ink, textAlign = TextAlign.Center)
        }
    }
}

/**
 * Later starts (and the start after an update) in E-ink: the masthead prints (Vol. I · No. N / Est. 2026 and the heavy
 * rule, Lede's letters in steps, its orange curves, the two ears, the woodcut sun and the date, "News, understood.").
 * Lede (owner, 23 Dec): the whole masthead is there and stays about a second before it fades softly to Feeds.
 */
@Composable
internal fun EinkMasthead(onFinished: () -> Unit, play: OpeningPlay = OpeningPlay.Start, moment: Float? = null) {
    val context = LocalContext.current
    val number = remember { if (play.picture) EinkEdition.now(context) else EinkEdition.next(context) } // a picture of it is no new edition
    // Lede (owner, 26 Dec): on the app lock's page the ears stay empty: the counts are for whoever has unlocked.
    val quiet = me.ash.reader.brief.splash.LocalOpeningQuiet.current
    // Lede (owner, 15 Dec: as the approved mock-up): the left ear shows the last refresh's count when there is one.
    remember {
        NewSinceRefresh.init(context)
        EinkEdition.newSinceLast = runCatching { NewSinceRefresh.of(context.currentAccountId) }.getOrNull()
        EinkEdition.recallTopics(context)
        0
    }
    // Lede (owner, 24 Dec: "supposed to have that another box on the right like the image"): the right ear never got
    // its number, so it never showed. Counted afresh here; the ears print at 1.25 s, long after this has answered.
    if (!play.picture) LaunchedEffect(Unit) { EinkEdition.countTopics(context) }
    // Lede (owner, 24 Dec: "the masthead opening with that icon thing can be the opening animation by style"): before
    // the masthead prints, the icon stands in the middle. From the launch screen it loses its blue with the page in
    // one hard step; then it is printed in ink in four steps. It then steps up and leads the name as the print head.
    val fromLaunch = remember { play == OpeningPlay.Start && LaunchIcon.take(asItStands = true) }
    val launchLead = if (fromLaunch) 500f else 0f
    val lead = launchLead + 900f
    val total = lead + MAST_HOLD + EINK_FADE
    // Lede (owner, 26 Dec): on the Opening animation page it prints again and again, or stands there whole.
    val still = play == OpeningPlay.Still || (play == OpeningPlay.Loop && LedeMotion.switchedOff)
    val clock = remember { Animatable(if (still) moment ?: (lead + MAST_HOLD) else 0f) }
    // No tip bubble points at Feeds while the masthead is over it.
    DisposableEffect(Unit) { if (!play.picture) EinkEdition.showing = true; onDispose { if (!play.picture) EinkEdition.showing = false } }
    LaunchedEffect(Unit) {
        if (still) return@LaunchedEffect
        withFrameNanos { }
        while (play == OpeningPlay.Loop) {
            clock.snapTo(0f)
            clock.fadeTo(total, total.toInt(), maxStepMs = 50f)
            delay(LOOP_REST_MS)
        }
        // Started from the launch screen, the clock waits until that screen is off (two seconds at most).
        if (fromLaunch) kotlinx.coroutines.withTimeoutOrNull(2000L) { while (!LaunchIcon.lifted) withFrameNanos { } }
        clock.fadeTo(total, total.toInt(), maxStepMs = 50f) // no step is leapt over on a slow start
        onFinished()
    }
    StartupScale {
        StartupTheme(StartStyle.Eink) {
            val scheme = MaterialTheme.colorScheme
            if (!play.picture) LookSystemBars(!startupDark())
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = 1f - seg(clock.value, lead + MAST_HOLD, lead + MAST_HOLD + EINK_FADE) }.background(scheme.surface)) {
                PaperEdition(
                    top = { },
                    topRight = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_your_edition), style = edLabel, color = scheme.onSurface) },
                    columns = false,
                    ears = if (quiet) null to null else EinkEdition.ears,
                    vol = "VOL. I · NO. $number",
                    at = { clock.value - lead },
                    headIcon = true,
                )
                val dark = startupDark()
                // The launch screen's icon is 132 real dp, whatever the startup scale; on a picture it is as small as the rest.
                val realDensity = if (play.picture) LocalDensity.current.density else context.resources.displayMetrics.density
                Canvas(Modifier.fillMaxSize()) {
                    val t = clock.value
                    if (t >= lead) return@Canvas
                    val launch = LaunchIcon.pageColour(dark) // the same rule as the icon opening
                    if (t < launchLead) drawRect(if (t < launchLead / 2f) launch else androidx.compose.ui.graphics.lerp(launch, scheme.surface, 0.5f))
                    val b = t - launchLead
                    val stage = when { t < launchLead / 2f -> 0; t < launchLead -> 1; b >= 600f -> 5; b >= 400f -> 4; b >= 200f -> 3; else -> 2 }
                    with(EinkIcon) { draw(Offset(size.width / 2f, size.height / 2f), LaunchIcon.SIZE_DP * realDensity, dark, stage, scheme.onSurface, scheme.surface) }
                }
            }
        }
    }
}

/** The E-ink masthead's edition number (one per start) and its ears' counts, when the app knows them. */
internal object EinkEdition {
    /** Set by the app when it knows them; an ear is hidden while its count is unknown. */
    @Volatile var newSinceLast: Int? = null
    /** Folders with unread news from the last day ("News in N of your topics"). */
    var topics by androidx.compose.runtime.mutableStateOf<Int?>(null)
    /** True while the masthead is on screen (tips wait for it). */
    var showing by androidx.compose.runtime.mutableStateOf(false)

    val ears: Pair<Triple<String, String, String>?, Triple<String, String, String>?>
        get() = newSinceLast?.let { Triple("Today", "$it", "new since you last read") } to topics?.takeIf { it > 0 }?.let { Triple("News in", "$it", "of your topics") } // nothing new anywhere: no box

    /** The count from the last start, so the ear has a number at once. */
    fun recallTopics(context: Context) {
        if (topics != null) return
        topics = runCatching { context.applicationContext.ledePrefs("lede_opening").getInt("eink_topics", -1) }.getOrNull()?.takeIf { it >= 0 }
    }

    /** Counts it again from the articles (read only) and keeps it for the next start. */
    suspend fun countTopics(context: Context) {
        val app = context.applicationContext
        val n = kotlinx.coroutines.withContext(Dispatchers.IO) {
            runCatching {
                val dao = EntryPointAccessors.fromApplication(app, OlderCountDependencies::class.java).articleDao()
                dao.countGroupsWithNews(app.currentAccountId, Date(System.currentTimeMillis() - 24 * 60 * 60 * 1000L))
                    .also { app.ledePrefs("lede_opening").edit().putInt("eink_topics", it).apply() }
            }.getOrNull()
        } ?: return
        topics = n
    }

    /** The edition printed last. */
    fun now(context: Context): Int = context.applicationContext.ledePrefs("lede_opening").getInt("eink_edition", 0).coerceAtLeast(1)

    fun next(context: Context): Int {
        val p = context.applicationContext.ledePrefs("lede_opening")
        val n = p.getInt("eink_edition", 0) + 1
        p.edit().putInt("eink_edition", n).apply()
        return n
    }
}
