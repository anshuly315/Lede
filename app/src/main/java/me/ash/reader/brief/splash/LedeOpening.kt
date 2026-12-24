package me.ash.reader.brief.splash

import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Camera
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.CropSquare
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.ViewStream
import androidx.compose.material.icons.outlined.Wifi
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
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
import androidx.core.content.res.ResourcesCompat
import me.ash.reader.brief.looks.StartStyle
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

/** Lede: the big ring before the reveal. */
enum class OpeningRing(val label: String) { Blue("Signal blue"), Orange("Orange"), None("No ring") }

/** Lede: how the feeds are revealed. */
enum class OpeningReveal(val label: String) { Lens("Lens"), Shapes("Shapes") }

/** Lede: what the opening plays over. */
enum class OpeningBackground(val label: String) { None("None"), Ticker("Headline ticker"), Newspaper("Old newspaper") }

/**
 * Lede (owner, 6 Dec): the opening's choices (prefs `lede_opening`): the new opening or Classic Signal,
 * the ring's colour (or none), the reveal, the background. [replay] plays it again (Play opening).
 */
object OpeningPrefs {
    private const val FILE = "lede_opening"
    private var ready = false
    var kind by mutableStateOf(OpeningKind.Icon); private set
    var ring by mutableStateOf(OpeningRing.Blue); private set
    var reveal by mutableStateOf(OpeningReveal.Lens); private set
    var background by mutableStateOf(OpeningBackground.None); private set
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
        ring = OpeningRing.entries.firstOrNull { it.name == p.getString("ring", null) } ?: OpeningRing.Blue
        reveal = OpeningReveal.entries.firstOrNull { it.name == p.getString("reveal", null) } ?: OpeningReveal.Lens
        background = OpeningBackground.entries.firstOrNull { it.name == p.getString("background", null) } ?: OpeningBackground.None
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
    fun setRing(c: Context, v: OpeningRing) { init(c); ring = v; prefs(c).edit { putString("ring", v.name) } }
    fun setReveal(c: Context, v: OpeningReveal) { init(c); reveal = v; prefs(c).edit { putString("reveal", v.name) } }
    fun setBackground(c: Context, v: OpeningBackground) { init(c); background = v; prefs(c).edit { putString("background", v.name) } }
}

/** Lede: the app's scale while the opening reveals it (the app grows to full size inside the opening). */
object OpeningApp {
    var scale by mutableFloatStateOf(1f)
}

// ---- Timing helpers ----

private const val T = 3.6f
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
 * are revealed from there (a lens, or shapes) while "Lede" glides onto the top bar's logo, arriving as the
 * reveal reaches it. About 3.6 s. Its ring, reveal and background are chosen in Advanced settings.
 */
@Composable
fun LedeOpening(onFinished: () -> Unit, modifier: Modifier = Modifier, preview: Boolean = false) {
    val context = LocalContext.current
    OpeningPrefs.init(context)
    val clock = remember { Animatable(0f) }
    DisposableEffect(Unit) {
        if (!preview) { LogoAnchor.splashShowing = true; OpeningApp.scale = .84f }
        onDispose { if (!preview) { LogoAnchor.splashShowing = false; OpeningApp.scale = 1f } }
    }
    LaunchedEffect(Unit) {
        // Let the app's first heavy frames pass before the clock starts (as Classic Signal does).
        withFrameNanos { }
        withFrameNanos { }
        if (preview && LedeMotion.factor <= 0f) { clock.snapTo(T * 1000f); return@LaunchedEffect } // Lede (polish 11): the finished picture with Motion off
        if (preview) {
            // Lede (6 Dec evening): the Opening animation page's small preview plays on a loop.
            while (true) {
                clock.snapTo(0f)
                clock.animateTo(T * 1000f, tween((T * 1000).toInt(), easing = LinearEasing))
                kotlinx.coroutines.delay(900)
            }
        }
        clock.animateTo(T * 1000f, tween((T * 1000).toInt(), easing = LinearEasing))
        LogoAnchor.splashShowing = false
        OpeningApp.scale = 1f
        onFinished()
    }
    val dark = MaterialTheme.colorScheme.surface.luminance() < .5f
    val ink = if (dark) Color.White else Color(0xFF0E244D)
    val base = if (dark) Color(0xFF0A1A3A) else Color(0xFFF3F6FB)
    val glowCentre = if (dark) Color(0xFF16316B) else Color.White
    val letters = remember { PathParser().parsePathString(LEDE_LETTERS_PATH).toPath() }
    val swish = remember { PathParser().parsePathString(LEDE_SWISH_PATH).toPath() }
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val prefs = OpeningPrefs

    BoxWithConstraints(modifier.fillMaxSize()) {
        val w = with(density) { maxWidth.toPx() }
        val h = with(density) { maxHeight.toPx() }
        val tagStyle = MaterialTheme.typography.labelLarge.copy(letterSpacing = 2.sp, fontWeight = FontWeight.Medium, color = if (dark) Color(0xFFC9D6F2) else Color(0xFF4B5E86))
        val tagline = remember(w, dark) { measurer.measure(AnnotatedString("NEWS, UNDERSTOOD."), tagStyle) }
        val ticker = if (prefs.background == OpeningBackground.Ticker) rememberTicker(w, h, dark) else null
        var collage by remember { mutableStateOf<ImageBitmap?>(null) }
        if (prefs.background == OpeningBackground.Newspaper) {
            LaunchedEffect(w, h) {
                collage = withContext(Dispatchers.Default) { runCatching { makeCollage(context, w.toInt().coerceAtLeast(1), h.toInt().coerceAtLeast(1)).asImageBitmap() }.getOrNull() }
            }
        }
        val seeds = remember { shapeSeeds() }
        val dp1 = with(density) { 1.dp.toPx() }

        Canvas(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
            val u = clock.value / 1000f
            val t = clock.value
            // The mark at rest, in the middle (as Classic Signal places it).
            val rw = min(w * .62f, 260 * dp1)
            val kk = rw / MARK_W
            val rh = rw * MARK_H / MARK_W
            val rx = (w - rw) / 2f
            val ry = (h - rh) / 2f - rh * .15f
            val anchor = if (preview || LogoAnchor.away) null else LogoAnchor.bounds
            val glow = ease(span(t, 0f, 450f))

            // Where the final ring and the reveal start: the waves' point at rest.
            val c = Offset(rx + (OX - MARK_X) * kk, ry + (OY - MARK_Y) * kk)
            val r2 = w * .42f
            val w2 = w * .055f
            val sw2 = emph(span(u, 2.15f, 2.6f))
            val d2 = .035f * spring(u - 2.45f)
            val rot2 = .3f * emph(span(u, 2.45f, 3.4f))
            val hg = emph(span(u, 2.6f, 2.85f))
            val zoom = span(u, 2.8f, 3.46f).pow(1.8f)
            val reach = hypot(max(c.x, w - c.x), max(c.y, h - c.y)) * 1.12f / r2
            if (!preview) OpeningApp.scale = mix(.84f, 1f, eio(span(u, 2.8f, 3.46f)))

            fun ringBrush(cx: Float, cy: Float, r: Float): Brush = when (prefs.ring) {
                OpeningRing.Orange -> Brush.linearGradient(listOf(Orange1, Orange2), Offset(cx, cy - r), Offset(cx + r, cy))
                else -> Brush.linearGradient(listOf(Color(0xFF6FAEFF), Color(0xFF2D7FF9), Color(0xFF0A4EC4)), Offset(cx - r, cy - r), Offset(cx + r, cy + r))
            }

            // ---- Background ----
            drawRect(base)
            when (prefs.background) {
                OpeningBackground.Ticker -> ticker?.let { drawTicker(it, u, h, ease(span(u, 0f, .45f))) }
                OpeningBackground.Newspaper -> collage?.let { img ->
                    val z = mix(1.08f, 1f, emph(u / T))
                    withTransform({ scale(z, z, Offset(w / 2, h / 2)) }) {
                        drawImage(img, dstSize = IntSize(w.toInt(), h.toInt()), alpha = ease(span(u, 0f, .45f)))
                    }
                    drawRect(if (dark) Color(0xB8081430) else Color(0x99F6F1E8))
                }
                OpeningBackground.None -> {}
            }
            drawRect(Brush.radialGradient(listOf(glowCentre.copy(alpha = glow), base.copy(alpha = 0f)), center = Offset(w / 2f, h * .4f), radius = max(w, h) * .6f))

            // ---- The reveal: holes cleared through everything drawn so far ----
            if (hg > 0f) {
                if (prefs.reveal == OpeningReveal.Lens) {
                    val ringR = r2 * mix(1f, reach, zoom)
                    val hr = if (zoom > 0f) ringR else (r2 - w2 * .5f) * hg
                    val hole = ringPath(c.x, c.y, max(.5f, hr), (-PI / 2).toFloat(), (1.5 * PI).toFloat(), d2 * max(hg, .2f), rot2, true)
                    drawPath(hole, Color.Black, blendMode = BlendMode.Clear)
                    val ra = 1f - span(zoom, .45f, .85f)
                    if (prefs.ring != OpeningRing.None && ra > 0f) {
                        drawPath(ringPath(c.x, c.y, ringR, (-PI / 2).toFloat(), (1.5 * PI).toFloat(), d2, rot2, true), ringBrush(c.x, c.y, ringR), alpha = ra,
                            style = Stroke(w2 * mix(1f, 4f, zoom), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                } else {
                    val rp = span(u, 2.8f, 3.46f).pow(1.5f)
                    val md = hypot(max(c.x, w - c.x), max(c.y, h - c.y))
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
                    val ra = 1f - span(u, 2.6f, 2.85f)
                    if (prefs.ring != OpeningRing.None && ra > 0f) {
                        drawPath(ringPath(c.x, c.y, r2 * mix(1.15f, 1f, ra), (-PI / 2).toFloat(), (1.5 * PI).toFloat(), d2, rot2, true), ringBrush(c.x, c.y, r2), alpha = ra,
                            style = Stroke(w2 * ra, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                }
            } else if (prefs.ring != OpeningRing.None && sw2 > 0f) {
                // The final ring grows out of the waves' point.
                drawPath(ringPath(c.x, c.y, r2 * max(.04f, sw2), (-PI / 2).toFloat(), (1.5 * PI).toFloat(), d2, rot2, true), ringBrush(c.x, c.y, r2),
                    alpha = min(1f, sw2 * 3f), style = Stroke(w2 * mix(.3f, 1f, sw2), cap = StrokeCap.Round, join = StrokeJoin.Round))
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
                    val rp = span(u, 1.8f + n * .15f, 2.55f + n * .15f)
                    if (rp > .001f && rp < .999f) drawCircle(Color(0xFFFF7A1A).copy(alpha = .85f * (1f - rp) * markA), radius = 8f + (150f + n * 55f) * ease(rp), center = Offset(OX, OY), style = Stroke(5f - 3f * rp))
                }
            }

            // The tagline under the mark, gone before the mark flies.
            val tagA = ease(span(u, 1.9f, 2.2f)) * (1f - ease(span(u, 2.45f, 2.65f)))
            if (tagA > 0f) drawText(tagline, topLeft = Offset((w - tagline.size.width) / 2f, h / 2f + rh * .75f - tagline.size.height / 2f), alpha = tagA)
        }
    }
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

// ---- Headline ticker ----

private val LEDE_LINES = listOf(
    "News, understood.", "Read · Discover · Stay informed", "Briefing: one story, every source", "Where sources differ",
    "Ask AI, with cited sources", "Summaries in one tap", "Translate any article", "Read aloud with Studio voices",
    "Triage: swipe through the day", "Discover and Front page", "Similar stories, side by side", "Pinch to resize your list",
    "Podcasts and videos in your feeds", "Newsletters as feeds", "YouTube · Reddit · Bluesky · Mastodon", "Follow any web page",
    "Saved for offline", "Learn a language as you read", "Your feeds, on your phone", "Classic or Expressive",
)
private val MASTHEADS = listOf("The Lede", "Front Page", "The Briefing", "News, understood.", "Late Edition", "Discover", "The Daily Lede")

/** Each phrase's colour: (dark theme, light theme, dark alpha, light alpha). */
private val TICKER_COLOURS = listOf(
    listOf(0xFFFFFFFF, 0xFF0E244D, 12, 12), listOf(0xFFF25200, 0xFFF25200, 38, 28), listOf(0xFF6FAEFF, 0xFF0A4EC4, 36, 26),
    listOf(0xFFFFC457, 0xFFB06E00, 32, 26), listOf(0xFFF4EFE6, 0xFF1F3A5F, 18, 15), listOf(0xFF5ED6BE, 0xFF007868, 32, 24),
    listOf(0xFFFF7A8A, 0xFFC42846, 32, 22), listOf(0xFFB4A0FF, 0xFF6046C8, 36, 24), listOf(0xFFFF931E, 0xFFC96E00, 34, 26),
)

private class TickerRow(val layout: TextLayoutResult, val y: Float, val speed: Float, val dir: Int, val start: Float, val alpha: Float)

/**
 * The rows of the headline ticker, measured once: Lede's own features and taglines in mixed sizes and
 * faces (newspaper headline serifs, a typewriter face, blackletter mastheads), each phrase in its own
 * colour; big rows slower and fainter.
 */
@Composable
private fun rememberTicker(w: Float, h: Float, dark: Boolean): List<TickerRow> {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val faces = remember {
        listOf(
            FontFamily(Font(R.font.opening_playfair_black, FontWeight.Black)) to FontStyle.Normal,
            FontFamily(Font(R.font.literata, FontWeight.Bold)) to FontStyle.Normal,
            FontFamily(Font(R.font.opening_playfair_italic, FontWeight.Bold, FontStyle.Italic)) to FontStyle.Italic,
            FontFamily(Font(R.font.opening_oldstandard_bold, FontWeight.Bold)) to FontStyle.Normal,
            FontFamily(Font(R.font.google_sans_flex, FontWeight.ExtraBold)) to FontStyle.Normal,
            FontFamily(Font(R.font.literata_italic, FontWeight.Medium, FontStyle.Italic)) to FontStyle.Italic,
            FontFamily.Monospace to FontStyle.Normal,
            FontFamily(Font(R.font.google_sans_flex, FontWeight.Black)) to FontStyle.Normal,
            FontFamily(Font(R.font.google_sans_flex, FontWeight.Light)) to FontStyle.Normal,
        )
    }
    val blackletter = remember { FontFamily(Font(R.font.opening_blackletter)) }
    return remember(w, h, dark) {
        val base = h / 30f
        val sizes = listOf(1f, 2.2f, .8f, 1.4f, 3f, .9f, 1.7f, 1.1f, 2.6f, .75f, 1.3f, 2f)
        val rows = mutableListOf<TickerRow>()
        var y = 0f
        var i = 0
        while (y < h * 1.4f + base * 3) {
            val k = sizes[i % sizes.size]
            val fs = base * k
            val mast = i % 4 == 3
            val list = if (mast) MASTHEADS else LEDE_LINES
            val o = if (mast) (i * 3) % list.size else (i * 7) % list.size
            val sep = if (mast) "   ✦   " else "   •   "
            val text: AnnotatedString = buildAnnotatedString {
                repeat(2) { pass ->
                    (list.drop(o) + list.take(o)).forEachIndexed { n, q ->
                        val cl = TICKER_COLOURS[(i * 3 + n * 2) % TICKER_COLOURS.size]
                        val colour = Color((if (dark) cl[0] else cl[1]).toInt())
                        val a = (if (dark) cl[2] else cl[3]).toInt() / 100f
                        withStyle(SpanStyle(color = colour.copy(alpha = a))) {
                            append((if (mast || i % 3 == 1) q else q.uppercase()) + sep)
                        }
                    }
                    if (pass == 0) Unit
                }
            }
            val (family, style) = if (mast) blackletter to FontStyle.Normal else faces[(i * 3) % faces.size]
            val size = with(density) { (if (mast) fs * 1.15f else fs).toSp() }
            val layout = measurer.measure(text, TextStyle(fontFamily = family, fontStyle = style, fontSize = size), softWrap = false, maxLines = 1, constraints = Constraints())
            y += fs * 1.12f
            rows += TickerRow(layout, y - layout.firstBaseline, w * (.09f + .05f / k), if (i % 2 == 1) 1 else -1, i * w * .37f, min(1f, 1.25f / sqrt(k)))
            y += fs * .18f
            i++
        }
        rows
    }
}

private fun DrawScope.drawTicker(rows: List<TickerRow>, u: Float, h: Float, fade: Float) {
    val up = u * h * .075f
    for (r in rows) {
        val top = r.y - up
        if (top > size.height || top + r.layout.size.height < 0f) continue
        val half = r.layout.size.width / 2f // the text is written twice, so it loops seamlessly
        if (half <= 0f) continue
        val off = (((u * r.speed * r.dir + r.start) % half) + half) % half
        drawText(r.layout, topLeft = Offset(-off, top), alpha = fade * r.alpha)
    }
}

// ---- Old newspaper collage (drawn once) ----

private val HEADS = listOf(
    "LATE EDITION" to "Bridge to Open by Spring", "" to "Rains Return to the Valley", "MORNING" to "Town Library Doubles in Size",
    "" to "Markets Rise on Harvest News", "EXTRA" to "New Rail Line Reaches the Coast", "" to "Scientists Map a Distant Star",
    "SPECIAL REPORT" to "Festival Draws Record Crowds", "" to "School Choir Wins National Prize", "" to "Night Market Returns to Square",
    "EVENING" to "Ferry Service Restored", "" to "Word Arrives from Abroad", "" to "Mayor Opens New Park",
    "LATE EDITION" to "Harbour Lights Relit", "" to "Printers Work Through the Night",
)

/** Invented clippings, headlines and halftone photos on old paper, drawn once at the screen's size. */
private fun makeCollage(context: Context, w: Int, h: Int): Bitmap {
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val cv = android.graphics.Canvas(bmp)
    var sd = 11L
    fun r(): Float { sd = (sd * 16807L) % 2147483647L; return sd / 2147483647f }
    val serif = runCatching { ResourcesCompat.getFont(context, R.font.opening_oldstandard_bold) }.getOrNull() ?: Typeface.SERIF
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val ink = 0xFF2A2318.toInt()
    fun bars(l: Float, t: Float, ww: Float, b: Float, cols: Int, gap: Float) {
        val gw = (ww - (cols - 1) * gap) / cols
        val lh = max(2.4f, ww * .03f)
        paint.color = 0x6B2A2318
        paint.style = Paint.Style.FILL
        for (c in 0 until cols) {
            var yy = t
            while (yy < b - lh) {
                val f = if (yy + lh >= b - lh * 2 && r() < .5f) .5f else .82f + r() * .18f
                cv.drawRect(l + c * (gw + gap), yy, l + c * (gw + gap) + gw * f, yy + lh * .42f, paint)
                yy += lh
            }
        }
    }
    fun halftone(l: Float, t: Float, ww: Float, hh: Float) {
        cv.save(); cv.clipRect(l, t, l + ww, t + hh)
        paint.color = 0xFFEBE2CE.toInt(); cv.drawRect(l, t, l + ww, t + hh, paint)
        val s = max(2f, ww / 36f)
        val blobs = List(4) { floatArrayOf(l + r() * ww, t + hh * (.35f + r() * .65f), ww * (.15f + r() * .3f), .35f + r() * .4f) }
        paint.color = ink
        var yy = t
        while (yy < t + hh) {
            var xx = l
            while (xx < l + ww) {
                var v = .1f + .45f * ((yy - t) / hh)
                for (bl in blobs) { val d = hypot(xx - bl[0], yy - bl[1]) / bl[2]; if (d < 1) v += bl[3] * (1 - d * d) }
                v = v.coerceIn(0f, .95f)
                val rad = s * .5f * sqrt(v)
                if (rad > .2f) cv.drawCircle(xx + s / 2, yy + s / 2, rad, paint)
                xx += s
            }
            yy += s
        }
        cv.restore()
    }
    paint.color = 0xFFD9CCAE.toInt(); cv.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
    bars(w * .04f, h * .02f, w * .92f, h.toFloat(), 4, w * .03f)
    val tones = intArrayOf(0xFFEFE6D1.toInt(), 0xFFE6DBC0.toInt(), 0xFFF2EAD8.toInt(), 0xFFDED1B3.toInt())
    for (i in 0 until 15) {
        val cw = w * (.4f + r() * .32f)
        val ch = cw * (.75f + r() * .75f)
        val cx = w * (-.1f + r() * 1.2f)
        val cy = h * (-.05f + i / 14f * 1.1f) + (r() - .5f) * h * .08f
        val rot = (r() - .5f) * .3f
        cv.save(); cv.translate(cx, cy); cv.rotate(rot * 180f / PI.toFloat())
        paint.color = tones[i % 4]; paint.setShadowLayer(7f, 0f, 2f, 0x66000000)
        cv.drawRect(-cw / 2, -ch / 2, cw / 2, ch / 2, paint)
        paint.clearShadowLayer()
        val l = -cw / 2; val t = -ch / 2; val pad = cw * .07f
        var y = t + pad
        val hd = HEADS[i % HEADS.size]
        paint.color = ink; paint.typeface = serif
        if (hd.first.isNotEmpty()) {
            paint.textSize = cw * .045f; cv.drawText(hd.first, l + pad, y + cw * .045f, paint); y += cw * .06f
            cv.drawRect(l + pad, y, l + cw - pad, y + 1f, paint); y += cw * .03f
        }
        paint.textSize = cw * .105f
        val words = hd.second.split(' ')
        var line = ""
        val lines = mutableListOf<String>()
        for (wd in words) { val tt = if (line.isEmpty()) wd else "$line $wd"; if (paint.measureText(tt) > cw - 2 * pad && line.isNotEmpty()) { lines += line; line = wd } else line = tt }
        lines += line
        for (ln in lines) { cv.drawText(ln, l + pad, y + paint.textSize * .9f, paint); y += paint.textSize * 1.08f }
        y += cw * .02f; cv.drawRect(l + pad, y, l + cw - pad, y + 1.2f, paint); y += cw * .04f
        if (r() < .6f) { val ph = min((t + ch - pad - y) * .55f, cw * .6f); if (ph > 10) { halftone(l + pad, y, cw - 2 * pad, ph); y += ph + cw * .04f } }
        bars(l + pad, y, cw - 2 * pad, t + ch - pad, if (r() < .5f) 2 else 3, pad * .6f)
        cv.restore()
    }
    for (i in 0 until 7) {
        val sx = r() * w; val sy = r() * h; val sr = w * (.1f + r() * .25f)
        paint.shader = RadialGradient(sx, sy, sr, 0x2E78551E, 0x0078551E, Shader.TileMode.CLAMP)
        cv.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        paint.shader = null
    }
    return bmp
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
                    // Lede (startup v2): only Expressive's opening has choices; Classic and E-ink have their own.
                    // Lede (owner, 19 Dec): the Icon opening is the default; "By style" brings back each style's own.
                    androidx.compose.runtime.key(p.kind, p.ring, p.reveal, p.background) {
                        if (p.kind == OpeningKind.Icon) IconOpening(onFinished = {}, preview = true, signal = StartStyle.current() == StartStyle.Classic, paper = BriefStyle.paper) else LedeOpening(onFinished = {}, preview = true)
                    }
                }
                OpeningChoices("Opening", OpeningKind.entries.map { k -> Triple(k.label, if (k == OpeningKind.Icon) Icons.Outlined.Newspaper else Icons.Outlined.Category, k == p.kind) }) { p.setKind(context, OpeningKind.entries[it]) }
                Text(
                    if (p.kind == OpeningKind.Icon) "The app icon builds itself, then glides into the Feeds bar. In Classic the name, the blue swish and \"News, understood.\" join it in the middle. In E-ink it turns to ink on paper and steps to the bar."
                    else "Each style plays its own: the choices below are for Expressive. Classic plays Classic Signal and E-ink prints its masthead, the icon leading the name.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
                if (p.kind == OpeningKind.Style) {
                OpeningChoices("Final ring", OpeningRing.entries.map { r -> Triple(r.label, if (r == OpeningRing.None) Icons.Outlined.RadioButtonUnchecked else Icons.Outlined.Circle, r == p.ring) },
                    tints = listOf(Color(0xFF2D7FF9), Orange2, null)) { p.setRing(context, OpeningRing.entries[it]) }
                OpeningChoices("Reveal", OpeningReveal.entries.map { r -> Triple(r.label, if (r == OpeningReveal.Lens) Icons.Outlined.Camera else Icons.Outlined.Category, r == p.reveal) }) { p.setReveal(context, OpeningReveal.entries[it]) }
                OpeningChoices("Background", OpeningBackground.entries.map { b -> Triple(when (b) { OpeningBackground.None -> "None"; OpeningBackground.Ticker -> "Ticker"; OpeningBackground.Newspaper -> "Newspaper" }, when (b) { OpeningBackground.None -> Icons.Outlined.CropSquare; OpeningBackground.Ticker -> Icons.Outlined.ViewStream; OpeningBackground.Newspaper -> Icons.Outlined.Newspaper }, b == p.background) }) { p.setBackground(context, OpeningBackground.entries[it]) }
                }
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
