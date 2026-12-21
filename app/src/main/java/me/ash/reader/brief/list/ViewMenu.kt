package me.ash.reader.brief.list

import androidx.compose.material.icons.outlined.Swipe
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.North
import androidx.compose.material.icons.outlined.SouthWest
import androidx.compose.material.icons.outlined.SouthEast
import androidx.compose.material.icons.outlined.Title
import androidx.compose.material.icons.outlined.CallToAction
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Notes
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.RssFeed
import androidx.compose.material.icons.outlined.Restore
import me.ash.reader.brief.ui.selectedLookClip
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.outlined.DensityLarge
import androidx.compose.material.icons.outlined.DensitySmall
import androidx.compose.foundation.layout.width
import kotlin.math.roundToInt
import androidx.compose.ui.unit.sp
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import me.ash.reader.brief.ui.LedeFilterChip as FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.paging.compose.LazyPagingItems
import kotlinx.coroutines.flow.first
import me.ash.reader.brief.media.ArticleMedia
import me.ash.reader.brief.media.MediaFiles
import me.ash.reader.brief.ui.JoinedChoices
import me.ash.reader.brief.ui.JoinedLabel
import me.ash.reader.brief.ui.style.BriefLook
import me.ash.reader.brief.ui.style.ListDensity
import me.ash.reader.brief.ui.style.ListMode
import me.ash.reader.domain.model.article.ArticleFlowItem
import me.ash.reader.infrastructure.preference.FlowArticleListDescPreference
import me.ash.reader.infrastructure.preference.FlowArticleListFeedIconPreference
import me.ash.reader.infrastructure.preference.FlowArticleListFeedNamePreference
import me.ash.reader.infrastructure.preference.FlowArticleListImagePreference
import me.ash.reader.infrastructure.preference.FlowArticleListTimePreference
import me.ash.reader.infrastructure.preference.LocalFlowArticleListDesc
import me.ash.reader.infrastructure.preference.LocalFlowArticleListFeedIcon
import me.ash.reader.infrastructure.preference.LocalFlowArticleListFeedName
import me.ash.reader.infrastructure.preference.LocalFlowArticleListImage
import me.ash.reader.infrastructure.preference.LocalFlowArticleListTime
import me.ash.reader.infrastructure.preference.LocalSortUnreadArticles
import me.ash.reader.infrastructure.preference.SortUnreadArticlesPreference
import me.ash.reader.ui.component.base.RYSwitch
import me.ash.reader.ui.page.nav3.key.Route

/**
 * Lede: opens a settings page (set by the app's navigation): a long press on a View menu row goes
 * to the setting it mirrors, blinking it when [title] names its row.
 */
var openSettingsPage: ((Route, String?) -> Unit)? = null

/**
 * Lede: the View menu of an article list (⋮ in its top bar), in two tabs like FeedMe's: Style
 * (theme, font, size, line height, spacing) and Layout (order, layout, what each story shows, and
 * the Show filter). The chip at the top says whom the choices are for: this feed or group only, or
 * All lists (the same settings as Settings → Lists, so both always agree).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ViewSheet(listKey: String?, listName: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    ListLook.init(context)
    BriefLook.init(context)
    @Suppress("UNUSED_VARIABLE") val v = ListLook.version
    // Edits go to this list only, or to All lists.
    var onlyHere by remember { mutableStateOf(listKey != null) }
    val key = if (onlyHere) listKey else null
    var tab by remember { mutableIntStateOf(0) }
    val own = if (key != null) ListLook.style(key) else ListStyle()
    val all = ListLook.all()

    // The app-wide values of the settings that already existed.
    val gDesc = LocalFlowArticleListDesc.current
    val gImage = LocalFlowArticleListImage.current.value
    val gIcon = LocalFlowArticleListFeedIcon.current.value
    val gName = LocalFlowArticleListFeedName.current.value
    val gTime = LocalFlowArticleListTime.current.value
    val gAscending = LocalSortUnreadArticles.current.value

    val mode = if (key != null) ListLook.mode(key) else BriefLook.mode
    val density = own.density ?: BriefLook.density
    val fontPct = own.fontPct ?: BriefLook.listFontPct
    val line = own.lineHeightPct ?: all.lineHeightPct ?: ListLook.LINE_DEFAULT
    val font = own.font ?: all.font ?: ListFont.App
    val side = own.sideMargin ?: all.sideMargin ?: ListLook.SIDE_DEFAULT
    val gap = own.gap ?: all.gap ?: ListLook.GAP_DEFAULT
    val padH = own.padH ?: all.padH ?: ListLook.PAD_H_DEFAULT
    val padV = own.padV ?: all.padV ?: if (density == ListDensity.Compact) ListLook.PAD_V_COMPACT else ListLook.PAD_V_DEFAULT
    val theme = own.theme ?: all.theme ?: LedeTheme.Normal
    val ascending = own.ascending ?: all.ascending ?: gAscending
    val showAuthor = own.showAuthor ?: all.showAuthor ?: false
    val showDesc = own.showDesc ?: (gDesc.value != 0)
    val showImage = own.showImage ?: gImage
    val showIcon = own.showIcon ?: gIcon
    val showName = own.showName ?: gName
    val showTime = own.showTime ?: gTime
    val colourLine = own.colourLine ?: all.colourLine ?: colourLineByLook

    fun edit(change: (ListStyle) -> ListStyle) = ListLook.update(context, key, change)
    // Lede (owner, 10 Dec): one path for each part, used by the chips and the Layout preview alike;
    // for All lists the app-wide settings change, for one list only its own look does.
    val toggle: (String) -> Unit = { part ->
        // Lede (10 Dec): a log line per toggle, to trace a Thumbnail that switched off during a test.
        android.util.Log.d("LedeView", "toggle $part key=$key author=$showAuthor desc=$showDesc image=$showImage icon=$showIcon name=$showName time=$showTime line=$colourLine")
        when (part) {
            "author" -> edit { it.copy(showAuthor = !showAuthor) }
            "desc" -> { val on = !showDesc
                if (key == null) (if (on) FlowArticleListDescPreference.SHORT else FlowArticleListDescPreference.NONE).put(context, scope) else edit { it.copy(showDesc = on) } }
            "image" -> { val on = !showImage
                if (key == null) (if (on) FlowArticleListImagePreference.ON else FlowArticleListImagePreference.OFF).put(context, scope) else edit { it.copy(showImage = on) } }
            "icon" -> { val on = !showIcon
                if (key == null) (if (on) FlowArticleListFeedIconPreference.ON else FlowArticleListFeedIconPreference.OFF).put(context, scope) else edit { it.copy(showIcon = on) } }
            "name" -> { val on = !showName
                if (key == null) (if (on) FlowArticleListFeedNamePreference.ON else FlowArticleListFeedNamePreference.OFF).put(context, scope) else edit { it.copy(showName = on) } }
            "time" -> { val on = !showTime
                if (key == null) (if (on) FlowArticleListTimePreference.ON else FlowArticleListTimePreference.OFF).put(context, scope) else edit { it.copy(showTime = on) } }
            "line" -> edit { it.copy(colourLine = !colourLine) }
        }
    }
    val open: (Route, String?) -> Unit = { route, title -> onDismiss(); openSettingsPage?.invoke(route, title) }

    // Lede (owner, 6 Dec, after FeedMe's View sheet): a half-height sheet over a dimmed list, so the list
    // itself is the preview; "View" in the middle with a close button, Style / Layout, and FeedMe's names.
    val dark = !with(LedePaper) { MaterialTheme.colorScheme.isLight() }
    // Lede (owner, 6 Dec): the sheet keeps one height (about half the screen) and its options scroll
    // inside it, so scrolling to the lower settings never pushes the sheet up over the list.
    val sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val optionsHeight = (me.ash.reader.brief.ui.adaptive.LocalLedeWindow.current.heightDp * 0.34f) /* adaptive UI: the window's height */
    me.ash.reader.brief.motion.SheetDepth.Track() // Lede (8 Dec motion batch): the page steps back
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        scrimColor = Color.Black.copy(alpha = 0.12f), // light, so the list behind stays readable as the preview
    ) {
        // Lede (owner, 10 Dec): no needless scrolling. The body is as tall as the taller tab; it only scrolls when
        // that would not fit under the status bar, the sheet's header (handle, title, scope chip, tabs) and 16 dp.
        val statusTop = with(androidx.compose.ui.platform.LocalDensity.current) { androidx.compose.foundation.layout.WindowInsets.statusBars.getTop(this).toDp() }
        val navBottom = with(androidx.compose.ui.platform.LocalDensity.current) { androidx.compose.foundation.layout.WindowInsets.navigationBars.getBottom(this).toDp() }
        val hasOwnLook = key != null && ListLook.hasOwn(key)
        val headerDp = 22.dp + 48.dp + (if (listKey != null) 40.dp else 0.dp) + (if (hasOwnLook) 38.dp else 0.dp) + 12.dp + 48.dp
        val bodyCap = (me.ash.reader.brief.ui.adaptive.LocalLedeWindow.current.heightDp - statusTop - navBottom - headerDp - 16.dp).coerceAtLeast(160.dp)
        Column(Modifier.fillMaxWidth().navigationBarsPadding()) {
            Column(Modifier.padding(horizontal = 24.dp)) {
                Box(Modifier.fillMaxWidth()) {
                    Text("View", style = MaterialTheme.typography.titleLarge, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, modifier = Modifier.align(Alignment.Center))
                    androidx.compose.material3.IconButton(onClick = onDismiss, modifier = Modifier.align(Alignment.CenterEnd)) {
                        androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Outlined.Close, contentDescription = "Close")
                    }
                }
                if (listKey != null) Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    // Lede (19 Dec): the button spots are the same on every list, so Buttons shows that instead of the list chip.
                    if (tab == 2) Text("For every list", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp))
                    else ScopeChip(onlyHere, listName) { onlyHere = it }
                }
                // Lede (owner, 11 Dec): "Use All lists' look" sits at the top, a small reset pill under the list chip
                // (it was at the very bottom, under the fold); shown only while this list has a look of its own.
                if (hasOwnLook) Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) { ResetLookPill { ListLook.reset(context, key!!) } }
                Spacer(Modifier.height(12.dp))
                // Lede (owner, 19 Dec, View menu board): a third tab, Buttons, so no tab scrolls.
                JoinedChoices(count = 3, selected = tab, onPick = { tab = it }, modifier = Modifier.height(48.dp)) { i, on -> JoinedLabel(listOf("Style", "Layout", "Buttons")[i], on) }
            }
            Column(
                Modifier.fillMaxWidth().heightIn(max = bodyCap).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(top = 12.dp, bottom = 12.dp), // Lede (owner, 6 Dec evening): as tall as its content, no scrolling
            ) {
            // Lede (owner, 10 Dec): Style and Layout keep the same height. Both tabs are measured, the taller
            // one sets the height, and only the chosen tab is placed (so only it draws and takes touches).
            val tabFade = remember { androidx.compose.animation.core.Animatable(1f) }
            LaunchedEffect(tab) { tabFade.snapTo(0f); tabFade.animateTo(1f, androidx.compose.animation.core.tween(me.ash.reader.brief.ui.LedeDuration.Quick)) }
            androidx.compose.ui.layout.Layout(
                content = { for (t in 0..2) Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (t == 0) {
                        // Lede (owner, 9 Dec): what Text size and Line spacing do, shown on two sample stories drawn
                        // with the list's own text styles; they change as the sliders move.
                        ViewTextSample(fontPct, line, font, showDesc, mode)
                        // Lede (owner, 6 Dec evening): Font and Size share a row; the four margins are one small
                        // drawing of a story row with a slider, so the sheet fits without scrolling.
                        // Lede (owner, 10 Dec): the theme sits beside the font drop-down instead of at the bottom.
                        // At night it offers Dark / AMOLED; on paper it shows the day looks greyed out.
                        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column {
                                Caption("Font", { open(Route.FlowPageStyle, null) })
                                FontPicker(font) { f -> edit { it.copy(font = f) } }
                            }
                            Column(Modifier.weight(1f)) {
                            Caption("Theme", { open(Route.ColorAndStyle, null) })
                            val themeMod = Modifier.fillMaxWidth().height(40.dp)
                            if (me.ash.reader.brief.ui.style.BriefStyle.paper && !dark) {
                                // Lede (owner, 11 Dec): E-ink by day picks its paper, White or Sepia (Color & style's own
                                // setting); at night it shares the Dark | AMOLED row below (E-ink's Black is AMOLED).
                                JoinedChoices(
                                    count = 2, selected = if (me.ash.reader.brief.ui.style.BriefStyle.paperWhite) 0 else 1,
                                    onPick = { i -> me.ash.reader.brief.ui.style.BriefStyle.setPaperWhite(context, i == 0) },
                                    modifier = themeMod,
                                ) { i, on -> JoinedLabel(if (i == 0) "White" else "Sepia", on) }
                            } else if (dark) {
                                val amoled = me.ash.reader.infrastructure.preference.LocalAmoledDarkTheme.current.value
                                val nightScope = androidx.compose.runtime.rememberCoroutineScope()
                                JoinedChoices(
                                    count = 2, selected = if (amoled) 1 else 0,
                                    onPick = { i ->
                                        (if (i == 1) me.ash.reader.infrastructure.preference.AmoledDarkThemePreference.ON
                                        else me.ash.reader.infrastructure.preference.AmoledDarkThemePreference.OFF).put(context, nightScope)
                                    },
                                    modifier = themeMod,
                                ) { i, on -> JoinedLabel(if (i == 0) "Dark" else "AMOLED", on) }
                            } else {
                                JoinedChoices(
                                    count = LedeTheme.entries.size,
                                    selected = LedeTheme.entries.indexOf(theme),
                                    onPick = { i -> edit { it.copy(theme = LedeTheme.entries[i]) } },
                                    modifier = themeMod,
                                ) { i, on -> JoinedLabel(LedeTheme.entries[i].label, on) }
                            }
                            }
                        }
                        TextSlider(
                            name = "Text size", hint = "titles and previews", valueText = "${fontPct.roundToInt()}%",
                            value = fontPct, range = 80f..140f, step = 5f,
                            start = { Text("A", style = MaterialTheme.typography.labelMedium) },
                            end = { Text("A", style = MaterialTheme.typography.titleLarge) },
                        ) { setFontPct(context, key, it) }
                        TextSlider(
                            name = "Line spacing", hint = "previews and long titles", valueText = "${"%.1f".format(line / 100f)}×",
                            value = line, range = 80f..180f, step = 10f,
                            start = { androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Outlined.DensitySmall, null, modifier = Modifier.size(18.dp)) },
                            end = { androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Outlined.DensityLarge, null, modifier = Modifier.size(22.dp)) },
                        ) { v -> edit { it.copy(lineHeightPct = v) } }
                        when {
                            mode == ListMode.Headlines -> MutedNote("Headlines show one line per story, so line spacing has no effect here.")
                            !showDesc -> MutedNote("Previews are off, so line spacing only shows on titles that wrap to two lines.")
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 4.dp))
                        MarginsPicture(side, gap, padH, padV,
                            onSide = { x -> edit { it.copy(sideMargin = x) } },
                            onGap = { x -> edit { it.copy(gap = x) } },
                            onPadH = { x -> edit { it.copy(padH = x) } },
                            onPadV = { x -> edit { it.copy(padV = x) } },
                        )
                    } else if (t == 1) {
                        // Lede (owner, 6 Dec evening): Order and Layout share a row.
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            JoinedChoices(count = 2, selected = if (ascending) 1 else 0, onPick = { i ->
                                val asc = i == 1
                                if (key == null) {
                                    (if (asc) SortUnreadArticlesPreference.Earliest else SortUnreadArticlesPreference.Latest).put(context, scope)
                                    edit { it.copy(ascending = null) }
                                } else edit { it.copy(ascending = asc) }
                                ListLook.reloadList?.invoke()
                            }, modifier = Modifier.weight(1f).height(40.dp)) { i, on -> JoinedLabel(if (i == 0) "Newest" else "Oldest", on) }
                            LayoutPicker(mode) { m -> ListLook.setMode(context, key, m) }
                        }
                        // Lede (owner, 10 Dec): one sample story in this layout; tap a part to show or hide it.
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                            Label("Preview", null)
                            Text("tap a part to show or hide it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = androidx.compose.ui.text.style.TextAlign.End, modifier = Modifier.weight(1f))
                        }
                        LayoutPreview(mode, StoryParts(showAuthor, showDesc, showImage, showIcon, showName, showTime, colourLine, toggle))
                        // Lede (owner, 10 Dec, option A): icon tiles in two rows instead of chips; same settings, same path.
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 6.dp))
                        TilesHeader("On each story", "tap to show or hide", { open(Route.FlowPageStyle, null) })
                        TilesCaption("TOP LINE")
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OptionTile("Feed icon", androidx.compose.material.icons.Icons.Outlined.RssFeed, showIcon, Modifier.weight(1f)) { toggle("icon") }
                            OptionTile("Feed name", androidx.compose.material.icons.Icons.Outlined.Label, showName, Modifier.weight(1f)) { toggle("name") }
                            OptionTile("Author", androidx.compose.material.icons.Icons.Outlined.Person, showAuthor, Modifier.weight(1f)) { toggle("author") }
                            OptionTile("Time", androidx.compose.material.icons.Icons.Outlined.Schedule, showTime, Modifier.weight(1f)) { toggle("time") }
                        }
                        TilesCaption("STORY")
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OptionTile("Summary", androidx.compose.material.icons.Icons.Outlined.Notes, showDesc, Modifier.weight(1f)) { toggle("desc") }
                            OptionTile("Thumbnail", androidx.compose.material.icons.Icons.Outlined.Image, showImage, Modifier.weight(1f)) { toggle("image") }
                            // Lede (owner, 9 Dec): NewsBlur's thin line in each feed's colour, bright while unread.
                            OptionTile("Colour line", colourLineIcon(), colourLine, Modifier.weight(1f), keepColours = true) { toggle("line") }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 6.dp))
                        TilesHeader("Show", "one at a time", null)
                        ShowTiles()
                    } else if (t == 2) {
                        // Lede (owner, 19 Dec): where the list's Mark as read and AI buttons sit (every list), on a tab of its own.
                        ButtonSpots(showHeader = false)
                    }
                } },
                modifier = Modifier.graphicsLayer { alpha = tabFade.value },
            ) { measurables, constraints ->
                val placeables = measurables.map { it.measure(constraints.copy(minHeight = 0)) }
                val height = placeables.maxOf { it.height }
                layout(constraints.maxWidth, height) { placeables[tab].placeRelative(0, 0) }
            }
            }
        }
    }
}

/** Lede: a sample row, drawn with the look being edited, under the View menu's tabs. */
@Composable
private fun ViewPreview(key: String?) {
    val preview = me.ash.reader.ui.page.settings.color.flow.generateArticleWithFeedPreview()
    Surface(
        shape = viewCorner(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, if (viewPaper) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        ListThemed(key) {
            Box(
                Modifier.fillMaxWidth().height(108.dp).background(MaterialTheme.colorScheme.surface)
                    .clipToBounds(),
            ) {
                me.ash.reader.ui.page.home.flow.ArticleItem(
                    feedName = preview.feed.name,
                    feedIconUrl = preview.feed.icon,
                    title = preview.article.title,
                    shortDescription = preview.article.shortDescription,
                    timeString = preview.article.dateString,
                    imgData = me.ash.reader.R.drawable.animation,
                    isStarred = false,
                    isUnread = true,
                    author = preview.article.author,
                )
            }
        }
    }
}

private fun setFontPct(context: android.content.Context, key: String?, value: Float) {
    val v = value.coerceIn(80f, 140f)
    if (key == null) BriefLook.setListFontPct(context, v) else ListLook.update(context, key) { it.copy(fontPct = v) }
}

/** "Technology only ▾" or "All lists ▾". */
@Composable
private fun ScopeChip(onlyHere: Boolean, listName: String, onPick: (Boolean) -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Box {
        // Lede (owner, 21 Dec, board 5 pick A): a quiet line, "For Default only ⌄", instead of the orange pill.
        Row(
            Modifier.clip(RoundedCornerShape(me.ash.reader.brief.ui.Corner.Small)).clickable { menu = true }.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("For ", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                if (onlyHere) "$listName only" else "all lists",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 2.dp).widthIn(max = 180.dp),
            )
            Icon(Icons.Outlined.ExpandMore, contentDescription = "Choose which lists", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        me.ash.reader.brief.ui.BriefDropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(text = { Text("$listName only") }, onClick = { menu = false; onPick(true) })
            DropdownMenuItem(text = { Text("All lists") }, onClick = { menu = false; onPick(false) })
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Label(text: String, onLongClick: (() -> Unit)?, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .then(if (onLongClick != null) Modifier.combinedClickable(onClick = {}, onLongClick = onLongClick) else Modifier)
            .padding(vertical = 2.dp),
    )
}

@Composable
private fun Section(title: String, onLongClick: (() -> Unit)?, content: @Composable () -> Unit) {
    Column {
        Label(title, onLongClick)
        Spacer(Modifier.height(2.dp))
        content()
    }
}

@Composable
private fun ValueRow(title: String, onLongClick: (() -> Unit)?, control: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Label(title, onLongClick, Modifier.weight(1f))
        control()
    }
}

@Composable
private fun SwitchRow(title: String, on: Boolean, onLongClick: (() -> Unit)?, onChange: (Boolean) -> Unit) {
    Row(Modifier.height(38.dp), verticalAlignment = Alignment.CenterVertically) { // Lede: slim rows
        Label(title, onLongClick, Modifier.weight(1f))
        Box(Modifier.graphicsLayer { scaleX = 0.85f; scaleY = 0.85f }) { androidx.compose.runtime.CompositionLocalProvider(me.ash.reader.ui.page.settings.LocalSwitchLabel provides title) { RYSwitch(activated = on) { onChange(!on) } } }
    }
}

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
}

/** A small − value + pill (the menu's steppers; the big ValueStepper is for number sheets). */
@Composable
private fun MiniStepper(value: String, canDown: Boolean, canUp: Boolean, onDown: () -> Unit, onUp: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.viewSample(me.ash.reader.brief.ui.Corner.Pill, MaterialTheme.colorScheme.surfaceContainerHigh).padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        IconButton(onClick = onDown, enabled = canDown, modifier = Modifier.size(38.dp)) { Icon(Icons.Outlined.Remove, contentDescription = "Less") }
        Text(value, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(horizontal = 6.dp))
        IconButton(onClick = onUp, enabled = canUp, modifier = Modifier.size(38.dp)) { Icon(Icons.Outlined.Add, contentDescription = "More") }
    }
}

@Composable
private fun SmallMeasure(label: String, value: Float, min: Float, max: Float, modifier: Modifier, onChange: (Float) -> Unit) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp, bottom = 4.dp))
        MiniStepper("${value.toInt()} dp", value > min, value < max,
            { onChange((value - 2f).coerceAtLeast(min)) }, { onChange((value + 2f).coerceAtMost(max)) }, Modifier.fillMaxWidth())
    }
}

/** Normal / Warm / Gray, each drawn in its own paper. */
@Composable
private fun ThemeTile(theme: LedeTheme, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val (bg, fg) = when (theme) {
        LedeTheme.Normal -> MaterialTheme.colorScheme.surfaceContainerLowest to MaterialTheme.colorScheme.onSurface
        LedeTheme.Warm -> Color(0xFFF1E6D2) to Color(0xFF3B2F22)
        LedeTheme.Gray -> Color(0xFFD9DBDF) to Color(0xFF24272C)
    }
    Surface(
        onClick = onClick,
        shape = viewCorner(16.dp),
        color = if (theme == LedeTheme.Normal && !with(LedePaper) { MaterialTheme.colorScheme.isLight() }) Color(0xFFFBF8F3) else bg,
        contentColor = if (theme == LedeTheme.Normal && !with(LedePaper) { MaterialTheme.colorScheme.isLight() }) Color(0xFF1B1B1F) else fg,
        modifier = modifier.height(52.dp).border(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, viewCorner(16.dp)),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(theme.label, style = MaterialTheme.typography.labelLarge, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
        }
    }
}

@Composable
private fun DropButton(text: String, onClick: () -> Unit) {
    // Lede (21 Dec, board 5): the same corners as the tiles in E-ink and Classic.
    val dropShape: androidx.compose.ui.graphics.Shape = if (viewPaper || me.ash.reader.brief.ui.style.BriefStyle.design == me.ash.reader.brief.ui.style.DesignStyle.Classic) RoundedCornerShape(me.ash.reader.brief.ui.Corner.Small) else me.ash.reader.brief.ui.Corner.Pill
    Surface(
        onClick = onClick,
        shape = dropShape,
        color = Color.Transparent,
        modifier = Modifier.border(1.dp, if (viewPaper) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline, dropShape),
    ) {
        Row(Modifier.padding(start = 16.dp, end = 10.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            Icon(Icons.Outlined.ExpandMore, contentDescription = null, modifier = Modifier.padding(start = 4.dp).size(18.dp))
        }
    }
}

@Composable
private fun FontPicker(font: ListFont, onPick: (ListFont) -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Box {
        DropButton(font.label) { menu = true }
        me.ash.reader.brief.ui.BriefDropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            ListFont.entries.forEach { f ->
                DropdownMenuItem(
                    text = {
                        val style = MaterialTheme.typography.bodyLarge
                        Text(f.label, style = f.family?.let { style.copy(fontFamily = it) } ?: style, fontWeight = if (f == font) FontWeight.Bold else null)
                    },
                    onClick = { menu = false; onPick(f) },
                )
            }
        }
    }
}

@Composable
private fun LayoutPicker(mode: ListMode, onPick: (ListMode) -> Unit) {
    var menu by remember { mutableStateOf(false) }
    val classic = me.ash.reader.brief.ui.style.BriefStyle.design == me.ash.reader.brief.ui.style.DesignStyle.Classic
    Box {
        DropButton(stringResource(mode.title)) { menu = true }
        me.ash.reader.brief.ui.BriefDropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            ListMode.entries.filter { it != ListMode.Cards || !classic }.forEach { m ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(stringResource(m.title), style = MaterialTheme.typography.bodyLarge, fontWeight = if (m == mode) FontWeight.Bold else null)
                            Text(stringResource(m.desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    },
                    onClick = { menu = false; onPick(m) },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShowTiles() {
    val icons = mapOf(
        ShowFilter.Everything to androidx.compose.material.icons.Icons.Outlined.Layers, ShowFilter.Pictures to androidx.compose.material.icons.Icons.Outlined.Image,
        ShowFilter.Media to androidx.compose.material.icons.Icons.Outlined.PlayCircle, ShowFilter.Long to androidx.compose.material.icons.Icons.AutoMirrored.Outlined.MenuBook,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.selectableGroup()) {
        ShowFilter.entries.forEach { f ->
            OptionTile(f.label, icons.getValue(f), ListLook.show == f, Modifier.weight(1f), height = 58.dp, radio = true) { ListLook.show = f }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TilesHeader(title: String, hint: String, onLongClick: (() -> Unit)?) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Label(title, onLongClick)
        Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.End, modifier = Modifier.weight(1f))
    }
}

/** Lede (owner, 18-19 Dec): the Mark as read and AI buttons' places and the AI button's tap (FloatingButtons.kt). */
@Composable
internal fun ButtonSpots(showHeader: Boolean = true) {
    val context = LocalContext.current
    val b = me.ash.reader.brief.ui.LedeButtons
    b.init(context)
    if (showHeader) TilesHeader("Buttons", "every list", null)
    // Lede (owner, 21 Dec, board 5 pick A): one card per button: its switch, where it sits and, for the AI button,
    // what a tap does. The small phone and the arrow tiles are gone.
    val I = androidx.compose.material.icons.Icons.Outlined
    ButtonCard("Mark as read", I.DoneAll, b.showMarkRead, { b.setShown(context, "showMarkRead", it) }) {
        val spots = me.ash.reader.brief.ui.MarkReadSpot.entries
        me.ash.reader.brief.ui.JoinedChoices(count = spots.size, selected = spots.indexOf(b.markRead), onPick = { b.setMarkRead(context, spots[it]) }, modifier = Modifier.height(40.dp)) { i, on ->
            me.ash.reader.brief.ui.JoinedLabel(spots[i].label, on, MaterialTheme.typography.labelMedium)
        }
    }
    ButtonCard("AI button", I.AutoAwesome, b.showAi, { b.setShown(context, "showAi", it) }) {
        val spots = me.ash.reader.brief.ui.AiSpot.entries.filter { it != me.ash.reader.brief.ui.AiSpot.Bar } // Lede (owner, 21 Dec, note 10): not by the bar
        val names = mapOf(me.ash.reader.brief.ui.AiSpot.TopBar to "Top bar", me.ash.reader.brief.ui.AiSpot.Title to "By title", me.ash.reader.brief.ui.AiSpot.Left to "Left", me.ash.reader.brief.ui.AiSpot.Right to "Right")
        me.ash.reader.brief.ui.JoinedChoices(count = spots.size, selected = spots.indexOf(b.ai), onPick = { b.setAi(context, spots[it]) }, modifier = Modifier.height(40.dp)) { i, on ->
            me.ash.reader.brief.ui.JoinedLabel(names[spots[i]] ?: spots[i].label, on, MaterialTheme.typography.labelMedium)
        }
        val tapNames = mapOf(
            me.ash.reader.brief.ui.AiTap.Card to "Opens the gist card",
            me.ash.reader.brief.ui.AiTap.PopOut to "Pop-out menu: Gist, Triage",
            me.ash.reader.brief.ui.AiTap.Split to "Splits in two: Gist | Triage",
            me.ash.reader.brief.ui.AiTap.Hold to "Tap for Gist, hold for Triage",
        )
        var menu by remember { mutableStateOf(false) }
        Box {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(me.ash.reader.brief.ui.Corner.Small)).clickable { menu = true }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("A tap", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Text(tapNames[b.aiTap].orEmpty(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Icon(Icons.Outlined.ExpandMore, contentDescription = null, modifier = Modifier.padding(start = 2.dp).size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            me.ash.reader.brief.ui.BriefDropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                me.ash.reader.brief.ui.AiTap.entries.forEach { tap ->
                    DropdownMenuItem(text = { Text(tapNames[tap].orEmpty(), fontWeight = if (tap == b.aiTap) androidx.compose.ui.text.font.FontWeight.SemiBold else null) }, onClick = { menu = false; b.setAiTap(context, tap) })
                }
            }
        }
    }
    ButtonCard("Search", I.Search, b.showSearch, { b.setShown(context, "showSearch", it) }, null)
    ListGesturesCard()
}

/**
 * Lede (owner, 21 Dec): the list's gestures beside its buttons, the same settings as Settings → Gestures → In a list
 * (both places change the one setting).
 */
@Composable
private fun ListGesturesCard() {
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val swipeStart = me.ash.reader.infrastructure.preference.LocalArticleListSwipeStartAction.current
    val swipeEnd = me.ash.reader.infrastructure.preference.LocalArticleListSwipeEndAction.current
    val onScroll = me.ash.reader.infrastructure.preference.LocalMarkAsReadOnScroll.current
    val pull = me.ash.reader.infrastructure.preference.LocalSettings.current.pullToSwitchFeed
    val shape = RoundedCornerShape(if (viewPaper) me.ash.reader.brief.ui.Corner.Small else me.ash.reader.brief.ui.Corner.Card)
    Column(
        Modifier.fillMaxWidth()
            .then(if (viewPaper) Modifier.border(1.dp, MaterialTheme.colorScheme.onSurface, shape) else Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh, shape))
            .padding(horizontal = 14.dp, vertical = 6.dp),
    ) {
        Row(Modifier.height(40.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(androidx.compose.material.icons.Icons.Outlined.Swipe, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Gestures", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(start = 10.dp))
        }
        @Composable
        fun pick(name: String, value: String, options: List<Pair<String, () -> Unit>>) {
            var menu by remember { mutableStateOf(false) }
            Box {
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(me.ash.reader.brief.ui.Corner.Small)).clickable { menu = true }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 190.dp))
                    Icon(Icons.Outlined.ExpandMore, contentDescription = null, modifier = Modifier.padding(start = 2.dp).size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                me.ash.reader.brief.ui.BriefDropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    options.forEach { (label, set) ->
                        DropdownMenuItem(text = { Text(label, fontWeight = if (label == value) androidx.compose.ui.text.font.FontWeight.SemiBold else null) }, onClick = { menu = false; set() })
                    }
                }
            }
        }
        pick(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.swipe_to_start), swipeStart.desc,
            me.ash.reader.infrastructure.preference.SwipeStartActionPreference.values.map { o -> o.desc to { o.put(context, scope) } })
        pick(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.swipe_to_end), swipeEnd.desc,
            me.ash.reader.infrastructure.preference.SwipeEndActionPreference.values.map { o -> o.desc to { o.put(context, scope) } })
        pick(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.pull_from_bottom), pull.description(),
            me.ash.reader.infrastructure.preference.PullToLoadNextFeedPreference.values.map { o -> o.description() to { o.put(context, scope) } })
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.mark_as_read_on_scroll), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            androidx.compose.runtime.CompositionLocalProvider(me.ash.reader.ui.page.settings.LocalSwitchLabel provides androidx.compose.ui.res.stringResource(me.ash.reader.R.string.mark_as_read_on_scroll)) { me.ash.reader.ui.component.base.RYSwitch(activated = onScroll.value) { onScroll.toggle(context, scope) } }
        }
    }
}

/** Lede (21 Dec, board 5): a button's card: its name and switch, then its choices (dimmed while it is hidden). */
@Composable
private fun ButtonCard(name: String, icon: androidx.compose.ui.graphics.vector.ImageVector, shown: Boolean, onShown: (Boolean) -> Unit, choices: (@Composable () -> Unit)?) {
    val shape = RoundedCornerShape(if (viewPaper) me.ash.reader.brief.ui.Corner.Small else me.ash.reader.brief.ui.Corner.Card)
    Column(
        Modifier.fillMaxWidth()
            .then(if (viewPaper) Modifier.border(1.dp, MaterialTheme.colorScheme.onSurface, shape) else Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh, shape))
            .padding(horizontal = 14.dp, vertical = 6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f).padding(start = 10.dp))
            androidx.compose.runtime.CompositionLocalProvider(me.ash.reader.ui.page.settings.LocalSwitchLabel provides name) { me.ash.reader.ui.component.base.RYSwitch(activated = shown) { onShown(!shown) } }
        }
        if (choices != null && shown) Column(Modifier.padding(top = 2.dp, bottom = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) { choices() }
    }
}

/** Lede (19 Dec): a small phone with the list's top bar, title and bottom bar, and the buttons where they sit now. */
@Composable
private fun ButtonSpotsPhone(markRead: me.ash.reader.brief.ui.MarkReadSpot, ai: me.ash.reader.brief.ui.AiSpot, onAi: (me.ash.reader.brief.ui.AiSpot) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val line = scheme.outlineVariant
    Box(Modifier.fillMaxWidth().padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.size(width = 132.dp, height = 176.dp).clip(RoundedCornerShape(16.dp)).background(scheme.surfaceContainerLowest)
            .then(Modifier.border(1.5.dp, scheme.outline, RoundedCornerShape(16.dp)))) {
            // the list: a title and a few story lines, and the bottom bar
            Column(Modifier.padding(start = 10.dp, top = 34.dp, end = 10.dp)) {
                Box(Modifier.size(width = 52.dp, height = 7.dp).clip(RoundedCornerShape(4.dp)).background(scheme.onSurfaceVariant.copy(alpha = 0.6f)))
                repeat(4) { Box(Modifier.padding(top = 9.dp).fillMaxWidth(if (it % 2 == 0) 1f else 0.7f).height(5.dp).clip(RoundedCornerShape(3.dp)).background(line)) }
            }
            Box(Modifier.align(Alignment.BottomStart).padding(start = 8.dp, bottom = 8.dp).size(width = 86.dp, height = 18.dp).clip(RoundedCornerShape(9.dp)).background(scheme.surfaceContainerHigh))
            @Composable fun spot(x: androidx.compose.ui.unit.Dp, y: androidx.compose.ui.unit.Dp, target: me.ash.reader.brief.ui.AiSpot?, mark: Boolean) {
                val aiHere = target != null && ai == target
                val shape = RoundedCornerShape(7.dp)
                Box(
                    Modifier.offset(x, y).size(22.dp).clip(shape)
                        .background(if (aiHere || mark) scheme.primaryContainer else Color.Transparent)
                        .border(if (aiHere || mark) 1.5.dp else 1.dp, if (aiHere || mark) scheme.primary else line, shape)
                        .then(if (target != null) Modifier.clickable { me.ash.reader.brief.ui.LedeHaptics.tick(); onAi(target) } else Modifier),
                    contentAlignment = Alignment.Center,
                ) {
                    val icon = if (mark) androidx.compose.material.icons.Icons.Outlined.DoneAll else androidx.compose.material.icons.Icons.Outlined.AutoAwesome
                    if (aiHere || mark || target != null) androidx.compose.material3.Icon(icon, null, Modifier.size(12.dp), tint = if (aiHere || mark) scheme.onPrimaryContainer else line)
                }
            }
            spot(102.dp, 6.dp, me.ash.reader.brief.ui.AiSpot.TopBar, false)
            spot(66.dp, 26.dp, me.ash.reader.brief.ui.AiSpot.Title, false)
            spot(8.dp, 116.dp, me.ash.reader.brief.ui.AiSpot.Left, markRead == me.ash.reader.brief.ui.MarkReadSpot.Left && ai != me.ash.reader.brief.ui.AiSpot.Left)
            spot(102.dp, 116.dp, me.ash.reader.brief.ui.AiSpot.Right, markRead == me.ash.reader.brief.ui.MarkReadSpot.Right && ai != me.ash.reader.brief.ui.AiSpot.Right)
            if (markRead == me.ash.reader.brief.ui.MarkReadSpot.TopBar) spot(78.dp, 6.dp, null, true)
        }
    }
}

@Composable
private fun TilesCaption(text: String) {
    Text(text, style = MaterialTheme.typography.labelSmall, letterSpacing = 1.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 2.dp))
}

/**
 * Lede (owner, 10 Dec, option A): an icon above a short label in the shared selected look; off tiles
 * sit on the lowest surface with a hairline and a dimmed icon and label. A light tick on each tap.
 */
@Composable
private fun OptionTile(
    label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, on: Boolean, modifier: Modifier,
    height: androidx.compose.ui.unit.Dp = 52.dp, radio: Boolean = false, keepColours: Boolean = false, onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(me.ash.reader.brief.ui.Corner.Small)
    val scheme = MaterialTheme.colorScheme
    val tint = if (on) me.ash.reader.brief.ui.SelectedLook.content(true) else scheme.onSurfaceVariant.copy(alpha = 0.75f)
    val click = { me.ash.reader.brief.ui.LedeHaptics.tick(); onClick() }
    val pick = if (radio) Modifier.selectable(selected = on, role = androidx.compose.ui.semantics.Role.RadioButton, onClick = click)
        else Modifier.toggleable(value = on, role = androidx.compose.ui.semantics.Role.Checkbox, onValueChange = { click() })
    Column(
        modifier.height(height)
            .then(if (on) Modifier else Modifier.background(scheme.surfaceContainerLowest, shape))
            .selectedLookClip(on, shape)
            .then(pick)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        androidx.compose.material3.Icon(icon, null, tint = if (keepColours) Color.Unspecified else tint,
            modifier = Modifier.size(19.dp).graphicsLayer { alpha = if (keepColours && !on) 0.75f else 1f })
        Text(label, fontSize = 11.5.sp, lineHeight = 13.sp, maxLines = 2, color = tint, fontWeight = me.ash.reader.brief.ui.SelectedLook.weight(on),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
    }
}

/** Lede (owner, 10 Dec): the colour line part: a thick bar in the app colour beside three short lines. */
@Composable
private fun colourLineIcon(): androidx.compose.ui.graphics.vector.ImageVector {
    val bar = MaterialTheme.colorScheme.primary
    val lines = MaterialTheme.colorScheme.onSurfaceVariant
    return remember(bar, lines) {
        androidx.compose.ui.graphics.vector.ImageVector.Builder("ColourLine", 24.dp, 24.dp, 24f, 24f).apply {
            addPath(androidx.compose.ui.graphics.vector.PathParser().parsePathString("M4 4h3.5v16H4z").toNodes(), fill = androidx.compose.ui.graphics.SolidColor(bar))
            addPath(androidx.compose.ui.graphics.vector.PathParser().parsePathString("M11 7h9M11 12h9M11 17h6").toNodes(),
                stroke = androidx.compose.ui.graphics.SolidColor(lines), strokeLineWidth = 2f, strokeLineCap = androidx.compose.ui.graphics.StrokeCap.Round)
        }.build()
    }
}

/** Lede: while the Show filter hides stories, a pill says so, with ✕ to show everything again. */
@Composable
fun ShowFilterPill() {
    val f = ListLook.show
    if (f == ShowFilter.Everything) return
    Box(Modifier.fillMaxSize().navigationBarsPadding().padding(bottom = 104.dp), contentAlignment = Alignment.BottomCenter) {
        Surface(
            shape = me.ash.reader.brief.ui.Corner.Pill,
            color = MaterialTheme.colorScheme.inverseSurface,
            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
            shadowElevation = if (viewPaper) 0.dp else 4.dp,
        ) {
            Row(Modifier.padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Showing: ${f.label}", style = MaterialTheme.typography.labelLarge)
                IconButton(onClick = { ListLook.show = ShowFilter.Everything }) {
                    Icon(Icons.Outlined.Close, contentDescription = "Show everything")
                }
            }
        }
    }
}

/**
 * Lede: a podcast or video feed opened for the first time, with no layout of its own, starts as
 * Cards: decided once from its first stories (two of the first six with an episode or a video).
 */
@Composable
fun AutoCardsCheck(feedId: String?, pagingItems: LazyPagingItems<ArticleFlowItem>) {
    val context = LocalContext.current
    LaunchedEffect(feedId) {
        if (feedId == null) return@LaunchedEffect
        ListLook.init(context)
        if (ListLook.isAutoCards(feedId) || ListLook.style("feed:$feedId").mode != null) return@LaunchedEffect
        val first = snapshotFlow {
            (0 until minOf(12, pagingItems.itemCount)).mapNotNull { (pagingItems.peek(it) as? ArticleFlowItem.Article)?.articleWithFeed?.article }.take(6)
        }.first { it.size >= 6 || (it.isNotEmpty() && pagingItems.itemCount <= 12) }
        var media = 0
        for (a in first) {
            val yes = MediaFiles.isMedia(a.img) || me.ash.reader.brief.webview.LedeYouTube.videoId(a.link) != null ||
                ArticleMedia.of(a.id, a.img)?.let { it.isAudio || it.isVideo } == true
            if (yes) media++
        }
        if (media >= minOf(2, first.size)) ListLook.markAutoCards(context, feedId)
    }
}


/**
 * Lede (owner, 6 Dec evening): the list's four gaps as one small drawing of two story rows: tap a gap
 * (or its chip) and the slider under it changes that gap; the drawing follows as you slide.
 */
@Composable
private fun MarginsPicture(side: Float, gap: Float, padH: Float, padV: Float, onSide: (Float) -> Unit, onGap: (Float) -> Unit, onPadH: (Float) -> Unit, onPadV: (Float) -> Unit) {
    var pick by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(0) }
    val scheme = MaterialTheme.colorScheme
    // Lede (owner, 11 Dec): short names without numbers so the four chips fit ("Betwee", two "Inside" before);
    // the chosen gap's size shows in the value pill, like Text size and Line spacing.
    val names = listOf("Sides", "Between", "Inside", "Top")
    val values = listOf(side, gap, padH, padV)
    val maxes = listOf(32f, 24f, 32f, 32f)
    val sets = listOf(onSide, onGap, onPadH, onPadV)
    Column {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
            Text("Margins", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = scheme.onSurface)
            Text("tap a gap, then slide", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 8.dp, end = 8.dp))
            ValuePill("${names[pick]} · ${values[pick].toInt()} dp")
        }
        androidx.compose.foundation.Canvas(
            Modifier.fillMaxWidth().height(84.dp).padding(vertical = 4.dp).viewSample(viewCorner(12.dp), scheme.surfaceContainerHighest)
                .pointerInput(Unit) {
                    detectTapGestures { o ->
                        val w = size.width; val h = size.height
                        pick = when {
                            o.x < w * 0.12f || o.x > w * 0.88f -> 0
                            o.y in h * 0.42f..h * 0.58f -> 1
                            o.y < h * 0.25f -> 3
                            else -> 2
                        }
                    }
                },
        ) {
            val k = 1.2.dp.toPx()
            val s = side * k; val g = gap * k; val ph = padH * k; val pv = padV * k
            val rowH = (size.height - g) / 2f
            val hi = scheme.primary
            for (r in 0..1) {
                val top = r * (rowH + g)
                drawRoundRect(scheme.surface, topLeft = Offset(s, top), size = androidx.compose.ui.geometry.Size(size.width - 2 * s, rowH), cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()))
                // the content inside the row: a picture and two lines
                val cx = s + ph; val cy = top + pv
                val ih = (rowH - 2 * pv).coerceAtLeast(4f)
                drawRoundRect(scheme.primaryContainer, topLeft = Offset(cx, cy), size = androidx.compose.ui.geometry.Size(ih, ih), cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx()))
                drawRoundRect(scheme.onSurfaceVariant.copy(alpha = 0.5f), topLeft = Offset(cx + ih + 6.dp.toPx(), cy + ih * 0.15f), size = androidx.compose.ui.geometry.Size((size.width - 2 * s - 2 * ph - ih - 6.dp.toPx()) * 0.8f, 5.dp.toPx()), cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()))
                drawRoundRect(scheme.onSurfaceVariant.copy(alpha = 0.3f), topLeft = Offset(cx + ih + 6.dp.toPx(), cy + ih * 0.55f), size = androidx.compose.ui.geometry.Size((size.width - 2 * s - 2 * ph - ih - 6.dp.toPx()) * 0.5f, 5.dp.toPx()), cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()))
            }
            // the chosen gap, lit in the accent colour
            when (pick) {
                0 -> { drawRect(hi.copy(alpha = 0.35f), size = androidx.compose.ui.geometry.Size(s.coerceAtLeast(2f), size.height)); drawRect(hi.copy(alpha = 0.35f), topLeft = Offset(size.width - s.coerceAtLeast(2f), 0f), size = androidx.compose.ui.geometry.Size(s.coerceAtLeast(2f), size.height)) }
                1 -> drawRect(hi.copy(alpha = 0.35f), topLeft = Offset(0f, rowH), size = androidx.compose.ui.geometry.Size(size.width, g.coerceAtLeast(2f)))
                2 -> drawRect(hi.copy(alpha = 0.35f), topLeft = Offset(s, 0f), size = androidx.compose.ui.geometry.Size(ph.coerceAtLeast(2f), rowH))
                else -> drawRect(hi.copy(alpha = 0.35f), topLeft = Offset(s, 0f), size = androidx.compose.ui.geometry.Size(size.width - 2 * s, pv.coerceAtLeast(2f)))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            names.forEachIndexed { i, n ->
                // Lede (owner, 12 Dec): "Between" was cut off (bold when chosen); the name now shrinks a little only when it doesn't fit.
                FilterChip(selected = pick == i, onClick = { pick = i }, label = {
                    Text(n, maxLines = 1, softWrap = false,
                        autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = MaterialTheme.typography.labelLarge.fontSize, stepSize = 0.5.sp))
                }, modifier = Modifier.weight(1f))
            }
        }
        // Lede (11 Dec): lined up with the Text size and Line spacing sliders (same 28 dp ends).
        Row(verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.width(28.dp))
            me.ash.reader.brief.ui.BriefSlider( // Lede (7 Dec): the app's own slider, per design
                value = values[pick].coerceIn(0f, maxes[pick]),
                onValueChange = { sets[pick](kotlin.math.round(it)) },
                valueRange = 0f..maxes[pick],
                modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
            )
            Spacer(Modifier.width(28.dp))
        }
    }
}

/** Lede (owner, 9 Dec): a slider with a label saying what it changes and its value; a light tick per step. */
@Composable
private fun TextSlider(name: String, hint: String, valueText: String, value: Float, range: ClosedFloatingPointRange<Float>, step: Float, start: @Composable () -> Unit, end: @Composable () -> Unit, onChange: (Float) -> Unit) {
    var last by remember { mutableStateOf(value) }
    Column(Modifier.fillMaxWidth().padding(top = 4.dp)) {
        // Lede (owner, 10 Dec): name, a short hint, and the value in a small pill, on one line.
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 8.dp, end = 8.dp))
            ValuePill(valueText)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(28.dp), contentAlignment = Alignment.Center) { start() }
            // Lede (owner, 11 Dec): the app's own slider, as Margins uses, so all three match in every look
            // (Material's dotted Expressive slider looked different). BriefSlider gives the haptic tick per stop.
            me.ash.reader.brief.ui.BriefSlider(
                value = value.coerceIn(range),
                onValueChange = { raw ->
                    val v = (Math.round((raw - range.start) / step) * step + range.start).coerceIn(range)
                    if (v != last) { last = v; onChange(v) }
                },
                valueRange = range,
                steps = ((range.endInclusive - range.start) / step).roundToInt() - 1,
                modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
            )
            Box(Modifier.width(28.dp), contentAlignment = Alignment.Center) { end() }
        }
    }
}

/** Lede (11 Dec): the small value pill beside a slider's name (Text size, Line spacing, Margins). */
@Composable
private fun ValuePill(text: String) {
    val scheme = MaterialTheme.colorScheme
    val paper = me.ash.reader.brief.ui.style.BriefStyle.paper
    val classic = !paper && me.ash.reader.brief.ui.style.BriefStyle.design == me.ash.reader.brief.ui.style.DesignStyle.Classic
    val shape = RoundedCornerShape(if (paper) 2.dp else if (classic) 6.dp else 10.dp)
    Text(text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1,
        color = if (paper || classic) scheme.onSurface else scheme.onSecondaryContainer,
        modifier = Modifier.clip(shape)
            .then(if (paper || classic) Modifier.border(1.dp, if (paper) scheme.onSurface else scheme.outlineVariant, shape) else Modifier.background(scheme.secondaryContainer))
            .padding(horizontal = 8.dp, vertical = 2.dp))
}

/**
 * Lede (owner, 11 Dec, ViewFix boards): "Use All lists' look" as a small outlined pill with a reset arrow, under the
 * list chip at the top of the View sheet. Glass: frosted; Classic 6 dp corners, E-ink 2 dp.
 */
@Composable
private fun ResetLookPill(onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val paper = me.ash.reader.brief.ui.style.BriefStyle.paper
    val glass = !paper && me.ash.reader.brief.ui.glass.glassActive()
    val classic = !paper && me.ash.reader.brief.ui.style.BriefStyle.design == me.ash.reader.brief.ui.style.DesignStyle.Classic
    val shape = RoundedCornerShape(if (paper) 2.dp else if (classic) 6.dp else 16.dp)
    val light = scheme.surface.luminance() > 0.5f
    val tint = if (paper) scheme.onSurface else scheme.primary
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.clip(shape)
            .then(if (glass) Modifier.background(if (light) Color.White.copy(alpha = 0.5f) else scheme.surface.copy(alpha = 0.45f)) else Modifier)
            .border(1.dp, if (glass && light) Color.White.copy(alpha = 0.9f) else if (paper) scheme.onSurface else scheme.outlineVariant, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Icon(androidx.compose.material.icons.Icons.Outlined.Restore, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        Text("Use All lists' look", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = tint, maxLines = 1)
    }
}

@Composable
private fun MutedNote(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp, bottom = 4.dp))
}

/**
 * Lede (owner, 10 Dec): one sample story drawn with the list's text styles at this size, line spacing and
 * font: the feed colour line, a meta line (feed icon, name, time), the title and (when on) the preview.
 */
@Composable
private fun ViewTextSample(fontPct: Float, linePct: Float, font: ListFont, showDesc: Boolean, mode: ListMode) {
    val scheme = MaterialTheme.colorScheme
    fun androidx.compose.ui.text.TextStyle.sized(): androidx.compose.ui.text.TextStyle {
        val scaled = copy(fontSize = fontSize * (fontPct / 100f), lineHeight = lineHeight * (fontPct / 100f) * (linePct / 100f))
        return font.family?.let { scaled.copy(fontFamily = it) } ?: scaled
    }
    val headlines = mode == ListMode.Headlines
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp).viewSample(viewCorner(16.dp), scheme.surfaceContainerHigh)
            .height(androidx.compose.foundation.layout.IntrinsicSize.Min).padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Box(Modifier.fillMaxHeight().width(3.dp).clip(RoundedCornerShape(2.dp)).background(scheme.primary))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(14.dp).clip(RoundedCornerShape(4.dp)).background(scheme.tertiary))
                Text("The Verge · 2 h", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, modifier = Modifier.padding(start = 6.dp))
            }
            Text(SAMPLE_TITLE, style = (if (headlines) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.titleMedium.merge(lineHeight = 22.sp)).sized(),
                maxLines = if (headlines) 1 else 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
            if (showDesc && !headlines) Text(SAMPLE_DESC, style = MaterialTheme.typography.bodySmall.sized(), color = scheme.onSurfaceVariant, maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

private const val SAMPLE_TITLE = "Night trains are back across Europe, and the new sleepers are full"
private const val SAMPLE_DESC = "Operators add routes as more people swap short flights for a bed and a morning arrival in the city centre."

/** Lede (owner, 10 Dec): a small caption above a control; holding it opens the matching settings page. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Caption(text: String, onLongClick: () -> Unit) {
    Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 4.dp).clip(RoundedCornerShape(6.dp)).combinedClickable(onClick = {}, onLongClick = onLongClick).padding(horizontal = 2.dp))
}

/** The parts of a story the Layout tab's preview can show; each toggles the same setting as its chip. */
private class StoryParts(
    val author: Boolean, val desc: Boolean, val image: Boolean, val icon: Boolean, val name: Boolean, val time: Boolean, val line: Boolean,
    val toggle: (String) -> Unit,
)

/**
 * Lede (owner, 10 Dec): one sample story in the chosen layout showing the parts that are on; parts that
 * are off are faint ghosts. Tapping a part shows or hides it, the same as its chip below.
 */
@Composable
private fun LayoutPreview(mode: ListMode, p: StoryParts) {
    val scheme = MaterialTheme.colorScheme
    fun Modifier.part(on: Boolean, id: String) = this
        .graphicsLayer { alpha = if (on) 1f else 0.15f }
        .clip(RoundedCornerShape(4.dp))
        .clickable { me.ash.reader.brief.ui.LedeHaptics.tick(); p.toggle(id) }
    @Composable fun Thumb(m: Modifier) = Box(m.part(p.image, "image").clip(RoundedCornerShape(if (viewPaper) me.ash.reader.brief.ui.Corner.Inner else 10.dp)).background(
        Brush.linearGradient(listOf(scheme.primaryContainer, scheme.tertiaryContainer))))
    @Composable fun Meta() = Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.part(p.icon, "icon").size(16.dp).background(scheme.tertiary, RoundedCornerShape(4.dp)))
        Text("The Verge", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant, modifier = Modifier.part(p.name, "name"))
        Text("Jane Doe", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant, modifier = Modifier.part(p.author, "author"))
        Spacer(Modifier.weight(1f))
        Text("2 h", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant, modifier = Modifier.part(p.time, "time"))
    }
    @Composable fun Title(lines: Int) = Text(SAMPLE_TITLE, style = MaterialTheme.typography.titleSmall, maxLines = lines, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
    @Composable fun Desc() = Text(SAMPLE_DESC, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 2,
        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.part(p.desc, "desc"))
    Row(
        Modifier.fillMaxWidth().viewSample(viewCorner(16.dp), scheme.surfaceContainerHighest)
            .height(androidx.compose.foundation.layout.IntrinsicSize.Min).padding(10.dp),
    ) {
        Box(Modifier.part(p.line, "line").fillMaxHeight().width(8.dp), contentAlignment = Alignment.CenterStart) {
            Box(Modifier.fillMaxHeight().width(3.dp).background(scheme.primary, RoundedCornerShape(2.dp)))
        }
        Spacer(Modifier.width(6.dp))
        when (mode) {
            ListMode.Headlines -> Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.part(p.icon, "icon").size(16.dp).background(scheme.tertiary, RoundedCornerShape(4.dp)))
                Box(Modifier.weight(1f)) { Title(1) }
                Text("2 h", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant, modifier = Modifier.part(p.time, "time"))
            }
            ListMode.Cards, ListMode.Video, ListMode.Pictures -> Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Thumb(Modifier.fillMaxWidth().height(if (mode == ListMode.Pictures) 120.dp else 96.dp))
                Meta(); Title(2); if (mode != ListMode.Pictures) Desc()
            }
            ListMode.Magazine -> Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Thumb(Modifier.size(84.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) { Meta(); Title(2); Desc() }
            }
            else -> Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) { Meta(); Title(2); Desc() }
                Thumb(Modifier.size(64.dp))
            }
        }
    }
}

// Lede (owner, 13 Dec): E-ink draws this sheet's pills, cards and samples nearly square, flat paper with a thin ink
// line; the other looks keep their rounded, tinted ones.
private val viewPaper: Boolean get() = me.ash.reader.brief.ui.style.BriefStyle.paper

/** [dp] corners, or E-ink's [me.ash.reader.brief.ui.Corner.Small]. */
private fun viewCorner(dp: androidx.compose.ui.unit.Dp) = RoundedCornerShape(if (viewPaper) me.ash.reader.brief.ui.Corner.Small else dp)

/** A sample's background: the tinted fill, or in E-ink flat paper inside a 1 dp ink hairline. */
@Composable
private fun Modifier.viewSample(shape: androidx.compose.ui.graphics.Shape, tint: Color): Modifier =
    if (viewPaper) clip(shape).background(MaterialTheme.colorScheme.surface).border(1.dp, MaterialTheme.colorScheme.onSurface, shape)
    else clip(shape).background(tint)

