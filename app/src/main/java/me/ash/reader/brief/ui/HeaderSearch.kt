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
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import me.ash.reader.brief.ui.style.LedeMotion

// Lede (owner, 24 Dec, pick 19): moved here, unchanged, from SettingsHeader.kt, which had grown to 1120 lines.

// The same orange as SettingsHeader.kt keeps for itself: another file in this folder has a private colour of this name,
// so it cannot be shared between the two.
private val LedeOrange = Color(0xFFF25200)

/** The search box and the back button's circle on a black page. */
private val AmoledBox = Color(0xFF1C1C1E)

/** A soft glow along [path]: three wide, faint strokes (the look of a ~5 dp blur). */
internal fun DrawScope.softGlow(path: Path, brush: Brush, width: Float, alpha: Float) {
    drawPath(path, brush, alpha = alpha * 0.22f, style = Stroke(width * 2.0f, cap = StrokeCap.Round))
    drawPath(path, brush, alpha = alpha * 0.35f, style = Stroke(width * 1.4f, cap = StrokeCap.Round))
    drawPath(path, brush, alpha = alpha * 0.55f, style = Stroke(width, cap = StrokeCap.Round))
}

/** E-ink: an orange halftone in the block's last [band] px: an 8 dp grid, rows offset, dots growing to 0.45 × step at the edge. */
internal fun DrawScope.einkHalftone(w: Float, h: Float, band: Float) {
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
internal fun HeaderSearch(query: String, onQueryChange: (String) -> Unit, look: HeaderLook, kind: BannerKind, fill: Color? = null, frost: Boolean = false, ring: BorderStroke? = null) {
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
        look == HeaderLook.Amoled -> AmoledBox
        // Lede (owner, 22 Dec: "match it"): by day the box takes the cards' colour, no darker than they are.
        else -> if (light) scheme.surfaceContainer else scheme.surfaceContainerHigh
    }
    val outline = when {
        ring != null -> ring
        frost -> BorderStroke(1.dp, Color.White.copy(alpha = if (light) 0.55f else 0.25f))
        glass -> BorderStroke(1.dp, Color.White.copy(alpha = 0.5f))
        eink -> BorderStroke(1.5.dp, scheme.onSurface)
        classic -> BorderStroke(1.dp, if (light) scheme.outlineVariant else scheme.outline)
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
internal fun PlainSettingsHeader(title: String, onBack: () -> Unit, query: String, onQueryChange: (String) -> Unit, compact: Boolean) {
    val kind = bannerKind()
    Column(Modifier.fillMaxWidth().statusBarsPadding()) {
        if (compact) {
            PlainTitleRow(kind, title, onBack)
            PlainSearch(kind, query, onQueryChange)
            PlainRule(kind, full = false)
        } else {
            Box(Modifier.padding(start = plainBackStart(kind), top = 4.dp)) { PlainBack(kind, onBack) }
            Row(
                verticalAlignment = Alignment.Bottom,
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
                // Lede (owner, 26 Dec: "14 higher"): Classic's sun and moon sat almost on the line under the title.
                PlainMark(kind, 48.dp, if (kind == BannerKind.Classic) Modifier.offset(y = (-14).dp) else Modifier)
            }
            PlainTitleLine(kind)
            Spacer(Modifier.height(8.dp))
            PlainSearch(kind, query, onQueryChange)
        }
    }
}

/** Back, title and the small mark in one row: the Compact header, and the pinned bar of both plain headers. */
@Composable
private fun PlainTitleRow(kind: BannerKind, title: String, onBack: () -> Unit, onBar: Boolean = false) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(start = plainBackStart(kind), end = 12.dp, top = 4.dp, bottom = 2.dp),
    ) {
        PlainBack(kind, onBack, onBar)
        Text(
            title,
            style = MaterialTheme.typography.titleLarge.copy(fontFamily = plainTitleFont(kind), fontWeight = FontWeight.Bold, fontSize = 22.sp),
            color = plainTitleColour(kind),
            modifier = Modifier.weight(1f).padding(start = if (kind == BannerKind.Expressive || kind == BannerKind.Glass) 12.dp else 10.dp),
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

/** Where the back button starts: its circle (Expressive, Glass) stands in line with the search box under it, a plain arrow at the edge. */
private fun plainBackStart(kind: BannerKind): Dp = if (kind == BannerKind.Expressive || kind == BannerKind.Glass) 20.dp else 8.dp

/**
 * The back button: a circle in the search box's own soft colour (Expressive; owner, 26 Dec: "soft circle, because then it
 * will go with the glass look too"), a frosted circle with a fine ring (Glass), a plain arrow (Classic, E-ink). [onBar]: on
 * the bar pinned at the top, where the box is white with a hairline, and so is the circle.
 */
@Composable
private fun PlainBack(kind: BannerKind, onBack: () -> Unit, onBar: Boolean = false) {
    val scheme = MaterialTheme.colorScheme
    val light = scheme.surface.luminance() > 0.5f
    val fill = when (kind) {
        BannerKind.Expressive -> when {
            onBar && light -> Color.White.copy(alpha = 0.94f)
            scheme.surface == Color.Black -> AmoledBox
            light -> scheme.surfaceContainer
            else -> scheme.surfaceContainerHigh
        }
        BannerKind.Glass -> if (light) Color.White.copy(alpha = 0.55f) else scheme.surface.copy(alpha = 0.45f)
        else -> Color.Transparent
    }
    val ring = when (kind) {
        BannerKind.Glass -> if (light) Color.White.copy(alpha = 0.9f) else scheme.outlineVariant.copy(alpha = 0.5f)
        BannerKind.Expressive -> if (onBar) scheme.outlineVariant else null
        else -> null
    }
    val tint = if (kind == BannerKind.Expressive) scheme.onSurface else plainTitleColour(kind)
    Box(
        Modifier.size(if (kind == BannerKind.Expressive || kind == BannerKind.Glass) 42.dp else 44.dp).clip(CircleShape).background(fill)
            .then(if (ring != null) Modifier.border(1.dp, ring, CircleShape) else Modifier)
            .clickable(onClick = onBack),
        contentAlignment = Alignment.Center,
    ) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = tint) }
}

/** The banner's motif in small: sun by day, full moon at night. Nothing on E-ink. */
@Composable
private fun PlainMark(kind: BannerKind, size: Dp, modifier: Modifier = Modifier) {
    if (kind == BannerKind.Eink) return
    val scheme = MaterialTheme.colorScheme
    val night = scheme.surface.luminance() < 0.5f
    val ring = plainTitleColour(kind)
    Canvas(modifier.size(size)) {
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
            } else SolidColor(if (lede) Color(0xFFFF9A2E) else scheme.tertiary)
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
            Spacer(Modifier.height(2.dp))
            Box((if (full) Modifier.fillMaxWidth() else Modifier.size(64.dp, 3.dp)).height(3.dp).background(if (isLedeColour()) LedeOrange else scheme.tertiary))
        }
        BannerKind.Eink -> Column(Modifier.fillMaxWidth().padding(horizontal = if (full) 0.dp else 16.dp)) {
            Box(Modifier.fillMaxWidth().height(1.5.dp).background(scheme.onSurface))
            Spacer(Modifier.height(2.dp))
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
        ring = BorderStroke(1.dp, if (light) Color.White.copy(alpha = 0.95f) else scheme.outlineVariant.copy(alpha = 0.5f)),
    ) else if (onBar && kind == BannerKind.Expressive) HeaderSearch(
        // Lede (owner, 24 Dec: "in expressive when glass is off the settings box almost disappears ... on scrolling"): the
        // pinned bar is filled with the cards' colour, which is the box's own colour, so the box melted into it (seen
        // on the phone). On the bar the box is white by day, as the banner's scrolled bar has it, with a hairline round it.
        query, onQueryChange, look, kind,
        fill = if (light) Color.White.copy(alpha = 0.94f) else null,
        ring = BorderStroke(1.dp, scheme.outlineVariant),
    ) else HeaderSearch(query, onQueryChange, look, kind)
}

/**
 * Lede (owner, 11 Dec): for Compact and Title, once the header scrolls under the top a Compact bar is pinned there,
 * so back, the title and the search box stay in reach. Its fill: tonal with a soft shadow (Expressive), frosted with
 * a hairline (Glass), the page with the full-width rule (Classic) or the double ink rule (E-ink).
 */
@Composable
internal fun PlainPinnedBar(listState: LazyListState, query: String, onBack: () -> Unit, onQueryChange: (String) -> Unit) {
    val kind = bannerKind()
    val scheme = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val statusTop = WindowInsets.statusBars.getTop(density)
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
    val still = BriefStyle.paper || LedeMotion.factor == 0f
    androidx.compose.animation.AnimatedVisibility(
        visible = pinned,
        enter = if (still) EnterTransition.None else androidx.compose.animation.fadeIn(),
        exit = if (still) ExitTransition.None else androidx.compose.animation.fadeOut(),
    ) {
        Column(
            Modifier.fillMaxWidth()
                .then(if (kind == BannerKind.Expressive) Modifier.shadow(3.dp) else Modifier)
                .background(fill)
                .statusBarsPadding(),
        ) {
            PlainTitleRow(kind, stringResource(R.string.settings), onBack, onBar = true)
            PlainSearch(kind, query, onQueryChange, onBar = true)
            when (kind) {
                BannerKind.Classic, BannerKind.Eink -> PlainRule(kind, full = true)
                BannerKind.Glass -> Box(Modifier.fillMaxWidth().height(1.dp).background(scheme.outlineVariant.copy(alpha = LedeAlpha.Hairline)))
                else -> Unit
            }
        }
    }
}
