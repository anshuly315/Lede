package me.ash.reader.brief.ui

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
    val lede = Color(0xFF2D7FF9)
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

/**
 * Lede: the Settings header from the owner's placeholder images. A deep blue banner under the status
 * bar with large, faint curved glass panes in it, a big serif "Settings" with a soft shadow, and a
 * lower edge rising gently to the right with Lede's orange line glowing along it. The search bar
 * sits just under the edge.
 *  - Light: a thick orange band with a white glow, on a light page.
 *  - Dark: the line glows softer, and two thin orange lines sweep across the top.
 *  - AMOLED: black, with blue only on the right; the line runs orange into cyan.
 *  - Glass: lighter blue; below the edge the banner goes on, frosted, with the search bar on the glass.
 *  - E-ink: charcoal on paper with an orange halftone edge, no glow.
 * Expressive has a deeper, wavier edge, a bigger title and a pill search bar; Classic a flatter edge,
 * a smaller title and a squarer search bar.
 */
@Composable
fun SettingsHeader(title: String, onBack: () -> Unit, query: String, onQueryChange: (String) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val classic = BriefStyle.design == DesignStyle.Classic
    val headerContext = LocalContext.current
    SettingsHeaderPrefs.init(headerContext)
    // Lede: a plain or compact header instead of the banner (Advanced settings → Look).
    if (SettingsHeaderPrefs.style != SettingsHeaderStyle.Banner) {
        PlainSettingsHeader(title, onBack, query, onQueryChange, compact = SettingsHeaderPrefs.style == SettingsHeaderStyle.Compact)
        return
    }
    // Lede: with another app colour than Lede's, the banner and its line take that colour.
    val themed = !isLedeColour() && !BriefStyle.paper
    val hue = hueOf(scheme.primary)
    val accentLine = scheme.tertiary
    val look = when {
        BriefStyle.paper -> HeaderLook.Eink
        scheme.surface == Color.Black -> HeaderLook.Amoled
        me.ash.reader.brief.ui.glass.glassActive() -> HeaderLook.Glass
        scheme.surface.luminance() < 0.5f -> HeaderLook.Dark
        else -> HeaderLook.Light
    }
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
        // Lede: E-ink is paper all the way up, so its icons follow the paper (dark ink on white).
        controller?.isAppearanceLightStatusBars = inPanes && scheme.surface.luminance() > 0.5f // Lede (owner, 8 Dec): E-ink's banner is an ink block now, so its icons are light too
        onDispose { if (before != null) controller.isAppearanceLightStatusBars = before }
    }
    val page = scheme.surface
    val ink = scheme.onSurface
    // Lede (owner, 8 Dec, mock-up C): E-ink is a solid ink block with the title in paper white and the logo's orange along its edge.
    val einkBlock = if (page.luminance() > 0.5f) ink else Color(0xFF2B2B2B)
    val einkTitle = if (page.luminance() > 0.5f) page else ink
    Box(Modifier.fillMaxWidth()) {
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val searchBand = 88.dp.toPx() // the search bar's strip under the edge
            val h = size.height - searchBand // where the banner's edge is drawn
            // The edge rises to the right (Expressive: a soft S; Classic: nearly straight).
            val y0 = h * (if (classic) 0.93f else 0.96f)
            val y1 = h * (if (classic) 0.80f else 0.74f)
            val edge = Path().apply {
                moveTo(0f, y0)
                if (classic) cubicTo(w * 0.35f, y0 - (y0 - y1) * 0.35f, w * 0.65f, y0 - (y0 - y1) * 0.70f, w, y1)
                else cubicTo(w * 0.30f, y0 - (y0 - y1) * 0.10f, w * 0.55f, y0 - (y0 - y1) * 0.75f, w, y1)
            }
            val above = Path().apply {
                addPath(edge); lineTo(w, 0f); lineTo(0f, 0f); close()
            }
            val below = Path().apply {
                addPath(edge); lineTo(w, size.height); lineTo(0f, size.height); close()
            }
            val (c0, c1, glow) = if (themed) when (look) {
                HeaderLook.Amoled -> Triple(Color.Black, hsv(hue, 0.85f, 0.20f), hsv(hue, 0.75f, 0.55f))
                HeaderLook.Glass -> Triple(hsv(hue, 0.80f, 0.50f), hsv(hue, 0.65f, 0.86f), hsv(hue, 0.45f, 0.95f))
                HeaderLook.Dark -> Triple(hsv(hue, 0.85f, 0.22f), hsv(hue, 0.75f, 0.75f), hsv(hue, 0.65f, 0.88f))
                else -> Triple(hsv(hue, 0.85f, 0.30f), hsv(hue, 0.70f, 0.85f), hsv(hue, 0.55f, 0.92f))
            } else when (look) {
                HeaderLook.Light -> Triple(Color(0xFF0A1E4A), Color(0xFF2B63D9), Color(0xFF3B78EA))
                HeaderLook.Glass -> Triple(Color(0xFF15387F), Color(0xFF3D74DA), Color(0xFF6A98EE))
                HeaderLook.Dark -> Triple(Color(0xFF081739), Color(0xFF1F55C6), Color(0xFF2F6BE0))
                HeaderLook.Amoled -> Triple(Color(0xFF000000), Color(0xFF07152F), Color(0xFF173E86))
                HeaderLook.Eink -> Triple(Color(0xFF1A1A1A), Color(0xFF2A2A2A), Color(0xFF333333))
            }
            val whole = Path().apply { addRect(androidx.compose.ui.geometry.Rect(0f, 0f, w, size.height)) }
            // The banner (Glass: it carries on under the search bar too).
            clipPath(if (look == HeaderLook.Glass) whole else above) {
                if (look == HeaderLook.Eink) {
                    drawRect(einkBlock)
                } else {
                    drawRect(Brush.linearGradient(listOf(c0, c1), start = Offset(0f, 0f), end = Offset(w, size.height)))
                    val gc = Offset(w * 0.85f, h * 0.62f)
                    drawCircle(Brush.radialGradient(listOf(glow.copy(alpha = 0.55f), Color.Transparent), center = gc, radius = w * 0.6f), radius = w * 0.6f, center = gc)
                    glassPanes(w, h)
                }
                if (look == HeaderLook.Dark && !themed) {
                    // Two thin orange lines across the top, as in the dark placeholder.
                    val t1 = Path().apply { moveTo(-w * 0.05f, h * 0.20f); cubicTo(w * 0.25f, h * 0.10f, w * 0.50f, h * 0.38f, w * 1.05f, h * 0.45f) }
                    val t2 = Path().apply { moveTo(w * 0.55f, -h * 0.02f); cubicTo(w * 0.62f, h * 0.20f, w * 0.80f, h * 0.30f, w * 1.05f, h * 0.36f) }
                    for (t in listOf(t1, t2)) {
                        drawPath(t, Color(0xFFFFA866).copy(alpha = 0.18f), style = Stroke(6.dp.toPx(), cap = StrokeCap.Round))
                        drawPath(t, Color(0xFFFFB27A).copy(alpha = 0.85f), style = Stroke(1.4.dp.toPx(), cap = StrokeCap.Round))
                    }
                }
            }
            if (look == HeaderLook.Glass) {
                // Frosted below the edge: the page's colour, mostly see-through.
                drawPath(below, page.copy(alpha = 0.55f))
                drawPath(below, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.10f), Color.Transparent), startY = y1, endY = size.height))
            } else {
                drawPath(below, page)
            }
            // The orange line along the edge (another app colour: its accent colour).
            if (themed && look != HeaderLook.Eink) {
                drawPath(edge, if (look == HeaderLook.Light) Color.White.copy(alpha = 0.85f) else accentLine.copy(alpha = 0.25f), style = Stroke((if (look == HeaderLook.Light) 16 else 12).dp.toPx(), cap = StrokeCap.Round))
                drawPath(edge, accentLine, style = Stroke((if (look == HeaderLook.Light) 5f else 2.5f).dp.toPx(), cap = StrokeCap.Round))
            } else
            when (look) {
                HeaderLook.Light -> {
                    drawPath(edge, Color.White.copy(alpha = 0.85f), style = Stroke(16.dp.toPx(), cap = StrokeCap.Round))
                    drawPath(edge, Brush.horizontalGradient(listOf(Color(0xFFF07A1A), Color(0xFFFF9A2E), Color(0xFFF26A10))), style = Stroke(5.dp.toPx(), cap = StrokeCap.Round))
                }
                HeaderLook.Dark -> {
                    drawPath(edge, Color(0xFFFF8A2A).copy(alpha = 0.22f), style = Stroke(12.dp.toPx(), cap = StrokeCap.Round))
                    drawPath(edge, Brush.horizontalGradient(listOf(Color(0xFFE0661A), Color(0xFFFFA24A))), style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
                }
                HeaderLook.Amoled -> {
                    val line = Brush.horizontalGradient(listOf(Color(0xFFF25200), Color(0xFFFF9A3C), Color(0xFF8FD3FF), Color(0xFF2EE6FF)))
                    drawPath(edge, line, alpha = 0.30f, style = Stroke(12.dp.toPx(), cap = StrokeCap.Round))
                    drawPath(edge, line, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
                }
                HeaderLook.Glass -> {
                    val line = Brush.horizontalGradient(listOf(Color(0xFFBFD5FF), Color(0xFFFFB07A), Color(0xFFFF9A50), Color(0xFFE8F0FF)))
                    drawPath(edge, line, alpha = 0.35f, style = Stroke(10.dp.toPx(), cap = StrokeCap.Round))
                    drawPath(edge, line, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
                }
                HeaderLook.Eink -> drawPath(edge, Color(0xFFF25200), style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
            }
        }
        Column(Modifier.fillMaxWidth().statusBarsPadding()) {
            IconButton(onClick = onBack, modifier = Modifier.padding(start = 4.dp, top = 4.dp)) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = if (look == HeaderLook.Eink) einkTitle else Color.White)
            }
            Text(
                title,
                style = MaterialTheme.typography.displayMedium.copy(
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (classic) 40.sp else 50.sp,
                    shadow = if (look == HeaderLook.Eink) null else Shadow(Color.Black.copy(alpha = 0.35f), Offset(0f, 3f), 10f),
                ),
                color = if (look == HeaderLook.Eink) einkTitle else Color.White,
                modifier = Modifier.padding(start = 24.dp, top = if (classic) 20.dp else 24.dp, bottom = if (classic) 34.dp else 40.dp), // Lede (owner, 6 Dec evening): slimmer, so Settings fits one page
            )
            HeaderSearch(query, onQueryChange, look, classic)
        }
    }
}

/**
 * Lede (owner, 8 Dec): the search box stays where it is under the banner, and once the banner has scrolled
 * away a copy of it is pinned at the top of the page (with the status bar's icons turned dark on a light page).
 * Laid over the list by SettingsPage; only with the banner header.
 */
@Composable
fun SettingsStickySearch(listState: androidx.compose.foundation.lazy.LazyListState, query: String, onQueryChange: (String) -> Unit) {
    val context = LocalContext.current
    SettingsHeaderPrefs.init(context)
    if (SettingsHeaderPrefs.style != SettingsHeaderStyle.Banner) return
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
    val view = LocalView.current
    val LocalSettingsSelectedNow = LocalSettingsSelected.current // Lede
    // Also when the banner comes back into the list while the box is still pinned (the banner turns the icons white as it appears).
    val bannerShown by remember(listState) { androidx.compose.runtime.derivedStateOf { listState.layoutInfo.visibleItemsInfo.any { it.index == 0 } } }
    androidx.compose.runtime.LaunchedEffect(pinned, bannerShown) {
        var c = context
        while (c is ContextWrapper && c !is Activity) c = c.baseContext
        val window = (c as? Activity)?.window ?: return@LaunchedEffect
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = (pinned || LocalSettingsSelectedNow != null) && scheme.surface.luminance() > 0.5f
    }
    // Lede (phone test, 9 Dec): leaving Settings puts the icons back as the page below wants them (they stayed white over Add feeds).
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose {
            var c = context
            while (c is ContextWrapper && c !is Activity) c = c.baseContext
            (c as? Activity)?.window?.let { WindowCompat.getInsetsController(it, view).isAppearanceLightStatusBars = scheme.surface.luminance() > 0.5f }
        }
    }
    if (!pinned) return
    val look = when {
        BriefStyle.paper -> HeaderLook.Eink
        scheme.surface == Color.Black -> HeaderLook.Amoled
        scheme.surface.luminance() < 0.5f -> HeaderLook.Dark
        else -> HeaderLook.Light
    }
    androidx.compose.material3.Surface(color = scheme.surface, shadowElevation = if (BriefStyle.paper) 0.dp else 3.dp, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.statusBarsPadding()) {
            HeaderSearch(query, onQueryChange, look, BriefStyle.design == DesignStyle.Classic)
            if (BriefStyle.paper) androidx.compose.material3.HorizontalDivider(color = scheme.onSurface.copy(alpha = 0.55f))
        }
    }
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

/** E-ink: an orange halftone that thickens towards the edge. */
private fun DrawScope.halftone(w: Float, h: Float, y0: Float, y1: Float, dot: Color = Color(0xFFE0703A)) {
    val step = 8.dp.toPx()
    var y = h * 0.45f
    while (y < h) {
        var x = 0f
        while (x < w) {
            val edgeY = y0 + (y1 - y0) * (x / w)
            val near = 1f - ((edgeY - y) / (h * 0.32f)).coerceIn(0f, 1f)
            if (near > 0.05f && y < edgeY) drawCircle(dot, radius = step * 0.45f * near, center = Offset(x, y))
            x += step
        }
        y += step
    }
}

/** The search bar under the edge: a pill (Expressive) or rounded square (Classic); frosted on glass. */
@Composable
private fun HeaderSearch(query: String, onQueryChange: (String) -> Unit, look: HeaderLook, classic: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val glass = look == HeaderLook.Glass
    val container = when (look) {
        HeaderLook.Glass -> Color.White.copy(alpha = 0.28f)
        HeaderLook.Amoled -> Color(0xFF1C1C1E)
        HeaderLook.Eink -> Color.Transparent // Lede: an outlined box on the paper
        else -> scheme.surfaceContainerHigh
    }
    val eink = look == HeaderLook.Eink
    TextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 16.dp)
            .then(if (eink) Modifier.border(1.dp, scheme.onSurface, RoundedCornerShape(if (classic) 12.dp else 50.dp)) else Modifier),
        singleLine = true,
        shape = RoundedCornerShape(if (classic) 12.dp else 50.dp),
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
            focusedTextColor = if (glass) Color.White else scheme.onSurface,
            unfocusedTextColor = if (glass) Color.White else scheme.onSurface,
        ),
    )
}


/**
 * Lede: the Settings header without the banner: a back button, the title (big, or small in one row
 * when [compact]) and the search bar, on the page. Follows the look: serif ink on e-ink, the app's
 * colours elsewhere.
 */
@Composable
private fun PlainSettingsHeader(title: String, onBack: () -> Unit, query: String, onQueryChange: (String) -> Unit, compact: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val classic = BriefStyle.design == DesignStyle.Classic
    val look = when {
        BriefStyle.paper -> HeaderLook.Eink
        scheme.surface == Color.Black -> HeaderLook.Amoled
        scheme.surface.luminance() < 0.5f -> HeaderLook.Dark
        else -> HeaderLook.Light
    }
    Column(Modifier.fillMaxWidth().statusBarsPadding()) {
        if (compact) {
            androidx.compose.foundation.layout.Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, modifier = Modifier.padding(start = 4.dp, top = 4.dp)) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = scheme.onSurface) }
                Text(
                    title,
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = if (BriefStyle.paper) FontFamily.Serif else null, fontWeight = FontWeight.SemiBold),
                    color = scheme.onSurface,
                    modifier = Modifier.padding(start = 4.dp),
                )
            }
        } else {
            IconButton(onClick = onBack, modifier = Modifier.padding(start = 4.dp, top = 4.dp)) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = scheme.onSurface)
            }
            Text(
                title,
                style = MaterialTheme.typography.displayMedium.copy(
                    fontFamily = if (BriefStyle.paper) FontFamily.Serif else null,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (classic) 36.sp else 44.sp,
                ),
                color = if (BriefStyle.paper) scheme.onSurface else scheme.primary,
                modifier = Modifier.padding(start = 24.dp, top = 20.dp, bottom = 16.dp),
            )
            if (BriefStyle.paper) androidx.compose.material3.HorizontalDivider(Modifier.padding(horizontal = 24.dp), thickness = 1.5.dp, color = scheme.onSurface)
        }
        HeaderSearch(query, onQueryChange, look, classic)
    }
}
