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

    /** Draws [view] into a picture the size of the glass source, as it looks now. Quietly gives up if it cannot. */
    fun capture(view: android.view.View) {
        runCatching {
            if (width <= 0 || height <= 0 || view.width <= 0 || view.height <= 0) return
            val loc = IntArray(2)
            view.getLocationInWindow(loc)
            // Half size: it is blurred anyway, and drawing the web view in software is the slow part.
            val bitmap = android.graphics.Bitmap.createBitmap(width / 2, height / 2, android.graphics.Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(bitmap)
            canvas.scale(0.5f, 0.5f)
            canvas.translate(loc[0] - left, loc[1] - top)
            view.draw(canvas)
            image = bitmap.asImageBitmap()
        }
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
        if (still) GlassStill.image?.let { drawImage(it, dstSize = androidx.compose.ui.unit.IntSize(size.width.toInt(), size.height.toInt())) }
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
    val outline = BriefGlass.outlineOn()
    return this.drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        highlight = { if (outline) Highlight.Default else null },
        effects = {
            vibrancy()
            colorControls(brightness = 0.05f, contrast = 1f, saturation = saturation)
            if (blurDp > 0f) blur(blurDp.dp.toPx())
            if (lens) lens(size.minDimension / 4f, size.minDimension / 2f, false)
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
        Box(modifier = Modifier.glass(backdrop, shape)) {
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
