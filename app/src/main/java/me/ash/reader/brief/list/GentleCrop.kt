package me.ash.reader.brief.list

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.ScaleFactor

/**
 * Lede (owner, 21 Dec): card pictures fill their frame, but a picture that would lose much of itself to the crop (a
 * wide headline graphic in a near-square tablet card showed only a few letters) is cut by at most about a quarter
 * and otherwise shown nearly whole, centred, with the card's own colour at its edges.
 */
object GentleCrop : ContentScale {
    private const val MOST = 1.33f

    override fun computeScaleFactor(srcSize: Size, dstSize: Size): ScaleFactor {
        if (srcSize.width <= 0f || srcSize.height <= 0f) return ScaleFactor(1f, 1f)
        val fill = maxOf(dstSize.width / srcSize.width, dstSize.height / srcSize.height)
        val fit = minOf(dstSize.width / srcSize.width, dstSize.height / srcSize.height)
        val s = if (fill / fit <= MOST) fill else fit * MOST
        return ScaleFactor(s, s)
    }
}
