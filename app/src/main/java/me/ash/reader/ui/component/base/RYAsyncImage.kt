package me.ash.reader.ui.component.base

import androidx.annotation.DrawableRes
import me.ash.reader.brief.reading.extractReferer // Brief You
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState // Brief You: Coil 3
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.DefaultAlpha
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil3.compose.rememberAsyncImagePainter // Brief You: Coil 3
import me.ash.reader.brief.ui.addHeader // Brief You: Coil 3
import coil3.request.crossfade // Brief You: Coil 3
import coil3.request.ImageRequest // Brief You: Coil 3
import coil3.request.placeholder // Brief You: Coil 3
import coil3.request.error // Brief You: Coil 3
import coil3.size.Precision // Brief You: Coil 3
import coil3.size.Scale // Brief You: Coil 3
import coil3.size.Size // Brief You: Coil 3
import me.ash.reader.ui.ext.extractDomain

val SIZE_1000 = Size(1000, 1000)

/** Lede: no colour, for the E-ink design. */
val EinkGrey = androidx.compose.ui.graphics.ColorFilter.colorMatrix(androidx.compose.ui.graphics.ColorMatrix().apply { setToSaturation(0f) })

/**
 * Lede: what sits behind a picture (seen while it loads, or when it has none), in the current look:
 * a tonal block in Classic and Expressive, a frosted see-through block with a light rim with glass,
 * and plain paper with an ink hairline in E-ink.
 */
@Composable
private fun imageBackdrop(empty: Boolean): Modifier {
    val scheme = MaterialTheme.colorScheme
    val style = me.ash.reader.brief.ui.style.BriefStyle
    return when {
        style.paper -> if (empty) Modifier.border(0.8.dp, scheme.onSurface.copy(alpha = 0.35f)) else Modifier
        me.ash.reader.brief.ui.glass.glassActive() ->
            if (empty) Modifier.background(androidx.compose.ui.graphics.Color.White.copy(alpha = if (scheme.surface.luminance() < 0.5f) 0.08f else 0.4f))
            else Modifier
        style.design == me.ash.reader.brief.ui.style.DesignStyle.Classic -> Modifier.background(scheme.surfaceContainer)
        else -> Modifier.background(scheme.surfaceContainerHigh)
    }
}

@Composable
fun RYAsyncImage(
    modifier: Modifier = Modifier,
    data: Any? = null,
    size: Size = Size.ORIGINAL,
    scale: Scale = Scale.FIT,
    precision: Precision = Precision.INEXACT, // Brief You: Coil 3 has no AUTOMATIC
    contentScale: ContentScale = ContentScale.Fit,
    contentDescription: String? = null,
    @DrawableRes placeholder: Int? = null,
    @DrawableRes error: Int? = null,
    /** Lede (round 8): false for a picture with its own blurred copy behind it (the frame colour hid that copy). */
    backdrop: Boolean = true,
) {
    val context = LocalContext.current // Brief You
    // Brief You: the request is made once per picture, not again on every recomposition of a row.
    // Lede: E-ink pictures appear at once (a fade on an e-ink screen only leaves ghosts).
    val fade = !me.ash.reader.brief.ui.style.BriefStyle.paper
    val request =
        androidx.compose.runtime.remember(context, data, placeholder, error, scale, precision, size, fade) { // Brief You
                ImageRequest.Builder(context) // Brief You
                    .apply {
                        // Brief You: a real address, not the bare host (Read You #1347)
                        data.toString().extractReferer()?.let { addHeader("Referer", it) }
                    }
                    .data(data = data)
                    .apply {
                        if (placeholder != null) placeholder(placeholder)
                        if (error != null) error(error)
                        crossfade(fade)
                        scale(scale)
                        precision(precision)
                        size(size)
                    }
                    .build()
        } // Brief You
    val painter = rememberAsyncImagePainter(model = request) // Brief You
    Image(
        painter = painter,
        contentDescription = contentDescription,
        contentScale = contentScale,
        // Lede: E-ink shows pictures in shades of grey, like a printed page.
        colorFilter = if (me.ash.reader.brief.ui.style.BriefStyle.paper && me.ash.reader.brief.ui.style.BriefStyle.paperGreyPictures) EinkGrey else null,
        modifier = modifier.then(if (backdrop) imageBackdrop(painter.state.collectAsState().value !is coil3.compose.AsyncImagePainter.State.Success) else Modifier), // Brief You: Coil 3
    )

    //    coil3.compose.AsyncImage( // Brief You: Coil 3
    //        modifier = modifier,
    //        model = ImageRequest
    //            .Builder(LocalContext.current)
    //            .data(data)
    //            .crossfade(true)
    //            .scale(scale)
    //            .precision(precision)
    //            .size(size)
    //            .build(),
    //        contentDescription = contentDescription,
    //        contentScale = contentScale,
    //        imageLoader = LocalImageLoader.current,
    //        placeholder = placeholder?.run {
    //            forwardingPainter(
    //                painter = painterResource(this),
    //                colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSurfaceVariant),
    //                alpha = 0.1f,
    //            )
    //        },
    //        error = error?.run {
    //            forwardingPainter(
    //                painter = painterResource(this),
    //                colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSurfaceVariant),
    //                alpha = 0.1f,
    //            )
    //        },
    //    )
}

// From: https://gist.github.com/colinrtwhite/c2966e0b8584b4cdf0a5b05786b20ae1

/**
 * Create and return a new [Painter] that wraps [painter] with its [alpha], [colorFilter], or
 * [onDraw] overwritten.
 */
fun forwardingPainter(
    painter: Painter,
    alpha: Float = DefaultAlpha,
    colorFilter: ColorFilter? = null,
    onDraw: DrawScope.(ForwardingDrawInfo) -> Unit = DefaultOnDraw,
): Painter = ForwardingPainter(painter, alpha, colorFilter, onDraw)

@Immutable
data class ForwardingDrawInfo(
    val painter: Painter,
    val alpha: Float,
    val colorFilter: ColorFilter?,
)

@Immutable
private class ForwardingPainter(
    private val painter: Painter,
    private var alpha: Float,
    private var colorFilter: ColorFilter?,
    private val onDraw: DrawScope.(ForwardingDrawInfo) -> Unit,
) : Painter() {

    private var info = newInfo()

    override val intrinsicSize
        get() = painter.intrinsicSize

    override fun applyAlpha(alpha: Float): Boolean {
        if (alpha == DefaultAlpha) {
            this.alpha = alpha
            this.info = newInfo()
        }
        return true
    }

    override fun applyColorFilter(colorFilter: ColorFilter?): Boolean {
        if (colorFilter == null) {
            this.colorFilter = colorFilter
            this.info = newInfo()
        }
        return true
    }

    override fun DrawScope.onDraw() = onDraw(info)

    private fun newInfo() = ForwardingDrawInfo(painter, alpha, colorFilter)
}

private val DefaultOnDraw: DrawScope.(ForwardingDrawInfo) -> Unit = { info ->
    with(info.painter) {
        draw(
            androidx.compose.ui.geometry.Size(size.width, size.height),
            info.alpha,
            info.colorFilter,
        )
    }
}
