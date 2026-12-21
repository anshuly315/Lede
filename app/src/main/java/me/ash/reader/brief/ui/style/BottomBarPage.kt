package me.ash.reader.brief.ui.style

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
                // The bar itself stays on screen while you scroll, so every change shows at once.
                stickyHeader {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp)
                                .clip(RoundedCornerShape(me.ash.reader.brief.ui.Corner.Card))
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .padding(vertical = 6.dp), // Lede: slimmer (5 Dec)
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
                        Spacer(Modifier.height(8.dp))
                    }
                }
                item {
                    // Lede: "Look" (was a second "Style"); the compact bar is one of the bar styles.
                    // Lede (owner, 9 Dec): hold the word "Look" for bar motion, sliding tabs and the pill's glow
                    val barOpen = me.ash.reader.brief.ui.rememberHoldOpen(listOf(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.bar_motion), "Sliding tabs", "Edge", "Glow", "Glow size", "Pill tint"))
                    me.ash.reader.brief.ui.RevealSubtitle("Look", open = barOpen.value, onToggle = { barOpen.value = !barOpen.value })
                    SettingGroup {
                        SettingItem(
                            title = "Bar style",
                            desc = if (BriefLook.compactBar) "Compact" else style.toDesc(context),
                            icon = Icons.Outlined.ViewDay,
                            onClick = { styleDialog = true },
                        ) {}
                        // Lede (owner, 17 Dec): Classic's docked bar can drop the ink and orange line along its top.
                        if (BriefStyle.design == DesignStyle.Classic && !BriefStyle.paper && !BriefLook.compactBar) SettingItem(
                            title = "Line along the top",
                            desc = if (BriefStyle.barRules) "Ink and orange rule over the bar" else "Off: a plain bar",
                            icon = Icons.Outlined.HorizontalRule,
                            onClick = { BriefStyle.setBarRules(context, !BriefStyle.barRules) },
                        ) { me.ash.reader.ui.component.base.RYSwitch(activated = BriefStyle.barRules) { BriefStyle.setBarRules(context, !BriefStyle.barRules) } }
                    }
                    // Lede (owner, 7 Dec): the size and spacing sliders show only when asked for.
                    var showSizes by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
                    SettingGroup {
                        SettingItem(
                            title = "Size and spacing",
                            desc = "Thickness, distance from the edges, gaps",
                            icon = Icons.Outlined.Straighten,
                            onClick = { showSizes = !showSizes },
                        ) { me.ash.reader.ui.component.base.RYSwitch(activated = showSizes) { showSizes = !showSizes } }
                    }
                    Spacer(Modifier.height(16.dp))
                    androidx.compose.animation.AnimatedVisibility(visible = showSizes) {
                    Column {
                    // Lede: the bar's padding and label gap belong with its other measures, under Bottom bar.
                    BottomBarSections {
                        // Lede: the compact bar sizes itself, so it has no side padding.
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
                        // Lede: how close a tab's name sits to its icon (hidden when the bar shows icons only).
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
                    me.ash.reader.brief.ui.HoldOptions(barOpen.value, "Bar motion") { BottomBarHoldOptions() }
                    // Lede: the article page's bar has its own height.
                    Spacer(Modifier.height(16.dp))
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Article page bar")
                    androidx.compose.foundation.layout.Column(Modifier.padding(horizontal = 16.dp)) {
                        // Lede: a sample bar that changes as the slider moves.
                        me.ash.reader.brief.reading.ArticleBarPreview(Modifier.padding(bottom = 8.dp))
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
                    Spacer(Modifier.height(16.dp))
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Article page buttons")
                    me.ash.reader.brief.reading.ArticleButtonSwitches()
                }
                // Lede (owner, 19 Dec, settings board): the list's Mark as read and AI buttons, the same switches as the
                // View menu's Buttons tab, so the settings search finds them.
                item {
                    Spacer(Modifier.height(16.dp))
                    me.ash.reader.ui.component.base.Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "List buttons")
                    androidx.compose.foundation.layout.Column(Modifier.padding(horizontal = 24.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)) {
                        me.ash.reader.brief.list.ButtonSpots(showHeader = false)
                    }
                }
                item {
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
