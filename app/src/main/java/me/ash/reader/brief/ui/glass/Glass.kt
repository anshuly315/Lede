package me.ash.reader.brief.ui.glass

import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material.icons.automirrored.outlined.Subject
import androidx.compose.material.icons.outlined.FiberManualRecord
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.background
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import me.ash.reader.brief.ui.style.BriefStyle
import android.app.Activity
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.View
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import java.util.Random
import me.ash.reader.brief.ui.LedeDuration
import me.ash.reader.brief.ui.style.DesignStyle
import me.ash.reader.brief.ui.style.LedeMotion

/*
 * Brief You: the liquid-glass surface, the on/off switch version.
 *
 * Ported from SimpMusic (https://github.com/maxrave-dev/SimpMusic, GPL-3.0), whose
 * LiquidGlass.kt / LiquidGlassContainer.kt draw the same effect with Kyant's `backdrop` library.
 * The effect settings below are SimpMusic's. This is the static version: no press animation yet.
 *
 * How it works: one part of a page is the SOURCE ([glassSource], e.g. the article), and glass
 * surfaces drawn next to it (never inside it) refract what is behind them. With the switch off, or
 * when there is no source on screen, [GlassOrSurface] draws the ordinary Material surface instead.
 */

/** The backdrop of the glass source currently on screen (one reading page at a time). */
object GlassHost {
    /**
     * Lede: every glass source currently composed, oldest first. A page that was already on screen keeps its
     * source while another page opens over it, and the page on top used to overwrite one shared slot and then
     * clear it when it closed, so glass went flat until the page below was rebuilt (switching Unread/All/Starred
     * or coming back from an article). Now the newest source still alive wins, and closing one hands the slot
     * back to the one beneath it.
     */
    private val sources = mutableStateListOf<LayerBackdrop>()
    val backdrop: LayerBackdrop? get() = sources.lastOrNull()
    fun add(b: LayerBackdrop) { sources.remove(b); sources.add(b) }
    fun remove(b: LayerBackdrop) { sources.remove(b) }
}

/**
 * Lede: a still picture of the article for the reading page's glass bar. The article is a web view, which
 * blanked when it was copied into the glass layer while scrolling. Instead the web view is drawn once into a
 * bitmap when scrolling has stopped, and the bar frosts that picture; while the page moves, the bar keeps the
 * last still (so it never goes blank, but it can lag behind a moving page).
 */
object GlassStill {
    var image by mutableStateOf<ImageBitmap?>(null)
    /** Where the glass source sits in the window, and how big it is (px). */
    var left = 0f
    var top = 0f
    var width = 0
    var height = 0
    /** Where the glass bar sits in the window (px), from [GlassOrSurface]. */
    var barTop = 0f
    var barBottom = 0f
    /** Where the copied strip is drawn inside the source (px): from [drawTop], [drawHeight] tall. */
    var drawTop by mutableStateOf(0f)
    var drawHeight by mutableStateOf(0f)
    private var busy = false

    /**
     * Lede: copies a strip of the screen just above the bar (Android's PixelCopy), and the bar frosts
     * that. It reads pixels already on screen, so the web view is never drawn a second time (drawing it
     * again was what made the article blink). The strip is taken from above the bar, not from under it,
     * so the bar never copies itself; blurred, the text just above looks the same as the text under it.
     */
    fun capture(view: View) {
        if (busy || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        runCatching {
            if (width <= 0 || barBottom <= barTop) return
            val window = view.context.findActivity()?.window ?: return
            val barH = barBottom - barTop
            val pad = barH * 0.5f
            val stripH = barH + pad * 2
            val stripTop = (barTop - stripH).coerceAtLeast(top)
            val rect = Rect(left.toInt(), stripTop.toInt(), (left + width).toInt(), (stripTop + stripH).toInt())
            if (rect.height() <= 0 || rect.width() <= 0) return
            val bitmap = Bitmap.createBitmap((rect.width() / 2).coerceAtLeast(1), (rect.height() / 2).coerceAtLeast(1), Bitmap.Config.ARGB_8888)
            busy = true
            PixelCopy.request(window, rect, bitmap, { result ->
                busy = false
                if (result == PixelCopy.SUCCESS) {
                    drawTop = barTop - pad - top
                    drawHeight = stripH
                    image = bitmap.asImageBitmap()
                }
            }, Handler(Looper.getMainLooper()))
        }.onFailure { busy = false }
    }

    private fun android.content.Context.findActivity(): Activity? {
        var c: android.content.Context? = this
        while (c is ContextWrapper) {
            if (c is Activity) return c
            c = c.baseContext
        }
        return null
    }
}

/**
 * Lede (owner, 14 Dec): whether the page in front has been scrolled, so its glass bar can frost a little more
 * while content runs under it and clear again at the top. Each list reports itself ([GlassScrollReport]); the
 * newest one still on screen counts, like [GlassHost].
 */
object GlassScroll {
    class Mark { var scrolled by mutableStateOf(false) }
    private val marks = mutableStateListOf<Mark>()
    val scrolled: Boolean get() = marks.lastOrNull()?.scrolled == true
    fun add(m: Mark) { marks.remove(m); marks.add(m) }
    fun remove(m: Mark) { marks.remove(m) }
}

/** Reports this list's scroll to [GlassScroll] while it is on screen. */
@Composable
fun GlassScrollReport(state: LazyListState) {
    if (!glassActive()) return
    val mark = androidx.compose.runtime.remember { GlassScroll.Mark() }
    DisposableEffect(mark) {
        GlassScroll.add(mark)
        onDispose { GlassScroll.remove(mark) }
    }
    androidx.compose.runtime.LaunchedEffect(state) {
        androidx.compose.runtime.snapshotFlow { state.firstVisibleItemIndex > 0 || state.firstVisibleItemScrollOffset > 48 }
            .collect { mark.scrolled = it }
    }
}

/** Whether the glass look is on: the setting, and a phone that can draw it (Android 13+). */
@Composable
fun glassActive(): Boolean {
    BriefStyle.init(LocalContext.current)
    // Lede: the e-ink look has no glass.
    return BriefStyle.glass && !BriefStyle.paper && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
}

/** Marks this part of the page as what glass surfaces next to it refract. */
@Composable
fun rememberGlassSource(reading: Boolean = false): Modifier {
    BriefGlass.init(LocalContext.current)
    // The article page only gets glass if its switch is on (it can flicker there).
    // Brief You: the article is a web view, and drawing a web view a second time into the glass layer
    // (while it scrolls) is what made it blink blank. The article's glass therefore sits over the plain
    // page colour and the web view is drawn once, as normal.
    // Lede: on the reading page the bar frosts a still picture of the article (GlassStill), not the live web view.
    return if (reading && !BriefGlass.readingGlass) Modifier
    else if (reading) Modifier
        .onGloballyPositioned {
            val pos = it.positionInWindow()
            GlassStill.left = pos.x; GlassStill.top = pos.y
            GlassStill.width = it.size.width; GlassStill.height = it.size.height
        }
        .glassSource(recordContent = false, still = true)
    else Modifier.glassSource(recordContent = true)
}

@Composable
fun Modifier.glassSource(recordContent: Boolean = true, still: Boolean = false): Modifier {
    if (!glassActive()) return this
    val background = MaterialTheme.colorScheme.surface
    val backdrop = rememberLayerBackdrop {
        drawRect(background)
        if (recordContent) drawContent()
        if (still) GlassStill.image?.let {
            drawImage(
                it,
                dstOffset = IntOffset(0, GlassStill.drawTop.toInt()),
                dstSize = IntSize(size.width.toInt(), GlassStill.drawHeight.toInt()),
            )
        }
    }
    DisposableEffect(backdrop) {
        GlassHost.add(backdrop)
        onDispose { GlassHost.remove(backdrop) }
    }
    return this.layerBackdrop(backdrop)
}

/** Lede: a small square of frosted noise, made once and tiled under the glass's grain (My Reader's frosted grain). */
private val grainImage: ImageBitmap by lazy {
    val n = 96
    val bmp = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
    val rnd = Random(7)
    for (y in 0 until n) for (x in 0 until n) {
        val v = rnd.nextInt(256)
        val a = 60 + rnd.nextInt(196)
        bmp.setPixel(x, y, android.graphics.Color.argb(a, v, v, v))
    }
    bmp.asImageBitmap()
}

/**
 * The glass effect for any shape, drawn over [backdrop], from the glass settings ([BriefGlass]): blur,
 * frost, tint, colour strength and refraction (Lede/SimpMusic), plus grain, shine and rim (My Reader).
 * [overText]: the glass sits over the article's text, so "Stay readable" may make it more solid.
 */
@Composable
fun Modifier.glass(backdrop: LayerBackdrop, shape: Shape, overText: Boolean = false, look: BriefGlass.Look? = null, scrolled: Float = 0f): Modifier {
    // Lede: [look] draws that look's values instead of the saved ones (the look picker's previews).
    BriefGlass.init(LocalContext.current)
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val scrim = if (isDark) Color.Black else Color.White
    val tint = MaterialTheme.colorScheme.primaryContainer
    val lookWash = me.ash.reader.brief.ui.currentColourLook()?.glassWash // Lede: each colour look tints the frost its own way
    val readable = overText && BriefGlass.readable
    val baseBlur = look?.blur ?: BriefGlass.blurDp()
    // Lede (owner, 14 Dec): [scrolled] 0..1 = content is running under this bar: a little more blur and frost.
    val blurDp = (if (readable) maxOf(baseBlur, 10f) else baseBlur) * (1f + 0.3f * scrolled)
    // Lede (owner, 14 Dec): the glass a little lighter and more colourful everywhere: a touch less frost and a touch
    // more of the page's colour than the look's own numbers (never below what "Stay readable" needs over text).
    val frost = ((look?.frost ?: BriefGlass.frostPct()) / 100f * 0.88f).let { if (readable) maxOf(it, if (isDark) 0.45f else 0.35f) else it } + 0.1f * scrolled
    val tintAmount = (look?.tint ?: BriefGlass.tintPct()) / 100f
    val saturation = (look?.saturation ?: BriefGlass.saturationPct()) / 100f + 0.1f
    val grain = (look?.grain ?: BriefGlass.grainPct()) / 100f
    val shine = (look?.shine ?: BriefGlass.shinePct()) / 100f
    val rim = (look?.rim ?: BriefGlass.rimPct()) / 100f
    val lens = look?.refraction ?: BriefGlass.refractionOn()
    // A square bar (Classic) gets no lens; it bends the page at the bar's ends into streaks.
    val squareShape = shape is RoundedCornerShape && shape == RoundedCornerShape(0.dp)
    val grainBrush = androidx.compose.runtime.remember {
        ShaderBrush(
            ImageShader(grainImage, TileMode.Repeated, TileMode.Repeated)
        )
    }
    return this.drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        highlight = { if (rim > 0.01f) Highlight(width = 1.dp, alpha = rim.coerceIn(0f, 1f)) else null },
        effects = {
            vibrancy()
            colorControls(brightness = 0.05f, contrast = 1f, saturation = saturation)
            if (blurDp > 0f) blur(blurDp.dp.toPx())
            if (lens && !squareShape) lens(size.minDimension / 4f, size.minDimension / 2f, false)
        },
        onDrawBackdrop = { drawBackdrop -> drawBackdrop() },
        onDrawSurface = {
            drawRect(scrim.copy(alpha = frost.coerceIn(0f, 1f)))
            if (tintAmount > 0f) drawRect(tint.copy(alpha = tintAmount.coerceIn(0f, 1f)))
            if (lookWash != null) drawRect(lookWash)
            if (grain > 0f) drawRect(grainBrush, alpha = grain.coerceIn(0f, 1f))
            if (shine > 0f) drawRect(
                Brush.verticalGradient(
                    0f to Color.White.copy(alpha = shine.coerceIn(0f, 1f)),
                    0.45f to Color.White.copy(alpha = (shine * 0.25f).coerceIn(0f, 1f)),
                    1f to Color.Transparent,
                )
            )
            // Lede (owner, 14 Dec): a thin line of light along the top edge of every piece of glass (bars, sheets,
            // cards), fading out before the corners so it suits any shape.
            val edge = if (isDark) 0.12f else 0.5f
            drawRect(
                Brush.horizontalGradient(
                    0f to Color.Transparent, 0.12f to Color.White.copy(alpha = edge), 0.88f to Color.White.copy(alpha = edge), 1f to Color.Transparent,
                ),
                size = Size(size.width, 1.dp.toPx()),
            )
        },
    )
}

/**
 * Lede: a sample of the glass over colourful stripes, at the top of the Glass page (My Reader's
 * preview): the bars over a plain page can look alike in every look, so this makes the choice visible.
 * Its little tab bar runs the sliding pill on its own.
 */
@Composable
fun GlassPreview(modifier: Modifier = Modifier) {
    if (!glassActive()) return
    val backdrop = rememberLayerBackdrop()
    val colours = listOf(Color(0xFFE76F51), Color(0xFFF4A261), Color(0xFF2A9D8F), Color(0xFF264653), Color(0xFF8E7DBE))
    val pill = rememberTabPillState()
    var selected by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(0) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        if (LedeMotion.factor <= 0f) return@LaunchedEffect // Lede (polish 11): no demo loop with Motion off
        while (true) { kotlinx.coroutines.delay(1600); selected = (selected + 1) % 3 }
    }
    val round = BriefStyle.design != DesignStyle.Classic
    val barShape = RoundedCornerShape(if (round) 32.dp else 16.dp)
    Box(modifier.height(132.dp).clip(RoundedCornerShape(24.dp))) {
        Row(Modifier.matchParentSize().layerBackdrop(backdrop)) {
            colours.forEach { c ->
                Box(Modifier.weight(1f).fillMaxHeight().background(c), contentAlignment = Alignment.Center) {
                    Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_aa), color = Color.White, style = MaterialTheme.typography.titleLarge)
                }
            }
        }
        Box(
            Modifier.align(Alignment.Center).padding(horizontal = 28.dp).fillMaxWidth().height(64.dp)
                .glass(backdrop, barShape),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.fillMaxSize().tabPillOrigin(pill)) {
                if (BriefGlass.slidingTabs) SlidingTabPill(pill, selected, backdrop, if (round) RoundedCornerShape(50) else RoundedCornerShape(10.dp), MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                Row(
                    Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    listOf(
                        Icons.Outlined.StarOutline,
                        Icons.Outlined.FiberManualRecord,
                        Icons.AutoMirrored.Outlined.Subject,
                    ).forEachIndexed { i, icon ->
                        Box(
                            Modifier.tabPillSlot(pill, i)
                                .clip(RoundedCornerShape(50))
                                .then(if (!BriefGlass.slidingTabs && selected == i) Modifier.background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)) else Modifier)
                                .padding(horizontal = 20.dp, vertical = 8.dp),
                        ) { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface) }
                    }
                }
            }
        }
    }
}

/** Glass when the switch is on and a source is on screen; otherwise the normal Material surface. */
@Composable
fun GlassOrSurface(
    shape: Shape,
    color: Color,
    contentColor: Color,
    tonalElevation: Dp = 0.dp,
    shadowElevation: Dp = 0.dp,
    /** Lede: this surface's own "Where the glass shows" switch. */
    enabled: Boolean = true,
    /** Lede: the glass sits over the article's text ("Stay readable" applies). */
    overText: Boolean = false,
    /** Lede (owner, 14 Dec): a bar that frosts a little more once the page in front is scrolled ([GlassScroll]). */
    followScroll: Boolean = false,
    /**
     * Lede (owner, 24 Dec: "in the dark mode/amoled mode the bottom bar is not visible, just the buttons"): without
     * glass a floating bar is a plain surface, and on a dark page its shadow does not show, so nothing marked where
     * the bar ended. A bar that floats asks for a hairline round it at night.
     */
    edgeInDark: Boolean = false,
    content: @Composable () -> Unit,
) {
    val backdrop = GlassHost.backdrop
    val scrolled by androidx.compose.animation.core.animateFloatAsState(
        if (followScroll && GlassScroll.scrolled) 1f else 0f,
        androidx.compose.animation.core.tween(LedeDuration.Standard),
        label = "glassScrolled",
    )
    if (enabled && glassActive() && backdrop != null) {
        Box(modifier = Modifier
            .onGloballyPositioned { // Lede: where the bar is, for the article's copied strip
                val y = it.positionInWindow().y
                GlassStill.barTop = y; GlassStill.barBottom = y + it.size.height
            }
            .glass(backdrop, shape, overText, scrolled = scrolled)) {
            CompositionLocalProvider(LocalContentColor provides contentColor, content = content)
        }
    } else {
        val paper = BriefStyle.paper
        Surface(
            shape = shape,
            color = color,
            contentColor = contentColor,
            // Lede: E-ink bars are flat paper with a hairline edge, no shadow or tint.
            tonalElevation = if (paper) 0.dp else tonalElevation,
            shadowElevation = if (paper) 0.dp else shadowElevation,
            border = if (paper) BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f))
                else if (edgeInDark && MaterialTheme.colorScheme.surface.luminance() < 0.5f) BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f))
                else null,
            content = content,
        )
    }
}

/** The icon colour for the reading bar: readable on glass, or the normal pill colour. */
@Composable
fun barContentColor(): Color =
    if (glassActive() && GlassHost.backdrop != null) MaterialTheme.colorScheme.onSurface
    else MaterialTheme.colorScheme.onPrimaryContainer
