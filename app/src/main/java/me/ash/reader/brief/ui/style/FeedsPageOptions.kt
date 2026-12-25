package me.ash.reader.brief.ui.style

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import me.ash.reader.R
import me.ash.reader.brief.feeds.FeedsLayout
import me.ash.reader.brief.feeds.FeedsLayoutPrefs
import me.ash.reader.brief.feeds.FeedsWideLayout
import me.ash.reader.brief.feeds.MediaFolders
import me.ash.reader.brief.feeds.SavedPrefs
import me.ash.reader.brief.feeds.SavedStyle
import me.ash.reader.brief.feeds.WatchListenPlace
import me.ash.reader.brief.feeds.add.AddFeedsPrefs
import me.ash.reader.brief.feeds.add.TrendingSource
import me.ash.reader.brief.search.SettingsSearch
import me.ash.reader.brief.ui.FeedDensity
import me.ash.reader.brief.ui.LedeGestures
import me.ash.reader.brief.ui.SettingGroup
import me.ash.reader.brief.ui.adaptive.LedeDeskPrefs
import me.ash.reader.brief.ui.adaptive.LocalLedeWindow
import me.ash.reader.brief.ui.adaptive.TabletLayout
import me.ash.reader.brief.ui.foldsOpen
import me.ash.reader.infrastructure.preference.LocalFeedsGroupListExpand
import me.ash.reader.infrastructure.preference.not
import me.ash.reader.ui.component.base.RYSwitch
import me.ash.reader.ui.component.base.RadioDialog
import me.ash.reader.ui.component.base.RadioDialogOption
import me.ash.reader.ui.page.settings.SettingItem

private const val TABLET = "Tablet layout"
private const val WIDE = "Feeds page on wide screens"

/** The names of the options held under "Feeds page", as the settings search knows them: it opens them when it leads to one. */
@Composable
fun feedsPageHeldNames(): List<String> = listOf(
    "Feeds page layout", "Folder side line", "Soft row tint", "Feeds density", "Saved folder look", "Calm Classic",
    stringResource(R.string.always_expand), "Watch & listen", "Trending on the Front page", "Trending: where it looks",
    "Hide Discover", "Hide Front page", TABLET, WIDE,
)

/** How many of them show in the look in use (Advanced settings lists the hidden options and their number). */
@Composable
fun feedsPageHeldCount(): Int {
    AddFeedsPrefs.init(LocalContext.current)
    var n = 10 // the rows every look has
    if (!BriefStyle.paper) n += 2 // the side line and the tint: E-ink shows no colour
    if (BriefStyle.design == DesignStyle.Classic && !BriefStyle.paper) n++ // Calm Classic
    if (AddFeedsPrefs.frontTrending) n++ // where Trending looks
    return n
}

/**
 * Held from Feeds page → "Feeds page": the Feeds page, Front page and Discover.
 *
 * Lede (owner, 26 Dec, mock-up: they "don't have any meaning without a preview"): layouts are picked by picture, every
 * other option shows in the preview pinned at the top, the lines are short, and what only tablets and foldables have
 * stands together at the end, folded away on a phone.
 */
@Composable
fun FeedsPageHoldOptions() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    BriefStyle.init(context); FeedsLayoutPrefs.init(context); FeedDensity.init(context); MediaFolders.init(context)
    SavedPrefs.init(context); LedeGestures.init(context); AddFeedsPrefs.init(context); LedeDeskPrefs.init(context); ClassicCalm.init(context)
    val look = FeedsLayoutPrefs
    val add = AddFeedsPrefs
    val gestures = LedeGestures
    val expand = LocalFeedsGroupListExpand.current
    var trendingDialog by remember { mutableStateOf(false) }

    @Composable
    fun Choice(title: String, line: String, onClick: () -> Unit) = SettingItem(title = title, desc = line, autoIcon = false, onClick = onClick) {}

    @Composable
    fun Toggle(title: String, line: String, on: Boolean, flip: () -> Unit) =
        SettingItem(title = title, desc = line, autoIcon = false, onClick = flip) { RYSwitch(activated = on) { flip() } }

    SettingGroup {
        PictureChoices(
            "Feeds page layout", grid = FeedsPictures.Phone,
            choices = listOf(
                FeedsLayout.Standard to ("Standard" to FeedsPictures.standard), FeedsLayout.CompactList to ("Compact" to FeedsPictures.compact),
                FeedsLayout.FolderTiles to ("Tiles" to FeedsPictures.tiles), FeedsLayout.FolderChips to ("Chips" to FeedsPictures.chips),
            ).map { (l, p) -> PictureChoice(p.first, look.layout == l, p.second) { look.set(context, l) } },
        )
        // How a folder's chosen colour shows on its row (its icon always takes it). E-ink shows no colour.
        if (!BriefStyle.paper) {
            Toggle("Folder side line", "A thin line in the folder's colour", look.folderLine) { look.setFolderLine(context, !look.folderLine) }
            Toggle("Soft row tint", "A faint wash of the folder's colour", look.folderTint) { look.setFolderTint(context, !look.folderTint) }
        }
        Choice("Feeds density", FeedDensity.names[FeedDensity.level] + ". Or pinch the Feeds page") { FeedDensity.set(context, (FeedDensity.level + 1) % FeedDensity.names.size) }
        PictureChoices(
            "Saved folder look", line = "On the Starred tab", grid = FeedsPictures.Row,
            choices = SavedStyle.entries.map { s ->
                PictureChoice(s.label, SavedPrefs.style == s, if (s == SavedStyle.Bookmark) FeedsPictures.savedCard else FeedsPictures.savedRow) { SavedPrefs.setStyle(context, s) }
            },
        )
        if (BriefStyle.design == DesignStyle.Classic && !BriefStyle.paper) {
            Toggle("Calm Classic", "No rings round the fold arrows and the folder button", ClassicCalm.on) { ClassicCalm.set(context, !ClassicCalm.on) }
        }
        Toggle(stringResource(R.string.always_expand), "Folders are open when Lede starts", expand.value) { (!expand).put(context, scope) }
        val top = MediaFolders.place == WatchListenPlace.Top
        Choice("Watch & listen", "YouTube and Podcasts " + (if (top) "above" else "below") + " the folders. Tap to switch") {
            MediaFolders.setPlace(context, if (top) WatchListenPlace.Bottom else WatchListenPlace.Top)
        }
        Toggle("Trending on the Front page", "One line with the story most sites cover", add.frontTrending) { add.setFrontTrending(context, !add.frontTrending) }
        if (add.frontTrending) Choice("Trending: where it looks", add.trending.label + " · " + add.trending.desc) { trendingDialog = true }
        Toggle("Hide Discover", "No swipe and no icon on Feeds", gestures.hideForYou) { gestures.setHideForYou(context, !gestures.hideForYou) }
        Toggle("Hide Front page", "No swipe, no button and no icon on Feeds", gestures.hideBriefing) { gestures.setHideBriefing(context, !gestures.hideBriefing) }
    }

    // Tablets and foldables: folded away where nothing of it shows, open where it does or when the search leads there.
    val wideNow = LocalLedeWindow.current.isExpanded
    var open by rememberSaveable { mutableStateOf(wideNow) }
    val wanted = SettingsSearch.target
    LaunchedEffect(wanted) { if (wanted == TABLET || wanted == WIDE) open = true }
    val flip = { open = !open }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp).clickable(role = Role.Button, onClick = flip).foldsOpen(open, flip)
            .heightIn(min = 48.dp).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.lede_t_on_tablets_and_foldables), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Icon(
            if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, contentDescription = null,
            tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 6.dp).size(20.dp),
        )
    }
    AnimatedVisibility(open) {
        Column { // the group lays its rows out itself; the visibility needs one child
            SettingGroup {
                PictureChoices(
                    TABLET, grid = FeedsPictures.Wide,
                    choices = TabletLayout.entries.map { t ->
                        val (name, picture) = when (t) {
                            TabletLayout.ThreePanes -> "Three panes" to FeedsPictures.threePanes
                            TabletLayout.SidebarCards -> "Sidebar + cards" to FeedsPictures.sidebarCards
                            TabletLayout.ListAbove -> "List above" to FeedsPictures.listAbove
                            TabletLayout.Classic -> "Classic" to FeedsPictures.railClassic
                        }
                        PictureChoice(name, LedeDeskPrefs.layout == t, picture) { LedeDeskPrefs.setLayout(context, t) }
                    },
                )
                PictureChoices(
                    WIDE, line = "With the Classic tablet layout", grid = FeedsPictures.Wide,
                    choices = FeedsWideLayout.entries.map { w ->
                        PictureChoice(w.label, look.wide == w, if (w == FeedsWideLayout.SideColumn) FeedsPictures.sideColumn else FeedsPictures.oneColumn) { look.setWide(context, w) }
                    },
                )
            }
        }
    }

    RadioDialog( // Lede (owner, 6 Dec)
        visible = trendingDialog,
        title = "Trending: where it looks",
        options = TrendingSource.entries.map {
            RadioDialogOption(text = it.label, desc = it.desc, selected = it == AddFeedsPrefs.trending) { AddFeedsPrefs.setTrending(context, it) }
        },
    ) { trendingDialog = false }
}
