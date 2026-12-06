package me.ash.reader.brief.ui.style

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.material.icons.Icons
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
import me.ash.reader.brief.ui.SettingGroup
import me.ash.reader.ui.component.base.DisplayText
import me.ash.reader.ui.component.base.FeedbackIconButton
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.component.base.RYSwitch
import me.ash.reader.ui.component.base.RadioDialog
import me.ash.reader.ui.component.base.RadioDialogOption
import me.ash.reader.ui.component.base.Subtitle
import me.ash.reader.ui.page.settings.SettingItem

/**
 * Lede: small extras most people never need, kept out of the usual screens. Unlocked by tapping the
 * version seven times in About, like Android's developer options; the row then shows at the bottom
 * of About. Add a minor setting here rather than in Colour & style.
 */
@Composable
fun HiddenSettingsPage(onBack: () -> Unit) {
    val context = LocalContext.current
    BriefStyle.init(context)
    var openingDialog by remember { mutableStateOf(false) }
    var openingPick by remember { mutableStateOf<String?>(null) } // Lede (owner, 6 Dec): style, ring, reveal or background
    var motionDialog by remember { mutableStateOf(false) }
    var barMotionDialog by remember { mutableStateOf(false) }
    var boxDialog by remember { mutableStateOf(false) }
    var headerDialog by remember { mutableStateOf(false) } // Lede: Settings header style
    var feedsLayoutDialog by remember { mutableStateOf(false) } // Lede: Feeds page layout
    var topicOrderDialog by remember { mutableStateOf(false) } // Lede (Batch D): More topics order
    var trendingDialog by remember { mutableStateOf(false) } // Lede: Trending source
    val backStack = me.ash.reader.brief.ui.LocalBackStack.current
    @Suppress("UNCHECKED_CAST")
    fun go(route: me.ash.reader.ui.page.nav3.key.Route) { (backStack as? MutableList<Any>)?.add(route) }
    me.ash.reader.brief.ai.SummaryBox.init(context)
    LedeMotion.init(context)

    @Suppress("DEPRECATION")
    RYScaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        navigationIcon = {
            FeedbackIconButton(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.back),
                tint = MaterialTheme.colorScheme.onSurface,
                onClick = onBack,
            )
        },
        content = {
            me.ash.reader.brief.search.SettingsLazyColumn {
                item { DisplayText(text = stringResource(R.string.hidden_settings), desc = "") }
                item {
                    Text(
                        stringResource(R.string.hidden_settings_intro),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
                    )
                    Spacer(Modifier.height(16.dp))
                }
                item {
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = stringResource(R.string.animation_section))
                    SettingGroup {
                        SettingItem(
                            title = stringResource(R.string.motion_level),
                            desc = stringResource(LedeMotion.level.title),
                            onClick = { motionDialog = true },
                        ) {}
                        SettingItem(
                            title = stringResource(R.string.opening_animation),
                            desc = stringResource(BriefStyle.opening.title),
                            onClick = { openingDialog = true },
                        ) {}
                        // Lede (owner, 6 Dec): the opening's own choices, and a button to watch it again.
                        me.ash.reader.brief.splash.OpeningPrefs.init(context)
                        val op = me.ash.reader.brief.splash.OpeningPrefs
                        SettingItem(title = "Opening: style", desc = op.style.label, onClick = { openingPick = "style" }) {}
                        if (op.style == me.ash.reader.brief.splash.OpeningStyle.New) {
                            SettingItem(title = "Opening: final ring", desc = op.ring.label, onClick = { openingPick = "ring" }) {}
                            SettingItem(title = "Opening: reveal", desc = op.reveal.label, onClick = { openingPick = "reveal" }) {}
                            SettingItem(title = "Opening: background", desc = op.background.label, onClick = { openingPick = "background" }) {}
                        }
                        SettingItem(
                            title = "Play opening",
                            desc = "Watch the opening animation now",
                            onClick = { op.replay++ },
                        ) {}
                        SettingItem( // Lede: moved here from Colour & style
                            title = stringResource(R.string.bar_motion),
                            desc = stringResource(BriefStyle.barMotion.title),
                            onClick = { barMotionDialog = true },
                        ) {}
                        SettingItem( // Lede (owner, 6 Dec): the glow around the bar's pill, with Glide or Spring
                            title = "Glow around the bar's pill",
                            desc = "A soft halo in your colour, brighter while you drag it",
                            onClick = { BriefStyle.setPillGlow(context, !BriefStyle.pillGlow) },
                        ) { RYSwitch(activated = BriefStyle.pillGlow) { BriefStyle.setPillGlow(context, !BriefStyle.pillGlow) } }
                    }
                    Spacer(Modifier.height(24.dp))
                }
                item { // Lede: the logo in the Feeds top bar
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = stringResource(R.string.look_section))
                    SettingGroup {
                        SettingItem(
                            title = stringResource(R.string.show_logo),
                            desc = stringResource(R.string.show_logo_desc),
                            onClick = { BriefStyle.setShowLogo(context, !BriefStyle.showLogo) },
                        ) { RYSwitch(activated = BriefStyle.showLogo) { BriefStyle.setShowLogo(context, !BriefStyle.showLogo) } }
                        me.ash.reader.brief.ui.SettingsHeaderPrefs.init(context)
                        SettingItem( // Lede: banner, plain title or compact
                            title = "Settings header",
                            desc = me.ash.reader.brief.ui.SettingsHeaderPrefs.style.label,
                            onClick = { headerDialog = true },
                        ) {}
                    }
                    Spacer(Modifier.height(24.dp))
                }
                if (!BriefStyle.paper) item { // Lede: day and night looks (owner, 5 Dec)
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Day and night")
                    DayNightLooks()
                    Spacer(Modifier.height(24.dp))
                }
                if (!BriefStyle.paper) item { // Lede: moved here from Colour & style (owner, 5 Dec)
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Colours")
                    SchemeStyleItem()
                    Spacer(Modifier.height(8.dp))
                    ContrastSlider()
                    Spacer(Modifier.height(24.dp))
                }
                item { // Lede: list defaults (the View menu covers each list) and the Feeds page layout
                    me.ash.reader.brief.feeds.FeedsLayoutPrefs.init(context)
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Lists")
                    SettingGroup {
                        SettingItem(
                            title = "List defaults",
                            desc = "Layout, sticky date header, grey out read articles, pull from bottom, always expand",
                            onClick = { go(me.ash.reader.ui.page.nav3.key.Route.FlowPageStyle) },
                        ) {}
                        me.ash.reader.brief.feeds.add.AddFeedsPrefs.init(context)
                        SettingItem( // Lede (Batch D)
                            title = "Add feeds: order of More topics",
                            desc = me.ash.reader.brief.feeds.add.AddFeedsPrefs.order.label + " · " + me.ash.reader.brief.feeds.add.AddFeedsPrefs.order.desc,
                            onClick = { topicOrderDialog = true },
                        ) {}
                        SettingItem( // Lede (owner, 6 Dec): suggested sites under More topics
                            title = "Add feeds: show suggested sites",
                            desc = "A few sites under More topics on the start page",
                            onClick = { me.ash.reader.brief.feeds.add.AddFeedsPrefs.setSuggested(context, !me.ash.reader.brief.feeds.add.AddFeedsPrefs.suggested) },
                        ) { RYSwitch(activated = me.ash.reader.brief.feeds.add.AddFeedsPrefs.suggested) { me.ash.reader.brief.feeds.add.AddFeedsPrefs.setSuggested(context, !me.ash.reader.brief.feeds.add.AddFeedsPrefs.suggested) } }
                        SettingItem( // Lede (owner, 6 Dec): Discover → Trending
                            title = "Trending: where it looks",
                            desc = me.ash.reader.brief.feeds.add.AddFeedsPrefs.trending.label + " · " + me.ash.reader.brief.feeds.add.AddFeedsPrefs.trending.desc,
                            onClick = { trendingDialog = true },
                        ) {}
                        me.ash.reader.brief.feeds.MediaFolders.init(context)
                        SettingItem( // Lede (owner, 6 Dec): Watch & listen above or below the folders
                            title = "Watch & listen",
                            desc = "YouTube and Podcasts at the " + (if (me.ash.reader.brief.feeds.MediaFolders.place == me.ash.reader.brief.feeds.WatchListenPlace.Top) "top" else "bottom") + " of the folders. Tap to switch",
                            onClick = {
                                me.ash.reader.brief.feeds.MediaFolders.setPlace(context,
                                    if (me.ash.reader.brief.feeds.MediaFolders.place == me.ash.reader.brief.feeds.WatchListenPlace.Top) me.ash.reader.brief.feeds.WatchListenPlace.Bottom else me.ash.reader.brief.feeds.WatchListenPlace.Top)
                            },
                        ) {}
                        SettingItem(
                            title = "Feeds page layout",
                            desc = me.ash.reader.brief.feeds.FeedsLayoutPrefs.layout.label + " · " + me.ash.reader.brief.feeds.FeedsLayoutPrefs.layout.desc,
                            onClick = { feedsLayoutDialog = true },
                        ) {}
                        me.ash.reader.brief.feeds.SavedPrefs.init(context)
                        val saved = me.ash.reader.brief.feeds.SavedPrefs.style
                        SettingItem( // Lede: the Saved folder's look
                            title = "Saved folder look",
                            desc = saved.label + " · " + saved.desc,
                            onClick = {
                                val all = me.ash.reader.brief.feeds.SavedStyle.entries
                                me.ash.reader.brief.feeds.SavedPrefs.setStyle(context, all[(saved.ordinal + 1) % all.size])
                            },
                        ) {}
                    }
                    Spacer(Modifier.height(24.dp))
                }
                item { // Lede: moved here from Colour & style, Gestures and AI, to keep those pages short
                    val g = me.ash.reader.brief.ui.LedeGestures
                    g.init(context)
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Glass")
                    SettingGroup {
                        SettingItem(
                            title = "Glass looks and fine-tuning",
                            desc = "Presets, blur, tint, refraction, where the glass shows",
                            onClick = { go(me.ash.reader.ui.page.nav3.key.Route.Glass) },
                        ) {}
                    }
                    Spacer(Modifier.height(24.dp))
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Reading")
                    SettingGroup {
                        SettingItem(
                            title = "Reopen the last article",
                            desc = "If you left the app while reading, open that article again on the next start",
                            onClick = { g.setRestoreLast(context, !g.restoreLast) },
                        ) { RYSwitch(activated = g.restoreLast) { g.setRestoreLast(context, !g.restoreLast) } }
                        SettingItem(
                            title = "Up next card",
                            desc = "The next article's card at the end of each article",
                            onClick = { g.setShowUpNext(context, !g.showUpNext) },
                        ) { RYSwitch(activated = g.showUpNext) { g.setShowUpNext(context, !g.showUpNext) } }
                    }
                    Spacer(Modifier.height(24.dp))
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "AI")
                    SettingGroup {
                        SettingItem(
                            title = "Where the AI summary shows",
                            desc = me.ash.reader.brief.ai.SummaryBox.mode.label + " · " + me.ash.reader.brief.ai.SummaryBox.mode.desc,
                            onClick = { boxDialog = true },
                        ) {}
                        SettingItem( // Lede: off, the box is always Short and Normal with no pill
                            title = "Summary length and style in the box",
                            desc = "A \"Short · Normal ▾\" pill in the summary box to change both",
                            onClick = { me.ash.reader.brief.ai.SummaryBox.setShowPill(context, !me.ash.reader.brief.ai.SummaryBox.showPill) },
                        ) { RYSwitch(activated = me.ash.reader.brief.ai.SummaryBox.showPill) { me.ash.reader.brief.ai.SummaryBox.setShowPill(context, !me.ash.reader.brief.ai.SummaryBox.showPill) } }
                        SettingItem(
                            title = stringResource(R.string.ai_settings_instructions),
                            desc = "How article summaries, group gists and Triage cards are written",
                            onClick = { go(me.ash.reader.ui.page.nav3.key.Route.BriefingPrompts) },
                        ) {}
                    }
                    Spacer(Modifier.height(24.dp))
                }
                item { // Lede: pages you can hide from Feeds entirely
                    val g = me.ash.reader.brief.ui.LedeGestures
                    g.init(context)
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Pages")
                    SettingGroup {
                        SettingItem(
                            title = "Hide Discover",
                            desc = "No swipe and no icon on Feeds",
                            onClick = { g.setHideForYou(context, !g.hideForYou) },
                        ) { RYSwitch(activated = g.hideForYou) { g.setHideForYou(context, !g.hideForYou) } }
                        SettingItem(
                            title = "Hide Front page",
                            desc = "No swipe, no button and no icon on Feeds",
                            onClick = { g.setHideBriefing(context, !g.hideBriefing) },
                        ) { RYSwitch(activated = g.hideBriefing) { g.setHideBriefing(context, !g.hideBriefing) } }
                    }
                    Spacer(Modifier.height(24.dp))
                }
                item { MediaAndLinksSettings() } // Lede: moved here from Gestures
                // Lede: Advanced settings are always in Settings now, so there is nothing to hide.
                item {
                    Spacer(Modifier.height(24.dp))
                    Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                }
            }
        },
    )

    run { // Lede (owner, 6 Dec): one dialog for the opening's four choices
        val op = me.ash.reader.brief.splash.OpeningPrefs
        val (title, options) = when (openingPick) {
            "style" -> "Opening style" to me.ash.reader.brief.splash.OpeningStyle.entries.map { RadioDialogOption(text = it.label, selected = it == op.style) { op.setStyle(context, it) } }
            "ring" -> "Final ring" to me.ash.reader.brief.splash.OpeningRing.entries.map { RadioDialogOption(text = it.label, selected = it == op.ring) { op.setRing(context, it) } }
            "reveal" -> "Reveal" to me.ash.reader.brief.splash.OpeningReveal.entries.map { RadioDialogOption(text = it.label, selected = it == op.reveal) { op.setReveal(context, it) } }
            "background" -> "Background" to me.ash.reader.brief.splash.OpeningBackground.entries.map { RadioDialogOption(text = it.label, selected = it == op.background) { op.setBackground(context, it) } }
            else -> "" to emptyList()
        }
        RadioDialog(visible = openingPick != null, title = title, options = options) { openingPick = null }
    }

    RadioDialog(
        visible = topicOrderDialog,
        title = "Order of More topics",
        options = me.ash.reader.brief.feeds.add.TopicOrder.entries.map {
            RadioDialogOption(text = it.label + " · " + it.desc, selected = it == me.ash.reader.brief.feeds.add.AddFeedsPrefs.order) {
                me.ash.reader.brief.feeds.add.AddFeedsPrefs.setOrder(context, it)
            }
        },
    ) { topicOrderDialog = false }

    RadioDialog( // Lede (owner, 6 Dec)
        visible = trendingDialog,
        title = "Trending: where it looks",
        options = me.ash.reader.brief.feeds.add.TrendingSource.entries.map {
            RadioDialogOption(text = it.label + " · " + it.desc, selected = it == me.ash.reader.brief.feeds.add.AddFeedsPrefs.trending) {
                me.ash.reader.brief.feeds.add.AddFeedsPrefs.setTrending(context, it)
            }
        },
    ) { trendingDialog = false }

    RadioDialog(
        visible = feedsLayoutDialog,
        title = "Feeds page layout",
        options = me.ash.reader.brief.feeds.FeedsLayout.entries.map {
            RadioDialogOption(text = it.label + " · " + it.desc, selected = it == me.ash.reader.brief.feeds.FeedsLayoutPrefs.layout) {
                me.ash.reader.brief.feeds.FeedsLayoutPrefs.set(context, it)
            }
        },
    ) { feedsLayoutDialog = false }

    RadioDialog(
        visible = headerDialog,
        title = "Settings header",
        options = me.ash.reader.brief.ui.SettingsHeaderStyle.entries.map {
            RadioDialogOption(text = it.label, selected = it == me.ash.reader.brief.ui.SettingsHeaderPrefs.style) {
                me.ash.reader.brief.ui.SettingsHeaderPrefs.set(context, it)
            }
        },
    ) { headerDialog = false }

    RadioDialog(
        visible = openingDialog,
        title = stringResource(R.string.opening_animation),
        options = OpeningMode.entries.map {
            RadioDialogOption(
                text = stringResource(it.title),
                selected = it == BriefStyle.opening,
            ) { BriefStyle.setOpening(context, it) }
        },
    ) { openingDialog = false }

    RadioDialog(
        visible = boxDialog,
        title = "Where the AI summary shows",
        options = me.ash.reader.brief.ai.SummaryBoxMode.entries.map { m ->
            RadioDialogOption(text = m.label, selected = me.ash.reader.brief.ai.SummaryBox.mode == m) { me.ash.reader.brief.ai.SummaryBox.setMode(context, m) }
        },
    ) { boxDialog = false }

    RadioDialog(
        visible = motionDialog,
        title = stringResource(R.string.motion_level),
        options = MotionLevel.entries.map {
            RadioDialogOption(
                text = stringResource(it.title) + " · " + stringResource(it.desc),
                selected = it == LedeMotion.level,
            ) { LedeMotion.set(context, it) }
        },
    ) { motionDialog = false }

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
