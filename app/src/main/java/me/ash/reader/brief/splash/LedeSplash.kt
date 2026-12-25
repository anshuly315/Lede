package me.ash.reader.brief.splash

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.ash.reader.brief.brand.LogoAnchor
import me.ash.reader.brief.brand.MARK_H
import me.ash.reader.brief.brand.MARK_W
import me.ash.reader.brief.brand.MARK_X
import me.ash.reader.brief.brand.MARK_Y
import me.ash.reader.brief.brand.ledeLettersVector
import me.ash.reader.brief.brand.ledeSwishVector
import androidx.compose.ui.platform.LocalContext
import me.ash.reader.brief.looks.EinkMasthead
import me.ash.reader.brief.looks.HAND_PATH
import me.ash.reader.brief.looks.LookOpening
import me.ash.reader.brief.looks.StartStyle
import me.ash.reader.brief.looks.drawPickerShape
import me.ash.reader.brief.looks.StartupLook
import me.ash.reader.brief.ui.style.BriefStyle
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import me.ash.reader.R
import me.ash.reader.brief.ui.NewsreaderFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import me.ash.reader.brief.looks.StartupTheme

private fun seg(t: Float, from: Float, to: Float): Float = ((t - from) / (to - from)).coerceIn(0f, 1f)
private fun ease(t: Float): Float = t * t * (3f - 2f * t)
private fun easeInOut(t: Float): Float = if (t < 0.5f) 4f * t * t * t else 1f - (-2f * t + 2f).let { it * it * it } / 2f

/**
 * Lede: the opening animation, "Signal" (owner's pick, 28 Nov). A ripple spreads from the last "e",
 * the two orange curves draw out of it like a signal, "Lede" slides and settles in, the blue
 * swish sweeps underneath and "News, understood." appears. Then the mark glides up and shrinks into
 * the small logo in the Feeds top bar while the background fades away (when that logo is on screen;
 * otherwise it fades and grows slightly). Navy background on dark themes, near-white on light ones.
 */
@Composable
fun LedeSplash(onFinished: () -> Unit, modifier: Modifier = Modifier) {
    // Lede (startup v2, owner 14 Dec): the opening follows the app's design style. After an update the Night edition
    // opening plays (then What's new); otherwise Expressive plays its configurable opening, Classic plays Classic
    // Signal and E-ink shows its still masthead. "Play full screen" on the Opening animation page plays the one shown there.
    val context = LocalContext.current
    OpeningPrefs.init(context)
    BriefStyle.init(context)
    val updated = remember { BriefStyle.takeUpdated() or OpeningPrefs.takePlayUpdate() } // Lede (22 Dec): or asked for in Advanced settings
    // Lede (owner, 26 Dec: "it still plays the expressive rather than one for each"): the page asks for the opening it shows, whichever style that is.
    val asked = remember { OpeningPrefs.takeAsked() }
    when {
        asked != null -> StyleOpening(asked, OpeningPrefs.kind, onFinished, modifier, OpeningPlay.Asked)
        // Lede (owner, 22 Dec): on paper the Night opening is all motion, so nothing showed after an update; E-ink
        // prints its masthead then too.
        updated && BriefStyle.paper -> EinkMasthead(onFinished)
        updated -> LookOpening(StartupLook.Night, onFinished, modifier)
        else -> StyleOpening(StartStyle.current(), OpeningPrefs.kind, onFinished, modifier)
    }
}

/**
 * The opening of [style], the Icon one or its own. Lede (owner, 19 Dec): the Icon opening is the default; "By style"
 * (Colour & style, hold Design style, Start-up animation) brings back each style's own: Classic Signal inside its fine
 * rings, Expressive's orange ring and shapes, E-ink's masthead. In Classic the Icon opening has Signal's moment in its
 * middle (owner, 20 Dec); in E-ink it is the icon alone, in ink (owner, 24 Dec). [moment] (ms) is what a picture that
 * does not move shows; without one, the whole of it.
 */
@Composable
internal fun StyleOpening(
    style: StartStyle, kind: OpeningKind, onFinished: () -> Unit, modifier: Modifier = Modifier, play: OpeningPlay = OpeningPlay.Start, moment: Float? = null,
) {
    InStyle(style) {
        when {
            kind == OpeningKind.Icon -> IconOpening(onFinished, modifier, play, signal = style == StartStyle.Classic, paper = style == StartStyle.Eink, moment)
            style == StartStyle.Eink -> EinkMasthead(onFinished, play, moment)
            style == StartStyle.Classic -> ClassicSignal(onFinished, modifier, play, moment)
            else -> LedeOpening(onFinished, modifier, play, moment)
        }
    }
}

/** [content] in the app's own colours when [style] is the one in use; else in that style's, as light or dark as the app is now. */
@Composable
internal fun InStyle(style: StartStyle, content: @Composable () -> Unit) {
    if (style == StartStyle.current()) content()
    else StartupTheme(style, dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f, content = content)
}

/** Lede: the earlier opening, "Signal" (28 Nov): Classic's opening on later starts (startup v2). */
@Composable
private fun ClassicSignal(onFinished: () -> Unit, modifier: Modifier, play: OpeningPlay, moment: Float?) {
    DisposableEffect(Unit) {
        if (!play.picture) LogoAnchor.splashShowing = true
        onDispose { if (!play.picture) LogoAnchor.splashShowing = false }
    }
    // Lede (owner, 24 Dec): opening "By style" stays on (two seconds with the whole picture) and has the fine rings.
    val run = rememberOpeningRun(play, SIGNAL_LATER.total, whole = moment ?: (SIGNAL_LATER.tagOut - 200f)) {
        LogoAnchor.splashShowing = false
        onFinished()
    }
    ClassicSignalFrame(
        { run.clock.value }, modifier, clock = SIGNAL_LATER, rings = true, details = rememberOpeningDetails(fresh = !play.picture), lights = true,
        launchDark = run.launchDark, day = run.day, icon = { run.icon }, play = play,
    )
}

/**
 * Lede (startup v2): Classic Signal as the bridge from the first start into Feeds. [ms] runs from −[leadMs]: first
 * the page's hand disc (centre [disc], window px) glides to the curves' origin and shrinks to the orange point over
 * the fading page, then Classic Signal plays as on later starts and flies to the Feeds logo.
 */
@Composable
internal fun ClassicSignalBridge(ms: () -> Float, disc: Offset?, leadMs: Float, overApp: Boolean = true) {
    // Lede (owner, 23 Dec): only the half over Feeds hides the Feeds logo. The first half (on the Startup page) used to
    // switch it back on as it left, so the logo was already there before the wordmark landed on it.
    DisposableEffect(overApp) {
        if (overApp) LogoAnchor.splashShowing = true
        onDispose { if (overApp) LogoAnchor.splashShowing = false }
    }
    ClassicSignalFrame(ms, Modifier, disc, leadMs)
}

/**
 * One frame of Classic Signal at [ms]; before 0, the lead-in from [disc]. [clock] says when it leaves (the first
 * start keeps its approved times); [rings] draws the fine rings behind the name (later starts).
 */
@Composable
private fun ClassicSignalFrame(
    ms: () -> Float,
    modifier: Modifier,
    disc: Offset? = null,
    leadMs: Float = 0f,
    clock: SignalClock = SIGNAL_FIRST,
    rings: Boolean = false,
    /** Lede (owner, 24 Dec): the date and the two counts set under the rings (later starts); null draws none. */
    details: OpeningDetails? = null,
    /** Lede (owner, 24 Dec): the Welcome page's two coloured lights on the light page (later starts). */
    lights: Boolean = false,
    /** Lede (audit, 25 Dec): the dark colour the launch page really had under a light look, while [day] is rising; else null. */
    launchDark: Color? = null,
    /** 0 = still the launch page's colour, 1 = the opening's own page. */
    day: Float = 1f,
    /** Lede (owner, 26 Dec): the launch icon's ink; its parts then become the picture ([QuietIcon]). Null: there is no icon (the first start). */
    icon: (() -> Float)? = null,
    play: OpeningPlay = OpeningPlay.Start,
) {
    val raw = ms()
    val t = raw.coerceAtLeast(0f)
    val lead = if (leadMs > 0f) ((raw + leadMs) / leadMs).coerceIn(0f, 1f) else 1f
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val ink = if (dark) Color.White else Color(0xFF0E244D)
    val letters = remember(ink) { ledeLettersVector(ink) }
    val swish = remember { ledeSwishVector() }

    val glow = clock.glow.at(t) * (if (launchDark != null) day else 1f) // the lights come with the day, never light over dark
    val ripple = seg(t, clock.ripples, clock.ripples + RIPPLE_MS)
    val ripple2 = seg(t, clock.ripples + RIPPLE_NEXT, clock.ripples + RIPPLE_NEXT + RIPPLE_MS)
    val home = if (t >= QuietIcon.HOME) 1f else 0f // the icon's own waves have become the curves
    val inner = clock.curves?.first?.at(t) ?: home
    val outer = clock.curves?.second?.at(t) ?: home
    val word = clock.word.at(t)
    val sweep = clock.swish.at(t)
    val tag = clock.tag.at(t)
    val fly = easeInOut(seg(t, clock.flyFrom, clock.total))
    val fade = ease(seg(t, clock.fadeFrom, clock.fadeTo))

    BoxWithConstraints(modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val screenW = with(density) { maxWidth.toPx() }
        val screenH = with(density) { maxHeight.toPx() }
        val anchor = density.openingAnchor(play)
        // The mark's size and place at rest, in the middle of the screen.
        val restW = minOf(screenW * 0.62f, with(density) { 260.dp.toPx() })
        val restH = restW * MARK_H / MARK_W
        val restX = (screenW - restW) / 2f
        // Lede (owner, 24 Dec, the two figures): on a short screen the whole picture sits a little higher so that the
        // figures fit under the rings; with no room at all the opening plays without them.
        val ringMid0 = screenH / 2f + restH * 0.06f // the middle of the name and its tagline
        val ringOut = restW * RING_PART * RING_OUTER
        val lift = if (details == null) null else signalLift(
            screenH, ringMid0 - ringOut, ringMid0 + ringOut, with(density) { FIGURES_NEED.toPx() },
            if (play.picture) 0f else WindowInsets.statusBars.getTop(density).toFloat(), if (play.picture) 0f else WindowInsets.navigationBars.getBottom(density).toFloat(),
        )
        val up = lift ?: 0f
        val restY = (screenH - restH) / 2f - restH * 0.15f - up
        // Where it lands: the top bar's logo, or (no logo on screen) where it is, a little larger.
        val endW = anchor?.width ?: (restW * 1.06f)
        val endX = anchor?.left ?: (restX - restW * 0.03f)
        val endY = anchor?.top ?: (restY - restH * 0.03f)
        val w = restW + (endW - restW) * fly
        val h = w * MARK_H / MARK_W
        val x = restX + (endX - restX) * fly
        val y = restY + (endY - restY) * fly
        val markAlpha = if (anchor == null) 1f - fly else 1f

        // The background, fading away as the mark lands.
        // Starts as the system splash's flat colour (values/colors_splash.xml), so the hand-over from
        // Android's own splash has no step; the glow rises in behind the mark.
        Canvas(Modifier.fillMaxSize().graphicsLayer { alpha = (1f - fade) * ease(seg(lead, 0f, .7f)) }) {
            val own = if (dark) Color(0xFF0A1A3A) else Color(0xFFF3F6FB)
            val base = if (launchDark != null) androidx.compose.ui.graphics.lerp(launchDark, own, day) else own
            drawRect(base)
            // Lede (owner, 24 Dec: "classic own lights in classic"): the opening "By style" has the two coloured
            // lights of Classic's Welcome page (ClassicBackground in ClassicTour.kt, the same colours and sizes): a
            // cool blue one from the top right under the white glow, a warm orange one over it at the point the
            // wordmark's curves start from. Light page only, as there. They rise in with the glow and stand still.
            val lit = lights && !dark && glow > 0f
            val unit = size.width / 360f
            if (lit) softLight(Color(0xFF2D7FF9), 0.16f * glow, Offset(size.width * 1.1f, -size.height * 0.1f), 500f * unit, 420f * unit, 0.6f)
            val centre = if (dark) Color(0xFF16316B) else Color.White
            drawRect(Brush.radialGradient(listOf(centre.copy(alpha = glow), base.copy(alpha = 0f)), center = Offset(size.width / 2f, size.height * 0.4f), radius = size.maxDimension * 0.6f))
            if (lit) softLight(Color(0xFFFF8A2A), 0.22f * glow, Offset(restX + 0.8376f * restW, restY + 0.457f * restH), 380f * unit, 380f * unit, 0.6f)
        }

        // Lede (owner, 24 Dec: "that pickers circle is good maybe that can be used in first startup itself like how in
        // expressive that shape moves behind the word lede"): on the first start the Hold page's hand disc grows into
        // Pick your style's circle (the same drawing: the pale disc, its two turning rings, the slow rings going out,
        // the orange point) as it glides to the name's middle. It stands behind the name and lets go as the name
        // leaves for Feeds. Later starts have the fine rings instead.
        if (leadMs > 0f && !rings) {
            val since = raw + leadMs
            val circleInk = firstCircleInk(since, leadMs, clock)
            if (circleInk > 0f) Canvas(Modifier.fillMaxSize().graphicsLayer { alpha = circleInk }) {
                val grown = firstCircleGrown(since)
                val glide = firstCircleGlide(since)
                val to = Offset(screenW / 2f, ringMid0)
                val from = disc ?: to
                val r0 = 32.dp.toPx() // the hand disc's own size
                drawPickerShape(Offset(from.x + (to.x - from.x) * glide, from.y + (to.y - from.y) * glide), r0 + (restW * RING_PART - r0) * grown, 2f, since, dark)
            }
        }

        // Lede (owner, 26 Dec, his pick "One quiet move"): the launch icon stands in the middle, as the launch page left
        // it. Its tile opens into the rings' circle and lets its blue go; the dashed ring is then drawn along that edge.
        val iconInk = icon?.invoke() ?: 0f
        val iconSide = with(density) { LaunchIcon.SIZE_DP.dp.toPx() }
        val colours = IconColours.of(dark)
        if (iconInk > 0f && t < RING_WHOLE) Canvas(Modifier.fillMaxSize().graphicsLayer { alpha = iconInk }) {
            val open = QuietIcon.opened(t)
            val ring = restW * RING_PART * 159f / 150f // the dashed ring's own radius, as below
            val r = iconSide / 2f + (ring - iconSide / 2f) * open
            val middle = Offset(screenW / 2f, screenH / 2f + (ringMid0 - up - screenH / 2f) * open)
            val edge = outlinePath(middle.x, middle.y, r, open)
            val line = if (dark) Color.White else Color(0xFF0E244D)
            drawIconTile(colours, middle, r, edge, QuietIcon.tile(t), QuietIcon.light(t))
            if (open >= 1f) drawCircle(line.copy(alpha = .22f * (1f - signalRingDrawn(t))), ring, middle, style = Stroke(1.1f.dp.toPx()))
            else if (open > 0f) {
                val from = if (dark) colours.back else colours.tileFrom
                drawPath(edge, androidx.compose.ui.graphics.lerp(from, line, open).copy(alpha = .8f + (.22f - .8f) * open), style = Stroke((2.4f + (1.1f - 2.4f) * open).dp.toPx()))
            }
        }

        // Lede (owner, 24 Dec: "the fine rings only in the opening by style animation"): behind the name, Pick your
        // style's dashed ring is drawn round once with its orange point leading, between two hairline rings. The
        // point then travels slowly on while the picture stands; the rings let go as the name leaves for Feeds.
        if (rings) {
            val ringInk = signalRingInk(t, clock)
            val drawn = signalRingDrawn(t)
            if (ringInk > 0f && drawn > 0f) Canvas(Modifier.fillMaxSize()) {
                val r = restW * RING_PART
                val u = r / 150f
                val c = Offset(screenW / 2f, ringMid0 - up)
                val line = if (dark) Color.White else Color(0xFF0E244D)
                drawCircle(line.copy(alpha = 0.14f * ringInk * (drawn * 1.4f).coerceAtMost(1f)), r - 18f * u, c, style = Stroke(0.7f * u))
                drawCircle(line.copy(alpha = 0.10f * ringInk * (drawn * 1.6f - 0.6f).coerceAtLeast(0f)), r + 34f * u, c, style = Stroke(0.7f * u))
                val rd = r + 9f * u
                val dash = PathEffect.dashPathEffect(floatArrayOf(3f * u, wholeDashGap(2f * PI.toFloat() * rd, 3f * u, 9f * u)))
                drawArc(line.copy(alpha = 0.42f * ringInk), -90f, 360f * drawn, false, topLeft = c - Offset(rd, rd), size = Size(rd * 2f, rd * 2f), style = Stroke(1.5f * u, pathEffect = dash))
                val th = Math.toRadians((-90f + 360f * drawn + signalRingDrift(t)).toDouble())
                drawCircle(Color(0xFFF25200).copy(alpha = ringInk), 5f * u, Offset(c.x + rd * cos(th).toFloat(), c.y + rd * sin(th).toFloat()))
            }
        }

        val wDp = with(density) { w.toDp() }
        val hDp = with(density) { h.toDp() }
        Box(
            Modifier
                .offset { IntOffset(x.toInt(), y.toInt()) }
                .size(wDp, hDp)
                .graphicsLayer { alpha = markAlpha },
        ) {
            // The swish, swept in from the left.
            Image(
                swish, null,
                Modifier.fillMaxSize().drawWithContent { clipRect(right = size.width * sweep) { this@drawWithContent.drawContent() } },
            )
            // The letters, sliding and settling in.
            Image(
                letters, "Lede",
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = word
                        translationX = (1f - word) * -14.dp.toPx()
                        val sc = 0.94f + 0.06f * word
                        scaleX = sc; scaleY = sc
                    },
            )
            // The ripple and the two curves, drawn in the mark's own units.
            Canvas(Modifier.fillMaxSize()) {
                val k = size.width / MARK_W
                val o = Offset((475.57f - MARK_X) * k, (130f - MARK_Y) * k)
                for (r in floatArrayOf(ripple, ripple2)) if (r in 0.001f..0.999f) {
                    drawCircle(Color(0xFFFF7A1A).copy(alpha = 0.85f * (1f - r)), radius = 8f * k + 150f * k * ease(r), center = o, style = Stroke((5f - 3f * r) * k))
                }
                // The point the signal starts from.
                val dot = clock.dot.at(t) * (1f - clock.dotGone.at(t))
                if (dot > 0f) drawCircle(Color(0xFFF25200).copy(alpha = dot), radius = 9f * k, center = o)
                val st = Stroke(16f * k, cap = StrokeCap.Round)
                val orange = Brush.linearGradient(listOf(Color(0xFFFF931E), Color(0xFFF25200)), start = Offset((475.57f - MARK_X) * k, (58f - MARK_Y) * k), end = Offset((547.57f - MARK_X) * k, o.y))
                if (inner > 0f) drawArc(orange, -90f, 90f * inner, false, topLeft = o - Offset(40f * k, 40f * k), size = Size(80f * k, 80f * k), style = st)
                if (outer > 0f) drawArc(orange, -90f, 90f * outer, false, topLeft = o - Offset(72f * k, 72f * k), size = Size(144f * k, 144f * k), style = st)
            }
        }
        // The icon's pages and its two waves, over the name: the waves come on, slide to the name's end and turn up into
        // its curves; the pages come out a little way and draw back into the waves' point, the name coming out from
        // behind them.
        if (iconInk > 0f && t < QuietIcon.HOME) Canvas(Modifier.fillMaxSize().graphicsLayer { alpha = iconInk }) {
            val k = restW / MARK_W
            val from = iconPoint(Offset(screenW / 2f, screenH / 2f), iconSide, 58f, 41f)
            val to = Offset(restX + (475.57f - MARK_X) * k, restY + (130f - MARK_Y) * k)
            val gone = QuietIcon.gone(t)
            val at = Offset(from.x + (to.x - from.x) * gone, from.y + (to.y - from.y) * gone)
            val side = iconSide * (1f - .9f * QuietIcon.drawnBack(t))
            val u = pageUnit(side)
            // Whatever their size, the pages keep the waves' point on [at] (it is 10 right of and 14.5 above the icon's middle).
            drawIconPages(colours, Offset(at.x - 10f * u, at.y + 14.5f * u), side, QuietIcon.fan(t), if (dark) 0f else QuietIcon.edge(t), QuietIcon.pages(t))
            val iu = pageUnit(iconSide)
            fun wave(onIcon: Float, onName: Float, come: Float) {
                if (come <= 0f) return
                val r0 = onIcon * iu * (.3f + .7f * come)
                val r = r0 + (onName * k - r0) * gone
                val reach = r + (72f * k - r) * gone // both curves of the name share the outer one's colours
                drawArc(
                    Brush.linearGradient(listOf(Color(0xFFFF931E), Color(0xFFF25200)), start = Offset(at.x, at.y - reach), end = Offset(at.x + reach, at.y)),
                    startAngle = -45f - 45f * gone, sweepAngle = 90f, useCenter = false,
                    topLeft = at - Offset(r, r), size = Size(2f * r, 2f * r), alpha = come, style = Stroke(5.6f * iu + (16f * k - 5.6f * iu) * gone, cap = StrokeCap.Round),
                )
            }
            wave(10.5f, 40f, QuietIcon.inner(t))
            wave(19f, 72f, QuietIcon.outer(t))
        }
        // Lede (startup v2): the hand disc's glide into the orange point the signal starts from.
        // Lede (owner, 22 Dec, as the approved mock-up): the 64 dp disc glides for 0.9 s (100 to 1000 ms), its hand
        // fades first, it shrinks to the point from 450 ms and turns orange on the way; it lands as the ripple starts.
        val u = raw + leadMs
        if (leadMs > 0f && disc != null && u < 1000f) Canvas(Modifier.fillMaxSize()) {
            val k = restW / MARK_W
            val o = Offset(restX + (475.57f - MARK_X) * k, restY + (130f - MARK_Y) * k)
            val g = easeInOut(seg(u, 100f, 1000f))
            val shrink = ease(seg(u, 450f, 1000f))
            val c = Offset(disc.x + (o.x - disc.x) * g, disc.y + (o.y - disc.y) * g)
            val r0 = 32.dp.toPx()
            val r = r0 + (9f * k - r0) * shrink
            val tonal = if (dark) Color(0xFF1E3566) else Color(0xFFDCE7FA)
            drawCircle(androidx.compose.ui.graphics.lerp(tonal, Color(0xFFF25200), ease(seg(u, 520f, 820f))), r, c)
            val hand = 1f - ease(seg(u, 150f, 600f))
            if (hand > 0f) {
                val hk = 34.dp.toPx() / 24f * (r / r0)
                withTransform({ translate(c.x - 12f * hk, c.y - 12f * hk); scale(hk, hk, Offset.Zero) }) {
                    drawPath(HAND_PATH, if (dark) Color(0xFFE3EBFA) else Color(0xFF0E244D), alpha = hand)
                }
            }
        }
        // The tagline under the mark, gone before the mark flies.
        Text(
            "NEWS, UNDERSTOOD.",
            style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 2.sp, fontWeight = FontWeight.Medium),
            color = if (dark) Color(0xFFC9D6F2) else Color(0xFF4B5E86),
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = with(density) { (restH * 0.75f - up).toDp() })
                .graphicsLayer { alpha = tag * (1f - ease(seg(t, clock.tagOut, clock.tagOut + 250f))) },
        )
        // Lede (owner, 24 Dec, his pick B): under the rings, the date between two rules and two figures, as E-ink's
        // masthead has its date and its ears. They come in after the tagline and leave with it.
        if (details != null && lift != null) {
            val shown = clock.figures.at(t) * (1f - ease(seg(t, clock.tagOut, clock.tagOut + 250f)))
            if (shown > 0f) SignalFigures(
                details, dark,
                Modifier
                    .align(Alignment.TopCenter)
                    .offset { IntOffset(0, (ringMid0 - up + ringOut + 22.dp.toPx()).toInt()) }
                    .width(with(density) { (restW * 1.22f).toDp() })
                    .graphicsLayer { alpha = shown },
            )
        }
    }
}

/** One soft light on the page: [colour] at strength [a] in its middle [c], gone at [end] of its reach ([rx] by [ry] px). */
private fun DrawScope.softLight(colour: Color, a: Float, c: Offset, rx: Float, ry: Float, end: Float) = scale(1f, ry / rx, c) {
    drawCircle(Brush.radialGradient(0f to colour.copy(alpha = a), end to colour.copy(alpha = 0f), center = c, radius = rx), rx, c)
}

/** Room the figures need under the rings: the gap, the date, the numerals, two lines of words, the orange rule. */
private val FIGURES_NEED = 180.dp

/** [sp] that follows the reader's font size up to 1.3 times and no further, so the opening's lines keep their places. */
@Composable
private fun cappedSp(sp: Float): TextUnit {
    val scale = LocalDensity.current.fontScale
    return (sp * minOf(scale, 1.3f) / scale).sp
}

/**
 * Lede (owner, 24 Dec: "two figures"): Classic's details under its rings: the date between two hairlines, the two
 * counts as serif numerals over a line of small capitals with a hairline between them, and Classic's short orange
 * rule. A count the app does not know is left out; with neither, the date stands alone.
 */
@Composable
private fun SignalFigures(details: OpeningDetails, dark: Boolean, modifier: Modifier) {
    val ink = if (dark) Color.White else Color(0xFF0E244D)
    val soft = if (dark) Color(0xFFC9D6F2) else Color(0xFF4B5E86)
    val hair = if (dark) Color(0x33FFFFFF) else Color(0xFFC9D3E6)
    val label = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium, color = soft)
    val date = remember { openingDate(long = true).uppercase() }
    val figures = buildList {
        details.newSince?.let { add(it to stringResource(R.string.lede_t_opening_new_since)) }
        details.topicsShown?.let { add(it to pluralStringResource(R.plurals.lede_t_opening_topics_news, it)) }
    }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f).height(1.dp).background(hair))
            Text(
                date, style = label.copy(fontSize = cappedSp(11f), letterSpacing = 2.3.sp),
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 12.dp),
            )
            Box(Modifier.weight(1f).height(1.dp).background(hair))
        }
        if (figures.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Row(Modifier.height(IntrinsicSize.Min)) {
                figures.forEachIndexed { i, (n, words) ->
                    if (i > 0) Box(Modifier.padding(top = 8.dp, bottom = 2.dp).width(1.dp).fillMaxHeight().background(hair))
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$n", style = TextStyle(fontFamily = NewsreaderFontFamily, fontWeight = FontWeight.SemiBold, fontSize = cappedSp(38f), color = ink), maxLines = 1)
                        Text(
                            words, style = label.copy(fontSize = cappedSp(10f), letterSpacing = 1.6.sp, lineHeight = cappedSp(14f)),
                            textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 14.dp),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Box(Modifier.size(40.dp, 3.dp).background(Color(0xFFF25200), RoundedCornerShape(2.dp)))
    }
}
