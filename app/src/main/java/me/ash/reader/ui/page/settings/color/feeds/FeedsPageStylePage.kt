package me.ash.reader.ui.page.settings.color.feeds

import kotlin.math.roundToInt // Brief You: the number sheet
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import me.ash.reader.R
import me.ash.reader.infrastructure.preference.*
import me.ash.reader.ui.component.base.*
import me.ash.reader.ui.page.settings.SettingItem
import me.ash.reader.ui.theme.palette.onLight
import androidx.compose.ui.graphics.Color
import me.ash.reader.brief.feeds.FeedsLayoutPrefs
import me.ash.reader.brief.feeds.TopCard
import me.ash.reader.brief.feeds.TopCardLook
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.HoldOptions
import me.ash.reader.brief.ui.LedeSettingsPage
import me.ash.reader.brief.ui.NumberSheet
import me.ash.reader.brief.ui.RevealSubtitle
import me.ash.reader.brief.ui.SettingGroup
import me.ash.reader.brief.ui.SoftWhere
import me.ash.reader.brief.ui.glass.BriefGlass
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle
import me.ash.reader.brief.ui.style.FeedsPageHoldOptions
import me.ash.reader.brief.ui.style.FeedsTitleSettings
import me.ash.reader.infrastructure.preference.LocalHideEmptyGroups

@Composable
fun FeedsPageStylePage(
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val filterBarStyle = LocalFeedsFilterBarStyle.current
    val filterBarPadding = LocalFeedsFilterBarPadding.current
    val filterBarTonalElevation = LocalFeedsFilterBarTonalElevation.current
    val topBarTonalElevation = LocalFeedsTopBarTonalElevation.current
    val groupListExpand = LocalFeedsGroupListExpand.current
    val groupListTonalElevation = LocalFeedsGroupListTonalElevation.current

    val scope = rememberCoroutineScope()

    var ledeTopCardDialog by remember { mutableStateOf(false) } // Lede (owner, 17-19 Dec)
    var filterBarStyleDialogVisible by remember { mutableStateOf(false) }
    var filterBarPaddingDialogVisible by remember { mutableStateOf(false) }
    var filterBarTonalElevationDialogVisible by remember { mutableStateOf(false) }
    var topBarTonalElevationDialogVisible by remember { mutableStateOf(false) }
    var groupListTonalElevationDialogVisible by remember { mutableStateOf(false) }

    var filterBarPaddingValue: Int? by remember { mutableStateOf(filterBarPadding) }

    RYScaffold(
        containerColor = MaterialTheme.colorScheme.surface onLight MaterialTheme.colorScheme.inverseOnSurface,
        navigationIcon = {
            FeedbackIconButton(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.back),
                tint = MaterialTheme.colorScheme.onSurface,
                onClick = onBack
            )
        },
        content = {
            LedeSettingsPage(gap = 6.dp) { // Brief You (Lede, 6 Dec evening): fills the page // Brief You: scrolls to a setting picked in the settings search
                item {
                    DisplayText(text = stringResource(R.string.feeds_page), desc = "")
                }

                // Preview
                // Lede (owner, 21 Dec, note 8, board 4 pick A): pinned, so it stays in view while the rows below scroll.
                stickyHeader {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp) // Lede (owner, 24 Dec): in line with the cards under it (was 24)
                            .clip(RoundedCornerShape(Corner.Card))
                            .background(
                                MaterialTheme.colorScheme.inverseOnSurface
                                        onLight MaterialTheme.colorScheme.surface.copy(0.7f)
                            )
                            .clickable { },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FeedsPagePreview(
                            topBarTonalElevation = topBarTonalElevation,
                            groupListExpand = groupListExpand,
                            filterBarStyle = filterBarStyle.value,
                            filterBarFilled = true,
                            filterBarPadding = filterBarPadding.dp,
                            filterBarTonalElevation = filterBarTonalElevation.value.dp,
                        )
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }

                // Top Bar
                // Lede (owner, 12 Dec): its only row, Tonal elevation, has no effect on E-ink's paper (no surface tint), so the section hides there.
                if (!BriefStyle.paper) item {
                    Subtitle(
                        modifier = Modifier.padding(horizontal = 24.dp),
                        text = stringResource(R.string.top_bar)
                    )
                    SettingGroup { // Brief You: the section as one joined card
                    // Lede (owner, 21 Dec, note 8): the row says what it tints and when it has no effect.
                    val amoled = MaterialTheme.colorScheme.surface == Color.Black
                    val softOn = me.ash.reader.brief.ui.softBackgroundOn(SoftWhere.App)
                    SettingItem(
                        title = "Top bar colour tint",
                        enabled = !amoled && !softOn,
                        desc = when {
                            amoled -> "No effect on AMOLED black"
                            softOn -> "No effect while Soft background is on: the bar sits in it"
                            else -> "${topBarTonalElevation.value} dp · A wash of your colour behind the bar at the top of Feeds"
                        },
                        onClick = {
                            if (!amoled && !softOn) topBarTonalElevationDialogVisible = true
                        },
                    ) {}
                    } // Brief You
//                    Tips(text = stringResource(R.string.tips_top_bar_tonal_elevation))
                    Spacer(modifier = Modifier.height(24.dp))
                }

                // Lede (owner, 19 Dec, settings board): the Feeds page has its own entry in Settings; its title and Hide
                // empty folders moved here from Startup & alerts, and holding "Feeds page" shows its hidden options.
                item {
                    val hideEmptyGroups = LocalHideEmptyGroups.current
                    val held = me.ash.reader.brief.ui.rememberHoldOpen(listOf("Feeds page layout", stringResource(R.string.always_expand), "Folder side line", "Soft row tint", "Saved folder look", "Watch & listen", "Trending on the Front page", "Trending: where it looks", "Hide Discover", "Hide Front page", "Feeds density", "Tablet layout", "Feeds page on wide screens"))
                    RevealSubtitle(stringResource(R.string.feeds_page), open = held.value, onToggle = { held.value = !held.value })
                    SettingGroup {
                        FeedsTitleSettings()
                        SettingItem(
                            title = stringResource(R.string.hide_empty_groups),
                            onClick = { hideEmptyGroups.toggle(context, scope) },
                        ) {
                            me.ash.reader.ui.component.base.RYSwitch(activated = hideEmptyGroups.value) { hideEmptyGroups.toggle(context, scope) }
                        }
                        // Lede (owner, 21 Dec): the pills behind the unread counts, as before design round 2.
                        val flp = FeedsLayoutPrefs.also { it.init(context) }
                        SettingItem(
                            title = "Count pills",
                            desc = if (flp.countPills) "Unread counts sit in pills" else "Unread counts are plain numbers",
                            onClick = { flp.setCountPills(context, !flp.countPills) },
                        ) {
                            me.ash.reader.ui.component.base.RYSwitch(activated = flp.countPills) { flp.setCountPills(context, !flp.countPills) }
                        }
                    }
                    HoldOptions(held.value, "Feeds page, Front page and Discover") {
                        FeedsPageHoldOptions()
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }

                // Lede (owner, 17-19 Dec): the top card's look (Lede art, Greeting or Plain).
                item {
                    TopCard.init(context)
                    Subtitle(
                        modifier = Modifier.padding(horizontal = 24.dp),
                        text = "Top card",
                    )
                    SettingGroup {
                    SettingItem(
                        title = "Look",
                        desc = TopCard.look.let { it.label + " · " + it.desc },
                        onClick = { ledeTopCardDialog = true },
                    ) {}
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }

                // Group List
                item {
                    Subtitle(
                        modifier = Modifier.padding(horizontal = 24.dp),
                        text = stringResource(R.string.group_list)
                    )
                    SettingGroup { // Brief You: the section as one joined card
                    SettingItem(
                        title = stringResource(R.string.always_expand),
                        onClick = {
                            (!groupListExpand).put(context, scope)
                        },
                    ) {
                        RYSwitch(activated = groupListExpand.value) {
                            (!groupListExpand).put(context, scope)
                        }
                    }
                    } // Brief You
/*                    SettingItem(
                        title = stringResource(R.string.tonal_elevation),
                        desc = "${groupListTonalElevation.value}dp",
                        onClick = {
                            groupListTonalElevationDialogVisible = true
                        },
                    ) {}
                    Tips(text = stringResource(R.string.tips_group_list_tonal_elevation))
                    Spacer(modifier = Modifier.height(24.dp))*/
                }

                // Filter Bar
                if (!BriefStyle.paper) item { // Lede (20 Dec): its one row left has no effect in E-ink
                    Subtitle(
                        modifier = Modifier.padding(horizontal = 24.dp),
                        text = "Bottom bar", // Lede (note 8): named as on Bar & buttons
                    )
                    SettingGroup { // Brief You: the section as one joined card
                    // Lede (owner, 20 Dec): Style and Horizontal padding were here too; they are set on Bar & buttons
                    // (for Feeds and the lists together), so only the row that page lacks stays.
                    // Lede (owner, 21 Dec, note 8): Classic's bar keeps its own tone (BriefFilterBar), and glass draws the bar itself.
                    val classicBar = BriefStyle.design == DesignStyle.Classic
                    val glassBar = me.ash.reader.brief.ui.glass.glassActive() && BriefGlass.barGlass
                    if (!BriefStyle.paper) SettingItem( // Lede (owner, 12 Dec): no effect in E-ink
                        title = "Bottom bar colour tint",
                        enabled = !classicBar && !glassBar,
                        desc = when {
                            classicBar -> "No effect in Classic: its bar keeps its own tone. Works in Expressive"
                            glassBar -> "No effect while the bar is glass"
                            else -> "${filterBarTonalElevation.value} dp · A wash of your colour on the bar under Feeds"
                        },
                        onClick = {
                            if (!classicBar && !glassBar) filterBarTonalElevationDialogVisible = true
                        },
                    ) {}
                    } // Brief You
                }
                item {
                    Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                }
            }
        }
    )

    RadioDialog( // Lede (owner, 17-19 Dec)
        visible = ledeTopCardDialog,
        title = "Top card",
        options = TopCardLook.entries.map {
            RadioDialogOption(
                text = it.label,
                selected = TopCard.look == it,
            ) {
                TopCard.set(context, it)
            }
        }
    ) {
        ledeTopCardDialog = false
    }

    RadioDialog(
        visible = filterBarStyleDialogVisible,
        title = stringResource(R.string.style),
        options = FeedsFilterBarStylePreference.values.map {
            RadioDialogOption(
                text = it.toDesc(context),
                selected = filterBarStyle == it,
            ) {
                it.put(context, scope)
            }
        }
    ) {
        filterBarStyleDialogVisible = false
    }

    // Brief You: number settings are a slider sheet (NumberSheet)
    if (filterBarPaddingDialogVisible) NumberSheet(
        title = stringResource(R.string.horizontal_padding),
        value = filterBarPadding.toFloat(),
        range = 0f..120f,
        step = 4f,
        default = FeedsFilterBarPaddingPreference.default.toFloat(),
        suffix = "dp",
        onSave = { FeedsFilterBarPaddingPreference.put(context, scope, it.roundToInt()) },
        onDismiss = { filterBarPaddingDialogVisible = false },
    )

    RadioDialog(
        visible = filterBarTonalElevationDialogVisible,
        title = stringResource(R.string.tonal_elevation),
        options = FeedsFilterBarTonalElevationPreference.values.map {
            RadioDialogOption(
                text = it.toDesc(context),
                selected = it == filterBarTonalElevation,
            ) {
                it.put(context, scope)
            }
        }
    ) {
        filterBarTonalElevationDialogVisible = false
    }

    RadioDialog(
        visible = topBarTonalElevationDialogVisible,
        title = stringResource(R.string.tonal_elevation),
        options = FeedsTopBarTonalElevationPreference.values.map {
            RadioDialogOption(
                text = it.toDesc(context),
                selected = it == topBarTonalElevation,
            ) {
                it.put(context, scope)
            }
        }
    ) {
        topBarTonalElevationDialogVisible = false
    }

/*    RadioDialog(
        visible = groupListTonalElevationDialogVisible,
        title = stringResource(R.string.tonal_elevation),
        options = FeedsGroupListTonalElevationPreference.values.map {
            RadioDialogOption(
                text = it.toDesc(context),
                selected = it == groupListTonalElevation,
            ) {
                it.put(context, scope)
            }
        }
    ) {
        groupListTonalElevationDialogVisible = false
    }*/
}
