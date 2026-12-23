package me.ash.reader.brief.ai

import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.flow.first

import androidx.compose.material3.toShape
import androidx.compose.material3.MaterialShapes
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material.icons.outlined.QuestionAnswer
import androidx.compose.material3.ripple
import androidx.compose.ui.graphics.Shape
import androidx.compose.foundation.layout.RowScope
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.ui.graphics.toArgb
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import me.ash.reader.brief.readaloud.ReadAloudSpeedSheet // Brief You
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.clickable
import me.ash.reader.brief.readaloud.openTtsSettings // Brief You
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.combinedClickable
import me.ash.reader.brief.readaloud.readProgress // Brief You
import me.ash.reader.brief.readaloud.ReadAloudRing // Brief You
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.LocalContentColor
import me.ash.reader.brief.ui.Button // Brief You
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import me.ash.reader.brief.ui.FilledTonalButton // Brief You
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import me.ash.reader.brief.ui.OutlinedButton // Brief You
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import me.ash.reader.R
import me.ash.reader.brief.ai.GemmaSummarizer
import me.ash.reader.brief.readaloud.TextToSpeechManager // Brief You
import me.ash.reader.infrastructure.preference.LocalReadingTextHorizontalPadding
import me.ash.reader.ui.component.scrollbar.drawVerticalScrollIndicator
import me.ash.reader.ui.ext.collectAsStateValue

/**
 * Bottom sheet that streams an on-device summary of one article, or a gist of a whole list.
 *
 * It looks like the app's other sheets (the sort sheet): a drag handle, a large title with a line
 * under it, then the content. The key points are a group of rounded tonal cards (Material 3
 * Expressive's connected list) that slide in one by one as they are written, and "Why it matters"
 * stands out in its own accent card. The actions sit at the bottom as a connected pair of buttons.
 *
 * The sheet opens at 70% of the screen height and keeps that size while the text is written; the
 * content scrolls inside it. Drag it down, press Back or tap outside to close it.
 *
 * @param requestKey changes when the thing being summarized changes (article id, filter).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SummarySheet(
    requestKey: Any,
    request: SummaryRequest,
    heading: String,
    onDismissRequest: () -> Unit,
    /** Lede: an AI action to run once the summary is written (Auto AI action). */
    autoAction: AiAction? = null,
    /** Lede: opened from the summary box's "Ask about it": full height, the question box open, the summary as plain text. */
    askFirst: Boolean = false,
    /** Lede (owner, 5 Dec, after Smart RSS): a whole page instead of a sheet, with Short / Detailed (the list's gist). */
    fullPage: Boolean = false,
    /** Lede (12 Dec): opens one article (The Lede's story list); null where the sheet cannot open articles. */
    onOpenArticle: ((String) -> Unit)? = null,
    viewModel: SummaryViewModel = hiltViewModel(key = "ai-summary"),
) {
    val context = LocalContext.current
    val state = viewModel.state.collectAsStateValue()
    val gistMarkedRead = viewModel.gistMarkedRead.collectAsStateValue()
    // Only this summary's reading: an article being read from its page shows as not reading here.
    val ttsAny = viewModel.textToSpeechManager.stateFlow.collectAsStateValue()
    val ttsState =
        if (
            ttsAny is TextToSpeechManager.State.Error ||
                viewModel.textToSpeechManager.sourceKey == viewModel.readKey
        ) ttsAny
        else TextToSpeechManager.State.Idle
    val sheetState = me.ash.reader.brief.ui.rememberFullSheetState()
    val isArticle = request is SummaryRequest.Article
    val asks = viewModel.asks.collectAsStateValue()
    var question by rememberSaveable(requestKey) { mutableStateOf("") }
    var showSpeedSheet by remember { mutableStateOf(false) }
    var askOpen by rememberSaveable(requestKey) { mutableStateOf(askFirst) }
    var summaryFolded by rememberSaveable(requestKey) { mutableStateOf(false) } // Lede: the plain summary, folded away
    // The media notification takes the colour of the page the sheet is on (the article's, from its
    // picture, on the reading page; the accent colour elsewhere).
    val pageAccent = MaterialTheme.colorScheme.primary.toArgb()
    if (showSpeedSheet) {
        val speed = viewModel.textToSpeechManager.speed.collectAsStateValue()
        ReadAloudSpeedSheet(
            speed = speed,
            onSpeed = { viewModel.textToSpeechManager.setSpeed(it) },
            onDismiss = { showSpeedSheet = false },
        )
    }

    LaunchedEffect(requestKey) {
        viewModel.start(request)
        // Lede: Auto AI action: once the summary is written, run the chosen action under it.
        if (autoAction != null && request is SummaryRequest.Article) {
            val end = viewModel.state.first { (it is SummaryUiState.Streaming && it.done) || it is SummaryUiState.Error || it is SummaryUiState.NeedsModel }
            if (end is SummaryUiState.Streaming) viewModel.runAction(autoAction)
        }
    }
    DisposableEffect(Unit) { onDispose { viewModel.stop() } }

    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri?.let(viewModel::importModel)
        }

    val sheetHeight = (me.ash.reader.brief.ui.adaptive.LocalLedeWindow.current.heightDp * (if (askFirst) 0.92f else 0.7f)) // Lede: full height when asking (adaptive UI: the window's height, not the screen's)
    // The same side padding as the reading page, so the summary lines up with the article text.
    val horizontalPadding = LocalReadingTextHorizontalPadding.current.dp.coerceAtLeast(16.dp)

    val gistDetailed = viewModel.gistDetailed.collectAsStateValue()
    GistContainer(fullPage, onDismissRequest, sheetState) {
        Column(
            modifier =
                (if (fullPage) Modifier.fillMaxSize().systemBarsPadding() else Modifier.fillMaxWidth().height(sheetHeight))
                    .padding(horizontal = horizontalPadding)
                    .navigationBarsPadding()
                    // Room for the keyboard while asking a question.
                    .imePadding()
        ) {
            if (fullPage) GistPageTop(
                text = (state as? SummaryUiState.Streaming)?.takeIf { it.done }?.text?.let(::ledeGistSpoken),
                heading = heading,
                onBack = onDismissRequest,
                onRegenerate = viewModel::regenerate,
            )
            // Header: like the sort sheet, a large title, a line about where it comes from, and
            // a divider.
            Text(
                text = heading,
                style = if (fullPage) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
            )
            val count =
                when (state) {
                    is SummaryUiState.Streaming -> state.articleCount
                    is SummaryUiState.Thinking -> state.articleCount
                    else -> null
                }
            Text(
                text =
                    if (count != null) pluralStringResource(R.plurals.ai_gist_based_on, count, count)
                    else when (val src = viewModel.source()) {
                        is AiSource.Online -> stringResource(R.string.ai_summary_online, src.name)
                        AiSource.OnDevice -> stringResource(R.string.ai_summary_on_device)
                        AiSource.None -> stringResource(R.string.ai_summary_no_engine)
                    },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (fullPage && request is SummaryRequest.Gist) {
                Spacer(Modifier.height(12.dp))
                me.ash.reader.brief.ui.JoinedChoices(count = 2, selected = if (gistDetailed) 1 else 0, onPick = { viewModel.setGistDetailed(it == 1) }) { i, on ->
                    me.ash.reader.brief.ui.JoinedLabel(if (i == 0) "Short" else "Detailed", on)
                }
            }
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(16.dp))

            val scrollState = rememberScrollState()
            // Keep the newest question and answer in view while it's written.
            LaunchedEffect(asks.size, asks.lastOrNull()?.answer?.length) {
                if (asks.isNotEmpty()) scrollState.animateScrollTo(scrollState.maxValue)
            }
            Column(
                modifier =
                    Modifier.weight(1f)
                        .fillMaxWidth()
                        // Scrolling the points never moves the sheet, even at the top or bottom of
                        // the list: only the handle and title above the divider drag it.
                        .nestedScroll(KeepScrollInside)
                        // The same scroll thumb as the reading page, also shown while text streams in.
                        .drawVerticalScrollIndicator(scrollState, showWhenContentChanges = true)
                        // Lede: the points fade out at the top and bottom edges instead of being cut off
                        // mid-card, and the scroll thumb gets its own gutter instead of covering the cards.
                        .graphicsLayer(compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen)
                        .drawWithContent {
                            drawContent()
                            val fade = 28.dp.toPx()
                            if (scrollState.value > 0) drawRect(
                                androidx.compose.ui.graphics.Brush.verticalGradient(0f to Color.Transparent, 1f to Color.Black, startY = 0f, endY = fade),
                                size = androidx.compose.ui.geometry.Size(size.width, fade),
                                blendMode = androidx.compose.ui.graphics.BlendMode.DstIn,
                            )
                            if (scrollState.canScrollForward) drawRect(
                                androidx.compose.ui.graphics.Brush.verticalGradient(0f to Color.Black, 1f to Color.Transparent, startY = size.height - fade, endY = size.height),
                                topLeft = androidx.compose.ui.geometry.Offset(0f, size.height - fade),
                                size = androidx.compose.ui.geometry.Size(size.width, fade),
                                blendMode = androidx.compose.ui.graphics.BlendMode.DstIn,
                            )
                        }
                        .verticalScroll(scrollState)
                        .padding(end = 12.dp)
            ) {
                // Lede (from Artifact): summary styles, one tap away above the summary.
                // Lede (owner, 12 Dec): the style chips follow the "Summary length and style" switch (off by default)
                SummaryBox.init(LocalContext.current)
                if (SummaryBox.showPill && request is SummaryRequest.Article && (state is SummaryUiState.Streaming || state is SummaryUiState.Thinking)) SummaryStyleChips(viewModel)
                when (state) {
                    SummaryUiState.NeedsModel -> {
                        Text(
                            stringResource(R.string.ai_summary_needs_model),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(Modifier.height(20.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedButton(
                                shapes = ButtonDefaults.shapes(),
                                onClick = {
                                    context.startActivity(
                                        Intent(
                                            Intent.ACTION_VIEW,
                                            GemmaSummarizer.MODEL_PAGE.toUri(),
                                        )
                                    )
                                },
                            ) {
                                Text(stringResource(R.string.ai_summary_get_model))
                            }
                            Button(
                                shapes = ButtonDefaults.shapes(),
                                onClick = { picker.launch(arrayOf("*/*")) },
                            ) {
                                Text(stringResource(R.string.ai_summary_choose_file))
                            }
                        }
                    }

                    is SummaryUiState.Importing -> {
                        Text(
                            stringResource(R.string.ai_summary_importing),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(Modifier.height(16.dp))
                        val progress = state.progress
                        if (progress != null) {
                            me.ash.reader.brief.ui.BriefLinearProgress(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else {
                            me.ash.reader.brief.ui.BriefLinearProgress(modifier = Modifier.fillMaxWidth())
                        }
                    }

                    // Loading: the Expressive shape-morphing indicator, centred, with a line under it.
                    is SummaryUiState.Thinking -> {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(top = 48.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            me.ash.reader.brief.ui.BriefLoading(modifier = Modifier.size(56.dp))
                            Spacer(Modifier.height(16.dp))
                            Text(
                                stringResource(R.string.ai_summary_thinking),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    is SummaryUiState.Streaming -> {
                        if (askFirst) { // Lede: the summary as plain text, as in the article's box, and it folds away
                            androidx.compose.material3.TextButton(onClick = { summaryFolded = !summaryFolded }, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                                Text(if (summaryFolded) "Summary ▸" else "Summary ▾", style = MaterialTheme.typography.titleSmall)
                            }
                            if (!summaryFolded) AiMarkdown(state.text, !state.done)
                        } else if (fullPage && gistDetailed && request is SummaryRequest.Gist) DetailedGist(state.text, !state.done) // Lede
                        else if (fullPage && request is SummaryRequest.Gist && parseLedeGist(state.text, !state.done) != null) // Lede (12 Dec): The Lede
                            LedeGist(
                                parseLedeGist(state.text, !state.done)!!, !state.done, viewModel.gistArticles, viewModel.source(), onOpenArticle,
                                // Lede (12 Dec): the Listen pill; the same reading as the bottom bar's Read aloud.
                                listen = LedeListen(
                                    reading = ttsState !is TextToSpeechManager.State.Idle && ttsState !is TextToSpeechManager.State.Error,
                                    paused = ttsState is TextToSpeechManager.State.Paused,
                                    onToggle = { viewModel.readAloud(ledeGistSpoken(state.text), heading, pageAccent) },
                                    onStop = { viewModel.stopReading() },
                                ),
                                markRead = LedeMarkRead(state.articleCount, gistMarkedRead, viewModel::markGistAsRead),
                            )
                        else
                        SummaryCards(text = if (isArticle) state.text else ledeGistSpoken(state.text), streaming = !state.done) // Lede (12 Dec): no "Articles:" lines in a gist shown as before
                        // Lede: your AI actions, under an article's finished summary
                        if (state.done && request is SummaryRequest.Article) AiActionButtons(viewModel)
                        // Ask this article: the questions and answers, under the summary.
                        if (asks.isNotEmpty()) {
                            Spacer(Modifier.height(16.dp))
                            AskConversation(asks)
                        }
                    }

                    // An error looks like the loading state: centred, a 56 dp mark, a line under it,
                    // then Try again.
                    is SummaryUiState.Error -> {
                        // Lede (owner, 23 Dec, seen on the phone): a story that is only a headline can't be summed
                        // up, but it can be asked about: the answer is read from the story's page, the other feeds
                        // and the web. It used to show the error alone, with no box to ask in.
                        if (state.canAsk && isArticle) {
                            Text(
                                "This story is only a headline here, so there is no summary. You can still ask about it: the answer is read from the story's page, your other feeds and the web, as chosen below.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 16.dp),
                            )
                            if (asks.isNotEmpty()) {
                                Spacer(Modifier.height(16.dp))
                                AskConversation(asks)
                            }
                        } else
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(top = 48.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier =
                                    Modifier.size(56.dp)
                                        .background(MaterialTheme.colorScheme.errorContainer, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Outlined.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                            Spacer(Modifier.height(16.dp))
                            Text(
                                state.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 24.dp),
                            )
                            Spacer(Modifier.height(20.dp))
                            Button(shapes = ButtonDefaults.shapes(), onClick = viewModel::retry) {
                                Text(stringResource(R.string.ai_summary_retry))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }

            // Actions at the bottom, always in reach. They appear (disabled) as soon as the
            // summary starts, so nothing shifts when it is finished.
            val streaming = state as? SummaryUiState.Streaming
            val done = streaming?.done == true
            val actionCount =
                streaming?.articleCount ?: (state as? SummaryUiState.Thinking)?.articleCount
            // Lede (12 Dec fixes): The Lede layout keeps its own quiet Mark read (after the stories) and its
            // Listen pill, so the pinned button and the bottom bar's Read aloud are left out for it.
            val ledeLayout = !askFirst && fullPage && !gistDetailed && request is SummaryRequest.Gist &&
                streaming != null && parseLedeGist(streaming.text, !streaming.done) != null
            // The buttons don't drag the sheet either (only the handle and title above the divider).
            val askOnly = isArticle && (state as? SummaryUiState.Error)?.canAsk == true // Lede (23 Dec): no summary, the question box alone
            if (streaming != null || state is SummaryUiState.Thinking || askOnly) Column(
                modifier =
                    Modifier.pointerInput(Unit) {
                        detectVerticalDragGestures { change, _ -> change.consume() }
                    }
            ) {
                // A small gap between the points and the buttons, so the points don't run
                // straight into them as they scroll.
                Spacer(Modifier.height(12.dp))
                // Ask: the middle button slides the box up from behind the buttons.
                AnimatedVisibility(
                    visible = (askOpen && done) || askOnly,
                    enter =
                        expandVertically(expandFrom = Alignment.Bottom) +
                            slideInVertically(initialOffsetY = { it }) +
                            fadeIn(),
                    exit = shrinkVertically(shrinkTowards = Alignment.Bottom) + fadeOut(),
                ) { Column {
                    val asking = asks.lastOrNull()?.done == false
                    val send = {
                        if (question.isNotBlank() && !asking) {
                            viewModel.ask(question)
                            question = ""
                        }
                    }
                    val focus = remember { FocusRequester() }
                    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
                    // Lede (owner, 23 Dec): what the answer is read from: the article, the feeds too, or the web as well.
                    if (isArticle) AskReachChips(Modifier.padding(bottom = 6.dp))
                    OutlinedTextField(
                        value = question,
                        onValueChange = { question = it },
                        modifier = Modifier.fillMaxWidth().focusRequester(focus),
                        placeholder = {
                            Text(
                                stringResource(
                                    if (isArticle) R.string.ai_ask_hint else R.string.ai_ask_hint_gist
                                )
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(me.ash.reader.brief.ui.Corner.Tile),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { send() }),
                        trailingIcon = {
                            IconButton(onClick = send, enabled = question.isNotBlank() && !asking) {
                                Icon(
                                    Icons.AutoMirrored.Outlined.Send,
                                    contentDescription = stringResource(R.string.ai_ask_send),
                                )
                            }
                        },
                    )
                    Spacer(Modifier.height(10.dp))
                } }
                if (!isArticle && actionCount != null && !ledeLayout) {
                    val marked = gistMarkedRead
                    Button(
                        shapes = ButtonDefaults.shapes(),
                        onClick = viewModel::markGistAsRead,
                        enabled = done && marked == null,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                    ) {
                        Icon(
                            Icons.Outlined.DoneAll,
                            contentDescription = null,
                            modifier = Modifier.size(ButtonDefaults.IconSize),
                        )
                        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                        Text(
                            if (marked == null)
                                pluralStringResource(
                                    R.plurals.ai_gist_mark_read,
                                    actionCount,
                                    actionCount,
                                )
                            else pluralStringResource(R.plurals.ai_gist_marked_read, marked, marked)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                }
                // Three connected buttons, round on the outside: Regenerate, Ask, Read aloud. Like
                // the main page's top-right group, the one you press widens and the others make
                // room.
                val reading =
                    ttsState !is TextToSpeechManager.State.Idle &&
                        ttsState !is TextToSpeechManager.State.Error
                val paused = ttsState is TextToSpeechManager.State.Paused
                val haptic = LocalHapticFeedback.current
                val interactions = remember { List(3) { MutableInteractionSource() } }
                val pressedIndex = interactions.map { it.collectIsPressedAsState().value }.indexOf(true)
                val spatial = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
                if (askOnly) Spacer(Modifier.height(6.dp)) // Lede (23 Dec): nothing to write again or read aloud
                if (!askOnly) Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    @Composable
                    fun weightOf(index: Int): Float =
                        animateFloatAsState(
                            when {
                                pressedIndex < 0 -> 1f
                                index == pressedIndex -> 1f + PressedGrow
                                else -> 1f - PressedGrow / 2f
                            },
                            spatial,
                            label = "segment",
                        ).value
                    SheetSegment(
                        modifier = Modifier.weight(weightOf(0) * 1.25f), // Lede: the longest label
                        shape = RoundedCornerShape(50, 8, 8, 50),
                        enabled = done,
                        interaction = interactions[0],
                        onClick = viewModel::regenerate,
                    ) {
                        Icon(
                            Icons.Outlined.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(ButtonDefaults.IconSize),
                        )
                        Spacer(Modifier.width(6.dp))
                        SegmentLabel(stringResource(R.string.ai_summary_regenerate))
                    }
                    SheetSegment(
                        modifier = Modifier.weight(weightOf(1)),
                        shape = if (ledeLayout) RoundedCornerShape(8, 50, 50, 8) else RoundedCornerShape(8, 8, 8, 8),
                        enabled = done,
                        selected = askOpen,
                        interaction = interactions[1],
                        onClick = { askOpen = !askOpen },
                    ) {
                        Icon(
                            Icons.Outlined.QuestionAnswer,
                            contentDescription = null,
                            modifier = Modifier.size(ButtonDefaults.IconSize),
                        )
                        Spacer(Modifier.width(6.dp))
                        SegmentLabel(stringResource(R.string.ai_ask_send))
                    }
                    // Read aloud: tap to start, then tap to pause or play. Long press: the speech
                    // settings before it starts, the speed while reading, stop while paused.
                    // While reading, a wavy ring shows how far it has got (like the reading bar).
                    if (!ledeLayout) SheetSegment(
                        modifier = Modifier.weight(weightOf(2)),
                        shape = RoundedCornerShape(8, 50, 50, 8),
                        enabled = done,
                        interaction = interactions[2],
                        onClick = {
                            streaming?.let { viewModel.readAloud(if (isArticle) it.text else ledeGistSpoken(it.text), heading, pageAccent) } // Lede (12 Dec): The Lede's opening and stories, without the article numbers
                        },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            when {
                                !reading -> context.openTtsSettings()
                                paused -> viewModel.stopReading()
                                else -> showSpeedSheet = true
                            }
                        },
                    ) {
                        if (reading) {
                            Box(modifier = Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                                ReadAloudRing(
                                    progress = ttsState.readProgress(),
                                    playing = !paused,
                                    modifier = Modifier.size(28.dp),
                                )
                                Icon(
                                    if (paused) Icons.Outlined.PlayArrow else Icons.Outlined.Pause,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        } else {
                            Icon(
                                Icons.Outlined.Headphones,
                                contentDescription = null,
                                modifier = Modifier.size(ButtonDefaults.IconSize),
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        SegmentLabel(
                            stringResource(
                                when {
                                    !reading -> R.string.ai_read_aloud
                                    paused -> R.string.read_aloud_play
                                    else -> R.string.read_aloud_pause
                                }
                            )
                        )
                    }
                }
            }
        }
    }
}

/** Lede: the gist as a sheet, or as a whole page (owner, 5 Dec). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GistContainer(
    fullPage: Boolean,
    onDismissRequest: () -> Unit,
    sheetState: androidx.compose.material3.SheetState,
    content: @Composable () -> Unit,
) {
    if (!fullPage) {
        me.ash.reader.brief.motion.SheetDepth.Track() // Lede (8 Dec motion batch): the page steps back
        ModalBottomSheet(onDismissRequest = onDismissRequest, sheetState = sheetState) { content() } // Lede (owner, 9 Dec): the plain slide-up, no circle reveal
        return
    }
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismissRequest,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        androidx.compose.material3.Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { content() }
    }
}

/** Lede (12 Dec): what The Lede's Listen pill shows and does: the summary's own read-aloud state and actions. */
/** Lede (12 Dec fixes): The Lede's quiet Mark read after its stories: how many, how many were marked, the action. */
private class LedeMarkRead(val count: Int?, val marked: Int?, val onMark: () -> Unit)

private class LedeListen(val reading: Boolean, val paused: Boolean, val onToggle: () -> Unit, val onStop: () -> Unit)

/**
 * Lede (12 Dec): a small Listen pill in The Lede's label line. Tap to start reading the gist aloud (the same
 * path as the bottom bar's Read aloud), then to pause or play; while reading, a stop button sits beside it.
 * Tonal in the colour looks; outlined in ink in E-ink.
 */
@Composable
private fun ListenPill(listen: LedeListen) {
    val scheme = MaterialTheme.colorScheme
    val paper = me.ash.reader.brief.ui.style.BriefStyle.paper
    val shape = if (paper) RoundedCornerShape(4.dp) else CircleShape
    val fill = if (paper) Color.Transparent else scheme.secondaryContainer
    val content = if (paper) scheme.onSurface else scheme.onSecondaryContainer
    val border = if (paper) androidx.compose.foundation.BorderStroke(1.dp, scheme.onSurface) else null
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(onClick = listen.onToggle, shape = shape, color = fill, contentColor = content, border = border) {
            Row(Modifier.padding(start = 10.dp, end = 12.dp, top = 5.dp, bottom = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (listen.reading && !listen.paused) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    when {
                        !listen.reading -> "Listen"
                        listen.paused -> "Play"
                        else -> "Pause"
                    },
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
        if (listen.reading) Surface(onClick = listen.onStop, shape = shape, color = fill, contentColor = content, border = border) {
            Icon(Icons.Outlined.Stop, contentDescription = "Stop reading", modifier = Modifier.padding(5.dp).size(18.dp))
        }
    }
}

/** Lede: the full page's top row: back, then copy, share and write again. */
@Composable
private fun GistPageTop(text: String?, heading: String, onBack: () -> Unit, onRegenerate: () -> Unit) {
    val context = LocalContext.current
    Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        androidx.compose.material3.FilledTonalIconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.back))
        }
        Spacer(Modifier.weight(1f))
        androidx.compose.material3.FilledTonalIconButton(enabled = text != null, onClick = {
            val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
            cm.setPrimaryClip(android.content.ClipData.newPlainText(heading, "$heading\n\n$text"))
        }) { Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy") }
        Spacer(Modifier.width(6.dp))
        androidx.compose.material3.FilledTonalIconButton(enabled = text != null, onClick = {
            val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "$heading\n\n$text")
            context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }) { Icon(Icons.Outlined.Share, contentDescription = "Share") }
        Spacer(Modifier.width(6.dp))
        androidx.compose.material3.FilledTonalIconButton(enabled = text != null, onClick = onRegenerate) {
            Icon(Icons.Outlined.Refresh, contentDescription = stringResource(R.string.ai_summary_regenerate))
        }
    }
}

/** Lede: the Detailed gist: an overview, then a card per topic ("## ") with its articles and where they differ. */
@Composable
private fun DetailedGist(text: String, streaming: Boolean) {
    class Topic(val title: String, val lines: MutableList<String> = mutableListOf())
    val (overview, topics) = remember(text) {
        val intro = mutableListOf<String>()
        val list = mutableListOf<Topic>()
        text.lines().map { it.trim() }.filter { it.isNotEmpty() }.forEach { line ->
            val head = Regex("""^#{1,4}\s*\**(.+?)\**$""").matchEntire(line)
            when {
                head != null -> list += Topic(head.groupValues[1])
                list.isEmpty() -> intro += line
                else -> list.last().lines += line
            }
        }
        intro.joinToString("\n") to list
    }
    val scheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (overview.isNotBlank()) AiMarkdown(overview + if (streaming && topics.isEmpty()) " ▍" else "", style = MaterialTheme.typography.bodyLarge)
        topics.forEachIndexed { i, t ->
            val last = streaming && i == topics.lastIndex
            androidx.compose.material3.Surface(shape = RoundedCornerShape(18.dp), color = scheme.surfaceContainer) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Text(t.title, style = MaterialTheme.typography.titleSmall, color = scheme.primary, fontWeight = FontWeight.Bold)
                    val differ = t.lines.firstOrNull { it.lowercase().trimStart('*').startsWith("where they agree") }
                    val body = t.lines.filter { it != differ }
                    if (body.isNotEmpty()) AiMarkdown(body.joinToString("\n") + if (last && differ == null) " ▍" else "", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
                    if (differ != null) {
                        HorizontalDivider(color = scheme.outlineVariant, modifier = Modifier.padding(vertical = 8.dp))
                        AiMarkdown(differ + if (last) " ▍" else "", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

/** Lede (12 Dec): one story of The Lede: its sentences and the gist's article numbers (1-based) it used. */
internal class LedeStory(val text: String, val articles: List<Int>)

/** Lede (12 Dec): The Lede, read from the gist: an opening sentence, then the numbered stories. */
internal class LedeGistParts(val opening: String, val stories: List<LedeStory>)

private val LedeStoryLine = Regex("""^\**(\d{1,2})[.)]\**\s+(.*)$""")
private val LedeArticlesLine = Regex("""^[-•*\s]*\**\s*(articles?|sources?)\s*\**\s*:\s*\**\s*(.*)$""", RegexOption.IGNORE_CASE)

/**
 * Lede (12 Dec): The Lede's parts, or null when the text is not in its layout (a custom gist prompt, or
 * a model that answered otherwise), so the sheet shows it as before. While [streaming], the opening alone
 * is enough; finished, at least one story must name its articles.
 */
internal fun parseLedeGist(text: String, streaming: Boolean): LedeGistParts? {
    val opening = mutableListOf<String>()
    class S(val text: MutableList<String>, val articles: MutableList<Int> = mutableListOf())
    val stories = mutableListOf<S>()
    for (raw in text.lines()) {
        val line = raw.trim()
        if (line.isEmpty()) continue
        val story = LedeStoryLine.matchEntire(line)
        val arts = LedeArticlesLine.matchEntire(line)
        when {
            arts != null && stories.isNotEmpty() -> stories.last().articles += Regex("""\d+""").findAll(arts.groupValues[2]).map { it.value.toInt() }
            story != null -> stories += S(mutableListOf(story.groupValues[2]))
            stories.isEmpty() -> opening += line
            else -> stories.last().text += line
        }
    }
    if (opening.isEmpty() && stories.isEmpty()) return null
    if (!streaming && (stories.isEmpty() || stories.none { it.articles.isNotEmpty() })) return null
    if (opening.any { it.startsWith("•") || it.startsWith("- ") || it.startsWith("#") }) return null // the old bullet layout
    return LedeGistParts(opening.joinToString(" "), stories.map { LedeStory(it.text.joinToString(" "), it.articles.distinct()) })
}

/** Lede (12 Dec): what Read aloud says for a gist in The Lede's layout: no article numbers. */
internal fun ledeGistSpoken(text: String): String =
    text.lines().filter { LedeArticlesLine.matchEntire(it.trim()) == null }.joinToString("\n")

/**
 * Lede (owner, 12 Dec): "The Lede": a small label, the opening sentence as a serif headline, then the
 * stories as joined cards, each with its feeds' icons overlapping and how many articles it draws on.
 * Tapping a story lists those articles; tapping one opens it.
 */
@Composable
private fun LedeGist(parts: LedeGistParts, streaming: Boolean, items: List<GistItem>, source: AiSource, onOpenArticle: ((String) -> Unit)?, listen: LedeListen? = null, markRead: LedeMarkRead? = null) {
    val scheme = MaterialTheme.colorScheme
    val paper = me.ash.reader.brief.ui.style.BriefStyle.paper
    var openStory by remember { mutableStateOf<LedeStory?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        val where = when (source) {
            is AiSource.Online -> "ONLINE"
            AiSource.OnDevice -> "ON DEVICE"
            AiSource.None -> null
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                listOfNotNull("THE LEDE", "${items.size} UNREAD", where).joinToString(" · "),
                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.2.sp),
                fontWeight = FontWeight.SemiBold,
                color = if (paper) scheme.onSurface else scheme.primary,
                modifier = Modifier.weight(1f),
            )
            // Lede (12 Dec): Listen, once the gist is written.
            if (listen != null && !streaming) ListenPill(listen)
        }
        if (parts.opening.isNotBlank()) Text(
            parts.opening + if (streaming && parts.stories.isEmpty()) " ▍" else "",
            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Serif, fontWeight = FontWeight.SemiBold),
            color = scheme.onSurface,
        )
        Column(verticalArrangement = Arrangement.spacedBy(me.ash.reader.brief.ui.Group.Gap)) {
            parts.stories.forEachIndexed { i, story ->
                val arts = story.articles.mapNotNull { items.getOrNull(it - 1) }
                val (fill, border) = me.ash.reader.brief.ui.lookCardFill(scheme.surfaceContainer)
                Surface(
                    shape = me.ash.reader.brief.ui.groupShape(i, parts.stories.size),
                    color = fill,
                    border = border,
                    modifier = Modifier.fillMaxWidth().then(if (arts.isNotEmpty()) Modifier.clickable { openStory = story } else Modifier),
                ) {
                    Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("${i + 1}", style = MaterialTheme.typography.titleMedium.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Serif), color = if (paper) scheme.onSurface else scheme.tertiary)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            AiMarkdown(story.text + if (streaming && i == parts.stories.lastIndex) " ▍" else "", style = MaterialTheme.typography.bodyLarge)
                            if (arts.isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically) {
                                val feeds = arts.distinctBy { it.feedName }.take(4)
                                Box(Modifier.width((18 + 12 * (feeds.size - 1)).dp).height(20.dp)) {
                                    feeds.forEachIndexed { f, it ->
                                        Box(
                                            Modifier.padding(start = (12 * f).dp).size(20.dp).clip(CircleShape).background(scheme.surface).padding(1.dp)
                                        ) { me.ash.reader.ui.component.FeedIcon(feedName = it.feedName, iconUrl = it.feedIcon, size = 18.dp) }
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    if (arts.size == 1) "1 article" else "${arts.size} articles",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = scheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
        // Lede (12 Dec fixes): Mark read as a quiet text button after the last story, not pinned above the thumb.
        if (markRead != null && !streaming && (markRead.count ?: 0) > 0) {
            val n = markRead.count ?: 0
            androidx.compose.material3.TextButton(
                onClick = markRead.onMark,
                enabled = markRead.marked == null,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Icon(Icons.Outlined.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    if (markRead.marked == null) pluralStringResource(R.plurals.ai_gist_mark_read, n, n)
                    else pluralStringResource(R.plurals.ai_gist_marked_read, markRead.marked, markRead.marked),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
    openStory?.let { story ->
        LedeStoryArticles(story.articles.mapNotNull { items.getOrNull(it - 1) }, onOpenArticle) { openStory = null }
    }
}

/** Lede (12 Dec): the articles behind one story of The Lede, as a list; tap one to open it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LedeStoryArticles(items: List<GistItem>, onOpenArticle: ((String) -> Unit)?, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).navigationBarsPadding().padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(me.ash.reader.brief.ui.Group.Gap)) {
            Text(if (items.size == 1) "1 article" else "${items.size} articles", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 8.dp))
            items.forEachIndexed { i, it ->
                Surface(
                    shape = me.ash.reader.brief.ui.groupShape(i, items.size),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth().then(if (onOpenArticle != null) Modifier.clickable { onDismiss(); onOpenArticle(it.articleId) } else Modifier),
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        me.ash.reader.ui.component.FeedIcon(feedName = it.feedName, iconUrl = it.feedIcon, size = 22.dp)
                        Column(Modifier.weight(1f)) {
                            Text(it.feedName, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(it.title, style = MaterialTheme.typography.bodyLarge, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Takes whatever scrolling the points have left over (at the top or bottom of the list, or when
 * they all fit), so it never reaches the sheet and moves it.
 */
private val KeepScrollInside =
    object : NestedScrollConnection {
        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource,
        ): Offset = available

        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity =
            available
    }

private val BulletLine = Regex("""^([•\-–*]|\d{1,2}[.)])\s+(.*)$""")
private val WhyItMatters = Regex("""^\**\s*why it matters\s*\**\s*:\s*\**\s*(.*)$""", RegexOption.IGNORE_CASE)

/** One piece of a summary: a key point, the "why it matters" line, or a plain paragraph. */
private sealed interface SummaryPart {
    data class Point(val text: String) : SummaryPart

    data class Why(val text: String) : SummaryPart

    data class Paragraph(val text: String) : SummaryPart
}

private fun parseSummary(text: String): List<SummaryPart> =
    text.lines()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .map { line ->
            WhyItMatters.matchEntire(line)?.let { SummaryPart.Why(it.groupValues[1]) }
                ?: BulletLine.matchEntire(line)?.let { SummaryPart.Point(it.groupValues[2]) }
                ?: SummaryPart.Paragraph(line)
        }

/**
 * The summary as cards. Key points in a row form one group of tonal cards (big outer corners, small
 * gaps between them); "Why it matters" is its own accent card with a light bulb. Each new piece
 * slides in as it is written; a cursor marks the end while text is still coming.
 */
@Composable
internal fun SummaryCards(text: String, streaming: Boolean) {
    val parts = remember(text) { parseSummary(text) }
    // Split into runs, so a run of points becomes one connected group.
    val runs =
        remember(parts) {
            buildList<List<Pair<Int, SummaryPart>>> {
                var current = mutableListOf<Pair<Int, SummaryPart>>()
                parts.forEachIndexed { index, part ->
                    val joinsRun =
                        part is SummaryPart.Point && current.lastOrNull()?.second is SummaryPart.Point
                    if (!joinsRun && current.isNotEmpty()) {
                        add(current)
                        current = mutableListOf()
                    }
                    current += index to part
                }
                if (current.isNotEmpty()) add(current)
            }
        }
    val style = MaterialTheme.typography.bodyLarge
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        runs.forEach { run ->
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                run.forEachIndexed { position, (index, part) ->
                    val cursor = if (streaming && index == parts.lastIndex) " ▍" else ""
                    key(index) {
                        SlideIn {
                            when (part) {
                                is SummaryPart.Point ->
                                    PointCard(
                                        number = position + 1,
                                        text = part.text + cursor,
                                        shape = groupShape(position, run.size),
                                    )
                                is SummaryPart.Why -> WhyCard(text = part.text + cursor)
                                is SummaryPart.Paragraph ->
                                    AiMarkdown(
                                        text = part.text + cursor,
                                        style = style,
                                        modifier = Modifier.padding(horizontal = 4.dp),
                                    )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Fades and slides each card in once, when it first appears. */
@Composable
private fun SlideIn(content: @Composable () -> Unit) {
    val visible = remember { MutableTransitionState(false).apply { targetState = true } }
    AnimatedVisibility(
        visibleState = visible,
        enter = fadeIn() + expandVertically(expandFrom = Alignment.Top),
    ) {
        content()
    }
}

/** Big corners on the outside of a group, small ones between its cards. */
private fun groupShape(position: Int, size: Int): RoundedCornerShape {
    val outer = 24.dp
    val inner = 6.dp
    val top = if (position == 0) outer else inner
    val bottom = if (position == size - 1) outer else inner
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

/** A key point, numbered on a small Expressive shape. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PointCard(number: Int, text: String, shape: RoundedCornerShape) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = shape,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Box(
                modifier =
                    Modifier.size(30.dp)
                        .clip(me.ash.reader.brief.list.ledeBadgeShape(MaterialShapes.Cookie9Sided.toShape()))
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = number.toString(),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
            Spacer(Modifier.width(14.dp))
            Text(
                text = inlineMarkdown(text),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun WhyCard(text: String) {
    Surface(
        // Tertiary, so it stands apart from the key points.
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        shape = RoundedCornerShape(me.ash.reader.brief.ui.Corner.Tile),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.padding(16.dp)) {
            // The bulb on a cookie shape, like a badge.
            Box(
                modifier =
                    Modifier.size(40.dp)
                        .clip(me.ash.reader.brief.list.ledeBadgeShape(MaterialShapes.Cookie9Sided.toShape()))
                        .background(MaterialTheme.colorScheme.tertiary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Outlined.Lightbulb,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiary,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.ai_why_it_matters),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(4.dp))
                Text(text = inlineMarkdown(text), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

/** Ask this article: each question on the right, its answer on the left as it is written. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AskConversation(asks: List<AskTurn>) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        asks.forEach { turn ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    shape = RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp),
                    modifier = Modifier.widthIn(max = 300.dp),
                ) {
                    Text(
                        turn.question,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                }
            }
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(20.dp, 20.dp, 20.dp, 6.dp),
                modifier = Modifier.widthIn(max = 340.dp),
            ) {
                Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    when {
                        turn.error != null ->
                            Text(
                                turn.error,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                            )
                        turn.answer.isEmpty() && !turn.done ->
                            me.ash.reader.brief.ui.BriefLoading(modifier = Modifier.size(28.dp))
                        else ->
                            AiMarkdown(
                                turn.answer,
                                streaming = !turn.done,
                                style = MaterialTheme.typography.bodyLarge,
                            )
                    }
                }
            }
        }
    }
}

/** How much wider the pressed button gets (the other two share the room it takes). */
private const val PressedGrow = 0.22f

/** One of the sheet's three connected buttons (tonal; [selected] shows it's on, like Ask open). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SheetSegment(
    modifier: Modifier,
    shape: Shape,
    enabled: Boolean,
    interaction: MutableInteractionSource,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    selected: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    val container =
        when {
            !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
            selected -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.secondaryContainer
        }
    val contentColor =
        when {
            !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            selected -> MaterialTheme.colorScheme.onPrimary
            else -> MaterialTheme.colorScheme.onSecondaryContainer
        }
    Surface(
        shape = shape,
        color = container,
        contentColor = contentColor,
        modifier =
            modifier
                .height(52.dp)
                .clip(shape)
                .combinedClickable(
                    interactionSource = interaction,
                    indication = ripple(),
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick,
                    onLongClick = onLongClick,
                ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

@Composable
private fun SegmentLabel(text: String) {
    // Lede: shrinks a step rather than cutting the word ("Regener…" on narrow phones).
    val ink = androidx.compose.material3.LocalContentColor.current
    androidx.compose.foundation.text.BasicText(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = { ink },
        maxLines = 1,
        softWrap = false,
        autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = MaterialTheme.typography.labelLarge.fontSize, stepSize = 0.5.sp),
    )
}

/** Lede: a row of your AI actions, and the result of the last one tapped. */
@Composable
private fun AiActionButtons(viewModel: SummaryViewModel) {
    val context = LocalContext.current
    AiActions.init(context)
    val actions by AiActions.list.collectAsState()
    val result by viewModel.action.collectAsState()
    if (actions.isEmpty()) return
    Spacer(Modifier.height(16.dp))
    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(actions.size) { i ->
            val a = actions[i]
            me.ash.reader.brief.ui.LedeFilterChip(
                selected = result?.first == a.name,
                onClick = { viewModel.runAction(a) },
                label = { Text(a.name) },
                leadingIcon = { Icon(Icons.Outlined.AutoAwesome, null, modifier = Modifier.size(16.dp)) },
            )
        }
    }
    result?.let { (name, text, done) ->
        Spacer(Modifier.height(8.dp))
        Surface(shape = RoundedCornerShape(me.ash.reader.brief.ui.Corner.Card), color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(name, style = MaterialTheme.typography.labelLarge)
                if (text.isEmpty() && !done) me.ash.reader.brief.ui.BriefLoading()
                else AiMarkdown(text.trim(), streaming = !done, color = MaterialTheme.colorScheme.onSecondaryContainer)
            }
        }
    }
}

/** Lede (from Artifact): Normal, Simple, Playful (emoji), Bullet points, Other side (owner, 9 Dec: Poem removed). */
@Composable
private fun SummaryStyleChips(viewModel: SummaryViewModel) {
    val context = LocalContext.current
    val style by viewModel.style.collectAsState()
    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 12.dp)) {
        items(SummaryStyle.entries.size) { i ->
            val st = SummaryStyle.entries[i]
            me.ash.reader.brief.ui.LedeFilterChip(
                selected = style == st,
                onClick = { viewModel.setStyle(st, SummaryStyle.promptOf(context, st)) },
                label = { Text(st.label) },
            )
        }
    }
}
