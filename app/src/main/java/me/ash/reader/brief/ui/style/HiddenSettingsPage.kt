package me.ash.reader.brief.ui.style

import androidx.compose.material.icons.outlined.Animation
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BrandingWatermark
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.EditNote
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
    var motionStyleDialog by remember { mutableStateOf(false) } // Lede (9 Dec)
    var barMotionDialog by remember { mutableStateOf(false) }
    var boxDialog by remember { mutableStateOf(false) }
    var headerDialog by remember { mutableStateOf(false) } // Lede: Settings header style
    var feedsLayoutDialog by remember { mutableStateOf(false) } // Lede: Feeds page layout
    var unevenDialog by remember { mutableStateOf(false) } // Lede (9 Dec): Uneven layouts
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
            // Lede (owner, 6 Dec evening): the page in folds, each with its icon and a summary; it fills the
            // screen and scrolls only when folds are open.
            val g = me.ash.reader.brief.ui.LedeGestures
            g.init(context)
            me.ash.reader.brief.feeds.FeedsLayoutPrefs.init(context)
            me.ash.reader.brief.feeds.add.AddFeedsPrefs.init(context)
            me.ash.reader.brief.feeds.MediaFolders.init(context)
            me.ash.reader.brief.feeds.SavedPrefs.init(context)
            me.ash.reader.brief.ui.SettingsHeaderPrefs.init(context)
            me.ash.reader.brief.splash.OpeningPrefs.init(context)
            val add = me.ash.reader.brief.feeds.add.AddFeedsPrefs
            val scopeX = androidx.compose.runtime.rememberCoroutineScope()
            val expand = me.ash.reader.infrastructure.preference.LocalFeedsGroupListExpand.current
            me.ash.reader.brief.ui.LedeSettingsPage(gap = 12.dp) { // Lede (owner, 7 Dec): a little more room
                item { DisplayText(text = stringResource(R.string.hidden_settings), desc = "") }
                item {
                    me.ash.reader.brief.ui.LedeFold(
                        icon = Icons.Outlined.Animation, title = "Motion",
                        summary = stringResource(LedeMotion.level.title) + " · opening " + me.ash.reader.brief.splash.OpeningPrefs.style.label + " · " + stringResource(BriefStyle.barMotion.title),
                        keys = listOf("Opening animation", "Sliding tabs", "Glow around the bar's pill", "Pull to sync", "Confetti when all caught up"),
                    ) {
                        SettingItem(title = stringResource(R.string.motion_level), desc = stringResource(LedeMotion.level.title), icon = Icons.Outlined.Speed, onClick = { motionDialog = true }) {}
                        SettingItem(title = "Animation style", desc = LedeMotion.style.label.substringBefore(" ·") + (if (LedeMotion.style == MotionStyle.Design) " · now " + LedeMotion.effectiveStyle.label.substringBefore(" ·") else ""), icon = Icons.Outlined.Speed, onClick = { motionStyleDialog = true }) {} // Lede (9 Dec): Expressive, Classic or E-ink motion
                        SettingItem(title = "Opening animation", desc = stringResource(BriefStyle.opening.title) + " · " + me.ash.reader.brief.splash.OpeningPrefs.style.label + ". Style, ring, reveal, background and a preview", icon = Icons.Outlined.Slideshow, onClick = { go(me.ash.reader.ui.page.nav3.key.Route.Opening) }) {}
                        SettingItem(title = stringResource(R.string.bar_motion), desc = stringResource(BriefStyle.barMotion.title), icon = Icons.Outlined.Swipe, onClick = { barMotionDialog = true }) {}
                        val bg = me.ash.reader.brief.ui.glass.BriefGlass
                        SettingItem(title = "Sliding tabs", desc = "The chosen tab's pill slides and stretches between tabs; drag it to switch", icon = Icons.Outlined.SwipeRight, onClick = { bg.setSlidingTabs(context, !bg.slidingTabs) }) {
                            RYSwitch(activated = bg.slidingTabs) { bg.setSlidingTabs(context, !bg.slidingTabs) }
                        }
                        SettingItem(title = "Glow around the bar's pill", desc = "A soft halo in your colour, brighter while you drag it", icon = Icons.Outlined.LightMode, onClick = { BriefStyle.setPillGlow(context, !BriefStyle.pillGlow) }) {
                            RYSwitch(activated = BriefStyle.pillGlow) { BriefStyle.setPillGlow(context, !BriefStyle.pillGlow) }
                        }
                        me.ash.reader.brief.motion.MotionExtrasRows() // Lede (8 Dec motion batch): similar stories, pull to sync, confetti
                    }
                }
                item {
                    me.ash.reader.brief.ui.LedeFold(
                        icon = Icons.Outlined.Palette, title = "Look",
                        summary = (if (BriefStyle.showLogo) "Logo" else "Name") + " on Feeds · settings " + me.ash.reader.brief.ui.LedeAdvanced.settingsLook.label + " · header " + me.ash.reader.brief.ui.SettingsHeaderPrefs.style.label,
                        keys = listOf(stringResource(R.string.show_logo), "Settings header"),
                    ) {
                        FeedsTitleSettings() // Lede (owner, 8 Dec): Logo or Name, and the name box back
                        SettingsLookSetting() // Lede (owner, 8 Dec): List or Tiles
                        SettingItem(title = "Settings header", desc = me.ash.reader.brief.ui.SettingsHeaderPrefs.style.label, icon = Icons.Outlined.WebAsset, onClick = { headerDialog = true }) {}
                        // Lede (owner, 9 Dec): colour scheme style and contrast moved to Color & style (hold the Colour card).
                    }
                }
                item {
                    me.ash.reader.brief.ui.LedeFold(
                        icon = Icons.Outlined.ViewAgenda, title = "Lists and Feeds page",
                        summary = me.ash.reader.brief.feeds.FeedsLayoutPrefs.layout.label + " · Saved " + me.ash.reader.brief.feeds.SavedPrefs.style.label + " · Watch & listen at the " + (if (me.ash.reader.brief.feeds.MediaFolders.place == me.ash.reader.brief.feeds.WatchListenPlace.Top) "top" else "bottom"),
                        keys = listOf("List defaults", "Uneven layouts", "Folders show each feed's own look", "Feeds page layout", "Saved folder look", "Watch & listen", stringResource(R.string.always_expand)),
                    ) {
                        SettingItem(title = "List defaults", desc = "Layout, what each story shows, pictures, text size", icon = Icons.AutoMirrored.Outlined.ViewList, onClick = { go(me.ash.reader.ui.page.nav3.key.Route.FlowPageStyle) }) {}
                        me.ash.reader.brief.list.InlineMore.init(context) // Lede (9 Dec): the inline "more"
                        SettingItem(title = "\"more\" at the end of a story's text", desc = "Tap it and the story opens out in the list with more of the article's own text, then Read full story. No AI", icon = Icons.Outlined.UnfoldMore, onClick = { me.ash.reader.brief.list.InlineMore.set(context, !me.ash.reader.brief.list.InlineMore.on) }) {
                            RYSwitch(activated = me.ash.reader.brief.list.InlineMore.on) { me.ash.reader.brief.list.InlineMore.set(context, !me.ash.reader.brief.list.InlineMore.on) }
                        }
                        val shapes = me.ash.reader.brief.list.ListShapes.also { it.init(context) } // Lede (9 Dec): the uneven layouts and mixed folders, cleaned up into two rows
                        SettingItem(title = "Uneven layouts", desc = shapes.uneven.label + " · " + shapes.uneven.desc, icon = Icons.Outlined.Dashboard, onClick = { unevenDialog = true }) {}
                        SettingItem(title = "Folders show each feed's own look", desc = "A feed with a layout of its own keeps it inside its folder, so one list mixes looks", icon = Icons.Outlined.FolderOpen, onClick = { shapes.setMixedFolder(context, !shapes.mixedFolder) }) {
                            RYSwitch(activated = shapes.mixedFolder) { shapes.setMixedFolder(context, !shapes.mixedFolder) }
                        }
                        SettingItem(title = "Feeds page layout", desc = me.ash.reader.brief.feeds.FeedsLayoutPrefs.layout.label + " · " + me.ash.reader.brief.feeds.FeedsLayoutPrefs.layout.desc, icon = Icons.Outlined.Dashboard, onClick = { feedsLayoutDialog = true }) {}
                        SettingItem(title = stringResource(R.string.always_expand), desc = "Folders on the Feeds page open when Lede starts", icon = Icons.Outlined.UnfoldMore, onClick = { (!expand).put(context, scopeX) }) {
                            RYSwitch(activated = expand.value) { (!expand).put(context, scopeX) }
                        }
                        val saved = me.ash.reader.brief.feeds.SavedPrefs.style
                        SettingItem(title = "Saved folder look", desc = saved.label + " · " + saved.desc, icon = Icons.Outlined.Bookmark, onClick = {
                            val all = me.ash.reader.brief.feeds.SavedStyle.entries
                            me.ash.reader.brief.feeds.SavedPrefs.setStyle(context, all[(saved.ordinal + 1) % all.size])
                        }) {}
                        SettingItem(
                            title = "Watch & listen",
                            desc = "YouTube and Podcasts at the " + (if (me.ash.reader.brief.feeds.MediaFolders.place == me.ash.reader.brief.feeds.WatchListenPlace.Top) "top" else "bottom") + " of the folders. Tap to switch",
                            icon = Icons.Outlined.Subscriptions,
                            onClick = {
                                me.ash.reader.brief.feeds.MediaFolders.setPlace(context,
                                    if (me.ash.reader.brief.feeds.MediaFolders.place == me.ash.reader.brief.feeds.WatchListenPlace.Top) me.ash.reader.brief.feeds.WatchListenPlace.Bottom else me.ash.reader.brief.feeds.WatchListenPlace.Top)
                            },
                        ) {}
                    }
                }
                item {
                    me.ash.reader.brief.ui.LedeFold(
                        icon = Icons.Outlined.Explore, title = "Add feeds and Discover",
                        summary = "Topics " + add.order.label + " · Trending " + add.trending.label + (if (g.hideForYou) " · Discover hidden" else "") + (if (g.hideBriefing) " · Front page hidden" else ""),
                        keys = listOf("Add feeds: order of More topics", "Add feeds: show suggested sites", "Trending: where it looks", "Hide Discover", "Hide Front page"),
                    ) {
                        run { // Lede (owner, 8 Dec): Podcast Index key
                            val pi = me.ash.reader.brief.feeds.add.PodcastIndex
                            pi.init(context)
                            var piDialog by remember { mutableStateOf(false) }
                            SettingItem(title = "Podcast Index key", desc = if (pi.configured) "Added: podcast search includes indie shows" else "Optional: adds indie shows to podcast search. Free at podcastindex.org", icon = Icons.Outlined.Podcasts, onClick = { piDialog = true }) {}
                            if (piDialog) {
                                var k by remember { mutableStateOf(pi.key) }
                                var sec by remember { mutableStateOf(pi.secret) }
                                androidx.compose.material3.AlertDialog(
                                    onDismissRequest = { piDialog = false },
                                    title = { Text("Podcast Index key") },
                                    text = {
                                        androidx.compose.foundation.layout.Column {
                                            Text("Sign up free at podcastindex.org, then paste the API key and secret here.", style = androidx.compose.material3.MaterialTheme.typography.bodyMedium)
                                            androidx.compose.material3.OutlinedTextField(value = k, onValueChange = { k = it }, label = { Text("API key") }, singleLine = true, modifier = Modifier.padding(top = 8.dp))
                                            androidx.compose.material3.OutlinedTextField(value = sec, onValueChange = { sec = it }, label = { Text("API secret") }, singleLine = true, modifier = Modifier.padding(top = 8.dp))
                                        }
                                    },
                                    confirmButton = { androidx.compose.material3.TextButton(onClick = { pi.set(context, k, sec); piDialog = false }) { Text("Save") } },
                                    dismissButton = { androidx.compose.material3.TextButton(onClick = { piDialog = false }) { Text("Cancel") } },
                                )
                            }
                        }
                        SettingItem(title = "Add feeds: order of More topics", desc = add.order.label + " · " + add.order.desc, icon = Icons.AutoMirrored.Outlined.Sort, onClick = { topicOrderDialog = true }) {}
                        SettingItem(title = "Add feeds: show suggested sites", desc = "A few sites under More topics on the start page", icon = Icons.Outlined.Recommend, onClick = { add.setSuggested(context, !add.suggested) }) {
                            RYSwitch(activated = add.suggested) { add.setSuggested(context, !add.suggested) }
                        }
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
                    }
                }
                item {
                    me.ash.reader.brief.ui.LedeFold(
                        icon = Icons.AutoMirrored.Outlined.MenuBook, title = "Reading and AI",
                        summary = (if (g.restoreLast) "Reopens the last article" else "Starts on Feeds") + " · summary " + me.ash.reader.brief.ai.SummaryBox.mode.label,
                        keys = listOf("Reopen the last article", "Up next card", "Where the AI summary shows", "Summary length and style in the box", stringResource(R.string.ai_settings_instructions)),
                    ) {
                        SettingItem(title = "Reopen the last article", desc = "If you left the app while reading, open that article again on the next start", icon = Icons.Outlined.History, onClick = { g.setRestoreLast(context, !g.restoreLast) }) {
                            RYSwitch(activated = g.restoreLast) { g.setRestoreLast(context, !g.restoreLast) }
                        }
                        SettingItem(title = "Up next card", desc = "The next article's card at the end of each article", icon = Icons.Outlined.SkipNext, onClick = { g.setShowUpNext(context, !g.showUpNext) }) {
                            RYSwitch(activated = g.showUpNext) { g.setShowUpNext(context, !g.showUpNext) }
                        }
                        SettingItem(title = "Where the AI summary shows", desc = me.ash.reader.brief.ai.SummaryBox.mode.label + " · " + me.ash.reader.brief.ai.SummaryBox.mode.desc, icon = Icons.Outlined.AutoAwesome, onClick = { boxDialog = true }) {}
                        SettingItem(title = "Summary length and style in the box", desc = "A \"Short · Normal ▾\" pill in the summary box. Holding the AI label in the box does the same", icon = Icons.Outlined.Tune, onClick = { me.ash.reader.brief.ai.SummaryBox.setShowPill(context, !me.ash.reader.brief.ai.SummaryBox.showPill) }) {
                            RYSwitch(activated = me.ash.reader.brief.ai.SummaryBox.showPill) { me.ash.reader.brief.ai.SummaryBox.setShowPill(context, !me.ash.reader.brief.ai.SummaryBox.showPill) }
                        }
                        run { // Lede (owner, 8 Dec): Pocket AI's look
                            val pa = me.ash.reader.brief.ai.PocketAiPrefs
                            pa.init(context)
                            if (!BriefStyle.paper) SettingItem(title = "Pocket AI look", desc = pa.look.label + if (pa.look == me.ash.reader.brief.ai.PocketAiLook.Glow) " · blue brain, orange star" else " · follows your colours", icon = Icons.Outlined.Psychology, onClick = {
                                pa.setLook(context, if (pa.look == me.ash.reader.brief.ai.PocketAiLook.Glow) me.ash.reader.brief.ai.PocketAiLook.LedeColours else me.ash.reader.brief.ai.PocketAiLook.Glow)
                            }) {
                                me.ash.reader.brief.ai.PocketAiIcon(size = 36.dp, progress = null, ready = true, tappable = false)
                            }
                        }
                        run { // Lede (owner, 8 Dec): Plain headlines
                            val at = me.ash.reader.brief.ai.AiTitles
                            at.init(context)
                            SettingItem(title = "Plain headlines", desc = "Pocket AI rewrites titles that look like clickbait as they show in a list. Tap the AI title mark for the original", icon = Icons.Outlined.AutoFixHigh, onClick = { at.setPlain(context, !at.plain) }) {
                                RYSwitch(activated = at.plain) { at.setPlain(context, !at.plain) }
                            }
                        }
                        SettingItem(title = stringResource(R.string.ai_settings_instructions), desc = "How article summaries, group gists and Triage cards are written", icon = Icons.Outlined.EditNote, onClick = { go(me.ash.reader.ui.page.nav3.key.Route.BriefingPrompts) }) {}
                    }
                }
                item {
                    me.ash.reader.brief.ui.LedeFold(icon = Icons.Outlined.PlayCircle, title = "Media and links", summary = "YouTube in Lede, videos as cards, podcasts, how links open") {
                        MediaAndLinksSettings()
                    }
                }
                item {
                    SettingGroup {
                        // Lede (owner, 7 Dec): one switch for the small grey lines under every setting
                        SettingItem(title = "Descriptions", desc = "The small line under each setting. Turn off for a plainer, shorter look", icon = Icons.Outlined.Subject, onClick = { me.ash.reader.brief.ui.LedeAdvanced.setDescriptions(context, !me.ash.reader.brief.ui.LedeAdvanced.descriptions) }) {
                            RYSwitch(activated = me.ash.reader.brief.ui.LedeAdvanced.descriptions) { me.ash.reader.brief.ui.LedeAdvanced.setDescriptions(context, !me.ash.reader.brief.ui.LedeAdvanced.descriptions) }
                        }
                        if (!BriefStyle.paper) SettingItem(title = "Glass looks and fine-tuning", desc = "Looks, blur, tint, refraction, where the glass shows", icon = Icons.Outlined.BlurOn, onClick = { go(me.ash.reader.ui.page.nav3.key.Route.Glass) }) {}
                        // Lede (owner, 6 Dec evening): hidden again with seven taps' worth of ease; everything set here stays.
                        SettingItem(title = "Hide Advanced settings", desc = "Takes this page out of Settings; your changes here stay. Tap the version in Help & about seven times to bring it back", icon = Icons.Outlined.VisibilityOff, onClick = {
                            me.ash.reader.brief.ui.LedeAdvanced.set(context, false)
                            onBack()
                        }) {}
                    }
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

    RadioDialog( // Lede (9 Dec)
        visible = unevenDialog,
        title = "Uneven layouts",
        options = me.ash.reader.brief.list.UnevenLayouts.entries.map {
            RadioDialogOption(text = it.label, desc = it.desc, selected = it == me.ash.reader.brief.list.ListShapes.uneven) {
                me.ash.reader.brief.list.ListShapes.setUneven(context, it)
            }
        },
    ) { unevenDialog = false }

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

    RadioDialog( // Lede (9 Dec)
        visible = motionStyleDialog,
        title = "Animation style",
        options = MotionStyle.entries.map {
            RadioDialogOption(text = it.label, selected = it == LedeMotion.style) { LedeMotion.setStyle(context, it) }
        },
    ) { motionStyleDialog = false }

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
