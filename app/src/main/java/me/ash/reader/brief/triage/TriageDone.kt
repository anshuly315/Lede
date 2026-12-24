@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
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

// Lede (owner, 24 Dec, pick 19): moved here, unchanged, from TriageScreen.kt, which had grown to 3387 lines.

@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun TriageDone(
    modifier: Modifier,
    read: Int,
    saved: Int,
    skipped: Int,
    nothingToDo: Boolean,
    /** [next] is a group of this run you left cards in ("Back to"), not a new one. */
    returning: Boolean = false,
    allRead: Boolean,
    progress: TriageProgress?,
    autoSeconds: Int,
    /** The groups sheet is open: the countdown to the next group stops where it is. */
    paused: Boolean = false,
    onCountdown: (Float) -> Unit,
    title: String?,
    left: TriageLeft?,
    next: TriageNext?,
    loadingNext: Boolean,
    onNext: () -> Unit,
    onClose: () -> Unit,
    /** Lede (12 Dec): minutes since the run started, and about how long the next place takes. */
    minutesSpent: Int = 0,
    nextMinutes: Int? = null,
) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        // Inbox zero, like the Unread list: when nothing is unread anywhere any more, the check pops
        // in on an Expressive cookie shape and small shapes burst around it (once, with a tick).
        // A group or feed done while more is unread elsewhere: a calm check on a cookie shape.
        val celebrate = allRead
        val groupDone = !allRead && !nothingToDo
        val pop =remember { Animatable(if (celebrate) 0f else 1f) }
        val burst = remember { Animatable(if (celebrate) 0f else 1f) }
        val haptic = LocalHapticFeedback.current
        if (celebrate) {
            LaunchedEffect(Unit) {
                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                launch { pop.animateTo(1f, spring(dampingRatio = me.ash.reader.brief.ui.style.LedeMotion.bounce(0.45f), stiffness = 380f)) }
                burst.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
            }
        }
        if (groupDone && progress != null) {
            // How much of everything unread is cleared, as a wavy Expressive ring that fills in.
            ProgressRing(progress.fraction)
        } else Box(contentAlignment = Alignment.Center) {
            if (celebrate) CelebrationBurst(progress = { burst.value })
            Box(
                modifier =
                    Modifier.size(96.dp)
                        .graphicsLayer {
                            scaleX = pop.value
                            scaleY = pop.value
                            rotationZ = if (me.ash.reader.brief.ui.style.BriefStyle.paper) 0f else (1f - pop.value) * -45f
                        }
                        .clip( // Lede (owner, 24 Dec): the look's own badge (a circle in Classic, a square tile in E-ink)
                            me.ash.reader.brief.list.ledeBadgeShape(if (nothingToDo) CircleShape else MaterialShapes.Cookie9Sided.toShape())
                        )
                        // The same tick colour as everywhere else (Unread, end of article) for
                        // inbox zero; the accent's container for a group done.
                        .background(
                            if (groupDone) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.tertiaryContainer
                        ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Outlined.Check,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint =
                        if (groupDone) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onTertiaryContainer,
                )
            }
        }
        Spacer(Modifier.height(24.dp))
        // Lede (owner, 12 Dec): "Desk cleared", big, with "N cards in M minutes" under it.
        if (!nothingToDo) {
            Text(
                "Desk cleared",
                style = MaterialTheme.typography.displaySmall.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Serif),
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            val cards = read + saved + skipped
            Spacer(Modifier.height(4.dp))
            Text(
                "$cards ${if (cards == 1) "card" else "cards"} in $minutesSpent ${if (minutesSpent == 1) "minute" else "minutes"}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
        }
        Text(
            text =
                when {
                    nothingToDo -> stringResource(R.string.triage_nothing)
                    allRead -> stringResource(R.string.triage_all_done)
                    // How many groups (or feeds) are clear, of all that had unread at the start.
                    progress != null ->
                        pluralStringResource(
                            if (progress.isFeeds) R.plurals.triage_feeds_clear
                            else R.plurals.triage_groups_clear,
                            progress.total,
                            progress.clear,
                            progress.total,
                        )
                    // Triage on everything: every card dealt with.
                    else -> {
                        val cleared = read + saved + skipped
                        pluralStringResource(R.plurals.triage_cards_cleared, cleared, cleared)
                    }
                },
            style = if (nothingToDo) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge,
            fontFamily = GoogleSansWideFontFamily,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
        // Which group (or feed) is clear, and what's left: how much is still unread elsewhere, or
        // the cards skipped here.
        val clearText = title?.let { stringResource(R.string.triage_group_clear, it) }
        val remainText =
            when {
                left != null && left.unread > 0 ->
                    pluralStringResource(
                        if (left.isFeeds) R.plurals.triage_left_feeds else R.plurals.triage_left_groups,
                        left.places,
                        left.unread,
                        left.places,
                    )
                skipped > 0 -> pluralStringResource(R.plurals.triage_skipped_left, skipped, skipped)
                else -> null
            }
        // With the ring: what's still unread, and where (by name when it's one group).
        val placesLeft = progress?.let { it.total - it.clear } ?: 0
        val ringText =
            when {
                progress == null || progress.remaining <= 0 -> null
                placesLeft == 1 && next != null && (left?.places ?: 0) == 1 ->
                    stringResource(R.string.triage_left_in_name, progress.remaining, next.name)
                else ->
                    pluralStringResource(
                        if (progress.isFeeds) R.plurals.triage_left_feeds else R.plurals.triage_left_groups,
                        placesLeft,
                        progress.remaining,
                        placesLeft,
                    )
            }
        val leftText =
            when {
                nothingToDo -> null
                allRead -> stringResource(R.string.triage_everything_read)
                progress != null -> ringText
                else -> listOfNotNull(clearText, remainText).joinToString(" · ").ifEmpty { null }
            }
        if (leftText != null) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = leftText,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        if (!nothingToDo) {
            Spacer(Modifier.height(24.dp))
            // This session at a glance, in the same order as the swipes: saved (left), skipped
            // (down), read (right).
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Lede (owner, 12 Dec): Read, Saved, Skipped.
                SessionTile(
                    Modifier.weight(1f).fillMaxHeight(),
                    Icons.Outlined.Check,
                    read,
                    stringResource(R.string.triage_tile_read),
                    MaterialTheme.colorScheme.primaryContainer,
                    MaterialTheme.colorScheme.onPrimaryContainer,
                )
                SessionTile(
                    Modifier.weight(1f).fillMaxHeight(),
                    Icons.Rounded.Star,
                    saved,
                    stringResource(R.string.triage_tile_saved),
                    MaterialTheme.colorScheme.tertiaryContainer,
                    MaterialTheme.colorScheme.onTertiaryContainer,
                )
                SessionTile(
                    Modifier.weight(1f).fillMaxHeight(),
                    Icons.Outlined.SkipNext,
                    skipped,
                    stringResource(R.string.triage_tile_skipped),
                    MaterialTheme.colorScheme.surfaceContainerHigh,
                    MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        Spacer(Modifier.height(24.dp))
        if (next != null) {
            // Auto-advance: counts down (in the play button's ring at the top), then carries on.
            val countdown = remember(next) { Animatable(0f) }
            val continueNow by rememberUpdatedState(onNext)
            val showCountdown by rememberUpdatedState(onCountdown)
            LaunchedEffect(next, autoSeconds, loadingNext, paused) {
                if (autoSeconds <= 0 || loadingNext) {
                    countdown.snapTo(0f)
                    showCountdown(0f)
                    return@LaunchedEffect
                }
                // Paused: stays where it is, and carries on from there afterwards.
                showCountdown(countdown.value)
                if (paused) return@LaunchedEffect
                val remaining = ((1f - countdown.value) * autoSeconds * 1000).toInt().coerceAtLeast(1)
                countdown.animateTo(1f, tween(remaining, easing = LinearEasing)) {
                    showCountdown(value)
                }
                showCountdown(0f)
                continueNow()
            }
            NextCard(next = next, loading = loadingNext, returning = returning, minutes = nextMinutes, onClick = onNext)
            Spacer(Modifier.height(12.dp))
            // Lede (owner, 12 Dec): the one main action: start the next place.
            Button(onClick = onNext, enabled = !loadingNext, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text("Start ${next.name}", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            TextButton(onClick = onClose) { Text(stringResource(R.string.triage_back_to_list)) }
        } else {
            Button(onClick = onClose) { Text(stringResource(R.string.triage_back_to_list)) }
        }
    }
}

/**
 * How much of everything unread is cleared: a wavy Expressive ring that fills in from where it
 * starts, with the percentage in the middle.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ProgressRing(fraction: Float) {
    val shown = remember { Animatable(0f) }
    LaunchedEffect(fraction) { shown.animateTo(fraction, tween(900, easing = FastOutSlowInEasing)) }
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(128.dp)) {
        // A softer wave than the default: a bit lower and longer, between calm and lively.
        if (!me.ash.reader.brief.ui.expressiveProgress()) me.ash.reader.brief.ui.BriefCircularProgress( // Lede: in the current look
            progress = { shown.value },
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.primary,
            strokeWidth = 6.dp,
        ) else CircularWavyProgressIndicator(
            progress = { shown.value },
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
            amplitude = { p -> if (p <= 0.05f || p >= 0.97f) 0f else 0.7f },
            wavelength = 22.dp,
        )
        Text(
            text = stringResource(R.string.triage_percent, (shown.value * 100).roundToInt()),
            style = MaterialTheme.typography.headlineSmall,
            fontFamily = me.ash.reader.brief.ui.ledeFigureFont(),
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/** One number of the finished session (read, saved or skipped) on a small tonal tile. */
@Composable
private fun SessionTile(
    modifier: Modifier,
    icon: ImageVector,
    count: Int,
    label: String,
    container: Color,
    content: Color,
) {
    Surface(color = container, contentColor = content, shape = RoundedCornerShape(me.ash.reader.brief.ui.Corner.Card), modifier = modifier) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(6.dp))
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.headlineSmall,
                fontFamily = me.ash.reader.brief.ui.ledeFigureFont(),
                fontWeight = FontWeight.SemiBold,
            )
            Text(text = label, style = MaterialTheme.typography.labelMedium)
        }
    }
}

/**
 * The next group (or feed) with unread articles, as a big card: tap to carry on with it. Shows a
 * loading indicator while its cards are fetched.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun NextCard(
    next: TriageNext,
    loading: Boolean,
    returning: Boolean = false,
    /** Lede (12 Dec): about how long it takes, worked out from this run's cards. */
    minutes: Int? = null,
    onClick: () -> Unit,
) {
    // The same press as the four buttons: the card squeezes a little, its corners tighten, and it
    // springs back a little past its size when let go. The cookie turns by one of its bumps.
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val bounce = spring<Float>(dampingRatio = me.ash.reader.brief.ui.style.LedeMotion.bounce(0.45f), stiffness = Spring.StiffnessMediumLow)
    val squeeze by animateFloatAsState(if (pressed && !me.ash.reader.brief.ui.style.BriefStyle.paper) 0.96f else 1f, bounce, label = "next press size") // Lede (polish 12)
    // Lede (owner, 24 Dec): the card's corner follows the look too (it was Expressive's in all three).
    val lookCorner = (if (pressed) 18.dp else 28.dp).let { if (me.ash.reader.brief.ui.style.BriefStyle.paper) me.ash.reader.brief.ui.Corner.Tile else if (me.ash.reader.brief.ui.style.BriefStyle.design == me.ash.reader.brief.ui.style.DesignStyle.Classic) it * 0.35f else it }
    val corner by animateDpAsState(lookCorner, spring(dampingRatio = me.ash.reader.brief.ui.style.LedeMotion.bounce(0.45f), stiffness = Spring.StiffnessMediumLow), label = "next press corner")
    val turn by animateFloatAsState(if (pressed && !me.ash.reader.brief.ui.style.BriefStyle.paper) 360f / 7 else 0f, bounce, label = "next press turn")
    Surface(
        onClick = onClick,
        enabled = !loading,
        interactionSource = interaction,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shape = RoundedCornerShape(corner),
        modifier =
            Modifier.fillMaxWidth().graphicsLayer {
                scaleX = squeeze
                scaleY = squeeze
            },
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier =
                    Modifier.size(52.dp)
                        .graphicsLayer { rotationZ = turn }
                        .clip(me.ash.reader.brief.list.ledeBadgeShape(MaterialShapes.Cookie7Sided.toShape()))
                        .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                // Turned back the other way, so only the shape turns and the icon stays upright.
                Box(Modifier.graphicsLayer { rotationZ = -turn }, contentAlignment = Alignment.Center) {
                if (loading) {
                    me.ash.reader.brief.ui.BriefLoading(
                        modifier = Modifier.size(32.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else if (next.isFeed) {
                    // The feed's icon fills the whole cookie shape: it is round and as big as the
                    // shape, so the shape's clip cuts it into the cookie.
                    FeedIcon(feedName = next.name, iconUrl = next.icon, size = 52.dp)
                } else {
                    // The group's own icon (what you chose on the Feeds page), else a folder.
                    val iconContext = androidx.compose.ui.platform.LocalContext.current
                    LaunchedEffect(Unit) { me.ash.reader.brief.feeds.GroupIcons.load(iconContext) }
                    val chosen = me.ash.reader.brief.feeds.GroupIcons.icons[next.id]
                    val symbol = me.ash.reader.brief.feeds.SymbolIcons.of(chosen)
                    if (chosen != null && symbol == null) {
                        // An emoji or a picture fills the shape, like a feed's icon.
                        FeedIcon(feedName = next.name, iconUrl = chosen, size = 52.dp)
                    } else {
                        Icon(
                            symbol ?: Icons.Outlined.Folder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(if (returning) R.string.triage_back_to else R.string.triage_next_up),
                    style = MaterialTheme.typography.labelLarge,
                )
                Text(
                    text = next.name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text =
                        (if (returning) pluralStringResource(R.plurals.triage_left, next.unread, next.unread)
                        else stringResource(R.string.triage_next_unread, next.unread)) + (minutes?.let { " · about $it min" } ?: ""),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Box(
                modifier =
                    Modifier.size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.ArrowUpward, contentDescription = null, modifier = Modifier.size(22.dp))
            }
        }
    }
}

/**
 * Starts and stops auto-advance. While it runs, a ring around the button counts down to the next
 * skip. A long press opens the delay picker.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
/**
 * Auto-advance joined to the quiet pill of Share and Undo, like the buttons on the other screens.
 * Turned on, its segment moves away from the pill and becomes a circle with the countdown ring
 * (the pill's first edge rounding off at the same time); turned off, it goes back. One shape that
 * moves, so the row never jumps.
 */
@Composable
internal fun TriageTopButtons(
    running: Boolean,
    paused: Boolean,
    progress: () -> Float,
    onToggle: () -> Unit,
    onLongPress: () -> Unit,
    others: List<TopBarAction>,
) {
    val haptic = LocalHapticFeedback.current
    val playHold = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    // 0: a segment of the pill, 1: its own circle.
    val detach by animateFloatAsState(
        if (running) 1f else 0f,
        MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "auto detach",
    )
    val t = detach.coerceIn(0f, 1f)
    // While running it looks and moves like read aloud's button: the same wavy ring (still while
    // paused) with the pause sign inside, no filled button. Off, it's a segment of the pill.
    val ringColor = if (paused) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.primary
    val container = lerp(MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0f), t)
    val content = lerp(MaterialTheme.colorScheme.onSurface, ringColor, t)
    Row(verticalAlignment = Alignment.CenterVertically) {
        // From a pill segment (48 x 40, round outer edge, flat inner one) to a 40dp circle.
        val lead = androidx.compose.ui.unit.lerp(20.dp, 20.dp, t)
        val trail = androidx.compose.ui.unit.lerp(6.dp, 20.dp, t)
        Box(
            modifier =
                Modifier.size(width = androidx.compose.ui.unit.lerp(48.dp, 40.dp, t), height = 40.dp)
                    .clip(RoundedCornerShape(topStart = lead, bottomStart = lead, topEnd = trail, bottomEnd = trail))
                    .background(container)
                    .holdHint(true, playHold) // Lede (9 Dec): dotted ring, fills while held
                    .combinedClickable(
                        interactionSource = playHold,
                        indication = androidx.compose.material3.ripple(),
                        onClick = onToggle,
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onLongPress()
                        },
                    ),
            contentAlignment = Alignment.Center,
        ) {
            if (t > 0.01f) {
                CompositionLocalProvider(LocalContentColor provides ringColor) {
                    AutoRing(progress = progress, playing = running && !paused, alpha = { t })
                }
            }
            Icon(
                if (running) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                contentDescription =
                    stringResource(
                        when {
                            paused -> R.string.triage_auto_paused
                            running -> R.string.triage_auto_stop
                            else -> R.string.triage_auto_start
                        }
                    ),
                tint = content,
                modifier = Modifier.size(androidx.compose.ui.unit.lerp(22.dp, 20.dp, t)),
            )
        }
        Spacer(Modifier.width(androidx.compose.ui.unit.lerp(2.dp, 6.dp, t)))
        // Undo stays a segment the whole way (so it keeps its greyed-out look when there's
        // nothing to undo): its inner edge rounds off and it narrows into a 40dp circle.
        TopBarButtonGroup(
            others,
            leadingCorner = androidx.compose.ui.unit.lerp(6.dp, 20.dp, t),
            buttonWidth = if (others.size == 1) androidx.compose.ui.unit.lerp(48.dp, 40.dp, t) else 48.dp,
        )
    }
}
