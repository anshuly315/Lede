package me.ash.reader.brief.ui.style

import me.ash.reader.brief.ui.pickOne
import me.ash.reader.brief.motion.holdHint
import androidx.compose.material.icons.outlined.Animation

import me.ash.reader.brief.ui.selectedLookClip

import kotlinx.coroutines.launch

import androidx.compose.foundation.clickable

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.animation.animateContentSize
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.material.icons.outlined.Check
import androidx.compose.ui.graphics.graphicsLayer
import me.ash.reader.brief.ui.glass.glass
import com.kyant.backdrop.backdrops.layerBackdrop
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import android.os.Build
import android.os.SystemClock
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.LedeBrand
import me.ash.reader.brief.ui.LedeDuration
import me.ash.reader.brief.ui.PagerTicks
import me.ash.reader.brief.ui.SelectedLook
import me.ash.reader.brief.ui.glass.BriefGlass
import me.ash.reader.infrastructure.preference.LocalAmoledDarkTheme

/*
 * Brief You: a small picture of the app in the colours you have chosen. It is drawn from the live
 * theme, so it changes the moment you pick a colour, a scheme style, a contrast level or dark mode.
 */
@Composable
fun StylePreview(modifier: Modifier = Modifier, design: DesignStyle = BriefStyle.design) {
    val c = MaterialTheme.colorScheme
    val glassOn = me.ash.reader.brief.ui.glass.glassActive()
    val dark = c.surface.luminance() < 0.5f
    val classic = design == DesignStyle.Classic
    val compact = BriefLook.compactBar
    val barHeight = ((if (compact) me.ash.reader.brief.ui.compactBarHeight() else BriefLook.barHeightDp(true)) * 0.4f).dp
    val side = (BriefLook.barSideDp() * 0.4f).dp
    val bottom = (BriefLook.barBottom * 0.4f).dp
    val classicFlat = classic && !compact // Lede: Classic's bar is a plain full-width bar
    // Lede (owner, 7 Dec): with glass on, the bar becomes real glass over bright tiles (as on the Glass
    // page), fading and settling in when glass is switched on.
    val glassIn by androidx.compose.animation.core.animateFloatAsState(if (glassOn) 1f else 0f, androidx.compose.animation.core.tween(LedeDuration.Emphasized), label = "glassIn")
    val backdrop = com.kyant.backdrop.backdrops.rememberLayerBackdrop()
    val barShape = if (classicFlat) RoundedCornerShape(0.dp) else if (classic) RoundedCornerShape((BriefLook.classicBarCorner() * 12f / 32f).dp) else if (compact) CircleShape else RoundedCornerShape(12.dp)
    Box(modifier = modifier.fillMaxSize()) {
        // The page behind the bar. With glass on it gets colourful stripes, so the glass has something to show.
        Column(
            modifier =
                Modifier.fillMaxSize()
                    .then(if (glassOn) Modifier.layerBackdrop(backdrop) else Modifier)
                    .then(
                        if (glassOn) Modifier.drawBehind {
                            // A soft colourful wallpaper, so the glass has something to show.
                            fun blob(color: Color, cx: Float, cy: Float, r: Float) =
                                drawCircle(
                                    Brush.radialGradient(listOf(color.copy(alpha = 0.55f), Color.Transparent), center = Offset(cx * size.width, cy * size.height), radius = r * size.width),
                                    radius = r * size.width,
                                    center = Offset(cx * size.width, cy * size.height),
                                )
                            blob(c.primary, 0.15f, 0.25f, 0.55f)
                            blob(c.tertiary, 0.85f, 0.55f, 0.5f)
                            blob(c.secondary, 0.4f, 0.95f, 0.5f)
                        } else Modifier
                    ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // A top bar: back circle, title, accent circle.
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Dot(18.dp, c.onSurface)
                Line(80.dp, c.onSurface)
                Spacer(Modifier.weight(1f))
                Dot(18.dp, c.primary)
            }
            // Classic: flat article rows with thin lines between them. Expressive: a rounded card.
            if (classic) {
                Column(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(3) { i ->
                        if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(c.outlineVariant))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(Modifier.size(22.dp).clip(RoundedCornerShape(4.dp)).background(c.primaryContainer))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Line(if (i == 1) 130.dp else 160.dp, c.onSurface)
                                Line(90.dp, c.onSurfaceVariant.copy(alpha = 0.6f))
                            }
                        }
                    }
                }
            } else Column(
                modifier =
                    Modifier.fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(c.primaryContainer)
                        .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Line(120.dp, c.onPrimaryContainer)
                Line(170.dp, c.onPrimaryContainer.copy(alpha = 0.6f))
                Line(90.dp, c.onPrimaryContainer.copy(alpha = 0.6f))
            }
            // Chips in the other accent roles.
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip(c.secondaryContainer, classic)
                Chip(c.tertiaryContainer, classic)
                Chip(c.surfaceContainerHigh, classic)
            }
            // Lede: bright tiles under the bar for the glass to show (they fade in with it).
            Row(Modifier.fillMaxWidth().height(barHeight + bottom).graphicsLayer { alpha = glassIn }.clip(RoundedCornerShape(if (classic) 4.dp else 12.dp))) {
                if (glassIn > 0f) listOf(Color(0xFFE76F51), Color(0xFFF4A261), Color(0xFF2A9D8F), Color(0xFF264653), Color(0xFF8E7DBE)).forEach { tone ->
                    Box(Modifier.weight(1f).fillMaxHeight().background(tone))
                }
            }
        }
        // The bottom bar, drawn from the real bar settings: thickness, distance from the sides and from the bottom.
        Box(
            Modifier.align(Alignment.BottomCenter)
                .then(if (compact) Modifier.padding(bottom = bottom).height(barHeight) else if (classicFlat) Modifier.fillMaxWidth().height(barHeight) else Modifier.fillMaxWidth().padding(horizontal = side).padding(bottom = bottom).height(barHeight))
        ) {
            val barContent: @Composable () -> Unit = {
                if (compact) {
                    // The small bar: icons, with the name beside the selected one.
                    Row(
                        modifier = Modifier.fillMaxHeight().padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Dot(10.dp, c.onSecondaryContainer)
                        Row(
                            modifier = Modifier.clip(if (classic) RoundedCornerShape(5.dp) else CircleShape).background(c.primary).padding(horizontal = 8.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Dot(8.dp, c.onPrimary)
                            Line(26.dp, c.onPrimary)
                        }
                        Dot(10.dp, c.onSecondaryContainer)
                    }
                } else Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Dot(10.dp, c.onSecondaryContainer)
                    Box(Modifier.width(30.dp).height(16.dp).clip(CircleShape).background(c.primary))
                    Dot(10.dp, c.onSecondaryContainer)
                }
            }
            if (glassOn) {
                // An approximation of the glass (the real glass needs a real page behind it): the frost
                // and the theme tint are drawn over the stripes. Blur and refraction show on the real screens.
                val g = BriefGlass
                val veil = (if (dark) Color.Black else Color.White).copy(alpha = (g.frostPct() / 100f * 1.6f).coerceIn(0f, 0.9f))
                Box(
                    (if (compact) Modifier else Modifier.fillMaxSize())
                        .graphicsLayer { val k = 0.9f + 0.1f * glassIn; scaleX = k; scaleY = k }
                        .then(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) Modifier.glass(backdrop, barShape) else Modifier.clip(barShape).background(veil).background(c.primaryContainer.copy(alpha = (g.tintPct() / 100f).coerceIn(0f, 0.9f))))
                ) { barContent() }
            } else {
                Box((if (compact) Modifier else Modifier.fillMaxSize()).clip(barShape).background(c.secondaryContainer)) { barContent() }
            }
        }
    }
}

/**
 * Lede (owner, 13 Dec, option A of the mock-up): the design shown on three small screens side by side,
 * Feeds, a list and an open story, drawn from the live theme. Expressive: rounded tonal cards and a
 * floating pill bar; Classic: flat rows with hairlines and the flat bar with its ink line and accent
 * rule; E-ink: paper, ink outlines, square shapes, a hatched picture and a square ring on the picked tab.
 * Nothing moves and nothing is tapped. With glass on, the Feeds screen's bar is glass over soft colour.
 */
@Composable
private fun ThreeScreens(design: DesignStyle, paper: Boolean, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf("Feeds", "List", "Story").forEachIndexed { i, label ->
            Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                MiniScreen(i, design, paper, Modifier.weight(1f).fillMaxWidth())
                Text(
                    label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun Ln(m: Modifier, h: Dp, color: Color, square: Boolean = false) =
    Box(m.height(h).clip(RoundedCornerShape(if (square) 1.dp else h / 2)).background(color))

private fun Modifier.hatch(ink: Color) = drawBehind {
    val step = 5.dp.toPx()
    var x = -size.height
    while (x < size.width) {
        drawLine(ink.copy(alpha = 0.45f), Offset(x, size.height), Offset(x + size.height, 0f), strokeWidth = 0.8.dp.toPx())
        x += step
    }
}

@Composable
private fun MiniScreen(kind: Int, design: DesignStyle, paper: Boolean, modifier: Modifier) {
    val c = MaterialTheme.colorScheme
    val classic = paper || design == DesignStyle.Classic
    val ink = c.onSurface
    val soft = c.onSurfaceVariant.copy(alpha = 0.6f)
    val screen = RoundedCornerShape(12.dp)
    val glassOn = !paper && kind == 0 && me.ash.reader.brief.ui.glass.glassActive()
    val backdrop = com.kyant.backdrop.backdrops.rememberLayerBackdrop()
    val sq = RoundedCornerShape(2.dp)
    Box(modifier.clip(screen).background(c.surface).border(1.dp, if (paper) ink.copy(alpha = 0.7f) else c.outlineVariant, screen)) {
        Column(
            Modifier.fillMaxSize()
                .then(if (glassOn) Modifier.layerBackdrop(backdrop).drawBehind {
                    fun blob(color: Color, cx: Float, cy: Float, r: Float) = drawCircle(
                        Brush.radialGradient(listOf(color.copy(alpha = 0.55f), Color.Transparent), center = Offset(cx * size.width, cy * size.height), radius = r * size.width),
                        radius = r * size.width, center = Offset(cx * size.width, cy * size.height),
                    )
                    blob(c.primary, 0.2f, 0.75f, 0.7f); blob(c.tertiary, 0.85f, 0.9f, 0.6f)
                } else Modifier)
                .padding(horizontal = 7.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            // Top line
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                when (kind) {
                    0 -> { Ln(Modifier.width(24.dp), 5.dp, ink, paper); Ln(Modifier.width(10.dp), 3.dp, if (paper) ink else c.primary, paper) }
                    1 -> { Ln(Modifier.width(24.dp), 5.dp, ink, paper); Spacer(Modifier.weight(1f)); Box(Modifier.size(5.dp).clip(CircleShape).background(if (paper) ink else c.primary)) }
                    else -> {
                        Box(Modifier.size(8.dp).border(1.dp, ink, CircleShape)); Spacer(Modifier.weight(1f))
                        Ln(Modifier.width(6.dp), 3.dp, soft, paper); Ln(Modifier.width(6.dp), 3.dp, soft, paper)
                    }
                }
            }
            when (kind) {
                0 -> repeat(4) { i ->
                    val row = Modifier.fillMaxWidth().then(
                        when {
                            paper -> Modifier.border(1.dp, ink, sq).padding(3.dp)
                            classic -> Modifier.padding(vertical = 2.dp)
                            else -> Modifier.clip(RoundedCornerShape(8.dp)).background(c.primaryContainer.copy(alpha = 0.7f)).padding(3.dp)
                        }
                    )
                    Row(row, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (paper) Box(Modifier.size(5.dp).border(1.dp, ink, sq)) else Box(Modifier.size(5.dp).clip(RoundedCornerShape(1.dp)).background(c.primary))
                        Ln(Modifier.weight(1f).padding(end = if (i % 2 == 0) 2.dp else 8.dp), 3.dp, ink, paper)
                        if (paper) Box(Modifier.width(9.dp).height(5.dp).border(1.dp, ink, sq))
                        else Box(Modifier.width(9.dp).height(5.dp).clip(CircleShape).background(if (classic) c.secondaryContainer else c.onPrimaryContainer.copy(alpha = 0.35f)))
                    }
                    if (classic && !paper) Box(Modifier.fillMaxWidth().height(0.5.dp).background(c.outlineVariant))
                }
                1 -> repeat(3) {
                    val row = Modifier.fillMaxWidth().then(
                        when {
                            paper -> Modifier.border(1.dp, ink, sq).padding(3.dp)
                            classic -> Modifier.padding(vertical = 2.dp)
                            else -> Modifier.clip(RoundedCornerShape(10.dp)).background(c.primaryContainer.copy(alpha = 0.7f)).padding(3.dp)
                        }
                    )
                    Row(row, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        val thumb = Modifier.size(14.dp)
                        when {
                            paper -> Box(thumb.clip(sq).hatch(ink).border(1.dp, ink, sq))
                            classic -> Box(thumb.clip(RoundedCornerShape(3.dp)).background(c.primaryContainer.copy(alpha = 0.6f)))
                            else -> Box(thumb.clip(RoundedCornerShape(6.dp)).background(c.onPrimaryContainer.copy(alpha = 0.35f)))
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Ln(Modifier.fillMaxWidth(), 3.dp, ink, paper)
                            Ln(Modifier.fillMaxWidth(0.6f), 2.dp, soft, paper)
                        }
                    }
                    if (classic && !paper) Box(Modifier.fillMaxWidth().height(0.5.dp).background(c.outlineVariant))
                }
                else -> {
                    // A full-width picture, then the headline and the text
                    Box(
                        Modifier.padding(horizontal = 0.dp).fillMaxWidth().height(34.dp).then(
                            when {
                                paper -> Modifier.clip(sq).hatch(ink).border(1.dp, ink, sq)
                                else -> Modifier.clip(RoundedCornerShape(if (classic) 2.dp else 8.dp))
                                    .background(Brush.verticalGradient(listOf(c.primaryContainer, c.primary.copy(alpha = 0.45f))))
                            }
                        )
                    )
                    Spacer(Modifier.height(1.dp))
                    Ln(Modifier.fillMaxWidth(), 4.dp, ink, paper)
                    Ln(Modifier.fillMaxWidth(0.65f), 4.dp, ink, paper)
                    repeat(5) { i -> Ln(Modifier.fillMaxWidth(if (i == 4) 0.55f else 0.95f), 2.dp, soft, paper) }
                }
            }
        }
        // The bottom bar on Feeds (first tab picked) and the list (second tab picked); a story has none.
        if (kind < 2) {
            val picked = kind
            val tabs: @Composable () -> Unit = {
                Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    repeat(3) { t ->
                        val on = t == picked
                        Box(
                            Modifier.then(
                                when {
                                    !on -> Modifier.padding(horizontal = 3.dp, vertical = 2.dp)
                                    paper -> Modifier.border(1.dp, ink, sq).padding(horizontal = 3.dp, vertical = 2.dp)
                                    classic -> Modifier.drawBehind { drawLine(c.primary, Offset(0f, -3.dp.toPx()), Offset(size.width, -3.dp.toPx()), strokeWidth = 1.5.dp.toPx()) }.padding(horizontal = 3.dp, vertical = 2.dp)
                                    else -> Modifier.clip(CircleShape).background(c.primaryContainer).padding(horizontal = 3.dp, vertical = 2.dp)
                                }
                            )
                        ) { Ln(Modifier.width(10.dp), 2.dp, if (on) ink else soft, paper) }
                    }
                }
            }
            val g = BriefGlass
            if (classic) {
                Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .then(if (glassOn && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) Modifier.glass(backdrop, RoundedCornerShape(0.dp)) else Modifier.background(c.surface))) {
                    Box(Modifier.fillMaxWidth().height(if (paper) 1.dp else 0.7.dp).background(ink))
                    Spacer(Modifier.height(2.dp))
                    tabs()
                }
            } else {
                val pill = CircleShape
                Box(Modifier.align(Alignment.BottomCenter).padding(horizontal = 5.dp, vertical = 5.dp).fillMaxWidth()
                    .then(if (glassOn && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) Modifier.glass(backdrop, pill)
                        else Modifier.clip(pill).background(if (glassOn) c.surface.copy(alpha = (1f - g.frostPct() / 100f).coerceIn(0.3f, 1f)) else c.surfaceContainerHighest))
                ) { tabs() }
            }
        }
    }
}

@Composable private fun Dot(size: Dp, color: Color) = Box(Modifier.size(size).clip(CircleShape).background(color))

@Composable
private fun Line(width: Dp, color: Color) =
    Box(Modifier.width(width).height(8.dp).clip(RoundedCornerShape(4.dp)).background(color))

@Composable
private fun Chip(color: Color, classic: Boolean = false) =
    Box(Modifier.width(48.dp).height(22.dp).clip(if (classic) RoundedCornerShape(4.dp) else CircleShape).background(color))

/**
 * Lede: the big preview shows each design style, swiped sideways. Swiping and the chips only preview
 * (owner, 13 Dec): only the chip turned "Use …" applies a design. Each page draws its own design.
 */
@Composable
fun DesignPreviewPager(modifier: Modifier = Modifier, slim: Boolean = false, holdSource: MutableInteractionSource? = null) {
    val context = LocalContext.current
    val localResources = LocalResources.current // Lede (audit, 24 Dec, Lint): text read this way follows a language or size change
    BriefStyle.init(context)
    // Lede: three pages: Classic, Expressive and E-ink (null). E-ink keeps Classic's flat shapes underneath.
    val designs = listOf<DesignStyle?>(DesignStyle.Classic, DesignStyle.Expressive, null)
    fun currentIndex() = if (BriefStyle.paper) 2 else designs.indexOf(BriefStyle.design)
    val pager = androidx.compose.foundation.pager.rememberPagerState(initialPage = currentIndex()) { designs.size }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    PagerTicks(pager) // Lede (9 Dec): a tick as each design comes in
    // Lede (owner, 13 Dec): swiping the preview and tapping a chip only preview. A design (and the fonts
    // it brings) is applied only by the previewed style's chip once it reads "Use …".
    fun apply(page: Int) {
        if (page == currentIndex()) return
        BriefStyle.setLook(context, designs[page]) // Lede (14 Dec): fonts remembered per look
    }
    fun designName(d: DesignStyle?) = when (d) { null -> "E-ink"; DesignStyle.Classic -> "Classic"; DesignStyle.Expressive -> "Expressive" }
    // Lede (owner, 13 Dec): true while the pager is turned by the app itself (after a chip tap, or when
    // the design changes elsewhere), so no chip turns into "Use …" during that turn.
    var codeTurn by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    suspend fun turnTo(i: Int) {
        codeTurn = true
        try { pager.animateScrollToPage(i) } finally { codeTurn = false }
    }
    LaunchedEffect(BriefStyle.design, BriefStyle.paper) {
        val i = currentIndex()
        if (pager.currentPage != i && !pager.isScrollInProgress) turnTo(i)
    }
    // Lede: the Color & style page no longer folds this in place (its height fed back into the list's
    // scrolling, 9 Dec); it shows [DesignSlimStrip] pinned over the page instead. `slim` stays for callers.
    if (slim) { DesignSlimStrip(); return }
    run {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        HorizontalPager(
            state = pager,
            pageSpacing = 12.dp,
            contentPadding = PaddingValues(horizontal = 24.dp),
            modifier = Modifier.fillMaxWidth().height(250.dp), // Lede (13 Dec): three small screens need a little more height
        ) { page ->
            val d = designs[page]
            if (d == null) {
                // Lede: E-ink drawn in its own paper colours, with Classic's flat shapes.
                val dark = MaterialTheme.colorScheme.surface.red + MaterialTheme.colorScheme.surface.green + MaterialTheme.colorScheme.surface.blue < 1.5f
                MaterialTheme(colorScheme = me.ash.reader.brief.ui.einkScheme(dark, LocalAmoledDarkTheme.current.value)) {
                    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f), RoundedCornerShape(24.dp))) {
                        ThreeScreens(DesignStyle.Classic, paper = true, modifier = Modifier.padding(14.dp))
                    }
                }
            } else {
                Box(Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow)) {
                    ThreeScreens(d, paper = false, modifier = Modifier.padding(14.dp))
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        // Lede (owner, 13 Dec, card "B: the chip becomes the button"): there is no separate Use button. Once the
        // preview has settled on a style that is not the one in use (swiped to, or turned to by its chip), that
        // style's chip turns into the action: filled, a check in place of the dot, "Use <style>". Tapping it
        // applies the style. A plain chip only turns the preview; the Use chip ignores taps for 350 ms after it
        // appears, so a fast double tap on a plain chip can never apply.
        val previewed = pager.settledPage
        val showUse = !pager.isScrollInProgress && !codeTurn && previewed != currentIndex()
        val useIndex = if (showUse) previewed else -1
        var armedAt by androidx.compose.runtime.remember { androidx.compose.runtime.mutableLongStateOf(0L) }
        LaunchedEffect(useIndex) { armedAt = SystemClock.uptimeMillis() }
        val ink = BriefStyle.paper
        val dark = MaterialTheme.colorScheme.surface.red + MaterialTheme.colorScheme.surface.green + MaterialTheme.colorScheme.surface.blue < 1.5f
        val paperScheme = me.ash.reader.brief.ui.einkScheme(dark, LocalAmoledDarkTheme.current.value)
        val useLabel: (Int) -> String = { i -> localResources.getString(me.ash.reader.R.string.design_use, designName(designs[i])) }
        // Fit on one line without cutting a label: measure the row at each step and take the first that fits
        // (0: as before; 1: tighter gaps and plain-chip padding; 2: no check icon; 3: no dots on plain chips).
        // Lede (owner, 24 Dec): 2 dp above and below, so a chip's touch area reaches 48 dp (it was cut off at 46;
        // 1 dp measured 47 on the phone).
        BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp), contentAlignment = Alignment.Center) {
            val measurer = androidx.compose.ui.text.rememberTextMeasurer()
            val density = LocalDensity.current
            val plainStyle = MaterialTheme.typography.labelLarge
            val boldStyle = plainStyle.copy(fontWeight = FontWeight.SemiBold)
            fun textDp(t: String, st: TextStyle) = with(density) { measurer.measure(t, st, maxLines = 1, softWrap = false).size.width.toDp() }
            fun rowWidth(level: Int): Dp {
                val gap = if (level >= 1) 4.dp else 8.dp
                val plainPad = if (level >= 1) 8.dp else 12.dp
                var w = if (holdSource != null) 32.dp + gap else 0.dp
                designs.forEachIndexed { i, d ->
                    if (i > 0) w += gap
                    w += if (i == useIndex) 24.dp + (if (level >= 2) 0.dp else 22.dp) + textDp(useLabel(i), boldStyle)
                    else plainPad * 2 + (if (level >= 3) 0.dp else 14.dp) + textDp(designName(d), if (currentIndex() == i) boldStyle else plainStyle)
                }
                return w
            }
            val room = maxWidth
            val level = (0..3).firstOrNull { rowWidth(it) <= room } ?: 3
            val gap = if (level >= 1) 4.dp else 8.dp
            val plainPad = if (level >= 1) 8.dp else 12.dp
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(gap)) {
            // Lede (owner, 9 Dec): hold the design tiles for Motion; the small motion icon wears the hold ring.
            if (holdSource != null) Box(Modifier.size(32.dp).holdHint(true, holdSource), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Animation, contentDescription = "Hold for motion options", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
            }
            designs.forEachIndexed { i, d ->
                val on = currentIndex() == i // Lede (13 Dec): the chip shows the design in use, not the page being previewed
                val isUse = i == useIndex
                val sizeAnim = if (ink) Modifier else Modifier.animateContentSize()
                if (isUse) {
                    // The shape of the style it would switch to; in E-ink (in use) always ink on paper, square.
                    val shape: Shape = when {
                        ink || d == null -> RoundedCornerShape(2.dp)
                        d == DesignStyle.Classic -> RoundedCornerShape(4.dp) // Classic's squarer button
                        else -> Corner.Full
                    }
                    val toInk = d == null && !ink
                    // Classic: a 2 dp brand-orange rule along the bottom. Owner (14 Dec): the chip follows the theme,
                    // light by day and dark at night (it was ink, so dark by day and white at night), with a hairline.
                    val toClassic = d == DesignStyle.Classic && !ink
                    val fill = when { ink -> MaterialTheme.colorScheme.onSurface; toClassic -> MaterialTheme.colorScheme.surfaceContainerHighest; toInk -> paperScheme.surface; else -> MaterialTheme.colorScheme.primary }
                    val fg = when { ink -> MaterialTheme.colorScheme.surface; toClassic -> MaterialTheme.colorScheme.onSurface; toInk -> paperScheme.onSurface; else -> MaterialTheme.colorScheme.onPrimary }
                    val desc = "Use ${designName(d)} style"
                    Row(
                        sizeAnim.clip(shape).background(fill, shape)
                            .then(if (toInk) Modifier.border(1.5.dp, paperScheme.onSurface, shape) else if (toClassic) Modifier.border(1.dp, MaterialTheme.colorScheme.outline, shape) else Modifier)
                            .then(if (toClassic) Modifier.drawBehind { val h = 2.dp.toPx(); drawRect(LedeBrand.Orange, topLeft = Offset(0f, size.height - h), size = Size(size.width, h)) } else Modifier)
                            .clickable(role = Role.Button) {
                                if (SystemClock.uptimeMillis() - armedAt >= 350L) apply(i)
                            }
                            .semantics { contentDescription = desc }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (level < 2) Icon(Icons.Outlined.Check, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
                        Text(useLabel(i), maxLines = 1, softWrap = false, style = boldStyle, color = fg)
                    }
                } else {
                    // Lede (owner, 17 Dec): in Classic the chips take Classic's button, as "Use Classic" draws it: 4 dp
                    // corners, and the one in use filled with a hairline and the orange rule along its bottom.
                    val classicChips = BriefStyle.design == DesignStyle.Classic && !ink
                    val classicShape = RoundedCornerShape(4.dp)
                    Row(
                        (if (!classicChips) sizeAnim.selectedLookClip(on, Corner.Pill) // Lede (owner, 9 Dec): the shared selected look (brief/ui/Selected.kt); 11 Dec: nearly square in E-ink
                        else if (on) sizeAnim.clip(classicShape).background(MaterialTheme.colorScheme.surfaceContainerHighest, classicShape)
                            .border(1.dp, MaterialTheme.colorScheme.outline, classicShape)
                            .drawBehind { val h = 2.dp.toPx(); drawRect(LedeBrand.Orange, topLeft = Offset(0f, size.height - h), size = Size(size.width, h)) }
                        else sizeAnim.border(1.dp, MaterialTheme.colorScheme.outlineVariant, classicShape).clip(classicShape))
                            .pickOne(on) { if (pager.settledPage != i || pager.isScrollInProgress) scope.launch { turnTo(i) } }
                            .padding(horizontal = if (on) 12.dp else plainPad, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (on || level < 3) Box(Modifier.size(8.dp).clip(if (classicChips) RoundedCornerShape(1.dp) else CircleShape).background(if (on && classicChips) MaterialTheme.colorScheme.onSurface else if (on) SelectedLook.ring(true) else MaterialTheme.colorScheme.outline))
                        Text(
                            // Lede: short names, so three chips fit on one line
                            designName(d),
                            maxLines = 1,
                            softWrap = false,
                            style = (if (on && classicChips) boldStyle else MaterialTheme.typography.labelLarge.copy(fontWeight = SelectedLook.weight(on))),
                            color = if (classicChips) MaterialTheme.colorScheme.onSurface else SelectedLook.content(on),
                        )
                    }
                }
            }
        }
        } // BoxWithConstraints
        // The words under it describe the style on show: the one previewed, or else the one in use.
        val described = if (showUse) designs[previewed] else if (BriefStyle.paper) null else BriefStyle.design
        Text(
            if (described == null) androidx.compose.ui.res.stringResource(me.ash.reader.R.string.eink_look_desc) else androidx.compose.ui.res.stringResource(described.desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 32.dp, vertical = 6.dp),
            textAlign = TextAlign.Center,
        )
    }
    } // Lede: run
}

/**
 * Lede (owner, 9 Dec): the preview folded into a slim strip, pinned over the Color & style page once
 * you scroll past the big preview. It is the app's bottom bar, drawn from the real bar settings (shape,
 * compact or full, Classic flat, your colours) over a strip of colour and headlines, so the glass and
 * its blur can be judged while you change anything further down. The design's name sits small at the start.
 */
@Composable
fun DesignSlimStrip(modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    val glassOn = me.ash.reader.brief.ui.glass.glassActive()
    val dark = c.surface.luminance() < 0.5f
    val classic = BriefStyle.paper || BriefStyle.design == DesignStyle.Classic
    val compact = BriefLook.compactBar
    val scale = 0.62f
    val barHeight = ((if (compact) me.ash.reader.brief.ui.compactBarHeight() else BriefLook.barHeightDp(true)) * scale).coerceIn(30f, 46f).dp
    val classicFlat = classic && !compact
    // Lede (owner, 13 Dec): E-ink's compact bar as the real one draws it: flat paper in a 1.5 dp ink line, 4 dp corners.
    val paperCompact = BriefStyle.paper && compact
    val barShape = when {
        classicFlat -> RoundedCornerShape(0.dp)
        paperCompact -> RoundedCornerShape(Corner.Card)
        classic -> RoundedCornerShape((BriefLook.classicBarCorner() * scale).dp)
        else -> CircleShape
    }
    val backdrop = com.kyant.backdrop.backdrops.rememberLayerBackdrop()
    val stripShape = RoundedCornerShape(if (classic) 8.dp else 20.dp)
    // Lede (owner, 9 Dec): two rows, so nothing is squeezed on a narrow phone: the style's full name
    // with the palette's swatches, then the slim bottom bar over a band of colour (glass shows here).
    Column(
        modifier.fillMaxWidth().padding(horizontal = 24.dp).clip(stripShape).background(c.surfaceContainerLow),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 14.dp, top = 8.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                if (BriefStyle.paper) androidx.compose.ui.res.stringResource(me.ash.reader.R.string.eink_look) else androidx.compose.ui.res.stringResource(BriefStyle.design.title),
                style = MaterialTheme.typography.labelLarge,
                color = c.onSurface,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.weight(1f),
            )
            val swatches = if (BriefStyle.paper) listOf(c.onSurface, c.outline, c.surface)
                else listOf(c.primary, c.secondary, c.tertiary, c.primaryContainer)
            swatches.forEach {
                Box(Modifier.padding(start = 5.dp).size(14.dp).clip(CircleShape).background(it).border(0.5.dp, c.outlineVariant, CircleShape))
            }
        }
        Box(Modifier.fillMaxWidth().height(54.dp)) {
            // The page behind the bar: colour and headlines, so a frosted or blurred bar has something to show.
            Row(
                Modifier.matchParentSize().then(if (glassOn) Modifier.layerBackdrop(backdrop) else Modifier),
            ) {
                val tones = if (BriefStyle.paper) listOf(c.onSurface, c.surface, c.onSurface, c.surface)
                    else listOf(c.primary, c.tertiary, c.secondary, c.primaryContainer, c.tertiaryContainer)
                tones.forEachIndexed { i, tone ->
                    Column(
                        Modifier.weight(1f).fillMaxHeight().background(tone.copy(alpha = if (glassOn) 0.9f else 0.35f)).padding(horizontal = 6.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        val ink = if (tone.luminance() > 0.5f) Color.Black.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.8f)
                        Box(Modifier.fillMaxWidth(if (i % 2 == 0) 0.9f else 0.7f).height(5.dp).clip(CircleShape).background(ink))
                        Box(Modifier.fillMaxWidth(0.6f).height(5.dp).clip(CircleShape).background(ink.copy(alpha = ink.alpha * 0.6f)))
                    }
                }
            }
            // The bar itself.
            Box(
                Modifier.align(Alignment.Center)
                    .then(
                        when {
                            compact -> Modifier
                            classicFlat -> Modifier.fillMaxWidth()
                            else -> Modifier.fillMaxWidth().padding(horizontal = 12.dp)
                        }
                    )
                    .height(barHeight)
            ) {
                val barContent: @Composable () -> Unit = {
                    Row(
                        modifier = (if (compact) Modifier.fillMaxHeight() else Modifier.fillMaxSize()).padding(horizontal = 12.dp),
                        horizontalArrangement = if (compact) Arrangement.spacedBy(10.dp) else Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (paperCompact) Box(Modifier.width(28.dp).height(14.dp).border(1.5.dp, c.onSurface, RoundedCornerShape(Corner.Inner))) // E-ink's square ink ring
                        else Box(Modifier.width(28.dp).height(14.dp).clip(if (classic) RoundedCornerShape(4.dp) else CircleShape).background(c.primary))
                        repeat(3) { Box(Modifier.size(9.dp).clip(CircleShape).background(c.onSurfaceVariant.copy(alpha = 0.7f))) }
                    }
                }
                if (paperCompact) {
                    Box(Modifier.clip(barShape).background(c.surface).border(1.5.dp, c.onSurface, barShape)) { barContent() }
                } else if (glassOn) {
                    val g = BriefGlass
                    val veil = (if (dark) Color.Black else Color.White).copy(alpha = (g.frostPct() / 100f * 1.6f).coerceIn(0f, 0.9f))
                    Box(
                        (if (compact) Modifier else Modifier.fillMaxSize())
                            .then(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) Modifier.glass(backdrop, barShape) else Modifier.clip(barShape).background(veil).background(c.primaryContainer.copy(alpha = (g.tintPct() / 100f).coerceIn(0f, 0.9f))))
                    ) { barContent() }
                } else {
                    Box((if (compact) Modifier else Modifier.fillMaxSize()).clip(barShape).background(c.secondaryContainer)) { barContent() }
                }
            }
        }
    }
}

