@file:OptIn(
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalLayoutApi::class,
)

package me.ash.reader.brief.triage

import me.ash.reader.brief.reading.shownSummary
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
import android.net.Uri
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.ui.text.font.FontFamily
import me.ash.reader.brief.ui.BriefLinearProgress
import me.ash.reader.brief.ui.BriefYouMark
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.Group
import me.ash.reader.brief.ui.style.BriefStyle

// Lede (owner, 24 Dec, pick 19): moved here, unchanged, from TriageScreen.kt, which had grown to 3387 lines.

/**
 * The bar under the header. While you swipe it is this group's wavy bar. When the group is done it
 * becomes the whole run, one piece per group in the Feeds page order (as wide as the cards it had,
 * or has left for those still to come; done ones filled): the bar, by then full and straight,
 * shrinks into this group's piece while the others fade in around it. Starting the next group does
 * the reverse: its empty piece grows to the full width while the others fade out, and the wave
 * comes back as you swipe.
 */
@Composable
internal fun TriageBar(
    groupProgress: () -> Float,
    showRun: Boolean,
    runPlaces: List<TriageNext>,
    sizes: Map<String, Int>,
    visited: Set<String>,
    notReached: Map<String, Int> = emptyMap(),
    doneBefore: Map<String, Int> = emptyMap(),
    hereId: String?,
) {
    // 0: this group's bar, 1: the whole run.
    val morph = remember { Animatable(if (showRun) 1f else 0f) }
    // The piece the bar shrinks into (or grows out of) is always the group you're in. It used to be
    // updated a moment late, so for a frame or two the group you just finished took the new
    // group's (empty) progress and its piece flashed empty.
    val focusId = hereId
    // Linear here: each of the two steps below gets its own smooth in-and-out curve.
    val spec = tween<Float>(durationMillis = 800, easing = LinearEasing)
    // The wave calms down before the bar turns into the run (and comes back after the reverse),
    // so it never jumps from wavy to straight.
    var calm by remember { mutableStateOf(showRun) }
    LaunchedEffect(showRun) {
        if (showRun) {
            calm = true
            // The group's bar fills up and its wave flattens out first.
            kotlinx.coroutines.delay(550)
            morph.animateTo(1f, spec)
        } else {
            morph.animateTo(0f, spec)
            calm = false
        }
    }
    val doneColor = WavyProgressIndicatorDefaults.indicatorColor
    val todoColor = WavyProgressIndicatorDefaults.trackColor
    val modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
    // In a group you came back to, the bar starts from what you'd already done there (as its
    // piece of the run does), not from empty: it used to drop to empty once the run had turned
    // back into this group's bar.
    val here = runPlaces.firstOrNull { it.id == focusId }
    val hereSize = here?.let { (sizes[it.id] ?: it.unread).coerceAtLeast(1) } ?: 1
    val hereBefore = here?.let { (doneBefore[it.id] ?: 0).coerceIn(0, hereSize) } ?: 0
    val barProgress = {
        ((hereBefore + groupProgress().coerceIn(0f, 1f) * (hereSize - hereBefore)) / hereSize).coerceIn(0f, 1f)
    }
    if (morph.value == 0f || runPlaces.size < 2) {
        if (!me.ash.reader.brief.ui.expressiveProgress()) BriefLinearProgress(progress = barProgress, modifier = modifier.padding(vertical = 12.dp)) // Lede: in the current look
        else LinearWavyProgressIndicator(
            progress = barProgress,
            modifier = modifier.padding(vertical = 12.dp),
            // Flat while calm: the indicator eases its wave in and out by itself.
            // Material's own wave, which calms down near the start and the end on purpose (the
            // bar eases into a straight line as it finishes); flat while the run is shown.
            amplitude = { p -> if (calm) 0f else WavyProgressIndicatorDefaults.indicatorAmplitude(p) },
        )
        return
    }
    Canvas(modifier = modifier.height(34.dp)) {
        val t = morph.value
        // The other groups' pieces never fade: this group's bar moves over them. Finishing a
        // group, the full bar shrinks into its piece and uncovers the run, done ones filled.
        // Starting the next one, its piece grows over the others until it fills the width, so
        // the finished groups stay in view until they're covered.
        val shrink = FastOutSlowInEasing.transform(t)
        val others = 1f
        val gap = 4.dp.toPx()
        // As thick as the wavy bar's line, so the pieces don't look heavier than it.
        val thickness = 4.dp.toPx()
        val y = (size.height - thickness) / 2
        val radius = CornerRadius(thickness / 2)
        val weights = runPlaces.map { (sizes[it.id] ?: it.unread).coerceAtLeast(1).toFloat() }
        val available = size.width - gap * (runPlaces.size - 1)
        val sum = weights.sum()
        val focus = runPlaces.indexOfFirst { it.id == focusId }
        // Where each piece sits in the run.
        val starts = FloatArray(runPlaces.size)
        val widths = FloatArray(runPlaces.size)
        var x = 0f
        runPlaces.indices.forEach { k ->
            starts[k] = x
            widths[k] = available * weights[k] / sum
            x += widths[k] + gap
        }
        // The other groups first, fading in (or out) at their places...
        runPlaces.forEachIndexed { k, place ->
            if (k == focus) return@forEachIndexed
            // Filled as far as you got: all of a finished group, part of one you jumped away from
            // (its cards not reached stay unread), none of one still to come.
            val size = (sizes[place.id] ?: place.unread).coerceAtLeast(1)
            val got =
                if (place.id !in visited) 0f
                else (1f - (notReached[place.id] ?: 0).toFloat() / size).coerceIn(0f, 1f)
            drawRoundRect(todoColor.copy(alpha = todoColor.alpha * others), Offset(starts[k], y), Size(widths[k], thickness), radius)
            if (got > 0f) {
                drawRoundRect(doneColor.copy(alpha = doneColor.alpha * others), Offset(starts[k], y), Size(widths[k] * got, thickness), radius)
            }
        }
        // ...then this group's own bar on top: from the full width to its piece, filled as far as
        // it got. Drawn last, so the others never show through it while it moves.
        if (focus >= 0) {
            val left = lerp(0f, starts[focus], shrink)
            val width = lerp(size.width, widths[focus], shrink)
            drawRoundRect(todoColor, Offset(left, y), Size(width, thickness), radius)
            // A group you came back to starts from what you'd already done there.
            val size = (sizes[runPlaces[focus].id] ?: runPlaces[focus].unread).coerceAtLeast(1)
            val before = (doneBefore[runPlaces[focus].id] ?: 0).coerceIn(0, size)
            val fill = ((before + groupProgress().coerceIn(0f, 1f) * (size - before)) / size).coerceIn(0f, 1f)
            if (fill > 0f) drawRoundRect(doneColor, Offset(left, y), Size(width * fill, thickness), radius)
        }
        // No piece for this group (it isn't in the run's list): the run just fades in.
        if (focus < 0) {
            drawRoundRect(todoColor.copy(alpha = todoColor.alpha * (1f - others)), Offset(0f, y), Size(size.width, thickness), radius)
        }
    }
}

/**
 * The picture shared from a Triage card: drawn just for sharing, as tall as its content, on a soft
 * backdrop in the theme's colours. The feed with its icon and the date (no reading time), then
 * the picture, title and a few lines of the article, or the title and the summary's points when
 * the card shows its summary. A footer with the site it's from and a small Brief You mark.
 */
@Composable
internal fun SharePicture(article: ArticleWithFeed, summary: CardSummary?, modifier: Modifier = Modifier) {
    val feed = article.feed
    val item = article.article
    val scheme = MaterialTheme.colorScheme
    val site = remember(item.link) { runCatching { Uri.parse(item.link).host?.removePrefix("www.") }.getOrNull() }
    Box(
        modifier =
            modifier
                .background(
                    Brush.linearGradient(
                        listOf(scheme.primaryContainer.copy(alpha = 0.75f), scheme.surface, scheme.surface)
                    )
                )
                .padding(22.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(Corner.Tile),
            color = scheme.surfaceContainerHigh,
            tonalElevation = 2.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FeedIcon(feedName = feed.name, iconUrl = feed.icon, size = 22.dp)
                    Text(
                        text = feed.name,
                        style = MaterialTheme.typography.labelLarge,
                        color = rememberFeedAccent(feed.icon) ?: scheme.tertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
                    )
                    item.dateString?.takeIf { it.isNotBlank() }?.let {
                        Text(text = it, style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant, maxLines = 1)
                    }
                }
                if (summary == null && FeedContent.listImage(item.img, item.link) != null) {
                    Spacer(Modifier.height(14.dp))
                    RYAsyncImage(
                        modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(Corner.Card)),
                        data = FeedContent.listImage(item.img, item.link),
                        scale = Scale.FILL,
                        precision = Precision.INEXACT,
                        size = SIZE_1000,
                        contentScale = ContentScale.Crop,
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface,
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis,
                )
                if (summary != null) {
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(16.dp))
                        Text(
                            // Just "Summary": nothing can be tapped in a picture.
                            text = stringResource(R.string.triage_summary_label),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.primary,
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }
                    summary.points.take(4).forEach { point ->
                        Row(modifier = Modifier.padding(top = 8.dp)) {
                            Box(
                                modifier =
                                    Modifier.padding(top = 9.dp)
                                        .size(7.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Brush.linearGradient(if (BriefStyle.paper) listOf(MaterialTheme.colorScheme.onSurface, MaterialTheme.colorScheme.onSurface) else listOf(Color(0xFF4285F4), Color(0xFFD96570))))
                            )
                            Text(
                                text = point,
                                style = MaterialTheme.typography.bodyLarge,
                                color = scheme.onSurface,
                                modifier = Modifier.padding(start = 10.dp),
                            )
                        }
                    }
                } else if (item.shortDescription.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = item.shortDescription.shownSummary(),
                        style = MaterialTheme.typography.bodyLarge,
                        color = scheme.onSurfaceVariant,
                        maxLines = 6,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(16.dp))
                HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.5f))
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = site.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    BriefYouMark(scheme.onSurfaceVariant)
                }
            }
        }
    }
}



/** Lede (12 Dec): how many headlines a Headlines page shows. */
internal const val HEADLINES_PER_PAGE = 6

/**
 * Lede (owner, 12 Dec): the thin bar over the cards: one piece per group (or feed) of the run,
 * finished ones full, the one you are in filling up. One piece when Triage runs on everything.
 */
@Composable
internal fun TriageSegments(
    groupProgress: () -> Float,
    runPlaces: List<TriageNext>,
    visited: Set<String>,
    hereId: String?,
) {
    val paper = BriefStyle.paper
    val fill = if (paper) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    val pieces = runPlaces.ifEmpty { listOf(TriageNext(hereId ?: "", "", 0)) }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp).height(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        pieces.forEach { place ->
            val here = place.id == hereId || runPlaces.isEmpty()
            Box(
                Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(track)
                    .drawWithContent {
                        drawContent()
                        val f = when {
                            here -> groupProgress().coerceIn(0f, 1f)
                            place.id in visited -> 1f
                            else -> 0f
                        }
                        if (f > 0f) drawRect(fill, size = size.copy(width = size.width * f))
                    }
            )
        }
    }
}

/**
 * Lede (owner, 12 Dec): Headlines mode: six headlines a page. The circle keeps one (it is saved),
 * a tap on the headline opens it; "Done, mark the rest read" deals with the whole page and shows
 * the next six. Undo takes the whole page back.
 */
@Composable
internal fun TriageHeadlines(
    modifier: Modifier,
    page: List<ArticleWithFeed>,
    kept: List<String>,
    opened: List<String>,
    onToggleKeep: (String) -> Unit,
    onOpen: (ArticleWithFeed) -> Unit,
    onDone: () -> Unit,
    undoEnabled: Boolean,
    onUndo: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val paper = BriefStyle.paper
    Column(modifier.padding(top = 8.dp)) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Group.Gap),
        ) {
            page.forEachIndexed { i, a ->
                val id = a.article.id
                val isKept = id in kept
                val (fillColour, border) = me.ash.reader.brief.ui.lookCardFill(scheme.surfaceContainer)
                Surface(
                    shape = me.ash.reader.brief.ui.groupShape(i, page.size),
                    color = fillColour,
                    border = border,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onToggleKeep(id) }) {
                            Box(
                                Modifier.size(26.dp).clip(CircleShape)
                                    .then(if (isKept) Modifier.background(if (paper) scheme.onSurface else scheme.primary) else Modifier.border(1.5.dp, scheme.outline, CircleShape)),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isKept) Icon(Icons.Rounded.Star, contentDescription = "Kept", tint = if (paper) scheme.surface else scheme.onPrimary, modifier = Modifier.size(16.dp))
                            }
                        }
                        Column(
                            Modifier.weight(1f).clickable { onOpen(a) }.padding(top = 12.dp, bottom = 12.dp, end = 14.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                FeedIcon(feedName = a.feed.name, iconUrl = a.feed.icon, size = 14.dp)
                                Spacer(Modifier.width(6.dp))
                                Text(a.feed.name, style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (id in opened) Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_opened), style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                            }
                            Text(
                                a.article.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Serif),
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onUndo, enabled = undoEnabled) {
                Icon(Icons.AutoMirrored.Outlined.Undo, contentDescription = stringResource(R.string.triage_undo))
            }
            Spacer(Modifier.width(8.dp))
            Button(onClick = onDone, modifier = Modifier.weight(1f).height(52.dp)) {
                Text(if (kept.isEmpty()) "Done, mark these read" else "Done, mark the rest read")
            }
        }
    }
}

/**
 * Lede (12 Dec fixes): minutes for the cards left, from real word counts only. Null (and left out of the
 * header) unless at least half of them are known; the rest are taken at the known cards' average.
 */
internal fun estimateMinutes(cards: List<Int?>): Int? {
    if (cards.isEmpty()) return null
    val known = cards.filterNotNull()
    if (known.size * 2 < cards.size) return null
    return (known.average() * cards.size).roundToInt().coerceAtLeast(1)
}

/** Lede (12 Dec fixes): how far each card of the Deck peeks out below the one above it. */
internal val DECK_PEEK = 11.dp
