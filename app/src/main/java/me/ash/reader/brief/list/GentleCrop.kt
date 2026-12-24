package me.ash.reader.brief.list

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.ScaleFactor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.draw.blur
import androidx.compose.ui.unit.dp
import me.ash.reader.ui.component.base.RYAsyncImage

/**
 * Lede (owner, 21 Dec): card pictures fill their frame, but a picture that would lose much of itself to the crop (a
 * wide headline graphic in a near-square tablet card showed only a few letters) is cut by at most about a quarter
 * and otherwise shown nearly whole, centred, with the card's own colour at its edges.
 */
object GentleCrop : ContentScale {
    private const val MOST = 1.1f // Lede (round 8 review, 21 Dec): was 1.33; headline pictures still lost letters at both edges

    override fun computeScaleFactor(srcSize: Size, dstSize: Size): ScaleFactor {
        if (srcSize.width <= 0f || srcSize.height <= 0f) return ScaleFactor(1f, 1f)
        val fill = maxOf(dstSize.width / srcSize.width, dstSize.height / srcSize.height)
        val fit = minOf(dstSize.width / srcSize.width, dstSize.height / srcSize.height)
        val s = if (fill / fit <= MOST) fill else fit * MOST
        return ScaleFactor(s, s)
    }
}

/**
 * Lede (round 8 review, 21 Dec): drawn behind a [GentleCrop] picture in a frame of fixed shape. Where the picture
 * stops short of the frame, the gap shows the same picture filled and blurred instead of a grey band. (Android 11
 * and older can't blur: the filled picture shows there, which still reads as part of it.)
 */
@Composable
fun GentleBackdrop(data: Any?, modifier: Modifier = Modifier) {
    RYAsyncImage(
        modifier = modifier.fillMaxSize().blur(24.dp),
        data = data,
        contentScale = ContentScale.Crop,
    )
}
