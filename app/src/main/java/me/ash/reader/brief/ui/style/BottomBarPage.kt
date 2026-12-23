package me.ash.reader.brief.ui.style

import androidx.compose.foundation.border
import androidx.compose.material.icons.outlined.SwipeRight
import androidx.compose.material.icons.outlined.Animation
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.FormatUnderlined
import androidx.compose.material.icons.outlined.ArrowDropUp
import androidx.compose.foundation.clickable
import me.ash.reader.brief.ui.selectedLookClip
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.SettingsEthernet
import androidx.compose.material.icons.outlined.ViewDay
import androidx.compose.material.icons.outlined.Height
import androidx.compose.material.icons.outlined.HorizontalRule
import androidx.compose.material.icons.outlined.SpaceBar
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import me.ash.reader.R
import me.ash.reader.brief.ui.BriefFilterBar
import me.ash.reader.brief.ui.NumberSheet
import me.ash.reader.brief.ui.SettingGroup
import me.ash.reader.domain.model.general.Filter
import me.ash.reader.infrastructure.preference.FeedsFilterBarPaddingPreference
import me.ash.reader.infrastructure.preference.FeedsFilterBarStylePreference
import me.ash.reader.infrastructure.preference.FlowFilterBarPaddingPreference
import me.ash.reader.infrastructure.preference.FlowFilterBarStylePreference
import me.ash.reader.infrastructure.preference.LocalFlowFilterBarPadding
import me.ash.reader.infrastructure.preference.LocalFlowFilterBarStyle
import me.ash.reader.infrastructure.preference.LocalFlowFilterBarTonalElevation
import me.ash.reader.ui.component.base.DisplayText
import me.ash.reader.ui.component.base.FeedbackIconButton
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.component.base.RadioDialog
import me.ash.reader.ui.component.base.RadioDialogOption
import me.ash.reader.ui.component.base.Subtitle
import me.ash.reader.ui.page.settings.SettingItem
import me.ash.reader.ui.theme.palette.onLight

/**
 * Brief You: the bottom bar's settings in one place. They used to be spread over the Feeds page,
 * the Flow page and Colour & style; the style and spacing set here apply to the bar on both the
 * Feeds page and the article list.
 */
@OptIn(ExperimentalFoundationApi::class)
@Suppress("DEPRECATION")
@Composable
fun BottomBarPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val style = LocalFlowFilterBarStyle.current
    val padding = LocalFlowFilterBarPadding.current
    val elevation = LocalFlowFilterBarTonalElevation.current
    var styleDialog by remember { mutableStateOf(false) }
    var paddingSheet by remember { mutableStateOf(false) }
    var previewFilter by remember { mutableStateOf(Filter.Unread) }
    var articleUp by remember { mutableStateOf(false) }
    var lastUp by remember { mutableStateOf(false) }
    var headerBottom by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    var motionDialog by remember { mutableStateOf(false) }
    var edgeDialog by remember { mutableStateOf(false) }

    RYScaffold(
        containerColor = MaterialTheme.colorScheme.surface onLight MaterialTheme.colorScheme.inverseOnSurface,
        navigationIcon = {
            FeedbackIconButton(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.back),
                tint = MaterialTheme.colorScheme.onSurface,
                onClick = onBack,
            )
        },
        content = {
            me.ash.reader.brief.ui.LedeSettingsPage(gap = 6.dp) { // Brief You (Lede, 6 Dec evening): fills the page // Brief You: scrolls to a setting picked in the settings search
                item { DisplayText(text = "Bar & buttons", desc = "") } // Lede (owner, 19 Dec, settings board)
                // Lede (owner, 21 Dec, mock-up G): one pinned preview, and two boxes above it pick which bar it shows.
                stickyHeader {
                    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).onGloballyPositioned { headerBottom = it.positionInWindow().y + it.size.height }) {
                        ChoiceBoxes(listOf("List bar", "Article page"), if (articleUp) 1 else 0, Modifier.padding(horizontal = 24.dp, vertical = 4.dp)) { articleUp = it == 1 }
                        androidx.compose.animation.Crossfade(articleUp, label = "barPreview") { article ->
                            // Lede (owner, 21 Dec: "needs slight betterment"): one small article page in a frame: its top bar,
                            // a headline and a line of text, and its bottom bar.
                            if (article) Column(
                                Modifier.fillMaxWidth().padding(horizontal = 24.dp)
                                    .clip(RoundedCornerShape(me.ash.reader.brief.ui.Corner.Card))
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(me.ash.reader.brief.ui.Corner.Card))
                                    .background(MaterialTheme.colorScheme.surface)
                            ) {
                                me.ash.reader.brief.reading.ArticleTopBarPreview(framed = false)
                                me.ash.reader.brief.reading.ArticleBarPreview(short = true)
                            } else Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp)
                                    .clip(RoundedCornerShape(me.ash.reader.brief.ui.Corner.Card))
                                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                    .padding(vertical = 6.dp),
                            ) {
                                BriefFilterBar(
                                    modifier = Modifier.fillMaxWidth(),
                                    filter = previewFilter,
                                    filterBarStyle = style.value,
                                    filterBarFilled = true,
                                    filterBarPadding = padding.dp,
                                    filterBarTonalElevation = elevation.value.dp,
                                    filterOnClick = { previewFilter = it }, // named: the bar's last parameter is now the AI button
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }
                // Look: the list bar's shape.
                item {
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Look")
                    SettingGroup {
                        SettingItem(
                            title = "Bar style",
                            desc = if (BriefLook.compactBar) "Compact" else style.toDesc(context),
                            icon = Icons.Outlined.ViewDay,
                            onClick = { styleDialog = true }, // Lede (owner, 21 Dec): the pop-up list, as before
                        ) {}
                        // Lede (owner, 17 Dec): Classic's docked bar can drop the ink and orange line along its top.
                        if (BriefStyle.design == DesignStyle.Classic && !BriefStyle.paper && !BriefLook.compactBar) SettingItem(
                            title = "Line along the top",
                            desc = if (BriefStyle.barRules) "Ink and orange rule over the bar" else "Off: a plain bar",
                            icon = Icons.Outlined.HorizontalRule,
                            onClick = { BriefStyle.setBarRules(context, !BriefStyle.barRules) },
                        ) { me.ash.reader.ui.component.base.RYSwitch(activated = BriefStyle.barRules) { BriefStyle.setBarRules(context, !BriefStyle.barRules) } }
                        var showSizes by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
                        SettingItem(
                            title = "Size and spacing",
                            desc = "Thickness, distance from the edges, gaps",
                            icon = Icons.Outlined.Straighten,
                            onClick = { showSizes = !showSizes },
                        ) { me.ash.reader.ui.component.base.RYSwitch(activated = showSizes) { showSizes = !showSizes } }
                        androidx.compose.animation.AnimatedVisibility(visible = showSizes) {
                            Column(Modifier.padding(horizontal = 8.dp)) {
                                // Lede (owner, 22 Dec): Thickness, Distance from the sides and Distance from the bottom are back.
                                BottomBarMeasures {
                                if (!BriefLook.compactBar) LookSlider(
                                    icon = Icons.Outlined.SpaceBar,
                                    label = stringResource(R.string.horizontal_padding),
                                    value = padding.toFloat().coerceAtMost(me.ash.reader.brief.ui.MAX_BAR_PADDING.toFloat()),
                                    range = 0f..me.ash.reader.brief.ui.MAX_BAR_PADDING.toFloat(),
                                    steps = me.ash.reader.brief.ui.MAX_BAR_PADDING / 4 - 1,
                                    onChange = {
                                        FlowFilterBarPaddingPreference.put(context, scope, it.roundToInt())
                                        FeedsFilterBarPaddingPreference.put(context, scope, it.roundToInt())
                                    },
                                )
                                if (BriefLook.compactBar || style != FlowFilterBarStylePreference.Icon) LookSlider(
                                    icon = Icons.Outlined.Height,
                                    label = "Icon to label gap",
                                    value = BriefLook.labelGap,
                                    range = 0f..12f,
                                    steps = 11,
                                    onChange = { BriefLook.setLabelGap(context, it) },
                                )
                                }
                            }
                        }
                    }
                }
                // Chosen tab: each mark is its own switch and works with any of the others (kept per style).
                item {
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Chosen tab")
                    val glass = me.ash.reader.brief.ui.glass.BriefGlass.also { it.init(context) }
                    me.ash.reader.brief.motion.TabMarks.init(context)
                    SettingGroup {
                        if (BriefLook.compactBar) SettingItem(title = "The compact bar has its own pill", desc = "Pick Icons or Labels above to mix the marks below", onClick = {}) {}
                        else {
                            me.ash.reader.brief.motion.TabMarks.Mark.entries.filter { me.ash.reader.brief.motion.TabMarks.applies(it) }.forEach { m ->
                                val on = me.ash.reader.brief.motion.TabMarks.on(m)
                                val (title, desc) = markText(m)
                                SettingItem(title = title, desc = desc, icon = markIcon(m), onClick = { me.ash.reader.brief.motion.TabMarks.set(context, m, !on) }) {
                                    me.ash.reader.ui.component.base.RYSwitch(activated = on) { me.ash.reader.brief.motion.TabMarks.set(context, m, !on) }
                                }
                                // The slide moves the pill, so it shows only while the pill is on.
                                if (m == me.ash.reader.brief.motion.TabMarks.Mark.Pill && on && !BriefStyle.paper) SettingItem(
                                    title = "Pill slides between tabs",
                                    desc = "Drag it to switch",
                                    icon = Icons.Outlined.SwipeRight,
                                    onClick = { glass.setSlidingTabs(context, !glass.slidingTabs) },
                                ) { me.ash.reader.ui.component.base.RYSwitch(activated = glass.slidingTabs) { glass.setSlidingTabs(context, !glass.slidingTabs) } }
                            }
                        }
                        if (!BriefStyle.paper) {
                            SettingItem(
                                title = "Motion",
                                desc = stringResource(BriefStyle.barMotion.title) + " · the pill, the press, the icon's move and the tick",
                                icon = Icons.Outlined.Animation,
                                onClick = { motionDialog = true },
                            ) {}
                        }
                    }
                }
                // Pill: glow, tint and edge, for the plain pill and the glass one alike.
                if (!BriefStyle.paper) item {
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Pill")
                    val gp = me.ash.reader.brief.ui.GlassPiece.also { it.init(context) }
                    val glassOn = me.ash.reader.brief.ui.glass.glassActive()
                    SettingGroup {
                        Column(Modifier.padding(horizontal = 8.dp)) {
                            LookSlider(icon = Icons.Outlined.LightMode, label = "Glow", value = gp.glow, range = 0f..100f, steps = 9, onChange = { gp.setGlow(context, it) }, unit = "%")
                            LookSlider(icon = Icons.Outlined.BlurOn, label = "Glow size", value = gp.glowSize, range = 4f..28f, steps = 11, onChange = { gp.setGlowSize(context, it) })
                            LookSlider(
                                icon = Icons.Outlined.Palette, label = "Tint",
                                value = if (glassOn) gp.tint else (if (gp.tintPlain < 0f) 24f else gp.tintPlain),
                                range = 10f..50f, steps = 7,
                                onChange = { if (glassOn) gp.setTint(context, it) else gp.setTintPlain(context, it) }, unit = "%",
                            )
                        }
                        SettingItem(
                            title = "Edge",
                            desc = gp.edgeNames[if (glassOn) gp.edge else gp.edgePlain] + (if (glassOn) " · the glass pill's rim" else " · a line round the pill"),
                            icon = Icons.Outlined.CheckBoxOutlineBlank,
                            onClick = { edgeDialog = true },
                        ) {}
                    }
                }
                // Lede (owner, 19 Dec, settings board): the list's Mark as read and AI buttons, the same switches as the
                // View menu's Buttons tab, so the settings search finds them.
                item {
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "List buttons")
                    Column(Modifier.padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        me.ash.reader.brief.list.ButtonSpots(showHeader = false)
                    }
                }
                item {
                    // Lede (owner, 21 Dec): scrolling down to here shows the article page's bars in the pinned preview, and
                    // scrolling back up the list bar (measured from under the preview, so its change of height doesn't count).
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp).onGloballyPositioned {
                        val below = it.positionInWindow().y - headerBottom
                        val up = below < 240f
                        if (up != lastUp) { lastUp = up; articleUp = up }
                    }, text = "Article page bar")
                    Column(Modifier.padding(horizontal = 16.dp)) {
                        LookSlider(
                            icon = Icons.Outlined.Height,
                            label = if (BriefStyle.design == DesignStyle.Classic) "Bar height" else "Pill thickness",
                            value = BriefLook.readingBar,
                            range = 44f..72f,
                            steps = 6,
                            onChange = { BriefLook.setReadingBar(context, it) },
                        )
                        if (BriefStyle.design != DesignStyle.Classic) LookSlider( // Lede: roadmap item 5
                            icon = Icons.Outlined.SettingsEthernet,
                            label = "Pill side padding",
                            value = BriefLook.readingBarPadding,
                            range = 2f..28f,
                            steps = 12,
                            onChange = { BriefLook.setReadingBarPadding(context, it) },
                        )
                    }
                }
                // Lede (owner, 21 Dec, note 9): the article page's own buttons, each with a switch.
                item {
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Article page buttons")
                    me.ash.reader.brief.reading.ArticleButtonSwitches()
                }
                // Lede (owner, 21 Dec): everything on this page back to Lede's own (the article's buttons have their own reset above).
                item {
                    androidx.compose.material3.TextButton(
                        onClick = {
                            BriefLook.setCompactBar(context, false)
                            FlowFilterBarStylePreference.default.put(context, scope)
                            FeedsFilterBarStylePreference.default.put(context, scope)
                            FlowFilterBarPaddingPreference.put(context, scope, FlowFilterBarPaddingPreference.default)
                            FeedsFilterBarPaddingPreference.put(context, scope, FeedsFilterBarPaddingPreference.default)
                            BriefLook.setLabelGap(context, 4f)
                            BriefStyle.setBarRules(context, true)
                            me.ash.reader.brief.ui.glass.BriefGlass.setSlidingTabs(context, true)
                            BriefStyle.setBarMotion(context, BarMotion.Follow)
                            me.ash.reader.brief.motion.TabMarks.reset(context)
                            me.ash.reader.brief.ui.GlassPiece.reset(context)
                            BriefLook.setReadingBar(context, 56f)
                            BriefLook.setReadingBarPadding(context, 10f)
                        },
                        modifier = Modifier.padding(start = 12.dp, top = 8.dp),
                    ) { androidx.compose.material3.Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_back_to_lede_s_bar_settings)) }
                    Spacer(Modifier.height(24.dp))
                    Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                }
            }
        },
    )

    RadioDialog(
        visible = styleDialog,
        title = stringResource(R.string.style),
        options = FlowFilterBarStylePreference.values.map { option ->
            RadioDialogOption(text = option.toDesc(context), selected = option == style && !BriefLook.compactBar) {
                BriefLook.setCompactBar(context, false) // Lede
                option.put(context, scope)
                // The Feeds page's bar follows, so there is one bottom bar style.
                FeedsFilterBarStylePreference.values.firstOrNull { it.value == option.value }?.put(context, scope)
            }
        } + RadioDialogOption( // Lede: the compact bar, as a fourth style
            text = "Compact",
            selected = BriefLook.compactBar,
        ) { BriefLook.setCompactBar(context, true) },
    ) { styleDialog = false }

    // Lede (owner, 21 Dec): Motion and Edge as pop-up lists, like Bar style.
    RadioDialog(
        visible = motionDialog,
        title = "Motion",
        options = listOf(BarMotion.Follow, BarMotion.Still, BarMotion.Current, BarMotion.SolCube).map { m ->
            RadioDialogOption(text = stringResource(m.title), selected = m == BriefStyle.barMotion) { BriefStyle.setBarMotion(context, m) }
        },
    ) { motionDialog = false }
    val gpd = me.ash.reader.brief.ui.GlassPiece
    val glassNow = me.ash.reader.brief.ui.glass.glassActive()
    RadioDialog(
        visible = edgeDialog,
        title = "Edge",
        options = gpd.edgeNames.mapIndexed { i, name ->
            RadioDialogOption(text = name, selected = i == (if (glassNow) gpd.edge else gpd.edgePlain)) {
                if (glassNow) gpd.setEdge(context, i) else gpd.setEdgePlain(context, i)
            }
        },
    ) { edgeDialog = false }

    if (paddingSheet) NumberSheet(
        title = stringResource(R.string.horizontal_padding),
        value = padding.toFloat(),
        range = 0f..120f,
        step = 4f,
        default = FlowFilterBarPaddingPreference.default.toFloat(),
        suffix = "dp",
        onSave = {
            FlowFilterBarPaddingPreference.put(context, scope, it.roundToInt())
            FeedsFilterBarPaddingPreference.put(context, scope, it.roundToInt())
        },
        onDismiss = { paddingSheet = false },
    )
}

/** Lede (owner, 21 Dec, mock-up G): a row of square choice boxes in the shared selected look (as the Edge choices). */
@Composable
private fun ChoiceBoxes(options: List<String>, chosen: Int, modifier: Modifier = Modifier, onPick: (Int) -> Unit) {
    androidx.compose.foundation.layout.Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEachIndexed { i, name ->
            val on = chosen == i
            Box(
                Modifier.weight(1f).height(40.dp)
                    .selectedLookClip(on, RoundedCornerShape(me.ash.reader.brief.ui.Corner.Small))
                    .clickable { me.ash.reader.brief.ui.LedeHaptics.tap(); onPick(i) },
                contentAlignment = androidx.compose.ui.Alignment.Center,
            ) {
                androidx.compose.material3.Text(
                    name, style = MaterialTheme.typography.labelLarge, maxLines = 1,
                    fontWeight = me.ash.reader.brief.ui.SelectedLook.weight(on), color = me.ash.reader.brief.ui.SelectedLook.content(on),
                )
            }
        }
    }
}

/** Lede: each mark's icon. */
private fun markIcon(m: me.ash.reader.brief.motion.TabMarks.Mark): androidx.compose.ui.graphics.vector.ImageVector = when (m) {
    me.ash.reader.brief.motion.TabMarks.Mark.Pill -> Icons.Outlined.CheckBoxOutlineBlank
    me.ash.reader.brief.motion.TabMarks.Mark.Press -> Icons.Outlined.TouchApp
    me.ash.reader.brief.motion.TabMarks.Mark.Own -> Icons.Outlined.AutoAwesome
    me.ash.reader.brief.motion.TabMarks.Mark.Bold -> Icons.Outlined.FormatBold
    me.ash.reader.brief.motion.TabMarks.Mark.Underline -> Icons.Outlined.FormatUnderlined
    me.ash.reader.brief.motion.TabMarks.Mark.Tick -> Icons.Outlined.ArrowDropUp
}

/** Lede: the name and line for each chosen-tab mark. */
private fun markText(m: me.ash.reader.brief.motion.TabMarks.Mark): Pair<String, String> {
    val look = me.ash.reader.brief.motion.TabMarks.look()
    return when (m) {
        me.ash.reader.brief.motion.TabMarks.Mark.Pill -> "Pill" to (if (look == "eink") "A square ink box round the chosen tab" else "A soft pill behind the chosen tab")
        me.ash.reader.brief.motion.TabMarks.Mark.Press -> "Press" to "The icon presses in and eases back"
        me.ash.reader.brief.motion.TabMarks.Mark.Own -> "Icon's own move" to (if (look == "classic") "The star fills, the dot settles, the lines set in" else "The star turns, the dot pops, the lines hop")
        me.ash.reader.brief.motion.TabMarks.Mark.Bold -> "Bold name" to "The icon turns solid and the name bold"
        me.ash.reader.brief.motion.TabMarks.Mark.Underline -> "Underline" to "A rule draws in under the name"
        me.ash.reader.brief.motion.TabMarks.Mark.Tick -> "Tick along the top" to "A short mark rides along the top of the bar"
    }
}
