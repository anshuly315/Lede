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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
    StartStyle.Eink -> 1300f
}

/** And where it ends. */
internal fun StartStyle.bridgeEnd(): Float = when (this) {
    StartStyle.Classic -> CLASSIC_LEAD + 2950f
    StartStyle.Expressive -> 4400f // (was 3150)
    StartStyle.Eink -> 1700f
}

/** Classic: the hand disc's glide to the curves' origin before Classic Signal starts. */
internal const val CLASSIC_LEAD = 500f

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
        StartStyle.Eink -> EinkBridge({ clock.value })
        StartStyle.Classic -> StartupTheme(StartStyle.Classic) { me.ash.reader.brief.splash.ClassicSignalBridge({ clock.value - CLASSIC_LEAD }, start, CLASSIC_LEAD) }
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
                val c = Offset(mixf(from.x, w / 2f, glide), mixf(from.y, h * .48f, glide))
                val r = mixf(144f * .36f, 250f * .36f, glide) * d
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
            FlyingWordmark(ms, w, h, anchor, arrive = 250f to 1350f, fly = 3500f to 4300f, centreY = .42f, restOnDark = dark)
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

// ---- E-ink ----

/**
 * One big paper page: a masthead of the thin sun cutout beside Lede, a double rule with the date line, columns set
 * once. It steps (no motion), then the wordmark is at the top of Feeds.
 */
@Composable
private fun EinkBridge(ms: () -> Float) {
    StartupTheme(StartStyle.Eink) {
        val scheme = MaterialTheme.colorScheme
        // The page shows until the hand-over step, then Feeds.
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = if (ms() < 1600f) 1f else 0f }.background(scheme.surface)) {
            PaperEdition(
                top = { Text("NO. 1", style = edLabel, color = scheme.onSurface) },
                topRight = { Text("YOUR EDITION", style = edLabel, color = scheme.onSurface) },
                columns = true,
            )
        }
    }
}

private val edLabel = TextStyle(fontFamily = GoogleSansFontFamily, fontWeight = FontWeight.Medium, fontSize = me.ash.reader.brief.ui.LedeText.Floor, letterSpacing = .10.em)

/** A paper front page: the sun and Lede masthead, a double rule with a date line, and (optionally) columns. */
@Composable
internal fun PaperEdition(
    top: @Composable () -> Unit,
    topRight: @Composable () -> Unit,
    columns: Boolean,
    ears: Pair<String?, String?> = null to null,
    vol: String? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val ink = scheme.onSurface
    val date = remember { java.text.SimpleDateFormat("EEEE d MMMM yyyy", java.util.Locale.getDefault()).format(java.util.Date()).uppercase() }
    Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 22.dp, vertical = 24.dp).widthIn(max = 560.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (vol != null) {
            Row(Modifier.fillMaxWidth()) {
                Text(vol, style = edLabel, color = ink)
                Spacer(Modifier.weight(1f))
                Text("EST. 2026", style = edLabel, color = ink)
            }
            Spacer(Modifier.height(6.dp))
            Box(Modifier.fillMaxWidth().height(4.dp).background(ink))
            Spacer(Modifier.height(14.dp))
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Ear(ears.first, TextAlign.Start, Modifier.weight(1f))
            if (vol == null) {
                Canvas(Modifier.size(54.dp, 32.dp)) { drawWoodcutSun(Offset(size.width / 2f, size.height * .95f), size.height * .7f, ink, 1.2f.dp.toPx()) }
                Spacer(Modifier.width(8.dp))
            }
            LedeWordmark(54.dp, swish = true, showTag = false)
            Ear(ears.second, TextAlign.End, Modifier.weight(1f))
        }
        if (vol != null) Canvas(Modifier.size(64.dp, 30.dp)) { drawWoodcutSun(Offset(size.width / 2f, size.height * .95f), size.height * .8f, ink, 1.2f.dp.toPx()) }
        Spacer(Modifier.height(10.dp))
        EinkDoubleRule()
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
            top()
            Spacer(Modifier.weight(1f))
            Text(date, style = edLabel, color = ink, maxLines = 1)
            Spacer(Modifier.weight(1f))
            topRight()
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(ink))
        if (columns) {
            Spacer(Modifier.height(16.dp))
            Canvas(Modifier.fillMaxWidth().weight(1f)) {
                val w = size.width; val h = size.height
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
        } else {
            Spacer(Modifier.height(18.dp))
            Text("News, understood.", style = TextStyle(fontFamily = NewsreaderFontFamily, fontStyle = FontStyle.Italic, fontSize = 18.sp), color = ink)
        }
    }
}

@Composable
private fun Ear(text: String?, align: TextAlign, modifier: Modifier) {
    Box(modifier) {
        if (text != null) Text(
            text, style = TextStyle(fontFamily = NewsreaderFontFamily, fontSize = 11.sp, lineHeight = 14.sp), color = MaterialTheme.colorScheme.onSurface, textAlign = align,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
        )
    }
}

/**
 * Later starts in E-ink: a still masthead (Vol. I · No. N / Est. 2026, a heavy rule, Lede between its two ears, the
 * woodcut sun, the date and "Your edition", a double rule and "News, understood."). It shows as a step, then Feeds.
 */
@Composable
fun EinkMasthead(onFinished: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val number = remember { EinkEdition.next(context) }
    // Lede (owner, 15 Dec: as the approved mock-up): the left ear shows the last refresh's count when there is one.
    remember {
        me.ash.reader.brief.feeds.NewSinceRefresh.init(context)
        EinkEdition.newSinceLast = runCatching { me.ash.reader.brief.feeds.NewSinceRefresh.of(context.currentAccountId) }.getOrNull()
        0
    }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(1600)
        onFinished()
    }
    StartupTheme(StartStyle.Eink) {
        val scheme = MaterialTheme.colorScheme
        LookSystemBars(!startupDark())
        Box(Modifier.fillMaxSize().background(scheme.surface)) {
            PaperEdition(
                top = { },
                topRight = { Text("YOUR EDITION", style = edLabel, color = scheme.onSurface) },
                columns = false,
                ears = EinkEdition.ears,
                vol = "VOL. I · NO. $number",
            )
        }
    }
}

/** The E-ink masthead's edition number (one per start) and its ears' counts, when the app knows them. */
internal object EinkEdition {
    /** Set by the app when it knows them; an ear is hidden while its count is unknown. */
    @Volatile var newSinceLast: Int? = null
    @Volatile var topics: Int? = null

    val ears: Pair<String?, String?>
        get() = newSinceLast?.let { "Today, $it new since you last read" } to topics?.let { "News in $it of your topics" }

    fun next(context: android.content.Context): Int {
        val p = context.applicationContext.getSharedPreferences("lede_opening", android.content.Context.MODE_PRIVATE)
        val n = p.getInt("eink_edition", 0) + 1
        p.edit().putInt("eink_edition", n).apply()
        return n
    }
}
