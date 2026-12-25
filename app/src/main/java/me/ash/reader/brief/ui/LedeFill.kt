package me.ash.reader.brief.ui

import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.automirrored.outlined.FormatAlignLeft
import androidx.compose.material.icons.outlined.ImageSearch
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Pinch
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.SwipeUp
import androidx.compose.material.icons.outlined.VerticalAlignTop
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.platform.LocalContext
import me.ash.reader.brief.media.PictureFinder
import me.ash.reader.brief.search.SettingsSearch
import me.ash.reader.brief.search.searchHighlight
import me.ash.reader.brief.ui.style.BriefLook
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle

/*
 * Lede (owner, 6 Dec evening): pages that fill the screen. "No scrolling, but no empty space either":
 * a page's parts are laid out top to bottom; when they need less than the screen, the spare height
 * goes to one part chosen to grow (a preview, the layout tiles) or, with none chosen, is shared out
 * evenly between the parts. Only a page that doesn't fit scrolls.
 */

/**
 * Lays out [content]'s children top to bottom, [gap] apart, filling at least the available height.
 * The child at [grow] takes the spare height (at least [growMin]); with no [grow], the spare height
 * is shared between the gaps, at most [maxExtraGap] each (so a nearly empty page doesn't spread out
 * thin; whatever is left stays at the bottom).
 */
@Composable
fun LedeFillColumn(
    modifier: Modifier = Modifier,
    gap: Dp = 8.dp,
    grow: Int = -1,
    growMin: Dp = 0.dp,
    maxExtraGap: Dp = 28.dp,
    content: @Composable () -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val full = if (constraints.hasBoundedHeight) constraints.maxHeight else 0
        Layout(content, Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) { measurables, c ->
            val w = c.maxWidth
            val g = gap.roundToPx()
            val loose = Constraints(minWidth = 0, maxWidth = w, minHeight = 0, maxHeight = Constraints.Infinity)
            val placeables = arrayOfNulls<Placeable>(measurables.size)
            var used = 0
            measurables.forEachIndexed { i, m ->
                if (i != grow) { val p = m.measure(loose); placeables[i] = p; used += p.height }
            }
            val gaps = g * (measurables.size - 1).coerceAtLeast(0)
            if (grow in measurables.indices) {
                val h = max(growMin.roundToPx(), full - used - gaps)
                val p = measurables[grow].measure(Constraints(minWidth = 0, maxWidth = w, minHeight = h, maxHeight = h))
                placeables[grow] = p
                used += p.height
            }
            val extra = if (grow !in measurables.indices && measurables.size > 1) {
                ((full - used - gaps).coerceAtLeast(0) / (measurables.size - 1)).coerceAtMost(maxExtraGap.roundToPx())
            } else 0
            val total = max(full, used + gaps + extra * (measurables.size - 1).coerceAtLeast(0))
            layout(w, total) {
                var y = 0
                placeables.forEach { p -> p?.let { it.place(0, y); y += it.height + g + extra } }
            }
        }
    }
}

/** The parts of a settings page, collected with the same calls a lazy list takes (item, stickyHeader, items). */
class LedePageScope {
    internal val header = mutableListOf<@Composable () -> Unit>()
    internal val parts = mutableListOf<@Composable () -> Unit>()
    fun item(key: Any? = null, contentType: Any? = null, content: @Composable () -> Unit) { parts += content }
    fun stickyHeader(key: Any? = null, contentType: Any? = null, content: @Composable () -> Unit) { header += content }
    /** Lede (owner, 26 Dec): a pinned preview with a small handle that folds it away; [page] is the name its state is kept under. */
    fun preview(page: String, content: @Composable () -> Unit) { header += { FoldingPreview(page) { content() } } }
    fun <T> items(list: List<T>, key: ((T) -> Any)? = null, content: @Composable (T) -> Unit) { list.forEach { t -> parts += { content(t) } } }
    fun items(count: Int, key: ((Int) -> Any)? = null, content: @Composable (Int) -> Unit) { repeat(count) { i -> parts += { content(i) } } }
}

/**
 * A settings page that fills the screen (in place of a scrolling list): the sticky header (a preview)
 * stays at the top, the rest fills the height below it and scrolls only if it doesn't fit.
 */
@Composable
fun LedeSettingsPage(grow: Int = -1, growMin: Dp = 0.dp, gap: Dp = 4.dp, content: LedePageScope.() -> Unit) {
    val scope = LedePageScope().apply(content)
    // Lede (26 Dec): all rows are here from the start, so a setting that hasn't shown up after a moment isn't on this page now.
    val wanted = SettingsSearch.target
    androidx.compose.runtime.LaunchedEffect(wanted) {
        if (wanted == null) return@LaunchedEffect
        kotlinx.coroutines.delay(1200)
        if (SettingsSearch.target == wanted && !SettingsSearch.found) SettingsSearch.notHere()
    }
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.navigationBars)) {
        // The title is the first part; a sticky preview comes after it, then the rest.
        val title = scope.parts.firstOrNull()
        if (scope.header.isNotEmpty()) {
            title?.invoke()
            scope.header.forEach { it() }
            LedeFillColumn(Modifier.weight(1f), gap = gap, grow = grow, growMin = growMin) { scope.parts.drop(1).forEach { it() } }
        } else {
            LedeFillColumn(Modifier.weight(1f), gap = gap, grow = grow, growMin = growMin) { scope.parts.forEach { it() } }
        }
    }
}

/**
 * A group of related settings folded into one row: its icon, name and a summary of the current
 * choices; tapping opens the settings in place. Opens by itself when the settings search picks one of
 * [keys] (the titles of the rows inside).
 */
@Composable
fun LedeFold(
    icon: ImageVector,
    title: String,
    summary: String,
    modifier: Modifier = Modifier,
    keys: List<String> = emptyList(),
    startOpen: Boolean = false,
    tint: Color = MaterialTheme.colorScheme.primary,
    content: @Composable ColumnScope.() -> Unit,
) {
    var open by rememberSaveable(title) { mutableStateOf(startOpen) }
    val target = SettingsSearch.target
    if (target != null && target in keys) open = true
    val (fill, border) = lookCardFill()
    val scheme = MaterialTheme.colorScheme
    // Lede (owner, 8 Dec): the fold's header matches the settings rows everywhere: the same 16 sp
    // title, the same icon tile for the design (tonal tile in Expressive, a plain icon in Classic).
    // Classic draws no cards (like every other Classic settings page): plain rows with a divider.
    val classic = BriefStyle.design == DesignStyle.Classic || BriefStyle.paper
    Surface(
        color = if (classic) Color.Transparent else if (open) scheme.secondaryContainer.copy(alpha = 0.45f) else fill,
        border = if (classic) null else border,
        shape = RoundedCornerShape(if (classic) 0.dp else Corner.Card),
        modifier = modifier.fillMaxWidth().padding(horizontal = if (classic) 0.dp else 16.dp),
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().searchHighlight(title).clickable { open = !open }.padding(start = if (classic) 24.dp else 20.dp, end = 16.dp, top = 14.dp, bottom = 14.dp),
            ) {
                SettingIconTile(icon, null, Modifier.padding(end = if (classic) 24.dp else 16.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.rowTitle)
                    if (summary.isNotBlank()) Text(
                        summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, contentDescription = if (open) "Fold" else "Open", tint = scheme.onSurfaceVariant)
            }
            AnimatedVisibility(
                visible = open,
                enter = expandVertically(tween(LedeDuration.Standard, easing = FastOutSlowInEasing)) + fadeIn(tween(LedeDuration.Quick, delayMillis = 60)),
                exit = shrinkVertically(tween(LedeDuration.Standard, easing = FastOutSlowInEasing)) + fadeOut(tween(LedeDuration.Quick)),
            ) {
                Column(Modifier.fillMaxWidth().padding(bottom = 8.dp)) { content() }
            }
            if (classic) HorizontalDivider(Modifier.padding(start = 72.dp), color = scheme.outlineVariant.copy(alpha = 0.6f))
        }
    }
}

/** One tile of a [LedeTileGrid]: icon, name and (optionally) a short line; a tile can be on or off. */
class LedeTile(
    val icon: ImageVector,
    val title: String,
    val desc: String = "",
    val on: Boolean? = null,
    val onClick: () -> Unit,
)

/** Tiles in even columns across the width (the owner's "icons instead of thin pills", 6 Dec evening). */
@Composable
fun LedeTileGrid(tiles: List<LedeTile>, columns: Int = 3, modifier: Modifier = Modifier, tileHeight: Dp? = null) {
    val scheme = MaterialTheme.colorScheme
    val (fill, _) = lookCardFill()
    Column(modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        tiles.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { t ->
                    val on = t.on == true
                    Surface(
                        // Lede (owner, 9 Dec): the shared selected look (Selected.kt); off tiles that can be on get a hairline
                        color = if (t.on == null) fill else SelectedLook.fill(on),
                        border = if (t.on == null) null else BorderStroke(if (on) SelectedLook.Ring else SelectedLook.Hairline, SelectedLook.ring(on)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).then(if (tileHeight != null) Modifier.height(tileHeight) else Modifier)
                            .then(if (t.on == null) Modifier else Modifier.semantics { selected = on }),
                        onClick = t.onClick,
                    ) {
                        Column(Modifier.padding(horizontal = 10.dp, vertical = 9.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(t.icon, contentDescription = null, tint = if (on) SelectedLook.content(true) else scheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(7.dp))
                                Text(t.title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = SelectedLook.weight(on)), maxLines = 2, color = SelectedLook.content(on))
                            }
                            if (t.desc.isNotBlank()) Text(
                                t.desc,
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                                maxLines = 2,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                    }
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}


/**
 * Lede (owner, 6 Dec evening): List defaults' list switches as tiles, each with a few words: the
 * ones Read You keeps in its preferences come in from the page; Lede's own are read here.
 */
@Composable
fun ListBehaviourTiles(
    stickyDate: Boolean, onStickyDate: () -> Unit,
    greyOut: Boolean, greyOutDesc: String, onGreyOut: () -> Unit,
    oldestFirst: Boolean, onOldestFirst: () -> Unit,
    pullUp: Boolean, pullUpDesc: String, onPullUp: () -> Unit,
) {
    val context = LocalContext.current
    val look = BriefLook
    var findPictures by androidx.compose.runtime.remember { mutableStateOf(PictureFinder.enabled(context)) }
    LedeTileGrid(columns = 3, tiles = listOf(
        LedeTile(Icons.Outlined.VisibilityOff, "Grey out read", greyOutDesc, greyOut, onGreyOut),
        LedeTile(Icons.Outlined.SwapVert, "Oldest first", "Unread stories, oldest at the top", oldestFirst, onOldestFirst),
        LedeTile(Icons.Outlined.VerticalAlignTop, "Sticky date", "The day stays at the top", stickyDate, onStickyDate),
        LedeTile(Icons.Outlined.SwipeUp, "Pull up", pullUpDesc, pullUp, onPullUp),
        LedeTile(Icons.Outlined.ImageSearch, "Find pictures", "From the story's page, on Wi-Fi", findPictures) {
            findPictures = !findPictures; PictureFinder.setEnabled(context, findPictures)
        },
        LedeTile(Icons.AutoMirrored.Outlined.FormatAlignLeft, "Picture left", "Before the title in Magazine", look.imageLeft) { look.setImageLeft(context, !look.imageLeft) },
        LedeTile(Icons.Outlined.ContentCut, "Shorten titles", "Cut the site's name off", look.shortenTitles) { look.setShortenTitles(context, !look.shortenTitles) },
        LedeTile(Icons.Outlined.Layers, "Group similar", "Alike stories in one strip", look.groupSimilar) { look.setGroupSimilar(context, !look.groupSimilar) },
        LedeTile(Icons.Outlined.Pinch, "Pinch to resize", "Two fingers change the list", look.pinchResize) { look.setPinchResize(context, !look.pinchResize) },
    ))
}
