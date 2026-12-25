package me.ash.reader.brief.documents

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

/**
 * Where the reader is in a document: how large its pages are drawn and how far to the side they are moved. How far down
 * they are is the list's own ([list]), so a document of three hundred pages scrolls like any other list in Lede.
 */
@Stable
class PagesState(val list: LazyListState) {
    var zoom by mutableFloatStateOf(1f)
        private set

    /** How far the pages are moved to the left, in pixels. */
    var side by mutableFloatStateOf(0f)
        private set

    /** The part of the screen the pages have. */
    internal var room by mutableStateOf(IntSize.Zero)
        private set

    /** The space beside a page (it grows with the zoom) and above it (it doesn't), in pixels. */
    internal var margin = 0f
        private set
    internal var gap = 0f
        private set

    /** What stands in the list before the first page. */
    private var before by mutableIntStateOf(0)
    private var shapes by mutableStateOf<List<Float>>(emptyList())

    /** [wide]: how wide a page may be at its own size, on a large screen. */
    internal fun fit(room: IntSize, gap: Float, wide: Float, shapes: List<Float>, before: Int) {
        this.gap = gap
        margin = maxOf(gap, (room.width - wide) / 2)
        if (this.before != before) this.before = before
        if (this.shapes !== shapes) this.shapes = shapes
        if (this.room == room) return
        this.room = room
        side = sideWithin(side) // the screen was turned
    }

    internal fun pageWidth(at: Float = zoom): Float = (room.width - 2 * margin).coerceAtLeast(1f) * at

    internal fun pageHeight(page: Int, at: Float = zoom): Float = pageWidth(at) / (shapes.getOrNull(page) ?: 0.7f)

    private fun sideWithin(x: Float) = x.coerceIn(0f, (room.width * (zoom - 1f)).coerceAtLeast(0f))

    /** The page being read, from 0: the one a third of the way down the screen, or the last one at the document's end. */
    val page: Int
        get() {
            val info = list.layoutInfo
            val atEnd = !list.canScrollForward && list.canScrollBackward
            val line = if (atEnd) info.viewportEndOffset else info.viewportStartOffset + (info.viewportEndOffset - info.viewportStartOffset) / 3
            val item = info.visibleItemsInfo.lastOrNull { it.offset <= line } ?: return 0
            return (item.index - before).coerceIn(0, (shapes.size - 1).coerceAtLeast(0))
        }

    /** A spot of a page: what stays under the fingers while the pages grow. [down]: 0 to 1 of a page's height, or pixels of what isn't a page. */
    internal class Spot(val item: Int, val page: Int, val down: Float, val across: Float)

    internal fun spotAt(at: Offset): Spot? {
        val info = list.layoutInfo
        val y = at.y + info.viewportStartOffset
        val item = info.visibleItemsInfo.firstOrNull { y < it.offset + it.size } ?: info.visibleItemsInfo.lastOrNull() ?: return null
        val page = item.index - before
        val down = y - item.offset
        val across = (side + at.x) / (room.width * zoom).coerceAtLeast(1f)
        return if (page in shapes.indices) Spot(item.index, page, (down - gap) / pageHeight(page), across) else Spot(item.index, -1, down, across)
    }

    /** The pages at [to] times their size, with [spot] at the point [at] of the screen. */
    internal fun place(spot: Spot, at: Offset, to: Float) {
        zoom = to.coerceIn(1f, MOST)
        side = sideWithin(spot.across * room.width * zoom - at.x)
        val down = if (spot.page in shapes.indices) gap + spot.down * pageHeight(spot.page) else spot.down
        list.requestScrollToItem(spot.item, (down - at.y - list.layoutInfo.viewportStartOffset).roundToInt())
    }

    /** Moved by a finger, any way at once (a list alone goes only up and down). */
    internal fun pan(by: Offset) {
        side = sideWithin(side - by.x)
        list.dispatchRawDelta(-by.y)
    }

    internal suspend fun zoomTo(to: Float, at: Offset, still: Boolean) {
        val spot = spotAt(at) ?: return
        if (still) place(spot, at, to) else animate(zoom, to, animationSpec = tween(240)) { z, _ -> place(spot, at, z) }
    }

    /** Brings [place] of [page] (its sides from 0 to 1) into the upper part of the screen. */
    internal suspend fun show(page: Int, place: Rect? = null) {
        if (page !in shapes.indices) return
        val down = if (place == null) 0f else gap + place.top * pageHeight(page) - room.height * 0.35f
        list.scrollToItem(page + before, down.roundToInt())
        if (place != null) side = sideWithin((margin + place.center.x * pageWidth(1f)) * zoom - room.width / 2f)
    }

    /**
     * The part of [page] on the screen (its sides from 0 to 1) and its size there, when the page's whole picture
     * ([pictureWidth] wide) is too coarse for this zoom; else null.
     */
    internal fun partToSharpen(page: Int, pictureWidth: Int): Pair<Rect, IntSize>? {
        val wide = pageWidth()
        if (page !in shapes.indices || wide <= pictureWidth * 1.05f) return null
        val info = list.layoutInfo
        val item = info.visibleItemsInfo.firstOrNull { it.index == page + before } ?: return null
        val high = pageHeight(page)
        val left = margin * zoom - side
        val top = item.offset - info.viewportStartOffset + gap
        val seen = Rect(maxOf(0f, -left), maxOf(0f, -top), minOf(wide, room.width - left), minOf(high, room.height - top))
        if (seen.width < 1f || seen.height < 1f) return null
        return Rect(seen.left / wide, seen.top / high, seen.right / wide, seen.bottom / high) to IntSize(seen.width.roundToInt(), seen.height.roundToInt())
    }

    companion object {
        const val MOST = 5f

        /** Two taps: small print fills the screen. */
        const val DOUBLE = 2.4f
    }
}
