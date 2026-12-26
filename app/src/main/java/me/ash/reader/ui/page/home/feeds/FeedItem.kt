package me.ash.reader.ui.page.home.feeds

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background // Lede (11 Dec)
import androidx.compose.ui.draw.clip // Lede (11 Dec)
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.size // Brief You
import androidx.compose.material3.Badge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import kotlinx.coroutines.launch
import me.ash.reader.domain.model.feed.Feed
import me.ash.reader.ui.component.FeedIcon
import me.ash.reader.ui.component.base.RYExtensibleVisibility
import me.ash.reader.ui.page.home.feeds.drawer.feed.FeedOptionViewModel
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import me.ash.reader.brief.discover.RedditFeed
import me.ash.reader.brief.discover.RedditKey
import me.ash.reader.brief.discover.RedditRoutes
import me.ash.reader.brief.feeds.FeedsLayoutPrefs
import me.ash.reader.brief.feeds.Paused
import me.ash.reader.brief.filters.WatchedCount
import me.ash.reader.brief.filters.WatchedWords
import me.ash.reader.brief.list.OwnLookDot
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.FeedDensity
import me.ash.reader.brief.ui.WordCutText
import me.ash.reader.brief.ui.style.BriefStyle

@Composable
// Brief You: lined up with the group's row (the icon under its tile, the name under its name), not indented.
// Brief You: compact rows (40 dp), so a group's feeds read as one tight list under it.
private fun contentPadding(isLastItem: Boolean): PaddingValues = FeedDensity.rowPad.let { v -> // Lede (9 Dec): pinch density
    if (isLastItem) PaddingValues(bottom = v + 4.dp, start = 0.dp, end = 14.dp, top = v) // Brief You
    else PaddingValues(start = 0.dp, end = 14.dp, top = v, bottom = v) // Brief You
}

@OptIn(
    ExperimentalFoundationApi::class,
)
@Composable
private fun FeedItemImpl(
    feed: Feed,
    isLastItem: () -> Boolean = { false },
    onLongClickCallback: (String) -> Unit = {},
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    // Lede (owner, 14 Dec): Expressive, "Light feeds": each feed is a lighter card on its folder's card.
    val lightCard = me.ash.reader.brief.feeds.lightFeedCards(feed.groupId) // Lede (owner, 18 Dec): per folder
    val cardShape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (lightCard) Modifier.padding(start = 8.dp, end = 8.dp, top = 3.dp, bottom = if (isLastItem()) 8.dp else 3.dp).clip(cardShape)
                    .background(if (BriefStyle.glass) MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.7f) else MaterialTheme.colorScheme.surfaceContainerLowest)
                else Modifier
            )
            .combinedClickable(onClick = {
                onClick()
            }, onLongClick = {
                onLongClick()
                scope.launch {
                    onLongClickCallback(feed.id)
                }
            })
            .padding(contentPadding(isLastItem())),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = if (lightCard) 44.dp else 52.dp, end = if (lightCard) 0.dp else 6.dp), // Lede: the icon under the group's folder (after its arrow button)
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                val density = FeedDensity // Lede (owner, 9 Dec): Compact, Standard or Roomy (pinch the page)
                Box(Modifier.size(width = 36.dp, height = if (density.roomy) 36.dp else 24.dp), contentAlignment = Alignment.Center) { // Brief You: the width of the group's tile, not its height
                FeedIcon(
                    feedName = feed.name, iconUrl = feed.icon, size = density.iconSize, modifier = Modifier
                )
                } // Brief You
                Column(Modifier.weight(1f, fill = false)) { // Lede: Roomy puts the count on its own line
                WordCutText( // Lede: 12 dp after the icon, as after the group's folder (21 Dec, note 29: cut after a whole word)
                    text = feed.name,
                    style = MaterialTheme.typography.labelLarge.merge(
                        fontWeight = FontWeight.Medium, // Lede (design round 2): medium, so folder names lead
                        lineHeight = 20.sp,
                        lineHeightStyle = LineHeightStyle(
                            trim = LineHeightStyle.Trim.Both,
                            alignment = LineHeightStyle.Alignment.Center
                        )
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 12.dp, end = 6.dp), // Brief You (Lede): leaves room for the mark
                )
                if (Paused.version >= 0 && Paused.isPaused(feed.id)) Text( // Lede (owner, 19 Dec, step 4)
                    "Paused",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.padding(start = 12.dp, top = 1.dp),
                )
                if (RedditKey.needsKey && RedditFeed.handles(feed.url) && !RedditRoutes.covers(feed.url)) Text( // Lede (owner, 19 Dec, board 4; since 26 Dec only what the two services can't read)
                    "Reddit needs an app key",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.tertiary,
                    maxLines = 1,
                    modifier = Modifier.padding(start = 12.dp, top = 1.dp),
                )
                if (density.roomy) Text(
                    if (feed.important == 0) "All read" else "${feed.important} unread",
                    style = MaterialTheme.typography.bodySmall.merge(fontFeatureSettings = "tnum"), // Lede (12 Dec): even figures
                    color = MaterialTheme.colorScheme.onSurfaceVariant, // Lede (design round 2): outline was under 4.5:1 for small text
                    modifier = Modifier.padding(start = 12.dp, top = 2.dp),
                )
                }
                OwnLookDot("feed:" + feed.id) // Brief You (Lede): this feed's list has its own look
            }
            WatchedCount(WatchedWords.feedCounts[feed.id] ?: 0) // Brief You: watched words
            val pills = FeedsLayoutPrefs.countPills // Lede (owner, 21 Dec): Settings > Feeds page > Count pills
            if (pills && feed.important != 0 && !FeedDensity.roomy && BriefStyle.paper) {
                // Lede (owner, 11 Dec): E-ink's badge is nearly square (Material's Badge is always round); same colours and text.
                // Lede (owner, 13 Dec): its count gets the same fixed width as the round badge's, centred.
                val feedCountStyle = MaterialTheme.typography.labelSmall.merge(fontFeatureSettings = "tnum", letterSpacing = 0.sp)
                val feedCountWidth = rememberFeedCountWidth(feedCountStyle)
                Box(
                    Modifier
                        .clip(RoundedCornerShape(Corner.Badge))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(horizontal = 4.dp),
                ) {
                    Text(
                        text = feed.important.toString(),
                        style = feedCountStyle,
                        color = MaterialTheme.colorScheme.outline,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(min = feedCountWidth),
                    )
                }
            } else if (pills && feed.important != 0 && !FeedDensity.roomy) {
                val feedCountStyle = MaterialTheme.typography.labelSmall.merge(fontFeatureSettings = "tnum", letterSpacing = 0.sp)
                val feedCountWidth = rememberFeedCountWidth(feedCountStyle)
                Badge(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.outline,
                    content = {
                        Text(
                            text = feed.important.toString(),
                            // Lede (12 Dec): tabular figures, no letter spacing, so the feed's count
                            // reads evenly spaced like the folder's pill.
                            style = feedCountStyle,
                            // Lede (owner, 13 Dec): the same width for every feed's count (three
                            // figures), centred, so the badges line up under the folder pills.
                            textAlign = TextAlign.Center,
                            modifier = Modifier.widthIn(min = feedCountWidth),
                        )
                    },
                )
            } else if (feed.important != 0 && !FeedDensity.roomy) {
                // Lede (design round 2, 20 Dec, approved mock-up): the feed's count is a plain number, no badge, in
                // every look. Tabular figures in a fixed three-figure width, right-aligned under the folder's count.
                val feedCountStyle = MaterialTheme.typography.labelMedium.merge(fontFeatureSettings = "tnum", letterSpacing = 0.sp, fontWeight = FontWeight.Normal)
                val feedCountWidth = rememberFeedCountWidth(feedCountStyle)
                Text(
                    text = feed.important.toString(),
                    style = feedCountStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    modifier = Modifier.widthIn(min = feedCountWidth),
                )
            }
        }
    }
}

@OptIn(
    ExperimentalFoundationApi::class,
)
@Composable
fun FeedItem(
    feed: Feed,
    isLastItem: () -> Boolean = { false },
    isExpanded: () -> Boolean,
    feedOptionViewModel: FeedOptionViewModel = hiltViewModel(),
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    RYExtensibleVisibility(visible = isExpanded()) {
        FeedItemImpl(
            feed = feed,
            isLastItem = isLastItem,
            onClick = onClick,
            onLongClick = onLongClick,
            onLongClickCallback = { feedId ->
                scope.launch {
                    feedOptionViewModel.fetchFeed(feedId = feedId)
                }
            })
    }
}

@Preview
@Composable
private fun Preview() {
    MaterialTheme {
        Surface {
            FeedItemImpl(
                feed = Feed(
                    id = "1",
                    name = "Awesome Feed",
                    icon = null,
                    important = 5,
                    url = "https://example.com",
                    groupId = "1",
                    accountId = 1,
                    isNotification = false,
                    isFullContent = false,
                ),
            )
        }
    }

}

/** Lede (owner, 13 Dec): the width of "888" in a feed count's style, so every count's badge is as wide. */
@Composable
private fun rememberFeedCountWidth(style: TextStyle): Dp {
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val density = LocalDensity.current
    return androidx.compose.runtime.remember(style, measurer, density) { with(density) { measurer.measure("888", style).size.width.toDp() } }
}
