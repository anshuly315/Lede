@file:OptIn(
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalLayoutApi::class,
)

package me.ash.reader.brief.triage

import androidx.compose.material.icons.automirrored.outlined.ViewList // Lede (12 Dec)
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Style
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.border
import me.ash.reader.brief.ui.glassEdge
import me.ash.reader.brief.ui.glassGlow
import me.ash.reader.brief.motion.holdHint
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RssFeed
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.foundation.lazy.itemsIndexed
import me.ash.reader.brief.tour.rememberHasModel
import me.ash.reader.brief.tour.hintText
import me.ash.reader.brief.tour.HintPlacement
import me.ash.reader.brief.tour.BriefHints
import androidx.compose.material3.LoadingIndicator
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import me.ash.reader.brief.stats.ReadingStats
import me.ash.reader.brief.list.CelebrationBurst
import me.ash.reader.brief.reading.estimateReadingMinutes

import androidx.compose.material3.toShape
import androidx.compose.material3.MaterialShapes
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import me.ash.reader.brief.reading.FeedContent
import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.util.lerp
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Star
import me.ash.reader.brief.ui.Button // Brief You
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import me.ash.reader.brief.ui.TextButton // Brief You
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.togetherWith
import androidx.compose.ui.zIndex
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import me.ash.reader.brief.ui.onFingerDown
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.core.content.edit
import coil3.size.Precision
import coil3.size.Scale
import dagger.hilt.android.EntryPointAccessors
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import me.ash.reader.R
import me.ash.reader.brief.ui.LocalBackStack
import me.ash.reader.ui.page.nav3.key.Route
import me.ash.reader.domain.model.article.ArticleWithFeed
import me.ash.reader.ui.component.FeedIcon
import me.ash.reader.ui.component.base.RYAsyncImage
import me.ash.reader.ui.component.base.SIZE_1000
import me.ash.reader.ui.component.menu.AnimatedDropdownMenu
import me.ash.reader.brief.feeds.rememberFeedAccent
import me.ash.reader.brief.ui.GoogleSansWideFontFamily // Brief You
import me.ash.reader.brief.ui.TonalCircleButton
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.layout.layout
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import me.ash.reader.brief.ui.TopBarButtonGroup
import me.ash.reader.brief.ui.TopBarAction
import me.ash.reader.infrastructure.preference.LocalSharedContent
import androidx.compose.foundation.Canvas
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import me.ash.reader.brief.ui.FilledTonalButton // Brief You
import me.ash.reader.brief.ui.rowTitle
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import me.ash.reader.brief.feeds.GroupIcons
import me.ash.reader.brief.feeds.SymbolIcons
import me.ash.reader.brief.readaloud.ReadAloudRing
import me.ash.reader.brief.ui.Group
import me.ash.reader.brief.ui.InWindowModalSheet
import me.ash.reader.brief.ui.SheetActions

// Lede (owner, 24 Dec, pick 19): moved here, unchanged, from TriageScreen.kt, which had grown to 3387 lines.

/**
 * Read aloud's ring for auto-advance. Its own small composable, so the countdown (read here, every
 * frame) redraws only the ring, not the whole top bar.
 */
@Composable
internal fun AutoRing(progress: () -> Float, playing: Boolean, alpha: () -> Float) {
    ReadAloudRing(
        progress = progress(),
        playing = playing,
        modifier = Modifier.size(40.dp).graphicsLayer { this.alpha = alpha() },
    )
}

/** The auto-advance delay, from a long press on its button: the same popup as an article's long-press. */
@Composable
internal fun AutoDelayMenu(
    expanded: Boolean,
    action: TriageAction,
    seconds: Int,
    onSeconds: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    AnimatedDropdownMenu(
        modifier = Modifier.padding(horizontal = 12.dp),
        expanded = expanded,
        onDismissRequest = onDismiss,
        // Under the buttons, lined up with their right edge.
        alignToAnchorEnd = true,
    ) {
            Text(
                text =
                    stringResource(
                        when (action) {
                            TriageAction.Read -> R.string.triage_auto_delay_read
                            TriageAction.Save -> R.string.triage_auto_delay_save
                            else -> R.string.triage_auto_delay
                        }
                    ),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            HorizontalDivider()
            listOf(3, 5, 8, 10, 15, 30).forEach { option ->
                val selected = option == seconds
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(R.string.triage_auto_seconds, option),
                            color =
                                if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface,
                        )
                    },
                    onClick = {
                        onSeconds(option)
                        onDismiss()
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = if (selected) Icons.Rounded.Check else Icons.Outlined.Timer,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint =
                                if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                )
            }
    }
}

/**
 * The groups (or feeds) of this Triage run, opened from the header: done ones are ticked, the one
 * you're in is highlighted with the cards left, the rest show their unread count. Tap one to go
 * there now (the cards left here stay unread), or skip to the next.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TriagePlacesSheet(
    places: List<TriageNext>,
    currentId: String?,
    currentLeft: Int,
    visited: Set<String>,
    leftIn: Map<String, Int>,
    isFeeds: Boolean,
    title: String?,
    currentFeedId: String? = null, // Brief You: the feed being triaged, shown inside its group
    skipTarget: TriageNext?,
    onPick: (TriageNext) -> Unit,
    /** A place (or one of its feeds) is pressed: its cards can start loading before the tap ends. */
    onPressStart: (TriageNext) -> Unit = {},
    /** Marks the cards left here as read and carries on (null when none are left). */
    onMarkRead: (() -> Unit)? = null,
    /** A group's feeds with unread articles (groups only), to open a group to them. */
    feedsOf: (groupId: String, visited: Set<String>) -> List<TriageNext> = { _, _ -> emptyList() },
    /** A run of feeds: the groups are listed with their feeds, finished ones ticked. */
    inFeedRun: Boolean = false, // Brief You
    onPickFeed: (TriageNext) -> Unit = {},
    onDismiss: () -> Unit,
) {
    val sheetState = me.ash.reader.brief.ui.rememberFullSheetState()
    val sheetScope = rememberCoroutineScope()
    val iconContext = LocalContext.current
    LaunchedEffect(Unit) { GroupIcons.load(iconContext) } // groups' chosen icons
    // Buttons slide the sheet down first, like a swipe down does, instead of it vanishing.
    fun close(then: () -> Unit) {
        sheetScope.launch { sheetState.hide() }.invokeOnCompletion { then() }
    }
    // In the app's own window (Material's opens its own, and making and tearing it down stuttered).
    InWindowModalSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        // The app's sheet design: title, muted subtitle, divider, 24 dp sides, a connected list.
        val feedsByGroup = remember(places, isFeeds, visited) { if (isFeeds) emptyMap() else places.associate { it.id to feedsOf(it.id, if (inFeedRun) visited else emptySet()) } } // Brief You
        // Brief You: with many rows the sheet nearly fills the screen anyway, so it gets that height from the
        // start. (Sized by its rows, it opened about 50 dp too low and then rose as it settled.)
        val screenDp = LocalConfiguration.current.screenHeightDp
        val tall = places.size * 56 + 230 > screenDp * 0.8f
        Column(
            modifier =
                Modifier.then(if (tall) Modifier.fillMaxHeight(0.9f) else Modifier)
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 16.dp)
        ) {
            Text(
                text = stringResource(if (isFeeds) R.string.triage_places_feeds else R.string.triage_places_groups),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.triage_jump_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
            )
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(14.dp))
            // The groups as on the Feeds page (one joined list; a group's row with its icon tile,
            // count pill and arrow, its feeds under it lined up with the row), and the feeds
            // of a group open in place to start Triage on just that feed.
            var openGroups by remember {
                mutableStateOf(
                    // Brief You: the group of the feed you're in starts open.
                    if (currentFeedId == null) setOf()
                    else places.filter { g -> feedsByGroup[g.id].orEmpty().any { it.id == currentFeedId } }.map { it.id }.toSet()
                )
            }
            // Brief You: the sheet sits on the bottom, so a list that grew with a group's feeds pushed the
            // heading up (and back down once the sheet was full). The list keeps the height it has
            // collapsed; a group's feeds open inside it and it scrolls to them, so nothing else moves.
            val density = LocalDensity.current
            var collapsedPx by remember(places.size) { mutableStateOf<Int?>(null) }
            val listState = androidx.compose.foundation.lazy.rememberLazyListState()
            // Opening a group makes its feeds slide in below it. If they would end below the visible
            // part of the list, the list follows them as they grow, only as far as needed (and never
            // past the group's own row), instead of jumping the group to the top.
            LaunchedEffect(openGroups) {
                val last = openGroups.lastOrNull() ?: return@LaunchedEffect
                val at = places.indexOfFirst { it.id == last }
                if (at < 0) return@LaunchedEffect
                kotlinx.coroutines.withTimeoutOrNull(700) {
                    snapshotFlow { listState.layoutInfo }
                        .collect { info ->
                            val item = info.visibleItemsInfo.firstOrNull { it.index == at } ?: return@collect
                            val over = item.offset + item.size - info.viewportEndOffset
                            if (over > 0 && item.offset > 0) listState.dispatchRawDelta(minOf(over, item.offset).toFloat())
                        }
                }
            }
            // Brief You: what the list can't scroll up any more is not passed on to the sheet. The sheet
            // is already at its top, and its springy settle overshot upward and bounced back and forth.
            val keepSheetStill = remember {
                object : NestedScrollConnection {
                    override fun onPostScroll(
                        consumed: Offset,
                        available: Offset,
                        source: NestedScrollSource,
                    ): Offset = if (available.y < 0f) Offset(0f, available.y) else Offset.Zero

                    override suspend fun onPostFling(
                        consumed: Velocity,
                        available: Velocity,
                    ): Velocity =
                        if (available.y < 0f) Velocity(0f, available.y)
                        else Velocity.Zero
                }
            }
            LazyColumn(
                state = listState,
                modifier =
                    Modifier.nestedScroll(keepSheetStill).then(
                    if (tall) Modifier.fillMaxWidth().weight(1f)
                    else
                        Modifier.fillMaxWidth()
                            .onSizeChanged { if (openGroups.isEmpty()) collapsedPx = it.height }
                            .then(
                                collapsedPx?.let { Modifier.height(with(density) { it.toDp() }) }
                                    ?: Modifier.weight(1f, fill = false)
                            )),
                verticalArrangement = Arrangement.spacedBy(Group.Gap),
            ) {
                itemsIndexed(places, key = { _, it -> it.id }) { index, place ->
                    val here = place.id == currentId
                    // A group you moved on from with cards still unread can be opened again.
                    val leftBehind = if (here) 0 else leftIn[place.id] ?: 0
                    val doneHere = !here && (place.id in visited || (inFeedRun && place.unread == 0)) && leftBehind == 0 // Brief You
                    val feeds = feedsByGroup[place.id].orEmpty()
                    val open = place.id in openGroups && feeds.isNotEmpty()
                    Column(
                        modifier =
                            Modifier.fillMaxWidth()
                                .clip(me.ash.reader.brief.ui.groupShape(index, places.size))
                                // One shade up from the sheet, so the feeds under a group show.
                                .background(MaterialTheme.colorScheme.surfaceContainer)
                    ) {
                        Row(
                            modifier =
                                Modifier.fillMaxWidth()
                                    .background(
                                        if (here) MaterialTheme.colorScheme.secondaryContainer
                                        else MaterialTheme.colorScheme.surfaceContainerHigh
                                    )
                                    .then(
                                        if (!here && !doneHere)
                                            Modifier.onFingerDown(place.id) { onPressStart(place) }
                                                .clickable { close { onPick(place) } }
                                        else Modifier
                                    )
                                    .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            // The group's icon tile (36 dp, rounded square) like the Feeds page: the
                            // chosen icon, a folder, or a tick once done; the one you're in is lit.
                            val chosen = if (!isFeeds) GroupIcons.icons[place.id] else null
                            val symbol = SymbolIcons.of(chosen)
                            val lit = here || doneHere
                            Box(
                                modifier =
                                    Modifier.padding(start = 14.dp)
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (lit) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.secondaryContainer
                                        ),
                                contentAlignment = Alignment.Center,
                            ) {
                                val tint =
                                    if (lit) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSecondaryContainer
                                when {
                                    doneHere -> Icon(Icons.Outlined.Check, null, tint = tint, modifier = Modifier.size(20.dp))
                                    isFeeds -> FeedIcon(feedName = place.name, iconUrl = place.icon, size = 24.dp)
                                    chosen != null && symbol == null ->
                                        FeedIcon(feedName = place.name, iconUrl = chosen, size = 22.dp)
                                    else ->
                                        Icon(
                                            symbol ?: Icons.Outlined.Folder,
                                            contentDescription = null,
                                            tint = tint,
                                            modifier = Modifier.size(20.dp),
                                        )
                                }
                            }
                            Text(
                                text = place.name,
                                style = MaterialTheme.typography.rowTitle,
                                fontWeight = if (here) FontWeight.SemiBold else null,
                                color =
                                    when {
                                        doneHere -> MaterialTheme.colorScheme.onSurfaceVariant
                                        here -> MaterialTheme.colorScheme.onSecondaryContainer
                                        else -> MaterialTheme.colorScheme.onSurface
                                    },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(horizontal = 14.dp),
                            )
                            val label =
                                when {
                                    here -> pluralStringResource(R.plurals.triage_left, currentLeft, currentLeft)
                                    doneHere -> stringResource(R.string.triage_place_done)
                                    leftBehind > 0 -> leftBehind.toString()
                                    else -> place.unread.toString()
                                }
                            // The count in a pill, as on the Feeds page.
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color =
                                    if (here) MaterialTheme.colorScheme.onSecondaryContainer
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                // Brief You: "Done" sits in a pill too, like the other counts (and like a done feed's).
                                modifier =
                                    Modifier.padding(
                                            end =
                                                if (doneHere && !(inFeedRun && feeds.isNotEmpty())) 20.dp else 10.dp
                                        )
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            if (here) MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.16f)
                                            else MaterialTheme.colorScheme.surfaceContainerHighest
                                        )
                                        .padding(horizontal = 10.dp, vertical = 3.dp),
                            )
                            if (!isFeeds && (!doneHere || inFeedRun) && feeds.isNotEmpty()) { // Brief You
                                // The arrow button, as on the Feeds page: opens the group's feeds.
                                Row(
                                    modifier =
                                        Modifier.padding(end = 20.dp)
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(
                                                // Brief You: on the lit row, the same soft tint as its count pill.
                                                if (here)
                                                    MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.16f)
                                                else MaterialTheme.colorScheme.surfaceContainerHighest
                                            )
                                            .clickable {
                                                openGroups = if (place.id in openGroups) openGroups - place.id else openGroups + place.id
                                            },
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector =
                                            if (open) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                        contentDescription = (if (open) "Close " else "Open ") + place.name, // Lede (25 Dec): it had no name
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    )
                                }
                            } else {
                                Spacer(Modifier.width(if (doneHere) 0.dp else 44.dp))
                            }
                        }
                        androidx.compose.animation.AnimatedVisibility(
                            visible = open,
                            // Down from the group's row (not growing in from the corner, which slid the feeds in from the left).
                            enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.expandVertically(),
                            exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.shrinkVertically(),
                        ) {
                            Column {
                                feeds.forEachIndexed { i, feed ->
                                    val hereFeed = feed.id == currentFeedId // Brief You
                                    val feedDone = !hereFeed && feed.unread == 0 && feed.id in visited // Brief You: finished in this run
                                    Row(
                                        modifier =
                                            Modifier.fillMaxWidth()
                                                .background(if (hereFeed) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                                                .then(if (!hereFeed && !feedDone) Modifier.onFingerDown(feed.id) { onPressStart(feed) } else Modifier)
                                                .clickable(enabled = !hereFeed && !feedDone) { close { onPickFeed(feed) } } // Brief You
                                                .padding(
                                                    top = 8.dp,
                                                    bottom = if (i == feeds.lastIndex) 12.dp else 8.dp,
                                                    end = 14.dp,
                                                )
                                                .padding(start = 14.dp, end = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        // Lined up with the group's row: the icon under its tile,
                                        // the name under its name.
                                        Box(Modifier.size(width = 36.dp, height = 24.dp), contentAlignment = Alignment.Center) {
                                            if (feedDone) Icon(Icons.Outlined.Check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp)) // Brief You
                                            else FeedIcon(feedName = feed.name, iconUrl = feed.icon)
                                        }
                                        Text(
                                            text = feed.name,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f).padding(start = 14.dp, end = 6.dp),
                                        )
                                        // Brief You: the same pill as the group's count (it was a dark, hard to read badge).
                                        Text(
                                            text = if (feedDone) stringResource(R.string.triage_place_done) else if (hereFeed) currentLeft.toString() else feed.unread.toString(),
                                            style = MaterialTheme.typography.labelMedium,
                                            color =
                                                if (hereFeed) MaterialTheme.colorScheme.onSecondaryContainer
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier =
                                                Modifier.padding(end = 6.dp)
                                                    .clip(RoundedCornerShape(50))
                                                    .background(
                                                        if (hereFeed) MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.16f)
                                                        else MaterialTheme.colorScheme.surfaceContainerHighest
                                                    )
                                                    .padding(horizontal = 10.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            // Skip (the cards stay unread) and Mark as read, side by side like the feed sheet's actions.
            val skip = skipTarget?.let { stringResource(R.string.triage_skip_place, title ?: "") to { close { onPick(it) } } }
            val mark = onMarkRead?.let { stringResource(R.string.triage_mark_place_read) to { close { it() } } }
            val first = skip ?: mark
            val second = if (skip != null) mark else null
            if (first != null) SheetActions(first, second, dangerSecond = false) // Brief You
        }
    }
}
