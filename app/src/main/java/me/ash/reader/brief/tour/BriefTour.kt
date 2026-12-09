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
fun BriefFirstRun(onNavigateToFeeds: () -> Unit, onNavigateToAi: () -> Unit) {
    val context = LocalContext.current
    // Lede (owner, 9 Dec): "What Lede can do" is part of the first run: tour → the feature cards → Feeds, so
    // Feeds never shows underneath first. Done (last card) or Skip goes to Feeds.
    var features by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var aiAfter by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    androidx.compose.animation.Crossfade(targetState = features, animationSpec = tween((260 * LedeMotion.factor).toInt().coerceAtLeast(1)), label = "first run") { showFeatures ->
        if (!showFeatures) BriefTour(firstRun = true) { setUpAi ->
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

/** A page's art: its Expressive shape, colours and icon (the shape morphs into the next one). */
private class TourArt(val polygon: RoundedPolygon, val container: Color, val content: Color, val icon: ImageVector)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BriefTour(firstRun: Boolean, onDone: (setUpAi: Boolean) -> Unit) {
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
    val arts =
        pages.map { page ->
            when (page) {
                TOPICS -> TourArt(MaterialShapes.Cookie9Sided, scheme.primary, scheme.onPrimary, Icons.Outlined.Interests) // Lede (owner, 9 Dec): p2 gets a shape too
                WELCOME -> TourArt(MaterialShapes.VerySunny, scheme.primary, scheme.onPrimary, Icons.Outlined.Newspaper) // Lede (owner, 9 Dec): blue, soft blue, orange in order
                RESTORE -> TourArt(MaterialShapes.Sunny, scheme.secondaryContainer, scheme.onSecondaryContainer, Icons.Outlined.SettingsBackupRestore)
                TRIAGE -> TourArt(MaterialShapes.Cookie4Sided, scheme.primary, scheme.onPrimary, Icons.Outlined.RssFeed) // Lede: your feeds
                AI -> TourArt(MaterialShapes.Cookie9Sided, scheme.tertiaryContainer, scheme.onTertiaryContainer, Icons.Outlined.AutoAwesome)
                CALM -> TourArt(MaterialShapes.Clover4Leaf, scheme.primary, scheme.onPrimary, Icons.Outlined.Palette) // Lede: make it yours
                else -> TourArt(MaterialShapes.SoftBurst, if (me.ash.reader.brief.ui.style.BriefStyle.paper) scheme.onSurface else me.ash.reader.brief.brand.LedeOrange, if (me.ash.reader.brief.ui.style.BriefStyle.paper) scheme.surface else Color.White, Icons.Outlined.TouchApp)
            }
        }
    fun go(page: Int) {
        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
        scope.launch { pager.animateScrollToPage(page) }
    }

    // Lede (owner, 9 Dec, wide screens): the title and line of each page, shown in the side panel on wide windows.
    fun headOf(k: Int): Pair<String, String> = when (k) {
        WELCOME -> "Welcome to Lede" to "Your feeds, and the AI that sums them up, stay on this phone."
        TOPICS -> "What do you read about?" to (if (topicsChosen.isEmpty()) "Pick a few. You can change this later." else "${topicsChosen.size} picked. You can change this later.")
        CALM -> "Make it yours" to "Pick a style and a colour. Change them any time in Settings."
        else -> "Hold for more" to "Many things in Lede do more when you hold them."
    }
    Surface(color = scheme.surface, modifier = Modifier.fillMaxSize()) {
        // Lede (owner, 9 Dec, wide screens): from 720 dp wide (a tablet, an open foldable) or in a short window the
        // tour is two panels: the shape, title and line on a soft-tinted left panel, the page with its dots and
        // buttons on the right. From 600 to 720 dp it is one column capped at 560 dp and centred. Phones as before.
        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize().systemBarsPadding()) {
        // A short window (a phone on its side, a short split screen) also gets the side panel (adaptive UI, phase 3).
        val wide = maxWidth >= 720.dp || me.ash.reader.brief.ui.adaptive.LocalLedeWindow.current.isShort
        val mid = !wide && maxWidth >= 600.dp
        val big = maxWidth >= 1000.dp
        val short = maxHeight < 480.dp
        val columns = when { !wide -> 2; big -> 4; else -> 3 }
        androidx.compose.runtime.CompositionLocalProvider(LocalTourSide provides wide, LocalTourColumns provides columns) {
        Row(Modifier.fillMaxSize()) {
        if (wide) {
            Column(
                Modifier.weight(0.42f).fillMaxHeight().background(if (BriefStyle.paper) scheme.surface else scheme.surfaceContainerLow)
                    .padding(horizontal = if (big) 56.dp else 32.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                MorphingArt(arts, position = { pager.currentPage + pager.currentPageOffsetFraction }, sizes = pages.map { if (short) 96.dp else if (big) 180.dp else 140.dp }, settled = pager.settledPage)
                androidx.compose.animation.AnimatedContent(
                    targetState = pages[pager.settledPage.coerceIn(0, pages.lastIndex)],
                    transitionSpec = {
                        val f = LedeMotion.factor
                        if (f <= 0f) androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None
                        else (androidx.compose.animation.fadeIn(tween((260 * f).toInt(), delayMillis = (80 * f).toInt())) + androidx.compose.animation.slideInVertically(tween((300 * f).toInt())) { it / 6 }) togetherWith androidx.compose.animation.fadeOut(tween((120 * f).toInt()))
                    },
                    label = "tour side title",
                ) { k ->
                    val (t, b) = headOf(k)
                    Column {
                        Title(t, compact = short)
                        Body(b)
                    }
                }
            }
        }
        Column(
            Modifier.weight(if (wide) 0.58f else 1f).fillMaxHeight()
                .then(if (mid) Modifier.wrapContentWidth().widthIn(max = 560.dp) else Modifier)
                .then(if (wide) Modifier.padding(top = 16.dp, start = 8.dp, end = 8.dp) else Modifier),
        ) {
            if (!wide) {
            // Lede (owner, 8 Dec 22:26): "What do you read about?" is laid out like the pages before and after it
            // (the big shape, the big title). It fits because only a few pills show; the rest open in a sheet.
            Spacer(Modifier.height(24.dp))
            // One shape for the whole tour: as you swipe it morphs into the next page's shape,
            // its colour and icon following your finger.
            MorphingArt(arts, position = { pager.currentPage + pager.currentPageOffsetFraction }, sizes = pages.map { 104.dp } /* Lede (owner, 9 Dec): one size and one solid fill on every page, so the pages match */, settled = pager.settledPage)
            }
            HorizontalPager(state = pager, modifier = Modifier.weight(1f)) { page ->
                // Lede (owner, 9 Dec): every page is one frame (TourPage): the same title, one line under it,
                // then its content filling the space down to the dots and buttons.
                val settledHere = pager.settledPage == page
                Box(
                    Modifier.fillMaxSize().graphicsLayer {
                        // The text moves with its page and fades out quickly as it leaves.
                        val offset = (pager.currentPage - page) + pager.currentPageOffsetFraction
                        alpha = 1f - (kotlin.math.abs(offset) * 1.6f).coerceIn(0f, 1f)
                    }
                ) {
                    when (pages[page]) {
                        WELCOME -> TourPage("Welcome to Lede", "Your feeds, and the AI that sums them up, stay on this phone.", settledHere) {
                            TourCard {
                                TourCardRow(Icons.Outlined.Interests, "Pick what you read about")
                                TourCardRow(Icons.Outlined.Palette, "Choose a look (change it any time)")
                                TourCardRow(Icons.Outlined.TouchApp, "Hold things for more")
                            }
                        }
                        TOPICS -> TourPage(
                            "What do you read about?",
                            if (topicsChosen.isEmpty()) "Pick a few. You can change this later." else "${topicsChosen.size} picked. You can change this later.",
                            settledHere,
                            scrolls = false,
                        ) {
                            InterestTiles(
                                chosen = topicsChosen,
                                onToggle = { k -> topicsChosen = if (k in topicsChosen) topicsChosen - k else topicsChosen + k },
                                modifier = Modifier.weight(1f),
                            )
                            if (topicsApplied) {
                                Spacer(Modifier.height(8.dp))
                                ResultLine("Following your picks; they appear on Feeds in a moment.", problem = false)
                            }
                        }
                        CALM -> TourPage("Make it yours", "Pick a style and a colour. Change them any time in Settings.", settledHere) {
                            TourCard {
                                TourLookPickers()
                            }
                            Spacer(Modifier.height(12.dp))
                            TourSampleList()
                        }
                        else -> TourPage("Hold for more", "Many things in Lede do more when you hold them.", settledHere) {
                            TourCard {
                                TourHoldRow("Hold a story: save, share, mark read, open in browser", live = true)
                                TourHoldRow("Hold the AI button: pick a summary style")
                                TourHoldRow("Hold a word with a dotted outline in Settings: more options unfold in place")
                            }
                            if (firstRun) {
                                Spacer(Modifier.height(16.dp))
                                Text(
                                    text = stringResource(R.string.brief_tos_tips),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = scheme.onSurfaceVariant,
                                )
                                TextButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                                        termsVisible = true
                                    }
                                ) {
                                    Text(stringResource(R.string.terms_of_service))
                                }
                            }
                        }
                    }
                }
            }
            // Lede (8 Dec 22:02): the count and Review stay put above the buttons while the pills scroll.
            androidx.compose.animation.AnimatedVisibility(visible = pages[pager.currentPage] == TOPICS && topicsChosen.isNotEmpty() && !topicsApplied) {
                InterestSummary(
                    chosen = topicsChosen,
                    flipped = feedsUnticked,
                    onFlip = { m -> feedsUnticked = if (m in feedsUnticked) feedsUnticked - m else feedsUnticked + m },
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 10.dp),
                )
            }
            androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxWidth(), contentAlignment = androidx.compose.ui.Alignment.Center) { // Lede (8 Dec motion batch): rubber dots that follow the finger
                me.ash.reader.brief.motion.RubberDots(
                    position = { pager.currentPage + pager.currentPageOffsetFraction },
                    count = pages.size,
                    active = MaterialTheme.colorScheme.primary,
                    idle = MaterialTheme.colorScheme.outlineVariant,
                )
            }
            // Lede (owner, 9 Dec): the buttons fade in last, once, after the first page's shape and title.
            val buttonsIn = remember { androidx.compose.animation.core.Animatable(0f) }
            LaunchedEffect(Unit) {
                val f = LedeMotion.factor
                if (f <= 0f) buttonsIn.snapTo(1f) else { kotlinx.coroutines.delay((420 * f).toLong()); buttonsIn.animateTo(1f, tween((260 * f).toInt())) }
            }
            // Two buttons in the same place on every page: Restore (first page) or Skip on the left, Next on the
            // right; on the last page Skip shrinks away and Next grows into Start reading.
            val split by
                animateFloatAsState(
                    if (last) 0f else 1f,
                    spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
                    label = "tour buttons",
                )
            BoxWithConstraints(
                modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = if (kind == WELCOME && (restoring || restored != null)) 4.dp else 20.dp).graphicsLayer { alpha = buttonsIn.value }
            ) {
                val half = (maxWidth - 12.dp) / 2
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (split > 0.01f) {
                        Box(
                            modifier =
                                Modifier.width(half * split).clipToBounds().graphicsLayer {
                                    alpha = split
                                },
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            val restoreHere = kind == WELCOME && restored != true
                            TourButton(
                                text = when {
                                    restoreHere && restoring -> stringResource(R.string.tour_restoring)
                                    restoreHere -> stringResource(R.string.tour_restore)
                                    else -> stringResource(R.string.tour_skip)
                                },
                                kind = TourButtonKind.Tonal,
                                modifier = Modifier.wrapContentWidth(Alignment.Start, unbounded = true).width(half),
                            ) {
                                when {
                                    restoreHere && restoring -> Unit
                                    restoreHere -> {
                                        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                                        restoreLauncher.launch(arrayOf("*/*")) // a zip backup, or a JSON settings file
                                    }
                                    !last -> go(pages.lastIndex)
                                }
                            }
                        }
                        Spacer(Modifier.width(12.dp * split))
                    }
                    TourButton(
                        text = when { last -> "Start reading"; kind == TOPICS && topicsChosen.isNotEmpty() && !topicsApplied -> "Next · ${topicsChosen.size} picked"; else -> stringResource(R.string.tour_next) },
                        kind = TourButtonKind.Filled,
                        modifier = Modifier.weight(1f),
                    ) {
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
                    }
                }
            }
            // Lede (owner, 9 Dec): Restore's outcome as a small line under the buttons, not a big red bar.
            if (kind == WELCOME && (restoring || restored != null)) {
                Text(
                    when {
                        restoring -> stringResource(R.string.tour_restoring)
                        restored == true -> restoredWhat ?: stringResource(R.string.tour_restore_done)
                        else -> "That file isn't a Lede backup. Try another one."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (restored == false) scheme.error else scheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 14.dp),
                )
            }
        }
        } // Row
        } // CompositionLocalProvider
        } // BoxWithConstraints
    }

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

@Composable
private fun Title(text: String, compact: Boolean = false, reveal: Boolean = true) {
    // Lede (owner, 9 Dec): the title rises 16 dp and fades in, 100 ms after its page settles
    val shown = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(reveal) {
        if (reveal && shown.value < 1f) {
            val f = me.ash.reader.brief.ui.style.LedeMotion.factor
            if (f <= 0f) shown.snapTo(1f) else { kotlinx.coroutines.delay((100 * f).toLong()); shown.animateTo(1f, tween((300 * f).toInt(), easing = androidx.compose.animation.core.FastOutSlowInEasing)) }
        }
    }
    Text(
        text = text,
        style =
            MaterialTheme.typography.displaySmall.copy(
                fontFamily = GoogleSansWideFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = if (compact) 26.sp else 32.sp,
                lineHeight = if (compact) 32.sp else 38.sp,
            ),
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(top = if (compact) 10.dp else 28.dp).graphicsLayer {
            alpha = shown.value
            translationY = (1f - shown.value) * 16.dp.toPx()
        },
    )
}

@Composable
private fun Body(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 12.dp),
    )
}

/**
 * The tour's art: one Expressive shape that turns slowly and, at [position] between two pages,
 * is part-way morphed from one page's shape to the next, with the colour blended and the icons
 * crossing over.
 */
@Composable
private fun MorphingArt(arts: List<TourArt>, position: () -> Float, sizes: List<androidx.compose.ui.unit.Dp>, settled: Int) {
    // Lede (owner, 9 Dec): no slow spin any more; in Expressive the shape breathes (1.0 to 1.03 over 4 s).
    val expressive = BriefStyle.design == me.ash.reader.brief.ui.style.DesignStyle.Expressive && !BriefStyle.paper && LedeMotion.factor > 0f
    val breathe by
        rememberInfiniteTransition(label = "tour art")
            .animateFloat(1f, if (expressive) 1.03f else 1f, infiniteRepeatable(tween(2_000, easing = androidx.compose.animation.core.FastOutSlowInEasing), androidx.compose.animation.core.RepeatMode.Reverse), label = "breathe")
    // Each page's shape draws in when the page settles: it grows from 0.6 and fades in (about 450 ms).
    val drawIn = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(settled) {
        val f = LedeMotion.factor
        if (f <= 0f) drawIn.snapTo(1f) else { drawIn.snapTo(0f); drawIn.animateTo(1f, tween((450 * f).toInt(), easing = androidx.compose.animation.core.FastOutSlowInEasing)) }
    }
    val at = position().coerceIn(0f, (arts.size - 1).toFloat())
    val from = at.toInt().coerceAtMost(arts.size - 1)
    val to = (from + 1).coerceAtMost(arts.size - 1)
    val t = at - from
    val morph = remember(from, to) { Morph(arts[from].polygon, arts[to].polygon) }
    val shape = remember(morph, t) { MorphShape(morph, t) }
    val container = androidx.compose.ui.graphics.lerp(arts[from].container, arts[to].container, t)
    val size = androidx.compose.ui.unit.lerp(sizes[from], sizes[to], t)
    Box(Modifier.fillMaxWidth().height(size + 24.dp), contentAlignment = Alignment.Center) {
        if (size > 1.dp) Box(
            Modifier.size(size)
                .graphicsLayer {
                    // A quarter turn over each swipe; the breathe and the draw-in on top.
                    rotationZ = at * 90f
                    val grow = (0.6f + 0.4f * drawIn.value) * breathe
                    scaleX = grow
                    scaleY = grow
                    alpha = drawIn.value
                }
                .clip(shape)
                .background(container),
            contentAlignment = Alignment.Center,
        ) {
            // The two pages' icons cross over, upright whatever the shape's turn.
            listOf(from to 1f - t, to to t).distinctBy { it.first }.forEach { (i, amount) ->
                Icon(
                    arts[i].icon,
                    contentDescription = null,
                    tint = arts[i].content,
                    modifier =
                        Modifier.size(size * 0.38f).graphicsLayer {
                            rotationZ = -(at * 90f)
                            alpha = if (from == to) 1f else amount
                            val grow = 0.6f + 0.4f * (if (from == to) 1f else amount)
                            scaleX = grow
                            scaleY = grow
                        },
                )
            }
        }
    }
}

/** A [Morph] at [progress], scaled to the size it's drawn at (a fresh matrix each time). */
private class MorphShape(private val morph: Morph, private val progress: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val path = morph.toPath(progress).asComposePath()
        path.transform(Matrix().apply { scale(size.width, size.height) })
        return Outline.Generic(path)
    }
}

private enum class TourButtonKind { Filled, Tonal }

/** The tour's buttons, with Triage's press: they squeeze and their corners tighten, then spring back. */
@Composable
private fun TourButton(text: String, kind: TourButtonKind, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val press = rememberPressFeel(rest = 26.dp, held = 12.dp)
    val shape = RoundedCornerShape(press.corner)
    val m = with(press) { modifier.height(52.dp).squeeze() }
    // A new label fades in over the old one (Next → Agree and start).
    val label: @Composable () -> Unit = {
        androidx.compose.animation.AnimatedContent(
            targetState = text,
            transitionSpec = {
                androidx.compose.animation.fadeIn(tween(220, delayMillis = 90)) togetherWith
                    androidx.compose.animation.fadeOut(tween(90))
            },
            label = "tour button label",
        ) {
            Text(it, style = MaterialTheme.typography.titleMedium, maxLines = 1)
        }
    }
    when (kind) {
        TourButtonKind.Filled ->
            Button(onClick = onClick, shape = shape, interactionSource = press.interaction, modifier = m) { label() }
        TourButtonKind.Tonal ->
            FilledTonalButton(onClick = onClick, shape = shape, interactionSource = press.interaction, modifier = m) { label() }
    }
}

/** What this phone can expect from the model (memory), and what Set up AI will do. */
@Composable
private fun PhoneLine(phone: PhoneCheck, setUpAi: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val text =
        when {
            setUpAi -> stringResource(R.string.tour_ai_after)
            else ->
                when (phone.fit) {
                    PhoneCheck.Fit.Good -> stringResource(R.string.ai_check_memory_good, phone.nominalGb)
                    PhoneCheck.Fit.Okay -> stringResource(R.string.ai_check_memory_okay, phone.nominalGb)
                    PhoneCheck.Fit.Poor -> stringResource(R.string.ai_check_memory_poor, phone.nominalGb)
                }
        }
    val poor = !setUpAi && phone.fit == PhoneCheck.Fit.Poor
    Row(
        modifier =
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(me.ash.reader.brief.ui.Corner.Card))
                .background(if (poor) scheme.errorContainer else scheme.surfaceContainerHigh)
                .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Outlined.Check,
            contentDescription = null,
            tint = if (poor) scheme.onErrorContainer else scheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = if (poor) scheme.onErrorContainer else scheme.onSurface)
    }
}

/** The Restore page's outcome, drawn like the AI page's line. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ResultLine(text: String, problem: Boolean, busy: Boolean = false) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier =
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(me.ash.reader.brief.ui.Corner.Card))
                .background(if (problem) scheme.errorContainer else scheme.surfaceContainerHigh)
                .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (busy) {
            // Restoring: the Expressive loading shape in place of the tick.
            me.ash.reader.brief.ui.BriefLoading(modifier = Modifier.size(24.dp))
        } else {
            Icon(
                if (problem) Icons.Outlined.ErrorOutline else Icons.Outlined.Check,
                contentDescription = null,
                tint = if (problem) scheme.onErrorContainer else scheme.primary,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = if (problem) scheme.onErrorContainer else scheme.onSurface)
    }
}

/** A settings backup read into the app's settings; throws if the file isn't one. */
private suspend fun importSettings(context: android.content.Context, json: String) {
    require(json.trimStart().startsWith("{")) { "not a settings backup" }
    json.fromJSONStringToDataStore(context)
}

/** One long press, in a connected list. */
@Composable
private fun HoldRow(text: String, first: Boolean, last: Boolean) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier =
            Modifier.fillMaxWidth()
                .padding(vertical = Group.Gap / 2)
                .clip(groupShape(if (first) 0 else if (last) 2 else 1, if (first && last) 1 else 3))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(horizontal = 16.dp, vertical = 12.dp),
    )
}

/** Lede: one point on the welcome page, an icon and a line, in a connected list. */
@Composable
private fun WelcomeRow(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, first: Boolean, last: Boolean) {
    Row(
        modifier =
            Modifier.fillMaxWidth()
                .padding(vertical = Group.Gap / 2)
                .clip(groupShape(if (first) 0 else if (last) 2 else 1, 3))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        androidx.compose.material3.Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

/** Page dots: the current one is a wider pill. */
@Composable
private fun Dots(current: Int, count: Int) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        repeat(count) { i ->
            val width by
                animateDpAsState(
                    if (i == current) 24.dp else 8.dp,
                    spring(dampingRatio = me.ash.reader.brief.ui.style.LedeMotion.bounce(0.45f), stiffness = Spring.StiffnessMediumLow),
                    label = "dot",
                )
            Box(
                Modifier.padding(horizontal = 3.dp)
                    .size(width = width, height = 8.dp)
                    .clip(CircleShape)
                    .background(
                        if (i == current) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant
                    )
            )
        }
    }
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

/** Lede (wide screens): true when the tour shows its titles in a side panel. */
private val LocalTourSide = androidx.compose.runtime.compositionLocalOf { false }

/** Lede (wide screens): how many topic tiles sit in a row: 2 on phones, 3 on an open foldable, 4 on a tablet. */
internal val LocalTourColumns = androidx.compose.runtime.compositionLocalOf { 2 }

/** Lede (owner, 9 Dec): one page of the tour. Every page has the same title, one line, then [content] down to the buttons. */
@Composable
private fun TourPage(title: String, body: String, settled: Boolean, scrolls: Boolean = true, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    val side = LocalTourSide.current
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp)) {
        // On a wide window the title and line sit in the side panel instead.
        if (!side) {
            Title(title, reveal = settled)
            Body(body)
            Spacer(Modifier.height(16.dp))
        } else Spacer(Modifier.height(8.dp))
        val scroll = rememberScrollState()
        Column(
            Modifier.weight(1f).fillMaxWidth().then(if (scrolls) Modifier.verticalScroll(scroll, enabled = scroll.maxValue > 0) else Modifier),
            content = content,
        )
    }
}

/** The tour's one card surface (also the topic tiles' and the sample list's). */
internal val TourCardShape @Composable get() = RoundedCornerShape(if (BriefStyle.paper) 6.dp else if (BriefStyle.design == me.ash.reader.brief.ui.style.DesignStyle.Classic) 12.dp else 22.dp)

@Composable
private fun TourCard(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(TourCardShape).background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(vertical = 6.dp),
        content = content,
    )
}

/** A row in a tour card: a soft-fill icon tile and one line. */
@Composable
private fun TourCardRow(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    val scheme = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(if (BriefStyle.paper) scheme.surfaceContainerHighest else scheme.secondaryContainer), contentAlignment = Alignment.Center) {
            androidx.compose.material3.Icon(icon, null, tint = if (BriefStyle.paper) scheme.onSurface else scheme.onSecondaryContainer, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(14.dp))
        Text(text, style = MaterialTheme.typography.bodyLarge, color = scheme.onSurface)
    }
}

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
