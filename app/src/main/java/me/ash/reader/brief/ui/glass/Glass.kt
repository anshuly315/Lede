package me.ash.reader.brief.ui.glass

import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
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
    var backdrop by mutableStateOf<LayerBackdrop?>(null)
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
    fun capture(view: android.view.View) {
        if (busy || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        runCatching {
            if (width <= 0 || barBottom <= barTop) return
            val window = view.context.findActivity()?.window ?: return
            val barH = barBottom - barTop
            val pad = barH * 0.5f
            val stripH = barH + pad * 2
            val stripTop = (barTop - stripH).coerceAtLeast(top)
            val rect = android.graphics.Rect(left.toInt(), stripTop.toInt(), (left + width).toInt(), (stripTop + stripH).toInt())
            if (rect.height() <= 0 || rect.width() <= 0) return
            val bitmap = android.graphics.Bitmap.createBitmap((rect.width() / 2).coerceAtLeast(1), (rect.height() / 2).coerceAtLeast(1), android.graphics.Bitmap.Config.ARGB_8888)
            busy = true
            android.view.PixelCopy.request(window, rect, bitmap, { result ->
                busy = false
                if (result == android.view.PixelCopy.SUCCESS) {
                    drawTop = barTop - pad - top
                    drawHeight = stripH
                    image = bitmap.asImageBitmap()
                }
            }, android.os.Handler(android.os.Looper.getMainLooper()))
        }.onFailure { busy = false }
    }

    private fun android.content.Context.findActivity(): android.app.Activity? {
        var c: android.content.Context? = this
        while (c is android.content.ContextWrapper) {
            if (c is android.app.Activity) return c
            c = c.baseContext
        }
        return null
    }
}

/** Whether the glass look is on: the setting, and a phone that can draw it (Android 13+). */
@Composable
fun glassActive(): Boolean {
    BriefStyle.init(LocalContext.current)
    return BriefStyle.glass && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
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
                dstOffset = androidx.compose.ui.unit.IntOffset(0, GlassStill.drawTop.toInt()),
                dstSize = androidx.compose.ui.unit.IntSize(size.width.toInt(), GlassStill.drawHeight.toInt()),
            )
        }
    }
    DisposableEffect(backdrop) {
        GlassHost.backdrop = backdrop
        onDispose { if (GlassHost.backdrop === backdrop) GlassHost.backdrop = null }
    }
    return this.layerBackdrop(backdrop)
}

/** The glass effect for any shape, drawn over [backdrop], from the glass settings ([BriefGlass]). */
@Composable
fun Modifier.glass(backdrop: LayerBackdrop, shape: Shape): Modifier {
    BriefGlass.init(LocalContext.current)
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val scrim = if (isDark) Color.Black else Color.White
    val tint = MaterialTheme.colorScheme.primaryContainer
    val blurDp = BriefGlass.blurDp()
    val frost = BriefGlass.frostPct() / 100f
    val tintAmount = BriefGlass.tintPct() / 100f
    val saturation = BriefGlass.saturationPct() / 100f
    val lens = BriefGlass.refractionOn()
    // Lede: a square bar (Classic) gets no lens; it bends the page at the bar's ends into streaks.
    val squareShape = shape is androidx.compose.foundation.shape.RoundedCornerShape && shape == androidx.compose.foundation.shape.RoundedCornerShape(0.dp)
    val outline = BriefGlass.outlineOn()
    return this.drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        highlight = { if (outline) Highlight.Default else null },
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
        },
    )
}

/** Glass when the switch is on and a source is on screen; otherwise the normal Material surface. */
@Composable
fun GlassOrSurface(
    shape: Shape,
    color: Color,
    contentColor: Color,
    tonalElevation: Dp = 0.dp,
    shadowElevation: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    val backdrop = GlassHost.backdrop
    if (glassActive() && backdrop != null) {
        Box(modifier = Modifier
            .onGloballyPositioned { // Lede: where the bar is, for the article's copied strip
                val y = it.positionInWindow().y
                GlassStill.barTop = y; GlassStill.barBottom = y + it.size.height
            }
            .glass(backdrop, shape)) {
            CompositionLocalProvider(LocalContentColor provides contentColor, content = content)
        }
    } else {
        Surface(
            shape = shape,
            color = color,
            contentColor = contentColor,
            tonalElevation = tonalElevation,
            shadowElevation = shadowElevation,
            content = content,
        )
    }
}

/** The icon colour for the reading bar: readable on glass, or the normal pill colour. */
@Composable
fun barContentColor(): Color =
    if (glassActive() && GlassHost.backdrop != null) MaterialTheme.colorScheme.onSurface
    else MaterialTheme.colorScheme.onPrimaryContainer
