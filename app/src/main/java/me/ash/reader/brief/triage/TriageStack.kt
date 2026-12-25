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
import androidx.compose.ui.semantics.clearAndSetSemantics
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.ui.graphics.TransformOrigin
import me.ash.reader.brief.motion.GestureHaptics
import me.ash.reader.brief.motion.MotionExtras
import me.ash.reader.brief.motion.TriageDeck
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.LedeDuration
import me.ash.reader.brief.ui.glass.BriefGlass
import me.ash.reader.brief.ui.glass.GlassOrSurface
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.LedeMotion

// Lede (owner, 24 Dec, pick 19): moved here, unchanged, from TriageScreen.kt, which had grown to 3387 lines.

@Composable
internal fun TriageStack(
    modifier: Modifier,
    current: ArticleWithFeed,
    next: ArticleWithFeed?,
    autoSeconds: Int,
    /** What happens to a card when its countdown ends. */
    autoAction: TriageAction = TriageAction.Skip,
    /** Paused from outside the card (the groups sheet is open): the countdown stops where it is. */
    paused: Boolean = false,
    onAutoProgress: (Float) -> Unit,
    onDecide: (TriageAction) -> Unit,
    onHeldChange: (Boolean) -> Unit = {},
    returnFrom: TriageAction? = null,
    onReturned: () -> Unit = {},
    onUndo: () -> Unit = {},
    undoEnabled: Boolean = false,
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val returnSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    // Long-press summaries (see TriageSummary.kt), kept for the whole run so Undo keeps them.
    val summaries = rememberCardSummaries()
    val currentSummary = summaries[current.article.id]
    // Holding the card builds up to the summary: it sinks a little and its border starts to
    // glow over the long-press time, then springs back as the summary starts.
    val charge = remember(current.article.id) { Animatable(0f) }
    // A summary still being written stops when its card leaves.
    DisposableEffect(current.article.id) {
        val id = current.article.id
        onDispose { summaries.stop(id) }
    }
    val backStack = LocalBackStack.current
    val openAiSettings = {
        @Suppress("UNCHECKED_CAST")
        (backStack as? MutableList<Any>)?.add(Route.AiModel)
        Unit
    }
    // Where a card that was dealt with went: off the side, the top or the bottom of the screen.
    // A card brought back with Undo starts there, so it never shows up in the middle first.
    val screen = LocalConfiguration.current
    val screenW = with(LocalDensity.current) { screen.screenWidthDp.dp.toPx() }
    val screenH = with(LocalDensity.current) { screen.screenHeightDp.dp.toPx() }
    fun exitPoint(action: TriageAction): Pair<Float, Float> =
        when (action) {
            TriageAction.Read -> screenW * 1.4f to 0f
            TriageAction.Save -> -screenW * 1.4f to 0f
            TriageAction.Open -> 0f to -screenH * 1.2f
            TriageAction.Skip -> 0f to screenH * 1.2f
        }
    // A fresh drag state for every card.
    val start = returnFrom?.let { exitPoint(it) } ?: (0f to 0f)
    val dragX = remember(current.article.id) { Animatable(start.first) }
    val dragY = remember(current.article.id) { Animatable(start.second) }
    var busy by remember(current.article.id) { mutableStateOf(false) }
    // Touching the card: being dragged, or held with a finger. Pauses auto-advance.
    var dragging by remember(current.article.id) { mutableStateOf(false) }
    var held by remember(current.article.id) { mutableStateOf(false) }
    // How far the auto-advance countdown has run on this card (0 to 1); kept while it is paused.
    val countdown = remember(current.article.id) { Animatable(0f) }

    // Undo: the card flies back in from where it went, springing into place, and the card behind
    // shrinks back as it lands. Nothing can be done with it until it is back.
    LaunchedEffect(current.article.id, returnFrom) {
        if (returnFrom == null) return@LaunchedEffect
        busy = true
        coroutineScope {
            launch { dragX.animateTo(0f, returnSpec) }
            launch { dragY.animateTo(0f, returnSpec) }
        }
        busy = false
        GestureHaptics.land() // Lede (9 Dec, #37): the card lands back with a thud
        onReturned()
    }

    Column(modifier = modifier) {
        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 4.dp)) {
            val density = LocalDensity.current
            val widthPx = with(density) { maxWidth.toPx() }
            val heightPx = with(density) { maxHeight.toPx() }
            val thresholdX = widthPx * 0.28f
            val thresholdY = heightPx * 0.18f

            fun actionFor(x: Float, y: Float): TriageAction? {
                val fx = abs(x) / thresholdX
                val fy = abs(y) / thresholdY
                return when {
                    fx < 1f && fy < 1f -> null
                    fx >= fy -> if (x > 0) TriageAction.Read else TriageAction.Save
                    else -> if (y < 0) TriageAction.Open else TriageAction.Skip
                }
            }

            suspend fun settle(action: TriageAction?, feedback: Boolean = true) {
                if (action == null) {
                    val spec = spring<Float>(LedeMotion.bounce(Spring.DampingRatioMediumBouncy), Spring.StiffnessMedium)
                    coroutineScope {
                        launch { dragX.animateTo(0f, spec) }
                        launch { dragY.animateTo(0f, spec) }
                    }
                } else {
                    // A swipe gives its feedback as the card is let go; buttons already gave theirs.
                    if (feedback) haptic.commit(action)
                    val (tx, ty) =
                        when (action) {
                            TriageAction.Read -> widthPx * 1.4f to dragY.value
                            TriageAction.Save -> -widthPx * 1.4f to dragY.value
                            TriageAction.Open -> dragX.value to -heightPx * 1.2f
                            TriageAction.Skip -> dragX.value to heightPx * 1.2f
                        }
                    coroutineScope {
                        launch { dragX.animateTo(tx, tween(LedeDuration.Standard)) }
                        launch { dragY.animateTo(ty, tween(LedeDuration.Standard)) }
                    }
                    onDecide(action)
                }
            }

            // Buttons share the same fly-out animation as a swipe.
            val trigger: (TriageAction) -> Unit = { action ->
                if (!busy) {
                    busy = true
                    haptic.commit(action)
                    scope.launch {
                        val (px, py) =
                            when (action) {
                                TriageAction.Read -> thresholdX to 0f
                                TriageAction.Save -> -thresholdX to 0f
                                TriageAction.Open -> 0f to -thresholdY
                                TriageAction.Skip -> 0f to thresholdY
                            }
                        // A short nudge so the overlay shows what is about to happen.
                        coroutineScope {
                            launch { dragX.animateTo(px, tween(LedeDuration.Quick)) }
                            launch { dragY.animateTo(py, tween(LedeDuration.Quick)) }
                        }
                        settle(action, feedback = false)
                    }
                }
            }

            // Auto-advance: when the time is up the card is skipped (left unread). Touching the card
            // pauses the countdown where it is, and letting go carries on from there; every new
            // card starts from the beginning. A card showing its summary stays paused.
            // (A card switched back to its description with a tap carries on counting down.)
            val touching = dragging || held || summaries.shown(current.article.id) != null || paused
            val longPressMs = LocalViewConfiguration.current.longPressTimeoutMillis.toInt()
            LaunchedEffect(held, dragging, currentSummary == null) {
                if (held && !dragging && currentSummary == null) {
                    // Only once the finger has stayed still for a moment: a swipe starts moving
                    // well before this, so swiping a card never shows the glow or the sink.
                    kotlinx.coroutines.delay(CHARGE_DELAY_MS)
                    charge.animateTo(
                        1f,
                        tween((longPressMs - CHARGE_DELAY_MS.toInt()).coerceAtLeast(120), easing = LinearEasing),
                    )
                } else {
                    charge.animateTo(0f, spring(LedeMotion.bounce(Spring.DampingRatioMediumBouncy), Spring.StiffnessMedium))
                }
            }
            LaunchedEffect(touching, autoSeconds) { onHeldChange(touching && autoSeconds > 0) }
            LaunchedEffect(autoSeconds, current.article.id, touching, busy) {
                if (autoSeconds <= 0) {
                    countdown.snapTo(0f)
                    onAutoProgress(0f)
                } else if (!touching && !busy) {
                    onAutoProgress(countdown.value)
                    val remaining =
                        ((1f - countdown.value) * autoSeconds * 1000).toInt().coerceAtLeast(1)
                    countdown.animateTo(1f, tween(remaining, easing = LinearEasing)) {
                        onAutoProgress(value)
                    }
                    trigger(autoAction)
                }
            }

            val progress =
                (hypot(dragX.value / thresholdX, dragY.value / thresholdY)).coerceIn(0f, 1f)
            val pending = actionFor(dragX.value, dragY.value)

            // The colored hint follows the drag from the very first pixel: the direction is the
            // dominant axis, and the strength is how far along it you are, eased (smoothstep) so it
            // fades in gently instead of jumping in when you move slowly.
            val fx = abs(dragX.value) / thresholdX
            val fy = abs(dragY.value) / thresholdY
            val strength = maxOf(fx, fy).coerceIn(0f, 1f)
            val hintAction: TriageAction? =
                when {
                    strength < 0.01f -> null
                    fx >= fy -> if (dragX.value > 0) TriageAction.Read else TriageAction.Save
                    else -> if (dragY.value < 0) TriageAction.Open else TriageAction.Skip
                }
            val hintAlpha = strength * strength * (3f - 2f * strength)

            // A light tick as the drag passes the point where letting go would act.
            LaunchedEffect(pending) {
                if (pending != null && !busy) {
                    haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                }
            }

            Column(modifier = Modifier.fillMaxSize()) {
                // Above the buttons below it, so a card dragged down passes over them, not under.
                Box(modifier = Modifier.weight(1f).fillMaxWidth().zIndex(1f)) {
                    // Lede (9 Dec, Yalantis Koloda): the Deck look in Advanced settings → Motion.
                    val deck = MotionExtras.deck == TriageDeck.Deck
                    // Lede (12 Dec fixes): at rest the Deck is visibly a stack: the cards are drawn a little shorter
                    // and the next card and one blank card peek out below the top one, each narrower and lower,
                    // scaled from their bottom edge so the peek shows. They move up one place as you drag.
                    // E-ink: the blank card is a plain ink outline.
                    val deckRoom = if (deck && next != null) Modifier.padding(bottom = DECK_PEEK * 2) else Modifier
                    if (deck && next != null) {
                        val paperDeck = BriefStyle.paper
                        for (k in 1 downTo 1) {
                            Surface(
                                shape = RoundedCornerShape(CARD_CORNER),
                                color = if (paperDeck) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = if (paperDeck) BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface) else null,
                                shadowElevation = if (paperDeck) 0.dp else 2.dp,
                                modifier = Modifier.fillMaxSize().then(deckRoom).graphicsLayer {
                                    transformOrigin = TransformOrigin(0.5f, 1f)
                                    val s = 1f - 0.06f * (k + 1) + 0.06f * progress
                                    scaleX = s
                                    scaleY = s
                                    translationY = (k + 1 - progress) * DECK_PEEK.toPx()
                                    if (!paperDeck) alpha = 1f - 0.2f * k + 0.2f * progress
                                },
                            ) {}
                        }
                    }
                    val backModifier =
                        Modifier.fillMaxSize().then(deckRoom).graphicsLayer {
                            // The next card waits behind and grows as you drag.
                            if (deck) {
                                transformOrigin = TransformOrigin(0.5f, 1f)
                                val s = 0.94f + 0.06f * progress
                                scaleX = s
                                scaleY = s
                                translationY = (1f - progress) * DECK_PEEK.toPx()
                            } else {
                                val s = 0.93f + 0.07f * progress
                                scaleX = s
                                scaleY = s
                                translationY = (1f - progress) * 16.dp.toPx()
                            }
                        }
                    val frontModifier =
                        Modifier.fillMaxSize().then(deckRoom)
                            .graphicsLayer {
                                translationX = dragX.value
                                translationY = dragY.value
                                rotationZ = (dragX.value / widthPx) * 12f
                                // Lede (Koloda): in the Deck look the card tilts from a point below it, like a card in hand.
                                if (deck) transformOrigin = TransformOrigin(0.5f, 1.4f)
                                // Sinks a little while held for a summary.
                                val press = 1f - 0.04f * charge.value
                                scaleX = press
                                scaleY = press
                            }
                            // Holding the card (without moving it) pauses auto-advance.
                            .pointerInput(current.article.id + "hold") {
                                detectTapGestures(
                                    onPress = {
                                        held = true
                                        tryAwaitRelease()
                                        held = false
                                    },
                                    // Holding still for a moment: a short AI summary on the card.
                                    onLongPress = {
                                        if (!busy && summaries[current.article.id] == null) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            summaries.request(current, scope)
                                        }
                                    },
                                    // A tap on a summarised card: back to its own description,
                                    // and another tap shows the summary again.
                                    onTap = {
                                        if (summaries.toggle(current.article.id)) {
                                            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                        }
                                    },
                                )
                            }
                            .pointerInput(current.article.id) {
                                detectDragGestures(
                                    onDragStart = { dragging = true },
                                    onDragEnd = {
                                        dragging = false
                                        if (!busy) {
                                            busy = true
                                            scope.launch {
                                                settle(actionFor(dragX.value, dragY.value))
                                                busy = false
                                            }
                                        }
                                    },
                                    onDragCancel = {
                                        dragging = false
                                        scope.launch { settle(null) }
                                    },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        if (!busy) {
                                            scope.launch {
                                                dragX.snapTo(dragX.value + amount.x)
                                                dragY.snapTo(dragY.value + amount.y)
                                            }
                                        }
                                    },
                                )
                            }

                    // Back to front, each card keyed by its article. When the next card becomes the
                    // front card it keeps its composition, so its image is already loaded and the
                    // previous card's image can't flash on it.
                    listOfNotNull(next, current).forEach { card ->
                        val isFront = card.article.id == current.article.id
                        key(card.article.id) {
                            TriageCard(
                                article = card,
                                overlay = if (isFront) hintAction else null,
                                overlayAlpha = if (isFront) hintAlpha else 0f,
                                summary = summaries.shown(card.article.id),
                                hasHiddenSummary =
                                    summaries[card.article.id] != null &&
                                        summaries.shown(card.article.id) == null,
                                onOpenAiSettings = openAiSettings,
                                modifier =
                                    if (isFront) {
                                        frontModifier.aiGlow(
                                            summaries.shown(card.article.id),
                                            CARD_CORNER,
                                            charging = held && !dragging && currentSummary == null,
                                            charge = { charge.value },
                                        )
                                    } else backModifier,
                            )
                        }
                    }
                }

                // Lede (owner, 12 Dec): the buttons are one dock (glass when glass is on): Save, Skip,
                // Open, Read (the only filled one, biggest), and Undo.
                Box(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp), contentAlignment = Alignment.Center) {
                GlassOrSurface(
                    shape = RoundedCornerShape(if (BriefStyle.paper) Corner.Card else 36.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    enabled = BriefGlass.fabGlass,
                ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ActionButton(
                        icon = Icons.Rounded.Star,
                        label = stringResource(R.string.triage_save),
                        container = MaterialTheme.colorScheme.surfaceContainerHighest,
                        content = MaterialTheme.colorScheme.onSurfaceVariant,
                    ) {
                        trigger(TriageAction.Save)
                    }
                    ActionButton(
                        icon = Icons.Outlined.SkipNext,
                        label = stringResource(R.string.triage_skip),
                        container = MaterialTheme.colorScheme.surfaceContainerHighest,
                        content = MaterialTheme.colorScheme.onSurfaceVariant,
                    ) {
                        trigger(TriageAction.Skip)
                    }
                    ActionButton(
                        icon = Icons.Outlined.OpenInBrowser,
                        label = stringResource(R.string.triage_open),
                        container = MaterialTheme.colorScheme.surfaceContainerHighest,
                        content = MaterialTheme.colorScheme.onSurfaceVariant,
                    ) {
                        trigger(TriageAction.Open)
                    }
                    ActionButton(
                        icon = Icons.Outlined.Check,
                        label = stringResource(R.string.triage_read),
                        container = MaterialTheme.colorScheme.primary,
                        content = MaterialTheme.colorScheme.onPrimary,
                        big = true,
                    ) {
                        trigger(TriageAction.Read)
                    }
                    ActionButton(
                        icon = Icons.AutoMirrored.Outlined.Undo,
                        label = stringResource(R.string.triage_undo),
                        container = Color.Transparent,
                        content = MaterialTheme.colorScheme.onSurfaceVariant,
                        enabled = undoEnabled,
                        onClick = onUndo,
                    )
                }
                }
                }
            }
        }
    }
}

@Composable
private fun ActionButton(
    icon: ImageVector,
    label: String,
    container: Color,
    content: Color,
    big: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    // Pressed, the circle squeezes into a rounded square and springs back, a little past round,
    // when let go: the same Expressive press as the back and top-bar buttons.
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val size = if (big) 64.dp else 48.dp // Lede (12 Dec): sized for the dock
    val bounce = spring<Float>(dampingRatio = LedeMotion.bounce(0.45f), stiffness = Spring.StiffnessMediumLow)
    val roundness by animateFloatAsState(if (pressed) 0.55f else 1f, bounce, label = "press shape")
    val squeeze by animateFloatAsState(if (pressed && !BriefStyle.paper) 0.94f else 1f, bounce, label = "press size") // Lede (polish 12)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        FilledIconButton(
            onClick = onClick,
            enabled = enabled,
            interactionSource = interaction,
            // Corner as a share of half the size: 1 is a circle, lower is a squarer shape. The
            // spring lets it overshoot a little on the way back.
            shape = RoundedCornerShape(size / 2 * roundness.coerceIn(0.3f, 1f)),
            modifier =
                Modifier.size(size).graphicsLayer {
                    scaleX = squeeze
                    scaleY = squeeze
                },
            colors =
                IconButtonDefaults.filledIconButtonColors(
                    containerColor = container,
                    contentColor = content,
                ),
        ) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(if (big) 30.dp else 22.dp))
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.clearAndSetSemantics {}, // Lede (25 Dec): the button above has said it
        )
    }
}
