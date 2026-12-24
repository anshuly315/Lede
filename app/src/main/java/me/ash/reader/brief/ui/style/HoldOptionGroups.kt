package me.ash.reader.brief.ui.style

import me.ash.reader.brief.ui.selectedLookClip
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.outlined.Animation
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BrandingWatermark
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Gradient
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Recommend
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.Slideshow
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Subscriptions
import androidx.compose.material.icons.outlined.Swipe
import androidx.compose.material.icons.outlined.SwipeRight
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.UnfoldMore
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Podcasts
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Subject
import androidx.compose.material.icons.outlined.WebAsset
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderOpen // Lede (9 Dec)
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import me.ash.reader.R
import me.ash.reader.infrastructure.preference.not
import me.ash.reader.brief.ui.SettingGroup
import me.ash.reader.ui.component.base.DisplayText
import me.ash.reader.ui.component.base.FeedbackIconButton
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.component.base.RYSwitch
import me.ash.reader.ui.component.base.RadioDialog
import me.ash.reader.ui.component.base.RadioDialogOption
import me.ash.reader.ui.component.base.Subtitle
import me.ash.reader.ui.page.settings.SettingItem
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.ui.Alignment
import me.ash.reader.brief.ai.AiTitlesSettings
import me.ash.reader.brief.ai.PocketAiIcon
import me.ash.reader.brief.ai.PocketAiLook
import me.ash.reader.brief.ai.PocketAiPrefs
import me.ash.reader.brief.ai.SummaryBox
import me.ash.reader.brief.ai.SummaryBoxMode
import me.ash.reader.brief.feeds.FeedsLayout
import me.ash.reader.brief.feeds.FeedsLayoutPrefs
import me.ash.reader.brief.feeds.FeedsWideLayout
import me.ash.reader.brief.feeds.MediaFolders
import me.ash.reader.brief.feeds.SavedPrefs
import me.ash.reader.brief.feeds.SavedStyle
import me.ash.reader.brief.feeds.WatchListenPlace
import me.ash.reader.brief.feeds.add.AddFeedsPrefs
import me.ash.reader.brief.feeds.add.PodcastIndex
import me.ash.reader.brief.feeds.add.TopicOrder
import me.ash.reader.brief.feeds.add.TrendingSource
import me.ash.reader.brief.list.InlineMore
import me.ash.reader.brief.list.ListShapes
import me.ash.reader.brief.list.UnevenLayouts
import me.ash.reader.brief.motion.MotionPanel
import me.ash.reader.brief.motion.TabMarkSwitches
import me.ash.reader.brief.splash.OpeningPrefs
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.FeedDensity
import me.ash.reader.brief.ui.GlassPiece
import me.ash.reader.brief.ui.InWindowAlertDialog
import me.ash.reader.brief.ui.LedeGestures
import me.ash.reader.brief.ui.LedeHaptics
import me.ash.reader.brief.ui.LocalBackStack
import me.ash.reader.brief.ui.SelectedLook
import me.ash.reader.brief.ui.SoftBackground
import me.ash.reader.brief.ui.SoftBackgroundPrefs
import me.ash.reader.brief.ui.adaptive.LedeAdaptivePrefs
import me.ash.reader.brief.ui.adaptive.LedeDeskPrefs
import me.ash.reader.brief.ui.adaptive.TabletLayout
import me.ash.reader.brief.ui.glass.BriefGlass
import me.ash.reader.infrastructure.preference.LocalFeedsGroupListExpand
import me.ash.reader.ui.page.nav3.key.Route

// Lede (owner, 9 Dec): the options that were folds in Advanced settings, now held open in place under
// the settings row they belong to (HoldOptions). Each group owns its dialogs, so it can sit anywhere.

/** Held from Color & style → Design style: how things move. */
@Composable
fun MotionHoldOptions() {
    val context = LocalContext.current
    val backStack = LocalBackStack.current
    @Suppress("UNCHECKED_CAST")
    fun go(route: Route) { (backStack as? MutableList<Any>)?.add(route) }
    BriefStyle.init(context)
    LedeMotion.init(context)
    val g = LedeGestures.also { it.init(context) }
    SummaryBox.init(context)
    FeedsLayoutPrefs.init(context)
    AddFeedsPrefs.init(context)
    MediaFolders.init(context)
    SavedPrefs.init(context)
    OpeningPrefs.init(context)
    val add = AddFeedsPrefs
    val scopeX = androidx.compose.runtime.rememberCoroutineScope()
    val expand = LocalFeedsGroupListExpand.current
    @Suppress("UNUSED_VARIABLE") val unused = listOf(add, scopeX, expand, g)
    // Lede (owner, 9 Dec, motion mock-up): the shorter panel. Speed is Full / Fast / Off; how things
    // move follows the design style, so "Animation style" is no longer a row of its own.
    MotionPanel(onOpening = { go(Route.Opening) })
}

/** Held from Color & style → Bottom bar: how the bar and its pill move. */
@Composable
fun BottomBarHoldOptions() {
    val context = LocalContext.current
    val backStack = LocalBackStack.current
    @Suppress("UNCHECKED_CAST")
    fun go(route: Route) { (backStack as? MutableList<Any>)?.add(route) }
    BriefStyle.init(context)
    LedeMotion.init(context)
    val g = LedeGestures.also { it.init(context) }
    SummaryBox.init(context)
    FeedsLayoutPrefs.init(context)
    AddFeedsPrefs.init(context)
    MediaFolders.init(context)
    SavedPrefs.init(context)
    OpeningPrefs.init(context)
    val add = AddFeedsPrefs
    val scopeX = androidx.compose.runtime.rememberCoroutineScope()
    val expand = LocalFeedsGroupListExpand.current
    var barMotionDialog by remember { mutableStateOf(false) }
    @Suppress("UNUSED_VARIABLE") val unused = listOf(add, scopeX, expand, g)
    // Lede (owner, 12 Dec): E-ink is always still and has no glass, so Bar motion, Edge and Pill tint hide there (values kept).
    val paper = BriefStyle.paper
    // Lede (owner, 21 Dec: "always per style, can't be changed"): the motion is how the sliding pill travels, so it
    // only shows (and only does anything) with Sliding tabs on.
    if (!paper && BriefGlass.slidingTabs) SettingItem(title = stringResource(R.string.bar_motion), desc = stringResource(BriefStyle.barMotion.title), icon = Icons.Outlined.Swipe, onClick = { barMotionDialog = true }) {}
    val bg = BriefGlass
    SettingItem(title = "Sliding tabs", desc = "The chosen tab's pill slides and stretches between tabs; drag it to switch", icon = Icons.Outlined.SwipeRight, onClick = { bg.setSlidingTabs(context, !bg.slidingTabs) }) {
        RYSwitch(activated = bg.slidingTabs) { bg.setSlidingTabs(context, !bg.slidingTabs) }
    }
    // Lede (owner, 21 Dec, classic-bar-motion mock-up): pill, press, own move, bold, underline and tick, mixed per style.
    if (!BriefLook.compactBar) TabMarkSwitches()
    // Lede (owner, 9 Dec, pill mock-up): the pill's edge, glow and tint; the AI gist box and the
    // Triage card use the same edge and glow (GlassPiece). The bar preview at the top follows along.
    val gp = GlassPiece.also { it.init(context) }
    // Lede (owner, 21 Dec: "don't work clearly"): each shows only where it changes something. Glow is drawn around the
    // sliding pill (Sliding tabs, or the compact bar); Edge and Pill tint belong to the glass pill.
    val glassOn = !paper && me.ash.reader.brief.ui.glass.glassActive()
    val glowOn = !paper && (bg.slidingTabs || BriefLook.compactBar)
    Column(Modifier.padding(horizontal = 16.dp)) {
        if (!paper && !(glassOn && glowOn)) Text(
            when {
                !glassOn && !glowOn -> "Glow shows when Sliding tabs is on; Edge and Pill tint with the Glass look."
                !glassOn -> "Edge and Pill tint show with the Glass look."
                else -> "Glow shows when Sliding tabs is on."
            },
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 4.dp),
        )
        if (glassOn) Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_edge), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 6.dp))
        if (glassOn) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            gp.edgeNames.forEachIndexed { i, name ->
                val on = gp.edge == i
                Box(
                    Modifier.weight(1f).height(44.dp)
                        .then(Modifier.selectedLookClip(on, RoundedCornerShape(Corner.Small)))
                        .clickable { LedeHaptics.tap(); gp.setEdge(context, i) },
                    contentAlignment = Alignment.Center,
                ) { Text(name, style = MaterialTheme.typography.labelLarge, fontWeight = SelectedLook.weight(on), color = SelectedLook.content(on)) }
            }
        }
        Spacer(Modifier.height(6.dp))
        if (glowOn) LookSlider(icon = Icons.Outlined.LightMode, label = "Glow", value = gp.glow, range = 0f..100f, steps = 9, onChange = { gp.setGlow(context, it) }, unit = "%")
        if (glowOn) LookSlider(icon = Icons.Outlined.BlurOn, label = "Glow size", value = gp.glowSize, range = 4f..28f, steps = 11, onChange = { gp.setGlowSize(context, it) })
        if (glassOn) LookSlider(icon = Icons.Outlined.Palette, label = "Pill tint", value = gp.tint, range = 10f..50f, steps = 7, onChange = { gp.setTint(context, it) }, unit = "%")
    }
    RadioDialog(
        visible = barMotionDialog,
        title = stringResource(R.string.bar_motion),
        options = BarMotion.entries.map {
            RadioDialogOption(
                text = stringResource(it.title),
                selected = it == BriefStyle.barMotion,
            ) { BriefStyle.setBarMotion(context, it) }
        },
    ) { barMotionDialog = false }
}

/** Held from Color & style → Lists: uneven layouts, mixed folders, the inline "more". */
@Composable
fun ListHoldOptions() {
    val context = LocalContext.current
    val backStack = LocalBackStack.current
    @Suppress("UNCHECKED_CAST")
    fun go(route: Route) { (backStack as? MutableList<Any>)?.add(route) }
    BriefStyle.init(context)
    LedeMotion.init(context)
    val g = LedeGestures.also { it.init(context) }
    SummaryBox.init(context)
    FeedsLayoutPrefs.init(context)
    AddFeedsPrefs.init(context)
    MediaFolders.init(context)
    SavedPrefs.init(context)
    OpeningPrefs.init(context)
    val add = AddFeedsPrefs
    val scopeX = androidx.compose.runtime.rememberCoroutineScope()
    val expand = LocalFeedsGroupListExpand.current
    var unevenDialog by remember { mutableStateOf(false) }
    @Suppress("UNUSED_VARIABLE") val unused = listOf(add, scopeX, expand, g)
    InlineMore.init(context) // Lede (9 Dec): the inline "more"
    SettingItem(title = "\"more\" at the end of a story's text", desc = "Tap it and the story opens out in the list with more of the article's own text, then Read full story. No AI", icon = Icons.Outlined.UnfoldMore, onClick = { InlineMore.set(context, !InlineMore.on) }) {
        RYSwitch(activated = InlineMore.on) { InlineMore.set(context, !InlineMore.on) }
    }
    val shapes = ListShapes.also { it.init(context) } // Lede (9 Dec): the uneven layouts and mixed folders, cleaned up into two rows
    SettingItem(title = "Uneven layouts", desc = shapes.uneven.label + " · " + shapes.uneven.desc, icon = Icons.Outlined.Dashboard, onClick = { unevenDialog = true }) {}
    SettingItem(title = "Folders show each feed's own look", desc = "A feed with a layout of its own keeps it inside its folder, so one list mixes looks", icon = Icons.Outlined.FolderOpen, onClick = { shapes.setMixedFolder(context, !shapes.mixedFolder) }) {
        RYSwitch(activated = shapes.mixedFolder) { shapes.setMixedFolder(context, !shapes.mixedFolder) }
    }
    val wide = LedeAdaptivePrefs.also { it.init(context) } // Lede (adaptive UI, phase 3): the wide-screen switches
    // Lede (owner, 12 Dec): E-ink's list is always one column (ArticleList: !PaperList.on), so this hides there (value kept).
    if (!BriefStyle.paper) SettingItem(title = "Two columns of stories on wide screens", desc = "Between 600 and 840 dp wide (a phone on its side, an unfolded phone, split screen), stories sit two to a row", icon = Icons.Outlined.Dashboard, onClick = { wide.setTwoColumns(context, !wide.twoColumns) }) {
        RYSwitch(activated = wide.twoColumns) { wide.setTwoColumns(context, !wide.twoColumns) }
    }
    SettingItem(title = "Navigation rail on wide screens", desc = "From 840 dp wide (tablets, unfolded phones on their side), Feeds, Discover, Front page and Settings sit in a rail on the left", icon = Icons.Outlined.ViewAgenda, onClick = { wide.setRail(context, !wide.rail) }) {
        RYSwitch(activated = wide.rail) { wide.setRail(context, !wide.rail) }
    }
    RadioDialog( // Lede (9 Dec)
        visible = unevenDialog,
        title = "Uneven layouts",
        options = UnevenLayouts.entries.map {
            RadioDialogOption(text = it.label, desc = it.desc, selected = it == ListShapes.uneven) {
                ListShapes.setUneven(context, it)
            }
        },
    ) { unevenDialog = false }
}

/** Held from Start & notifications → Start page: the Feeds page, Front page and Discover. */
@Composable
fun FeedsPageHoldOptions() {
    val context = LocalContext.current
    val backStack = LocalBackStack.current
    @Suppress("UNCHECKED_CAST")
    fun go(route: Route) { (backStack as? MutableList<Any>)?.add(route) }
    BriefStyle.init(context)
    LedeMotion.init(context)
    val g = LedeGestures.also { it.init(context) }
    SummaryBox.init(context)
    FeedsLayoutPrefs.init(context)
    AddFeedsPrefs.init(context)
    MediaFolders.init(context)
    SavedPrefs.init(context)
    OpeningPrefs.init(context)
    val add = AddFeedsPrefs
    val scopeX = androidx.compose.runtime.rememberCoroutineScope()
    val expand = LocalFeedsGroupListExpand.current
    var feedsLayoutDialog by remember { mutableStateOf(false) }
    var trendingDialog by remember { mutableStateOf(false) }
    @Suppress("UNUSED_VARIABLE") val unused = listOf(add, scopeX, expand, g)
    SettingItem(title = "Feeds page layout", desc = FeedsLayoutPrefs.layout.label + " · " + FeedsLayoutPrefs.layout.desc, icon = Icons.Outlined.Dashboard, onClick = { feedsLayoutDialog = true }) {}
    FeedDensity.init(context)
    SettingItem(title = "Feeds density", desc = FeedDensity.names[FeedDensity.level] + ". Or pinch the Feeds page: out for roomier, in for tighter", icon = Icons.Outlined.UnfoldMore, onClick = { FeedDensity.set(context, (FeedDensity.level + 1) % 3) }) {} // Lede (owner, 9 Dec)
    // Lede (owner, 9 Dec): desktop-style layouts on tablets and open foldables (840 dp and up).
    LedeDeskPrefs.init(context)
    SettingItem(title = "Tablet layout", desc = LedeDeskPrefs.layout.label + " · " + LedeDeskPrefs.layout.desc + ". Tap to switch", icon = Icons.Outlined.Dashboard, onClick = {
        val all = TabletLayout.entries
        LedeDeskPrefs.setLayout(context, all[(LedeDeskPrefs.layout.ordinal + 1) % all.size])
    }) {}
    // Lede (adaptive UI, owner 9 Dec): the Feeds page on wide screens (tablets, open foldables).
    SettingItem(title = "Feeds page on wide screens", desc = FeedsLayoutPrefs.wide.label + " · " + FeedsLayoutPrefs.wide.desc + ". Classic tablet layout. Tap to switch", icon = Icons.Outlined.Dashboard, onClick = {
        val all = FeedsWideLayout.entries
        FeedsLayoutPrefs.setWide(context, all[(FeedsLayoutPrefs.wide.ordinal + 1) % all.size])
    }) {}
    ClassicCalm.init(context)
    SettingItem(title = "Calm Classic", desc = "In Classic: no rings round the fold arrows, the chosen tab in bold only", icon = Icons.Outlined.Dashboard, onClick = { ClassicCalm.set(context, !ClassicCalm.on) }) {
        RYSwitch(activated = ClassicCalm.on) { ClassicCalm.set(context, !ClassicCalm.on) }
    }
    SettingItem(title = stringResource(R.string.always_expand), desc = "Folders on the Feeds page open when Lede starts", icon = Icons.Outlined.UnfoldMore, onClick = { (!expand).put(context, scopeX) }) {
        RYSwitch(activated = expand.value) { (!expand).put(context, scopeX) }
    }
    // Lede (owner, 13 Dec): how a folder's chosen colour shows on its row (the icon always takes it).
    val fl = FeedsLayoutPrefs.also { it.init(context) }
    SettingItem(title = "Folder side line", desc = "A thin line in the folder's colour at the start of its row. All folders, except those set on their own (hold a folder)", icon = Icons.Outlined.Palette, onClick = { fl.setFolderLine(context, !fl.folderLine) }) {
        RYSwitch(activated = fl.folderLine) { fl.setFolderLine(context, !fl.folderLine) }
    }
    SettingItem(title = "Soft row tint", desc = "A faint wash of the folder's colour over its row. All folders, except those set on their own (hold a folder)", icon = Icons.Outlined.Palette, onClick = { fl.setFolderTint(context, !fl.folderTint) }) {
        RYSwitch(activated = fl.folderTint) { fl.setFolderTint(context, !fl.folderTint) }
    }
    val saved = SavedPrefs.style
    SettingItem(title = "Saved folder look", desc = saved.label + " · " + saved.desc, icon = Icons.Outlined.Bookmark, onClick = {
        val all = SavedStyle.entries
        SavedPrefs.setStyle(context, all[(saved.ordinal + 1) % all.size])
    }) {}
    SettingItem(
        title = "Watch & listen",
        desc = "YouTube and Podcasts at the " + (if (MediaFolders.place == WatchListenPlace.Top) "top" else "bottom") + " of the folders. Tap to switch",
        icon = Icons.Outlined.Subscriptions,
        onClick = {
            MediaFolders.setPlace(context,
                if (MediaFolders.place == WatchListenPlace.Top) WatchListenPlace.Bottom else WatchListenPlace.Top)
        },
    ) {}
    SettingItem(title = "Trending on the Front page", desc = "One line with the story most sites are covering; opens into a list", icon = Icons.AutoMirrored.Outlined.TrendingUp, onClick = { add.setFrontTrending(context, !add.frontTrending) }) {
        RYSwitch(activated = add.frontTrending) { add.setFrontTrending(context, !add.frontTrending) }
    }
    if (add.frontTrending) SettingItem(title = "Trending: where it looks", desc = add.trending.label + " · " + add.trending.desc, icon = Icons.AutoMirrored.Outlined.TrendingUp, onClick = { trendingDialog = true }) {}
    SettingItem(title = "Hide Discover", desc = "No swipe and no icon on Feeds", icon = Icons.Outlined.VisibilityOff, onClick = { g.setHideForYou(context, !g.hideForYou) }) {
        RYSwitch(activated = g.hideForYou) { g.setHideForYou(context, !g.hideForYou) }
    }
    SettingItem(title = "Hide Front page", desc = "No swipe, no button and no icon on Feeds", icon = Icons.Outlined.VisibilityOff, onClick = { g.setHideBriefing(context, !g.hideBriefing) }) {
        RYSwitch(activated = g.hideBriefing) { g.setHideBriefing(context, !g.hideBriefing) }
    }
    RadioDialog(
        visible = feedsLayoutDialog,
        title = "Feeds page layout",
        options = FeedsLayout.entries.map {
            RadioDialogOption(text = it.label + " · " + it.desc, selected = it == FeedsLayoutPrefs.layout) {
                FeedsLayoutPrefs.set(context, it)
            }
        },
    ) { feedsLayoutDialog = false }
    RadioDialog( // Lede (owner, 6 Dec)
        visible = trendingDialog,
        title = "Trending: where it looks",
        options = TrendingSource.entries.map {
            RadioDialogOption(text = it.label + " · " + it.desc, selected = it == AddFeedsPrefs.trending) {
                AddFeedsPrefs.setTrending(context, it)
            }
        },
    ) { trendingDialog = false }
}

/** Held from Start & notifications → Start page: Add feeds extras. */
@Composable
fun AddFeedsHoldOptions() {
    val context = LocalContext.current
    val backStack = LocalBackStack.current
    @Suppress("UNCHECKED_CAST")
    fun go(route: Route) { (backStack as? MutableList<Any>)?.add(route) }
    BriefStyle.init(context)
    LedeMotion.init(context)
    val g = LedeGestures.also { it.init(context) }
    SummaryBox.init(context)
    FeedsLayoutPrefs.init(context)
    AddFeedsPrefs.init(context)
    MediaFolders.init(context)
    SavedPrefs.init(context)
    OpeningPrefs.init(context)
    val add = AddFeedsPrefs
    val scopeX = androidx.compose.runtime.rememberCoroutineScope()
    val expand = LocalFeedsGroupListExpand.current
    var topicOrderDialog by remember { mutableStateOf(false) }
    @Suppress("UNUSED_VARIABLE") val unused = listOf(add, scopeX, expand, g)
    // Lede (owner, 19 Dec, settings board): Podcast Index key moved to Advanced settings → For testing (PodcastIndexKeyRow).
    SettingItem(title = "Add feeds: order of More topics", desc = add.order.label + " · " + add.order.desc, icon = Icons.AutoMirrored.Outlined.Sort, onClick = { topicOrderDialog = true }) {}
    SettingItem(title = "Add feeds: show suggested sites", desc = "A few sites under More topics on the start page", icon = Icons.Outlined.Recommend, onClick = { add.setSuggested(context, !add.suggested) }) {
        RYSwitch(activated = add.suggested) { add.setSuggested(context, !add.suggested) }
    }
    RadioDialog(
        visible = topicOrderDialog,
        title = "Order of More topics",
        options = TopicOrder.entries.map {
            RadioDialogOption(text = it.label + " · " + it.desc, selected = it == AddFeedsPrefs.order) {
                AddFeedsPrefs.setOrder(context, it)
            }
        },
    ) { topicOrderDialog = false }
}

/** Held from Color & style → Reading page: what happens around an article. */
@Composable
fun ReadingHoldOptions() {
    val context = LocalContext.current
    val backStack = LocalBackStack.current
    @Suppress("UNCHECKED_CAST")
    fun go(route: Route) { (backStack as? MutableList<Any>)?.add(route) }
    BriefStyle.init(context)
    LedeMotion.init(context)
    val g = LedeGestures.also { it.init(context) }
    SummaryBox.init(context)
    FeedsLayoutPrefs.init(context)
    AddFeedsPrefs.init(context)
    MediaFolders.init(context)
    SavedPrefs.init(context)
    OpeningPrefs.init(context)
    val add = AddFeedsPrefs
    val scopeX = androidx.compose.runtime.rememberCoroutineScope()
    val expand = LocalFeedsGroupListExpand.current

    @Suppress("UNUSED_VARIABLE") val unused = listOf(add, scopeX, expand, g)
    // Lede (owner, 21 Dec, notes 14 and 15): named groups, each one even card (they were cards inside one card).
    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "While reading")
    SettingGroup {
        SettingItem(title = "Reopen the last article", desc = "If you left the app while reading, open that article again on the next start", icon = Icons.Outlined.History, onClick = { g.setRestoreLast(context, !g.restoreLast) }) {
            RYSwitch(activated = g.restoreLast) { g.setRestoreLast(context, !g.restoreLast) }
        }
        SettingItem(title = "Up next card", desc = "The next article's card at the end of each article", icon = Icons.Outlined.SkipNext, onClick = { g.setShowUpNext(context, !g.showUpNext) }) {
            RYSwitch(activated = g.showUpNext) { g.setShowUpNext(context, !g.showUpNext) }
        }
    }
    Spacer(Modifier.height(24.dp))
    MediaAndLinksSettings()

}

/** Held from AI model: where the summary shows, Pocket AI, plain headlines, instructions. */
@Composable
fun AiHoldOptions() {
    val context = LocalContext.current
    val backStack = LocalBackStack.current
    @Suppress("UNCHECKED_CAST")
    fun go(route: Route) { (backStack as? MutableList<Any>)?.add(route) }
    BriefStyle.init(context)
    LedeMotion.init(context)
    val g = LedeGestures.also { it.init(context) }
    SummaryBox.init(context)
    FeedsLayoutPrefs.init(context)
    AddFeedsPrefs.init(context)
    MediaFolders.init(context)
    SavedPrefs.init(context)
    OpeningPrefs.init(context)
    val add = AddFeedsPrefs
    val scopeX = androidx.compose.runtime.rememberCoroutineScope()
    val expand = LocalFeedsGroupListExpand.current
    var boxDialog by remember { mutableStateOf(false) }
    @Suppress("UNUSED_VARIABLE") val unused = listOf(add, scopeX, expand, g)
    SettingItem(title = "Where the AI summary shows", desc = SummaryBox.mode.label + " · " + SummaryBox.mode.desc, icon = Icons.Outlined.AutoAwesome, onClick = { boxDialog = true }) {}
    // Lede (owner, 12 Dec): "Summary length and style" moved to the always-visible AI settings group
    run { // Lede (owner, 8 Dec): Pocket AI's look
        val pa = PocketAiPrefs
        pa.init(context)
        if (!BriefStyle.paper) SettingItem(title = "Pocket AI look", desc = pa.look.label + if (pa.look == PocketAiLook.Glow) " · blue brain, orange star" else " · follows your colours", icon = Icons.Outlined.Psychology, onClick = {
            pa.setLook(context, if (pa.look == PocketAiLook.Glow) PocketAiLook.LedeColours else PocketAiLook.Glow)
        }) {
            PocketAiIcon(size = 36.dp, progress = null, ready = true, tappable = false)
        }
    }
    AiTitlesSettings() // Lede (owner, 21 Dec, mock-up "ai-titles"); it was "Plain headlines"
    SettingItem(title = stringResource(R.string.ai_settings_instructions), desc = "How article summaries, group gists and Triage cards are written", icon = Icons.Outlined.EditNote, onClick = { go(Route.BriefingPrompts) }) {}
    RadioDialog(
        visible = boxDialog,
        title = "Where the AI summary shows",
        options = SummaryBoxMode.entries.map { m ->
            RadioDialogOption(text = m.label, selected = SummaryBox.mode == m) { SummaryBox.setMode(context, m) }
        },
    ) { boxDialog = false }
}

/** Held from Color & style → Glass effect: the Glass page. */
@Composable
fun GlassHoldOptions() {
    val backStack = LocalBackStack.current
    @Suppress("UNCHECKED_CAST")
    SettingItem(title = "Glass looks and fine-tuning", desc = "Looks, blur, tint, refraction, where the glass shows", icon = Icons.Outlined.BlurOn, onClick = { (backStack as? MutableList<Any>)?.add(Route.Glass) }) {}
    // Lede (owner, 10 Dec): the soft page gradient from the Glass Settings mock-ups, as a choice. Tap to switch.
    val context = LocalContext.current
    val soft = SoftBackgroundPrefs
    soft.init(context)
    // Lede (owner, 10 Dec): never on E-ink, so the choice isn't offered there.
    // Lede (owner, 21 Dec, note 2): only while glass is on, as a plain switch (on = behind the whole app, by day).
    if (!me.ash.reader.brief.ui.style.BriefStyle.paper && me.ash.reader.brief.ui.glass.glassActive()) {
        val softOn = soft.mode != SoftBackground.Off
        val flip = { soft.set(context, if (softOn) SoftBackground.Off else SoftBackground.WholeApp) }
        SettingItem(title = "Soft background", desc = "A faint wash of colour behind the whole app, in light theme", icon = Icons.Outlined.Gradient, onClick = flip) {
            RYSwitch(activated = softOn) { flip() }
        }
    }
}

/** Lede (owner, 8 Dec; 19 Dec moved to Advanced settings → For testing): the optional Podcast Index key. */
@Composable
fun PodcastIndexKeyRow() {
    val context = LocalContext.current
    run { // Lede (owner, 8 Dec): Podcast Index key
        val pi = PodcastIndex
        pi.init(context)
        var piDialog by remember { mutableStateOf(false) }
        SettingItem(title = "Podcast Index key", desc = if (pi.configured) "Added: podcast search includes indie shows" else "Optional: adds indie shows to podcast search. Free at podcastindex.org", icon = Icons.Outlined.Podcasts, onClick = { piDialog = true }) {}
        if (piDialog) {
            var k by remember { mutableStateOf(pi.key) }
            var sec by remember { mutableStateOf(pi.secret) }
            InWindowAlertDialog(
                onDismissRequest = { piDialog = false },
                title = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_podcast_index_key)) },
                text = {
                    Column {
                        Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_sign_up_free_at_podcastindex_org), style = MaterialTheme.typography.bodyMedium)
                        OutlinedTextField(value = k, onValueChange = { k = it }, label = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_api_key_2)) }, singleLine = true, modifier = Modifier.padding(top = 8.dp))
                        OutlinedTextField(value = sec, onValueChange = { sec = it }, label = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_api_secret)) }, singleLine = true, modifier = Modifier.padding(top = 8.dp))
                    }
                },
                confirmButton = { TextButton(onClick = { pi.set(context, k, sec); piDialog = false }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_save)) } },
                dismissButton = { TextButton(onClick = { piDialog = false }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_cancel)) } },
            )
        }
    }
}
