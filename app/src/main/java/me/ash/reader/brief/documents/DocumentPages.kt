package me.ash.reader.brief.documents

import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.splineBasedDecay
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import me.ash.reader.R
import me.ash.reader.brief.ui.LedeGestures
import me.ash.reader.brief.ui.barsStay
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.LedeMotion

/**
 * The pages of [document] one under the other, after [header]. Two fingers or two taps make them larger; a page is then
 * drawn again, sharp, for the part of it on the screen. [marks]: places to point out on a page; those in [marked] stand out.
 */
@Composable
fun DocumentPages(
    document: PdfDocument?,
    state: PagesState,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    dark: Boolean = false,
    marks: (page: Int) -> List<Rect> = { emptyList() },
    marked: List<Rect> = emptyList(),
    /** The pages were moved by a finger while large (the list tells of its own scrolling itself). */
    onMove: (Float) -> Unit = {},
    header: (@Composable () -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val still = LedeMotion.factor <= 0f || BriefStyle.paper
    val moved by rememberUpdatedState(onMove)
    val pictures = remember(document) { document?.let(::PagePictures) }
    BoxWithConstraints(
        modifier.fillMaxSize().clipToBounds()
            .pointerInput(state) { fingers(state, scope) { moved(it) } }
            .pointerInput(state, still) {
                detectTapGestures(onDoubleTap = { at -> scope.launch { state.zoomTo(if (state.zoom > 1.1f) 1f else PagesState.DOUBLE, at, still) } })
            }
    ) {
        // Known before the first page is measured: a page with no width yet would let a whole book in at once.
        with(density) { state.fit(IntSize(constraints.maxWidth, constraints.maxHeight), 10.dp.toPx(), WIDE.toPx(), document?.shapes.orEmpty(), if (header == null) 0 else 1) }
        LazyColumn(Modifier.fillMaxSize(), state = state.list, contentPadding = contentPadding) {
            header?.let { item(key = "header") { it() } }
            if (pictures != null) items(document!!.shapes.size, key = { it }) { page ->
                DocumentPage(state, pictures, page, dark, marks(page), marked) { by ->
                    scope.launch { state.zoomTo((state.zoom * by).coerceIn(1f, PagesState.MOST), Offset(state.room.width / 2f, state.room.height / 2f), still) }
                }
            }
            footer?.let { item(key = "footer") { it() } }
        }
    }
}

/** The last few pages drawn, so going back to one shows it at once. */
internal class PagePictures(val document: PdfDocument) {
    private val kept = object : LinkedHashMap<Int, ImageBitmap>(8, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Int, ImageBitmap>) = size > 6
    }

    fun kept(page: Int): ImageBitmap? = kept[page]

    suspend fun of(page: Int, width: Int): ImageBitmap =
        kept[page]?.takeIf { it.width >= width } ?: document.picture(page, width, (width / document.shapes[page]).roundToInt()).asImageBitmap().also { kept[page] = it }
}

/** A part of a page drawn for the size it has on the screen. */
private class Sharp(val picture: ImageBitmap, val part: Rect)

/** White paper to black and ink to white, with the other colours kept what they are (a red stamp stays red). */
private val NIGHT = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            0.574f, -1.43f, -0.144f, 0f, 255f,
            -0.426f, -0.43f, -0.144f, 0f, 255f,
            -0.426f, -1.43f, 0.856f, 0f, 255f,
            0f, 0f, 0f, 1f, 0f,
        )
    )
)

@Composable
private fun DocumentPage(state: PagesState, pictures: PagePictures, page: Int, dark: Boolean, marks: List<Rect>, marked: List<Rect>, onZoom: (Float) -> Unit) {
    val document = pictures.document
    // As wide as the page is on the screen, up to a size that still leaves room for a few of them.
    val wanted = state.pageWidth(1f).roundToInt().coerceIn(1, WIDEST)
    var whole by remember(document, page) { mutableStateOf(pictures.kept(page)) }
    var sharp by remember(document, page) { mutableStateOf<Sharp?>(null) }
    LaunchedEffect(document, page, wanted) {
        runCatching { pictures.of(page, wanted) }.onSuccess { whole = it }
    }
    LaunchedEffect(document, page, wanted) {
        snapshotFlow { state.partToSharpen(page, wanted) }.distinctUntilChanged().collectLatest { part ->
            if (part == null) { sharp = null; return@collectLatest }
            delay(110) // once the fingers rest
            val (seen, size) = part
            runCatching { document.picture(page, size.width, size.height, seen) }.onSuccess { sharp = Sharp(it.asImageBitmap(), seen) }
        }
    }
    val edge = MaterialTheme.colorScheme.outlineVariant
    val paper = if (dark) Color.Black else Color.White
    val mark = if (BriefStyle.paper) null else Color(0xFFFFD54F)
    val number = stringResource(R.string.lede_t_document_page_n, page + 1, document.shapes.size)
    val larger = stringResource(R.string.lede_t_document_larger)
    val smaller = stringResource(R.string.lede_t_document_smaller)
    var words by remember(document, page) { mutableStateOf("") }
    if (barsStay()) LaunchedEffect(document, page) { runCatching { document.words(page) }.onSuccess { words = it.take(4_000) } } // TalkBack reads the page out
    Spacer(
        Modifier.layout { measurable, _ ->
            val width = state.pageWidth().roundToInt()
            val height = state.pageHeight(page).roundToInt()
            val placeable = measurable.measure(Constraints.fixed(width, height))
            layout(state.room.width, height + state.gap.roundToInt()) {
                placeable.place((state.margin * state.zoom - state.side).roundToInt(), state.gap.roundToInt())
            }
        }.semantics {
            contentDescription = if (words.isBlank()) number else "$number. $words"
            // For hands that can't pinch, and for TalkBack.
            customActions = listOf(CustomAccessibilityAction(larger) { onZoom(1.5f); true }, CustomAccessibilityAction(smaller) { onZoom(1 / 1.5f); true })
        }.drawBehind {
            drawRect(paper)
            val shade = if (dark) NIGHT else null
            whole?.let { drawImage(it, dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()), colorFilter = shade, filterQuality = FilterQuality.Medium) }
            sharp?.let { s ->
                val at = Offset(s.part.left * size.width, s.part.top * size.height)
                drawImage(
                    s.picture, dstOffset = IntOffset(at.x.roundToInt(), at.y.roundToInt()),
                    dstSize = IntSize((s.part.width * size.width).roundToInt(), (s.part.height * size.height).roundToInt()),
                    colorFilter = shade, filterQuality = FilterQuality.Low,
                )
            }
            marks.forEach { place -> pointOut(place, marked.any { it === place }, mark) }
            drawRect(edge, style = Stroke(1.dp.toPx()))
        }
    )
}

/** A word that was looked for: a marker pen's stroke, or a frame around it on an E-ink screen. */
private fun DrawScope.pointOut(place: Rect, now: Boolean, mark: Color?) {
    val pad = 1.dp.toPx() // no more: at the page's own size the letter before the word is this near
    val at = Offset(place.left * size.width - pad, place.top * size.height - pad)
    val span = Size(place.width * size.width + 2 * pad, place.height * size.height + 2 * pad)
    if (mark != null) drawRect(mark.copy(alpha = if (now) 0.55f else 0.28f), at, span)
    if (mark == null || now) drawRect(if (mark == null) Color.Black else Color(0xFFF25200), at, span, style = Stroke((if (now) 1.5f else 1f).dp.toPx()))
}

/**
 * Two fingers make the pages larger or smaller around the spot between them; while they are large, one finger moves them
 * any way, and a flick lets them glide. At their own size the touch is the list's, with its own feel.
 */
private suspend fun PointerInputScope.fingers(state: PagesState, scope: CoroutineScope, onMove: (Float) -> Unit) {
    var glide: Job? = null
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        glide?.cancel()
        if (state.zoom > 1f) LedeGestures.flickBlocked = true // a large page moves sideways itself; it doesn't change story
        val speed = VelocityTracker()
        var spot: PagesState.Spot? = null
        var spanThen = 0f
        var zoomThen = 1f
        var count = 0
        var moved = Offset.Zero
        var panning = false
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val down = event.changes.filter { it.pressed }
            if (down.isEmpty()) break
            if (down.size != count) { spot = null; count = down.size } // a finger came or went: take hold again
            if (down.size >= 2) {
                val centre = down.fold(Offset.Zero) { sum, c -> sum + c.position } / down.size.toFloat()
                val span = down.sumOf { (it.position - centre).getDistance().toDouble() }.toFloat() / down.size
                val held = spot
                if (held == null) { spot = state.spotAt(centre); spanThen = span; zoomThen = state.zoom }
                else if (spanThen > 0f) state.place(held, centre, zoomThen * span / spanThen)
                event.changes.forEach { it.consume() }
                LedeGestures.flickBlocked = true
                speed.resetTracking()
                panning = true
            } else if (state.zoom > 1f) {
                val finger = down.first()
                val by = finger.positionChange()
                moved += by
                if (!panning && moved.getDistance() > viewConfiguration.touchSlop) panning = true
                if (panning) {
                    state.pan(by)
                    onMove(by.y)
                    speed.addPosition(finger.uptimeMillis, finger.position)
                    finger.consume()
                }
            }
        }
        if (panning && state.zoom > 1f) glide = scope.launch { state.glide(speed.calculateVelocity(), this@fingers) }
    }
}

private suspend fun PagesState.glide(speed: Velocity, density: Density) {
    if (LedeMotion.factor <= 0f) return
    val decay = splineBasedDecay<Offset>(density)
    var last = Offset.Zero
    AnimationState(Offset.VectorConverter, Offset.Zero, Offset(speed.x, speed.y)).animateDecay(decay) {
        pan(value - last)
        last = value
    }
}

/** On a tablet a page stops growing here, at about the size of the paper it was made for. */
private val WIDE = 840.dp

/** A page's whole picture is never wider than this; zoomed in, the part on the screen is drawn for itself. */
private const val WIDEST = 1600
