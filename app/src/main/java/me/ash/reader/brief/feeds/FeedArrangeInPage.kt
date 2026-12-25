package me.ash.reader.brief.feeds

import me.ash.reader.brief.motion.dragWobble
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.HorizontalDivider
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DragIndicator
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.Button
import me.ash.reader.brief.ui.LedeFilterChip as FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import kotlinx.coroutines.launch
import me.ash.reader.domain.model.feed.Feed
import me.ash.reader.domain.model.group.Group
import me.ash.reader.domain.model.group.GroupWithFeed
import me.ash.reader.ui.component.FeedIcon
import me.ash.reader.ui.ext.collectAsStateValue
import me.ash.reader.brief.motion.GestureHaptics
import me.ash.reader.brief.ui.InWindowAlertDialog
import me.ash.reader.brief.ui.foldsOpen
import me.ash.reader.brief.ui.pickOne

/**
 * Lede (owner, 8 Dec 23:09): arranging by hand happens on the Feeds page itself, not in a pop-up. While
 * [FeedArrange.target] is set the page shows this in place of its list: the folders ("" as target), or
 * one folder's feeds (its id), each row with a ⋮⋮ handle to drag. Swiping a row to the left unfollows the
 * feed or deletes the folder, after asking; for a folder the question offers to keep its feeds (they move
 * to the default folder) or to unfollow them all. Done or Back leaves. Each move is saved at once and
 * switches that sort to Custom.
 *
 * Opened by holding a folder's arrow (open folder: its feeds; closed: the folders), and by choosing
 * Custom order in the sort menu or sheet.
 */
@Composable
fun FeedArrangeSection(groups: List<GroupWithFeed>, viewModel: FeedSortViewModel = hiltViewModel()) {
    val target = FeedArrange.target ?: return
    val folders = target.isEmpty()
    val current = if (folders) null else groups.firstOrNull { it.group.id == target } ?: groups.firstOrNull()
    val defaultId = remember { viewModel.defaultGroupId() }
    var askFeed by remember { mutableStateOf<Feed?>(null) }
    var askFolder by remember { mutableStateOf<GroupWithFeed?>(null) }
    BackHandler { FeedArrange.target = null }

    Column(Modifier.fillMaxWidth().padding(top = 20.dp)) {
        Row(Modifier.fillMaxWidth().padding(start = 26.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    if (folders) "Arrange folders" else "Arrange feeds",
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    "Hold ⋮⋮ and drag." + if (viewModel.canRemove) (if (folders) " Swipe left to delete a folder." else " Swipe left to unfollow.") else "",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Button(shape = me.ash.reader.brief.ui.ledeButtonShape(), onClick = { FeedArrange.target = null }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_done)) }
        }
        if (!folders && groups.size > 1) {
            // Which folder's feeds.
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = 22.dp, end = 16.dp, top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                groups.forEach { g ->
                    FilterChip(selected = g.group.id == current?.group?.id, onClick = { FeedArrange.target = g.group.id }, label = { Text(g.group.name, maxLines = 1) })
                }
            }
        }
        // Lede (owner, 14 Dec): empty folders are listed too (after the others), so they can be deleted here.
        val empty by viewModel.emptyFolders.collectAsState(initial = emptyList())
        val shownIds = groups.map { it.group.id }.toSet()
        val rows: List<ArrangeRow> =
            if (folders) (groups + empty.filter { it.group.id !in shownIds }).map { g -> ArrangeRow(g.group.id, g.group.name, g.feeds.sumOf { it.important }, removable = viewModel.canRemove && g.group.id != defaultId, group = g) }
            else current?.feeds.orEmpty().map { f -> ArrangeRow(f.id, f.name, f.important, removable = viewModel.canRemove, feed = f) }
        ArrangeRows(
            rows = rows,
            deleteLabel = if (folders) "Delete" else "Unfollow",
            onOrder = { ids -> if (folders) viewModel.orderGroups(ids) else current?.let { viewModel.orderFeeds(it.group.id, ids) } },
            onSwipe = { row -> if (row.feed != null) askFeed = row.feed else askFolder = row.group },
        )
        if (rows.isEmpty()) Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_nothing_here_to_arrange), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 26.dp, vertical = 16.dp))
    }

    askFeed?.let { feed ->
        InWindowAlertDialog(
            onDismissRequest = { askFeed = null },
            title = { Text("Unfollow ${feed.name}?") },
            text = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_its_articles_are_removed_from_this)) },
            confirmButton = { TextButton(onClick = { viewModel.unfollow(feed); askFeed = null }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_unfollow), color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { askFeed = null }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_cancel)) } },
        )
    }
    askFolder?.let { g ->
        val n = g.feeds.size
        val keepIn = groups.firstOrNull { it.group.id == defaultId && it.group.id != g.group.id }?.group ?: viewModel.defaultGroup()
        InWindowAlertDialog(
            onDismissRequest = { askFolder = null },
            title = { Text("Delete ${g.group.name}?") },
            text = {
                Column {
                    Text(if (n == 0) "The folder is empty." else "It has $n ${if (n == 1) "feed" else "feeds"}. What should happen to ${if (n == 1) "it" else "them"}?")
                    if (n > 0 && keepIn != null) {
                        TextButton(onClick = { viewModel.deleteGroup(g.group, keepFeedsIn = keepIn); askFolder = null }, modifier = Modifier.padding(top = 8.dp)) {
                            Text("Keep the ${if (n == 1) "feed" else "feeds"} (move to ${keepIn.name})")
                        }
                    }
                    TextButton(onClick = { viewModel.deleteGroup(g.group, keepFeedsIn = null); askFolder = null }) {
                        Text(if (n == 0) "Delete the folder" else "Unfollow ${if (n == 1) "it" else "all $n"} and delete", color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { askFolder = null }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_cancel)) } },
        )
    }
}

private class ArrangeRow(val id: String, val name: String, val count: Int, val removable: Boolean, val feed: Feed? = null, val group: GroupWithFeed? = null)

/** The rows: ⋮⋮ drags a row up or down (the list moves under the finger, each step saved); a swipe to the left asks to remove it. */
@Composable
private fun ArrangeRows(rows: List<ArrangeRow>, deleteLabel: String, onOrder: (List<String>) -> Unit, onSwipe: (ArrangeRow) -> Unit) {
    var dragging by remember { mutableStateOf<String?>(null) }
    var dragY by remember { mutableFloatStateOf(0f) }
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val rowHeight = with(density) { 56.dp.toPx() }
    val swipeAt = with(density) { 96.dp.toPx() }
    // The rows as arranged here, so the list moves at once; it follows the saved order whenever that changes.
    var order by remember(rows.map { it.id }) { mutableStateOf(rows) }
    val latest by rememberUpdatedState(order)
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        order.forEach { row ->
            androidx.compose.runtime.key(row.id) {
                val lifted = dragging == row.id
                val slide = remember { Animatable(0f) }
                Box(
                    Modifier.fillMaxWidth().height(56.dp).zIndex(if (lifted) 1f else 0f)
                        .offset { IntOffset(0, if (lifted) dragY.toInt() else 0) }
                        .then(if (lifted) Modifier.dragWobble() else Modifier) // Lede (9 Dec, #38): wobbles while dragged
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (slide.value < 0f) MaterialTheme.colorScheme.errorContainer else Color.Transparent),
                ) {
                    if (slide.value < 0f) Row(Modifier.align(Alignment.CenterEnd).padding(end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(deleteLabel, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onErrorContainer)
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(start = 6.dp).size(20.dp))
                    }
                    Row(
                        Modifier.fillMaxWidth().height(56.dp).offset { IntOffset(slide.value.toInt(), 0) }
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (lifted) MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.surface)
                            .then(
                                if (!row.removable) Modifier
                                else Modifier.pointerInput(row.id) {
                                    detectHorizontalDragGestures(
                                        onDragEnd = {
                                            val far = slide.value < -swipeAt
                                            scope.launch { slide.animateTo(0f) }
                                            if (far) { haptic.performHapticFeedback(HapticFeedbackType.LongPress); onSwipe(row) }
                                        },
                                        onDragCancel = { scope.launch { slide.animateTo(0f) } },
                                    ) { change, amount ->
                                        change.consume()
                                        scope.launch { slide.snapTo((slide.value + amount).coerceIn(-swipeAt * 1.6f, 0f)) }
                                    }
                                },
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.padding(start = 12.dp).size(32.dp), contentAlignment = Alignment.Center) {
                            if (row.feed != null) FeedIcon(feedName = row.feed.name, iconUrl = row.feed.icon, size = 24.dp)
                            else Icon(Icons.Outlined.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
                        }
                        Text(row.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 12.dp))
                        if (row.count > 0) Text(row.count.toString(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Icon(
                            Icons.Outlined.DragIndicator,
                            contentDescription = "Drag to move ${row.name}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp).size(24.dp).pointerInput(row.id) {
                                detectDragGestures(
                                    onDragStart = { dragging = row.id; dragY = 0f; haptic.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate) },
                                    onDragEnd = { dragging = null; dragY = 0f },
                                    onDragCancel = { dragging = null; dragY = 0f },
                                ) { change, amount ->
                                    change.consume()
                                    dragY += amount.y
                                    GestureHaptics.hum(kotlin.math.abs(amount.y) / 40f) // Lede (#38): a hum while it moves
                                    val i = latest.indexOfFirst { it.id == row.id }
                                    if (i < 0) return@detectDragGestures
                                    val to = when {
                                        dragY > rowHeight * 0.6f && i < latest.lastIndex -> i + 1
                                        dragY < -rowHeight * 0.6f && i > 0 -> i - 1
                                        else -> i
                                    }
                                    if (to != i) {
                                        val next = latest.toMutableList().also { it.add(to, it.removeAt(i)) }
                                        order = next
                                        onOrder(next.map { it.id })
                                        dragY -= if (to > i) rowHeight else -rowHeight
                                        haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

/**
 * Lede (owner, 8 Dec 23:57, mock-up A): the sort settings open in the Feeds page itself, under the
 * "Feeds" heading (hold the expand-all button); it was a two-level drop-down for an hour. Two lines,
 * Folders and Feeds in folders, each showing its order; tapping a line opens its orders as pills in
 * place. Custom order goes straight to arranging on the page. Back closes an open line, then the panel.
 */
@Composable
fun FeedSortPanel(visible: Boolean, groups: List<GroupWithFeed>, onClose: () -> Unit, viewModel: FeedSortViewModel = hiltViewModel()) {
    val settings = viewModel.settings.collectAsStateValue()
    var opened by remember(visible) { mutableStateOf<Boolean?>(null) } // null: both lines closed; false: Folders; true: Feeds
    BackHandler(enabled = visible) { if (opened != null) opened = null else onClose() }
    AnimatedVisibility(visible, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
        val scheme = MaterialTheme.colorScheme
        val paper = BriefStyle.paper
        val classic = !paper && BriefStyle.design == DesignStyle.Classic
        val shape = RoundedCornerShape(if (paper) 6.dp else if (classic) 12.dp else 18.dp)
        Column(
            Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp).fillMaxWidth().clip(shape)
                .background(if (paper || classic) Color.Transparent else scheme.surfaceContainerLow)
                .border(1.dp, if (paper) scheme.onSurface else scheme.primary, shape),
        ) {
            listOf(false, true).forEach { feeds ->
                if (feeds) HorizontalDivider(color = if (paper) scheme.onSurface.copy(alpha = 0.4f) else scheme.outlineVariant)
                SortPanelLine(
                    title = if (feeds) "Feeds in folders" else "Folders",
                    selected = (if (feeds) settings.feedMode else settings.groupMode).normalized,
                    feeds = feeds,
                    open = opened == feeds,
                    onToggle = { opened = if (opened == feeds) null else feeds },
                ) { m ->
                    if (feeds) viewModel.setFeedMode(m) else viewModel.setGroupMode(m)
                    if (m == SortMode.Custom) {
                        FeedArrange.target = if (feeds) groups.firstOrNull()?.group?.id else ""
                        onClose()
                    } else opened = null
                }
            }
            // Lede (owner, 10 Dec): AI sorts feeds into folders (AiFolderSortUi.kt).
            HorizontalDivider(color = if (paper) scheme.onSurface.copy(alpha = 0.4f) else scheme.outlineVariant)
            AiSortSection(groups)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SortPanelLine(title: String, selected: SortMode, feeds: Boolean, open: Boolean, onToggle: () -> Unit, onPick: (SortMode) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val paper = BriefStyle.paper
    val classic = !paper && BriefStyle.design == DesignStyle.Classic
    val haptic = LocalHapticFeedback.current
    val accent = if (paper) scheme.onSurface else scheme.primary
    Row(Modifier.fillMaxWidth().clickable(onClick = onToggle).foldsOpen(open, onToggle).padding(start = 16.dp, end = 12.dp).height(48.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(feedSortName(selected), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = accent, maxLines = 1)
        Icon(if (open) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown, contentDescription = null, tint = accent, modifier = Modifier.padding(start = 4.dp).size(20.dp))
    }
    AnimatedVisibility(open, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
        val modes = listOf(SortMode.Default, SortMode.NameAsc, SortMode.NameDesc, SortMode.MostUnread, SortMode.FewestUnread) +
            (if (feeds) listOf(SortMode.Quiet) else emptyList()) + SortMode.Custom
        val pill = RoundedCornerShape(if (paper) 4.dp else if (classic) 10.dp else 17.dp)
        FlowRow(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, bottom = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            modes.forEach { m ->
                val on = m == selected
                Row(
                    Modifier.height(34.dp).clip(pill).background(if (on) accent else Color.Transparent)
                        .border(1.dp, if (on) accent else if (paper) scheme.onSurface.copy(alpha = 0.55f) else scheme.outlineVariant, pill)
                        .pickOne(on) {
                            if (!on || m == SortMode.Custom) { haptic.performHapticFeedback(HapticFeedbackType.SegmentTick); onPick(m) } else onToggle()
                        }.padding(horizontal = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val ink = if (on) (if (paper) scheme.surface else scheme.onPrimary) else scheme.onSurface
                    if (m == SortMode.Custom) Icon(Icons.Outlined.DragIndicator, contentDescription = null, tint = ink, modifier = Modifier.padding(end = 4.dp).size(16.dp))
                    Text(feedSortName(m), style = MaterialTheme.typography.labelLarge, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium, color = ink, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}
