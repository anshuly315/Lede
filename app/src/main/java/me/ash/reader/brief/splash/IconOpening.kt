package me.ash.reader.brief.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import me.ash.reader.brief.brand.LogoAnchor
import me.ash.reader.brief.brand.MARK_H
import me.ash.reader.brief.brand.MARK_W
import me.ash.reader.brief.brand.MARK_X
import me.ash.reader.brief.brand.MARK_Y
import me.ash.reader.brief.brand.ledeLettersVector
import me.ash.reader.brief.brand.ledeSwishVector
import me.ash.reader.brief.looks.fadeTo
import me.ash.reader.brief.looks.playHeld
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextAlign

private const val ICON_MS = 2350f
private const val ICON_SIGNAL_MS = 2600f
/** E-ink: the launch page's two hard steps to paper (only on a cold start), then the icon's own time. */
private const val EINK_LEAD_MS = 300f
private const val EINK_ICON_MS = 2050f
private fun seg(t: Float, from: Float, to: Float): Float = ((t - from) / (to - from)).coerceIn(0f, 1f)
private fun ease(t: Float): Float = t * t * (3f - 2f * t)
private fun easeOut(t: Float): Float = 1f - (1f - t) * (1f - t) * (1f - t)
private fun easeInOut(t: Float): Float = if (t < 0.5f) 4f * t * t * t else 1f - (-2f * t + 2f).let { it * it * it } / 2f
private fun pop(t: Float): Float { val c = 1.7f; val x = t - 1f; return 1f + (c + 1f) * x * x * x + c * x * x }
private fun mix(a: Float, b: Float, k: Float): Float = a + (b - a) * k

/**
 * Lede (owner, 19 Dec): the "Icon" opening, the default. The app icon (v3) builds itself in the middle of the
 * screen: the tile settles, the two back pages fan out from behind the front page, the orange first line sweeps
 * in, its three sparkles pop and the two feed waves go out. Then the icon glides to the Feeds top bar, the real
 * "Lede" mark is drawn out of it, and the icon shrinks away into the mark while the background clears. Blue tile
 * on light themes, violet on dark ones (as the launcher icon). About 2.3 s. Drawn from the icon's own numbers
 * (tools/icon/v3/fg_day.svg, 108 units; the launcher shows the middle 72).
 *
 * Lede (owner, 20 Dec): with [signal] (Classic's opening) the middle gains Classic Signal's moment before it flies:
 * a ripple spreads from the first line's end, the icon steps left, "Lede" is drawn out beside it, the blue swish and
 * the two orange curves follow, and "News, understood." shows for a moment. Then icon and name glide to the Feeds
 * logo together. About 2.6 s (owner, 24 Dec: "optimise the timings of icon start in all three styles"; it was 2.9 s,
 * against Expressive's 2.35 s. Signal's moment now starts while the last wave is still going out).
 *
 * Lede (owner, 24 Dec: "in the eink icon opening only the icon would be there that goes without the masthead"): with
 * [paper] (E-ink's Icon opening) nothing glides or eases. From the launch screen the page and the icon lose their
 * blue in one hard step; then the icon stands on paper in ink (front page; back pages; the orange line; the waves,
 * a step each), steps to the Feeds bar in four jumps, and the bar's ink mark prints out of it in eight steps while
 * the paper clears softly. About 2 s, 0.3 s more on a cold start (2.35 s, as Expressive; it was 2.9 s). The clock runs on real time (E-ink
 * switches the app's animations off, which would end an ordinary one at once).
 */
@Composable
fun IconOpening(onFinished: () -> Unit, modifier: Modifier = Modifier, preview: Boolean = false, signal: Boolean = false, paper: Boolean = false) {
    // Lede (owner, 24 Dec): on a cold start the launch screen already shows this icon (132 dp, in the middle of the
    // window), so it does not fade or pop in: it starts there and settles to its resting place.
    val fromLaunch = remember { !preview && LaunchIcon.take() }
    // Lede (owner, 24 Dec, pick 1): vivo and iQOO phones paint their own dark launch page while the phone is in night
    // mode, whatever Lede's theme says (measured on the owner's phone: about #080C12). With Lede on a light theme
    // that page then cut to light in one frame. The opening starts on that dark and fades to its own page.
    // Lede (audit, 25 Dec; recorded on the owner's phone in night mode): that fade had never run there. The dark page
    // was guessed from the maker's name and the app's night mode, and the app's own night mode says "day" whenever
    // Lede's look is light (BriefActivity sets it so). The launch page's colour is now read off the launch view
    // itself ([LaunchIcon.darkStart]), on any phone, and the fade has its own clock, on which one late frame counts
    // as [LaunchIcon.DAY_STEP_MS] at most (the app's first frames after the launch page come late), for no more
    // than [LaunchIcon.DAY_WAITS_MS] of waiting in all.
    val dayIn = remember { Animatable(if (fromLaunch) 0f else 1f) }
    val lead = if (paper && fromLaunch) EINK_LEAD_MS else 0f
    val total = if (paper) lead + EINK_ICON_MS else if (signal) ICON_SIGNAL_MS else ICON_MS
    val ms = remember { Animatable(0f) }
    DisposableEffect(Unit) {
        if (!preview) LogoAnchor.splashShowing = true
        onDispose { if (!preview) LogoAnchor.splashShowing = false }
    }
    LaunchedEffect(Unit) {
        // Let the app's first heavy frames pass before the clock starts (as Classic Signal does).
        withFrameNanos { }
        withFrameNanos { }
        // Lede (owner, 24 Dec): started from the launch screen, the clock waits until that screen has faded away (two
        // seconds at most, should a phone never hand it over).
        if (fromLaunch) kotlinx.coroutines.withTimeoutOrNull(2000L) { while (!LaunchIcon.lifted) withFrameNanos { } }
        if (preview) {
            // The Opening animation page's small preview plays on a loop.
            while (true) {
                ms.snapTo(0f)
                if (paper) ms.fadeTo(total, total.toInt()) else ms.animateTo(total, tween(total.toInt(), easing = LinearEasing))
                delay(900)
            }
        }
        // Lede (review, 24 Dec): on paper each step is one picture, so the clock may not leap over one. On a slow
        // start the app drew nothing for half a second and the grey step and the first ink page never showed
        // (recorded on the phone); one late frame now counts as 50 ms at most.
        if (fromLaunch && !paper) launch { dayIn.playHeld(1f, LaunchIcon.DAY_MS, heldMs = LaunchIcon.DAY_MS, maxStepMs = LaunchIcon.DAY_STEP_MS, budgetMs = LaunchIcon.DAY_WAITS_MS) }
        if (paper) ms.fadeTo(total, total.toInt(), maxStepMs = 50f) else ms.animateTo(total, tween(total.toInt(), easing = LinearEasing))
        LogoAnchor.splashShowing = false
        onFinished()
    }
    val t = ms.value
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val paperColour = MaterialTheme.colorScheme.surface
    val ink = if (paper) MaterialTheme.colorScheme.onSurface else if (dark) Color.White else Color(0xFF0E244D)
    // E-ink: a thing is there or it is not ([on]), and what moves goes in jumps ([jumps]).
    fun on(from: Float): Float = if (t >= lead + from) 1f else 0f
    fun jumps(x: Float, n: Int): Float = if (x >= 1f) 1f else kotlin.math.floor(x * n) / n
    val letters = remember(ink) { ledeLettersVector(ink) }
    val swish = remember { ledeSwishVector() }
    val squircle = remember {
        Path().apply {
            moveTo(54f, 18f)
            cubicTo(80f, 18f, 90f, 28f, 90f, 54f)
            cubicTo(90f, 80f, 80f, 90f, 54f, 90f)
            cubicTo(28f, 90f, 18f, 80f, 18f, 54f)
            cubicTo(18f, 28f, 28f, 18f, 54f, 18f)
            close()
        }
    }

    val settle = if (paper) 1f else pop(seg(t, 0f, 550f))
    val appear = if (fromLaunch || paper) 1f else ease(seg(t, 0f, 200f))
    val glow = if (paper) 0f else ease(seg(t, 0f, 450f))
    val fan = if (paper) on(200f) else easeOut(seg(t, 300f, 750f))
    val bar = if (paper) on(400f) else ease(seg(t, 550f, 950f))
    val s1 = if (paper) on(400f) else pop(seg(t, 850f, 1150f))
    val s2 = if (paper) on(400f) else pop(seg(t, 970f, 1270f))
    val s3 = if (paper) on(400f) else pop(seg(t, 1050f, 1350f))
    val w1 = if (paper) on(600f) else easeOut(seg(t, 1000f, 1300f))
    val w2 = if (paper) on(600f) else easeOut(seg(t, 1120f, 1420f))
    val fly = if (paper) jumps(seg(t, lead + 1100f, lead + 1450f), 4) else if (signal) easeInOut(seg(t, 1950f, 2500f)) else easeInOut(seg(t, 1350f, 1950f))
    val wipe = if (paper) jumps(seg(t, lead + 1450f, lead + 1900f), 8) else if (signal) ease(seg(t, 1250f, 1650f)) else ease(seg(t, 1650f, 2100f))
    val melt = if (paper) on(1450f) else if (signal) ease(seg(t, 2250f, 2550f)) else ease(seg(t, 1950f, 2300f))
    val fade = if (paper) seg(t, lead + 1100f, lead + 1750f) else if (signal) ease(seg(t, 2050f, 2550f)) else ease(seg(t, 1500f, 2100f))
    // Signal's moment (Classic): the ripple, the step to the left, the swish, the curves and the line of words.
    val ripple = seg(t, 1000f, 1500f)
    val slide = if (signal) easeInOut(seg(t, 1150f, 1550f)) else 0f
    val swishIn = if (signal) easeOut(seg(t, 1500f, 1750f)) else 1f
    val curves = if (signal) easeOut(seg(t, 1450f, 1750f)) else 1f
    val words = if (signal) ease(seg(t, 1650f, 1830f)) * (1f - ease(seg(t, 1950f, 2110f))) else 0f

    BoxWithConstraints(modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val screenW = with(density) { maxWidth.toPx() }
        val screenH = with(density) { maxHeight.toPx() }
        // Where the mark waits: the Feeds top bar's logo; in the preview, a stand-in at the top left.
        val anchor: Rect? = when {
            preview -> with(density) { Rect(Offset(16.dp.toPx(), 16.dp.toPx()), Size(84.dp.toPx(), 84.dp.toPx() * MARK_H / MARK_W)) }
            LogoAnchor.away -> null
            else -> LogoAnchor.bounds
        }
        val restS = minOf(screenW * 0.34f, screenH * 0.34f, with(density) { 132.dp.toPx() })
        val restC = Offset(screenW / 2f, if (paper) screenH / 2f else screenH * 0.46f) // E-ink: it stays where the launch screen had it
        val markW = anchor?.width ?: 0f
        val markH = markW * MARK_H / MARK_W
        // With a logo to land on: it lands on the start of the mark, as tall as the mark, then shrinks away into it.
        // Without one (a page covers Feeds): it leaves where it stands, a little larger.
        val endS = markH * 1.1f
        // Classic's lock-up in the middle: the icon a little smaller on the left, the name beside it.
        val lockS = restS * 0.8f
        val bigH = lockS * 0.6f
        val bigW = bigH * MARK_W / MARK_H
        val gap = lockS * 0.14f
        val lockLeft = (screenW - (lockS + gap + bigW)) / 2f
        val midS = mix(restS, lockS, slide)
        val midC = Offset(mix(restC.x, lockLeft + lockS / 2f, slide), restC.y)
        val side = if (anchor != null) mix(midS, endS, fly) * (1f - melt) else midS * (1f + 0.06f * melt)
        val centre = if (anchor != null) Offset(mix(midC.x, anchor.left + endS / 2f, fly), mix(midC.y, anchor.top + markH / 2f, fly)) else midC

        // The background: the system splash's flat colour with a soft glow, clearing as the icon lands.
        Canvas(Modifier.fillMaxSize().graphicsLayer { alpha = if (preview) 1f else 1f - fade }) {
            val own = if (dark) Color(0xFF0A1A3A) else Color(0xFFF3F6FB)
            if (paper) {
                // E-ink: the launch page's colour, one hard step halfway to paper, then paper. No glow.
                val launch = LaunchIcon.pageColour(dark)
                drawRect(if (lead > 0f && t < lead / 2f) launch else if (lead > 0f && t < lead) androidx.compose.ui.graphics.lerp(launch, paperColour, 0.5f) else paperColour)
                return@Canvas
            }
            val darkStart = if (fromLaunch && dayIn.value < 1f) LaunchIcon.darkStart(dark) else null
            val base = if (darkStart != null) androidx.compose.ui.graphics.lerp(darkStart, own, ease(dayIn.value)) else own
            drawRect(base)
            val c = if (dark) Color(0xFF16316B) else Color.White
            drawRect(Brush.radialGradient(listOf(c.copy(alpha = glow), base.copy(alpha = 0f)), center = Offset(size.width / 2f, size.height * 0.4f), radius = size.maxDimension * 0.6f))
        }

        // Classic (signal): the name beside the icon, then gliding with it to the Feeds logo (or fading where it stands).
        if (signal && wipe > 0f) {
            val bigLeft = lockLeft + lockS + gap
            val bigTop = restC.y - bigH / 2f
            val w = if (anchor != null) mix(bigW, markW, fly) else bigW
            val h = w * MARK_H / MARK_W
            val left = if (anchor != null) mix(bigLeft, anchor.left, fly) else bigLeft
            val top = if (anchor != null) mix(bigTop, anchor.top, fly) else bigTop
            Box(
                Modifier
                    .offset { IntOffset(left.toInt(), top.toInt()) }
                    .size(with(density) { w.toDp() }, with(density) { h.toDp() })
                    .graphicsLayer { alpha = if (anchor != null) 1f else 1f - melt },
            ) {
                Image(swish, null, Modifier.fillMaxSize().drawWithContent { clipRect(right = size.width * swishIn) { this@drawWithContent.drawContent() } })
                Image(letters, "Lede", Modifier.fillMaxSize().drawWithContent { clipRect(right = size.width * wipe) { this@drawWithContent.drawContent() } })
                Canvas(Modifier.fillMaxSize()) {
                    val k = size.width / MARK_W
                    val o = Offset((475.57f - MARK_X) * k, (130f - MARK_Y) * k)
                    val st = Stroke(16f * k, cap = StrokeCap.Round)
                    val orange: Brush = if (paper) SolidColor(ink) else Brush.linearGradient(listOf(Color(0xFFFF931E), Color(0xFFF25200)), start = Offset((475.57f - MARK_X) * k, (58f - MARK_Y) * k), end = Offset((547.57f - MARK_X) * k, o.y))
                    if (curves > 0f) {
                        drawArc(orange, -90f, 90f * curves, false, topLeft = o - Offset(40f * k, 40f * k), size = Size(80f * k, 80f * k), style = st)
                        drawArc(orange, -90f, 90f * curves, false, topLeft = o - Offset(72f * k, 72f * k), size = Size(144f * k, 144f * k), style = st)
                    }
                }
            }
            if (words > 0f) {
                Text(
                    "News, understood.",
                    color = ink.copy(alpha = 0.75f * words),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.offset { IntOffset(0, (restC.y + lockS * 0.62f).toInt()) }.then(Modifier.size(maxWidth, 28.dp)),
                )
            }
        }

        // The real mark, drawn out of the icon from its left end.
        if (!signal && anchor != null && wipe > 0f) {
            Box(
                Modifier
                    .offset { IntOffset(anchor.left.toInt(), anchor.top.toInt()) }
                    .size(with(density) { markW.toDp() }, with(density) { markH.toDp() })
                    .drawWithContent { clipRect(right = size.width * wipe) { this@drawWithContent.drawContent() } },
            ) {
                if (!paper) Image(swish, null, Modifier.fillMaxSize()) // E-ink's bar logo is all ink and has no swish
                Image(letters, "Lede", Modifier.fillMaxSize())
                Canvas(Modifier.fillMaxSize()) {
                    val k = size.width / MARK_W
                    val o = Offset((475.57f - MARK_X) * k, (130f - MARK_Y) * k)
                    val st = Stroke(16f * k, cap = StrokeCap.Round)
                    val orange: Brush = if (paper) SolidColor(ink) else Brush.linearGradient(listOf(Color(0xFFFF931E), Color(0xFFF25200)), start = Offset((475.57f - MARK_X) * k, (58f - MARK_Y) * k), end = Offset((547.57f - MARK_X) * k, o.y))
                    drawArc(orange, -90f, 90f, false, topLeft = o - Offset(40f * k, 40f * k), size = Size(80f * k, 80f * k), style = st)
                    drawArc(orange, -90f, 90f, false, topLeft = o - Offset(72f * k, 72f * k), size = Size(144f * k, 144f * k), style = st)
                }
            }
        }

        // The icon.
        Canvas(Modifier.fillMaxSize().graphicsLayer { alpha = appear * (1f - melt) }) {
            val s = if (fromLaunch) side * mix(with(density) { LaunchIcon.SIZE_DP.dp.toPx() } / restS, 1f, settle) else side * (0.55f + 0.45f * settle)
            if (s <= 0.5f) return@Canvas
            val k = s / 72f
            val rise = if (fromLaunch) (screenH / 2f - restC.y) * (1f - ease(seg(t, 0f, 550f))) else 0f // from the launch screen's middle
            if (paper) {
                val stage = when { lead > 0f && t < lead / 2f -> 0; lead > 0f && t < lead -> 1; w1 > 0f -> 5; bar > 0f -> 4; fan > 0f -> 3; else -> 2 }
                drawEinkOpeningIcon(Offset(centre.x, centre.y + rise), s, dark, stage, ink, paperColour)
                return@Canvas
            }
            withTransform({
                translate(centre.x - s / 2f, centre.y + rise - s / 2f)
                scale(k, k, Offset.Zero)
                translate(-18f, -18f)
            }) {
                clipPath(squircle) { drawIcon(dark, fan, bar, s1, s2, s3, w1, w2) }
                // Classic Signal's ripple, spreading once from where the feed waves start (the first line's right end).
                if (signal && ripple > 0f && ripple < 1f) {
                    drawCircle(Color(0xFFFF9A3A).copy(alpha = 0.7f * (1f - ripple)), radius = 4f + 62f * easeOut(ripple), center = Offset(62f, 42.4f), style = Stroke(1.6f))
                }
            }
        }
    }
}

/**
 * Lede (owner, 24 Dec): whether the system's launch screen is showing the opening's icon (set by BriefActivity on a
 * cold start that plays the opening; taken once by the opening that follows). Its size there is fixed by
 * res/drawable/lede_splash_icon_*.xml: the tile is 132 of the drawable's 288 dp.
 */
object LaunchIcon {
    const val SIZE_DP = 132f

    /** The dark page vivo's launcher paints behind the launch icon in night mode (sampled from a recording, 24 Dec). */
    val MAKER_DARK = Color(0xFF080C12)
    /** From that dark to Lede's own light page: how long (ms), the most one late frame may add (ms), and how much waiting for late frames it forgives in all (ms). */
    const val DAY_MS = 260f
    const val DAY_STEP_MS = 34f
    const val DAY_WAITS_MS = 300f

    /** The phone itself is in night mode (the launch page follows this on vivo, whatever Lede's look is). */
    fun phoneInNightMode(): Boolean =
        (Resources.getSystem().configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    /**
     * Lede (review, 24 Dec): the colour the launch page had, for the E-ink openings' first step; one rule for both
     * of them. A dark look starts on Lede's dark launch colour (recorded on the owner's vivo with dark paper: the
     * launch page was that dark blue, and a first step on vivo's near-black showed as a jump). A light look starts
     * on Lede's light launch colour, or on vivo's own dark when that maker painted the page (night mode).
     */
    fun pageColour(lookIsDark: Boolean, makerPaintedDark: Boolean = makerPaintsDarkLaunch() && phoneInNightMode(), seen: Int? = seenArgb): Color =
        seen?.let { Color(it) } ?: if (lookIsDark) Color(0xFF0A1A3A) else if (makerPaintedDark) MAKER_DARK else Color(0xFFF3F6FB)

    /**
     * Lede (audit, 25 Dec): the colour the launch page really had, read off the system's launch view as it is handed
     * to the app (BriefActivity; null until then, and when the view gave no solid colour). The guess above asks the
     * app's own night mode, which says "day" whenever Lede's look is light, so at night on the owner's phone it was
     * always wrong.
     */
    var seenArgb: Int? by mutableStateOf(null)

    /** A launch page darker than this under a light look is a dark one (Lede's own light page is near white). */
    const val DARK_START_LUMINANCE = 0.2f

    /**
     * The dark colour a light look's opening starts on and fades away from, or null when the launch page was not dark
     * (or the look is dark itself: Lede's own dark page is under it already). [seen] is the colour read off the
     * launch view; with none, the old guess (vivo and iQOO in night mode).
     */
    fun darkStart(lookIsDark: Boolean, seen: Int? = seenArgb, guessed: Boolean = makerPaintsDarkLaunch() && phoneInNightMode()): Color? = when {
        lookIsDark -> null
        seen != null -> Color(seen).takeIf { it.luminance() < DARK_START_LUMINANCE }
        guessed -> MAKER_DARK
        else -> null
    }

    fun makerPaintsDarkLaunch(): Boolean = (Build.MANUFACTURER + " " + Build.BRAND).lowercase().let { "vivo" in it || "iqoo" in it }
    @Volatile var onScreen = false
        private set
    /** The launch screen has faded away (or was taken off at once). */
    @Volatile var lifted = false
    fun show() { lifted = false; onScreen = true }
    fun take(): Boolean = onScreen.also { onScreen = false }
}

private val launchSquircle by lazy {
    Path().apply {
        moveTo(54f, 18f)
        cubicTo(80f, 18f, 90f, 28f, 90f, 54f)
        cubicTo(90f, 80f, 80f, 90f, 54f, 90f)
        cubicTo(28f, 90f, 18f, 80f, 18f, 54f)
        cubicTo(18f, 28f, 28f, 18f, 54f, 18f)
        close()
    }
}

/**
 * Lede (owner, 24 Dec): the icon for E-ink's openings, [side] wide around [centre]. [stage] 0 is the launch screen's
 * own icon in colour, 1 the same in greys, and from 2 it is printed in ink on [paper]: the front page, then the back
 * pages (3), the orange first line (4) and the waves (5).
 */
internal fun DrawScope.drawEinkOpeningIcon(centre: Offset, side: Float, dark: Boolean, stage: Int, ink: Color, paper: Color) {
    if (side <= 0.5f) return
    val k = side / 72f
    withTransform({
        translate(centre.x - side / 2f, centre.y - side / 2f)
        scale(k, k, Offset.Zero)
        translate(-18f, -18f)
    }) {
        when (stage) {
            0 -> clipPath(launchSquircle) { drawIcon(dark, 0f, 0f, 0f, 0f, 0f, 0f, 0f) }
            1 -> drawIntoCanvas { c ->
                val grey = Paint().apply {
                    colorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
                }
                c.saveLayer(Rect(0f, 0f, 108f, 108f), grey)
                clipPath(launchSquircle) { drawIcon(dark, 0f, 0f, 0f, 0f, 0f, 0f, 0f) }
                c.restore()
            }
            else -> drawInkIcon(ink, paper, back = stage >= 3, line = stage >= 4, waves = stage >= 5)
        }
    }
}

/** For the masthead (another package): the same drawing, called inside a draw scope. */
internal object EinkIcon {
    fun DrawScope.draw(centre: Offset, side: Float, dark: Boolean, stage: Int, ink: Color, paper: Color) = drawEinkOpeningIcon(centre, side, dark, stage, ink, paper)
}

/** The icon without its tile, as a print: ink outlines on paper, the first line and the inner wave in Lede's orange. */
private fun DrawScope.drawInkIcon(ink: Color, paper: Color, back: Boolean, line: Boolean, waves: Boolean) {
    val pivot = Offset(45f, 54f)
    val orange = Color(0xFFF25200)
    fun page(x: Float, y: Float, w: Float, h: Float) {
        rr(x, y, w, h, 7f, paper)
        drawRoundRect(ink, topLeft = Offset(x, y), size = Size(w, h), cornerRadius = CornerRadius(7f, 7f), style = Stroke(1.5f))
    }
    withTransform({
        scale(0.8f, 0.8f, Offset(54f, 54f))
        translate(6f, -1.5f)
    }) {
        if (back) {
            rotate(12f, pivot) { page(20f, 33f, 38f, 52f) }
            rotate(4f, pivot) {
                page(22f, 31f, 38f, 52f)
                for (y in floatArrayOf(58f, 65f, 72f)) rr(25f, y, 9f, 3.6f, 1.8f, ink)
            }
        }
        rotate(-7f, pivot) {
            page(26f, 27f, 38f, 54f)
            rr(33f, 57f, 24f, 5.5f, 2.75f, ink)
            rr(33f, 66f, 16f, 5.5f, 2.75f, ink)
            if (line) {
                rr(17f, 34f, 42f, 15f, 7.5f, orange)
                sparkle(46f, 41.8f, 4.8f, 1f, paper)
                sparkle(51f, 38.4f, 2.1f, 1f, paper)
                sparkle(51.4f, 45.2f, 1.7f, 1f, paper)
            }
        }
        if (waves) {
            wave(10.5f, 1f, orange)
            wave(19f, 1f, ink)
        }
    }
}

/** The icon in its own 108 units: tile, the two back pages ([fan] 0..1), the front page, first line, sparkles, waves. */
private fun DrawScope.drawIcon(dark: Boolean, fan: Float, bar: Float, s1: Float, s2: Float, s3: Float, w1: Float, w2: Float) {
    val full = Size(108f, 108f)
    drawRect(Brush.linearGradient(if (dark) listOf(Color(0xFF4A2A9A), Color(0xFF170B40)) else listOf(Color(0xFF2B62EE), Color(0xFF0B2577)), start = Offset.Zero, end = Offset(108f, 108f)), size = full)
    if (!dark) drawRect(Brush.radialGradient(listOf(Color(0x597FA6FF), Color(0x007FA6FF)), center = Offset(34.56f, 30.24f), radius = 64.8f), size = full)
    drawPath(Path().apply { moveTo(0f, 0f); lineTo(80f, 0f); lineTo(40f, 60f); lineTo(0f, 60f); close() }, Color.White, alpha = if (dark) 0.06f else 0.10f)
    val back1 = if (dark) Color(0xFF7A5BE0) else Color(0xFF6F95F5)
    val back2 = if (dark) Color(0xFFB9A6F5) else Color(0xFFC3D3FF)
    val backLine = if (dark) Color(0xFF6E52D6) else Color(0xFF6F8FE6)
    val pivot = Offset(45f, 54f)
    withTransform({
        scale(0.8f, 0.8f, Offset(54f, 54f))
        translate(6f, -1.5f)
    }) {
        // The back pages start hidden behind the front page (all at −7°) and fan out to 12° and 4°.
        rotate(mix(-7f, 12f, fan), pivot) { rr(20f, 33f, 38f, 52f, 7f, back1) }
        rotate(mix(-7f, 4f, fan), pivot) {
            rr(22f, 31f, 38f, 52f, 7f, back2)
            for (y in floatArrayOf(58f, 65f, 72f)) rr(25f, y, 9f, 3.6f, 1.8f, backLine)
        }
        rotate(-7f, pivot) {
            rr(27.5f, 29.5f, 38f, 54f, 7f, Color(0xFF06154A), 0.3f)
            rr(26f, 27f, 38f, 54f, 7f, Color(0xFFFFF4E4))
            rr(33f, 57f, 24f, 5.5f, 2.75f, Color(0xFFC9B9A0))
            rr(33f, 66f, 16f, 5.5f, 2.75f, Color(0xFFC9B9A0))
            // The first line sweeps in from its left end.
            if (bar > 0f) clipRect(left = 17f, top = 30f, right = 17f + 42f * bar, bottom = 55f) {
                drawRoundRect(Brush.linearGradient(listOf(Color(0xFFFFB547), Color(0xFFF2641C)), start = Offset(17f, 0f), end = Offset(59f, 0f)), topLeft = Offset(17f, 34f), size = Size(42f, 15f), cornerRadius = CornerRadius(7.5f, 7.5f))
            }
            sparkle(46f, 41.8f, 4.8f, s1, Color(0xFFFFF2C2))
            sparkle(51f, 38.4f, 2.1f, s2, Color.White)
            sparkle(51.4f, 45.2f, 1.7f, s3, Color.White)
        }
        wave(10.5f, w1, Color(0xFFFF9A3A))
        wave(19f, w2, Color.White)
    }
}

private fun DrawScope.rr(x: Float, y: Float, w: Float, h: Float, r: Float, color: Color, alpha: Float = 1f) =
    drawRoundRect(color, topLeft = Offset(x, y), size = Size(w, h), cornerRadius = CornerRadius(r, r), alpha = alpha)

/** A four-point sparkle, popping in with a quarter turn. */
private fun DrawScope.sparkle(cx: Float, cy: Float, radius: Float, k: Float, color: Color) {
    if (k <= 0f) return
    val r = radius * k
    val q = r * 0.15f
    val p = Path().apply {
        moveTo(cx, cy - r)
        quadraticTo(cx + q, cy - q, cx + r, cy)
        quadraticTo(cx + q, cy + q, cx, cy + r)
        quadraticTo(cx - q, cy + q, cx - r, cy)
        quadraticTo(cx - q, cy - q, cx, cy - r)
        close()
    }
    rotate((1f - k.coerceAtMost(1f)) * -90f, Offset(cx, cy)) { drawPath(p, color) }
}

/** One feed wave going out from the first line's right end. */
private fun DrawScope.wave(radius: Float, k: Float, color: Color) {
    if (k <= 0f) return
    val r = radius * mix(0.3f, 1f, k)
    drawArc(color, -45f, 90f, false, topLeft = Offset(58f - r, 41f - r), size = Size(2f * r, 2f * r), style = Stroke(5.6f, cap = StrokeCap.Round), alpha = k)
}
