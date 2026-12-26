package me.ash.reader.brief.feeds

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import me.ash.reader.R
import me.ash.reader.brief.ai.AiTitles
import me.ash.reader.brief.discover.RedditReadThroughLine
import me.ash.reader.brief.reading.OpenMode
import me.ash.reader.brief.readlater.ReadLater
import me.ash.reader.brief.ui.SheetActions
import me.ash.reader.brief.ui.SheetDropDown
import me.ash.reader.brief.ui.SheetLine
import me.ash.reader.brief.ui.SheetSegments
import me.ash.reader.brief.ui.SheetToggle
import me.ash.reader.domain.model.feed.Feed
import me.ash.reader.domain.model.group.Group

/**
 * Lede (owner, 24 Dec, mock-up "the mix": "feed options comination of one tap and drop downs"): a feed's options in
 * about two thirds of the height they took (685 dp down to about 450 on a 360 dp screen).
 *
 * One tap where there are two or three choices: Full content and Notify side by side, AI titles as three segments.
 * A drop-down where the list is long: how its stories open (four ways) and its folder. The folder was a grid of boxes
 * that grew with every folder, and one stray touch in it moved the feed; it now takes two taps.
 *
 * Only a feed's own sheet uses this. Add feed's sheet and a folder's "More" page keep [FeedOptions]' pieces.
 */
@Composable
fun FeedSheetMix(
    feed: Feed?,
    onFullContent: () -> Unit,
    onNotification: () -> Unit,
    /** Flips the feed's own "In browser" switch, which is kept in backups and OPML. */
    onBrowser: () -> Unit,
    groups: List<Group>,
    onGroupClick: (String) -> Unit,
    onAddNewGroup: () -> Unit,
    showGroup: Boolean,
    /** Lede reads this feed itself; a server account's feeds are read by the server, which has its own way. */
    readOnPhone: Boolean = false,
    clear: Pair<String, () -> Unit>?,
    remove: Pair<String, () -> Unit>?,
) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SheetToggle(
                Icons.AutoMirrored.Outlined.Article, Icons.AutoMirrored.Filled.Article,
                stringResource(R.string.sheet_full_content), feed?.isFullContent == true, onFullContent, Modifier.weight(1f),
            )
            SheetToggle(
                Icons.Outlined.Notifications, Icons.Filled.Notifications,
                stringResource(R.string.sheet_notify), feed?.isNotification == true, onNotification, Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(4.dp))

        if (feed != null) {
            AiTitlesLine("feed:${feed.id}")

            // How its stories open. A saved page always opens in the reader, so its feed has no choice to make.
            if (!ReadLater.isSavedFeed(feed)) {
                OpenMode.init(context)
                val names = listOf(stringResource(R.string.lede_t_same_as_the_app)) + OpenMode.Mode.entries.map { it.label }
                val chosen = OpenMode.feedPick(feed.isBrowser, OpenMode.feedChoice(feed.id))
                val label = stringResource(R.string.lede_t_opens_as)
                SheetLine(label) {
                    SheetDropDown(
                        value = names[chosen],
                        options = names,
                        chosen = chosen,
                        onPick = { i ->
                            // Browser is the feed's own "In browser" switch; Reader and Page are Lede's own note.
                            if ((i == OpenMode.PICK_BROWSER) != feed.isBrowser) onBrowser()
                            OpenMode.setFeed(context, feed.id, OpenMode.ownFor(i))
                        },
                        said = label,
                    )
                }
            }
        }

        if (readOnPhone && feed != null) RedditReadThroughLine(feed.url) // Lede (owner, 26 Dec): Open RSS or Redlisten, for a subreddit

        if (showGroup) {
            val label = stringResource(R.string.lede_t_folder)
            val at = groups.indexOfFirst { it.id == feed?.groupId }
            SheetLine(label) {
                SheetDropDown(
                    value = groups.getOrNull(at)?.name.orEmpty(),
                    options = groups.map { it.name },
                    chosen = at,
                    onPick = { i -> groups.getOrNull(i)?.let { onGroupClick(it.id) } },
                    said = label,
                    extra = stringResource(R.string.lede_t_new_folder) to onAddNewGroup,
                    extraIcon = Icons.Outlined.CreateNewFolder,
                )
            }
        }

        // Lede (owner, 26 Dec, "is there ability to exclude folder / feeds from sync ?"): left out of every refresh until it is
        // switched on again. Only where Lede reads the feed itself; a saved page is never fetched anyway.
        if (readOnPhone && feed != null && !ReadLater.isSavedFeed(feed)) RefreshLine(feed.id)

        if (clear != null) {
            Spacer(Modifier.height(8.dp))
            SheetActions(clear, remove)
        }
    }
}

/** "Refresh: On | Paused" for one feed. Its stories stay; the Feeds page writes "Paused" beside it. */
@Composable
fun RefreshLine(feedId: String) {
    val paused = Paused.version.let { Paused.isPaused(feedId) }
    val names = listOf(stringResource(R.string.lede_t_on), stringResource(R.string.lede_t_paused))
    SheetLine(stringResource(R.string.lede_t_refresh)) {
        SheetSegments(options = names, chosen = if (paused) 1 else 0, onPick = { Paused.set(feedId, it == 1) }, said = names)
    }
}

/**
 * A feed's or a folder's own AI titles choice ([key]: "feed:id" or "group:id") on one line: follow the app, or its
 * own On / Off. The first segment reads "App" to fit; a screen reader hears "Same as the app".
 */
@Composable
fun AiTitlesLine(key: String) {
    val context = LocalContext.current
    AiTitles.init(context)
    val on = stringResource(R.string.lede_t_on)
    val off = stringResource(R.string.lede_t_off)
    SheetLine(stringResource(R.string.lede_t_ai_titles)) {
        SheetSegments(
            options = listOf(stringResource(R.string.lede_t_app), on, off),
            chosen = AiTitles.scopePick(AiTitles.scope(key)),
            onPick = { AiTitles.pickScope(context, key, AiTitles.scopeFor(it)) },
            said = listOf(stringResource(R.string.lede_t_same_as_the_app), on, off),
        )
    }
}
