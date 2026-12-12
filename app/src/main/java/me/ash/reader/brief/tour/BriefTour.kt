@file:Suppress("DEPRECATION") // Read You's DataStoreKey is deprecated; every preference here must still use it

package me.ash.reader.brief.tour

import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.RssFeed
import androidx.compose.material.icons.outlined.Palette


import me.ash.reader.brief.ui.groupShape
import me.ash.reader.brief.ui.Group
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.LaunchedEffect
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.LedeMotion
import me.ash.reader.brief.motion.holdHint
import androidx.compose.ui.layout.layout
import androidx.compose.foundation.combinedClickable
import androidx.compose.material.icons.outlined.Interests
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.toPath
import me.ash.reader.brief.ui.rememberPressFeel
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight // Lede (adaptive UI)
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.SettingsBackupRestore
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Newspaper
import me.ash.reader.brief.ui.Button // Brief You
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import me.ash.reader.brief.ui.FilledTonalButton // Brief You
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import me.ash.reader.brief.ui.TextButton // Brief You
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ireward.htmlcompose.HtmlText
import kotlinx.coroutines.launch
import me.ash.reader.R
import me.ash.reader.brief.ai.PhoneCheck
import me.ash.reader.brief.ui.GoogleSansWideFontFamily
import me.ash.reader.ui.component.base.RYDialog
import me.ash.reader.ui.ext.DataStoreKey
import me.ash.reader.ui.ext.dataStore
import me.ash.reader.ui.ext.fromJSONStringToDataStore
import me.ash.reader.ui.ext.put
import me.ash.reader.brief.looks.LookTourScreen
import me.ash.reader.brief.looks.TourKind
import me.ash.reader.brief.looks.TourUi
import me.ash.reader.brief.looks.introEnd

// The tour's pages.
private const val RESTORE = 0
private const val TRIAGE = 1
private const val AI = 2
private const val CALM = 3
private const val HOLD = 4
private const val TOPICS = 5 // Lede: Personalize your feed
private const val WELCOME = 6 // Lede (owner, 6 Dec): a welcome first, before any choices

/**
 * The first run: restoring a settings backup (for someone coming from another phone), then four
 * pages on what's different about Brief You (Triage, the on-device AI, calmer feeds, and the
 * buttons that do more when held), in place of Read You's welcome page.
 * Its agreement (terms and privacy) is kept on the last page: Skip goes there, and "Agree and
 * start" is the only way on. "Set up AI" opens the AI page once you've agreed.
 */
@Composable
fun BriefFirstRun(onNavigateToFeeds: () -> Unit, onNavigateToAi: () -> Unit, playIntro: Boolean = false) {
    val context = LocalContext.current
    // Lede (owner, 9 Dec): "What Lede can do" is part of the first run: tour → the feature cards → Feeds, so
    // Feeds never shows underneath first. Done (last card) or Skip goes to Feeds.
    var features by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var aiAfter by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    androidx.compose.animation.Crossfade(targetState = features, animationSpec = tween((260 * LedeMotion.factor).toInt().coerceAtLeast(1)), label = "first run") { showFeatures ->
        if (!showFeatures) BriefTour(firstRun = true, playIntro = playIntro) { setUpAi -> // Lede (owner, 12 Dec): after Pick your look, the look's opening glides into the tour
            // Saved outside this screen: the tour leaves the screen stack next, which would cancel
            // its own coroutines.
            val appContext = context.applicationContext
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                appContext.dataStore.put(DataStoreKey.isFirstLaunch, false)
            }
            aiAfter = setUpAi
            features = true
        } else me.ash.reader.brief.tour.LedeTourCards(me.ash.reader.brief.tour.LedeTour.whatLedeCanDo, "What Lede can do", onShowMe = { t ->
            me.ash.reader.brief.tour.LedeTour.showMe = t
            onNavigateToFeeds()
        }) {
            onNavigateToFeeds()
            if (aiAfter) onNavigateToAi()
        }
    }
}

/** The tour again, from Settings: the same pages (Restore included), without the agreement. */
@Composable
fun BriefTourDialog(onDismiss: () -> Unit, onSetUpAi: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        BriefTour(firstRun = false) { setUpAi ->
            onDismiss()
            if (setUpAi) onSetUpAi()
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BriefTour(firstRun: Boolean, playIntro: Boolean = false, onDone: (setUpAi: Boolean) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    // The two pages with Later (bringing a backup over, setting up AI) come first, together.
    // Lede (owner, 6 Dec): welcome first, then the three pages with Later (topics, a backup, AI), then
    // what's different; the last page keeps the agreement.
    val pages = remember { listOf(WELCOME, TOPICS, CALM, HOLD) } // Lede (owner, 9 Dec): four pages; Restore is a button on the first
    val pager = rememberPagerState { pages.size }
    val aiPage = pages.indexOf(AI)
    var setUpAi by rememberSaveable { mutableStateOf(false) }
    var restored by rememberSaveable { mutableStateOf<Boolean?>(null) } // null: not tried; false: the file couldn't be read
    var restoredWhat by rememberSaveable { mutableStateOf<String?>(null) } // "Restored: subscriptions, …"
    var restoring by remember { mutableStateOf(false) } // a big backup takes a few seconds
    // Restore: the backup file made with Back up everything on the other phone (an account's
    // page): feeds, starred articles, filters and settings, as Restore from backup does there.
    // A settings file from Troubleshooting's Export as JSON still works too.
    val restoreLauncher =
        androidx.activity.compose.rememberLauncherForActivityResult(
            androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            val appContext = context.applicationContext
            restoring = true
            scope.launch {
                val outcome =
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        runCatching {
                                val bytes =
                                    appContext.contentResolver.openInputStream(uri)!!.use {
                                        me.ash.reader.brief.backup.BackupService.readBackupFile(it)
                                    }
                                if (bytes.size > 1 && bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte()) {
                                    // A zip: the full backup.
                                    val result =
                                        dagger.hilt.android.EntryPointAccessors.fromApplication(appContext, TourEntryPoint::class.java)
                                            .backupService()
                                            .restore(bytes)
                                    check(result.restored.isNotEmpty()) { "nothing restored" }
                                    me.ash.reader.brief.backup.restoreMessage(appContext, result)
                                } else {
                                    importSettings(appContext, String(bytes))
                                    null
                                }
                            }
                    }
                restoring = false
                restoredWhat = outcome.getOrNull()
                val ok = outcome.isSuccess
                restored = ok
                if (ok) {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    pager.animateScrollToPage(pages.indexOf(WELCOME) + 1)
                } else {
                    haptic.performHapticFeedback(HapticFeedbackType.Reject)
                }
            }
        }
    // Lede: Personalize your feed: the topics picked, and feeds unticked among their suggestions.
    var topicsChosen by remember { mutableStateOf(setOf<String>()) } // Lede (8 Dec): interest keys (see Interests.kt)
    var feedsUnticked by remember { mutableStateOf(setOf<String>()) }
    var topicsApplied by rememberSaveable { mutableStateOf(false) }
    val subscribe: me.ash.reader.ui.page.home.feeds.subscribe.SubscribeViewModel = androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel()
    var termsVisible by remember { mutableStateOf(false) }
    val phone = remember { PhoneCheck.of(context) }
    val scheme = MaterialTheme.colorScheme
    val last = pager.currentPage == pages.lastIndex
    val kind = pages[pager.currentPage.coerceIn(0, pages.lastIndex)]
    fun go(page: Int) {
        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
        // Lede (owner, 12 Dec): pages glide (ease in and out), with no spring overshoot.
        scope.launch { pager.animateScrollToPage(page, animationSpec = tween(800, easing = androidx.compose.animation.core.EaseInOutCubic)) }
    }

    // Lede (owner, 12 Dec): the tour is drawn in a startup look (Front page, Night edition or Signal line), chosen in
    // Pick your look or in Advanced settings. Brief You's morphing shapes, page dots and squeezing buttons are gone;
    // every page keeps its behaviour.
    me.ash.reader.brief.looks.LookPrefs.init(context)
    val look = me.ash.reader.brief.looks.LookPrefs.tourLook
    // Right after Pick your look, the look's opening plays here and glides into the welcome page.
    val intro = remember { androidx.compose.animation.core.Animatable(if (playIntro) 0f else look.introEnd) }
    LaunchedEffect(Unit) {
        if (playIntro) {
            androidx.compose.runtime.withFrameNanos { }
            androidx.compose.runtime.withFrameNanos { }
            intro.animateTo(look.introEnd, tween(look.introEnd.toInt(), easing = LinearEasing))
        }
    }
    val kinds = pages.map {
        when (it) {
            WELCOME -> TourKind.Welcome
            TOPICS -> TourKind.Topics
            CALM -> TourKind.Calm
            else -> TourKind.Hold
        }
    }
    val ui = TourUi(
        firstRun = firstRun,
        restoring = restoring,
        restored = restored,
        restoredWhat = restoredWhat,
        chosen = topicsChosen,
        applied = topicsApplied,
        // Restore: the backup file made with Back up everything on the other phone, or a settings JSON.
        onRestore = {
            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
            restoreLauncher.launch(arrayOf("*/*"))
        },
        onSkip = { if (!last) go(pages.lastIndex) },
        onNext = {
            when {
                last -> {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    onDone(false)
                }
                kind == TOPICS && topicsChosen.isNotEmpty() && !topicsApplied -> { // Lede: follow the ticked feeds
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    val picked = Interests.all(context).filter { it.key in topicsChosen }
                    Interests.apply(context, picked, feedsUnticked) { folder, url, done ->
                        subscribe.quickFollow(url, null, folderName = folder) { problem, _ -> done(problem) }
                    }
                    topicsApplied = true
                    go(pager.currentPage + 1)
                }
                else -> go(pager.currentPage + 1)
            }
        },
        onToggle = { k -> topicsChosen = if (k in topicsChosen) topicsChosen - k else topicsChosen + k },
        onTerms = {
            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
            termsVisible = true
        },
        // Lede (8 Dec 22:02): the count and Review stay put above the buttons.
        summary = {
            InterestSummary(
                chosen = topicsChosen,
                flipped = feedsUnticked,
                onFlip = { m -> feedsUnticked = if (m in feedsUnticked) feedsUnticked - m else feedsUnticked + m },
            )
        },
        calm = {
            TourLookPickers()
            Spacer(Modifier.height(12.dp))
            Box(Modifier.padding(horizontal = 10.dp)) { TourSampleList() }
        },
        hold = {
            TourHoldRow("Hold a story: save, share, mark read, open in browser", live = true)
            TourHoldRow("Hold the AI button: pick a summary style")
            TourHoldRow("Hold a word with a dotted outline in Settings: more options unfold in place")
        },
    )
    LookTourScreen(look, pager, kinds, { intro.value }, ui)

    RYDialog(
        visible = termsVisible,
        onDismissRequest = { termsVisible = false },
        title = { Text(text = stringResource(R.string.terms_of_service)) },
        text = {
            SelectionContainer {
                HtmlText(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    text = stringResource(R.string.brief_tos_content),
                    style = MaterialTheme.typography.bodySmall.copy(color = scheme.onSurfaceVariant),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { termsVisible = false }) { Text(text = stringResource(R.string.tour_close)) }
        },
    )
}

/** A settings backup read into the app's settings; throws if the file isn't one. */
private suspend fun importSettings(context: android.content.Context, json: String) {
    require(json.trimStart().startsWith("{")) { "not a settings backup" }
    json.fromJSONStringToDataStore(context)
}

/** The backup service, for the tour's Restore (it isn't a screen with a view model). */
@dagger.hilt.EntryPoint
@dagger.hilt.InstallIn(dagger.hilt.components.SingletonComponent::class)
interface TourEntryPoint {
    fun backupService(): me.ash.reader.brief.backup.BackupService
}

/**
 * Lede (owner, 9 Dec): "Make it yours": the real design style and colour pickers. A tap changes the
 * app's theme at once, so the sample list under them changes too.
 */
@Composable
private fun TourLookPickers() {
    val context = LocalContext.current
    BriefStyle.init(context)
    Row(Modifier.padding(horizontal = 14.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        val paper = BriefStyle.paper
        me.ash.reader.brief.ui.LedeFilterChip(selected = !paper && BriefStyle.design == me.ash.reader.brief.ui.style.DesignStyle.Classic, onClick = {
            BriefStyle.setPaper(context, false); BriefStyle.setDesign(context, me.ash.reader.brief.ui.style.DesignStyle.Classic)
        }, label = { Text("Classic") })
        me.ash.reader.brief.ui.LedeFilterChip(selected = !paper && BriefStyle.design == me.ash.reader.brief.ui.style.DesignStyle.Expressive, onClick = {
            BriefStyle.setPaper(context, false); BriefStyle.setDesign(context, me.ash.reader.brief.ui.style.DesignStyle.Expressive)
        }, label = { Text("Expressive") })
        me.ash.reader.brief.ui.LedeFilterChip(selected = paper, onClick = {
            if (BriefStyle.design != me.ash.reader.brief.ui.style.DesignStyle.Classic) BriefStyle.setDesign(context, me.ash.reader.brief.ui.style.DesignStyle.Classic)
            BriefStyle.setPaper(context, true)
        }, label = { Text("E-ink") })
    }
    if (!BriefStyle.paper) {
        // The Colour row from Color & style, inside the tour's card (Lede, 9 Dec: one card per page).
        Column(
            Modifier.layout { m, c ->
                val side = 16.dp.roundToPx() - 14.dp.roundToPx() // the card's own 16 dp inset lines up with the tour card's 14 dp
                val w = c.maxWidth + side * 2
                val placeable = m.measure(c.copy(minWidth = w, maxWidth = w))
                layout(c.maxWidth, placeable.height) { placeable.place(-side, 0) }
            }
        ) {
            me.ash.reader.brief.ui.style.ColourCard(wallpaper = emptyList())
        }
    }
}

/** Three sample stories drawn in the current theme and design: a feed colour line, two lines of text, a picture. */
@Composable
private fun TourSampleList() {
    val scheme = MaterialTheme.colorScheme
    val classic = BriefStyle.paper || BriefStyle.design == me.ash.reader.brief.ui.style.DesignStyle.Classic
    val lines = listOf(scheme.primary, scheme.tertiary, scheme.secondary)
    Column(
        Modifier.fillMaxWidth().clip(TourCardShape).background(scheme.surfaceContainerHigh).padding(vertical = 6.dp),
    ) {
        lines.forEachIndexed { i, line ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(4.dp).height(40.dp).clip(CircleShape).background(line))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Box(Modifier.fillMaxWidth(if (i == 1) 0.7f else 0.9f).height(10.dp).clip(CircleShape).background(scheme.onSurface.copy(alpha = 0.75f)))
                    Box(Modifier.fillMaxWidth(if (i == 2) 0.45f else 0.6f).height(8.dp).clip(CircleShape).background(scheme.onSurfaceVariant.copy(alpha = 0.45f)))
                }
                Spacer(Modifier.width(12.dp))
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(if (classic) 4.dp else 12.dp)).background(scheme.primaryContainer))
            }
        }
    }
}

/** Lede (wide screens): how many topic tiles sit in a row: 2 on phones, 3 on an open foldable, 4 on a tablet. */
internal val LocalTourColumns = androidx.compose.runtime.compositionLocalOf { 2 }

/** The tour's one card surface (also the topic tiles' and the sample list's). */
internal val TourCardShape @Composable get() = RoundedCornerShape(if (BriefStyle.paper) 6.dp else if (BriefStyle.design == me.ash.reader.brief.ui.style.DesignStyle.Classic) 12.dp else 22.dp)

/**
 * One row of "Hold for more", with a dotted hold ring on its icon. The [live] one really holds: the
 * ring fills, the phone buzzes and a small sample menu opens. A tap does nothing (holds are never taps).
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun TourHoldRow(text: String, live: Boolean = false) {
    val scheme = MaterialTheme.colorScheme
    val source = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    var menu by remember { mutableStateOf(false) }
    Box {
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .then(
                        if (live) Modifier.combinedClickable(
                            interactionSource = source,
                            indication = androidx.compose.foundation.LocalIndication.current,
                            hapticFeedbackEnabled = false,
                            onLongClick = { me.ash.reader.brief.ui.LedeHaptics.reveal(); menu = true },
                            onClick = {},
                        ) else Modifier
                    )
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(if (BriefStyle.paper) scheme.surfaceContainerHighest else scheme.secondaryContainer).holdHint(true, source), contentAlignment = Alignment.Center) {
                androidx.compose.material3.Icon(Icons.Outlined.TouchApp, null, tint = if (BriefStyle.paper) scheme.onSurface else scheme.onSecondaryContainer, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column {
                Text(text, style = MaterialTheme.typography.bodyLarge, color = scheme.onSurface)
                if (live) Text("Try it: hold this row", style = MaterialTheme.typography.bodySmall, color = scheme.primary)
            }
        }
        androidx.compose.material3.DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            listOf("Save", "Share", "Mark as read", "Open in browser").forEach { item ->
                androidx.compose.material3.DropdownMenuItem(text = { Text(item) }, onClick = { menu = false })
            }
        }
    }
}
