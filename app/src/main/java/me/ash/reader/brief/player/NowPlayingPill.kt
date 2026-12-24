package me.ash.reader.brief.player

import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Forward30
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Replay30
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.ButtonDefaults
import me.ash.reader.brief.ui.FilledTonalButton // Brief You
import me.ash.reader.brief.ui.OutlinedButton // Brief You
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.toPath
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.launch
import me.ash.reader.R
import me.ash.reader.brief.media.ArticleExtras
import me.ash.reader.brief.media.ArticleMedia
import me.ash.reader.brief.media.PlaybackPosition
import me.ash.reader.brief.readaloud.TextToSpeechManager
import me.ash.reader.brief.readaloud.readProgress
import me.ash.reader.brief.ui.rememberPressFeel
import me.ash.reader.ui.component.base.RYAsyncImage
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.unit.IntOffset
import me.ash.reader.brief.media.PodcastExtrasRow
import me.ash.reader.brief.motion.FillText
import me.ash.reader.brief.motion.PlayingBars
import me.ash.reader.brief.motion.SheetDepth
import me.ash.reader.brief.ui.BriefCircularProgress
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.LedeDuration
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle
import me.ash.reader.brief.ui.style.LedeMotion

// Lede (owner, 24 Dec, pick 19): moved here, unchanged, from PlayerUi.kt, which had grown to 1072 lines.

/** The sleep timer sheet (from the moon): off, 15 to 60 minutes, or the end of the episode. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepTimerSheet(onDismiss: () -> Unit) {
    // Picture-in-picture shows only the video: the sheet (its own window) closes.
    LaunchedEffect(VideoWindow.inPip) { if (VideoWindow.inPip) onDismiss() }
    val haptic = LocalHapticFeedback.current
    val s by BriefPlayer.state.collectAsState()
    SheetDepth.Track() // Lede (8 Dec motion batch): the page steps back
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = me.ash.reader.brief.ui.rememberFullSheetState()) {
        // The app's sheet design: title, divider, then the choices.
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).navigationBarsPadding().padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(stringResource(R.string.player_sleep_timer), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(bottom = 6.dp))
            val options =
                listOf(
                    0 to stringResource(R.string.player_sleep_off),
                    15 to stringResource(R.string.player_minutes, 15),
                    30 to stringResource(R.string.player_minutes, 30),
                    45 to stringResource(R.string.player_minutes, 45),
                    60 to stringResource(R.string.player_hour),
                    -1 to stringResource(R.string.player_end_of_episode),
                )
            val selected =
                when (val sleep = s.sleep) {
                    BriefPlayer.Sleep.Off -> 0
                    BriefPlayer.Sleep.EndOfEpisode -> -1
                    is BriefPlayer.Sleep.Minutes -> sleep.minutes
                }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                options.chunked(3).forEachIndexed { row, items ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items.forEachIndexed { col, (minutes, label) ->
                            val outer = 26.dp
                            val inner = 10.dp
                            val shape =
                                RoundedCornerShape(
                                    topStart = if (row == 0 && col == 0) outer else inner,
                                    topEnd = if (row == 0 && col == 2) outer else inner,
                                    bottomStart = if (row == 1 && col == 0) outer else inner,
                                    bottomEnd = if (row == 1 && col == 2) outer else inner,
                                )
                            val on = minutes == selected
                            val scheme = MaterialTheme.colorScheme
                            val transition = updateTransition(on, label = "sleep option")
                            val container by transition.animateColor(label = "container") { if (it) scheme.primary else scheme.secondaryContainer }
                            val content by transition.animateColor(label = "content") { if (it) scheme.onPrimary else scheme.onSecondaryContainer }
                            val press = rememberPressFeel(rest = 0.dp, held = 0.dp, squeezeTo = 0.94f)
                            Surface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                                    BriefPlayer.setSleep(minutes)
                                },
                                shape = shape,
                                color = container,
                                contentColor = content,
                                interactionSource = press.interaction,
                                modifier = with(press) { Modifier.weight(1f).height(52.dp).squeeze() },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = if (on) FontWeight.Bold else FontWeight.SemiBold, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
            val sleep = s.sleep
            AnimatedVisibility(visible = sleep is BriefPlayer.Sleep.Minutes) {
                val endsAt = (sleep as? BriefPlayer.Sleep.Minutes)?.endsAt ?: 0L
                val left by produceState(endsAt - System.currentTimeMillis(), endsAt) {
                    while (true) {
                        value = endsAt - System.currentTimeMillis()
                        kotlinx.coroutines.delay(1_000)
                    }
                }
                Text(
                    stringResource(R.string.player_sleep_left, formatTime(left)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** What the pill shows (kept while it slides away after its close button). */
private data class PillContent(
    val episode: Boolean,
    val feedName: String? = null,
    val feedIcon: String? = null,
    val video: Boolean = false,
    val title: String,
    val line: String,
    val artwork: String?,
    val progress: Float,
    val playing: Boolean,
)

/**
 * The "now playing" pill above the bottom bar (on Feeds and the article lists): the episode's
 * picture with its progress as a ring, title and time left, and play/pause. While playing it
 * takes the softer accent colour (Twine's chip). Tap: the full controls. Read aloud shows here the
 * same way while it reads (with its sound-wave icon).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NowPlayingPill(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val s by BriefPlayer.state.collectAsState()
    val tts = remember { runCatching { EntryPointAccessors.fromApplication(context.applicationContext, BriefPlayer.Deps::class.java).tts() }.getOrNull() }
    val ttsState = tts?.stateFlow?.collectAsState()?.value
    val reading = ttsState is TextToSpeechManager.State.Reading || ttsState is TextToSpeechManager.State.Paused
    val now = s.now
    var sheet by remember { mutableStateOf(false) }
    val showEpisode = now != null && (s.isPlaying || !reading || ttsState !is TextToSpeechManager.State.Reading)
    val live =
        when {
            showEpisode ->
                PillContent(
                    episode = true,
                    title = now.title,
                    line =
                        if (s.error) stringResource(if (now.isVideo) R.string.player_error_video else R.string.player_error_episode)
                        else if (s.durationMs > 0) stringResource(R.string.player_feed_left, now.feedName, formatTime(s.durationMs - s.positionMs))
                        else now.feedName,
                    artwork = now.artwork,
                    feedName = now.feedName,
                    feedIcon = now.feedIcon,
                    video = now.isVideo,
                    progress = s.progress,
                    playing = s.isPlaying,
                )
            reading ->
                PillContent(
                    episode = false,
                    title = stringResource(R.string.player_reading_aloud, tts.title.orEmpty()),
                    line = stringResource(R.string.read_aloud),
                    artwork = null,
                    progress = ttsState.readProgress(),
                    playing = ttsState is TextToSpeechManager.State.Reading,
                )
            else -> null
        }
    // After the close button the pill slides down still showing what it showed.
    val last = remember { arrayOfNulls<PillContent>(1) }
    if (live != null) last[0] = live
    val c = live ?: last[0]?.copy(playing = false) ?: return

    val scheme = MaterialTheme.colorScheme
    val transition = updateTransition(c.playing, label = "now playing")
    val container by transition.animateColor(label = "container") { if (it) scheme.primaryContainer else scheme.surfaceContainerHighest }
    val onContainer by transition.animateColor(label = "content") { if (it) scheme.onPrimaryContainer else scheme.onSurface }
    val ring by animateFloatAsState(c.progress, label = "ring")
    // Lede (from Brief You ab07398): swipe either way to close. A muted red "Close" is uncovered behind the
    // sliding pill, and a buzz marks the point where letting go closes it (stops, as the X did).
    val haptic = LocalHapticFeedback.current
    val dragScope = androidx.compose.runtime.rememberCoroutineScope()
    val dragX = remember { Animatable(0f) }
    var boxWidth by remember { mutableStateOf(0) }
    var armed by remember { mutableStateOf(false) }
    LaunchedEffect(live != null) { if (live != null) { dragX.snapTo(0f); armed = false } }
    val dismissAt = boxWidth / 3f
    Box(
        modifier = modifier.widthIn(max = 360.dp).fillMaxWidth().padding(horizontal = 24.dp)
            .onSizeChanged { boxWidth = it.width }
            .pointerInput(live != null) {
                if (live == null) return@pointerInput
                detectHorizontalDragGestures(
                    onDragEnd = {
                        val past = kotlin.math.abs(dragX.value) > dismissAt
                        dragScope.launch {
                            if (past) {
                                val dir = if (dragX.value > 0) 1f else -1f
                                if (c.episode) BriefPlayer.stop() else tts?.stop()
                                dragX.animateTo(dir * boxWidth * 1.1f, androidx.compose.animation.core.tween(LedeDuration.Quick))
                            } else {
                                dragX.animateTo(0f, androidx.compose.animation.core.spring(dampingRatio = LedeMotion.bounce(0.8f), stiffness = 500f)) // Lede (polish 10): no bounce in Classic and E-ink
                            }
                            armed = false
                        }
                    },
                    onDragCancel = { dragScope.launch { dragX.animateTo(0f); armed = false } },
                ) { change, delta ->
                    change.consume()
                    dragScope.launch { dragX.snapTo(dragX.value + delta) }
                    val nowPast = kotlin.math.abs(dragX.value + delta) > dismissAt
                    if (nowPast != armed) {
                        armed = nowPast
                        if (nowPast) haptic.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                    }
                }
            },
    ) {
    val toRight = dragX.value > 0f
    // Lede (owner, 24 Dec, mock-up pick A): Classic's play button is a rounded square, which sat badly in a pill's round
    // end. In Classic the bar takes Classic's corners; Expressive and E-ink are as they were.
    val pillShape: Shape = if (BriefStyle.design == DesignStyle.Classic && !BriefStyle.paper) RoundedCornerShape(Corner.Banner) else CircleShape
    val expressiveBar = BriefStyle.design == DesignStyle.Expressive && !BriefStyle.paper
    Row(
        modifier = Modifier.matchParentSize().clip(pillShape)
            .background(scheme.errorContainer.copy(alpha = if (dragX.value == 0f) 0f else 1f))
            .padding(horizontal = 22.dp),
        horizontalArrangement = if (toRight) Arrangement.Start else Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val fade = (kotlin.math.abs(dragX.value) / dismissAt.coerceAtLeast(1f)).coerceIn(0f, 1f)
        Row(
            Modifier.graphicsLayer { alpha = fade },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!toRight) Text(stringResource(R.string.close), style = MaterialTheme.typography.titleSmall, color = scheme.onErrorContainer)
            Icon(Icons.Outlined.Close, null, tint = scheme.onErrorContainer, modifier = Modifier.size(20.dp))
            if (toRight) Text(stringResource(R.string.close), style = MaterialTheme.typography.titleSmall, color = scheme.onErrorContainer)
        }
    }
    Surface(
        onClick = { if (c.episode && live != null) sheet = true },
        modifier = Modifier.fillMaxWidth().offset { IntOffset(dragX.value.toInt(), 0) },
        shape = pillShape,
        color = container,
        contentColor = onContainer,
        shadowElevation = 6.dp,
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.size(52.dp), contentAlignment = Alignment.Center) {
                BriefCircularProgress( // Lede: in the current look
                    progress = { ring },
                    modifier = Modifier.size(52.dp),
                    color = scheme.primary,
                    trackColor = onContainer.copy(alpha = 0.16f),
                    strokeWidth = 3.dp,
                )
                if (c.episode) {
                    Artwork(c.artwork, Modifier.size(40.dp), CircleShape, c.feedName, c.feedIcon, c.video)
                } else {
                    Box(
                        Modifier.size(40.dp).clip(CircleShape).background(scheme.secondaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Outlined.GraphicEq, null, tint = scheme.onSecondaryContainer, modifier = Modifier.size(20.dp))
                    }
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                // Lede (9 Dec, #32): the title fills with colour as it plays (#31: bars bounce beside the line).
                FillText(
                    c.title, progress = { ring }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
                    base = onContainer.copy(alpha = 0.62f), fill = onContainer,
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PlayingBars(c.playing, scheme.primary)
                    Text(
                        c.line,
                        style = MaterialTheme.typography.bodySmall,
                        color = onContainer.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            PlayButton(
                playing = c.playing,
                buffering = c.episode && s.buffering,
                onClick = {
                    if (live == null) return@PlayButton
                    if (c.episode) BriefPlayer.toggle(context)
                    else if (ttsState is TextToSpeechManager.State.Reading) tts.pause() else tts?.resume()
                },
                size = 48.dp,
                // Always on screen: turns for a few seconds after play, then settles.
                spinFor = 4_000,
                // Lede (owner, 24 Dec, mock-up pick 1: "the play button can be cookie shaped"): in Expressive the button is
                // the big player's cookie, paused too. While it plays it is drawn in the bar's text colour with the bar's
                // colour for its mark: it used to be the bar's own colour, so only the pause mark showed.
                cookieAlways = expressiveBar,
                playingColors = if (expressiveBar) scheme.onPrimaryContainer to scheme.primaryContainer else null,
            )
        }
    }
    } // Lede: the swipe-to-close box
    if (sheet && now != null) NowPlayingSheet(onDismiss = { sheet = false })
}

/**
 * The pill's full controls: the episode's picture (a video: the video itself, large, with
 * picture-in-picture and full screen on its corner), title, progress and the same buttons as the
 * article's card.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NowPlayingSheet(onDismiss: () -> Unit) {
    // Picture-in-picture shows only the video: the sheet (its own window) closes.
    LaunchedEffect(VideoWindow.inPip) { if (VideoWindow.inPip) onDismiss() }
    val context = LocalContext.current
    val s by BriefPlayer.state.collectAsState()
    val now = s.now ?: return
    // The video shows here while the sheet is open (it can only show in one place at a time).
    DisposableEffect(now.isVideo) {
        VideoWindow.inSheet = now.isVideo
        onDispose { VideoWindow.inSheet = false }
    }
    SheetDepth.Track() // Lede (8 Dec motion batch): the page steps back
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = me.ash.reader.brief.ui.rememberFullSheetState()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).navigationBarsPadding().padding(bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (now.isVideo) {
                VideoFrame(
                    now = now,
                    current = true,
                    showVideo = !VideoWindow.fullscreen && !VideoWindow.inPip,
                    duration = s.durationMs,
                    onPlay = { BriefPlayer.toggle(context) },
                    corner = 24.dp,
                )
            } else {
                // The picture grows a little while playing (with a bounce) and settles when paused.
                val art by animateFloatAsState(
                    if (s.isPlaying) 1f else 0.9f,
                    spring(dampingRatio = LedeMotion.bounce(Spring.DampingRatioMediumBouncy), stiffness = Spring.StiffnessLow),
                    label = "artwork",
                )
                Artwork(now.artwork, Modifier.size(180.dp).graphicsLayer { scaleX = art; scaleY = art }, RoundedCornerShape(if (BriefStyle.design == DesignStyle.Expressive && !BriefStyle.paper) 32.dp else Corner.Banner), now.feedName, now.feedIcon) // Lede (17 Dec): the style's corner
            }
            Spacer(Modifier.height(14.dp))
            Text(now.title, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            Text(now.feedName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(14.dp))
            if (s.error) {
                PlayError(video = now.isVideo, url = now.url, onRetry = { BriefPlayer.retry(context) })
            } else {
                SeekRow(position = s.positionMs, duration = s.durationMs, playing = s.isPlaying, enabled = s.durationMs > 0)
            }
            Spacer(Modifier.height(6.dp))
            MediaControls(
                current = true,
                playing = s.isPlaying,
                buffering = s.buffering,
                speed = s.speed,
                sleep = s.sleep,
                onPlay = { BriefPlayer.toggle(context) },
            )
            PodcastExtrasRow(now.articleId, s.positionMs) { BriefPlayer.seekTo(it) } // Lede (8 Dec): chapters and transcript
        }
    }
}
