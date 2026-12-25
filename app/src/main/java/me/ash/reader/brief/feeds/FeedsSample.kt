package me.ash.reader.brief.feeds

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import me.ash.reader.brief.ui.Group as GroupLook
import me.ash.reader.brief.ui.groupShape
import me.ash.reader.brief.ui.onlyAPicture
import me.ash.reader.domain.model.feed.Feed
import me.ash.reader.domain.model.group.Group
import me.ash.reader.domain.model.group.GroupWithFeed
import me.ash.reader.ui.page.home.feeds.FeedItem
import me.ash.reader.ui.page.home.feeds.GroupItem
import me.ash.reader.ui.page.home.feeds.GroupWithFeedsContainer

/**
 * Lede (owner, 26 Dec, mock-up: "the folder side line, soft row tint and all have nothing"): the sample the Feeds page
 * preview in Settings shows. It had one plain folder, so nothing changed in it when these were switched. Now it has two
 * folders with a colour and an icon of their own, and Saved, drawn by the Feeds page's own pieces in the chosen layout.
 */
object FeedsSample {
    private const val SCIENCE = "lede-sample-science"
    private const val NEWS = "lede-sample-news"
    private const val SAVED = "lede-sample-saved"

    /** The sample folders' colours and icons; asked by [GroupColours] and [GroupIconTile] after the owner's own. */
    internal val colours = mapOf(SCIENCE to "green", NEWS to "orange")
    internal val symbols = mapOf(SCIENCE to "science", NEWS to "newspaper")

    private fun feed(id: String, name: String, group: String, count: Int) =
        Feed(id = id, name = name, icon = null, url = "", groupId = group, accountId = 0, important = count)

    internal val folders: List<GroupWithFeed> = listOf(
        GroupWithFeed(Group(SCIENCE, "Science", 0), mutableListOf(feed("$SCIENCE-1", "Space today", SCIENCE, 23), feed("$SCIENCE-2", "Lab notes", SCIENCE, 18))),
        GroupWithFeed(Group(NEWS, "News", 0), mutableListOf(feed("$NEWS-1", "World news", NEWS, 12))),
    )
    internal val saved = GroupWithFeed(Group(SAVED, "Saved", 0), mutableListOf(feed("$SAVED-1", "Pages", SAVED, 6), feed("$SAVED-2", "Quotes", SAVED, 3)))
}

/** The preview's list: [expanded] = "Always expand" is on (the first folder shows its feeds). A picture: it takes no taps. */
@Composable
fun FeedsSampleList(expanded: Boolean, modifier: Modifier = Modifier) {
    val folders = remember { FeedsSample.folders }
    val saved = FeedsSample.saved
    val still = remember { FeedsActions({}, {}, {}, {}) }
    Box(
        modifier.fillMaxWidth().onlyAPicture(),
    ) {
        Column(Modifier.fillMaxWidth()) {
            if (SavedPrefs.style == SavedStyle.Slim) {
                SavedSlimRow(saved.group, saved.feeds.sumOf { it.important }, onOpen = {}, onOpenArticle = {}, onLongClick = {}, sample = true)
                Spacer(Modifier.height(6.dp))
            }
            when (FeedsLayoutPrefs.layout) {
                FeedsLayout.Standard -> folders.forEachIndexed { i, (group, feeds) ->
                    val open = expanded && i == 0
                    GroupWithFeedsContainer(shape = groupShape(i, folders.size), top = if (i == 0) 0.dp else GroupLook.Gap, groupId = group.id) {
                        GroupItem(group = group, isExpanded = { open }, count = feeds.sumOf { it.important }, feeds = feeds)
                        feeds.forEachIndexed { n, feed -> FeedItem(feed = feed, isLastItem = { n == feeds.lastIndex }, isExpanded = { open }) }
                    }
                }
                FeedsLayout.CompactList -> CompactSample(folders.first(), still)
                FeedsLayout.FolderTiles -> Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    folders.forEach { FolderTile(it, still, Modifier.weight(1f)) }
                }
                FeedsLayout.FolderChips -> ChipsSample(folders, still)
            }
            if (SavedPrefs.style == SavedStyle.Bookmark) {
                Spacer(Modifier.height(8.dp))
                SavedBookmarkCard(saved.group, saved.feeds, onOpen = {}, onOpenPart = {}, onLongClick = {}, sample = true)
            }
        }
    }
}
