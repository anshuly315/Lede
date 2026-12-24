package me.ash.reader.brief.splash

import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.Icons
import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import me.ash.reader.R
import me.ash.reader.brief.brand.LEDE_LETTERS_PATH
import me.ash.reader.brief.brand.LEDE_SWISH_PATH
import me.ash.reader.brief.brand.LogoAnchor
import me.ash.reader.brief.brand.MARK_H
import me.ash.reader.brief.brand.MARK_W
import me.ash.reader.brief.brand.MARK_X
import me.ash.reader.brief.brand.MARK_Y
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import me.ash.reader.brief.backup.ledePrefs
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import me.ash.reader.brief.looks.StartStyle
import me.ash.reader.brief.looks.playHeld
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import me.ash.reader.brief.looks.drawExpressiveSky
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import me.ash.reader.brief.looks.FORM_COLOURS
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.LedeFillColumn
import me.ash.reader.brief.ui.SelectedLook
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.LedeMotion
import me.ash.reader.ui.component.base.DisplayText
import me.ash.reader.ui.component.base.FeedbackIconButton
import me.ash.reader.ui.component.base.RYScaffold

// ---- Settings (Advanced settings → Motion → Opening animation) ----

/** Lede (owner, 19 Dec): which opening plays: the app icon building itself (the default), or the design style's own. */
enum class OpeningKind(val label: String) { Icon("Icon"), Style("By style") }

/**
 * Lede (owner, 6 Dec): the opening's choice (prefs `lede_opening`): the Icon opening or each style's own.
 * [replay] plays it again (Play opening). Lede (owner, 24 Dec): Expressive's ring, reveal and background are no longer
 * choices; values saved for them earlier stay in the file, unread.
 */
object OpeningPrefs {
    private const val FILE = "lede_opening"
    private var ready = false
    var kind by mutableStateOf(OpeningKind.Icon); private set
    /** Bumped by "Play opening"; the app root plays the opening again when it changes. */
    var replay by mutableIntStateOf(0)
    /** The last press already played, and whether the opening ran in this process (not saved). */
    var replayShown = 0
    var playedThisRun = false

    fun init(context: Context) {
        if (ready) return
        val p = prefs(context)
        // Lede (startup v2): the opening follows the design style now; the old style and look choices are dropped.
        if (p.contains("style") || p.contains("tour_look")) p.edit { remove("style"); remove("tour_look") }
        kind = OpeningKind.entries.firstOrNull { it.name == p.getString("kind", null) } ?: OpeningKind.Icon
        ready = true
    }

    private fun prefs(c: Context) = c.applicationContext.ledePrefs(FILE)
    /** Play full screen (Advanced settings): the next replay plays the opening shown on that page (Icon, or the Expressive one), whatever the style. */
    private var playExpressive = false
    fun playExpressiveOnce() { playExpressive = true; replay++ }
    fun takePlayExpressive(): Boolean = playExpressive.also { playExpressive = false }
    /** Lede (owner, 22 Dec): "Play the update opening" (Advanced settings, For testing): the next replay plays the opening shown after an update. */
    private var playUpdate = false
    fun playUpdateOnce() { playUpdate = true; replay++ }
    fun takePlayUpdate(): Boolean = playUpdate.also { playUpdate = false }
    fun setKind(c: Context, v: OpeningKind) { init(c); kind = v; prefs(c).edit { putString("kind", v.name) } }
}

/** Lede: the app's scale while the opening reveals it (the app grows to full size inside the opening). */
object OpeningApp {
    var scale by mutableFloatStateOf(1f)
}

// ---- Timing helpers ----

private fun span(t: Float, a: Float, b: Float) = ((t - a) / (b - a)).coerceIn(0f, 1f)
private fun ease(x: Float) = x * x * (3f - 2f * x)
private fun eio(x: Float) = if (x < .5f) 4f * x * x * x else 1f - (-2f * x + 2f).pow(3) / 2f
private fun mix(a: Float, b: Float, k: Float) = a + (b - a) * k

/** Material's emphasised curve (cubic-bezier .2, 0, 0, 1). */
private fun emph(x: Float): Float = bezier(.2f, 0f, 0f, 1f, x)
private fun bezier(x1: Float, y1: Float, x2: Float, y2: Float, t: Float): Float {
    if (t <= 0f) return 0f
    if (t >= 1f) return 1f
    var lo = 0f; var hi = 1f; var m = .5f
    repeat(24) {
        m = (lo + hi) / 2f
        val x = 3 * (1 - m) * (1 - m) * m * x1 + 3 * (1 - m) * m * m * x2 + m * m * m
        if (x < t) lo = m else hi = m
    }
    return 3 * (1 - m) * (1 - m) * m * y1 + 3 * (1 - m) * m * m * y2 + m * m * m
}

/** A damped spring from 0 to 1 (GlassCast's scallops). */
private fun spring(tau: Float, z: Float = .5f, w: Float = 11f): Float {
    if (tau <= 0f) return 0f
    val wd = w * sqrt(1 - z * z)
    return 1f - exp(-z * w * tau) * (cos(wd * tau) + z / sqrt(1 - z * z) * sin(wd * tau))
}

/** A ring with nine soft scallops (or an arc of one), as a path. */
private fun ringPath(cx: Float, cy: Float, r: Float, a0: Float, a1: Float, depth: Float, rot: Float, closed: Boolean): Path {
    val base = r / (1 + depth)
    val n = max(8, (abs(a1 - a0) / (2 * PI) * 240).toInt())
    val p = Path()
    for (i in 0..n) {
        val t = a0 + (a1 - a0) * i / n
        val rr = base * (1 + depth * cos(9 * (t + rot)))
        val x = cx + rr * cos(t); val y = cy + rr * sin(t)
        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
    }
    if (closed) p.close()
    return p
}

// The mark's points, in its own units (the wordmark's 520 × 210 crop).
private const val OX = 475.57f   // where the two waves meet
private const val OY = 130f
private const val LCX = 99.15f   // the middle of the L
private const val LCY = 121.6f
private const val L_RIGHT = 146.8f // where the L ends and "ede" begins

private val Orange1 = Color(0xFFFF931E)
private val Orange2 = Color(0xFFF25200)

/**
 * Lede (owner, 6 Dec): the new opening, "Signal + lens" (mock-up versions H / I). The L rises; an orange
 * ring sweeps closed round it and its nine scallops ripple on a spring; the ring unwinds back into the
 * outer wave while the inner wave draws in and "ede" is revealed; the blue swish and "NEWS, UNDERSTOOD."
 * appear. Four orange ripples pulse from the waves' point, the final ring grows out of it, and the feeds
 * are revealed from there through opening shapes while "Lede" glides onto the top bar's logo, arriving as the
 * reveal reaches it. Lede (owner, 24 Dec): one opening without choices (the orange ring, the shapes, no background);
 * the whole picture stands [LEDE_STAY] seconds before it opens, so it plays about 4.8 s. Lede (owner, 25 Dec): the
 * orange ring opens completely: it keeps opening a little while the picture stands, then grows until it has left the
 * screen, with Feeds showing through it (it used to fade where it stood).
 */
@Composable
fun LedeOpening(onFinished: () -> Unit, modifier: Modifier = Modifier, preview: Boolean = false) {
    val context = LocalContext.current
    OpeningPrefs.init(context)
    val clock = remember { Animatable(0f) }
    // Lede (audit, 25 Dec; recorded on the owner's phone in night mode): this opening never asked whether it follows the
    // launch page. Its clock ran under that page and the app's next frames came late, so on a cold start the L's rise
    // and half of the ring's sweep were never seen, and vivo's dark launch page cut to the light page in one step.
    // Like the other two openings it now waits until the launch page has faded away, a late frame at its start counts
    // as 50 ms at most, and under a dark launch page a light look starts on that page's own colour and fades to its own page
    // ([LaunchIcon.darkStart]: the colour is read off the launch view).
    val fromLaunch = remember { !preview && LaunchIcon.take() }
    val lookIsDark = MaterialTheme.colorScheme.surface.luminance() < .5f
    val dayIn = remember { Animatable(if (fromLaunch) 0f else 1f) }
    val launchDark = if (fromLaunch && dayIn.value < 1f) LaunchIcon.darkStart(lookIsDark) else null
    DisposableEffect(Unit) {
        if (!preview) { LogoAnchor.splashShowing = true; OpeningApp.scale = .84f }
        onDispose { if (!preview) { LogoAnchor.splashShowing = false; OpeningApp.scale = 1f } }
    }
    LaunchedEffect(Unit) {
        // Let the app's first heavy frames pass before the clock starts (as Classic Signal does).
        withFrameNanos { }
        withFrameNanos { }
        if (preview && LedeMotion.factor <= 0f) { clock.snapTo(LEDE_PLAYS * 1000f); return@LaunchedEffect } // Lede (polish 11): the finished picture with Motion off
        if (preview) {
            // Lede (6 Dec evening): the Opening animation page's small preview plays on a loop.
            while (true) {
                clock.snapTo(0f)
                clock.animateTo(LEDE_PLAYS * 1000f, tween((LEDE_PLAYS * 1000).toInt(), easing = LinearEasing))
                kotlinx.coroutines.delay(900)
            }
        }
        if (fromLaunch) kotlinx.coroutines.withTimeoutOrNull(2000L) { while (!LaunchIcon.lifted) withFrameNanos { } }
        if (fromLaunch) launch { dayIn.playHeld(1f, LaunchIcon.DAY_MS, heldMs = LaunchIcon.DAY_MS, maxStepMs = LaunchIcon.DAY_STEP_MS, budgetMs = LaunchIcon.DAY_WAITS_MS) }
        // Real time, at the speed the Animation setting asks for, as the tween before it; only its start is held.
        clock.playHeld(LEDE_PLAYS * 1000f, LEDE_PLAYS * 1000f, LedeMotion.factor)
        LogoAnchor.splashShowing = false
        OpeningApp.scale = 1f
        onFinished()
    }
    val dark = MaterialTheme.colorScheme.surface.luminance() < .5f
    val ink = if (dark) Color.White else Color(0xFF0E244D)
    val ownBase = if (dark) Color(0xFF0A1A3A) else Color(0xFFF3F6FB)
    val base = if (launchDark != null) androidx.compose.ui.graphics.lerp(launchDark, ownBase, ease(dayIn.value)) else ownBase
    val letters = remember { PathParser().parsePathString(LEDE_LETTERS_PATH).toPath() }
    val swish = remember { PathParser().parsePathString(LEDE_SWISH_PATH).toPath() }
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val details = rememberOpeningDetails()
    val skyPaint = remember { Paint() }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val w = with(density) { maxWidth.toPx() }
        val h = with(density) { maxHeight.toPx() }
        val tagStyle = MaterialTheme.typography.labelLarge.copy(letterSpacing = 2.sp, fontWeight = FontWeight.Medium, color = if (dark) Color(0xFFC9D6F2) else Color(0xFF4B5E86))
        val tagline = remember(w, dark) { measurer.measure(AnnotatedString("NEWS, UNDERSTOOD."), tagStyle) }
        val seeds = remember { shapeSeeds() }
        val dp1 = with(density) { 1.dp.toPx() }
        // Lede (owner, 24 Dec, his pick A "stickers"): the date and the two counts E-ink's masthead shows, as three
        // stickers in the reveal's own shapes. They pop in while the orange ring grows, stay with the picture, and are
        // the first shapes to open onto Feeds. One with no number yet, or with no room on the screen, is left out.
        val wordNew = stringResource(R.string.lede_t_opening_new)
        val wordTopics = details.topicsShown?.let { pluralStringResource(R.plurals.lede_t_opening_topics, it) }
        val topInset = if (preview) 0f else WindowInsets.statusBars.getTop(density).toFloat()
        val bottomInset = if (preview) 0f else WindowInsets.navigationBars.getBottom(density).toFloat()
        val family = MaterialTheme.typography.titleLarge.fontFamily
        val stickers = remember(w, h, details, wordNew, wordTopics, topInset, bottomInset, family) {
            val rw0 = min(w * .62f, 260 * dp1)
            val rh0 = rw0 * MARK_H / MARK_W
            val ringY = (h - rh0) / 2f - rh0 * .15f + (OY - MARK_Y) * rw0 / MARK_W // the waves' point at rest, as below
            val spots = stickerSpots(w, h, ringY, w * .42f, min(w, 460 * dp1), topInset, bottomInset, 8 * dp1)
            fun words(s: String, px: Float, weight: FontWeight) = measurer.measure(
                AnnotatedString(s), TextStyle(fontFamily = family, fontWeight = weight, fontSize = with(density) { px.toSp() }, color = StickerInk), softWrap = false, maxLines = 1,
            )
            listOf(
                spots[0]?.let { Sticker(it, 0, FORM_COLOURS[0], null, words(openingDate(long = false), it.halfH * .9f, FontWeight.SemiBold)) },
                spots[1]?.let { sp -> details.newSince?.let { n -> Sticker(sp, 1, FORM_COLOURS[1], words("$n", sp.halfW * .78f, FontWeight.Bold), words(wordNew, sp.halfW * .28f, FontWeight.Medium)) } },
                spots[2]?.let { sp -> details.topicsShown?.let { n -> Sticker(sp, 2, FORM_COLOURS[2], words("$n", sp.halfW * .87f, FontWeight.Bold), words(wordTopics ?: "", sp.halfW * .33f, FontWeight.Medium)) } },
            )
        }

        Canvas(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
            // Lede (owner, 24 Dec): the opening stays on. [real] is the time since it began; [u] is the opening's own
            // clock, which stands still while the whole picture is there (see [ledeClockAt]).
            val real = clock.value / 1000f
            val u = ledeClockAt(real)
            val t = clock.value
            // The mark at rest, in the middle (as Classic Signal places it).
            val rw = min(w * .62f, 260 * dp1)
            val kk = rw / MARK_W
            val rh = rw * MARK_H / MARK_W
            val rx = (w - rw) / 2f
            val ry = (h - rh) / 2f - rh * .15f
            val anchor = if (preview || LogoAnchor.away) null else LogoAnchor.bounds
            val glow = ease(span(t, 0f, 450f)) * (if (launchDark != null) ease(dayIn.value) else 1f) // the sky comes with the day, never light over dark

            // Where the final ring and the reveal start: the waves' point at rest.
            val c = Offset(rx + (OX - MARK_X) * kk, ry + (OY - MARK_Y) * kk)
            val r2 = w * .42f
            val w2 = w * .055f
            val sw2 = emph(span(u, 2.15f, 2.6f))
            // While the picture stands the ring's wobble settles and it keeps turning slowly: both go by real time.
            val d2 = .035f * spring(real - 2.45f)
            val rot2 = .3f * emph(span(real, 2.45f, 3.4f)) + LEDE_RING_TURN * max(0f, real - 2.45f)
            val hg = emph(span(u, LEDE_WHOLE, 2.85f))
            if (!preview) OpeningApp.scale = mix(.84f, 1f, eio(span(u, 2.8f, 3.46f)))

            fun ringBrush(cx: Float, cy: Float, r: Float): Brush = Brush.linearGradient(listOf(Orange1, Orange2), Offset(cx, cy - r), Offset(cx + r, cy))

            // ---- Background: Expressive's own page ----
            // Lede (owner, 24 Dec, his pick from the pictures): the soft sky of Expressive's first-start pages (lilac
            // with its patches of colour by day, deep violet at night). It begins as the system splash's flat colour
            // and the sky rises in over that, so the hand-over from Android's own splash has no step.
            if (glow >= 1f) drawExpressiveSky(dark)
            else {
                drawRect(base)
                if (glow > 0f) drawIntoCanvas { canvas ->
                    canvas.saveLayer(Rect(Offset.Zero, size), skyPaint.apply { alpha = glow })
                    drawExpressiveSky(dark)
                    canvas.restore()
                }
            }

            // ---- The reveal: holes cleared through everything drawn so far ----
            // Lede (owner, 24 Dec: "orange final ring reveal in the form of shapes and no background"): the one opening
            // now. The blue ring, the lens and the two backgrounds went with their choices.
            // Lede (owner, 25 Dec: "that orange ring ... was supposed to open completely and reveal the screen, not hold
            // up there longer"): the ring is never still once it is whole, and it does not fade where it stands. It
            // opens until its whole band is past the farthest corner, and Feeds shows through it from the moment
            // the opening goes on (its window grows out of the waves' point and has caught the band up in .28 s).
            val md = hypot(max(c.x, w - c.x), max(c.y, h - c.y))
            val ringGone = (md + w2) * 1.08f
            val ringNow = r2 * ledeRingGrowth(real, ringGone / r2)
            val ringFrom = (-PI / 2).toFloat()
            val ringTo = (1.5 * PI).toFloat()
            if (hg > 0f) {
                val ringWindow = emph(span(u, LEDE_WHOLE, LEDE_WHOLE + .28f))
                drawPath(ringPath(c.x, c.y, ringNow * ringWindow, ringFrom, ringTo, d2, rot2, true), Color.Black, blendMode = BlendMode.Clear)
                val rp = span(u, 2.8f, 3.46f).pow(1.5f)
                val live = mutableListOf<Pair<Path, Float>>()
                for (s in seeds) {
                    val px = if (s.centre) c.x else s.x * w
                    val py = if (s.centre) c.y else s.y * h
                    val d = hypot(px - c.x, py - c.y) / md
                    val p = ease(span(rp, d * .55f, d * .55f + .42f))
                    if (p <= 0f) continue
                    val path = shapePath(s.type, px, py, p * w * (if (s.centre) .5f else .36f), s.rot + p * 1.4f)
                    drawPath(path, Color.Black, blendMode = BlendMode.Clear)
                    if (p < 1f) live += path to p
                }
                live.forEach { (path, p) -> drawPath(path, ringBrush(c.x, c.y, r2), alpha = (1f - p) * .7f, style = Stroke(w * .012f)) }
                // The stickers are the first to open: each one's own shape becomes a window that grows.
                if (u >= STICKERS_OPEN) stickers.forEachIndexed { i, s ->
                    if (s != null) atSticker(s, spring(real - STICKER_POPS[i]), stickerOpen(u)) { k ->
                        drawPath(s.path, Color.Black, blendMode = BlendMode.Clear)
                        drawPath(s.path, Orange2, alpha = (1f - stickerOpen(u)) * .7f, style = Stroke(w * .012f / k))
                    }
                }
            }
            // The final ring: it grows out of the waves' point, keeps opening while the picture stands, and opens on
            // until it has left the screen. Its band keeps its colour and width all the way.
            if (sw2 > 0f && ringNow < ringGone) {
                val r = if (sw2 < 1f) r2 * max(.04f, sw2) else ringNow
                drawPath(ringPath(c.x, c.y, r, ringFrom, ringTo, d2, rot2, true), ringBrush(c.x, c.y, max(r2, r)),
                    alpha = min(1f, sw2 * 3f), style = Stroke(w2 * mix(.3f, 1f, sw2), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }

            // ---- The stickers: soft shapes with the date and the counts, over their own windows as those open ----
            stickers.forEachIndexed { i, s ->
                val pop = spring(real - STICKER_POPS[i])
                if (s == null || pop <= 0f) return@forEachIndexed
                val paint = 1f - ease(span(u, STICKERS_OPEN, STICKERS_OPEN + .2f))
                if (paint <= 0f) return@forEachIndexed
                atSticker(s, pop, stickerOpen(u)) {
                    drawPath(s.path, s.fill, alpha = paint)
                    val said = min(1f, pop) * (1f - ease(span(u, LEDE_WHOLE, STICKERS_OPEN)))
                    if (said > 0f) {
                        val hw = s.spot.halfW
                        fun line(t: TextLayoutResult, y: Float, room: Float) {
                            val fit = min(1f, room / t.size.width)
                            withTransform({ scale(fit, fit, Offset(0f, y)) }) { drawText(t, topLeft = Offset(-t.size.width / 2f, y - t.size.height / 2f), alpha = said) }
                        }
                        when (s.kind) {
                            0 -> line(s.small, 0f, hw * 1.7f)
                            1 -> { s.big?.let { line(it, -hw * .16f, hw * 1.3f) }; line(s.small, hw * .42f, hw * 1.2f) }
                            else -> { s.big?.let { line(it, -hw * .2f, hw * 1.4f) }; line(s.small, hw * .46f, hw * 1.6f) }
                        }
                    }
                }
            }

            // ---- The mark ----
            val fly = eio(span(u, 2.8f, 3.4f))
            val endK = anchor?.let { it.width / MARK_W } ?: (kk * 1.06f)
            val endX = anchor?.left ?: (rx - rw * .03f)
            val endY = anchor?.top ?: (ry - rh * .03f)
            val mk = mix(kk, endK, fly)
            val mx = mix(rx, endX, fly)
            val my = mix(ry, endY, fly)
            val markA = if (anchor == null) 1f - span(u, 3.25f, 3.6f) else 1f
            val ringD = w * .5f
            val wRing = ringD * 6f / 58f
            val rRing = ringD / 2f - wRing / 2f
            val rr0 = rRing / kk
            val wr0 = wRing / kk
            val lIn = emph(span(u, .05f, .45f))
            val sweep = emph(span(u, .3f, 1f))
            val thick = emph(span(u, .3f, .9f))
            val unw = emph(span(u, 1.25f, 1.95f))
            val rv = emph(span(u, 1.3f, 1.95f))
            val edeR = emph(span(u, 1.4f, 2.05f))
            val inn = ease(span(u, 1.65f, 2f))
            val swV = ease(span(u, 1.75f, 2.2f))
            val depth = .035f * spring(u - .95f) * (1f - unw)
            val rot = .3f * emph(span(u, .95f, 2f)) + .05f * max(0f, u - .95f)
            val cmx = MARK_X + MARK_W / 2f
            val cmy = MARK_Y + MARK_H / 2f

            withTransform({
                translate(mx - MARK_X * mk, my - MARK_Y * mk)
                scale(mk, mk, Offset.Zero)
            }) {
                // The swish, swept in, fading as the mark flies (the top bar's logo has none).
                if (swV > 0f && fly < 1f) clipRect(left = MARK_X, top = 0f, right = MARK_X + MARK_W * swV, bottom = 400f) {
                    drawPath(swish, Brush.horizontalGradient(0f to Color(0x002D7FF9), .35f to Color(0xFF2D7FF9), 1f to Color(0x330A4EC4), startX = 110f, endX = 470f), alpha = markA * (1f - fly))
                }
                // "ede", revealed from behind the L.
                if (edeR > 0f) clipRect(left = L_RIGHT, top = 0f, right = L_RIGHT + (MARK_X + MARK_W - L_RIGHT) * edeR + 6f, bottom = 400f) {
                    drawPath(letters, ink, alpha = markA * edeR)
                }
                // The L: in the middle first, then in its place.
                val lx = mix(cmx, LCX, rv)
                val ly = mix(cmy, LCY, rv)
                val ls = mix(1.06f, 1f, rv) * mix(.8f, 1f, lIn)
                withTransform({
                    translate(lx, ly)
                    scale(ls, ls, Offset.Zero)
                    translate(-LCX, -LCY)
                }) {
                    clipRect(left = 0f, top = 0f, right = L_RIGHT, bottom = 400f) { drawPath(letters, ink, alpha = markA * lIn) }
                }
                // The ring round the L, unwinding back into the outer wave.
                if (sweep > 0f) {
                    val cx = mix(cmx, OX, unw)
                    val cy = mix(cmy, OY, unw)
                    val r = mix(rr0, 72f, unw)
                    val a0 = (-PI / 2).toFloat()
                    val a1 = mix(a0 + 2 * PI.toFloat() * sweep, a0 + PI.toFloat() / 2, unw)
                    val closed = sweep >= .9995f && unw <= 0f
                    drawPath(
                        ringPath(cx, cy, r, a0, a1, depth, rot, closed),
                        Brush.linearGradient(listOf(Orange1, Orange2), Offset(cx, cy - r), Offset(cx + r, cy)),
                        alpha = markA,
                        style = Stroke(mix(mix(8f, wr0, thick), 16f, unw), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                }
                // The inner wave.
                if (inn > 0f) drawArc(
                    Brush.linearGradient(listOf(Orange1, Orange2), Offset(OX, 58f), Offset(OX + 72f, OY)),
                    startAngle = -90f, sweepAngle = 90f * inn, useCenter = false,
                    topLeft = Offset(OX - 40f, OY - 40f), size = Size(80f, 80f), alpha = markA,
                    style = Stroke(16f, cap = StrokeCap.Round),
                )
                // Four ripples from the waves' point.
                for (n in 0 until 4) {
                    val rp = span(real, 1.8f + n * .15f, 2.55f + n * .15f) // real time: they finish while the picture stands
                    if (rp > .001f && rp < .999f) drawCircle(Color(0xFFFF7A1A).copy(alpha = .85f * (1f - rp) * markA), radius = 8f + (150f + n * 55f) * ease(rp), center = Offset(OX, OY), style = Stroke(5f - 3f * rp))
                }
            }

            // The tagline under the mark: it stays while the picture stands and is gone before the mark flies.
            val tagA = ease(span(u, 1.9f, 2.2f)) * (1f - ease(span(u, LEDE_WHOLE, LEDE_WHOLE + .2f)))
            if (tagA > 0f) drawText(tagline, topLeft = Offset((w - tagline.size.width) / 2f, h / 2f + rh * .75f - tagline.size.height / 2f), alpha = tagA)
        }
    }
}

// ---- The stickers (owner, 24 Dec) ----

/** The reveal starts here on the opening's own clock: the stickers' windows open first. */
private const val STICKERS_OPEN = 2.8f
private val StickerInk = Color(0xFF0E244D)

/** How far a sticker's window has opened at [u] on the opening's own clock (0 to 1). */
private fun stickerOpen(u: Float): Float = ease(span(u, STICKERS_OPEN, 3.35f))

/** One sticker: its place, its shape (0 a pill, 1 a scalloped cookie, 2 a rounded square), its two soft colours and its words. */
private class Sticker(val spot: StickerSpot, val kind: Int, pair: Pair<Color, Color>, val big: TextLayoutResult?, val small: TextLayoutResult) {
    /** The shape round its own middle. */
    val path: Path = when (kind) {
        0 -> Path().apply { addRoundRect(RoundRect(-spot.halfW, -spot.halfH, spot.halfW, spot.halfH, spot.halfH, spot.halfH)) }
        1 -> shapePath(1, 0f, 0f, spot.halfW, 0f)
        else -> Path().apply { addRoundRect(RoundRect(-spot.halfW, -spot.halfW, spot.halfW, spot.halfW, spot.halfW * .52f, spot.halfW * .52f)) }
    }
    /** The look's shape colours, softened so the dark words read on them in the light and the dark theme. */
    val fill: Brush = Brush.linearGradient(
        listOf(lerp(pair.first, Color.White, .66f), lerp(pair.second, Color.White, .66f)),
        Offset(-spot.halfW, -spot.halfH), Offset(spot.halfW, spot.halfH),
    )
}

/** Draws in a sticker's own space: popped in by [pop] (a spring, a little past 1 on the way), then grown and turned as its window opens by [open]. [block] gets the scale. */
private fun DrawScope.atSticker(s: Sticker, pop: Float, open: Float, block: DrawScope.(Float) -> Unit) {
    val k = pop * (1f + 2.6f * open)
    if (k <= 0f) return
    withTransform({
        translate(s.spot.cx, s.spot.cy)
        rotate(s.spot.tilt * pop + 25f * open, Offset.Zero)
        scale(k, k, Offset.Zero)
    }) { block(k) }
}

// ---- Shapes reveal ----

private class Seed(val x: Float, val y: Float, val type: Int, val rot: Float, val centre: Boolean = false)

private fun shapeSeeds(): List<Seed> {
    var sd = 9L
    fun r(): Float { sd = (sd * 16807L) % 2147483647L; return sd / 2147483647f }
    val out = mutableListOf(Seed(.5f, .5f, 1, 0f, centre = true))
    for (j in 0 until 9) for (i in 0 until 4) out += Seed((i + .5f + (r() - .5f) * .6f) / 4f, (j + .5f + (r() - .5f) * .6f) / 9f, (i + j * 2) % 6, r() * 6f)
    return out
}

/** A circle, a scalloped cookie, a rounded square, a triangle, a four-point star or a pill. */
private fun shapePath(type: Int, cx: Float, cy: Float, r: Float, rot: Float): Path {
    val p = Path()
    when (type) {
        0 -> p.addOval(Rect(-r, -r, r, r))
        1 -> {
            for (i in 0..120) {
                val a = i / 120f * 2 * PI.toFloat()
                val rr = r * (1 + .09f * cos(9 * a)) / 1.09f
                if (i == 0) p.moveTo(rr, 0f) else p.lineTo(rr * cos(a), rr * sin(a))
            }
            p.close()
        }
        2 -> p.addRoundRect(RoundRect(-r * .82f, -r * .82f, r * .82f, r * .82f, r * .38f, r * .38f))
        3 -> {
            for (i in 0 until 3) {
                val a = (-PI / 2 + i * 2 * PI / 3).toFloat()
                if (i == 0) p.moveTo(r * 1.1f * cos(a), r * 1.1f * sin(a)) else p.lineTo(r * 1.1f * cos(a), r * 1.1f * sin(a))
            }
            p.close()
        }
        4 -> {
            for (i in 0 until 8) {
                val a = (i * PI / 4).toFloat()
                val q = if (i % 2 == 1) r * .55f else r * 1.05f
                if (i == 0) p.moveTo(q, 0f) else p.lineTo(q * cos(a), q * sin(a))
            }
            p.close()
        }
        else -> p.addRoundRect(RoundRect(-r, -r * .55f, r, r * .55f, r * .55f, r * .55f))
    }
    p.transform(Matrix().apply { translate(cx, cy); rotateZ(rot * 180f / PI.toFloat()) })
    p.fillType = PathFillType.NonZero
    return p
}

/**
 * Lede (owner, 6 Dec evening): Advanced settings → Motion → Opening animation, a page of its own: a
 * preview playing the opening with your choices takes all the height the choices don't need; the
 * choices are rows of equal icon buttons across the width; Play full screen at the bottom.
 */
@Composable
fun OpeningPage(onBack: () -> Unit) {
    val context = LocalContext.current
    OpeningPrefs.init(context)
    val p = OpeningPrefs
    @Suppress("DEPRECATION")
    RYScaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        navigationIcon = {
            FeedbackIconButton(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = androidx.compose.ui.res.stringResource(R.string.back),
                tint = MaterialTheme.colorScheme.onSurface,
                onClick = onBack,
            )
        },
        content = {
            LedeFillColumn(
                Modifier.fillMaxSize().navigationBarsPadding().padding(bottom = 12.dp),
                gap = 10.dp, grow = 1, growMin = 160.dp,
            ) {
                DisplayText(text = androidx.compose.ui.res.stringResource(R.string.opening_animation), desc = "")
                Box(
                    Modifier.padding(horizontal = 16.dp).fillMaxSize()
                        .clip(RoundedCornerShape(Corner.Card)),
                ) {
                    // Lede (owner, 24 Dec): each style has one opening of its own; Expressive's choices are gone.
                    // Lede (owner, 19 Dec): the Icon opening is the default; "By style" brings back each style's own.
                    androidx.compose.runtime.key(p.kind) {
                        if (p.kind == OpeningKind.Icon) IconOpening(onFinished = {}, preview = true, signal = StartStyle.current() == StartStyle.Classic, paper = BriefStyle.paper) else LedeOpening(onFinished = {}, preview = true)
                    }
                }
                OpeningChoices("Opening", OpeningKind.entries.map { k -> Triple(k.label, if (k == OpeningKind.Icon) Icons.Outlined.Newspaper else Icons.Outlined.Category, k == p.kind) }) { p.setKind(context, OpeningKind.entries[it]) }
                Text(
                    if (p.kind == OpeningKind.Icon) "The app icon builds itself, then glides into the Feeds bar. In Classic the name, the blue swish and \"News, understood.\" join it in the middle. In E-ink it turns to ink on paper and steps to the bar."
                    else "Each style plays its own and stays on a little longer than Icon. Expressive draws its orange ring and opens onto Feeds in shapes, Classic plays Classic Signal inside fine rings, and E-ink prints its masthead, the icon leading the name.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
                Button(
                    shape = me.ash.reader.brief.ui.ledeButtonShape(),
                    onClick = { p.playExpressiveOnce() },
                    modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth(),
                ) {
                    androidx.compose.material3.Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_play_full_screen))
                }
            }
        },
    )
}

@Composable
private fun OpeningChoices(title: String, options: List<Triple<String, ImageVector, Boolean>>, tints: List<Color?> = emptyList(), compact: Boolean = false, onPick: (Int) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(Modifier.padding(horizontal = 16.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = scheme.primary, modifier = Modifier.padding(start = 8.dp, bottom = 6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEachIndexed { i, (label, icon, on) ->
                Surface(
                    onClick = { onPick(i) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (on) SelectedLook.fill(true) else me.ash.reader.brief.ui.lookCardFill().first, // Lede (owner, 9 Dec): the shared selected look
                    border = if (on) BorderStroke(SelectedLook.Ring, SelectedLook.ring(true)) else null,
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (!compact) {
                            androidx.compose.material3.Icon(icon, contentDescription = null, tint = tints.getOrNull(i) ?: if (on) scheme.primary else scheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.size(6.dp))
                        }
                        Text(label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = SelectedLook.weight(on)), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}
