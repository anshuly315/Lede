package me.ash.reader.brief.looks

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import me.ash.reader.R
import me.ash.reader.brief.brand.LEDE_LETTERS_PATH
import me.ash.reader.brief.brand.LEDE_SWISH_PATH
import me.ash.reader.brief.brand.MARK_H
import me.ash.reader.brief.brand.MARK_W
import me.ash.reader.brief.brand.MARK_X
import me.ash.reader.brief.brand.MARK_Y
import me.ash.reader.brief.ui.GoogleSansFontFamily
import me.ash.reader.brief.ui.NewsreaderFontFamily
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.LedeMotion
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import androidx.compose.ui.graphics.SolidColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import me.ash.reader.brief.ui.LedeText

/** What the stage is playing: the first-run opening that glides into the tour, or a later start's opening. */
internal enum class StageMode { Intro, Startup }

// Brand colours (LedeBrand / LedeTokens).
internal val Navy = Color(0xFF0E244D)
internal val BrandBlue = Color(0xFF2D7FF9)
internal val Orange = Color(0xFFF25200)
internal val OrangeLight = Color(0xFFFF931E)
internal val Paper = Color(0xFFF4EFE6)
internal val Ink = Color(0xFF1A1A1A)

// The waves' point, in the mark's units.
private const val OX = 475.57f
private const val OY = 130f

private val WaveBrush = Brush.linearGradient(listOf(OrangeLight, Orange), start = Offset(OX, 58f), end = Offset(OX + 72f, OY))
private val SwishBrush = Brush.horizontalGradient(0f to Color(0x002D7FF9), .35f to Color(0xFF2D7FF9), 1f to Color(0x330A4EC4), startX = 110f, endX = 470f)

/** The night sky's stars, as in the mock-up (x, y on a 360 × 780 phone, size). */
internal val STARS = listOf(
    Triple(46f, 120f, 1f), Triple(300f, 96f, 1.4f), Triple(270f, 560f, .8f), Triple(70f, 610f, 1.2f),
    Triple(320f, 380f, .6f), Triple(30f, 420f, .6f), Triple(310f, 140f, 1.3f), Triple(40f, 90f, 1f),
)

/** Signal line's rings (dp) at rest in the middle, on the welcome page, and on Topics; and how warm the glow is. */
private val RINGS = listOf(floatArrayOf(60f, 110f, 170f, 240f, 320f), floatArrayOf(50f, 95f, 150f, 215f, 290f), floatArrayOf(30f, 60f, 100f, 150f, 210f))
private val RING_ALPHA = floatArrayOf(.22f, .15f, .1f, .065f, .045f)
private val WARM = floatArrayOf(.26f, .22f, .2f)

/** The parts drawn on the stage, made once. */
private class Kit(
    val letters: Path,
    val swish: Path,
    val star: Path,
    val art: ImageBitmap?,
    val texts: Map<String, TextLayoutResult>,
)

/** Where the Front page folio sits on its bottom row: the tour's buttons are laid out to leave it room. */
internal object FrontPageGeometry {
    const val BOTTOM_PAD = 20f
    const val BUTTON = 52f
    const val GAP = 12f
    const val ROW = 24f
}

/** Signal line's white sheet: its top (px from the screen's top) on the welcome page (b = 0) and from Topics on (b = 1). */
internal fun signalSheetTop(height: Float, top: Float, dp: Float, b: Float): Float = mixf(height * .405f, top + 52f * dp, b.coerceIn(0f, 1f))

/** How far the tour's page content has risen in (0..1) at [t] ms of the intro, per look. */
internal fun introRise(look: StartupLook, t: Float): Float = when (look) {
    StartupLook.FrontPage -> eIO(seg(t, 2350f, 3350f))
    StartupLook.Night -> eOut(seg(t, 2200f, 3000f))
    StartupLook.Signal -> if (t < 2200f) 0f else eOut(seg(t, 2250f, 3100f))
}

/** How far (dp) the page content travels up as it rises in. */
internal fun introTravel(look: StartupLook): Float = when (look) {
    StartupLook.FrontPage -> 60f
    StartupLook.Night -> 50f
    StartupLook.Signal -> 480f
}

/** The top bar's small things (Skip, the progress) fade in once the glide is done. */
internal fun introChrome(look: StartupLook, t: Float): Float = when (look) {
    StartupLook.FrontPage -> eOut(seg(t, 2700f, 3100f))
    StartupLook.Night -> eOut(seg(t, 3100f, 3500f))
    StartupLook.Signal -> eOut(seg(t, 2700f, 3150f))
}

/**
 * Lede (owner, 12 Dec): one look's stage: its background, the wordmark and the other shared elements, drawn
 * in one Canvas from the clock [ms] (the mock-ups' render(t)) and the tour's page position [pos], so nothing
 * recomposes per frame. In [StageMode.Intro] the opening glides into the tour's header; in
 * [StageMode.Startup] it ends in the middle instead: the mark grows about 6 % and everything fades.
 * [top] and [bottom] are the system bars' heights. E-ink: flat, no glow, stars, art or rings.
 */
@Composable
internal fun LookStage(
    look: StartupLook,
    ms: () -> Float,
    pos: () -> Float,
    mode: StageMode,
    top: Dp,
    bottom: Dp,
    modifier: Modifier = Modifier,
    pages: Int = 4,
    /** Lede (startup v2): 0..1, the Night opening handing over to Pick your style (the art dissolves into its shape). */
    handover: (() -> Float)? = null,
    /** Where the art dissolves to: Pick your style's shape (centre, radius in px), read at draw time. */
    shapeTarget: (() -> Pair<Offset, Float>?)? = null,
    /** Lede (owner, 22 Dec): the icon-becomes-the-book prologue plays first; [ms] then runs [BOOK_MS] longer. */
    book: Boolean = false,
) {
    val paper = BriefStyle.paper
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.surface.luminance() < .5f
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    // Lede (owner, 22 Dec): the painted open book again (the hero picture became the app icon's art on 19 Dec).
    val art = if (look == StartupLook.Night) ImageBitmap.imageResource(R.drawable.lede_night_art) else null
    val bookKit = if (book && look == StartupLook.Night) rememberBookKit() else null
    // The stars twinkle on their own clock; still when nothing may move.
    val twinkles = look == StartupLook.Night && !paper && LedeMotion.factor > 0f
    val twinkle: State<Float> =
        if (twinkles) rememberInfiniteTransition(label = "stars").animateFloat(0f, (2 * PI).toFloat(), infiniteRepeatable(tween(1885, easing = LinearEasing)), label = "twinkle")
        else remember { mutableFloatStateOf(0f) }
    val inkOnPaper = scheme.onSurface
    val surface = scheme.surface
    val kit = remember(look, density, dark, paper, art) {
        val texts = mutableMapOf<String, TextLayoutResult>()
        fun put(key: String, text: String, style: TextStyle) { texts[key] = measurer.measure(AnnotatedString(text), style) }
        val sans = TextStyle(fontFamily = GoogleSansFontFamily, fontWeight = FontWeight.Medium)
        when (look) {
            StartupLook.FrontPage -> {
                val ink = if (paper) inkOnPaper else Ink
                val dateStyle = sans.copy(fontSize = LedeText.Floor, letterSpacing = .08.em, color = ink)
                put("no", "NO. 1", dateStyle)
                put("date", SimpleDateFormat("EEEE d MMMM", Locale.getDefault()).format(Date()).uppercase(), dateStyle)
                put("edition", "YOUR EDITION", dateStyle)
                put("tag", "News, understood.", TextStyle(fontFamily = NewsreaderFontFamily, fontStyle = FontStyle.Italic, fontSize = 17.sp, color = if (paper) inkOnPaper else Color(0xFF333333)))
                val folio = TextStyle(fontFamily = NewsreaderFontFamily, fontStyle = FontStyle.Italic, fontSize = 12.sp, color = if (paper) inkOnPaper else Color(0xFF555555))
                for (i in 1..pages) put("folio$i", if (i == pages) "Last page" else "Page $i of $pages", folio)
            }
            StartupLook.Night -> put("tag", "NEWS, UNDERSTOOD.", sans.copy(fontSize = 12.sp, letterSpacing = .28.em, color = if (paper) inkOnPaper else Color.White.copy(alpha = .75f)))
            StartupLook.Signal -> put("tag", "NEWS, UNDERSTOOD.", sans.copy(fontSize = 14.sp, letterSpacing = 2.sp, color = if (paper) inkOnPaper else if (dark) Color(0xFFC9D6F2) else Color(0xFF4B5E86)))
        }
        val star = Path().apply {
            val pts = listOf(.5f to 0f, .6f to .4f, 1f to .5f, .6f to .6f, .5f to 1f, .4f to .6f, 0f to .5f, .4f to .4f)
            pts.forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x - .5f, y - .5f) else lineTo(x - .5f, y - .5f) }
            close()
        }
        Kit(
            letters = PathParser().parsePathString(LEDE_LETTERS_PATH).toPath(),
            swish = PathParser().parsePathString(LEDE_SWISH_PATH).toPath(),
            star = star,
            art = art,
            texts = texts,
        )
    }
    val topPx = with(density) { top.toPx() }
    val bottomPx = with(density) { bottom.toPx() }
    val d = density.density
    Canvas(
        modifier.fillMaxSize().graphicsLayer {
            if (mode == StageMode.Startup) alpha = 1f - endOf(if (bookKit != null) ms() - BOOK_MS else ms())
        },
    ) {
        val raw = ms()
        // With the prologue the stage's own clock starts once it has played.
        val clock = if (bookKit != null) max(0f, raw - BOOK_MS) else raw
        // Later starts: the look plays up to its full mark (holdEnd), holds it, then ends in the middle at STARTUP_HOLD.
        val t = if (mode == StageMode.Startup) min(clock, look.holdEnd) else clock
        val p = pos()
        val grow = if (mode == StageMode.Startup) 1f + .06f * endOf(clock) else 1f
        val intro = mode == StageMode.Intro
        when (look) {
            StartupLook.FrontPage -> frontPage(kit, t, p, intro, grow, topPx, bottomPx, d, paper, if (paper) surface else Paper, if (paper) inkOnPaper else Ink, pages)
            StartupLook.Night -> {
                night(kit, t, p, intro, grow, topPx, d, paper, surface, inkOnPaper, twinkle.value, pages, handover?.invoke() ?: 0f, shapeTarget?.invoke(), if (bookKit != null) bookArtIn(raw) else -1f)
                // The prologue's cut pieces land on the art where it rests, so they hand over without a jump.
                if (bookKit != null) bookPrologue(bookKit, raw, size.width / 2f, size.height * .372f, min(240f * d, size.width * .667f), d)
            }
            StartupLook.Signal -> signal(kit, t, p, intro, grow, topPx, d, paper, dark, surface, inkOnPaper)
        }
    }
}

/** Later starts: 0..1 through the ending in the middle. */
private fun endOf(t: Float): Float = eIO(seg(t, STARTUP_HOLD, STARTUP_HOLD + END_MS))

/**
 * The wordmark from its own paths: the crop box's top-left at ([x], [y]) and [w] wide. The letters can slide
 * ([lettersDx]) and settle from a scale; the waves draw by [inner] and [outer]; the swish sweeps in by [swish].
 * [grow] scales the whole mark about its centre (the ending in the middle).
 */
private fun DrawScope.drawMark(
    kit: Kit, x: Float, y: Float, w: Float, ink: Color,
    alpha: Float = 1f, lettersAlpha: Float = 1f, lettersDx: Float = 0f, letterScale: Float = 1f,
    inner: Float = 1f, outer: Float = 1f, swish: Float = 1f, grow: Float = 1f,
) {
    if (alpha <= 0f || w <= 0f) return
    val k = w / MARK_W
    val cx = x + w / 2f
    val cy = y + w * MARK_H / MARK_W / 2f
    withTransform({
        scale(grow, grow, Offset(cx, cy))
        translate(x - MARK_X * k, y - MARK_Y * k)
        scale(k, k, Offset.Zero)
    }) {
        if (swish > 0f) clipRect(left = MARK_X, top = 0f, right = MARK_X + MARK_W * swish, bottom = 400f) {
            drawPath(kit.swish, SwishBrush, alpha = alpha)
        }
        if (lettersAlpha > 0f) withTransform({
            translate(lettersDx / k, 0f)
            scale(letterScale, letterScale, Offset(300f, 140f))
        }) {
            drawPath(kit.letters, ink, alpha = (alpha * lettersAlpha).coerceIn(0f, 1f))
        }
        val st = Stroke(16f, cap = StrokeCap.Round)
        if (inner > 0f) drawArc(WaveBrush, -90f, 90f * inner, false, topLeft = Offset(OX - 40f, OY - 40f), size = Size(80f, 80f), alpha = alpha, style = st)
        if (outer > 0f) drawArc(WaveBrush, -90f, 90f * outer, false, topLeft = Offset(OX - 72f, OY - 72f), size = Size(144f, 144f), alpha = alpha, style = st)
    }
}

/** A newspaper double rule (3 dp over 1 dp), drawn out from its centre by [r]. */
private fun DrawScope.doubleRule(x: Float, y: Float, w: Float, r: Float, ink: Color, d: Float, alpha: Float = 1f) {
    if (r <= 0f || alpha <= 0f) return
    val ww = w * r
    val l = x + (w - ww) / 2f
    drawRect(ink, Offset(l, y), Size(ww, 3f * d), alpha = alpha)
    drawRect(ink, Offset(l, y + 6f * d), Size(ww, 1f * d), alpha = alpha)
}

private fun DrawScope.text(kit: Kit, key: String, x: Float, y: Float, alpha: Float) {
    val l = kit.texts[key] ?: return
    if (alpha > 0f) drawText(l, topLeft = Offset(x, y), alpha = alpha.coerceIn(0f, 1f))
}

private fun Kit.width(key: String): Float = texts[key]?.size?.width?.toFloat() ?: 0f
private fun Kit.height(key: String): Float = texts[key]?.size?.height?.toFloat() ?: 0f

// ---- Front page (animA.html) ----

private fun DrawScope.frontPage(kit: Kit, t: Float, p: Float, intro: Boolean, grow: Float, top: Float, bottom: Float, d: Float, paper: Boolean, bg: Color, ink: Color, pages: Int) {
    val w = size.width
    val h = size.height
    drawRect(bg)
    val glide = if (intro) eIO(seg(t, 1800f, 3000f)) else 0f
    val out = if (intro) eIO(seg(t, 1750f, 2500f)) else 0f
    val rules = eOut(seg(t, 0f, 500f))
    val date = eOut(seg(t, 300f, 700f))
    val stamp = seg(t, 400f, 760f)
    val tag = eOut(seg(t, 950f, 1250f))
    // The mast at rest in the middle, and in the header.
    val mw0 = min(280f * d, w - 80f * d)
    val mh0 = mw0 * MARK_H / MARK_W
    val mx0 = (w - mw0) / 2f
    val my0 = h * .46f - mh0 / 2f
    val rw0 = mw0 + 24f * d
    val rx0 = (w - rw0) / 2f
    val mw1 = 92f * d
    val mx1 = 22f * d
    val my1 = top + 14f * d
    // The top rule, the date line and the thin rule draw, then drift up and leave.
    if (out < 1f) {
        val up = -out * 30f * d
        doubleRule(rx0, my0 - 34f * d + up, rw0, rules, ink, d, 1f - out)
        val dy = my0 - 22f * d + up
        val da = date * (1f - out)
        text(kit, "no", rx0, dy, da)
        text(kit, "date", (w - kit.width("date")) / 2f, dy, da)
        text(kit, "edition", rx0 + rw0 - kit.width("edition"), dy, da)
        val tw = rw0 * rules
        drawRect(ink, Offset(rx0 + (rw0 - tw) / 2f, my0 - 4f * d + up), Size(tw, 1f * d), alpha = 1f - out)
        text(kit, "tag", (w - kit.width("tag")) / 2f, my0 + mh0 + 19f * d - out * 40f * d, tag * (1f - out))
    }
    // The lower double rule glides up to become the header's rule.
    val by0 = my0 + mh0 + 5f * d
    val by1 = my1 + mw1 * MARK_H / MARK_W + 5f * d
    withTransform({ scale(grow, grow, Offset(w / 2f, h * .46f)) }) {
        doubleRule(mixf(rx0, 22f * d, glide), mixf(by0, by1, glide), mixf(rw0, w - 44f * d, glide), rules, ink, d)
    }
    // The mast stamps in (its scale settling from 1.08) and the waves draw, with no swish; then it glides to the header.
    val sk = if (stamp < 1f) 1.08f - .08f * eOut(stamp) else 1f
    drawMark(
        kit, mixf(mx0, mx1, glide), mixf(my0, my1, glide), mixf(mw0, mw1, glide), if (paper) ink else Navy,
        lettersAlpha = min(1f, stamp * 2f), letterScale = sk,
        inner = eOut(seg(t, 750f, 1000f)), outer = eOut(seg(t, 850f, 1150f)), swish = 0f, grow = grow,
    )
    // The folio: bottom-left on the welcome page, then it glides to the top right and the page number turns.
    if (intro) {
        val fo = eOut(seg(t, 2700f, 3100f))
        if (fo > 0f) {
            val fg = p.coerceIn(0f, 1f)
            val n = floor(p.coerceIn(0f, (pages - 1).toFloat())).toInt()
            val frac = p - n
            val turn = seg(frac, .33f, .66f)
            val rowMid = h - bottom - (FrontPageGeometry.BOTTOM_PAD + FrontPageGeometry.BUTTON + FrontPageGeometry.GAP + FrontPageGeometry.ROW / 2f) * d
            val topMid = my1 + mw1 * MARK_H / MARK_W * .45f
            for ((i, a) in listOf(n to 1f - turn, (n + 1) to turn)) {
                if (i >= pages || a <= 0f) continue
                val key = "folio${i + 1}"
                val fw = kit.width(key)
                val fh = kit.height(key)
                text(kit, key, mixf(22f * d, w - 22f * d - fw, fg), mixf(rowMid, topMid, fg) - fh / 2f, fo * a)
            }
        }
    }
}

// ---- Night edition (animB2.html, the feathered icon) ----

private fun DrawScope.night(kit: Kit, t: Float, p: Float, intro: Boolean, grow: Float, top: Float, d: Float, paper: Boolean, surface: Color, inkOnPaper: Color, twinkle: Float, pages: Int, ho: Float = 0f, target: Pair<Offset, Float>? = null, artIn: Float = -1f) {
    val w = size.width
    val h = size.height
    // Lede (startup v2): during the hand-over the sky gives way to Pick your style underneath.
    val sky = 1f - eIO(seg(ho, .15f, .85f))
    if (paper) drawRect(surface, alpha = sky)
    else drawRect(Brush.radialGradient(0f to Color(0xFF1F4FB8), .48f to Navy, 1f to Color(0xFF06142F), center = Offset(w / 2f, h * .18f), radius = max(w, h) * .75f), alpha = sky)
    // Stars, each fading in in turn and twinkling.
    if (!paper) STARS.forEachIndexed { i, (sx, sy, s) ->
        val a = eOut(seg(t, 60f * i, 60f * i + 500f))
        if (a <= 0f) return@forEachIndexed
        val tw = .75f + .25f * sin(twinkle + i * 1.7f)
        val sz = 10f * d * s * (.6f + .4f * a)
        withTransform({
            translate(sx / 360f * w + 5f * d, sy / 780f * h + 5f * d)
            scale(sz, sz, Offset.Zero)
        }) { drawPath(kit.star, Color.White, alpha = (a * tw * sky).coerceIn(0f, 1f)) }
    }
    val dg = if (intro) eIO(seg(t, 1800f, 3100f)) else 0f
    // After the prologue ([artIn] 0..1) the art is already in its place and only fades in under the cut pieces.
    val fl = if (artIn >= 0f) 1f else eOut(seg(t, 200f, 900f))
    val pr = p.coerceIn(0f, 1f)
    // The icon's art feathered in a circle: solid in the middle, then a long soft (bell-shaped) falloff that is fully
    // clear at 46% of the picture's width, well inside its own edge. No clip, no disc or glow behind it: a hard clip
    // or a straight-line falloff left a faint ring on the phone (12 Dec). Into the welcome page it grows past the
    // screen and dissolves into the sky.
    val aw0 = min(240f * d, w * .667f)
    val acy0 = h * .372f
    val art = kit.art
    if (art != null) {
        val parallax = !paper
        val hk = eIO(ho)
        val tr = target
        var aw = mixf(aw0, w * 1.61f, dg) * (.9f + .1f * fl)
        val drift = if (parallax) 70f * d * pr + 25f * d * (p - 1f).coerceIn(0f, 2f) else 0f
        var acx = w / 2f - drift
        var acy = mixf(acy0, h * .32f, dg) + (1f - fl) * 30f * d
        if (ho > 0f && tr != null) {
            // The art grows to the picker's shape and moves onto it.
            aw = mixf(aw, tr.second * 2.3f, hk)
            acx = mixf(acx, tr.first.x, hk)
            acy = mixf(acy, tr.first.y, hk)
        }
        val dim = if (parallax) mixf(1f, .6f, pr) * (1f - .12f * (p - 1f).coerceIn(0f, 2f)) else 1f - dg
        val alpha = fl * (if (artIn >= 0f) artIn else 1f) * mixf(1f, .24f, dg) * dim * (1f - eIO(seg(ho, .35f, 1f)))
        if (alpha > .003f) {
            val left = acx - aw / 2f
            val topY = acy - aw / 2f
            val m1 = mixf(.30f, .22f, dg)
            val f = { k: Float -> m1 + (1f - m1) * k } // a stop between the solid middle and the rim
            // The hand-over: the feathered edge becomes the cookie's outline as it grows.
            val clip = if (ho > 0f) expressivePath(Offset(acx, acy), aw * mixf(.6f, .43f, hk), 0f, (t + ho * 1100f) / TURN_MS * 6.2832f) else null
            drawIntoCanvas { c ->
                c.saveLayer(Rect(0f, 0f, w, h), Paint())
                if (clip != null) c.clipPath(clip)
                drawImage(art, dstOffset = IntOffset(left.toInt(), topY.toInt()), dstSize = IntSize(aw.toInt().coerceAtLeast(1), aw.toInt().coerceAtLeast(1)), alpha = alpha.coerceIn(0f, 1f), filterQuality = FilterQuality.Medium)
                drawRect(
                    Brush.radialGradient(
                        0f to Color.Black, m1 to Color.Black,
                        f(.2f) to Color.Black.copy(alpha = .93f), f(.4f) to Color.Black.copy(alpha = .72f),
                        f(.6f) to Color.Black.copy(alpha = .42f), f(.8f) to Color.Black.copy(alpha = .15f),
                        f(.92f) to Color.Black.copy(alpha = .03f), 1f to Color.Transparent,
                        center = Offset(acx, acy), radius = aw * mixf(.46f, .9f, hk),
                    ),
                    // Lede (13 Dec): over the whole layer, not just the picture's square: the picture is drawn at whole
                    // pixels, so a 1 px strip of its top and left edge fell outside a square mask and showed as a faint line.
                    topLeft = Offset.Zero, size = Size(w, h), blendMode = BlendMode.DstIn,
                )
                c.restore()
            }
        }
    }
    // The white wordmark rises under the art; then it glides to the top left.
    val wd = eOut(seg(t, 1000f, 1500f))
    val wg = if (intro) eIO(seg(t, 1800f, 2900f)) else 0f
    val ww0 = min(NIGHT_MARK_DP * d, w * NIGHT_MARK_MAX)
    val wx0 = (w - ww0) / 2f
    val wy0 = acy0 - aw0 / 2f + NIGHT_MARK_TOP_DP * d * (aw0 / (240f * d))
    val ww1 = 74f * d
    val wx1 = 22f * d
    val wy1 = top + 22f * d
    val ww = mixf(ww0, ww1, wg)
    val wx = mixf(wx0, wx1, wg)
    val wy = mixf(wy0, wy1, wg)
    val ink = if (paper) inkOnPaper else Color.White
    if (ho <= 0f) drawMark(kit, wx, wy + (1f - wd) * 18f * d, ww, ink, lettersAlpha = wd, inner = eOut(seg(t, 1050f, 1350f)), outer = eOut(seg(t, 1150f, 1450f)), swish = 0f, grow = grow)
    // The swish rides under the wordmark, then eases up in a gentle arc to become the first progress bar.
    val rib = eOut(seg(t, 1150f, 1550f))
    val barsY = top + 12f * d
    val segW = (w - 72f * d) / 4f
    fun segStart(i: Int) = 24f * d + i * (segW + 8f * d)
    if (rib > 0f && ho <= 0f) {
        val ks = ww / (230f * d)
        val hh = if (intro) eIO(seg(t, 2650f, 3450f)) else 0f
        val ext = (p.coerceIn(0f, (pages - 1).toFloat())) * (segW + 8f * d) * hh
        // Lede (owner, 13 Dec): under the wordmark it is the logo's own swish (a filled crescent, a point at each
        // end, full in the middle) in the logo's colours, placed as the mark places it. Lifting to become the
        // first progress bar it changes shape, not swaps: its upper and lower edges glide to the bar's top and
        // bottom edges, the ends round off into the bar's caps, and its colours turn into the bar's.
        val k = ww / MARK_W
        val wyL = wy + (1f - wd) * 18f * d
        fun mark(px: Float, py: Float) = Offset(wx + (px - MARK_X) * k, wyL + (py - MARK_Y) * k)
        val upper = listOf(110f to 236f, 260f to 196f, 470f to 190f, 467.57f to 214f).map { (x, y) -> mark(x, y) }
        val lower = listOf(110f to 236f, 270f to 210f, 470f to 204f, 467.57f to 214f).map { (x, y) -> mark(x, y) }
        val half = 2f * d
        fun toBar(o: Offset, i: Int, dy: Float): Offset {
            val bar = Offset(segStart(0) + i / 3f * segW + ext * i / 3f, barsY + dy)
            return Offset(mixf(o.x, bar.x, hh), mixf(o.y, bar.y, hh) - sin(PI.toFloat() * hh) * 10f * d * (1f - i * .15f))
        }
        val up = upper.mapIndexed { i, o -> toBar(o, i, -half) }
        val lo = lower.mapIndexed { i, o -> toBar(o, i, half) }
        val shape = Path().apply {
            moveTo(up[0].x, up[0].y); cubicTo(up[1].x, up[1].y, up[2].x, up[2].y, up[3].x, up[3].y)
            lineTo(lo[3].x, lo[3].y); cubicTo(lo[2].x, lo[2].y, lo[1].x, lo[1].y, lo[0].x, lo[0].y); close()
        }
        fun mid(a: Offset, b: Offset) = Offset((a.x + b.x) / 2f, (a.y + b.y) / 2f)
        val r0 = (lo[0] - up[0]).getDistance() / 2f
        val r3 = (lo[3] - up[3]).getDistance() / 2f
        val spine = Path().apply { val m = (0..3).map { mid(up[it], lo[it]) }; moveTo(m[0].x, m[0].y); cubicTo(m[1].x, m[1].y, m[2].x, m[2].y, m[3].x, m[3].y) }
        val left = minOf(up[0].x, lo[0].x) - r0 - 2f * d
        val right = maxOf(up.maxOf { it.x }, lo.maxOf { it.x }) + r3 + 2f * d
        withTransform({ scale(grow, grow, Offset(wx + ww / 2f, wy + ww * MARK_H / MARK_W / 2f)) }) {
            clipRect(left = left, top = 0f, right = left + (right - left) * rib, bottom = h) {
                val logo = if (paper) SolidColor(inkOnPaper)
                    else Brush.horizontalGradient(0f to Color(0x002D7FF9), .35f to Color(0xFF2D7FF9), 1f to Color(0x330A4EC4), startX = mark(110f, 0f).x, endX = mark(470f, 0f).x)
                val bar = if (paper) SolidColor(inkOnPaper)
                    else Brush.horizontalGradient(listOf(Color(0xFF5B9BFF), BrandBlue), startX = segStart(0), endX = w - 24f * d)
                if (!paper && hh > 0f) drawPath(spine, BrandBlue.copy(alpha = .35f), alpha = hh, style = Stroke(mixf(12f * ks, 9f, hh) * d, cap = StrokeCap.Round))
                for ((brush, a) in listOf(logo to 1f - hh, bar to hh)) {
                    if (a <= 0f) continue
                    drawPath(shape, brush, alpha = a)
                    if (r0 > .3f) drawCircle(brush, r0, mid(up[0], lo[0]), alpha = a)
                    if (r3 > .3f) drawCircle(brush, r3, mid(up[3], lo[3]), alpha = a)
                }
            }
        }
    }
    // The other progress segments fade in once the bar has landed; the bar takes each one over in turn.
    val so = if (intro) eOut(seg(t, 3100f, 3500f)) else 0f
    if (so > 0f) for (i in 1 until pages) {
        val a = so * (i - p).coerceIn(0f, 1f)
        if (a > 0f) drawLine((if (paper) inkOnPaper else Color.White).copy(alpha = .22f), Offset(segStart(i) + 2f * d, barsY), Offset(segStart(i) + segW - 2f * d, barsY), strokeWidth = 4f * d, cap = StrokeCap.Round, alpha = a)
    }
    // "NEWS, UNDERSTOOD." under the wordmark, lifting away as the welcome page arrives.
    val wo = if (intro) eOut(seg(t, 1800f, 2300f)) else 0f
    text(kit, "tag", (w - kit.width("tag")) / 2f, wy0 + 102f * d * (ww0 / (230f * d)) + (1f - wd) * 18f * d - eIO(ho) * 14f * d, wd * (1f - wo) * (1f - seg(ho, 0f, .45f)))
}

// ---- Signal line (anim4.html, today's Classic Signal with rings) ----

private fun DrawScope.signal(kit: Kit, t: Float, p: Float, intro: Boolean, grow: Float, top: Float, d: Float, paper: Boolean, dark: Boolean, surface: Color, inkOnPaper: Color) {
    val w = size.width
    val h = size.height
    val base = if (paper) surface else if (dark) Color(0xFF0A1A3A) else Color(0xFFF3F6FB)
    drawRect(base)
    val a = if (intro) eIO(seg(t, 2050f, 3050f)) else 0f
    val b = if (intro) p.coerceIn(0f, 1f) else 0f
    // The mark at rest (as Classic Signal places it), at the welcome page's hero spot, and small at the top left.
    val w0 = min(w * .62f, 260f * d)
    val h0 = w0 * MARK_H / MARK_W
    val x0 = (w - w0) / 2f
    val y0 = (h - h0) / 2f - h0 * .15f
    val w1 = min(210f * d, w * .58f)
    val x1 = (w - w1) / 2f
    val y1 = top + 96f * d
    val w2 = 92f * d
    val x2 = 22f * d
    val y2 = top + 2f * d
    val mw = mixf(mixf(w0, w1, a), w2, b)
    val mx = mixf(mixf(x0, x1, a), x2, b)
    val my = mixf(mixf(y0, y1, a), y2, b)
    val sc = mw / (223f * d)
    val o = Offset(mx + (OX - MARK_X) / MARK_W * mw, my + (OY - MARK_Y) / MARK_W * mw)
    val glow = eOut(seg(t, 0f, 450f))
    if (!paper) {
        val warm = mixf(mixf(WARM[0], WARM[1], a), WARM[2], b)
        drawRect(Brush.radialGradient(0f to Color(0xFFFF8A2A).copy(alpha = warm * glow), .6f to Color(0x00FF8A2A), center = o, radius = 380f * d))
        val centre = if (dark) Color(0xFF16316B) else Color.White
        drawRect(Brush.radialGradient(0f to centre.copy(alpha = glow), .7f to centre.copy(alpha = 0f), center = Offset(w / 2f, h * .4f), radius = 470f * d))
        drawRect(Brush.radialGradient(0f to BrandBlue.copy(alpha = .16f), .6f to BrandBlue.copy(alpha = 0f), center = Offset(w * 1.1f, -h * .1f), radius = 460f * d))
        // Five fine rings round the waves' point, following it.
        val rin = eOut(seg(t, 700f, 1400f))
        if (rin > 0f) for (i in 0 until 5) {
            val r = mixf(mixf(RINGS[0][i], RINGS[1][i], a), RINGS[2][i], b) * d * (.7f + .3f * rin)
            drawCircle(Orange, radius = r, center = o, alpha = RING_ALPHA[i] * rin, style = Stroke(1f * d))
        }
        // The ripples and the point the signal starts from.
        for (r in floatArrayOf(seg(t, 120f, 1000f), seg(t, 380f, 1260f))) if (r > 0f && r < 1f) {
            drawCircle(Color(0xFFFF7A1A), radius = (4f + 75f * eOut(r)) * d * sc, center = o, alpha = .85f * (1f - r), style = Stroke((2.5f - 1.5f * r) * d))
        }
        val dot = eOut(seg(t, 60f, 300f)) * (1f - eOut(seg(t, 700f, 1000f)))
        if (dot > 0f) drawCircle(Orange, radius = 4.3f * d * sc, center = o, alpha = dot)
    }
    // The frosted sheet rises holding the page; from Topics on it reaches up under the small mark.
    if (intro && t >= 2200f) {
        val up = eOut(seg(t, 2250f, 3100f))
        val st = signalSheetTop(h, top, d, b) + (1f - up) * 480f * d
        val r = 30f * d
        val sheet = Path().apply { addRoundRect(RoundRect(Rect(0f, st, w, h + r), topLeft = CornerRadius(r), topRight = CornerRadius(r))) }
        if (!paper) drawRect(Brush.verticalGradient(0f to Color(0x00000000), 1f to Color(0x0F0E244D), startY = st - 14f * d, endY = st + 2f * d), topLeft = Offset(0f, st - 14f * d), size = Size(w, 16f * d))
        drawPath(sheet, if (paper) surface else if (dark) Color(0xF0132A55) else Color(0xEBFFFFFF))
        if (paper) drawPath(sheet, inkOnPaper.copy(alpha = .5f), style = Stroke(1f * d))
    }
    // The mark: the ripple, the waves draw, "Lede" slides in, the swish sweeps.
    val word = eOut(seg(t, 620f, 1120f))
    drawMark(
        kit, mx, my, mw, if (paper) inkOnPaper else if (dark) Color.White else Navy,
        lettersAlpha = word, lettersDx = (1f - word) * -30f * d * sc,
        inner = eOut(seg(t, 220f, 620f)), outer = eOut(seg(t, 380f, 800f)), swish = eOut(seg(t, 900f, 1400f)), grow = grow,
    )
    val tag = eOut(seg(t, 1150f, 1550f)) * (1f - eOut(seg(t, 1900f, 2150f)))
    text(kit, "tag", (w - kit.width("tag")) / 2f, h / 2f + h0 * .75f - kit.height("tag") / 2f, tag)
    // Phone-style signal bars, one more filled on each page; they move to the right on Topics.
    if (intro) {
        val bo = eOut(seg(t, 2700f, 3150f))
        if (bo > 0f) {
            val bx = mixf(22f * d, w - 22f * d - 29f * d, b)
            val by = mixf(top + 10f * d, top + 14f * d, b) + 18f * d
            val idle = if (paper) inkOnPaper.copy(alpha = .3f) else if (dark) Color(0xFF33456B) else Color(0xFFD5DBE7)
            val on = if (paper) inkOnPaper else Orange
            for (i in 0 until 4) {
                val fill = (p + 1f - i).coerceIn(0f, 1f)
                val bh = (6f + 4f * i) * d
                drawRoundRect(lerp(idle, on, fill), Offset(bx + i * 8f * d, by - bh), Size(5f * d, bh), CornerRadius(2f * d), alpha = bo)
            }
        }
    }
}


// Lede (owner, 22 Dec, opening-book mock-up): the Night opening's wordmark a little larger (it was 230 dp wide,
// 250 dp under the art's top): its width, its share of a narrow screen, and how far under the art's top it sits.
private const val NIGHT_MARK_DP = 266f
private const val NIGHT_MARK_MAX = .74f
private const val NIGHT_MARK_TOP_DP = 244f

/** Lede (startup v2): where the Night opening's wordmark rests (its crop box, px) in a [w] × [h] window. */
internal fun nightMarkRect(w: Float, h: Float, d: Float): Rect {
    val aw0 = min(240f * d, w * .667f)
    val acy0 = h * .372f
    val ww0 = min(NIGHT_MARK_DP * d, w * NIGHT_MARK_MAX)
    val wx0 = (w - ww0) / 2f
    val wy0 = acy0 - aw0 / 2f + NIGHT_MARK_TOP_DP * d * (aw0 / (240f * d))
    return Rect(wx0, wy0, wx0 + ww0, wy0 + ww0 * MARK_H / MARK_W)
}
