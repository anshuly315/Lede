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
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Constraints
import me.ash.reader.brief.filters.WatchedChip
import me.ash.reader.brief.reading.ListReadingTime
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.GlassPiece
import me.ash.reader.brief.ui.LedeDuration

// Lede (owner, 24 Dec, pick 19): moved here, unchanged, from TriageScreen.kt, which had grown to 3387 lines.

@Composable
internal fun TriageCard(
    article: ArticleWithFeed,
    overlay: TriageAction?,
    overlayAlpha: Float,
    summary: CardSummary? = null,
    hasHiddenSummary: Boolean = false,
    onOpenAiSettings: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val feed = article.feed
    val item = article.article
    val minutes = remember(item.id) { ListReadingTime.of(item.id) } // worked out as the cards loaded
    // Hold Share to share the card as a picture: a card drawn just for sharing (see SharePicture),
    // off screen at this card's width, then taken as an image.
    val context = LocalContext.current
    val shareLayer = rememberGraphicsLayer()
    var capturing by remember { mutableStateOf(false) }
    LaunchedEffect(capturing) {
        if (!capturing) return@LaunchedEffect
        // A moment for its picture to load (usually already in memory), then take it.
        withFrameNanos {}
        kotlinx.coroutines.delay(350)
        withFrameNanos {}
        val picture = runCatching { shareLayer.toImageBitmap() }.getOrNull()
        capturing = false
        if (picture != null) me.ash.reader.brief.ui.sharePicture(context, picture, "triage-card", item.link)
    }

    GlassPiece.init(context)
    Surface(
        // Lede (owner, 9 Dec): the glass pieces' shared glow (outside the card) and soft edge
        modifier = modifier.glassGlow(MaterialTheme.colorScheme.primary, CARD_CORNER).glassEdge(RoundedCornerShape(CARD_CORNER)),
        shape = RoundedCornerShape(CARD_CORNER),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 2.dp,
        shadowElevation = 4.dp,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FeedIcon(feedName = feed.name, iconUrl = feed.icon, size = 24.dp)
                    Text(
                        // A gap before the time, so a long feed name ends in "…" instead of
                        // running into it.
                        modifier = Modifier.weight(1f).padding(start = 10.dp, end = 10.dp),
                        text = feed.name,
                        style = MaterialTheme.typography.labelLarge,
                        // The same per-website accent the article list uses.
                        color = rememberFeedAccent(feed.icon) ?: MaterialTheme.colorScheme.tertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    // A watched word in the title, like in the lists.
                    WatchedChip(item.title, unread = true, modifier = Modifier.padding(end = 8.dp))
                    Text(
                        text =
                            listOfNotNull(
                                    minutes?.let { stringResource(R.string.reading_time_min, it) },
                                    item.dateString?.takeIf { it.isNotBlank() },
                                )
                                .joinToString(" · "),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                    // Share this article, right on its card: tap for the link (the app's setting:
                    // the link only, or the title and link), hold for the card as a picture. A
                    // tonal button, so it stands out from the card like the buttons below.
                    val sharedContent = LocalSharedContent.current
                    val haptic = LocalHapticFeedback.current
                    val shareHold = androidx.compose.runtime.remember { MutableInteractionSource() }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier =
                            Modifier.size(34.dp)
                                .clip(CircleShape)
                                // Between the neutral grey of Skip (too faint on the card) and the
                                // tonal colour (too strong): a step and a bit up, in both themes.
                                .background(
                                    androidx.compose.ui.graphics.lerp(
                                        MaterialTheme.colorScheme.surfaceContainerHighest,
                                        MaterialTheme.colorScheme.secondaryContainer,
                                        0.4f,
                                    )
                                )
                                .holdHint(true, shareHold) // Lede (9 Dec): dotted ring, fills while held
                                .combinedClickable(
                                    interactionSource = shareHold,
                                    indication = androidx.compose.material3.ripple(),
                                    onClickLabel = stringResource(R.string.share),
                                    onLongClickLabel = stringResource(R.string.triage_share_picture),
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        capturing = true
                                    },
                                    onClick = { sharedContent.share(context, item.title, item.link) },
                                ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Outlined.IosShare,
                            contentDescription = stringResource(R.string.share),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                // The picture folds away to make room for a summary.
                val imageHeight by
                    animateDpAsState(
                        if (summary == null) 150.dp else 0.dp,
                        // Brief You: no spring here, it overshot and squashed the picture against the header.
                        androidx.compose.animation.core.tween(LedeDuration.Standard, easing = FastOutSlowInEasing),
                        label = "picture",
                    )
                if (FeedContent.listImage(item.img, item.link) != null && imageHeight > 0.5.dp) {
                    Spacer(Modifier.height(16.dp * (imageHeight / 150.dp)))
                    RYAsyncImage(
                        modifier =
                            Modifier.fillMaxWidth().height(imageHeight).clip(RoundedCornerShape(Corner.Card)),
                        data = FeedContent.listImage(item.img, item.link),
                        scale = Scale.FILL,
                        precision = Precision.INEXACT,
                        size = SIZE_1000,
                        contentScale = ContentScale.Crop,
                    )
                }

                Spacer(Modifier.height(16.dp))
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = FontFamily.Serif), // Lede (12 Dec): a serif headline
                    fontWeight = FontWeight.Bold,
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(Modifier.height(12.dp))
                androidx.compose.animation.AnimatedVisibility(
                    visible = hasHiddenSummary,
                    enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.expandVertically(),
                    exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.shrinkVertically(),
                ) {
                    Column {
                        SummaryHint()
                        Spacer(Modifier.height(8.dp))
                    }
                }
                // The points and the description trade places with a fade and a fold, like the picture
                // above them folds away (not a cut).
                AnimatedContent(
                    modifier = Modifier.fillMaxWidth(), // as wide as both, so only the height animates (top to bottom)
                    targetState = summary,
                    contentKey = { it != null },
                    transitionSpec = {
                        // Brief You: the old text fades out first, then the new one fades in as the height
                        // eases to it, so the two never overlap (they were drawn on top of each other).
                        (androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(LedeDuration.Standard, delayMillis = 110)))
                            .togetherWith(androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(LedeDuration.Quick)))
                            .using(
                                SizeTransform(clip = true) { _, _ ->
                                    androidx.compose.animation.core.tween(LedeDuration.Standard, easing = FastOutSlowInEasing)
                                }
                            )
                    },
                    label = "points",
                ) { shown ->
                    if (shown != null) {
                        CardSummaryContent(shown, onOpenAiSettings)
                    } else if (item.shortDescription.isNotBlank()) {
                        Text(
                            text = item.shortDescription.shownSummary(),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 8,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            // While sharing as a picture: the picture card, laid out at this card's width but
            // taking no space and drawn only into [shareLayer], never on screen.
            if (capturing) {
                val shared = summary?.takeIf { it.done && it.points.isNotEmpty() }
                Layout(
                    content = {
                        SharePicture(
                            article = article,
                            summary = shared,
                            modifier = Modifier.drawWithContent { shareLayer.record { this@drawWithContent.drawContent() } },
                        )
                    }
                ) { measurables, constraints ->
                    val placeable =
                        measurables.first().measure(
                            Constraints(minWidth = constraints.maxWidth, maxWidth = constraints.maxWidth)
                        )
                    layout(0, 0) { placeable.place(0, 0) }
                }
            }

            // Colored hint that fades in while you drag.
            if (overlay != null && overlayAlpha > 0.005f) {
                val (color, icon, label) = overlayStyle(overlay)
                Box(
                    modifier =
                        Modifier.fillMaxSize()
                            .background(hintColor(color).copy(alpha = HINT_ALPHA * overlayAlpha)),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier =
                            Modifier.graphicsLayer {
                                alpha = overlayAlpha
                                // The icon and label also grow in, instead of just appearing.
                                val grow = 0.7f + 0.3f * overlayAlpha
                                scaleX = grow
                                scaleY = grow
                            },
                    ) {
                        Box(
                            modifier =
                                Modifier.size(72.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surface),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(icon, contentDescription = null, modifier = Modifier.size(36.dp))
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleLarge,
                            fontFamily = GoogleSansWideFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

/** The cards' corner radius. */
internal val CARD_CORNER = 36.dp

/** How strongly the drag hints cover a card at most. */
private const val HINT_ALPHA = 0.88f

/**
 * A hint colour no brighter than the read hint, so a lighter colour (the star's, in dark theme)
 * doesn't glare next to the others. It is deepened (mixed with a little black) rather than made
 * see-through, so it keeps its full colour instead of looking washed out.
 */
@Composable
private fun hintColor(color: Color): Color {
    val card = MaterialTheme.colorScheme.surfaceContainerHigh
    val reference = MaterialTheme.colorScheme.primaryContainer
    return remember(color, card, reference) {
        fun shade(amount: Float) = lerp(color, Color.Black, amount)
        fun brightness(c: Color) = c.copy(alpha = HINT_ALPHA).compositeOver(card).luminance()
        val target = brightness(reference)
        if (brightness(color) <= target) {
            color
        } else {
            var low = 0f
            var high = 0.6f
            repeat(12) {
                val mid = (low + high) / 2
                if (brightness(shade(mid)) > target) low = mid else high = mid
            }
            shade(high)
        }
    }
}

@Composable
private fun overlayStyle(action: TriageAction): Triple<Color, ImageVector, String> =
    when (action) {
        TriageAction.Read ->
            Triple(
                MaterialTheme.colorScheme.primaryContainer,
                Icons.Outlined.Check,
                stringResource(R.string.triage_read),
            )
        TriageAction.Save ->
            Triple(
                MaterialTheme.colorScheme.tertiaryContainer,
                Icons.Rounded.Star,
                stringResource(R.string.triage_save),
            )
        TriageAction.Skip ->
            Triple(
                MaterialTheme.colorScheme.surfaceContainerHighest,
                Icons.Outlined.SkipNext,
                stringResource(R.string.triage_skip),
            )
        TriageAction.Open ->
            Triple(
                MaterialTheme.colorScheme.secondaryContainer,
                Icons.Outlined.OpenInBrowser,
                stringResource(R.string.triage_open),
            )
    }
