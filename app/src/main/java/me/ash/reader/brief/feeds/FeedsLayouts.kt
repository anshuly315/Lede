package me.ash.reader.brief.feeds

import android.content.Context
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Palette
import me.ash.reader.brief.list.OwnLookDot
import me.ash.reader.domain.model.feed.Feed
import me.ash.reader.domain.model.group.Group
import me.ash.reader.domain.model.group.GroupWithFeed
import me.ash.reader.ui.component.FeedIcon

/**
 * Lede: how folders and feeds are laid out on the Feeds page. Standard is the joined list with
 * folders that open and close (the default); the others are chosen in Advanced settings.
 */
enum class FeedsLayout(val label: String, val desc: String) {
    Standard("Standard", "Folders that open and close, as now"),
    CompactList("Compact list", "Every folder open, slim rows, small headings"),
    FolderTiles("Folder tiles", "Folders as tiles, two across, with their feeds' icons"),
    FolderChips("Folder chips", "A row of folder chips; the chosen folder's feeds below"),
}

object FeedsLayoutPrefs {
    private const val FILE = "lede_feeds_layout"
    private var ready = false
    var layout by mutableStateOf(FeedsLayout.Standard)
        private set
    /** Folder chips: the folder last picked. */
    var chipGroup by mutableStateOf<String?>(null)

    fun init(context: Context) {
        if (ready) return
        val name = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString("layout", null)
        layout = FeedsLayout.entries.firstOrNull { it.name == name } ?: FeedsLayout.Standard
        val w = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString("wide", null) // Lede (adaptive UI)
        wide = FeedsWideLayout.entries.firstOrNull { it.name == w } ?: FeedsWideLayout.SideColumn
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE).let {
            folderLine = it.getBoolean("folderLine", true)
            folderTint = it.getBoolean("folderTint", false)
        }
        ready = true
    }

    fun set(context: Context, value: FeedsLayout) {
        layout = value
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { putString("layout", value.name) }
    }

    /** Lede (owner, 13 Dec): a coloured folder's row gets a thin line in its colour at the start edge (on by default). */
    var folderLine by mutableStateOf(true)
        private set
    /** Lede (owner, 13 Dec): a coloured folder's row gets a faint wash of its colour (off by default). */
    var folderTint by mutableStateOf(false)
        private set

    fun setFolderLine(context: Context, on: Boolean) {
        folderLine = on
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { putBoolean("folderLine", on) }
    }

    fun setFolderTint(context: Context, on: Boolean) {
        folderTint = on
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { putBoolean("folderTint", on) }
    }

    /** Lede (adaptive UI, owner 9 Dec): the Feeds page on wide screens (840 dp and up, with the rail). */
    var wide by mutableStateOf(FeedsWideLayout.SideColumn)
        private set

    fun setWide(context: Context, value: FeedsWideLayout) {
        wide = value
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { putString("wide", value.name) }
    }
}

/** Lede (adaptive UI, owner 9 Dec): how the Feeds page uses a wide screen. Phones always have one column. */
enum class FeedsWideLayout(val label: String, val desc: String) {
    SideColumn("Folders + side column", "Saved, Watch & listen and the monthly recap in a column on the right"),
    OneColumn("One centred column", "Everything in one column in the middle, as on a phone"),
}

/** Saved, Watch & listen and the recap go in the side column: a wide window, and that layout picked. */
@androidx.compose.runtime.Composable
fun feedsSideColumn(): Boolean =
    me.ash.reader.brief.ui.adaptive.LocalLedeWindow.current.isExpanded && FeedsLayoutPrefs.wide == FeedsWideLayout.SideColumn

/** What a row on the Feeds page can do, whatever the layout. */
class FeedsActions(
    val openGroup: (Group) -> Unit,
    val openFeed: (Feed) -> Unit,
    val groupOptions: (Group) -> Unit,
    val feedOptions: (Feed) -> Unit,
)

/** Compact list: headings and slim rows, all feeds shown. */
fun LazyListScope.compactFeedsList(list: List<GroupWithFeed>, actions: FeedsActions) {
    list.forEach { (group, feeds) ->
        item(key = "c-g-" + group.id) {
            CompactGroupHeading(group, feeds.sumOf { it.important }, actions)
        }
        feeds.forEach { feed ->
            item(key = "c-f-" + feed.id) { SlimFeedRow(feed, actions) }
        }
    }
}

/** Folder tiles: two across on a phone; [columns] across on wider windows (adaptive UI, phase 3). */
fun LazyListScope.folderTiles(list: List<GroupWithFeed>, actions: FeedsActions, columns: Int = 2) {
    list.chunked(columns).forEach { pair ->
        item(key = "t-" + pair.first().group.id) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                pair.forEach { FolderTile(it, actions, Modifier.weight(1f)) }
                repeat(columns - pair.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** Folder chips: one row of folders; the picked folder's feeds below it. */
fun LazyListScope.folderChips(list: List<GroupWithFeed>, actions: FeedsActions) {
    if (list.isEmpty()) return
    item(key = "chips") {
        val picked = list.firstOrNull { it.group.id == FeedsLayoutPrefs.chipGroup } ?: list.first()
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 8.dp),
        ) {
            items(list, key = { it.group.id }) { gwf ->
                FolderChip(gwf, selected = gwf.group.id == picked.group.id, actions)
            }
        }
    }
    val picked = list.firstOrNull { it.group.id == FeedsLayoutPrefs.chipGroup } ?: list.first()
    item(key = "chips-all-" + picked.group.id) {
        SlimRow(
            onClick = { actions.openGroup(picked.group) },
            onLongClick = { actions.groupOptions(picked.group) },
        ) {
            GroupIconTile(picked.group.id, size = 24.dp)
            Text(
                "All of " + picked.group.name,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(start = 12.dp),
            )
            val n = picked.feeds.sumOf { it.important }
            if (n > 0) CountPill(n)
        }
    }
    picked.feeds.forEach { feed -> item(key = "chips-f-" + feed.id) { SlimFeedRow(feed, actions) } }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SlimRow(onClick: () -> Unit, onLongClick: () -> Unit, content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 40.dp)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
private fun CompactGroupHeading(group: Group, count: Int, actions: FeedsActions) {
    Column {
        Spacer(Modifier.height(10.dp))
        SlimRow(onClick = { actions.openGroup(group) }, onLongClick = { actions.groupOptions(group) }) {
            // Lede (owner, 13 Dec): the name and its dot share one weighted row, so the count sits at
            // the row's end (a weighted Spacer beside a weighted name split the spare width in two,
            // which left every count at a different place).
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    group.name.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false).padding(end = 6.dp),
                )
                OwnLookDot("group:" + group.id)
            }
            if (count > 0) SlimCount(count)
        }
    }
}

@Composable
private fun SlimFeedRow(feed: Feed, actions: FeedsActions) {
    SlimRow(onClick = { actions.openFeed(feed) }, onLongClick = { actions.feedOptions(feed) }) {
        FeedIcon(feedName = feed.name, iconUrl = feed.icon, size = 20.dp)
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) { // Lede (13 Dec): see CompactGroupHeading
            Text(
                feed.name,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false).padding(start = 12.dp, end = 6.dp),
            )
            OwnLookDot("feed:" + feed.id)
        }
        if (feed.important > 0) SlimCount(feed.important)
    }
}

/**
 * Lede (owner, 13 Dec: "constant width"): the slim layout's count, a plain number in one fixed
 * column as wide as "888" (tabular figures, no letter spacing), centred, so folder and feed
 * counts line up down the page. Only a count of 1000 or more is wider.
 */
@Composable
private fun SlimCount(n: Int) {
    val style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum", letterSpacing = 0.sp)
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val density = androidx.compose.ui.platform.LocalDensity.current
    val w = androidx.compose.runtime.remember(style, measurer, density) { with(density) { measurer.measure("888", style).size.width.toDp() } }
    Text(
        n.toString(),
        style = style,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        maxLines = 1,
        modifier = Modifier.padding(start = 8.dp).widthIn(min = w),
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderTile(gwf: GroupWithFeed, actions: FeedsActions, modifier: Modifier) {
    val (group, feeds) = gwf
    Surface(
        shape = RoundedCornerShape(me.ash.reader.brief.ui.Corner.row(18.dp)), // Lede: follows Classic and E-ink
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
            .clip(RoundedCornerShape(me.ash.reader.brief.ui.Corner.row(18.dp)))
            .combinedClickable(onClick = { actions.openGroup(group) }, onLongClick = { actions.groupOptions(group) }),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GroupIconTile(group.id, size = 32.dp)
                Spacer(Modifier.weight(1f))
                val n = feeds.sumOf { it.important }
                if (n > 0) CountPill(n)
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    group.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false).padding(end = 6.dp),
                )
                OwnLookDot("group:" + group.id)
            }
            Text(
                if (feeds.size == 1) "1 feed" else "${feeds.size} feeds",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                feeds.take(5).forEach { FeedIcon(feedName = it.name, iconUrl = it.icon, size = 18.dp) }
                if (feeds.size > 5) Text("+${feeds.size - 5}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderChip(gwf: GroupWithFeed, selected: Boolean, actions: FeedsActions) {
    val group = gwf.group
    val colours = MaterialTheme.colorScheme
    Row(
        Modifier
            .clip(me.ash.reader.brief.ui.Corner.Full)
            .background(if (selected) colours.secondaryContainer else colours.surfaceContainerHigh)
            .combinedClickable(
                onClick = { if (selected) actions.openGroup(group) else FeedsLayoutPrefs.chipGroup = group.id },
                onLongClick = { actions.groupOptions(group) },
            )
            .padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GroupIconTile(group.id, size = 22.dp)
        Spacer(Modifier.width(8.dp))
        Text(
            group.name,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) colours.onSecondaryContainer else colours.onSurface,
            maxLines = 1,
        )
        val n = gwf.feeds.sumOf { it.important }
        if (n > 0) {
            Spacer(Modifier.width(6.dp))
            Text(n.toString(), style = MaterialTheme.typography.labelSmall, color = colours.onSurfaceVariant)
        }
        Box(Modifier.padding(start = 4.dp)) { OwnLookDot("group:" + group.id) }
    }
}

/** Lede (Batch E): the actions in a folder's or feed's hold menu on the Feeds page. */
@Composable
fun androidx.compose.foundation.layout.ColumnScope.FeedsHoldItems(
    onOpen: () -> Unit,
    onMarkRead: () -> Unit,
    onOptions: () -> Unit,
    close: () -> Unit,
    /** Lede (owner, 13 Dec): a folder's menu also offers its colour and icon (the options sheet opens on them). */
    onLook: (() -> Unit)? = null,
) {
    androidx.compose.material3.DropdownMenuItem(
        text = { Text("Open") },
        leadingIcon = { androidx.compose.material3.Icon(Icons.AutoMirrored.Outlined.OpenInNew, null) },
        onClick = { close(); onOpen() },
    )
    androidx.compose.material3.DropdownMenuItem(
        text = { Text("Mark all as read") },
        leadingIcon = { androidx.compose.material3.Icon(Icons.Outlined.DoneAll, null) },
        onClick = { close(); onMarkRead() },
    )
    androidx.compose.material3.DropdownMenuItem(
        text = { Text("Options…") },
        leadingIcon = { androidx.compose.material3.Icon(Icons.Outlined.Tune, null) },
        onClick = { close(); onOptions() },
    )
    if (onLook != null) androidx.compose.material3.DropdownMenuItem(
        text = { Text("Colour and icon") },
        leadingIcon = { androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Outlined.Palette, null) },
        onClick = { close(); onLook() },
    )
}

/**
 * Lede (owner, 12 Dec): the Feeds page's pinch ladder, five steps over the layout and the density:
 * 0 = Compact list; 1 = Standard, Compact density; 2 = Standard, Standard density (the default);
 * 3 = Standard, Roomy; 4 = Folder tiles. Folder chips stays a menu pick; pinching in from it goes to 4.
 */
object FeedsPinch {
    const val STEPS = 5

    /** The current step, from the layout and the density; null on Folder chips. */
    fun current(): Int? = when (FeedsLayoutPrefs.layout) {
        FeedsLayout.CompactList -> 0
        FeedsLayout.Standard -> 1 + me.ash.reader.brief.ui.FeedDensity.level
        FeedsLayout.FolderTiles -> 4
        FeedsLayout.FolderChips -> null
    }

    /** One pinch: [dir] +1 (out) or -1 (in). Returns the step it landed on, or null when nothing changed. */
    fun step(context: Context, dir: Int): Int? {
        FeedsLayoutPrefs.init(context)
        me.ash.reader.brief.ui.FeedDensity.init(context)
        val now = current()
        val next = when {
            now == null -> if (dir < 0) 4 else return null
            else -> (now + dir).coerceIn(0, STEPS - 1)
        }
        if (next == now) return next
        when (next) {
            0 -> FeedsLayoutPrefs.set(context, FeedsLayout.CompactList)
            4 -> FeedsLayoutPrefs.set(context, FeedsLayout.FolderTiles)
            else -> {
                FeedsLayoutPrefs.set(context, FeedsLayout.Standard)
                me.ash.reader.brief.ui.FeedDensity.set(context, next - 1)
            }
        }
        return next
    }
}
