package me.ash.reader.brief.ui.adaptive

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Subject
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FiberManualRecord
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.automirrored.outlined.MenuOpen
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.RssFeed
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SmartDisplay
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import me.ash.reader.brief.app.LedeOverlay
import me.ash.reader.domain.model.general.Filter
import me.ash.reader.domain.model.group.Group
import me.ash.reader.ui.ext.collectAsStateValue
import me.ash.reader.ui.page.home.feeds.FeedsViewModel
import kotlin.math.roundToInt
import me.ash.reader.brief.backup.ledePrefs
import android.text.format.DateUtils
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.DpOffset
import java.util.Date
import me.ash.reader.brief.feeds.FolderAutoIcons
import me.ash.reader.brief.feeds.MediaFolders
import me.ash.reader.brief.player.VideoWindow
import me.ash.reader.brief.ui.LedeDuration
import me.ash.reader.brief.ui.LedeGestures
import me.ash.reader.brief.ui.tapCloses
import me.ash.reader.domain.model.feed.Feed

/*
 * Lede (adaptive UI, owner 9 Dec): desktop-style layouts on tablets and open foldables (840 dp and up),
 * like a desktop RSS reader. Under "Tablet layout" (hold next to Feeds page layout):
 *  - Three panes (default): a sidebar (Unread, Starred, All, Saved, Watch & listen, folders), the folder's
 *    stories, then the story.
 *  - Sidebar + cards: the sidebar beside a grid of picture cards; a story slides in from the right over them.
 *  - List above, story below: one-line stories on top, the story underneath, with a line to drag between.
 *  - Classic: the rail, the Feeds page, then the stories beside the story (as before).
 * The sidebar folds to a strip of icons (remembered); under 1000 dp or upright it is folded and opens over
 * the list. Phones and windows under 840 dp never see any of this.
 */

enum class TabletLayout(val label: String, val desc: String) {
    ThreePanes("Three panes", "Folders on the left, then the stories, then the story"),
    SidebarCards("Sidebar + cards", "Folders on the left, stories as picture cards; a story slides in over them"),
    ListAbove("List above, story below", "One line for each story on top, the story underneath"),
    Classic("Classic", "The rail, the Feeds page, then the stories beside the story"),
}

object LedeDeskPrefs {
    private const val FILE = "lede_desk"
    private var ready = false

    var layout by mutableStateOf(TabletLayout.ThreePanes)
        private set

    /** The sidebar folded to a strip of icons, by choice (it is always folded under 1000 dp or upright). */
    var folded by mutableStateOf(false)
        private set

    /** List above, story below: the list's share of the height. */
    var split by mutableFloatStateOf(0.4f)
        private set

    /** Lede (26 Dec, LookReset): reads the settings file again. */
    internal fun readAgain(context: Context) { ready = false; init(context) }

    fun init(context: Context) {
        if (ready) return
        val p = prefs(context)
        layout = TabletLayout.entries.firstOrNull { it.name == p.getString("layout", null) } ?: TabletLayout.ThreePanes
        folded = p.getBoolean("folded", false)
        split = p.getFloat("split", 0.4f)
        ready = true
    }

    fun setLayout(context: Context, value: TabletLayout) {
        init(context); layout = value; prefs(context).edit { putString("layout", value.name) }
    }

    fun setFolded(context: Context, value: Boolean) {
        init(context); folded = value; prefs(context).edit { putBoolean("folded", value) }
    }

    fun setSplit(context: Context, value: Float) {
        init(context); split = value.coerceIn(0.2f, 0.75f); prefs(context).edit { putFloat("split", split) }
    }

    private fun prefs(context: Context) = context.applicationContext.ledePrefs(FILE)
}

object LedeDesk {
    /** The folded sidebar opened over the list. */
    var sidebarOpen by mutableStateOf(false)
    const val SIDEBAR = 236
    const val STRIP = 72
}

/** Sidebar + cards: stories to a row (0: not the grid). */
val LocalDeskGrid = compositionLocalOf { 0 }

/** List above, story below: one line for each story. */
val LocalDeskLines = compositionLocalOf { false }

/** The story open now, to mark its line. */
val LocalDeskOpenId = compositionLocalOf<String?> { null }

/** The tablet layout in use now, or null (phones, under 840 dp, Classic, the first run, a full-screen video). */
@Composable
fun ledeDeskLayout(onStartup: Boolean = false): TabletLayout? {
    LedeDeskPrefs.init(LocalContext.current)
    if (!LocalLedeWindow.current.isExpanded || onStartup) return null
    if (VideoWindow.fullscreen || VideoWindow.inPip) return null
    return LedeDeskPrefs.layout.takeIf { it != TabletLayout.Classic }
}

/** Room for the open sidebar: 1000 dp and up, held sideways. */
@Composable
fun deskSidebarRoom(): Boolean = LocalLedeWindow.current.let { it.widthDp >= 1000.dp && it.widthDp > it.heightDp }

@Composable
fun deskSidebarFolded(): Boolean = LedeDeskPrefs.folded || !deskSidebarRoom()

/** The sidebar's width now, with the start-side insets it takes. */
@Composable
fun deskSidebarWidth(): Dp =
    (if (deskSidebarFolded()) LedeDesk.STRIP.dp else LedeDesk.SIDEBAR.dp) +
        LedeRailInsets.asPaddingValues().calculateStartPadding(LocalLayoutDirection.current)

class DeskActions(
    /** Shows the story list (the filter is already set). */
    val openList: () -> Unit,
    /** Back to the Feeds page (Discover, the Front page and Settings open over it). */
    val toFeeds: () -> Unit,
    val addFeeds: () -> Unit,
)

/**
 * The sidebar: in place of the rail ([overlay] false), or opened over the list from the folded strip.
 */
@Composable
fun LedeSidebar(folded: Boolean, actions: DeskActions, overlay: Boolean = false) {
    val context = LocalContext.current
    val feeds: FeedsViewModel = hiltViewModel()
    val filterState = feeds.filterStateFlow.collectAsStateValue()
    val groups = feeds.groupWithFeedsListFlow.collectAsStateValue()
    MediaFolders.init(context)
    val g = LedeGestures
    val page = LedeOverlay.page.takeIf { LedeOverlay.progress > 0.5f || LedeOverlay.isOpen }
    val inList = page == null
    val saved = groups.firstOrNull { me.ash.reader.brief.feeds.isSavedGroup(it.group) }
    val media = groups.filter { it !== saved && MediaFolders.kindOf(it.group) != null }
    val folders = groups.filter { it !== saved && MediaFolders.kindOf(it.group) == null }
    val room = deskSidebarRoom()
    // A phone on its side: everything scrolls together, so the folders get room.
    val short = LocalLedeWindow.current.isShort
    val bottomRows: @Composable () -> Unit = {
        SideRow(folded, "All feeds", Icons.Outlined.RssFeed, false) { LedeDesk.sidebarOpen = false; LedeOverlay.close(); actions.toFeeds() }
        if (!g.hideForYou) SideRow(folded, "Discover", Icons.Outlined.Explore, page == LedeOverlay.Page.Discover) {
            LedeDesk.sidebarOpen = false; actions.toFeeds(); LedeOverlay.open(LedeOverlay.Page.Discover)
        }
        if (!g.hideBriefing) SideRow(folded, "Front page", Icons.Outlined.Newspaper, page == LedeOverlay.Page.Front) {
            LedeDesk.sidebarOpen = false; actions.toFeeds(); LedeOverlay.open(LedeOverlay.Page.Front)
        }
        SideRow(folded, "Add feeds", Icons.Outlined.Add, false) { LedeDesk.sidebarOpen = false; LedeOverlay.close(); actions.addFeeds() }
        SideRow(folded, "Settings", Icons.Outlined.Settings, page == LedeOverlay.Page.Settings) {
            LedeDesk.sidebarOpen = false; actions.toFeeds(); LedeOverlay.open(LedeOverlay.Page.Settings)
        }
    }

    fun pick(f: Filter? = null, group: Group? = null) {
        feeds.changeFilter(
            if (group == null) filterState.copy(filter = f ?: filterState.filter, group = null, feed = null)
            else filterState.copy(group = group, feed = null),
        )
        LedeDesk.sidebarOpen = false
        actions.openList()
    }
    fun isTop(f: Filter) = inList && filterState.group == null && filterState.feed == null && filterState.filter == f
    fun isGroup(group: Group) = inList && filterState.group?.id == group.id && filterState.feed == null

    // Lede (owner, 21 Dec): each folder wears an icon picked for its name (see FolderAutoIcons); yours always wins.
    LaunchedEffect(folders.map { it.group.id to it.group.name }) {
        FolderAutoIcons.fill(context, folders.map { it.group.id to it.group.name })
    }
    val line = MaterialTheme.colorScheme.outlineVariant
    val startInset = if (overlay) 0.dp else LedeRailInsets.asPaddingValues().calculateStartPadding(LocalLayoutDirection.current)
    Column(
        Modifier
            .width((if (folded) LedeDesk.STRIP.dp else LedeDesk.SIDEBAR.dp) + startInset)
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .then(if (overlay) Modifier else Modifier.drawWithContent {
                drawContent()
                drawRect(line, topLeft = Offset(size.width - 1.dp.toPx(), 0f), size = Size(1.dp.toPx(), size.height))
            })
            .windowInsetsPadding(LedeRailInsets)
            .padding(horizontal = if (folded) 8.dp else 12.dp),
    ) {
        Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = {
                if (overlay) LedeDesk.sidebarOpen = false
                else if (room) LedeDeskPrefs.setFolded(context, !LedeDeskPrefs.folded)
                else LedeDesk.sidebarOpen = true
            }) {
                Icon(if (folded) Icons.Outlined.Menu else Icons.AutoMirrored.Outlined.MenuOpen, contentDescription = if (folded) "Open the sidebar" else "Fold the sidebar")
            }
            if (!folded) Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_lede), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 4.dp))
        }
        BoxWithConstraints(Modifier.weight(1f)) {
        // Lede (owner, 21 Dec): folded, the folders fit the strip: rows of 40 dp, and when they still don't fit, the
        // last place is "+N", which lists the rest with their names and counts beside the strip. The strip doesn't scroll.
        // Lede (25 Dec): on a foldable's inner screen less than one folder row was left, so "+N" was cut in half: the rows
        // above give up a little height for it (48 dp, down to 40).
        val tops = 3 + (if (saved != null) 1 else 0) + media.size
        val rules = (if (media.isNotEmpty()) 17 else 0) + 17
        val topRow = if (folded && !short && folders.isNotEmpty()) ((maxHeight.value - rules - 40f) / tops).coerceIn(40f, 48f) else 48f
        val fixedRows = tops * topRow + rules
        val fit = if (folded && !short) ((maxHeight.value - fixedRows) / 40f + 0.01f).toInt().coerceAtLeast(1) else Int.MAX_VALUE
        val shown = if (folders.size > fit) folders.take(fit - 1) else folders
        val rest = folders.drop(shown.size)
        LazyColumn(Modifier.fillMaxSize()) {
            item { SideRow(folded, "Unread", Icons.Outlined.FiberManualRecord, isTop(Filter.Unread), tall = topRow) { pick(Filter.Unread) } }
            item { SideRow(folded, "Starred", Icons.Outlined.StarOutline, isTop(Filter.Starred), tall = topRow) { pick(Filter.Starred) } }
            item { SideRow(folded, "All", Icons.AutoMirrored.Outlined.Subject, isTop(Filter.All), tall = topRow) { pick(Filter.All) } }
            if (saved != null) item { SideRow(folded, "Saved", Icons.Outlined.Bookmark, isGroup(saved.group), count(saved.feeds), tall = topRow) { pick(group = saved.group) } }
            if (media.isNotEmpty()) {
                item { SideHeading(folded, "WATCH & LISTEN") }
                items(media, key = { "m" + it.group.id }) { m ->
                    val icon = if (MediaFolders.kindOf(m.group) == MediaFolders.Kind.Audio) Icons.Outlined.Headphones else Icons.Outlined.SmartDisplay
                    SideRow(folded, m.group.name, icon, isGroup(m.group), count(m.feeds), tall = topRow) { pick(group = m.group) }
                }
            }
            if (folders.isNotEmpty()) {
                item { SideHeading(folded, "FOLDERS") }
                items(shown, key = { "f" + it.group.id }) { f ->
                    SideRow(folded, f.group.name, FolderAutoIcons.iconFor(f.group.id) ?: Icons.Outlined.Folder, isGroup(f.group), count(f.feeds), compact = true) { pick(group = f.group) }
                }
                if (rest.isNotEmpty()) item("more") {
                    var menu by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
                    Box {
                        Box(
                            Modifier.fillMaxWidth().height(40.dp).clip(RoundedCornerShape(14.dp)).clickable { menu = true },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("+${rest.size}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                        }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, offset = DpOffset(60.dp, (-40).dp)) {
                            rest.forEach { f ->
                                val n = count(f.feeds)
                                DropdownMenuItem(
                                    leadingIcon = { Icon(FolderAutoIcons.iconFor(f.group.id) ?: Icons.Outlined.Folder, null, Modifier.size(20.dp)) },
                                    text = { Text(f.group.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    trailingIcon = { if (n > 0) Text(n.toString(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.SemiBold) },
                                    onClick = { menu = false; pick(group = f.group) },
                                )
                            }
                        }
                    }
                }
            }
            if (short) item { Column(Modifier.padding(top = 12.dp)) { bottomRows() } }
        }
        }
        if (!short) bottomRows()
        Spacer(Modifier.height(8.dp))
    }
}

private fun count(feeds: List<Feed>): Int = feeds.sumOf { it.important }

@Composable
private fun SideHeading(folded: Boolean, text: String) {
    if (folded) {
        Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.width(24.dp).height(1.dp).background(MaterialTheme.colorScheme.outlineVariant))
        }
    } else Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 12.dp, top = 16.dp, bottom = 6.dp),
    )
}

@Composable
private fun SideRow(folded: Boolean, label: String, icon: ImageVector, selected: Boolean, count: Int = 0, compact: Boolean = false, tall: Float = 48f, onClick: () -> Unit) {
    val bg = if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent
    val fg = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface
    if (folded) {
        Box(
            Modifier.fillMaxWidth().height(if (compact) 40.dp else tall.dp).padding(vertical = 2.dp).clip(RoundedCornerShape(14.dp)).background(bg).selectable(selected, role = Role.Tab, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = if (count > 0) "$label, $count unread" else label, tint = fg, modifier = Modifier.size(22.dp))
            // Lede (owner, 21 Dec): a dot where a folder has unread stories (the strip has no room for the number).
            if (compact && count > 0) Box(
                Modifier.align(Alignment.Center).padding(start = 22.dp, bottom = 18.dp).size(7.dp)
                    .background(MaterialTheme.colorScheme.tertiary, CircleShape)
            )
        }
        return
    }
    Row(
        Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(14.dp)).background(bg).selectable(selected, role = Role.Tab, onClick = onClick).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
        Text(
            label, style = MaterialTheme.typography.bodyLarge, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(start = 14.dp),
            fontWeight = if (selected) FontWeight.SemiBold else null,
        )
        if (count > 0) Text(count.toString(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 8.dp)) // Lede (25 Dec): a long name ran into its count
    }
}

/** The folded sidebar opened over the list, with a dimmed list behind it. */
@Composable
fun DeskSidebarOverlay(actions: DeskActions) {
    if (LedeDesk.sidebarOpen) BackHandler { LedeDesk.sidebarOpen = false }
    AnimatedVisibility(LedeDesk.sidebarOpen, enter = fadeIn(), exit = fadeOut()) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.32f)).tapCloses { LedeDesk.sidebarOpen = false })
    }
    AnimatedVisibility(
        LedeDesk.sidebarOpen,
        enter = slideInHorizontally { -it } + fadeIn(),
        exit = slideOutHorizontally { -it } + fadeOut(),
    ) {
        LedeSidebar(folded = false, actions = actions, overlay = true)
    }
}

/**
 * Sidebar + cards and List above, story below: the list and the story together, in place of the
 * two side-by-side panes.
 */
@Composable
fun DeskListStory(
    layout: TabletLayout,
    storyOpen: Boolean,
    onClose: () -> Unit,
    list: @Composable () -> Unit,
    story: @Composable () -> Unit,
) {
    val context = LocalContext.current
    if (storyOpen) BackHandler { onClose() }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val width = maxWidth
        val height = maxHeight
        if (layout == TabletLayout.SidebarCards) {
            val columns = when { width < height -> 2; deskSidebarFolded() && LedeDeskPrefs.folded -> 4; else -> 3 }
            CompositionLocalProvider(LocalDeskGrid provides columns) {
                ProvidePaneWidth(width) { list() }
            }
            AnimatedVisibility(storyOpen, enter = fadeIn(tween(LedeDuration.Standard)), exit = fadeOut(tween(LedeDuration.Standard))) {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.32f)).tapCloses { onClose() })
            }
            val sheet = if (width < height) width * 0.9f else maxOf(width * 0.62f, minOf(width, 560.dp))
            val density = LocalDensity.current
            var drag by remember { mutableFloatStateOf(0f) }
            AnimatedVisibility(
                storyOpen,
                modifier = Modifier.align(Alignment.CenterEnd),
                enter = slideInHorizontally(tween(LedeDuration.Standard)) { it },
                exit = slideOutHorizontally(tween(LedeDuration.Standard)) { it },
            ) {
                Box(
                    Modifier
                        .width(sheet)
                        .fillMaxHeight()
                        .offset { IntOffset(drag.roundToInt(), 0) }
                        .draggable(
                            orientation = Orientation.Horizontal,
                            state = rememberDraggableState { d -> drag = (drag + d).coerceAtLeast(0f) },
                            onDragStopped = { v ->
                                val far = drag > with(density) { 120.dp.toPx() } || v > 1500f
                                if (far) onClose()
                                drag = 0f
                            },
                        )
                        .background(MaterialTheme.colorScheme.surface),
                ) { story() }
            }
        } else {
            val split = LedeDeskPrefs.split
            var live by remember { mutableFloatStateOf(split) }
            val density = LocalDensity.current
            Column(Modifier.fillMaxSize()) {
                val listHeight = if (storyOpen) height * live else height
                Box(Modifier.fillMaxWidth().height(listHeight)) {
                    CompositionLocalProvider(LocalDeskLines provides true) {
                        ProvidePaneWidth(width) { list() }
                    }
                }
                if (storyOpen) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .draggable(
                                orientation = Orientation.Vertical,
                                state = rememberDraggableState { d ->
                                    live = (live + with(density) { d.toDp() } / height).coerceIn(0.2f, 0.75f)
                                },
                                onDragStopped = { LedeDeskPrefs.setSplit(context, live) },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(Modifier.width(40.dp).height(4.dp).clip(CircleShape).background(MaterialTheme.colorScheme.outline))
                    }
                    Box(Modifier.fillMaxWidth().weight(1f)) { story() }
                }
            }
        }
    }
}

/** List above, story below: one line for a story (unread dot, feed, title, time). */
@Composable
fun DeskLineRow(
    title: String,
    feedName: String,
    date: Date,
    isUnread: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val now = remember { System.currentTimeMillis() }
    val time = remember(date) {
        DateUtils.getRelativeTimeSpanString(
            date.time, now, DateUtils.MINUTE_IN_MILLIS, DateUtils.FORMAT_ABBREV_RELATIVE,
        ).toString()
    }
    Row(
        Modifier
            .fillMaxWidth()
            .height(40.dp)
            .background(if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(if (isUnread) MaterialTheme.colorScheme.primary else Color.Transparent))
        Text(
            feedName, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(150.dp),
        )
        Text(
            title, style = MaterialTheme.typography.bodyMedium,
            color = if (isUnread) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (isUnread) FontWeight.SemiBold else null,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
        )
        Text(time, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}

/** Sidebar + cards: one row of the grid. */
@Composable
fun DeskGridRow(columns: Int, cells: List<@Composable (Modifier) -> Unit>) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.Top,
    ) {
        for (i in 0 until columns) {
            val c = cells.getOrNull(i)
            if (c != null) c(Modifier.weight(1f)) else Spacer(Modifier.weight(1f))
        }
    }
}
