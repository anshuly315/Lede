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

// Lede (owner, 24 Dec, pick 19): moved here, unchanged, from SummarySheet.kt, which had grown to 1293 lines.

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
internal fun LedeGist(parts: LedeGistParts, streaming: Boolean, items: List<GistItem>, source: AiSource, onOpenArticle: ((String) -> Unit)?, listen: LedeListen? = null, markRead: LedeMarkRead? = null) {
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
internal val KeepScrollInside =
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
internal fun AskConversation(asks: List<AskTurn>) {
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
internal const val PressedGrow = 0.22f

/** One of the sheet's three connected buttons (tonal; [selected] shows it's on, like Ask open). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SheetSegment(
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
internal fun SegmentLabel(text: String) {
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
internal fun AiActionButtons(viewModel: SummaryViewModel) {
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
internal fun SummaryStyleChips(viewModel: SummaryViewModel) {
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
