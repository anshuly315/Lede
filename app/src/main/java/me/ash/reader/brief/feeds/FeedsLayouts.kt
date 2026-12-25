package me.ash.reader.brief.feeds

import android.content.Context
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.compositeOver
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
import androidx.compose.ui.draw.drawBehind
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
import me.ash.reader.brief.motion.holdCapture
import me.ash.reader.brief.motion.rememberHoldCapture
import me.ash.reader.domain.model.feed.Feed
import me.ash.reader.domain.model.group.Group
import me.ash.reader.domain.model.group.GroupWithFeed
import me.ash.reader.ui.component.FeedIcon
import me.ash.reader.brief.backup.ledePrefs
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import me.ash.reader.brief.foryou.TopicFolders
import me.ash.reader.brief.motion.HoldCapture
import me.ash.reader.brief.motion.HoldMenu
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.FeedDensity
import me.ash.reader.brief.ui.LedeText
import me.ash.reader.brief.ui.adaptive.LocalLedeWindow
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle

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

    /** Lede (26 Dec, LookReset): reads the settings file again. */
    internal fun readAgain(context: Context) { ready = false; init(context) }

    fun init(context: Context) {
        if (ready) return
        val name = context.applicationContext.ledePrefs(FILE).getString("layout", null)
        layout = FeedsLayout.entries.firstOrNull { it.name == name } ?: FeedsLayout.Standard
        val w = context.applicationContext.ledePrefs(FILE).getString("wide", null) // Lede (adaptive UI)
        wide = FeedsWideLayout.entries.firstOrNull { it.name == w } ?: FeedsWideLayout.SideColumn
        context.applicationContext.ledePrefs(FILE).let {
            folderLine = it.getBoolean("folderLine", true)
            folderTint = it.getBoolean("folderTint", false)
            lightFeeds = it.getBoolean("lightFeeds", true)
            rowIcons = it.getBoolean("rowIcons", false)
            countPills = it.getBoolean("countPills", false)
        }
        ready = true
    }

    fun set(context: Context, value: FeedsLayout) {
        layout = value
        context.applicationContext.ledePrefs(FILE).edit { putString("layout", value.name) }
    }

    /** Lede (owner, 13 Dec): a coloured folder's row gets a thin line in its colour at the start edge (on by default). */
    var folderLine by mutableStateOf(true)
        private set
    /** Lede (owner, 13 Dec): a coloured folder's row gets a faint wash of its colour (off by default). */
    var folderTint by mutableStateOf(false)
        private set

    fun setFolderLine(context: Context, on: Boolean) {
        folderLine = on
        context.applicationContext.ledePrefs(FILE).edit { putBoolean("folderLine", on) }
    }

    /** Lede (owner, 14 Dec): Expressive: an open folder's feeds as lighter cards on the folder's own card (on), or as before (off). */
    var lightFeeds by mutableStateOf(true)
        private set

    fun setLightFeeds(context: Context, on: Boolean) {
        lightFeeds = on
        context.applicationContext.ledePrefs(FILE).edit { putBoolean("lightFeeds", on) }
    }

    /** Lede (owner, 14 Dec): the pinch step after Roomy: roomy rows that also show the folder's feed icons under its name. */
    var rowIcons by mutableStateOf(false)
        private set

    fun setRowIcons(context: Context, on: Boolean) {
        rowIcons = on
        context.applicationContext.ledePrefs(FILE).edit { putBoolean("rowIcons", on) }
    }

    /** Lede (owner, 21 Dec): the unread counts on Feeds sit in pills, as before design round 2 (off: plain numbers). */
    var countPills by mutableStateOf(false)
        private set

    fun setCountPills(context: Context, on: Boolean) {
        countPills = on
        context.applicationContext.ledePrefs(FILE).edit { putBoolean("countPills", on) }
    }

    fun setFolderTint(context: Context, on: Boolean) {
        folderTint = on
        context.applicationContext.ledePrefs(FILE).edit { putBoolean("folderTint", on) }
    }

    /** Lede (adaptive UI, owner 9 Dec): the Feeds page on wide screens (840 dp and up, with the rail). */
    var wide by mutableStateOf(FeedsWideLayout.SideColumn)
        private set

    fun setWide(context: Context, value: FeedsWideLayout) {
        wide = value
        context.applicationContext.ledePrefs(FILE).edit { putString("wide", value.name) }
    }
}

/** Lede (adaptive UI, owner 9 Dec): how the Feeds page uses a wide screen. Phones always have one column. */
enum class FeedsWideLayout(val label: String, val desc: String) {
    SideColumn("Folders + side column", "Saved, Watch & listen and the recap on the right"),
    OneColumn("One centred column", "Everything in one column in the middle, as on a phone"),
}

/** Saved, Watch & listen and the recap go in the side column: a wide window, and that layout picked. */
@Composable
fun feedsSideColumn(): Boolean =
    LocalLedeWindow.current.isExpanded && FeedsLayoutPrefs.wide == FeedsWideLayout.SideColumn

/** What a row on the Feeds page can do, whatever the layout. */
class FeedsActions(
    val openGroup: (Group) -> Unit,
    val openFeed: (Feed) -> Unit,
    val groupOptions: (Group) -> Unit,
    val feedOptions: (Feed) -> Unit,
    /** Lede (owner, 14 Dec): a held folder's menu card (lifts the tile or heading behind the capture); null = its options sheet. */
    val groupHold: ((GroupWithFeed, HoldCapture) -> Unit)? = null,
) {
    fun holdGroup(gwf: GroupWithFeed, capture: HoldCapture) {
        val hold = groupHold
        if (hold != null && HoldMenu.enabled) hold(gwf, capture) else groupOptions(gwf.group)
    }
}

/** Compact list: headings and slim rows, all feeds shown. */
fun LazyListScope.compactFeedsList(list: List<GroupWithFeed>, actions: FeedsActions) {
    list.forEach { (group, feeds) ->
        item(key = "c-g-" + group.id) {
            CompactGroupHeading(GroupWithFeed(group, feeds), feeds.sumOf { it.important }, actions)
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

/** Lede (owner, 26 Dec): the Compact list and the Folder chips as the preview in Settings shows them (FeedsSampleList). */
@Composable
internal fun CompactSample(gwf: GroupWithFeed, actions: FeedsActions) {
    CompactGroupHeading(gwf, gwf.feeds.sumOf { it.important }, actions)
    gwf.feeds.forEach { SlimFeedRow(it, actions) }
}

@Composable
internal fun ChipsSample(list: List<GroupWithFeed>, actions: FeedsActions) {
    Row(Modifier.padding(horizontal = 16.dp).padding(bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        list.forEachIndexed { i, gwf -> FolderChip(gwf, selected = i == 0, actions) }
    }
    list.first().feeds.forEach { SlimFeedRow(it, actions) }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SlimRow(onClick: () -> Unit, onLongClick: () -> Unit, content: @Composable RowScope.() -> Unit) {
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
private fun CompactGroupHeading(gwf: GroupWithFeed, count: Int, actions: FeedsActions) {
    val group = gwf.group
    val cap = rememberHoldCapture()
    Column(Modifier.holdCapture(cap)) {
        Spacer(Modifier.height(10.dp))
        SlimRow(onClick = { actions.openGroup(group) }, onLongClick = { actions.holdGroup(gwf, cap) }) {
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
            if (count > 0) CountPill(count) // Lede (owner, 14 Dec): the folder's count is a pill on the right in every layout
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
    val density = LocalDensity.current
    val w = androidx.compose.runtime.remember(style, measurer, density) { with(density) { measurer.measure("888", style).size.width.toDp() } }
    Text(
        n.toString(),
        style = style,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        maxLines = 1,
        modifier = Modifier.padding(start = 8.dp).widthIn(min = w),
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun FolderTile(gwf: GroupWithFeed, actions: FeedsActions, modifier: Modifier) {
    val (group, feeds) = gwf
    val cap = rememberHoldCapture() // Lede (owner, 14 Dec): the tile lifts and its menu card opens beside it
    // Lede (owner, 14 Dec): the folder tint is an extra (off by default): a soft wash of the folder's colour over the tile.
    val base = MaterialTheme.colorScheme.surfaceContainerHigh
    val look = folderRowLook(group.id) // Lede (owner, 18 Dec): the folder's own choice, else the switch for all folders
    val fill = if (look != null && look.tint) look.colour.copy(alpha = 0.14f).compositeOver(base) else base
    Surface(
        shape = RoundedCornerShape(Corner.row(18.dp)), // Lede: follows Classic and E-ink
        color = fill,
        modifier = modifier
            .holdCapture(cap)
            .clip(RoundedCornerShape(Corner.row(18.dp)))
            .combinedClickable(onClick = { actions.openGroup(group) }, onLongClick = { actions.holdGroup(gwf, cap) }),
    ) {
        // Lede (owner, 14 Dec): the same order as before (icon and count, name, feeds, their icons), a little tighter so
        // the tile is no taller, and more of the folder's feed icons.
        // Lede (owner, 14 Dec): in Classic a coloured folder's tile carries a short tab of its colour on the top edge,
        // above the icon. It is the tile's form of the side line, so the "Side line" switch turns it off too.
        val classicTab = look != null && look.line &&
            BriefStyle.design == DesignStyle.Classic && !BriefStyle.paper
        Column(
            Modifier
                .then(
                    if (classicTab && look != null) Modifier.drawBehind {
                        drawRect(look.colour, topLeft = Offset(12.dp.toPx(), 0f), size = Size(36.dp.toPx(), 3.dp.toPx()))
                    } else Modifier
                )
                .padding(horizontal = 12.dp, vertical = 11.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GroupIconTile(group.id, size = 30.dp)
                Spacer(Modifier.weight(1f))
                val n = feeds.sumOf { it.important }
                if (n > 0) CountPill(n)
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    group.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = folderNameFont(), // Lede (owner, 14 Dec): serif in Classic
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false).padding(end = 6.dp),
                )
                OwnLookDot("group:" + group.id)
            }
            // Lede (owner, 19 Dec): a topic folder from Discover shows its words instead of its feed count.
            @Suppress("UNUSED_VARIABLE") val tv = TopicFolders.version
            val topic = TopicFolders.of(LocalContext.current, group.id)
            Text(
                topic?.let { TopicFolders.line(it) } ?: if (feeds.size == 1) "1 feed" else "${feeds.size} feeds",
                style = MaterialTheme.typography.bodySmall,
                color = if (topic != null) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
            FeedIconStack(feeds, max = 6, size = 26.dp, ring = fill) // Lede (owner, 14 Dec): larger, easier to see (was 20 dp)
        }
    }
}

/**
 * Lede (owner, 14 Dec): a folder's feed icons as a short row: overlapping circles with a ring in the row's own
 * colour, at most [max] places, the last a "+N" chip when there are more. In E-ink the icons stand apart, each in
 * a small square outline, never overlapping (overlap reads as a smudge there).
 */
@Composable
fun FeedIconStack(feeds: List<Feed>, max: Int, size: Dp, ring: Color, modifier: Modifier = Modifier) {
    if (feeds.isEmpty()) return
    val paper = BriefStyle.paper
    val shown = if (feeds.size > max) feeds.take(max - 1) else feeds
    val more = feeds.size - shown.size
    val ink = MaterialTheme.colorScheme.onSurface
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(if (paper) 3.dp else -(size / 3.5f)), verticalAlignment = Alignment.CenterVertically) {
        shown.forEach { feed ->
            Box(
                if (paper) Modifier.size(size).border(1.dp, ink, RoundedCornerShape(3.dp)).padding(2.dp)
                else Modifier.size(size).clip(CircleShape).background(ring).padding(1.5.dp).clip(CircleShape),
                contentAlignment = Alignment.Center,
            ) { FeedIcon(feedName = feed.name, iconUrl = feed.icon, size = if (paper) size - 4.dp else size - 3.dp) }
        }
        if (more > 0) Box(
            if (paper) Modifier.height(size).border(1.dp, ink, RoundedCornerShape(3.dp)).padding(horizontal = 3.dp)
            else Modifier.height(size).clip(CircleShape).background(ring).padding(1.5.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest).padding(horizontal = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text("+$more", style = MaterialTheme.typography.labelSmall.copy(fontSize = LedeText.Floor, fontFeatureSettings = "tnum", letterSpacing = 0.sp), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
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
            .clip(Corner.Full)
            .background(if (selected) colours.secondaryContainer else colours.surfaceContainerHigh)
            .combinedClickable(
                onClick = { if (selected) actions.openGroup(group) else FeedsLayoutPrefs.chipGroup = group.id },
                onLongClick = { actions.groupOptions(group) },
            )
            .semantics { role = Role.Tab; this.selected = selected }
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
    DropdownMenuItem(
        text = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_open)) },
        leadingIcon = { Icon(Icons.AutoMirrored.Outlined.OpenInNew, null) },
        onClick = { close(); onOpen() },
    )
    DropdownMenuItem(
        text = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_mark_all_as_read)) },
        leadingIcon = { Icon(Icons.Outlined.DoneAll, null) },
        onClick = { close(); onMarkRead() },
    )
    DropdownMenuItem(
        text = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_options)) },
        leadingIcon = { Icon(Icons.Outlined.Tune, null) },
        onClick = { close(); onOptions() },
    )
    if (onLook != null) DropdownMenuItem(
        text = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_colour_and_icon)) },
        leadingIcon = { Icon(Icons.Outlined.Palette, null) },
        onClick = { close(); onLook() },
    )
}

/**
 * Lede (owner, 12 Dec; six steps since 14 Dec): the Feeds page's pinch ladder over the layout and the density:
 * 0 = Compact list; 1 = Standard, Compact density; 2 = Standard, Standard density (the default);
 * 3 = Standard, Roomy; 4 = Roomy with the folder's feed icons under its name; 5 = Folder tiles.
 * Folder chips stays a menu pick; pinching in from it goes to the tiles.
 */
object FeedsPinch {
    const val STEPS = 6
    private const val TILES = 5

    /** The current step, from the layout, the density and the feed icons switch; null on Folder chips. */
    fun current(): Int? = when (FeedsLayoutPrefs.layout) {
        FeedsLayout.CompactList -> 0
        FeedsLayout.Standard ->
            if (FeedDensity.level == 2 && FeedsLayoutPrefs.rowIcons) 4 else 1 + FeedDensity.level
        FeedsLayout.FolderTiles -> TILES
        FeedsLayout.FolderChips -> null
    }

    /** One pinch: [dir] +1 (out) or -1 (in). Returns the step it landed on, or null when nothing changed. */
    fun step(context: Context, dir: Int): Int? {
        FeedsLayoutPrefs.init(context)
        FeedDensity.init(context)
        val now = current()
        val next = when {
            now == null -> if (dir < 0) TILES else return null
            else -> (now + dir).coerceIn(0, STEPS - 1)
        }
        if (next == now) return next
        when (next) {
            0 -> FeedsLayoutPrefs.set(context, FeedsLayout.CompactList)
            TILES -> FeedsLayoutPrefs.set(context, FeedsLayout.FolderTiles)
            else -> {
                FeedsLayoutPrefs.set(context, FeedsLayout.Standard)
                FeedDensity.set(context, (next - 1).coerceAtMost(2))
                FeedsLayoutPrefs.setRowIcons(context, next == 4)
            }
        }
        return next
    }
}
