package me.ash.reader.brief.ui

import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import android.app.Activity
import android.content.ContextWrapper
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import me.ash.reader.R
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle

/** Lede: how the Settings header is drawn (Advanced settings → Look). */
enum class SettingsHeaderStyle(val label: String, val desc: String) {
    Banner("Banner", "The picture banner with a big title"),
    Plain("Plain title", "A big title on the page, no banner"),
    Compact("Compact", "A small title row with the search bar"),
}

/** Lede: the chosen Settings header style. */
/** Lede: whether Settings' scrolled bar is showing (the banner then leaves the status bar icons to it). */
internal object SettingsBarState {
    var pinned = false
    /** Lede (owner, 11 Dec): the Classic banner's lower edge in px, where the soft background starts; 0 = from the top. */
    var softTop by androidx.compose.runtime.mutableFloatStateOf(0f)
}

object SettingsHeaderPrefs {
    var style by androidx.compose.runtime.mutableStateOf(SettingsHeaderStyle.Banner)
        private set
    private var ready = false
    fun init(context: android.content.Context) {
        if (ready) return
        ready = true
        style = runCatching { SettingsHeaderStyle.valueOf(prefs(context).getString("style", null)!!) }.getOrDefault(SettingsHeaderStyle.Banner)
    }
    fun set(context: android.content.Context, value: SettingsHeaderStyle) {
        style = value
        prefs(context).edit().putString("style", value.name).apply()
    }
    private fun prefs(context: android.content.Context) =
        context.applicationContext.getSharedPreferences("lede_settings_header", android.content.Context.MODE_PRIVATE)
}

/** Lede: true when the app uses the Lede colour (the banner keeps the logo's blue and orange). */
@Composable
internal fun isLedeColour(): Boolean {
    val c = MaterialTheme.colorScheme.primaryContainer
    val lede = LedeBrand.Blue
    return kotlin.math.abs(c.red - lede.red) + kotlin.math.abs(c.green - lede.green) + kotlin.math.abs(c.blue - lede.blue) < 0.03f
}

/** Lede: [hue] (degrees) with the saturation and brightness given. */
internal fun hsv(hue: Float, sat: Float, value: Float): Color =
    Color(android.graphics.Color.HSVToColor(floatArrayOf(((hue % 360f) + 360f) % 360f, sat.coerceIn(0f, 1f), value.coerceIn(0f, 1f))))

/** Lede: the hue of [c] in degrees. */
internal fun hueOf(c: Color): Float {
    val out = FloatArray(3)
    android.graphics.Color.colorToHSV(android.graphics.Color.argb(255, (c.red * 255).toInt(), (c.green * 255).toInt(), (c.blue * 255).toInt()), out)
    return out[0]
}

/** Lede: the looks of the Settings header (owner's placeholders, 28 Nov). */
private enum class HeaderLook { Light, Dark, Amoled, Eink, Glass }

/** Lede (owner, 9 Dec, banner boards): one banner per design: Expressive, Classic, E-ink, and Glass (Expressive with glass). */
private enum class BannerKind { Expressive, Classic, Eink, Glass }

@Composable
private fun bannerKind(): BannerKind = when {
    BriefStyle.paper -> BannerKind.Eink
    BriefStyle.design == DesignStyle.Classic -> BannerKind.Classic
    me.ash.reader.brief.ui.glass.glassActive() -> BannerKind.Glass
    else -> BannerKind.Expressive
}

@Composable
private fun headerLook(): HeaderLook {
    val scheme = MaterialTheme.colorScheme
    return when {
        BriefStyle.paper -> HeaderLook.Eink
        scheme.surface == Color.Black -> HeaderLook.Amoled
        scheme.surface.luminance() < 0.5f -> HeaderLook.Dark
        else -> HeaderLook.Light
    }
}

/** The banner's two gradient colours and its glow, for [kind] / [look] (night = a dark page). */
private fun bannerColours(kind: BannerKind, look: HeaderLook, themed: Boolean, hue: Float): Triple<Color, Color, Color> {
    val night = look != HeaderLook.Light
    return when (kind) {
        BannerKind.Classic -> if (themed) {
            // Lede (owner, 10 Dec, Bold rings): a deeper band at night, for the moon and stars.
            if (night) Triple(hsv(hue, 0.85f, 0.09f), hsv(hue, 0.82f, 0.20f), Color.White) else Triple(hsv(hue, 0.85f, 0.25f), hsv(hue, 0.80f, 0.45f), Color.White)
        } else if (night) Triple(Color(0xFF040A1C), Color(0xFF0A1938), Color.White) else Triple(Color(0xFF0B1F45), Color(0xFF173C82), Color.White)
        BannerKind.Glass -> if (themed) {
            if (night) Triple(hsv(hue, 0.85f, 0.30f), hsv(hue, 0.70f, 0.70f), hsv(hue, 0.55f, 0.80f)) else Triple(hsv(hue, 0.80f, 0.50f), hsv(hue, 0.65f, 0.86f), hsv(hue, 0.45f, 0.95f))
        } else if (night) Triple(Color(0xFF0C2457), Color(0xFF2F5FC0), Color(0xFF4F7FDA)) else Triple(Color(0xFF15387F), Color(0xFF3D74DA), Color(0xFF6A98EE))
        BannerKind.Eink -> Triple(Color(0xFF1A1A1A), Color(0xFF2A2A2A), Color(0xFF333333))
        BannerKind.Expressive -> if (themed) when (look) {
            HeaderLook.Amoled -> Triple(Color.Black, hsv(hue, 0.85f, 0.20f), hsv(hue, 0.75f, 0.55f))
            HeaderLook.Dark -> Triple(hsv(hue, 0.85f, 0.22f), hsv(hue, 0.75f, 0.75f), hsv(hue, 0.65f, 0.88f))
            else -> Triple(hsv(hue, 0.85f, 0.30f), hsv(hue, 0.70f, 0.85f), hsv(hue, 0.55f, 0.92f))
        } else when (look) {
            HeaderLook.Dark -> Triple(Color(0xFF081739), Color(0xFF1F55C6), Color(0xFF2F6BE0))
            HeaderLook.Amoled -> Triple(Color(0xFF000000), Color(0xFF07152F), Color(0xFF173E86))
            else -> Triple(Color(0xFF0A1E4A), Color(0xFF2B63D9), Color(0xFF3B78EA))
        }
    }
}

private val LedeOrange = Color(0xFFF25200)
private val HalftoneOrange = Color(0xFFE0703A)

/**
 * Lede (owner, 9 Dec, banner boards SetExpressiveTop, SetClassicTop, SetEInkTop, SetGlassTop): the
 * Settings banner, one per design, each in day, night, AMOLED and the app's own colour.
 *  - Expressive: a deep gradient with curved glass panes and an M3 "cookie", a full wave for its
 *    lower edge, Lede's orange line glowing along it (white band by day; two thin orange lines at
 *    night), a big serif "Settings", the search pill under the edge.
 *  - Classic: a flat band with a straight edge, a hairline, a 3 dp rule and a quarter-circle mark;
 *    the search box below it on the page.
 *  - E-ink: an ink block with an orange halftone at its foot and a double rule (orange, then ink).
 *  - Glass: Expressive's wave and cookie in a lighter blue (deeper at night) that carries on, frosted,
 *    under the edge, with a frosted search pill.
 * Other app colours: the banner takes the colour's hue and the line its accent colour.
 */
@Composable
fun SettingsHeader(title: String, onBack: () -> Unit, query: String, onQueryChange: (String) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val headerContext = LocalContext.current
    SettingsHeaderPrefs.init(headerContext)
    // Lede: a plain or compact header instead of the banner (Advanced settings → Look).
    if (SettingsHeaderPrefs.style != SettingsHeaderStyle.Banner) {
        PlainSettingsHeader(title, onBack, query, onQueryChange, compact = SettingsHeaderPrefs.style == SettingsHeaderStyle.Compact)
        return
    }
    val kind = bannerKind()
    val look = headerLook()
    // Lede: with another app colour than Lede's, the banner and its line take that colour.
    val themed = !isLedeColour() && !BriefStyle.paper
    val hue = hueOf(scheme.primary)
    val accentLine = scheme.tertiary
    // White status bar icons over the banner while this page is shown.
    // Lede (phone test, 9 Dec): not beside a settings page (two panes): the icons sit over that light page.
    val inPanes = LocalSettingsSelected.current != null
    val view = LocalView.current
    val context = LocalContext.current
    DisposableEffect(Unit) {
        var c = context
        while (c is ContextWrapper && c !is Activity) c = c.baseContext
        val window = (c as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val before = controller?.isAppearanceLightStatusBars
        controller?.isAppearanceLightStatusBars = inPanes && scheme.surface.luminance() > 0.5f // every banner is dark at the top (E-ink: an ink block); in two panes the icons sit over the light page
        // Lede (phone check, 10 Dec): not while the scrolled bar is showing; the list drops the banner after the bar has
        // set its icons, and restoring here turned them dark on the dark bar.
        onDispose { if (before != null && !SettingsBarState.pinned) controller.isAppearanceLightStatusBars = before }
    }
    val page = scheme.surface
    val ink = scheme.onSurface
    val einkBlock = if (page.luminance() > 0.5f) ink else Color(0xFF2B2B2B)
    val einkTitle = if (page.luminance() > 0.5f) page else ink
    // Lede (owner, 10 Dec, ClassicBanB with glass): the frosted search box straddles the bottom rule, its top 27 dp above it.
    val classicGlass = kind == BannerKind.Classic && me.ash.reader.brief.ui.glass.glassActive()
    val searchBandDp = if (kind == BannerKind.Eink) 96.dp else if (classicGlass) 45.dp else 88.dp
    val wavy = kind == BannerKind.Expressive || kind == BannerKind.Glass
    // Lede (owner, 10 Dec): Expressive and Glass are laid out as on the mock-ups: 330 dp and 272 dp tall from the top of the screen.
    // Lede (owner, 11 Dec, SoftClassicFix): with the soft background on, Classic leaves the page under its band clear, so the
    // soft colour (starting at the band's edge, see SettingsGlassWash) shows there; the band ends in an ink line under the rule.
    val classicSoft = kind == BannerKind.Classic && softBackgroundOn(SoftWhere.Settings)
    val bandPx = with(androidx.compose.ui.platform.LocalDensity.current) { searchBandDp.toPx() }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { SettingsBarState.softTop = 0f } }
    Box(Modifier.fillMaxWidth().then(if (wavy) Modifier.height(if (kind == BannerKind.Glass) 272.dp else 330.dp) else Modifier)
        .then(if (kind == BannerKind.Classic) Modifier.onSizeChanged { SettingsBarState.softTop = (it.height - bandPx).coerceAtLeast(0f) } else Modifier)) {
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height - searchBandDp.toPx() // where the banner's edge is drawn (Classic and E-ink)
            val whole = Path().apply { addRect(androidx.compose.ui.geometry.Rect(0f, 0f, w, size.height)) }
            when (kind) {
                BannerKind.Classic -> {
                    val (c0, c1, _) = bannerColours(kind, look, themed, hue)
                    val night = look != HeaderLook.Light
                    drawRect(Brush.verticalGradient(listOf(c0, c1), endY = h), size = androidx.compose.ui.geometry.Size(w, h))
                    val tr = Offset(w, 0f)
                    drawRect(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.10f), Color.Transparent), center = tr, radius = w * 0.7f), size = androidx.compose.ui.geometry.Size(w, h))
                    if (!classicSoft) drawRect(page, topLeft = Offset(0f, h), size = androidx.compose.ui.geometry.Size(w, size.height - h))
                    else drawRect(ink.copy(alpha = 0.55f), topLeft = Offset(0f, h + 2.dp.toPx()), size = androidx.compose.ui.geometry.Size(w, 1.dp.toPx()))
                    val y = h - 16.dp.toPx()
                    drawLine(Color.White.copy(alpha = 0.28f), Offset(24.dp.toPx(), y), Offset(w - 48.dp.toPx(), y), 1.dp.toPx())
                    val rule = if (themed) accentLine else LedeOrange
                    val rw = 3.dp.toPx()
                    // Lede (owner, 10 Dec, ClassicBanB "Bold rings"): filled rings from the band's bottom-right corner,
                    // a gold sun by day and a pale moon with stars at night (the same in every app colour).
                    clipRect(0f, 0f, w, h - rw) {
                        classicSunMoon(Offset(w, h), w, h, night, themed, hue, c0)
                        // Lede (owner, 12 Dec): two clouds across the corner sun or moon, above the rule.
                        val bandDp = h / 1.dp.toPx()
                        bannerClouds(cloudTone(kind, classicGlass, night, themed, hue, c0), far = Triple(214f, bandDp - 132f, 62f), near = Triple(262f, bandDp - 46f, 104f))
                    }
                    if (night) drawRect(Brush.verticalGradient(listOf(Color.Transparent, rule.copy(alpha = 0.28f)), startY = h - rw - 12.dp.toPx(), endY = h - rw), topLeft = Offset(0f, h - rw - 12.dp.toPx()), size = androidx.compose.ui.geometry.Size(w, 12.dp.toPx()))
                    drawRect(rule, topLeft = Offset(0f, h - rw), size = androidx.compose.ui.geometry.Size(w, rw))
                    if (classicGlass) {
                        // Under the band, its colour fades into the page over 90 dp.
                        val fade = 90.dp.toPx()
                        drawRect(Brush.verticalGradient(listOf(c1.copy(alpha = 0.55f), Color.Transparent), startY = h, endY = h + fade), topLeft = Offset(0f, h), size = androidx.compose.ui.geometry.Size(w, fade))
                    }
                }
                BannerKind.Eink -> {
                    drawRect(einkBlock, size = androidx.compose.ui.geometry.Size(w, h))
                    einkHalftone(w, h, 40.dp.toPx())
                    drawRect(page, topLeft = Offset(0f, h), size = androidx.compose.ui.geometry.Size(w, size.height - h))
                    val ow = 4.dp.toPx()
                    drawRect(LedeOrange, topLeft = Offset(0f, h - ow), size = androidx.compose.ui.geometry.Size(w, ow))
                    drawRect(ink, topLeft = Offset(0f, h + 5.dp.toPx()), size = androidx.compose.ui.geometry.Size(w, 1.5.dp.toPx()))
                }
                BannerKind.Expressive, BannerKind.Glass -> {
                    val (c0, c1, glow) = bannerColours(kind, look, themed, hue)
                    // Lede (owner, 10 Dec: match the mock-ups): x is laid out on a 390 dp-wide phone and stretched to
                    // this width; y is in dp from the top of the screen (status bar included).
                    fun X(v: Float) = v / 390f * w
                    fun Y(v: Float) = v.dp.toPx()
                    val glass = kind == BannerKind.Glass
                    val edge = Path().apply {
                        if (glass) {
                            // A straight-ish rise from (0, 226) to (390, 166); the frosted search box sits across it.
                            moveTo(0f, Y(226f))
                            cubicTo(X(130f), Y(214f), X(260f), Y(188f), w, Y(166f))
                        } else {
                            // Sinks first (y 236 to 250 around x 90), then climbs through (230, 218) to (390, 176).
                            moveTo(0f, Y(236f))
                            cubicTo(X(35f), Y(246f), X(62f), Y(251f), X(90f), Y(250f))
                            cubicTo(X(150f), Y(248f), X(190f), Y(233f), X(230f), Y(218f))
                            cubicTo(X(290f), Y(196f), X(345f), Y(180f), w, Y(176f))
                        }
                    }
                    val above = Path().apply { addPath(edge); lineTo(w, 0f); lineTo(0f, 0f); close() }
                    val below = Path().apply { addPath(edge); lineTo(w, size.height); lineTo(0f, size.height); close() }
                    clipPath(if (glass) whole else above) {
                        drawRect(Brush.linearGradient(listOf(c0, c1), start = Offset(0f, 0f), end = Offset(w, size.height)))
                        val gc = Offset(X(330f), Y(150f))
                        drawCircle(Brush.radialGradient(listOf(glow.copy(alpha = 0.55f), Color.Transparent), center = gc, radius = w * 0.6f), radius = w * 0.6f, center = gc)
                        // Faint panes: three rings off the top-right corner and one on the left (fill 3.5 %, stroke 10 %).
                        val paneFill = Color.White.copy(alpha = 0.035f)
                        val paneEdge = Color.White.copy(alpha = 0.10f)
                        for ((cx, cy, rr) in listOf(Triple(398f, -12f, 328f), Triple(398f, -12f, 242f), Triple(398f, -12f, 164f), Triple(117f, 140f, 187f))) {
                            val c = Offset(X(cx), Y(cy))
                            drawCircle(paneFill, radius = X(rr), center = c)
                            drawCircle(paneEdge, radius = X(rr), center = c, style = Stroke(1.dp.toPx()))
                        }
                        // Lede (owner, 10 Dec, ExprSunDay / ExprMoonNight; full moon 14 Dec): a gold sun by day, a pale full moon and
                        // stars at night, centred at (314, 74); the same in every app colour.
                        val sc = Offset(X(314f), Y(74f))
                        if (look == HeaderLook.Light) expressiveSun(sc) else expressiveMoon(sc, w, Y(236f), dim = look == HeaderLook.Amoled)
                        // Lede (owner, 12 Dec): a near and a fainter far cloud with the sun or moon.
                        val tone = cloudTone(kind, glass, look != HeaderLook.Light, themed, hue, c0)
                        if (look == HeaderLook.Light) bannerClouds(tone, far = Triple(168f, 62f, 64f), near = Triple(232f, 128f, 110f))
                        else bannerClouds(tone, far = Triple(190f, 58f, 70f), near = Triple(236f, 122f, 120f))
                    }
                    if (glass) {
                        // Frosted below the edge: the page's colour, from 45 % to 92 %.
                        drawPath(below, Brush.verticalGradient(listOf(page.copy(alpha = 0.45f), page.copy(alpha = 0.92f)), startY = Y(166f), endY = size.height))
                        val line = if (themed) Brush.horizontalGradient(listOf(accentLine.copy(alpha = 0.6f), accentLine, Color.White))
                        else Brush.horizontalGradient(listOf(Color(0xFFBFD5FF), Color(0xFFFFB07A), Color(0xFFFF9A50), Color(0xFFE8F0FF)))
                        softGlow(edge, line, 12.dp.toPx(), 0.50f)
                        drawPath(edge, line, style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round))
                    } else {
                        drawPath(below, page)
                        if (themed) {
                            if (look == HeaderLook.Light) drawPath(edge, Color.White.copy(alpha = 0.90f), style = Stroke(18.dp.toPx(), cap = StrokeCap.Round))
                            softGlow(edge, androidx.compose.ui.graphics.SolidColor(accentLine), 10.dp.toPx(), 0.55f)
                            drawPath(edge, accentLine, style = Stroke((if (look == HeaderLook.Light) 5f else 2.5f).dp.toPx(), cap = StrokeCap.Round))
                        } else when (look) {
                            HeaderLook.Light -> {
                                drawPath(edge, Color.White.copy(alpha = 0.90f), style = Stroke(18.dp.toPx(), cap = StrokeCap.Round))
                                softGlow(edge, androidx.compose.ui.graphics.SolidColor(Color(0xFFFF8A2A)), 10.dp.toPx(), 0.55f)
                                drawPath(edge, Brush.horizontalGradient(listOf(Color(0xFFF07A1A), Color(0xFFFF9A2E), Color(0xFFF26A10))), style = Stroke(5.dp.toPx(), cap = StrokeCap.Round))
                            }
                            HeaderLook.Amoled -> {
                                val line = Brush.horizontalGradient(listOf(Color(0xFFF25200), Color(0xFFFF9A3C), Color(0xFF8FD3FF), Color(0xFF2EE6FF)))
                                softGlow(edge, line, 12.dp.toPx(), 0.40f)
                                drawPath(edge, line, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
                            }
                            else -> {
                                softGlow(edge, androidx.compose.ui.graphics.SolidColor(Color(0xFFFF8A2A)), 12.dp.toPx(), 0.40f)
                                drawPath(edge, Brush.horizontalGradient(listOf(Color(0xFFE0661A), Color(0xFFFFA24A))), style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
                            }
                        }
                    }
                }
            }
        }
        Column(Modifier.fillMaxWidth().statusBarsPadding()) {
            IconButton(onClick = onBack, modifier = Modifier.padding(start = 4.dp, top = 4.dp)) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = if (kind == BannerKind.Eink) einkTitle else Color.White)
            }
            val classic = kind == BannerKind.Classic
            val eink = kind == BannerKind.Eink
            if (!wavy) Text(
                title,
                style = MaterialTheme.typography.displayMedium.copy(
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = when (kind) { BannerKind.Classic -> 40.sp; BannerKind.Eink -> 44.sp; else -> 52.sp },
                    shadow = if (eink || classic) null else Shadow(Color.Black.copy(alpha = 0.35f), Offset(0f, 3f), 10f),
                ),
                color = if (eink) einkTitle else Color.White,
                modifier = Modifier.padding(start = 24.dp, top = if (classic || eink) 20.dp else 24.dp, bottom = if (eink) 46.dp else if (classic) 34.dp else 40.dp), // Lede (owner, 6 Dec evening): slimmer, so Settings fits one page
            )
            if (eink) androidx.compose.foundation.layout.Spacer(Modifier.padding(top = 8.dp))
            if (!wavy) HeaderSearch(query, onQueryChange, look, kind, frost = classicGlass,
                fill = if (classicSoft && !classicGlass && look == HeaderLook.Light) Color(0xFFFFFDF8) else null) // warm paper on the soft cream
        }
        if (wavy) {
            // Title top at 112 dp (Glass 108); the search box's top at 262 dp (Glass 196, across the edge).
            val glass = kind == BannerKind.Glass
            Text(
                title,
                style = MaterialTheme.typography.displayMedium.copy(
                    fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 52.sp,
                    shadow = Shadow(Color.Black.copy(alpha = 0.35f), Offset(0f, 3f), 10f),
                ),
                color = Color.White,
                modifier = Modifier.padding(start = 24.dp, top = if (glass) 96.dp else 100.dp), // the font's own leading puts the letters ~12 dp lower
            )
            Box(Modifier.padding(top = if (glass) 188.dp else 254.dp)) {
                HeaderSearch(query, onQueryChange, if (glass) HeaderLook.Glass else look, kind, fill = if (!glass && look == HeaderLook.Light && !themed) MaterialTheme.colorScheme.surfaceContainer else null) // Lede (owner, 22 Dec): the cards' colour, was a fixed #E6EAF3
            }
        }
    }
}

/**
 * Lede (owner, 8 Dec; 9 Dec boards …Scrolled): once the banner has scrolled away, a slim copy of it is
 * pinned at the top with Back and the search box. Expressive: a slim band of the banner with a gentle
 * wave and the orange line; Classic: a flat bar with its rule; E-ink: an ink bar with the double rule
 * (no animation); Glass: a floating frosted pill. Laid over the list by SettingsPage; banner header only.
 */
@Composable
fun SettingsStickySearch(listState: androidx.compose.foundation.lazy.LazyListState, query: String, onBack: () -> Unit = {}, onQueryChange: (String) -> Unit) {
    val context = LocalContext.current
    SettingsHeaderPrefs.init(context)
    // Lede (owner, 11 Dec): Compact and Title keep their search box too: a pinned Compact bar once the header scrolls.
    if (SettingsHeaderPrefs.style != SettingsHeaderStyle.Banner) { PlainPinnedBar(listState, query, onBack, onQueryChange); return }
    val scheme = MaterialTheme.colorScheme
    val density = androidx.compose.ui.platform.LocalDensity.current
    val top = androidx.compose.foundation.layout.WindowInsets.statusBars.getTop(density)
    val band = with(density) { 80.dp.toPx() } // the search box and its padding, at the bottom of the header
    val pinned by remember(listState, top) {
        androidx.compose.runtime.derivedStateOf {
            val first = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == 0 }
            first == null || listState.firstVisibleItemScrollOffset >= first.size - band - top
        }
    }
    val kind = bannerKind()
    val look = headerLook()
    val lightPage = scheme.surface.luminance() > 0.5f
    val view = LocalView.current
    val LocalSettingsSelectedNow = LocalSettingsSelected.current // Lede
    // Also when the banner comes back into the list while the box is still pinned (the banner turns the icons white as it appears).
    val bannerShown by remember(listState) { androidx.compose.runtime.derivedStateOf { listState.layoutInfo.visibleItemsInfo.any { it.index == 0 } } }
    androidx.compose.runtime.SideEffect { SettingsBarState.pinned = pinned }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { SettingsBarState.pinned = false } }
    androidx.compose.runtime.LaunchedEffect(pinned, bannerShown, kind) {
        var c = context
        while (c is ContextWrapper && c !is Activity) c = c.baseContext
        val window = (c as? Activity)?.window ?: return@LaunchedEffect
        val want = ((pinned && kind == BannerKind.Glass) || LocalSettingsSelectedNow != null) && lightPage // the bars are dark bands, except Glass's frosted pill; beside a settings page (two panes) the icons sit over that light page
        // Set again over the next frames: the list may drop the banner (and its own status bar setting) a frame later.
        repeat(3) { WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = want; androidx.compose.runtime.withFrameNanos { } }
    }
    // Lede (phone test, 9 Dec): leaving Settings puts the icons back as the page below wants them (they stayed white over Add feeds).
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose {
            var c = context
            while (c is ContextWrapper && c !is Activity) c = c.baseContext
            (c as? Activity)?.window?.let { WindowCompat.getInsetsController(it, view).isAppearanceLightStatusBars = scheme.surface.luminance() > 0.5f }
        }
    }
    val still = BriefStyle.paper || me.ash.reader.brief.ui.style.LedeMotion.factor == 0f
    androidx.compose.animation.AnimatedVisibility(
        visible = pinned,
        enter = if (still) androidx.compose.animation.EnterTransition.None else androidx.compose.animation.fadeIn() + androidx.compose.animation.slideInVertically { -it / 3 },
        exit = if (still) androidx.compose.animation.ExitTransition.None else androidx.compose.animation.fadeOut(),
    ) {
        when (kind) {
            BannerKind.Glass -> GlassScrolledBar(query, onQueryChange, onBack, lightPage)
            else -> BandScrolledBar(kind, look, query, onQueryChange, onBack)
        }
    }
}

@Composable
private fun BandScrolledBar(kind: BannerKind, look: HeaderLook, query: String, onQueryChange: (String) -> Unit, onBack: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val themed = !isLedeColour() && !BriefStyle.paper
    val hue = hueOf(scheme.primary)
    val page = scheme.surface
    val ink = scheme.onSurface
    val lightPage = page.luminance() > 0.5f
    val einkBlock = if (lightPage) ink else Color(0xFF2B2B2B)
    val einkTitle = if (lightPage) page else ink
    val barH = when (kind) { BannerKind.Classic -> 56.dp; BannerKind.Eink -> 58.dp; else -> 64.dp }
    val rule = if (themed) scheme.tertiary else LedeOrange
    Box(Modifier.fillMaxWidth().then(if (kind == BannerKind.Classic) Modifier.shadow(2.dp) else Modifier)) {
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            when (kind) {
                BannerKind.Classic -> {
                    val (c0, c1, _) = bannerColours(kind, look, themed, hue)
                    drawRect(Brush.verticalGradient(listOf(c0, c1)))
                    // Lede (owner, 10 Dec, ClassicBanB): the banner's corner, small: two rings at half strength
                    // (58 and 40 dp) and a 22 dp sun by day, moon at night.
                    val night = look != HeaderLook.Light
                    clipRect(0f, 0f, w, h - 3.dp.toPx()) {
                        val k = Offset(w, h)
                        val rings = classicRings(night, themed, hue)
                        drawCircle(rings[1].copy(alpha = 0.5f), radius = 58.dp.toPx(), center = k)
                        drawCircle(rings[3].copy(alpha = 0.5f), radius = 40.dp.toPx(), center = k)
                        if (night) classicMoon(k, 22.dp.toPx()) else classicSun(k, 22.dp.toPx())
                    }
                    drawRect(rule, topLeft = Offset(0f, h - 3.dp.toPx()), size = androidx.compose.ui.geometry.Size(w, 3.dp.toPx()))
                }
                BannerKind.Eink -> {
                    val rules = 4.dp.toPx() + 5.dp.toPx() + 1.5.dp.toPx()
                    val bh = h - rules
                    drawRect(einkBlock, size = androidx.compose.ui.geometry.Size(w, bh))
                    drawRect(LedeOrange, topLeft = Offset(0f, bh - 4.dp.toPx()), size = androidx.compose.ui.geometry.Size(w, 4.dp.toPx()))
                    drawRect(page, topLeft = Offset(0f, bh), size = androidx.compose.ui.geometry.Size(w, rules))
                    drawRect(ink, topLeft = Offset(0f, bh + 5.dp.toPx()), size = androidx.compose.ui.geometry.Size(w, 1.5.dp.toPx()))
                }
                else -> {
                    val (c0, c1, glow) = bannerColours(kind, look, themed, hue)
                    val wave = 18.dp.toPx()
                    val bottom = h - 6.dp.toPx() // room for the soft shadow under it
                    val edge = Path().apply { moveTo(0f, bottom); cubicTo(w * 0.35f, bottom, w * 0.6f, bottom - wave, w, bottom - wave) }
                    val shape = Path().apply { addPath(edge); lineTo(w, 0f); lineTo(0f, 0f); close() }
                    // A soft drop shadow under the band.
                    drawPath(edge, Color.Black.copy(alpha = 0.10f), style = Stroke(10.dp.toPx()))
                    clipPath(shape) {
                        drawRect(Brush.linearGradient(listOf(c0, c1), start = Offset(0f, 0f), end = Offset(w, h)))
                        val gc = Offset(w * 0.85f, h * 0.5f)
                        drawCircle(Brush.radialGradient(listOf(glow.copy(alpha = 0.45f), Color.Transparent), center = gc, radius = w * 0.5f), radius = w * 0.5f, center = gc)
                        glassPanes(w, h * 2f)
                        cookie(Offset(w - 30.dp.toPx(), 10.dp.toPx()), 70.dp.toPx(), Color.White.copy(alpha = 0.06f), Color.White.copy(alpha = 0.16f))
                    }
                    val line = if (themed) androidx.compose.ui.graphics.SolidColor(scheme.tertiary) else Brush.horizontalGradient(listOf(Color(0xFFF07A1A), Color(0xFFFF9A2E), Color(0xFFF26A10)))
                    softGlow(edge, line, 9.dp.toPx(), 0.5f)
                    drawPath(edge, line, style = Stroke(3.5.dp.toPx(), cap = StrokeCap.Round))
                }
            }
        }
        val eink = kind == BannerKind.Eink
        androidx.compose.foundation.layout.Row(
            Modifier.fillMaxWidth().statusBarsPadding().height(barH).padding(end = if (kind == BannerKind.Classic) 34.dp else 16.dp) // Classic: room for the corner sun/moon
                .then(if (kind == BannerKind.Expressive) Modifier.padding(bottom = 12.dp) else Modifier),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = if (eink) einkTitle else Color.White) }
            val dark = !lightPage
            when (kind) {
                BannerKind.Classic -> if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) BarSearch(query, onQueryChange, RoundedCornerShape(12.dp), Color.White.copy(alpha = 0.94f), Color(0xFF1B1F27), null)
                    // Lede (owner, 10 Dec): at night the box matches the one on the page (surfaceContainer, outline), not white
                    else BarSearch(query, onQueryChange, RoundedCornerShape(12.dp), MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.colorScheme.onSurface, androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline))
                BannerKind.Eink -> BarSearch(query, onQueryChange, RoundedCornerShape(4.dp), Color.Transparent, einkTitle, androidx.compose.foundation.BorderStroke(1.5.dp, einkTitle))
                else -> BarSearch(
                    query, onQueryChange, RoundedCornerShape(50),
                    if (dark) Color(38, 42, 51).copy(alpha = 0.92f) else Color.White.copy(alpha = 0.94f),
                    if (dark) Color.White else Color(0xFF1B1F27), null,
                )
            }
        }
        if (eink) androidx.compose.foundation.layout.Spacer(Modifier.statusBarsPadding().height(barH + 10.5.dp))
    }
}

@Composable
private fun GlassScrolledBar(query: String, onQueryChange: (String) -> Unit, onBack: () -> Unit, light: Boolean) {
    val page = MaterialTheme.colorScheme.surface
    Box(Modifier.fillMaxWidth()) {
        // A scrim behind the status bar and the pill, fading out by about 124 dp.
        Canvas(Modifier.fillMaxWidth().height(124.dp)) {
            drawRect(Brush.verticalGradient(0f to page.copy(alpha = 0.97f), 0.45f to page.copy(alpha = 0.9f), 1f to Color.Transparent)) // Lede (phone check, 10 Dec): firmer, so rows don't show under the status bar
        }
        val shape = RoundedCornerShape(28.dp)
        androidx.compose.foundation.layout.Row(
            Modifier.statusBarsPadding().padding(horizontal = 12.dp, vertical = 6.dp).fillMaxWidth().height(56.dp)
                .shadow(8.dp, shape)
                .background(if (light) Color.White.copy(alpha = 0.84f) else Color(40, 44, 56).copy(alpha = 0.90f), shape) // Lede (phone check, 10 Dec): frosted but readable; rows showed through the search text
                .border(1.dp, if (light) Color.White.copy(alpha = 0.90f) else Color.White.copy(alpha = 0.14f), shape)
                .padding(end = 8.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        ) {
            val ink = if (light) Color(0xFF1B1F27) else Color.White
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = ink) }
            BarSearch(query, onQueryChange, RoundedCornerShape(50), if (light) Color.White.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.08f), ink, null)
        }
    }
}

/** A 44 dp search field for the pinned bars. */
@Composable
private fun androidx.compose.foundation.layout.RowScope.BarSearch(
    query: String, onQueryChange: (String) -> Unit, shape: androidx.compose.ui.graphics.Shape,
    container: Color, content: Color, border: androidx.compose.foundation.BorderStroke?,
) {
    androidx.compose.foundation.text.BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = content),
        cursorBrush = androidx.compose.ui.graphics.SolidColor(content),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        modifier = Modifier.weight(1f).height(44.dp)
            .background(container, shape)
            .then(if (border != null) Modifier.border(border, shape) else Modifier),
        decorationBox = { inner ->
            androidx.compose.foundation.layout.Row(Modifier.padding(horizontal = 14.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Icon(Icons.Outlined.Search, contentDescription = null, tint = content.copy(alpha = 0.8f), modifier = Modifier.padding(end = 10.dp))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) Text(stringResource(R.string.settings_search_hint), color = content.copy(alpha = 0.65f), style = MaterialTheme.typography.bodyLarge, maxLines = 1)
                    inner()
                }
                if (query.isNotEmpty()) Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.close), tint = content, modifier = Modifier.padding(start = 8.dp).clickable { onQueryChange("") })
            }
        },
    )
}

/**
 * Lede (owner, 9 Dec, SetGlassTop; 10 Dec: a choice): behind the Settings home, the soft background (Color & style →
 * hold Surfaces → Soft background; Settings by default, never on E-ink or AMOLED).
 */
@Composable
fun SettingsGlassWash(modifier: Modifier = Modifier) {
    SettingsHeaderPrefs.init(LocalContext.current)
    // Lede (owner, 11 Dec): under the Classic banner the soft colour starts at the band's edge, not hidden under it.
    val top = if (SettingsHeaderPrefs.style == SettingsHeaderStyle.Banner && bannerKind() == BannerKind.Classic) SettingsBarState.softTop else 0f
    SoftBackgroundLayer(SoftWhere.Settings, modifier, top)
}

/** Big, faint, overlapping curved panes, like light on layered glass (top right and behind the title). */
private fun DrawScope.glassPanes(w: Float, h: Float) {
    val edge = Color.White.copy(alpha = 0.10f)
    val fill = Color.White.copy(alpha = 0.035f)
    val c = Offset(w * 1.02f, -h * 0.05f)
    for (r in listOf(0.42f, 0.62f, 0.84f)) {
        drawCircle(fill, radius = w * r, center = c)
        drawCircle(edge, radius = w * r, center = c, style = Stroke(1.2.dp.toPx()))
    }
    val c2 = Offset(w * 0.30f, h * 0.62f)
    drawCircle(Color.White.copy(alpha = 0.025f), radius = w * 0.48f, center = c2)
    drawCircle(Color.White.copy(alpha = 0.06f), radius = w * 0.48f, center = c2, style = Stroke(1.dp.toPx()))
    // A soft highlight sweeping across the panes.
    val hc = Offset(w * 0.70f, h * 0.18f)
    drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.10f), Color.Transparent), center = hc, radius = w * 0.35f), radius = w * 0.35f, center = hc)
}

/** Expressive and Glass by day: a warm glow, a halo cookie (R 92) and the sun, a cookie (R 50) lit from its upper left. */
private fun DrawScope.expressiveSun(c: Offset) {
    val dp = 1.dp.toPx()
    drawCircle(Brush.radialGradient(0f to Color(0xFFFFC45A).copy(alpha = 0.45f), 0.5f to Color(0xFFFFB84D).copy(alpha = 0.12f), 1f to Color.Transparent, center = c, radius = 170 * dp), radius = 170 * dp, center = c)
    cookie(c, 92 * dp, Color(255, 196, 90).copy(alpha = 0.12f), Color(255, 214, 140).copy(alpha = 0.38f))
    val lit = Offset(c.x - 10 * dp, c.y - 12 * dp)
    drawPath(cookiePath(c, 50 * dp), Brush.radialGradient(0f to Color(0xFFFFEAA0), 0.55f to Color(0xFFFFB940), 1f to Color(0xFFFF8A1A), center = lit, radius = 62 * dp))
}

/** Expressive and Glass at night: fourteen stars over the banner (down to [bandH]), a glow, a faint halo cookie and a full moon. */
private fun DrawScope.expressiveMoon(c: Offset, w: Float, bandH: Float, dim: Boolean) {
    val dp = 1.dp.toPx()
    for ((fx, fy, r, a) in ExpressiveStars) drawCircle(Color.White.copy(alpha = a), radius = r * dp, center = Offset(fx * w, fy * bandH))
    drawCircle(Brush.radialGradient(listOf(Color(0xFFDCE6FF).copy(alpha = if (dim) 0.14f else 0.28f), Color.Transparent), center = c, radius = 150 * dp), radius = 150 * dp, center = c)
    cookie(c, 92 * dp, Color(220, 230, 255).copy(alpha = 0.05f), Color(220, 230, 255).copy(alpha = 0.16f))
    fullMoon(c, 46 * dp) // Lede (owner, 14 Dec): a full moon, not a crescent
}

/** Lede (owner, 14 Dec): a whole full moon of radius [r] on [c]: a lit cream disc with soft craters. */
private fun DrawScope.fullMoon(c: Offset, r: Float) {
    drawCircle(Brush.radialGradient(listOf(Color(0xFFFFFBEA), Color(0xFFEFE8D2), Color(0xFFDCD2B6)), center = Offset(c.x - r * 0.25f, c.y - r * 0.25f), radius = r * 1.3f), radius = r, center = c)
    val crater = Color(0xFFCFC2A6).copy(alpha = 0.55f)
    for ((dx, dy, cr) in listOf(Triple(-0.30f, -0.22f, 0.18f), Triple(0.34f, 0.28f, 0.13f), Triple(0.40f, -0.34f, 0.08f), Triple(-0.12f, 0.46f, 0.07f), Triple(0.05f, 0.02f, 0.05f)))
        drawCircle(crater, radius = r * cr, center = Offset(c.x + r * dx, c.y + r * dy))
}

/** Fourteen stars over Expressive's and Glass's banner, away from "Settings" (lower left). */
private val ExpressiveStars = listOf(
    Star(0.06f, 0.10f, 1.0f, 0.6f), Star(0.18f, 0.18f, 0.8f, 0.5f), Star(0.30f, 0.08f, 1.2f, 0.8f), Star(0.42f, 0.20f, 0.7f, 0.45f),
    Star(0.52f, 0.11f, 1.0f, 0.7f), Star(0.60f, 0.30f, 0.9f, 0.6f), Star(0.95f, 0.12f, 1.1f, 0.75f), Star(0.97f, 0.42f, 0.8f, 0.55f),
    Star(0.66f, 0.55f, 1.0f, 0.65f), Star(0.78f, 0.62f, 0.7f, 0.4f), Star(0.90f, 0.58f, 1.2f, 0.8f), Star(0.86f, 0.72f, 0.8f, 0.5f),
    Star(0.70f, 0.78f, 0.9f, 0.55f), Star(0.12f, 0.30f, 0.7f, 0.4f),
)

/** Classic's rings, outer to inner (radii 330, 262, 200, 142 dp), by day or at night, Lede's blue or the app's hue. */
private fun classicRings(night: Boolean, themed: Boolean, hue: Float): List<Color> = when {
    !night && !themed -> listOf(Color(0xFF183F88), Color(0xFF1C468F), Color(0xFF214E98), Color(0xFF2757A2))
    !night -> listOf(hsv(hue, 0.80f, 0.47f), hsv(hue, 0.78f, 0.51f), hsv(hue, 0.76f, 0.555f), hsv(hue, 0.73f, 0.60f))
    !themed -> listOf(Color(0xFF081530), Color(0xFF0B1B3E), Color(0xFF0F234C), Color(0xFF132B5A))
    else -> listOf(hsv(hue, 0.85f, 0.14f), hsv(hue, 0.85f, 0.19f), hsv(hue, 0.85f, 0.24f), hsv(hue, 0.85f, 0.30f))
}

/** The gold sun, a disc of radius [r] on [k] (shown as a quarter in the corner). */
private fun DrawScope.classicSun(k: Offset, r: Float) =
    drawCircle(Brush.radialGradient(0f to Color(0xFFFFE48F), 0.55f to Color(0xFFFFB53F), 1f to Color(0xFFFF7A1A), center = k, radius = r), radius = r, center = k)

/** The pale moon, a disc of radius [r] on [k], with craters scaled from the 60 dp moon. */
private fun DrawScope.classicMoon(k: Offset, r: Float) {
    drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF8E8), Color(0xFFE6DBC2)), center = k, radius = r), radius = r, center = k)
    val s = r / 60.dp.toPx()
    val crater = Color(0xFFCFC2A6).copy(alpha = 0.55f)
    for ((dx, dy, cr) in listOf(Triple(-20f, -40f, 6f), Triple(-42f, -17f, 4.5f), Triple(-13f, -14f, 3.2f), Triple(-34f, -34f, 2.4f)))
        drawCircle(crater, radius = cr.dp.toPx() * s, center = Offset(k.x + dx.dp.toPx() * s, k.y + dy.dp.toPx() * s))
}

/**
 * Lede (owner, 10 Dec, ClassicBanB "Bold rings"): four filled rings on the band's corner [k]; by day sunlight and a
 * gold sun with two arcs, at night a dark disc, a moon glow, the moon with two cream arcs and twelve small stars
 * (kept clear of the title). [w] × [bandH] is the band. The caller clips to the band.
 */
private fun DrawScope.classicSunMoon(k: Offset, w: Float, bandH: Float, night: Boolean, themed: Boolean, hue: Float, c0: Color) {
    val dp = 1.dp.toPx()
    classicRings(night, themed, hue).zip(listOf(330f, 262f, 200f, 142f)).forEach { (c, r) -> drawCircle(c, radius = r * dp, center = k) }
    if (!night) {
        drawCircle(Brush.radialGradient(0f to Color(0xFFFFB84D).copy(alpha = 0.42f), 0.6f to Color(0xFFFFB84D).copy(alpha = 0.10f), 1f to Color.Transparent, center = k, radius = 192 * dp), radius = 192 * dp, center = k)
        classicSun(k, 60 * dp)
        drawCircle(Color(0xFFFFB53F), radius = 70 * dp, center = k, style = Stroke(2 * dp))
        drawCircle(Color(0xFFFFF4E2).copy(alpha = 0.55f), radius = 78 * dp, center = k, style = Stroke(1 * dp))
    } else {
        // Lede (owner, 15 Dec): Classic keeps its moon in the corner, as before 14 Dec.
        drawCircle(c0, radius = 96 * dp, center = k)
        drawCircle(Brush.radialGradient(listOf(Color(0xFFDCE6FF).copy(alpha = 0.30f), Color.Transparent), center = k, radius = 156 * dp), radius = 156 * dp, center = k)
        classicMoon(k, 60 * dp)
        drawCircle(Color(0xFFF4ECDA).copy(alpha = 0.70f), radius = 70 * dp, center = k, style = Stroke(1.5f * dp))
        drawCircle(Color(0xFFF4ECDA).copy(alpha = 0.35f), radius = 78 * dp, center = k, style = Stroke(1 * dp))
        for ((fx, fy, r, a) in ClassicStars) drawCircle(Color.White.copy(alpha = a), radius = r * dp, center = Offset(fx * w, fy * bandH))
    }
}

/** Lede (owner, 12 Dec, "Build as drawn"): one cloud's colours; [alpha] is the near cloud's, [farAlpha] the far one's. */
private class CloudTone(
    val top: Color, val bottom: Color, val farBottom: Color, val alpha: Float, val farAlpha: Float,
    val shadow: Color? = null, val rim: Color? = null, val lines: Color? = null,
)

/**
 * The clouds' colours for [kind] by day or at [night]: solid without Glass (the underside in the banner's own blue or
 * the app colour's hue), frosted with a fine rim with Glass. [c0] is the banner's dark colour, for the day shadow.
 */
private fun cloudTone(kind: BannerKind, glassy: Boolean, night: Boolean, themed: Boolean, hue: Float, c0: Color): CloudTone = when {
    glassy && !night -> {
        val b = if (themed) hsv(hue, 0.39f, 0.96f).copy(alpha = 0.30f) else Color(150, 185, 245).copy(alpha = 0.30f)
        CloudTone(Color.White.copy(alpha = 0.62f), b, b, 1f, 0.8f, rim = Color.White.copy(alpha = 0.80f))
    }
    glassy -> {
        val t = if (themed) hsv(hue, 0.22f, 0.96f).copy(alpha = 0.34f) else Color(190, 208, 245).copy(alpha = 0.34f)
        val b = if (themed) hsv(hue, 0.65f, 0.67f).copy(alpha = 0.18f) else Color(60, 95, 170).copy(alpha = 0.18f)
        CloudTone(t, b, b, 1f, 0.7f, rim = Color(220, 230, 255).copy(alpha = 0.30f))
    }
    kind == BannerKind.Classic && !night -> CloudTone(
        Color(0xFFFBF3E2),
        if (themed) hsv(hue, 0.18f, 0.89f) else Color(0xFFB9C6E2),
        if (themed) hsv(hue, 0.28f, 0.81f) else Color(0xFF93A6CF),
        1f, 0.85f, lines = Color.White.copy(alpha = 0.50f))
    kind == BannerKind.Classic -> {
        val t = if (themed) hsv(hue, 0.36f, 0.68f) else Color(0xFF6F82AE)
        val b = if (themed) hsv(hue, 0.70f, 0.40f) else Color(0xFF1E3266)
        CloudTone(t, b, b, 0.60f, 0.42f, lines = Color(220, 230, 255).copy(alpha = 0.30f))
    }
    !night -> CloudTone(
        Color.White,
        if (themed) hsv(hue, 0.30f, 0.96f) else Color(0xFFA9C4F6),
        if (themed) hsv(hue, 0.40f, 0.93f) else Color(0xFF8FB0EE),
        0.97f, 0.80f, shadow = c0.copy(alpha = 0.30f))
    else -> {
        val t = if (themed) hsv(hue, 0.38f, 0.80f) else Color(0xFF7E96CC)
        val b = if (themed) hsv(hue, 0.70f, 0.56f) else Color(0xFF2A478F)
        CloudTone(t, b, b, 0.55f, 0.38f)
    }
}

/**
 * Lede (owner, 12 Dec): a cloud on the mock-ups' 390-wide grid: [x] and [w] are grid units (stretched to this width),
 * [base] is dp from the top. Four circles and a round-rect make one shape, filled with a vertical gradient from
 * [top] to [bottom]; optional [rim] (drawn first, nudged up-left), soft [shadow] (three faint passes below) and two
 * [lines] under it. No blur, no animation.
 */
private fun DrawScope.bannerCloud(x: Float, base: Float, w: Float, top: Color, bottom: Color, alpha: Float, shadow: Color?, rim: Color?, lines: Color?) {
    val sx = size.width / 390f
    val dp = 1.dp.toPx()
    val cx = x * sx; val cw = w * sx; val b = base * dp
    val h = 0.16f * cw
    val shape = Path().apply {
        for ((fx, fy, fr) in listOf(Triple(0.22f, 0.55f, 0.17f), Triple(0.45f, 1.15f, 0.24f), Triple(0.70f, 0.75f, 0.19f), Triple(0.86f, 0.30f, 0.12f)))
            addOval(androidx.compose.ui.geometry.Rect(Offset(cx + fx * cw, b - fy * h), fr * cw))
        addRoundRect(androidx.compose.ui.geometry.RoundRect(cx + 0.06f * cw, b - 0.9f * h, cx + 0.94f * cw, b, androidx.compose.ui.geometry.CornerRadius(0.45f * h)))
    }
    if (shadow != null) for (k in 2..4) {
        val p = Path().apply { addPath(shape, Offset(0f, k * dp)) }
        drawPath(p, shadow.copy(alpha = shadow.alpha / 3f * alpha))
    }
    if (rim != null) drawPath(Path().apply { addPath(shape, Offset(-0.6f * dp, -0.8f * dp)) }, rim.copy(alpha = rim.alpha * alpha))
    drawPath(shape, Brush.verticalGradient(listOf(top, bottom), startY = b - 2.6f * h, endY = b), alpha = alpha)
    if (lines != null) {
        val l = cx + 0.06f * cw; val rw = 0.88f * cw
        drawLine(lines.copy(alpha = lines.alpha * alpha), Offset(l + 0.10f * rw, b + 4 * dp), Offset(l + 0.90f * rw, b + 4 * dp), 1.2f * dp, StrokeCap.Round)
        drawLine(lines.copy(alpha = lines.alpha * alpha), Offset(l + 0.30f * rw, b + 8 * dp), Offset(l + 0.75f * rw, b + 8 * dp), 1.2f * dp, StrokeCap.Round)
    }
}

/** The far cloud, then the near one, at grid positions (x, base, w) each. */
private fun DrawScope.bannerClouds(t: CloudTone, far: Triple<Float, Float, Float>, near: Triple<Float, Float, Float>) {
    bannerCloud(far.first, far.second, far.third, t.top, t.farBottom, t.farAlpha * (if (t.rim != null) t.alpha else 1f), t.shadow, t.rim, t.lines)
    bannerCloud(near.first, near.second, near.third, t.top, t.bottom, t.alpha, t.shadow, t.rim, t.lines)
}

private data class Star(val fx: Float, val fy: Float, val r: Float, val a: Float)

/** Twelve stars: along the top and over the right side, away from "Settings" (lower left). */
private val ClassicStars = listOf(
    Star(0.08f, 0.12f, 1.0f, 0.6f), Star(0.22f, 0.07f, 0.8f, 0.5f), Star(0.38f, 0.15f, 1.2f, 0.8f), Star(0.52f, 0.06f, 0.7f, 0.45f),
    Star(0.60f, 0.22f, 1.0f, 0.7f), Star(0.70f, 0.10f, 1.3f, 0.9f), Star(0.82f, 0.18f, 0.8f, 0.55f), Star(0.93f, 0.08f, 1.1f, 0.75f),
    Star(0.66f, 0.42f, 0.8f, 0.5f), Star(0.80f, 0.34f, 1.0f, 0.65f), Star(0.58f, 0.56f, 0.7f, 0.4f), Star(0.90f, 0.28f, 0.9f, 0.6f),
)

/** Material 3's nine-lobed "cookie": r = R(1 + 0.075·cos 9θ), turned 0.2 rad. */
private fun DrawScope.cookie(c: Offset, r: Float, fill: Color, stroke: Color?) {
    val path = cookiePath(c, r)
    drawPath(path, fill)
    if (stroke != null) drawPath(path, stroke, style = Stroke(1.2.dp.toPx()))
}

private fun cookiePath(c: Offset, r: Float): Path {
    val path = Path()
    val n = 180
    for (i in 0..n) {
        val t = (i.toFloat() / n) * (2 * Math.PI).toFloat()
        val rr = r * (1f + 0.075f * kotlin.math.cos(9f * t))
        val a = t + 0.2f
        val x = c.x + rr * kotlin.math.cos(a); val y = c.y + rr * kotlin.math.sin(a)
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

/** A soft glow along [path]: three wide, faint strokes (the look of a ~5 dp blur). */
private fun DrawScope.softGlow(path: Path, brush: Brush, width: Float, alpha: Float) {
    drawPath(path, brush, alpha = alpha * 0.22f, style = Stroke(width * 2.0f, cap = StrokeCap.Round))
    drawPath(path, brush, alpha = alpha * 0.35f, style = Stroke(width * 1.4f, cap = StrokeCap.Round))
    drawPath(path, brush, alpha = alpha * 0.55f, style = Stroke(width, cap = StrokeCap.Round))
}

/** E-ink: an orange halftone in the block's last [band] px: an 8 dp grid, rows offset, dots growing to 0.45 × step at the edge. */
private fun DrawScope.einkHalftone(w: Float, h: Float, band: Float) {
    val step = 8.dp.toPx()
    var y = h - band
    var row = 0
    while (y < h) {
        val near = ((y - (h - band)) / band).coerceIn(0f, 1f)
        var x = if (row % 2 == 1) step / 2f else 0f
        while (x < w + step) {
            if (near > 0.05f) drawCircle(HalftoneOrange, radius = step * 0.45f * near, center = Offset(x, y))
            x += step
        }
        y += step; row++
    }
}

/** The search box under the banner: a pill (Expressive), a 12 dp box (Classic), outlined ink (E-ink), frosted (Glass). */
@Composable
private fun HeaderSearch(query: String, onQueryChange: (String) -> Unit, look: HeaderLook, kind: BannerKind, fill: Color? = null, frost: Boolean = false, ring: androidx.compose.foundation.BorderStroke? = null) {
    val scheme = MaterialTheme.colorScheme
    val light = scheme.surface.luminance() > 0.5f
    val glass = look == HeaderLook.Glass || frost // frost: Classic with glass, white text on a frosted box
    val eink = kind == BannerKind.Eink
    val classic = kind == BannerKind.Classic
    val shape = RoundedCornerShape(when { eink -> 4.dp; classic -> 12.dp; else -> 50.dp })
    val container = when {
        fill != null -> fill
        frost -> if (light) Color(18, 36, 84).copy(alpha = 0.22f) else Color(20, 24, 36).copy(alpha = 0.35f)
        glass -> Color.White.copy(alpha = 0.22f)
        eink -> Color.Transparent
        classic -> if (light) Color.White else scheme.surfaceContainer
        look == HeaderLook.Amoled -> Color(0xFF1C1C1E)
        // Lede (owner, 22 Dec: "match it"): by day the box takes the cards' colour, no darker than they are.
        else -> if (light) scheme.surfaceContainer else scheme.surfaceContainerHigh
    }
    val outline = when {
        ring != null -> ring
        frost -> androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = if (light) 0.55f else 0.25f))
        glass -> androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.5f))
        eink -> androidx.compose.foundation.BorderStroke(1.5.dp, scheme.onSurface)
        classic -> androidx.compose.foundation.BorderStroke(1.dp, if (light) scheme.outlineVariant else scheme.outline)
        else -> null
    }
    TextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 16.dp)
            .then(if (classic && light && !frost) Modifier.shadow(1.dp, shape) else Modifier)
            .then(if (outline != null) Modifier.border(outline, shape) else Modifier),
        singleLine = true,
        shape = shape,
        placeholder = { Text(stringResource(R.string.settings_search_hint)) },
        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) IconButton(onClick = { onQueryChange("") }) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.close))
            }
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = container,
            unfocusedContainerColor = container,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
            focusedPlaceholderColor = if (glass) Color.White.copy(alpha = 0.85f) else scheme.onSurfaceVariant,
            unfocusedPlaceholderColor = if (glass) Color.White.copy(alpha = 0.85f) else scheme.onSurfaceVariant,
            focusedLeadingIconColor = if (glass) Color.White else scheme.onSurfaceVariant,
            unfocusedLeadingIconColor = if (glass) Color.White else scheme.onSurfaceVariant,
            focusedTrailingIconColor = if (glass) Color.White else scheme.onSurfaceVariant,
            unfocusedTrailingIconColor = if (glass) Color.White else scheme.onSurfaceVariant,
            focusedTextColor = if (glass) Color.White else scheme.onSurface,
            unfocusedTextColor = if (glass) Color.White else scheme.onSurface,
        ),
    )
}


/**
 * Lede (owner, 11 Dec, boards SetHdr{Compact,Title,Pinned}{Expr,Glass,Classic,Eink}): the Settings header without the
 * banner, Compact (one title row) or Title (a big title), each with its style's banner motif in small.
 * Expressive: tonal round back button, title in the app colour, the golden scalloped sun (moon at night), orange wave.
 * Glass: frosted back button and search pill over the soft background, a glassy sun. Classic: serif title, a small sun
 * (moon) in rings, ink line + orange mark. E-ink: serif ink title, double ink rule, no picture.
 */
@Composable
private fun PlainSettingsHeader(title: String, onBack: () -> Unit, query: String, onQueryChange: (String) -> Unit, compact: Boolean) {
    val kind = bannerKind()
    Column(Modifier.fillMaxWidth().statusBarsPadding()) {
        if (compact) {
            PlainTitleRow(kind, title, onBack)
            PlainSearch(kind, query, onQueryChange)
            PlainRule(kind, full = false)
        } else {
            Box(Modifier.padding(start = 8.dp, top = 4.dp)) { PlainBack(kind, onBack) }
            androidx.compose.foundation.layout.Row(
                verticalAlignment = androidx.compose.ui.Alignment.Bottom,
                modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
            ) {
                Text(
                    title,
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontFamily = plainTitleFont(kind),
                        fontWeight = FontWeight.Bold,
                        fontSize = when (kind) { BannerKind.Classic -> 38.sp; BannerKind.Eink -> 42.sp; else -> 44.sp },
                    ),
                    color = plainTitleColour(kind),
                    modifier = Modifier.weight(1f),
                )
                PlainMark(kind, 48.dp)
            }
            PlainTitleLine(kind)
            androidx.compose.foundation.layout.Spacer(Modifier.height(8.dp))
            PlainSearch(kind, query, onQueryChange)
        }
    }
}

/** Back, title and the small mark in one row: the Compact header, and the pinned bar of both plain headers. */
@Composable
private fun PlainTitleRow(kind: BannerKind, title: String, onBack: () -> Unit) {
    androidx.compose.foundation.layout.Row(
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 12.dp, top = 4.dp, bottom = 2.dp),
    ) {
        PlainBack(kind, onBack)
        Text(
            title,
            style = MaterialTheme.typography.titleLarge.copy(fontFamily = plainTitleFont(kind), fontWeight = FontWeight.Bold, fontSize = 22.sp),
            color = plainTitleColour(kind),
            modifier = Modifier.weight(1f).padding(start = 10.dp),
        )
        // Lede (owner, 21 Dec, note 3): no sun or moon beside the title in the Compact row (Title keeps its own).
    }
}

@Composable
private fun plainTitleColour(kind: BannerKind): Color {
    val scheme = MaterialTheme.colorScheme
    val light = scheme.surface.luminance() > 0.5f
    return when (kind) {
        BannerKind.Eink -> scheme.onSurface
        BannerKind.Classic -> if (!light) scheme.onSurface else if (isLedeColour()) Color(0xFF0B1F45) else scheme.primary
        else -> scheme.primary
    }
}

private fun plainTitleFont(kind: BannerKind): FontFamily? = if (kind == BannerKind.Classic || kind == BannerKind.Eink) FontFamily.Serif else null

/** The back button: tonal circle (Expressive), frosted circle with a fine ring (Glass), plain arrow (Classic, E-ink). */
@Composable
private fun PlainBack(kind: BannerKind, onBack: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val light = scheme.surface.luminance() > 0.5f
    val fill = when (kind) {
        BannerKind.Expressive -> scheme.secondaryContainer
        BannerKind.Glass -> if (light) Color.White.copy(alpha = 0.55f) else scheme.surface.copy(alpha = 0.45f)
        else -> Color.Transparent
    }
    val ring = if (kind == BannerKind.Glass) (if (light) Color.White.copy(alpha = 0.9f) else scheme.outlineVariant.copy(alpha = 0.5f)) else null
    val tint = if (kind == BannerKind.Expressive) scheme.onSecondaryContainer else plainTitleColour(kind)
    Box(
        Modifier.size(44.dp).clip(androidx.compose.foundation.shape.CircleShape).background(fill)
            .then(if (ring != null) Modifier.border(1.dp, ring, androidx.compose.foundation.shape.CircleShape) else Modifier)
            .clickable(onClick = onBack),
        contentAlignment = androidx.compose.ui.Alignment.Center,
    ) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = tint) }
}

/** The banner's motif in small: sun by day, full moon at night. Nothing on E-ink. */
@Composable
private fun PlainMark(kind: BannerKind, size: androidx.compose.ui.unit.Dp) {
    if (kind == BannerKind.Eink) return
    val scheme = MaterialTheme.colorScheme
    val night = scheme.surface.luminance() < 0.5f
    val ring = plainTitleColour(kind)
    Canvas(Modifier.size(size)) {
        val c = center
        val r = this.size.minDimension / 2f
        fun moon(rr: Float) = fullMoon(c, rr) // Lede (owner, 14 Dec): a full moon, not a crescent
        val sunBrush = Brush.radialGradient(0f to Color(0xFFFFE48F), 0.6f to Color(0xFFFFB53F), 1f to Color(0xFFFF7A1A), center = Offset(c.x - r * 0.15f, c.y - r * 0.15f), radius = r * 0.62f)
        when (kind) {
            BannerKind.Expressive -> if (night) moon(r * 0.6f) else {
                drawPath(cookiePath(c, r * 0.78f), Color(0xFFFFC34D))
                drawCircle(sunBrush, radius = r * 0.44f, center = c)
            }
            BannerKind.Glass -> {
                drawCircle(Brush.radialGradient(listOf((if (night) Color(0xFFDCE6FF) else Color(0xFFFFB53F)).copy(alpha = 0.28f), Color.Transparent), center = c, radius = r), radius = r, center = c)
                if (night) moon(r * 0.55f) else drawCircle(sunBrush, radius = r * 0.55f, center = c)
            }
            else -> { // Classic
                drawCircle(ring.copy(alpha = 0.18f), radius = r * 0.95f, center = c, style = Stroke(1.dp.toPx()))
                drawCircle(ring.copy(alpha = 0.28f), radius = r * 0.7f, center = c, style = Stroke(1.dp.toPx()))
                if (night) moon(r * 0.45f) else drawCircle(sunBrush, radius = r * 0.42f, center = c)
            }
        }
    }
}

/** Under the big title: the wave line (Expressive, Glass) or the rules (Classic, E-ink). */
@Composable
private fun PlainTitleLine(kind: BannerKind) {
    val scheme = MaterialTheme.colorScheme
    val lede = isLedeColour()
    when (kind) {
        BannerKind.Expressive, BannerKind.Glass -> {
            val brush = if (kind == BannerKind.Glass) {
                if (lede) Brush.horizontalGradient(listOf(Color(0xFFBFD5FF), Color(0xFFFFB07A), Color(0xFFFF9A50)))
                else Brush.horizontalGradient(listOf(scheme.primary.copy(alpha = 0.45f), scheme.tertiary))
            } else androidx.compose.ui.graphics.SolidColor(if (lede) Color(0xFFFF9A2E) else scheme.tertiary)
            Canvas(Modifier.padding(start = 24.dp).size(150.dp, 14.dp)) {
                val w = size.width; val m = size.height / 2; val a = 5.dp.toPx()
                val path = Path().apply {
                    moveTo(2.dp.toPx(), m)
                    quadraticTo(w * 0.25f, m - a, w * 0.5f, m)
                    quadraticTo(w * 0.75f, m + a, w - 2.dp.toPx(), m)
                }
                drawPath(path, brush, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
            }
        }
        else -> PlainRule(kind, full = false)
    }
}

/** Classic: an ink line, a gap and the orange rule (short at rest, [full] width when pinned). E-ink: a double ink rule. */
@Composable
private fun PlainRule(kind: BannerKind, full: Boolean) {
    val scheme = MaterialTheme.colorScheme
    when (kind) {
        BannerKind.Classic -> Column(Modifier.fillMaxWidth().padding(horizontal = if (full) 0.dp else 16.dp)) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(scheme.onSurface.copy(alpha = 0.55f)))
            androidx.compose.foundation.layout.Spacer(Modifier.height(2.dp))
            Box((if (full) Modifier.fillMaxWidth() else Modifier.size(64.dp, 3.dp)).height(3.dp).background(if (isLedeColour()) LedeOrange else scheme.tertiary))
        }
        BannerKind.Eink -> Column(Modifier.fillMaxWidth().padding(horizontal = if (full) 0.dp else 16.dp)) {
            Box(Modifier.fillMaxWidth().height(1.5.dp).background(scheme.onSurface))
            androidx.compose.foundation.layout.Spacer(Modifier.height(2.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(scheme.onSurface))
        }
        else -> Unit
    }
}

/** The search box in the plain headers; Glass gets a frosted pill with dark text (it sits on the light soft background). */
@Composable
private fun PlainSearch(kind: BannerKind, query: String, onQueryChange: (String) -> Unit, onBar: Boolean = false) {
    val scheme = MaterialTheme.colorScheme
    val light = scheme.surface.luminance() > 0.5f
    val look = when {
        BriefStyle.paper -> HeaderLook.Eink
        scheme.surface == Color.Black -> HeaderLook.Amoled
        !light -> HeaderLook.Dark
        else -> HeaderLook.Light
    }
    if (kind == BannerKind.Glass) HeaderSearch(
        query, onQueryChange, look, BannerKind.Expressive,
        fill = if (light) Color.White.copy(alpha = 0.55f) else scheme.surface.copy(alpha = 0.5f),
        ring = androidx.compose.foundation.BorderStroke(1.dp, if (light) Color.White.copy(alpha = 0.95f) else scheme.outlineVariant.copy(alpha = 0.5f)),
    ) else if (onBar && kind == BannerKind.Expressive) HeaderSearch(
        // Lede (owner, 24 Dec: "in expressive when glass is off the settings box almost disappears ... on scrolling"): the
        // pinned bar is filled with the cards' colour, which is the box's own colour, so the box melted into it (seen
        // on the phone). On the bar the box is white by day, as the banner's scrolled bar has it, with a hairline round it.
        query, onQueryChange, look, kind,
        fill = if (light) Color.White.copy(alpha = 0.94f) else null,
        ring = androidx.compose.foundation.BorderStroke(1.dp, scheme.outlineVariant),
    ) else HeaderSearch(query, onQueryChange, look, kind)
}

/**
 * Lede (owner, 11 Dec): for Compact and Title, once the header scrolls under the top a Compact bar is pinned there,
 * so back, the title and the search box stay in reach. Its fill: tonal with a soft shadow (Expressive), frosted with
 * a hairline (Glass), the page with the full-width rule (Classic) or the double ink rule (E-ink).
 */
@Composable
private fun PlainPinnedBar(listState: androidx.compose.foundation.lazy.LazyListState, query: String, onBack: () -> Unit, onQueryChange: (String) -> Unit) {
    val kind = bannerKind()
    val scheme = MaterialTheme.colorScheme
    val density = androidx.compose.ui.platform.LocalDensity.current
    val statusTop = androidx.compose.foundation.layout.WindowInsets.statusBars.getTop(density)
    val barPx = statusTop + with(density) { (50.dp + 80.dp).toPx() } // the title row and the search box with its padding
    val pinned by androidx.compose.runtime.remember(listState, barPx) {
        androidx.compose.runtime.derivedStateOf {
            val first = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == 0 }
            first == null || listState.firstVisibleItemScrollOffset > (first.size - barPx).coerceAtLeast(0f)
        }
    }
    val soft = softBackgroundOn(SoftWhere.Settings)
    val softTint = if (soft) softColours().tint else null
    val fill = when (kind) {
        BannerKind.Expressive -> softTint ?: scheme.surfaceContainer
        BannerKind.Glass -> (softTint ?: scheme.surface).copy(alpha = 0.92f)
        else -> softTint ?: scheme.surface
    }
    val still = BriefStyle.paper || me.ash.reader.brief.ui.style.LedeMotion.factor == 0f
    androidx.compose.animation.AnimatedVisibility(
        visible = pinned,
        enter = if (still) androidx.compose.animation.EnterTransition.None else androidx.compose.animation.fadeIn(),
        exit = if (still) androidx.compose.animation.ExitTransition.None else androidx.compose.animation.fadeOut(),
    ) {
        Column(
            Modifier.fillMaxWidth()
                .then(if (kind == BannerKind.Expressive) Modifier.shadow(3.dp) else Modifier)
                .background(fill)
                .statusBarsPadding(),
        ) {
            PlainTitleRow(kind, stringResource(R.string.settings), onBack)
            PlainSearch(kind, query, onQueryChange, onBar = true)
            when (kind) {
                BannerKind.Classic, BannerKind.Eink -> PlainRule(kind, full = true)
                BannerKind.Glass -> Box(Modifier.fillMaxWidth().height(1.dp).background(scheme.outlineVariant.copy(alpha = me.ash.reader.brief.ui.LedeAlpha.Hairline)))
                else -> Unit
            }
        }
    }
}
