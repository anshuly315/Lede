@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package me.ash.reader.brief.feeds

import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.DragIndicator
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Title
import androidx.compose.material3.ripple
import me.ash.reader.brief.ui.rememberPressFeel
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.zIndex
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import me.ash.reader.R
import me.ash.reader.ui.ext.getDefaultGroupId
import kotlinx.coroutines.launch
import me.ash.reader.brief.feeds.FeedOrdering
import me.ash.reader.brief.feeds.OrderSettings
import me.ash.reader.brief.feeds.SortMode

/** How groups and feeds are sorted, for the sort sheet on the Feeds page. */
@HiltViewModel
class FeedSortViewModel @Inject constructor(
    private val feedOrdering: FeedOrdering,
    groupsUseCase: me.ash.reader.domain.data.GroupWithFeedsListUseCase, // Lede: for arranging a custom order
    private val rssService: me.ash.reader.domain.service.RssService, // Lede (8 Dec): unfollowing and deleting while arranging
    private val accountService: me.ash.reader.domain.service.AccountService,
    @me.ash.reader.infrastructure.di.ApplicationScope private val applicationScope: kotlinx.coroutines.CoroutineScope,
) : ViewModel() {

    // ---- Lede (owner, 8 Dec 23:09): arranging on the Feeds page (FeedArrangeInPage.kt) ----

    /** False on accounts whose server cannot remove feeds from the phone (Fever). */
    val canRemove: Boolean get() = rssService.get().deleteSubscription

    fun defaultGroupId(): String = accountService.getCurrentAccountId().getDefaultGroupId()

    /** The default folder, for "keep the feeds", when the list on screen does not show it. */
    fun defaultGroup(): me.ash.reader.domain.model.group.Group? = groups.value.firstOrNull { it.group.id == defaultGroupId() }?.group

    /** The order of the folders as dragged ([ids] as shown; anything not shown keeps its place after them). */
    fun orderGroups(ids: List<String>) = feedOrdering.setGroupOrder(merge(ids, feedOrdering.settings().groupOrder))

    fun orderFeeds(groupId: String, ids: List<String>) =
        feedOrdering.setFeedOrder(groupId, merge(ids, feedOrdering.settings().feedOrder[groupId].orEmpty()))

    fun unfollow(feed: me.ash.reader.domain.model.feed.Feed) {
        applicationScope.launch(kotlinx.coroutines.Dispatchers.IO) { runCatching { rssService.get().deleteFeed(feed) } }
    }

    /** Deletes [group]; with [keepFeedsIn] its feeds move there first, otherwise they are unfollowed with it. */
    fun deleteGroup(group: me.ash.reader.domain.model.group.Group, keepFeedsIn: me.ash.reader.domain.model.group.Group?) {
        applicationScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                if (keepFeedsIn != null) rssService.get().groupMoveToTargetGroup(group, keepFeedsIn)
                rssService.get().deleteGroup(group)
            }
        }
    }

    /** Lede: the groups and feeds as the Feeds page shows them. */
    val groups: StateFlow<List<me.ash.reader.domain.model.group.GroupWithFeed>> = groupsUseCase.groupWithFeedListFlow

    /** Lede: [ids] first, then anything saved before that isn't on screen now, so nothing loses its place. */
    private fun merge(ids: List<String>, before: List<String>) = ids + before.filter { it !in ids }

    fun moveGroup(from: Int, to: Int) {
        val ids = groups.value.map { it.group.id }.toMutableList()
        if (from !in ids.indices || to !in ids.indices) return
        ids.add(to, ids.removeAt(from))
        feedOrdering.setGroupOrder(merge(ids, feedOrdering.settings().groupOrder))
    }

    fun moveFeed(groupId: String, from: Int, to: Int) {
        val ids = groups.value.firstOrNull { it.group.id == groupId }?.feeds?.map { it.id }?.toMutableList() ?: return
        if (from !in ids.indices || to !in ids.indices) return
        ids.add(to, ids.removeAt(from))
        feedOrdering.setFeedOrder(groupId, merge(ids, feedOrdering.settings().feedOrder[groupId].orEmpty()))
    }

    val settings: StateFlow<OrderSettings> =
        feedOrdering.version
            .map { feedOrdering.settings() }
            .stateIn(viewModelScope, SharingStarted.Eagerly, feedOrdering.settings())

    fun setGroupMode(mode: SortMode) = feedOrdering.update { it.copy(groupMode = mode) }

    fun setFeedMode(mode: SortMode) = feedOrdering.update { it.copy(feedMode = mode) }
}

/** The three ways to sort in the sheet; Name and Unread each have two directions. */
private enum class SortKind(val icon: ImageVector, val label: Int) {
    Default(Icons.Outlined.History, R.string.sort_default),
    Name(Icons.Outlined.Title, R.string.sort_name),
    Count(Icons.Outlined.BarChart, R.string.sort_count),
    Custom(Icons.Outlined.DragIndicator, R.string.sort_custom); // Lede

    companion object {
        fun of(mode: SortMode): SortKind =
            when (mode.normalized) {
                SortMode.NameAsc,
                SortMode.NameDesc -> Name
                SortMode.MostUnread,
                SortMode.FewestUnread -> Count
                SortMode.Custom -> Custom
                else -> Default
            }
    }
}

/**
 * The sort sheet, in the style of Material 3 Expressive pickers: for groups and for the feeds inside
 * them, three big tonal tiles (Default, Name, Unread), the chosen one filled with the accent
 * color and its corners morphing rounder, and under Name or Unread a connected button for the
 * direction. Changes apply to the list behind the sheet right away. Default is the order the groups
 * and feeds were added in.
 */
/**
 * Lede (owner, 8 Dec): the Feeds page arranges by hand while this is set: "" for the folders, otherwise that
 * folder's feeds (its id). Set by holding a folder's arrow and by choosing Custom order; see FeedArrangeInPage.kt.
 */
object FeedArrange {
    var target by androidx.compose.runtime.mutableStateOf<String?>(null)
}

/**
 * Lede (owner, 8 Dec): a small sheet, two lines: Groups and Feeds inside groups, each with a drop-down
 * menu of orders (it was a tall sheet of tiles). Custom shows Arrange beside it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedSortSheet(
    visible: Boolean,
    settings: OrderSettings,
    onDismiss: () -> Unit,
    onGroupMode: (SortMode) -> Unit,
    onFeedMode: (SortMode) -> Unit,
    onArrangeGroups: (() -> Unit)? = null,
    onArrangeFeeds: (() -> Unit)? = null,
) {
    if (!visible) return
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 24.dp).navigationBarsPadding().padding(bottom = 12.dp)) {
            Text(stringResource(R.string.sort_title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            SortLine(stringResource(R.string.sort_groups), settings.groupMode, feeds = false, onGroupMode, onArrangeGroups)
            SortLine(stringResource(R.string.sort_feeds), settings.feedMode, feeds = true, onFeedMode, onArrangeFeeds)
        }
    }
}

/** The name of an order, as the sort menu and sheet show it. */
fun feedSortName(mode: SortMode) = sortName(mode)

private fun sortName(mode: SortMode) = when (mode.normalized) {
    SortMode.NameAsc -> "Name, A–Z"
    SortMode.NameDesc -> "Name, Z–A"
    SortMode.MostUnread -> "Most unread first"
    SortMode.FewestUnread -> "Fewest unread first"
    SortMode.Custom -> "Custom order"
    SortMode.Quiet -> "Rarely posts first"
    else -> "As added"
}

@Composable
private fun SortLine(title: String, selected: SortMode, feeds: Boolean, onSelect: (SortMode) -> Unit, onArrange: (() -> Unit)?) {
    val haptic = LocalHapticFeedback.current
    var open by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(top = 6.dp).height(48.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        if (selected.normalized == SortMode.Custom && onArrange != null) {
            androidx.compose.material3.TextButton(onClick = onArrange) {
                Icon(Icons.Outlined.DragIndicator, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(stringResource(R.string.sort_arrange), modifier = Modifier.padding(start = 4.dp))
            }
        }
        Box {
            Row(
                Modifier.clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest).clickable { open = true }.padding(start = 12.dp, end = 6.dp).height(36.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            ) {
                Text(sortName(selected), style = MaterialTheme.typography.labelLarge)
                Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(20.dp))
            }
            me.ash.reader.brief.ui.BriefDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                val modes = listOf(SortMode.Default, SortMode.NameAsc, SortMode.NameDesc, SortMode.MostUnread, SortMode.FewestUnread) +
                    (if (feeds) listOf(SortMode.Quiet) else emptyList()) + SortMode.Custom
                modes.forEach { m ->
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text(sortName(m), fontWeight = if (m == selected.normalized) androidx.compose.ui.text.font.FontWeight.SemiBold else null) },
                        onClick = {
                            open = false
                            if (m != selected.normalized) { haptic.performHapticFeedback(HapticFeedbackType.SegmentTick); onSelect(m) }
                            if (m == SortMode.Custom) onArrange?.invoke()
                        },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SortSection(title: String, selected: SortMode, onSelect: (SortMode) -> Unit, onArrange: (() -> Unit)? = null) {
    val haptic = LocalHapticFeedback.current
    val kind = SortKind.of(selected)
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(10.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        SortKind.entries.forEach { tile ->
            SortTile(
                kind = tile,
                selected = tile == kind,
                onClick = {
                    if (tile != kind) {
                        haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        onSelect(
                            when (tile) {
                                SortKind.Default -> SortMode.Default
                                SortKind.Name -> SortMode.NameAsc
                                SortKind.Count -> SortMode.MostUnread
                                SortKind.Custom -> SortMode.Custom
                            }
                        )
                    }
                },
            )
        }
    }
    // The direction, for Name and Unread: a connected two-part button that slides in under them.
    // Lede: Custom opens the arranging list.
    AnimatedVisibility(
        visible = kind == SortKind.Custom,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
    ) {
        androidx.compose.material3.FilledTonalButton(
            onClick = { onArrange?.invoke() },
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        ) {
            Icon(Icons.Outlined.DragIndicator, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(8.dp))
            Text(stringResource(R.string.sort_arrange))
        }
    }
    AnimatedVisibility(
        visible = kind == SortKind.Name || kind == SortKind.Count,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
    ) {
        val options =
            if (kind == SortKind.Count) {
                listOf(
                    Triple(SortMode.MostUnread, Icons.Outlined.KeyboardArrowDown, R.string.sort_most_first),
                    Triple(SortMode.FewestUnread, Icons.Outlined.KeyboardArrowUp, R.string.sort_fewest_first),
                )
            } else {
                listOf(
                    Triple(SortMode.NameAsc, Icons.Outlined.KeyboardArrowUp, R.string.sort_name_asc),
                    Triple(SortMode.NameDesc, Icons.Outlined.KeyboardArrowDown, R.string.sort_name_desc),
                )
            }
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
            options.forEachIndexed { index, (mode, icon, label) ->
                SegmentedButton(
                    selected = selected.normalized == mode,
                    onClick = {
                        if (selected.normalized != mode) {
                            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            onSelect(mode)
                        }
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                    modifier = Modifier.height(40.dp),
                    icon = { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp)) },
                ) {
                    Text(stringResource(label), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

/** A big rounded-square tile with an icon, its label under it. The chosen one is filled and becomes a circle. */
@Composable
private fun SortTile(kind: SortKind, selected: Boolean, onClick: () -> Unit) {
    val spatial = MaterialTheme.motionScheme.fastSpatialSpec<Dp>()
    val effects = MaterialTheme.motionScheme.fastEffectsSpec<Color>()
    // 30 dp is half the tile's size: the chosen tile morphs into a circle.
    val corner by animateDpAsState(if (selected) 30.dp else 16.dp, spatial, label = "tileCorner")
    val container by
        animateColorAsState(
            if (selected) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceContainerHigh,
            effects,
            label = "tileColor",
        )
    val content by
        animateColorAsState(
            if (selected) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onSurfaceVariant,
            effects,
            label = "tileContent",
        )
    val labelColor by
        animateColorAsState(
            if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
            effects,
            label = "tileLabel",
        )
    // Triage's press, the squeeze and spring only: the chosen tile already becomes a circle.
    val press = rememberPressFeel(rest = 0.dp, held = 0.dp)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier =
                with(press) { Modifier.squeeze() }
                    .size(60.dp)
                    .clip(RoundedCornerShape(corner))
                    .background(container)
                    .selectable(
                        selected = selected,
                        interactionSource = press.interaction,
                        indication = ripple(),
                        role = Role.RadioButton,
                        onClick = onClick,
                    ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                kind.icon,
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(26.dp),
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(kind.label),
            style = MaterialTheme.typography.labelLarge,
            color = labelColor,
        )
    }
}


/**
 * Lede: the custom order: hold ⋮⋮ and drag a row up or down (like Your AI actions). [groupId] null
 * arranges the groups; otherwise that group's feeds. Each move is saved at once.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArrangeSheet(
    title: String,
    names: List<String>,
    onMove: (Int, Int) -> Unit,
    onDismiss: () -> Unit,
    header: (@Composable () -> Unit)? = null,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = me.ash.reader.brief.ui.rememberFullSheetState()) {
        Column(Modifier.padding(horizontal = 24.dp).navigationBarsPadding().verticalScroll(rememberScrollState())) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(
                stringResource(R.string.sort_arrange_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
            )
            header?.invoke()
            DragList(names, onMove)
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun DragList(names: List<String>, onMove: (Int, Int) -> Unit) {
    var dragging by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(-1) }
    var dragY by androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    val haptic = LocalHapticFeedback.current
    val rowHeight = with(androidx.compose.ui.platform.LocalDensity.current) { 56.dp.toPx() }
    // Lede: the rows as arranged locally, so the list moves under the finger before the save comes back.
    var order by androidx.compose.runtime.remember(names) { androidx.compose.runtime.mutableStateOf(names) }
    val latestOrder by androidx.compose.runtime.rememberUpdatedState(order)
    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
        order.forEachIndexed { index, name ->
            val lifted = dragging == index
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().height(56.dp)
                    .androidxZ(if (lifted) 1f else 0f)
                    .offset { androidx.compose.ui.unit.IntOffset(0, if (lifted) dragY.toInt() else 0) }
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (lifted) MaterialTheme.colorScheme.surfaceContainerHighest else Color.Transparent),
            ) {
                Text(name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, modifier = Modifier.weight(1f).padding(start = 12.dp))
                Icon(
                    Icons.Outlined.DragIndicator,
                    contentDescription = stringResource(R.string.sort_arrange),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp).size(24.dp).pointerInput(Unit) { // the row slot stays put; the drag follows [dragging]
                        detectDragGestures(
                            onDragStart = { dragging = index; dragY = 0f; haptic.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate) },
                            onDragEnd = { dragging = -1; dragY = 0f },
                            onDragCancel = { dragging = -1; dragY = 0f },
                        ) { change, amount ->
                            change.consume()
                            dragY += amount.y
                            val i = dragging
                            if (i < 0) return@detectDragGestures
                            val to = when {
                                dragY > rowHeight * 0.6f && i < latestOrder.lastIndex -> i + 1
                                dragY < -rowHeight * 0.6f && i > 0 -> i - 1
                                else -> i
                            }
                            if (to != i) {
                                order = latestOrder.toMutableList().also { it.add(to, it.removeAt(i)) }
                                onMove(i, to)
                                dragging = to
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

private fun Modifier.androidxZ(z: Float): Modifier = this.then(Modifier.zIndex(z))
