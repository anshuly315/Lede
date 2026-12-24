package me.ash.reader.brief.splash

import androidx.compose.animation.core.Animatable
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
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
import me.ash.reader.brief.looks.playHeld
import kotlinx.coroutines.launch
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

private fun seg(t: Float, from: Float, to: Float): Float = ((t - from) / (to - from)).coerceIn(0f, 1f)
private fun ease(t: Float): Float = t * t * (3f - 2f * t)
/** Ease out with a little overshoot, for the pop. */
private fun easeInOut(t: Float): Float = if (t < 0.5f) 4f * t * t * t else 1f - (-2f * t + 2f).let { it * it * it } / 2f
private fun pop(t: Float): Float { val c = 1.7f; val x = t - 1f; return 1f + (c + 1f) * x * x * x + c * x * x }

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
    // Signal and E-ink shows its still masthead. Play full screen in Advanced settings plays the Expressive one.
    val context = LocalContext.current
    OpeningPrefs.init(context)
    BriefStyle.init(context)
    val updated = remember { BriefStyle.takeUpdated() or OpeningPrefs.takePlayUpdate() } // Lede (22 Dec): or asked for in Advanced settings
    val expressiveOnly = remember { OpeningPrefs.takePlayExpressive() }
    // Lede (owner, 19 Dec): the Icon opening is the default for Expressive and Classic; "By style" (Advanced settings →
    // Motion → Opening animation) brings back each style's own. E-ink keeps its still masthead (no motion on paper).
    val icon = OpeningPrefs.kind == OpeningKind.Icon
    when {
        expressiveOnly -> if (icon) IconOpening(onFinished, modifier) else LedeOpening(onFinished, modifier)
        // Lede (owner, 22 Dec): on paper the Night opening is all motion, so nothing showed after an update; E-ink
        // prints its masthead then too.
        updated && BriefStyle.paper -> EinkMasthead(onFinished)
        updated -> LookOpening(StartupLook.Night, onFinished, modifier)
        else -> when (StartStyle.current()) {
            // Lede (owner, 24 Dec): E-ink has the Icon opening too (the icon alone, in ink); "By style" is its masthead, the icon leading the name.
            StartStyle.Eink -> if (icon) IconOpening(onFinished, modifier, paper = true) else EinkMasthead(onFinished)
            StartStyle.Classic -> if (icon) IconOpening(onFinished, modifier, signal = true) else ClassicSignal(onFinished, modifier) // Lede (owner, 20 Dec): Classic's Icon opening has Signal's moment in the middle
            StartStyle.Expressive -> if (icon) IconOpening(onFinished, modifier) else LedeOpening(onFinished, modifier)
        }
    }
}

/** Lede: the earlier opening, "Signal" (28 Nov): Classic's opening on later starts (startup v2). */
@Composable
private fun ClassicSignal(onFinished: () -> Unit, modifier: Modifier = Modifier) {
    val ms = remember { Animatable(0f) }
    val fromLaunch = remember { LaunchIcon.take() }
    // Lede (audit, 25 Dec): where the launch page was dark under a light look (the owner's phone in night mode), the
    // page starts on that dark colour and turns to its own as the launch page lifts, as the other openings do
    // ([LaunchIcon.darkStart]). Without it the page went from dark to grey in a single frame.
    val lookIsDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val dayIn = remember { Animatable(if (fromLaunch) 0f else 1f) }
    val launchDark = if (fromLaunch && dayIn.value < 1f) LaunchIcon.darkStart(lookIsDark) else null
    DisposableEffect(Unit) {
        LogoAnchor.splashShowing = true
        onDispose { LogoAnchor.splashShowing = false }
    }
    LaunchedEffect(Unit) {
        // Let the app's own first, heavy frames pass before the clock starts: started at once,
        // the opening ripple and curves were spent on dropped frames and the start looked laggy.
        withFrameNanos { }
        withFrameNanos { }
        // Lede (audit, 25 Dec): as Expressive's, it waits until the launch page has faded away (two seconds at most)
        // instead of running under it, and a late frame at its start counts as 50 ms at most.
        if (fromLaunch) kotlinx.coroutines.withTimeoutOrNull(2000L) { while (!LaunchIcon.lifted) withFrameNanos { } }
        if (fromLaunch) launch { dayIn.playHeld(1f, LaunchIcon.DAY_MS, heldMs = LaunchIcon.DAY_MS, maxStepMs = LaunchIcon.DAY_STEP_MS, budgetMs = LaunchIcon.DAY_WAITS_MS) }
        // Lede (owner, 24 Dec): opening "By style" stays on (two seconds with the whole picture) and has the fine rings.
        ms.playHeld(SIGNAL_LATER.total, SIGNAL_LATER.total, me.ash.reader.brief.ui.style.LedeMotion.factor)
        LogoAnchor.splashShowing = false
        onFinished()
    }
    ClassicSignalFrame(
        { ms.value }, modifier, clock = SIGNAL_LATER, rings = true, details = rememberOpeningDetails(), lights = true,
        launchDark = launchDark, day = ease(dayIn.value),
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
) {
    val raw = ms()
    val t = raw.coerceAtLeast(0f)
    val lead = if (leadMs > 0f) ((raw + leadMs) / leadMs).coerceIn(0f, 1f) else 1f
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val ink = if (dark) Color.White else Color(0xFF0E244D)
    val letters = remember(ink) { ledeLettersVector(ink) }
    val swish = remember { ledeSwishVector() }

    val glow = ease(seg(t, 0f, 450f)) * (if (launchDark != null) day else 1f) // the lights come with the day, never light over dark
    val ripple = seg(t, 120f, 1000f)
    val ripple2 = seg(t, 380f, 1260f)
    val inner = ease(seg(t, 220f, 620f))
    val outer = ease(seg(t, 380f, 800f))
    val word = seg(t, 620f, 1120f)
    val sweep = ease(seg(t, 900f, 1400f))
    val tag = ease(seg(t, 1150f, 1550f))
    val fly = easeInOut(seg(t, clock.flyFrom, clock.total))
    val fade = ease(seg(t, clock.fadeFrom, clock.fadeTo))
    val anchor = if (LogoAnchor.away) null else LogoAnchor.bounds

    BoxWithConstraints(modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val screenW = with(density) { maxWidth.toPx() }
        val screenH = with(density) { maxHeight.toPx() }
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
            WindowInsets.statusBars.getTop(density).toFloat(), WindowInsets.navigationBars.getBottom(density).toFloat(),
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
            val wordE = ease(word)
            Image(
                letters, "Lede",
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = wordE
                        translationX = (1f - wordE) * -14.dp.toPx()
                        val sc = 0.94f + 0.06f * wordE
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
                val dot = ease(seg(t, 60f, 300f)) * (1f - ease(seg(t, 700f, 1000f)))
                if (dot > 0f) drawCircle(Color(0xFFF25200).copy(alpha = dot), radius = 9f * k, center = o)
                val st = Stroke(16f * k, cap = StrokeCap.Round)
                val orange = Brush.linearGradient(listOf(Color(0xFFFF931E), Color(0xFFF25200)), start = Offset((475.57f - MARK_X) * k, (58f - MARK_Y) * k), end = Offset((547.57f - MARK_X) * k, o.y))
                if (inner > 0f) drawArc(orange, -90f, 90f * inner, false, topLeft = o - Offset(40f * k, 40f * k), size = Size(80f * k, 80f * k), style = st)
                if (outer > 0f) drawArc(orange, -90f, 90f * outer, false, topLeft = o - Offset(72f * k, 72f * k), size = Size(144f * k, 144f * k), style = st)
            }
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
            val shown = ease(seg(t, 1300f, 1750f)) * (1f - ease(seg(t, clock.tagOut, clock.tagOut + 250f)))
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
