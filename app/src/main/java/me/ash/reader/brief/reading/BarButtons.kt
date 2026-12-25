package me.ash.reader.brief.reading

import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import java.util.concurrent.ConcurrentHashMap
import me.ash.reader.R
import me.ash.reader.brief.search.searchHighlight
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle
import me.ash.reader.ui.component.base.RYSwitch

/**
 * Lede (owner, 21 Dec, bar-button-picker mock-ups): the article page's actions, reachable from either bar. The top bar
 * hands over share, copy link, share as a picture, translate and reading settings; the bottom bar hands over the AI
 * summary, star, read/unread and full article, so the ⋮ menu can offer whichever of these is not in the bar.
 */
object ArticleActions {
    var share: (() -> Unit)? = null
    var copyLink: (() -> Unit)? = null
    var picture: (() -> Unit)? = null
    var translate: (() -> Unit)? = null
    var readingSettings: (() -> Unit)? = null
    var summarize: (() -> Unit)? = null
    var star: (() -> Unit)? = null
    var unread: (() -> Unit)? = null
    var fullText: (() -> Unit)? = null
    var isStarred = false
    var isUnread = false
    var isFull = false
}

/**
 * Lede (owner, 23 Dec: "even out the icons ... and also other icons that can be selected there"): Material's icons
 * fill their 24 dp box unevenly. Measured on the phone, the headphones and the page were 18 dp of ink, the sparkle
 * 21, the star 19 and an arrow only 11, so side by side they looked like different sizes. This gives the box to
 * draw [icon] in so that its ink comes out the same for every button: 20 dp across its longer side, and 15 dp for
 * an arrow, which is a thin shape and would look heavy at 20. It is worked out from the icon's own outline, so any
 * button added to the bar later is evened too.
 */
fun barIconSize(icon: ImageVector): Dp {
    val ink = barInk.getOrPut(icon.name) {
        runCatching {
            var l = Float.MAX_VALUE; var t = Float.MAX_VALUE; var r = -Float.MAX_VALUE; var b = -Float.MAX_VALUE
            fun walk(group: VectorGroup) {
                for (node in group) when (node) {
                    is VectorPath -> {
                        val box = PathParser().addPathNodes(node.pathData).toPath().getBounds()
                        if (!box.isEmpty) { l = minOf(l, box.left); t = minOf(t, box.top); r = maxOf(r, box.right); b = maxOf(b, box.bottom) }
                    }
                    is VectorGroup -> walk(node)
                }
            }
            walk(icon.root)
            // The longer side of the ink, as a part of the icon's own box.
            if (r > l && b > t) maxOf((r - l) / icon.viewportWidth, (b - t) / icon.viewportHeight) else 0f
        }.getOrDefault(0f)
    }
    return barIconBox(icon.name, ink)
}

/**
 * The box for an icon called [name] whose ink is [ink] of its own box (0 when it could not be measured).
 * Lede (owner, 24 Dec, "the tidied icons", measured against Smart RSS): the headphones and the page are drawn in
 * thick lines, and at 20 dp those lines came to 2.3 dp, heavier than everything beside them; at 18 dp of ink they
 * are 2 dp, the same as the ring's line. Shapes that are filled or fine (the star, the sparkle) stay at 20.
 */
fun barIconBox(name: String, ink: Float): Dp {
    if (ink <= 0f) return 24.dp
    val arrow = name.contains("Chevron") || name.contains("KeyboardArrow")
    val thickLines = name.endsWith("Headphones") || name.endsWith("Article")
    return ((if (arrow) 15f else if (thickLines) 18f else 20f) / ink).coerceIn(18f, 32f).dp
}
private val barInk = ConcurrentHashMap<String, Float>()

/** The icon an item has in the bar (a joined pair: its first half; see [ItemIcons]). */
fun ArticleButtons.Item.icon(): ImageVector = when (this) {
    ArticleButtons.Item.Read -> Icons.Outlined.Circle
    ArticleButtons.Item.Star -> Icons.Outlined.StarOutline
    ArticleButtons.Item.Ai -> Icons.Outlined.AutoAwesome
    ArticleButtons.Item.FullText -> Icons.AutoMirrored.Outlined.Article
    ArticleButtons.Item.Share -> Icons.Outlined.IosShare
    ArticleButtons.Item.ReadAloud -> Icons.Outlined.Headphones // Lede: as in the top bar
    ArticleButtons.Item.Translate -> Icons.Outlined.Translate
    ArticleButtons.Item.Browser -> Icons.Outlined.OpenInBrowser
    ArticleButtons.Item.CopyLink -> Icons.Outlined.ContentCopy
    ArticleButtons.Item.Picture -> Icons.Outlined.Image
    ArticleButtons.Item.ReadingSettings -> Icons.Outlined.TextFields
    ArticleButtons.Item.Back, ArticleButtons.Item.SidePair -> Icons.Outlined.ChevronLeft
    ArticleButtons.Item.Forward -> Icons.Outlined.ChevronRight
    ArticleButtons.Item.Up, ArticleButtons.Item.UpDown -> Icons.Outlined.KeyboardArrowUp
    ArticleButtons.Item.Down -> Icons.Outlined.KeyboardArrowDown
}

/** An item's icon, or both halves of a joined pair. */
@Composable
fun ItemIcons(item: ArticleButtons.Item, tint: Color = LocalContentColor.current) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(item.icon(), contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        when (item) {
            ArticleButtons.Item.SidePair -> Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            ArticleButtons.Item.UpDown -> Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            else -> {}
        }
    }
}

/**
 * Lede (owner, 21 Dec, bar-button-picker mock-ups A and B): the bar as a row of slots. Tap one to pick what goes there
 * (an item already in the bar swaps places), move it earlier or later, or take it out; + adds one. Each bar style keeps
 * its own buttons.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarButtonsEditor() {
    // Lede (owner, 21 Dec, bar-arrange B + C): every button in one list. The switch puts it in the bar or takes it out;
    // the handle drags it to another place. The buttons can also be held and dragged on the pinned sample bar above.
    val context = LocalContext.current
    ArticleButtons.init(context)
    val style = ArticleButtons.barStyle
    val list = ArticleButtons.itemsFor(style)
    val scheme = MaterialTheme.colorScheme
    val step = with(LocalDensity.current) { 56.dp.toPx() }
    Column(Modifier.fillMaxWidth()) {
        Text(
            "${ArticleButtons.weight(list)} of ${ArticleButtons.MOST} places used · hold a button on the bar above and drag it, or drag ≡ here",
            style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp),
        )
        val shown = list + ArticleButtons.Item.entries.filter { it !in list && (style == ArticleButtons.BarStyle.Sideways || it.name != "SidePair") }
        shown.forEach { item ->
            androidx.compose.runtime.key(item) {
                val on = item in list
                val fits = on || ArticleButtons.weight(list) + (if (item.pair) 2 else 1) <= ArticleButtons.MOST
                val flip = { if (on) ArticleButtons.put(context, style, ArticleButtons.itemsFor(style).indexOf(item), null) else if (fits) ArticleButtons.add(context, style, item) }
                Row(
                    Modifier.fillMaxWidth().clickable(enabled = fits) { flip() }.padding(horizontal = 24.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val ink = if (on) scheme.onSurface else scheme.onSurface.copy(alpha = if (fits) 0.7f else 0.38f)
                    Box(Modifier.width(52.dp), contentAlignment = Alignment.CenterStart) { ItemIcons(item, ink) }
                    Column(Modifier.weight(1f)) {
                        Text(item.label, style = MaterialTheme.typography.bodyLarge, color = ink)
                        if (!fits) Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_no_room_the_bar_is_full), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                    }
                    if (on) Icon(
                        Icons.Outlined.DragHandle,
                        contentDescription = "Drag to move ${item.said}",
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(end = 12.dp).size(28.dp).pointerInput(item, style) {
                            var acc = 0f
                            detectDragGestures(onDragStart = { acc = 0f }) { change, drag ->
                                change.consume()
                                acc += drag.y
                                val at = ArticleButtons.itemsFor(style).indexOf(item)
                                if (acc > step) { ArticleButtons.shift(context, style, at, 1); acc -= step }
                                else if (acc < -step) { ArticleButtons.shift(context, style, at, -1); acc += step }
                            }
                        },
                    )
                    RYSwitch(activated = on, enable = fits, label = item.label) { flip() }
                }
            }
        }
        Text(
            "‹ › slide the story sideways; ↑ ↓ move it up or down.",
            style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp, start = 24.dp),
        )
        // Lede (owner, 26 Dec, mock-up): it says what it puts back.
        BackToLede(stringResource(R.string.lede_t_back_to_lede_s_buttons), "Which buttons this bar has, and their order") { ArticleButtons.reset(context, style) }
    }
}

/** Lede (owner, 26 Dec, mock-up): a text button that puts something back to Lede's own, with a line under it that says what. */
@Composable
fun BackToLede(name: String, line: String, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().searchHighlight(name).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 24.dp, vertical = 8.dp),
    ) {
        Text(name, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Text(line, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * Lede (owner, 26 Dec, mock-up): a small still picture of [style]'s bar, for the three choices on Bar & buttons: its own
 * buttons in their order, rings round ↑ and ↓ as in the real bar.
 */
@Composable
internal fun MiniArticleBar(style: ArticleButtons.BarStyle, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val paper = BriefStyle.paper
    val shape = RoundedCornerShape(if (paper) 2.dp else if (BriefStyle.design == DesignStyle.Classic) 8.dp else 22.dp)
    Row(
        modifier.widthIn(max = 340.dp).fillMaxWidth().height(44.dp).clip(shape)
            .background(if (paper) Color.Transparent else scheme.surfaceContainer)
            .border(1.dp, if (paper) scheme.onSurface else scheme.outlineVariant, shape)
            .padding(horizontal = 6.dp)
            .clearAndSetSemantics { },
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ArticleButtons.itemsFor(style).forEach { item ->
            val ring = item.nav && !item.pair && style != ArticleButtons.BarStyle.Sideways
            Box(
                Modifier.then(if (ring) Modifier.size(24.dp).border(1.5.dp, scheme.onSurfaceVariant, CircleShape) else Modifier),
                contentAlignment = Alignment.Center,
            ) {
                if (item.pair) ItemIcons(item, scheme.onSurfaceVariant)
                else Icon(item.icon(), null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(barIconSize(item.icon()) * (if (ring) 0.72f else 0.82f)))
            }
        }
    }
}

/**
 * Lede (owner, 21 Dec): a sample of the article page's top bar for the Bar & buttons page: close on the left, then
 * read aloud, translate and share as they are switched on, and the ⋮ menu.
 */
@Composable
fun ArticleTopBarPreview(modifier: Modifier = Modifier, framed: Boolean = true) {
    val scheme = MaterialTheme.colorScheme
    val ink = scheme.onSurface
    Row(
        modifier
            .fillMaxWidth()
            .then(if (framed) Modifier.clip(RoundedCornerShape(Corner.Card)).background(scheme.surfaceContainerLow) else Modifier)
            .height(48.dp)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        @Composable fun i(v: ImageVector) =
            Icon(v, null, tint = ink, modifier = Modifier.size(22.dp))
        i(Icons.Outlined.Close)
        Spacer(Modifier.weight(1f))
        if (ArticleButtons.on(ArticleButtons.Button.ReadAloud)) i(Icons.Outlined.Headphones)
        if (ArticleButtons.on(ArticleButtons.Button.Translate)) i(Icons.Outlined.Translate)
        if (ArticleButtons.on(ArticleButtons.Button.Share)) i(Icons.Outlined.IosShare)
        i(Icons.Outlined.MoreVert)
    }
}
