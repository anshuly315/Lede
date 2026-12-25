package me.ash.reader.brief.motion

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign
import android.os.Build
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import me.ash.reader.R
import me.ash.reader.brief.reading.ArticleOrigin
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.LedeDuration
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.LedeMotion
import me.ash.reader.brief.ui.style.MotionLevel
import me.ash.reader.brief.ui.tapCloses

/**
 * Lede: the press-and-hold menu (Batch E). The held row lifts off the page on a frosted plate, the
 * page behind blurs, and the menu grows out of the corner nearest the finger with a small jelly
 * wobble. Adapted from Zenith's `HeldContextMenu`, `LongPressOrigin` and `PopupJelly`
 * (github.com/rezapranata089-bit/Zenith, GPL-3.0), with GlassCast's `GlassMenu` as the look
 * (github.com/anixitea/GlassCast-for-Android, GPL-3.0). Every animation runs on the app's motion
 * setting (LedeMotion scales the frame clock); with motion off it simply appears.
 */
object HoldMenu {
    class Request(
        val bounds: Rect,
        val image: ImageBitmap?,
        val onTap: (() -> Unit)?,
        val content: @Composable ColumnScope.(close: () -> Unit) -> Unit,
        /** Lede (owner, 14 Dec): a card of controls (a folder's menu) rather than a short list: as wide as the page allows, up to 360 dp. */
        val wide: Boolean = false,
        /** What the lifted row is: it is drawn as a picture, so TalkBack needs its name. */
        val name: String? = null,
    )

    var request by mutableStateOf<Request?>(null)
        private set

    /** How far the page behind is pushed back (0..1), for the blur on the app's content. */
    var depth by mutableStateOf(0f)
        internal set

    fun open(r: Request) { request = r }
    fun close() { request = null }

    /** Whether the hold menu should be used (off when every animation is off). */
    // Lede (owner, 12 Dec): E-ink is always still, but its hold menu stays (it simply appears, without motion) unless motion is set to Off.
    val enabled: Boolean get() = LedeMotion.factor > 0f ||
        (BriefStyle.paper && LedeMotion.level != MotionLevel.Off)
}

/** What one row needs to be lifted: where it is and a way to take its picture. */
class HoldCapture internal constructor(internal val layer: GraphicsLayer, private val scope: CoroutineScope) {
    internal var coordinates: LayoutCoordinates? = null
    internal var record by mutableStateOf(false)
    private var then: ((Rect, ImageBitmap?) -> Unit)? = null

    /** Notes where this row sits on screen, for the article that opens from it (ArticleOrigin). */
    fun noteOrigin() {
        val c = coordinates?.takeIf { it.isAttached } ?: run { ArticleOrigin.y = null; return }
        val rootH = c.findRootCoordinates().size.height.toFloat().coerceAtLeast(1f)
        ArticleOrigin.y = ((c.positionInWindow().y + c.size.height / 2f) / rootH).coerceIn(0f, 1f)
    }

    /** Takes the row's picture on the next frame, then calls [ready] with its bounds and picture. */
    fun capture(ready: (Rect, ImageBitmap?) -> Unit) {
        val c = coordinates?.takeIf { it.isAttached } ?: return ready(Rect.Zero, null)
        then = { _, img -> ready(Rect(c.positionInWindow(), Size(c.size.width.toFloat(), c.size.height.toFloat())), img) }
        record = true
    }

    internal fun recorded() {
        record = false
        val done = then ?: return
        then = null
        scope.launch {
            val img = runCatching { layer.toImageBitmap() }.getOrNull()
            done(Rect.Zero, img)
        }
    }
}

@Composable
fun rememberHoldCapture(): HoldCapture {
    val layer = rememberGraphicsLayer()
    val scope = rememberCoroutineScope()
    return remember(layer) { HoldCapture(layer, scope) }
}

/** Put on the row that lifts: keeps its place and records its drawing when a hold asks for it. */
fun Modifier.holdCapture(capture: HoldCapture): Modifier =
    this
        .onGloballyPositioned { capture.coordinates = it }
        .drawWithContent {
            if (capture.record) {
                capture.layer.record { this@drawWithContent.drawContent() }
                drawLayer(capture.layer)
                capture.recorded()
            } else {
                drawContent()
            }
        }

/** Opens the hold menu for the row behind [capture]. */
fun openHoldMenu(capture: HoldCapture, name: String?, onTap: (() -> Unit)? = null, wide: Boolean = false, content: @Composable ColumnScope.(close: () -> Unit) -> Unit) {
    capture.capture { bounds, image ->
        if (bounds != Rect.Zero) HoldMenu.open(HoldMenu.Request(bounds, image, onTap, content, wide, name))
    }
}

/** The page under the menu: blurred as the menu opens (Android 12 and later). */
fun Modifier.holdMenuBackdrop(): Modifier =
    if (Build.VERSION.SDK_INT >= 31) this.graphicsLayer {
        // read here, in the layer, so the app's content is only redrawn (not recomposed) as it blurs
        // Lede (owner, 11 Dec): no blur in E-ink (no glass there); the scrim alone dims the page.
        val r = if (BriefStyle.paper) 0f else 14.dp.toPx() * HoldMenu.depth
        renderEffect = if (r > 0.5f) BlurEffect(r, r, TileMode.Clamp) else null
    } else this

private class Jelly(private val scope: CoroutineScope) {
    val shiftX = Animatable(0f)
    val shiftY = Animatable(0f)
    val stretchX = Animatable(1f)
    val stretchY = Animatable(1f)
    private var down = Offset.Zero

    fun begin(p: Offset) { down = p }
    fun move(p: Offset, w: Float, h: Float) {
        fun soft(d: Float) = if (abs(d) <= 12f) 0f else (abs(d) - 12f) * sign(d)
        val dx = soft(p.x - down.x)
        val dy = soft(p.y - down.y)
        val tx = (dx * 0.07f).coerceIn(-18f, 18f)
        val ty = (dy * 0.07f).coerceIn(-18f, 18f)
        val ax = (abs(dx) / w.coerceAtLeast(1f) * 0.22f).coerceAtMost(0.06f)
        val ay = (abs(dy) / h.coerceAtLeast(1f) * 0.22f).coerceAtMost(0.06f)
        val follow = spring<Float>(dampingRatio = LedeMotion.bounce(0.6f), stiffness = 500f)
        scope.launch { shiftX.animateTo(tx, follow) }
        scope.launch { shiftY.animateTo(ty, follow) }
        scope.launch { stretchX.animateTo(1f + ax - ay * 0.5f, follow) }
        scope.launch { stretchY.animateTo(1f + ay - ax * 0.5f, follow) }
    }
    fun finish() {
        val wobble = spring<Float>(dampingRatio = LedeMotion.bounce(0.34f), stiffness = 260f)
        scope.launch { shiftX.animateTo(0f, wobble) }
        scope.launch { shiftY.animateTo(0f, wobble) }
        scope.launch { stretchX.animateTo(1f, wobble) }
        scope.launch { stretchY.animateTo(1f, wobble) }
    }
}

/** Place once over the whole app: draws the open hold menu above everything. */
@Composable
fun HoldMenuHost(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().holdMenuBackdrop()) { content() }
        HoldMenuLayer()
    }
}

@Composable
private fun HoldMenuLayer() {
    val requested = HoldMenu.request
    var last by remember { mutableStateOf<HoldMenu.Request?>(null) }
    if (requested != null && requested !== last) SideEffect { last = requested }
    val shown = requested ?: last ?: return
    val open = requested != null
    val scope = rememberCoroutineScope()
    val jelly = remember { Jelly(scope) }
    val progress = remember { Animatable(0f) }
    LaunchedEffect(open, shown) {
        if (open) {
            progress.snapTo(0f)
            // Under-damped on purpose: the small overshoot is the row coming off the page.
            progress.animateTo(1f, spring(dampingRatio = LedeMotion.bounce(0.72f), stiffness = 420f)) { HoldMenu.depth = value.coerceIn(0f, 1f) } // Lede (polish 10): no bounce in Classic and E-ink
        } else {
            progress.animateTo(0f, tween(LedeDuration.Standard, easing = FastOutSlowInEasing)) { HoldMenu.depth = value.coerceIn(0f, 1f) }
            HoldMenu.depth = 0f
            last = null
        }
    }
    BackHandler(enabled = open) { HoldMenu.close() }

    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val plate = (if (dark) Color.Black else Color.White).copy(alpha = if (Build.VERSION.SDK_INT >= 31) 0.55f else 0.88f)
    val hairline = if (dark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.06f)
    val scrim = if (dark) Color.Black.copy(alpha = 0.32f) else Color.Black.copy(alpha = 0.12f)
    // Lede (owner, 11 Dec): E-ink: a flat paper card, a 1 dp ink hairline, small corners and no shadow.
    val paper = BriefStyle.paper
    val ink = MaterialTheme.colorScheme.onSurface
    val cardShape = if (paper) RoundedCornerShape(Corner.Small) else RoundedCornerShape(20.dp)
    val menuShape = if (paper) RoundedCornerShape(Corner.Small) else RoundedCornerShape(18.dp)
    val edge = if (paper) 1.dp else 0.5.dp
    val edgeColor = if (paper) ink else hairline
    val pad = 8.dp
    val insets = WindowInsets.safeDrawing
    var origin by remember { mutableStateOf(Offset.Zero) }
    val close = { HoldMenu.close() }
    var flipFromEnd by remember { mutableStateOf(true) } // Lede (9 Dec): which edge Flip in hinges on

    Layout(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { origin = it.positionInWindow() }
            .then(if (open) Modifier else Modifier.pointerInput(Unit) {
                awaitPointerEventScope { while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() } }
            }),
        content = {
            Spacer(
                Modifier.fillMaxSize()
                    .graphicsLayer { alpha = progress.value.coerceIn(0f, 1f) }
                    .background(scrim)
                    .tapCloses(enabled = open, onClose = close),
            )
            Box(
                Modifier
                    .shadow(if (paper) 0.dp else 20.dp, cardShape, clip = false)
                    .pointerInput(Unit) {}
                    .clip(cardShape)
                    .background(if (paper) MaterialTheme.colorScheme.surface else plate)
                    .border(edge, edgeColor, cardShape)
                    .then(if (shown.onTap != null) Modifier.clickable(enabled = open, onClickLabel = stringResource(R.string.lede_t_open)) { close(); shown.onTap?.invoke() } else Modifier)
                    .then(shown.name?.let { name -> Modifier.semantics { contentDescription = name } } ?: Modifier)
                    .padding(pad),
            ) {
                shown.image?.let {
                    Image(it, null, contentScale = ContentScale.FillBounds, modifier = Modifier.fillMaxSize().clip(if (paper) RoundedCornerShape(Corner.Inner) else RoundedCornerShape(12.dp)))
                }
            }
            Column(
                Modifier
                    .compactMenu(if (shown.wide) 1f else 0.86f) // Lede (5 Dec feedback): a slightly smaller menu; a wide card (14 Dec) at full size
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val e = awaitPointerEvent(PointerEventPass.Initial)
                                val c = e.changes.firstOrNull() ?: continue
                                when {
                                    c.pressed && !c.previousPressed -> jelly.begin(c.position)
                                    c.pressed -> jelly.move(c.position, size.width.toFloat(), size.height.toFloat())
                                    else -> jelly.finish()
                                }
                            }
                        }
                    }
                    .clip(menuShape)
                    .background(if (paper) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceContainerHigh) // Lede (owner, 6 Dec): the menu card solid, always readable
                    .border(edge, edgeColor, menuShape)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = if (shown.wide) 0.dp else 6.dp),
            ) {
                // Lede (9 Dec): Flip in (Context-Menu.iOS) turns the rows in one by one; Jelly is the menu's own wobble.
                if (MotionExtras.hold == HoldStyle.Flip && !shown.wide) {
                    val column = this
                    FlipInColumn(progress = { progress.value.coerceIn(0f, 1f) }, fromEnd = flipFromEnd) { shown.content(column, close) }
                } else shown.content(this, close)
            }
        },
    ) { m, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val margin = 12.dp.roundToPx()
        val gap = 10.dp.roundToPx()
        val p = pad.roundToPx()
        val top = insets.getTop(this) + 8.dp.roundToPx()
        val bottom = height - insets.getBottom(this) - 8.dp.roundToPx()
        val backdrop = m[0].measure(Constraints.fixed(width, height))
        val item = shown.bounds.translate(-origin)
        val plateW = (item.width.roundToInt() + p * 2).coerceAtLeast(1)
        val plateH = (item.height.roundToInt() + p * 2).coerceAtLeast(1)
        val card = m[1].measure(Constraints.fixed(plateW, plateH))
        // A full-width row shrinks just enough to clear the screen's edges; a tall card shrinks so its menu fits.
        val fitW = (width - margin * 2f) / plateW
        val fitH = ((bottom - top) * 0.45f) / plateH
        val lift = minOf(1f, fitW, fitH)
        val vw = plateW * lift
        val vh = plateH * lift
        val menuW = (width - margin * 2).coerceAtMost((if (shown.wide) 360.dp else 220.dp).roundToPx())
        val menu = m[2].measure(Constraints(minWidth = menuW, maxWidth = menuW, maxHeight = (bottom - top - vh.roundToInt() - gap).coerceAtLeast(0)))
        val left = (item.center.x - vw / 2f).coerceIn(margin.toFloat(), (width - margin - vw).coerceAtLeast(margin.toFloat()))
        var vTop = (item.center.y - vh / 2f).coerceIn(top.toFloat(), (bottom - vh).coerceAtLeast(top.toFloat()))
        val below: Boolean
        when {
            vTop + vh + gap + menu.height <= bottom -> below = true
            vTop - gap - menu.height >= top -> below = false
            else -> { below = true; vTop = (bottom - menu.height - gap - vh).coerceAtLeast(top.toFloat()) }
        }
        val cx = left + vw / 2f
        val cy = vTop + vh / 2f
        val alignEnd = cx > width / 2f
        val menuX = (if (alignEnd) left + vw - menuW else left).roundToInt().coerceIn(margin, (width - margin - menuW).coerceAtLeast(margin))
        val menuY = if (below) (vTop + vh + gap).roundToInt() else (vTop - gap - menu.height).roundToInt()
        if (flipFromEnd != alignEnd) flipFromEnd = alignEnd
        val fromDx = item.center.x - cx
        val fromDy = item.center.y - cy
        layout(width, height) {
            backdrop.place(0, 0)
            card.placeWithLayer((cx - plateW / 2f).roundToInt(), (cy - plateH / 2f).roundToInt()) {
                val t = progress.value
                val s = lerp(1f, lift, t) * (1f + 0.03f * t)
                scaleX = s; scaleY = s
                translationX = lerp(fromDx, 0f, t)
                translationY = lerp(fromDy, 0f, t)
                alpha = (t * 3f).coerceIn(0f, 1f)
            }
            menu.placeWithLayer(menuX, menuY) {
                val t = progress.value
                alpha = ((t - 0.1f) / 0.9f).coerceIn(0f, 1f)
                transformOrigin = TransformOrigin(if (alignEnd) 1f else 0f, if (below) 0f else 1f)
                val s = if (MotionExtras.hold == HoldStyle.Flip) 1f else lerp(0.55f, 1f, t) // Lede (9 Dec): Flip in doesn't grow the card
                val jx = jelly.stretchX.value
                val jy = jelly.stretchY.value
                scaleX = s * jx; scaleY = s * jy
                translationX = lerp(fromDx, 0f, t) + jelly.shiftX.value
                translationY = lerp(fromDy, 0f, t) + jelly.shiftY.value
            }
        }
    }
}


/** Lede: draws [this] at [k] of its size (rows, text and all), taking only that much room. */
private fun Modifier.compactMenu(k: Float): Modifier = this.then(
    Modifier.layout { m, c ->
        val inner = Constraints(
            minWidth = (c.minWidth / k).roundToInt(), maxWidth = if (c.hasBoundedWidth) (c.maxWidth / k).roundToInt() else Constraints.Infinity,
            minHeight = 0, maxHeight = if (c.hasBoundedHeight) (c.maxHeight / k).roundToInt() else Constraints.Infinity,
        )
        val p = m.measure(inner)
        val w = (p.width * k).roundToInt().coerceIn(c.minWidth, c.maxWidth)
        val h = (p.height * k).roundToInt().coerceIn(c.minHeight, c.maxHeight)
        layout(w, h) {
            p.placeWithLayer(0, 0) {
                transformOrigin = TransformOrigin(0f, 0f)
                scaleX = k; scaleY = k
            }
        }
    }
)
