package me.ash.reader.ui.page.home.feeds

import me.ash.reader.brief.feeds.groupRowColour
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material3.Badge // Brief You
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.draw.drawBehind
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.border
import androidx.compose.ui.unit.sp // Brief You
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import me.ash.reader.R
import me.ash.reader.domain.model.group.Group
import me.ash.reader.domain.model.group.GroupWithFeed
import me.ash.reader.ui.page.home.feeds.drawer.group.GroupOptionViewModel
import me.ash.reader.ui.theme.Shape32
import me.ash.reader.ui.theme.ShapeTop32
import me.ash.reader.brief.ui.rowTitle // Brief You (Lede): design system type role

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun GroupItem(
    group: Group,
    isExpanded: () -> Boolean,
    groupOptionViewModel: GroupOptionViewModel = hiltViewModel(),
    onExpanded: () -> Unit = {},
    onLongClick: () -> Unit = {},
    count: Int = 0, // Brief You: the group's unread (or all/starred) count, next to its arrow
    feeds: List<me.ash.reader.domain.model.feed.Feed> = emptyList(), // Lede (owner, 14 Dec): for Roomy's "N feeds" line and the feed icons step
    groupOnClick: () -> Unit = {},
) {
    val view = LocalView.current

    // Brief You: no ripple box on a pressed group (it drew a translucent border); the tile tints instead.
    val pressSource = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val groupPressed by pressSource.collectIsPressedAsState()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                interactionSource = pressSource,
                indication = null,
                onClick = {
                    groupOnClick()
                },
                onLongClick = {
                    groupOptionViewModel.fetchGroup(groupId = group.id)
                    onLongClick()
                }
            )
            .background(if (me.ash.reader.brief.ui.style.BriefStyle.design == me.ash.reader.brief.ui.style.DesignStyle.Classic || me.ash.reader.brief.ui.style.BriefStyle.paper) androidx.compose.ui.graphics.Color.Transparent
                else if (me.ash.reader.brief.ui.style.BriefStyle.glass) MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f) // Lede: frosted with glass
                else MaterialTheme.colorScheme.surfaceContainerHigh) // Brief You: the group's row in the joined list (plain in Classic and E-ink)
            .groupRowColour(group.id) // Lede (owner, 13 Dec): side line and soft tint
            .drawBehind { if (groupPressed) drawRect(androidx.compose.ui.graphics.Color.Gray.copy(alpha = me.ash.reader.brief.ui.LedeAlpha.Hairline)) } // Brief You
            .padding(vertical = me.ash.reader.brief.ui.FeedDensity.groupPad) // Brief You: was 22 above and below; Lede (9 Dec): pinch density
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Lede: Smart RSS's layout: the expand arrow in a dark round button first, then the
            // folder, the name, and the count in a pill on the right (no arrow on the right).
            val turn by androidx.compose.animation.core.animateFloatAsState(if (isExpanded()) 90f else 0f, label = "groupArrow")
            val arrowHaptic = androidx.compose.ui.platform.LocalHapticFeedback.current
            Box(
                modifier = Modifier
                    .padding(start = 12.dp)
                    .size(30.dp)
                    .clip(me.ash.reader.brief.ui.Corner.Pill) // Lede (owner, 11 Dec): nearly square in E-ink
                    .then( // Lede (owner, 15 Dec: as the approved mock-up): Classic's button is a thin outline, not a filled disc
                        if (me.ash.reader.brief.ui.style.BriefStyle.design == me.ash.reader.brief.ui.style.DesignStyle.Classic && !me.ash.reader.brief.ui.style.BriefStyle.paper)
                            (if (me.ash.reader.brief.ui.style.ClassicCalm.active) Modifier else Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, me.ash.reader.brief.ui.Corner.Pill)) // Lede (22 Dec): calm Classic, no ring
                        else Modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest))
                    // Lede (owner, 8 Dec): hold the arrow to arrange by dragging, on the page: this folder's feeds while it is open, the folders while it is closed.
                    .combinedClickable(onClick = { onExpanded() }, onLongClick = { arrowHaptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); me.ash.reader.brief.feeds.FeedArrange.target = if (isExpanded()) group.id else "" }),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = stringResource(if (isExpanded()) R.string.expand_less else R.string.expand_more),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp).graphicsLayer { rotationZ = turn },
                )
            }
            me.ash.reader.brief.feeds.GroupIconTile(group.id, Modifier.padding(start = 10.dp), open = isExpanded()) // Brief You: its icon (a folder, or the one chosen)
            // Lede (owner, 14 Dec): Roomy gives the folder a second, quiet line ("3 feeds"); the step after Roomy puts
            // the feeds' small icons before it. The column is clipped to its own width, so nothing can run under the count.
            val roomy = me.ash.reader.brief.ui.FeedDensity.roomy
            val rowBack = if (me.ash.reader.brief.ui.style.BriefStyle.design == me.ash.reader.brief.ui.style.DesignStyle.Classic || me.ash.reader.brief.ui.style.BriefStyle.paper) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceContainerHigh
            Column(Modifier.weight(1f).padding(horizontal = 12.dp).clipToBounds()) {
            Row(verticalAlignment = Alignment.CenterVertically) { // Brief You (Lede): name and its own-look mark
            Text(
                modifier = Modifier.weight(1f, fill = false).padding(end = 6.dp), // Brief You: after the tile
                text = group.name,
                style = MaterialTheme.typography.rowTitle, // Brief You (Lede): the row title role, 16 sp like every row
                fontFamily = me.ash.reader.brief.feeds.folderNameFont(), // Lede (owner, 14 Dec): serif in Classic
                fontWeight = if (roomy) androidx.compose.ui.text.font.FontWeight.SemiBold else null, // Lede (14 Dec)
                // Lede (owner, 15 Dec: as the approved mock-up): roomy names 15.5 sp, 17.5 sp in Classic's serif
                fontSize = if (roomy) (if (me.ash.reader.brief.ui.style.BriefStyle.design == me.ash.reader.brief.ui.style.DesignStyle.Classic && !me.ash.reader.brief.ui.style.BriefStyle.paper) 17.5.sp else 15.5.sp) else androidx.compose.ui.unit.TextUnit.Unspecified,
                color = MaterialTheme.colorScheme.onSurface, // Brief You
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            me.ash.reader.brief.list.OwnLookDot("group:" + group.id) // Brief You (Lede)
            } // Brief You (Lede)
            if (roomy && feeds.isNotEmpty()) Row(Modifier.padding(top = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                if (me.ash.reader.brief.feeds.FeedsLayoutPrefs.rowIcons) {
                    me.ash.reader.brief.feeds.FeedIconStack(feeds, max = if (me.ash.reader.brief.ui.style.BriefStyle.paper) 2 else 3, size = 24.dp, ring = rowBack) // Lede (owner, 14 Dec): larger (was 18 dp)
                    Spacer(Modifier.width(7.dp))
                }
                val topic = me.ash.reader.brief.foryou.TopicFolders.of(androidx.compose.ui.platform.LocalContext.current, group.id) // Lede (owner, 19 Dec)
                Text(
                    topic?.let { me.ash.reader.brief.foryou.TopicFolders.line(it) } ?: if (feeds.size == 1) "1 feed" else "${feeds.size} feeds",
                    style = MaterialTheme.typography.bodySmall.merge(fontFeatureSettings = "tnum"),
                    color = if (topic != null) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
            }
            }
            me.ash.reader.brief.filters.WatchedCount(me.ash.reader.brief.filters.WatchedWords.groupCounts[group.id] ?: 0) // Brief You: watched words
            if (count > 0) { // Brief You: the group's count in a pill
                me.ash.reader.brief.feeds.CountPill(count, Modifier.padding(end = 16.dp))
            } else {
                Spacer(Modifier.width(16.dp))
            }
        }
    }
}

@Composable
inline fun GroupWithFeedsContainer(
    modifier: Modifier = Modifier,
    shape: androidx.compose.ui.graphics.Shape = Shape32, // Brief You: its place in the joined list
    top: androidx.compose.ui.unit.Dp = 16.dp, // Brief You: the gap above it
    groupId: String? = null, // Lede (owner, 14 Dec): for the folder tint behind its light feed cards
    content: @Composable () -> Unit,
) {
    // Lede (owner, 14 Dec): Expressive with "Light feeds" on: the whole folder is one card in the folder row's colour
    // (with the folder tint when that is on), and each feed inside is a lighter card (FeedItem). Off = as before.
    val lightFeeds = me.ash.reader.brief.feeds.lightFeedCards(groupId) // Lede (owner, 18 Dec): per folder
    Column(
        modifier = modifier
            .padding(top = top) // Brief You
            .padding(horizontal = 16.dp)
            .clip(shape) // Brief You
            // Brief You: Classic Material 3 shows the feeds as plain rows, no card behind them.
            .background(if (me.ash.reader.brief.ui.style.BriefStyle.design == me.ash.reader.brief.ui.style.DesignStyle.Classic || me.ash.reader.brief.ui.style.BriefStyle.paper) androidx.compose.ui.graphics.Color.Transparent
                else if (me.ash.reader.brief.ui.style.BriefStyle.glass) (if (lightFeeds) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLow).copy(alpha = 0.55f)
                else if (lightFeeds) MaterialTheme.colorScheme.surfaceContainerHigh
                else MaterialTheme.colorScheme.surfaceContainerLow)
            .then(if (lightFeeds && groupId != null) Modifier.groupRowColour(groupId, line = false) else Modifier),
        content = { content() }
    )
}
