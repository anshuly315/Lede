package me.ash.reader.brief.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.geometry.Offset
import coil3.compose.AsyncImage
import me.ash.reader.brief.ui.LedeDuration
import me.ash.reader.brief.ui.adaptive.LedeWidth
import me.ash.reader.brief.ui.adaptive.LocalLedeWindow
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.LedeMotion

/**
 * Lede (8 Dec motion batch): the story's picture grows into the article, after Ramotion's
 * preview-transition (MIT). When a story with a picture is opened from the list, a copy of its
 * picture lifts off the row and grows to the full width at the top of the screen while the article
 * grows out of the row behind it (Batch E), then melts into the article. 0.42 s on the emphasized
 * curve, the same time and curve as the article's own growth. It lands on the reading page's own
 * picture (12 Dec), which shows the list picture when the article doesn't start with one. Phones only, and only with App
 * animations on (closing still shrinks the article back into its row, as before).
 */
object PictureFlight {
    private class Source(val coordinates: LayoutCoordinates, val data: Any?)

    /** Pictures on screen, by article id (only the ones still attached are used). */
    private val sources = object : LinkedHashMap<String, Source>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Source>?) = size > 80
    }

    /** [back]: flying from the article back into the row of [articleId] (Lede, round 8). */
    internal class Flight(val data: Any?, val from: Rect, val id: Long, val back: Boolean = false, val articleId: String? = null, val fromCornerPx: Float = 0f)

    internal var flight by mutableStateOf<Flight?>(null)
    private var next = 0L

    /**
     * Lede (12 Dec): where the reading page's picture actually sits (in the window) and its corner
     * radius in pixels, while a picture is flying: the flight lands there and melts into it, instead
     * of landing at the very top and vanishing.
     */
    internal class Landing(val bounds: Rect, val cornerPx: Float)
    internal var landing by mutableStateOf<Landing?>(null)

    /** Lede (round 8): whether the flying picture has reached its place (until then the page's own copy is hidden). */
    internal var landed by mutableStateOf(true)

    /** True while a picture is still flying: the reading page keeps its own copy hidden meanwhile. */
    val hidesLanding: Boolean get() = flight != null && !landed

    /** Lede (round 8): while a picture flies back into the row of [articleId], the row's own copy is hidden. */
    fun hidesSource(articleId: String): Boolean = flight?.let { it.back && it.articleId == articleId && !landed } == true

    /** Lede (round 8): the reading page's picture as last placed (where Back flies from). */
    private var hero: Source? = null
    private var heroCornerPx = 0f

    /** Called by the reading page's picture as it is placed. */
    fun heroPlaced(coordinates: LayoutCoordinates, data: Any?, cornerPx: Float) { hero = Source(coordinates, data); heroCornerPx = cornerPx }

    /** The row's picture of [articleId] in the window now, or null when the row isn't on screen. */
    internal fun sourceBounds(articleId: String): Rect? {
        val s = sources[articleId] ?: return null
        if (!s.coordinates.isAttached) return null
        val r = s.coordinates.boundsInWindow()
        return if (r.width < 4f || r.height < 4f) null else s.coordinates.wholeRect()
    }

    /**
     * Lede (round 8, owner): called as a story opened from its row closes (Back or ×): the article's
     * top picture flies back into the row's picture, mirroring the opening flight. Only when the
     * picture is still on screen (not scrolled away) and the story came from a row with a picture.
     */
    fun launchBack(articleId: String) {
        if (!on) return
        val s = sources[articleId] ?: return
        val h = hero ?: return
        if (!h.coordinates.isAttached) return
        val seen = h.coordinates.boundsInWindow()
        if (seen.width < 4f || seen.height < 4f) return
        val r = h.coordinates.wholeRect()
        landing = null
        // Round 10: the page's own picture stays until the flying copy has its picture (the host
        // hides it then), so no frame goes without one; the page's picture is the one shown, so it
        // is the one that flies (it is in the image cache, unlike a row never drawn).
        landed = true
        flight = Flight(h.data ?: s.data, r, ++next, back = true, articleId = articleId, fromCornerPx = heroCornerPx)
    }

    /** Called by the reading page's picture as it is placed. */
    fun land(coordinates: LayoutCoordinates, cornerPx: Float) {
        if (flight == null || !coordinates.isAttached) return
        val seen = coordinates.boundsInWindow()
        if (seen.width < 4f || seen.height < 4f) return
        landing = Landing(coordinates.wholeRect(), cornerPx)
    }

    internal fun note(id: String, coordinates: LayoutCoordinates, data: Any?) { sources[id] = Source(coordinates, data) }

    /** Round 10: flights only with motion (not with Motion off, and not in E-ink, which is always still). */
    private val on: Boolean get() = LedeMotion.factor > 0f && !BriefStyle.paper

    /** Round 10: the flying copy of a Back flight has its picture: the page's own copy can hide now. */
    internal fun backReady(id: Long) { if (flight?.id == id && flight?.back == true) landed = false }

    /** Called as a story is opened from its row. */
    fun launch(articleId: String) {
        if (!on) return
        val s = sources[articleId] ?: return
        if (!s.coordinates.isAttached || s.data == null) return
        val seen = s.coordinates.boundsInWindow()
        if (seen.width < 4f || seen.height < 4f) return
        val r = s.coordinates.wholeRect()
        landing = null
        landed = false
        flight = Flight(s.data, r, ++next)
    }
}

/**
 * Round 11: a picture's whole box in the window, also the part past the screen's edge
 * (boundsInWindow clips it, so a tall picture that runs off the bottom landed in a shorter box,
 * cropped differently from the page's own picture, and the two showed doubled as it melted).
 */
private fun LayoutCoordinates.wholeRect(): Rect = Rect(positionInWindow(), size.toSize())

/** Lede (12 Dec): marks the reading page's picture as where the flying picture lands (and, round 8, where Back flies from). */
fun Modifier.pictureLanding(cornerPx: Float, data: Any? = null): Modifier = this.onPlaced { PictureFlight.land(it, cornerPx); PictureFlight.heroPlaced(it, data, cornerPx) }

/** Marks a list picture as the one that flies when its story opens (hidden while one flies back into it). */
fun Modifier.pictureSource(articleId: String?, data: Any?): Modifier =
    if (articleId == null || data == null) this
    else this.onPlaced { PictureFlight.note(articleId, it, data) }.graphicsLayer { alpha = if (PictureFlight.hidesSource(articleId)) 0f else 1f }

private val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)

/** Draws the flying picture over the app (in BriefRoot). */
@Composable
fun PictureFlightHost() {
    val f = PictureFlight.flight ?: return
    // Lede (adaptive UI): two panes start at 840 dp (Expanded), not 600; between them the article
    // still opens over the list, with its picture in the centred reading column.
    val window = LocalLedeWindow.current
    if (window.isExpanded) { // two panes: the article doesn't grow from the row
        // Tablet test, 21 Dec: the flight was started by the row's tap but never ran here, so the article's own picture
        // stayed hidden (an empty space above the title). Drop the flight so the picture shows.
        SideEffect { if (PictureFlight.flight?.id == f.id) { PictureFlight.flight = null; PictureFlight.landing = null; PictureFlight.landed = true } }
        return
    }
    val density = LocalDensity.current
    val windowW = with(density) { window.widthDp.toPx() }
    val columnW = with(density) { minOf(window.widthDp, LedeWidth.Reading).toPx() }
    val left0 = (windowW - columnW) / 2f
    // Until the reading page's picture is placed: where it will be (under the status bar and the
    // 64 dp top bar, 12 dp in, 16:10 up to 280 dp tall), so the flight doesn't jump when it is.
    val statusTop = WindowInsets.statusBars.getTop(density).toFloat()
    val inset = with(density) { 12.dp.toPx() }
    val guessW = columnW - 2 * inset
    val guess = Rect(left0 + inset, statusTop + with(density) { 72.dp.toPx() }, left0 + inset + guessW,
        statusTop + with(density) { 72.dp.toPx() } + minOf(guessW / 1.6f, with(density) { 280.dp.toPx() }))
    val landing = PictureFlight.landing
    val rowCorner = with(density) { 16.dp.toPx() }
    // Back (round 8): to the row's picture where it is now (the list may still be moving); if the
    // row isn't on screen, it shrinks where the article's picture was and melts.
    val backTo = if (f.back) (f.articleId?.let { PictureFlight.sourceBounds(it) } ?: f.from.let { Rect(it.center, it.center).inflate(1f) }) else null
    val to = backTo ?: landing?.bounds ?: guess
    val startCorner = if (f.back) f.fromCornerPx else rowCorner
    val endCorner = if (f.back) rowCorner else landing?.cornerPx ?: rowCorner
    val progress = remember(f.id) { Animatable(0f) }
    val fade = remember(f.id) { Animatable(1f) }
    var shown by remember(f.id) { mutableStateOf(!f.back) } // Round 10: a Back flight starts once its picture is there
    LaunchedEffect(f.id) {
        if (f.back) {
            kotlinx.coroutines.withTimeoutOrNull(250) { androidx.compose.runtime.snapshotFlow { shown }.first { it } }
            shown = true
            PictureFlight.backReady(f.id)
        }
        // Lede (owner, 21 Dec, note 27): some pages have no picture at the top (it is inside the article). The copy used
        // to fly to where that picture usually is and melt there. Now it waits a moment for the page's picture; with
        // none, it fades where it is instead of flying.
        if (!f.back && kotlinx.coroutines.withTimeoutOrNull(180) { androidx.compose.runtime.snapshotFlow { PictureFlight.landing }.first { it != null } } == null) {
            if (PictureFlight.flight?.id == f.id) PictureFlight.landed = true
            fade.animateTo(0f, tween(LedeDuration.Quick, easing = LinearEasing))
            if (PictureFlight.flight?.id == f.id) { PictureFlight.flight = null; PictureFlight.landing = null; PictureFlight.landed = true }
            return@LaunchedEffect
        }
        val flying = launch { progress.animateTo(1f, tween(LedeDuration.Emphasized, easing = Emphasized)) }
        // Lede (12 Dec): melt only once it has landed on the article's own picture (or, for a story
        // whose page shows none, after a short wait), so the picture never vanishes in mid-air.
        flying.join() // Lede (round 8): until it has reached its place
        // Round 11: a page whose picture is inside the article (no landing) gets 150 ms, not 500 plus 120,
        // so the copy left at the top doesn't sit over the headline for most of a second before it melts.
        val hasLanding = f.back || kotlinx.coroutines.withTimeoutOrNull(150) { androidx.compose.runtime.snapshotFlow { PictureFlight.landing }.first { it != null } } != null
        if (PictureFlight.flight?.id == f.id) PictureFlight.landed = true // the article's own picture shows under it
        if (hasLanding) kotlinx.coroutines.delay(120)
        fade.animateTo(0f, tween(LedeDuration.Standard, easing = LinearEasing))
        if (PictureFlight.flight?.id == f.id) { PictureFlight.flight = null; PictureFlight.landing = null; PictureFlight.landed = true }
    }
    Box(Modifier.fillMaxSize()) {
        val p = progress.value
        val w = f.from.width + (to.width - f.from.width) * p
        val h = f.from.height + (to.height - f.from.height) * p
        // Lede (9 Dec, #22): the picture's centre travels on an arc, not a straight line, after
        // Material-Animations' changeBounds + ArcMotion (lgvalle, MIT): a quadratic curve whose bend
        // sits level with the row and under the article's picture, so it swings across, then up.
        val c = 1f - p
        // Back (round 8): the mirror of it: down first, under the article's picture, then across into the row.
        val ctrl = if (f.back) Offset(f.from.center.x, to.center.y) else Offset(to.center.x, f.from.center.y)
        val cx = c * c * f.from.center.x + 2 * c * p * ctrl.x + p * p * to.center.x
        val cy = c * c * f.from.center.y + 2 * c * p * ctrl.y + p * p * to.center.y
        val left = cx - w / 2f
        val top = cy - h / 2f
        val corner = startCorner * (1f - p) + endCorner * p
        AsyncImage(
            model = f.data,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            onSuccess = { shown = true },
            modifier = Modifier
                .layout { m, _ ->
                    val pl = m.measure(Constraints.fixed(w.roundToInt().coerceAtLeast(1), h.roundToInt().coerceAtLeast(1)))
                    layout(pl.width, pl.height) { pl.place(left.roundToInt(), top.roundToInt()) }
                }
                .graphicsLayer {
                    alpha = if (shown) fade.value else 0f
                    clip = true
                    shape = if (corner < 0.5f) RectangleShape else RoundedCornerShape(corner)
                },
        )
    }
}
