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
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Lede (8 Dec motion batch): the story's picture grows into the article, after Ramotion's
 * preview-transition (MIT). When a story with a picture is opened from the list, a copy of its
 * picture lifts off the row and grows to the full width at the top of the screen while the article
 * grows out of the row behind it (Batch E), then melts into the article. 0.42 s on the emphasized
 * curve, the same time and curve as the article's own growth. Phones only, and only with App
 * animations on (closing still shrinks the article back into its row, as before).
 */
object PictureFlight {
    private class Source(val coordinates: LayoutCoordinates, val data: Any?)

    /** Pictures on screen, by article id (only the ones still attached are used). */
    private val sources = object : LinkedHashMap<String, Source>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Source>?) = size > 80
    }

    internal class Flight(val data: Any?, val from: Rect, val id: Long)

    internal var flight by mutableStateOf<Flight?>(null)
    private var next = 0L

    internal fun note(id: String, coordinates: LayoutCoordinates, data: Any?) { sources[id] = Source(coordinates, data) }

    /** Called as a story is opened from its row. */
    fun launch(articleId: String) {
        if (!me.ash.reader.brief.motion.HoldMenu.enabled) return
        val s = sources[articleId] ?: return
        if (!s.coordinates.isAttached || s.data == null) return
        val r = s.coordinates.boundsInWindow()
        if (r.width < 4f || r.height < 4f) return
        flight = Flight(s.data, r, ++next)
    }
}

/** Marks a list picture as the one that flies when its story opens. */
fun Modifier.pictureSource(articleId: String?, data: Any?): Modifier =
    if (articleId == null || data == null) this else this.onPlaced { PictureFlight.note(articleId, it, data) }

private val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)

/** Draws the flying picture over the app (in BriefRoot). */
@Composable
fun PictureFlightHost() {
    val f = PictureFlight.flight ?: return
    // Lede (adaptive UI): two panes start at 840 dp (Expanded), not 600; between them the article
    // still opens over the list, with its picture in the centred reading column.
    val window = me.ash.reader.brief.ui.adaptive.LocalLedeWindow.current
    if (window.isExpanded) return // two panes: the article doesn't grow from the row
    val density = LocalDensity.current
    val windowW = with(density) { window.widthDp.toPx() }
    val columnW = with(density) { minOf(window.widthDp, me.ash.reader.brief.ui.adaptive.LedeWidth.Reading).toPx() }
    val left0 = (windowW - columnW) / 2f
    val to = Rect(left0, 0f, left0 + columnW, columnW * 0.56f)
    val progress = remember(f.id) { Animatable(0f) }
    val fade = remember(f.id) { Animatable(1f) }
    LaunchedEffect(f.id) {
        launch { progress.animateTo(1f, tween(420, easing = Emphasized)) }
        kotlinx.coroutines.delay((260 * me.ash.reader.brief.ui.style.LedeMotion.factor).toLong())
        fade.animateTo(0f, tween(260, easing = LinearEasing))
        if (PictureFlight.flight?.id == f.id) PictureFlight.flight = null
    }
    Box(Modifier.fillMaxSize()) {
        val p = progress.value
        val w = f.from.width + (to.width - f.from.width) * p
        val h = f.from.height + (to.height - f.from.height) * p
        // Lede (9 Dec, #22): the picture's centre travels on an arc, not a straight line, after
        // Material-Animations' changeBounds + ArcMotion (lgvalle, MIT): a quadratic curve whose bend
        // sits level with the row and under the article's picture, so it swings across, then up.
        val c = 1f - p
        val ctrl = androidx.compose.ui.geometry.Offset(to.center.x, f.from.center.y)
        val cx = c * c * f.from.center.x + 2 * c * p * ctrl.x + p * p * to.center.x
        val cy = c * c * f.from.center.y + 2 * c * p * ctrl.y + p * p * to.center.y
        val left = cx - w / 2f
        val top = cy - h / 2f
        val corner = with(density) { (16.dp.toPx() * (1f - p)) }
        coil3.compose.AsyncImage(
            model = f.data,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .layout { m, _ ->
                    val pl = m.measure(Constraints.fixed(w.roundToInt().coerceAtLeast(1), h.roundToInt().coerceAtLeast(1)))
                    layout(pl.width, pl.height) { pl.place(left.roundToInt(), top.roundToInt()) }
                }
                .graphicsLayer {
                    alpha = fade.value
                    clip = true
                    shape = if (corner < 0.5f) RectangleShape else androidx.compose.foundation.shape.RoundedCornerShape(corner)
                },
        )
    }
}
