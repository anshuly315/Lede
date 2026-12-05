package me.ash.reader.brief.list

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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

    fun edit(change: (ListStyle) -> ListStyle) = ListLook.update(context, key, change)
    val open: (Route, String?) -> Unit = { route, title -> onDismiss(); openSettingsPage?.invoke(route, title) }

    // Lede (V1, 5 Dec): a full-height sheet; the preview shows each change. The title, the scope and the Style/Layout
    // tabs stay at the top with a small preview under them; only the options scroll.
    val dark = !with(LedePaper) { MaterialTheme.colorScheme.isLight() }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true),
        scrimColor = Color.Transparent,
    ) {
        Column(Modifier.fillMaxWidth().fillMaxHeight().navigationBarsPadding()) { // Lede (5 Dec feedback): the whole page, so nothing needs scrolling
            Column(Modifier.padding(horizontal = 20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("View", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    if (listKey != null) ScopeChip(onlyHere, listName) { onlyHere = it }
                }
                Spacer(Modifier.height(10.dp))
                JoinedChoices(count = 2, selected = tab, onPick = { tab = it }, modifier = Modifier.height(44.dp)) { i, on -> JoinedLabel(if (i == 0) "Style" else "Layout", on) }
                Spacer(Modifier.height(10.dp))
                ViewPreview(key)
                Spacer(Modifier.height(6.dp))
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(top = 12.dp, bottom = 16.dp),
            ) {
            AnimatedContent(targetState = tab, label = "viewTab") { t ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { // Lede (5 Dec feedback): tight, so nothing needs scrolling
                    if (t == 0) {
                        // Lede (5 Dec feedback): a plain segmented row like Roomy / Compact, not boxed tiles.
                        val themeOff = dark || me.ash.reader.brief.ui.style.BriefStyle.paper
                        ValueRow(if (themeOff) "Theme · by day only" else "Theme", { open(Route.ColorAndStyle, null) }) {
                            JoinedChoices(
                                count = LedeTheme.entries.size,
                                selected = LedeTheme.entries.indexOf(theme),
                                onPick = { i -> if (!themeOff) edit { it.copy(theme = LedeTheme.entries[i]) } },
                                modifier = Modifier.widthIn(max = 230.dp).height(40.dp).then(if (themeOff) Modifier.graphicsLayer { alpha = 0.38f } else Modifier),
                            ) { i, on -> JoinedLabel(LedeTheme.entries[i].label, on) }
                        }
                        ValueRow("Font", { open(Route.FlowPageStyle, null) }) {
                            FontPicker(font) { f -> edit { it.copy(font = f) } }
                        }
                        ValueRow("Text size", { open(Route.FlowPageStyle, null) }) {
                            MiniStepper("${fontPct.toInt()}%", fontPct > 80f, fontPct < 140f,
                                { setFontPct(context, key, fontPct - 5f) }, { setFontPct(context, key, fontPct + 5f) })
                        }
                        ValueRow("Line height", { open(Route.FlowPageStyle, null) }) {
                            MiniStepper("${line.toInt()}%", line > 80f, line < 180f,
                                { edit { it.copy(lineHeightPct = (line - 10f).coerceAtLeast(80f)) } },
                                { edit { it.copy(lineHeightPct = (line + 10f).coerceAtMost(180f)) } })
                        }
                        ValueRow("Spacing", { open(Route.FlowPageStyle, null) }) {
                            JoinedChoices(count = 2, selected = if (density == ListDensity.Compact) 1 else 0, onPick = { i ->
                                val d = if (i == 1) ListDensity.Compact else ListDensity.Comfortable
                                // A preset: also puts the inside top/bottom back to its value.
                                if (key == null) BriefLook.setDensity(context, d)
                                edit { it.copy(density = if (key == null) null else d, padV = null) }
                            }, modifier = Modifier.widthIn(max = 190.dp).height(40.dp)) { i, on -> JoinedLabel(if (i == 0) "Roomy" else "Compact", on) }
                        }
                        Label("Margins", { open(Route.FlowPageStyle, null) })
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SmallMeasure("Side margin", side, 0f, 32f, Modifier.weight(1f)) { x -> edit { it.copy(sideMargin = x) } }
                            SmallMeasure("Gap between", gap, 0f, 24f, Modifier.weight(1f)) { x -> edit { it.copy(gap = x) } }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SmallMeasure("Inside, sides", padH, 0f, 32f, Modifier.weight(1f)) { x -> edit { it.copy(padH = x) } }
                            SmallMeasure("Inside, top/bottom", padV, 0f, 32f, Modifier.weight(1f)) { x -> edit { it.copy(padV = x) } }
                        }
                    } else {
                        ValueRow("Order", { open(Route.Interaction, null) }) {
                            JoinedChoices(count = 2, selected = if (ascending) 1 else 0, onPick = { i ->
                                val asc = i == 1
                                if (key == null) {
                                    (if (asc) SortUnreadArticlesPreference.Earliest else SortUnreadArticlesPreference.Latest).put(context, scope)
                                    edit { it.copy(ascending = null) }
                                } else edit { it.copy(ascending = asc) }
                                ListLook.reloadList?.invoke()
                            }, modifier = Modifier.widthIn(max = 210.dp).height(40.dp)) { i, on -> JoinedLabel(if (i == 0) "Newest" else "Oldest", on) }
                        }
                        ValueRow("Layout", { open(Route.FlowPageStyle, null) }) {
                            LayoutPicker(mode) { m -> ListLook.setMode(context, key, m) }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        // Lede (5 Dec feedback): the show switches two to a row, so the Layout tab fits without scrolling.
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Box(Modifier.weight(1f)) {
                        SwitchRow("Author", showAuthor, { open(Route.FlowPageStyle, null) }) { on -> edit { it.copy(showAuthor = on) } }
                        }
                        Box(Modifier.weight(1f)) {
                        SwitchRow("Summary", showDesc, { open(Route.FlowPageStyle, null) }) { on ->
                            if (key == null) (if (on) FlowArticleListDescPreference.SHORT else FlowArticleListDescPreference.NONE).put(context, scope)
                            else edit { it.copy(showDesc = on) }
                        }
                        }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Box(Modifier.weight(1f)) {
                        SwitchRow("Picture", showImage, { open(Route.FlowPageStyle, null) }) { on ->
                            if (key == null) (if (on) FlowArticleListImagePreference.ON else FlowArticleListImagePreference.OFF).put(context, scope)
                            else edit { it.copy(showImage = on) }
                        }
                        }
                        Box(Modifier.weight(1f)) {
                        SwitchRow("Feed icon", showIcon, { open(Route.FlowPageStyle, null) }) { on ->
                            if (key == null) (if (on) FlowArticleListFeedIconPreference.ON else FlowArticleListFeedIconPreference.OFF).put(context, scope)
                            else edit { it.copy(showIcon = on) }
                        }
                        }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Box(Modifier.weight(1f)) {
                        SwitchRow("Feed name", showName, { open(Route.FlowPageStyle, null) }) { on ->
                            if (key == null) (if (on) FlowArticleListFeedNamePreference.ON else FlowArticleListFeedNamePreference.OFF).put(context, scope)
                            else edit { it.copy(showName = on) }
                        }
                        }
                        Box(Modifier.weight(1f)) {
                        SwitchRow("Time", showTime, { open(Route.FlowPageStyle, null) }) { on ->
                            if (key == null) (if (on) FlowArticleListTimePreference.ON else FlowArticleListTimePreference.OFF).put(context, scope)
                            else edit { it.copy(showTime = on) }
                        }
                        }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Section("Show", null) { ShowChips() }
                    }
                }
            }
            if (key != null && ListLook.hasOwn(key)) {
                Spacer(Modifier.height(12.dp))
                TextButton(onClick = { ListLook.reset(context, key) }) {
                    Text("Use All lists' look for $listName")
                }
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
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
        Surface(
            onClick = { menu = true },
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        ) {
            Row(Modifier.padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (onlyHere) "$listName only" else "All lists",
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(end = 2.dp).widthIn(max = 180.dp),
                )
                Icon(Icons.Outlined.ExpandMore, contentDescription = null, modifier = Modifier.size(18.dp))
            }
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
        Box(Modifier.graphicsLayer { scaleX = 0.85f; scaleY = 0.85f }) { RYSwitch(activated = on) { onChange(!on) } }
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
        modifier = modifier.clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(horizontal = 2.dp),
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
        shape = RoundedCornerShape(16.dp),
        color = if (theme == LedeTheme.Normal && !with(LedePaper) { MaterialTheme.colorScheme.isLight() }) Color(0xFFFBF8F3) else bg,
        contentColor = if (theme == LedeTheme.Normal && !with(LedePaper) { MaterialTheme.colorScheme.isLight() }) Color(0xFF1B1B1F) else fg,
        modifier = modifier.height(52.dp).border(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(theme.label, style = MaterialTheme.typography.labelLarge, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
        }
    }
}

@Composable
private fun DropButton(text: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = Color.Transparent,
        modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(50)),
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
private fun ShowChips() {
    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ShowFilter.entries.forEach { f ->
            FilterChip(selected = ListLook.show == f, onClick = { ListLook.show = f }, label = { Text(f.label) })
        }
    }
}

/** Lede: while the Show filter hides stories, a pill says so, with ✕ to show everything again. */
@Composable
fun ShowFilterPill() {
    val f = ListLook.show
    if (f == ShowFilter.Everything) return
    Box(Modifier.fillMaxSize().navigationBarsPadding().padding(bottom = 104.dp), contentAlignment = Alignment.BottomCenter) {
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.inverseSurface,
            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
            shadowElevation = 4.dp,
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
