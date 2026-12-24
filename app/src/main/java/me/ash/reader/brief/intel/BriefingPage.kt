package me.ash.reader.brief.intel

import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.ui.text.withStyle
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import me.ash.reader.brief.ui.LedeFilterChip as FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import kotlinx.coroutines.launch
import me.ash.reader.R
import me.ash.reader.brief.ui.BriefLoading
import me.ash.reader.domain.model.article.ArticleWithFeed
import me.ash.reader.ui.component.base.DisplayText
import me.ash.reader.ui.component.base.FeedbackIconButton
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.theme.palette.onLight

/** Lede: Briefing. What the day's stories are, who covers them, and Ask AI over your own articles. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BriefingPage(onBack: () -> Unit, onOpenArticle: (String) -> Unit, viewModel: BriefingViewModel = hiltViewModel()) {
    val range by viewModel.range.collectAsState()
    val stories by viewModel.stories.collectAsState()
    val loading by viewModel.loading.collectAsState()
    val compare by viewModel.compare.collectAsState()
    val ask by viewModel.ask.collectAsState()
    val picks by viewModel.picks.collectAsState()
    var question by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") } // Lede (audit, 24 Dec, LIFE-02): kept when Android closes the app in the background
    var scope by remember { mutableStateOf(AskScope.All) }
    // Lede: "Ask about this" opens a sheet for that story. It used to only switch the scope of the
    // question box at the top of the page, which was scrolled out of sight, so nothing seemed to happen.
    var askSheetFor by remember { mutableStateOf<Story?>(null) }
    var openSections by remember { mutableStateOf(setOf<String>()) } // Lede (owner, 19 Dec): folder sections opened with "+ N more"
    val groupNames by viewModel.groupNames.collectAsState() // Lede (owner, 19 Dec)
    // Lede: pinch the stories: 0 Headlines, 1 compact, 2 standard, 3 large (with the lead picture), 4 Pictures.
    val pinchContext = androidx.compose.ui.platform.LocalContext.current
    var level by remember { androidx.compose.runtime.mutableFloatStateOf(BriefingLook.level(pinchContext)) }
    var size by remember { androidx.compose.runtime.mutableIntStateOf(kotlin.math.round(level).toInt().coerceIn(0, 4)) } // changes only past a step

    // Lede: the header from the mockups (scene / masthead) runs under the status bar, so no top bar.
    androidx.compose.material3.Surface(color = MaterialTheme.colorScheme.surface onLight MaterialTheme.colorScheme.inverseOnSurface) {
        androidx.compose.foundation.layout.BoxWithConstraints { // Lede (adaptive UI): was run; the list's own width decides the columns
            // Lede (adaptive UI, two-column pages): from 960 dp of list width (beside the rail) the story cards go two
            // to a row, capped at 1040 dp; below that one column centred at 640 dp; on a phone no change.
            val pageCols = me.ash.reader.brief.ui.adaptive.ledePageColumns(maxWidth)
            val wideSide = pageCols.side // Lede (adaptive UI, phase 3): centred on wider windows, scrolls full width
            LazyColumn(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(start = wideSide, end = wideSide, bottom = 48.dp),
                modifier = Modifier.pointerInput(Unit) { // Lede: two fingers pinch the stories bigger or smaller
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false, pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                        var pinched = false // Lede
                        do {
                            val event = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                            if (event.changes.count { it.pressed } >= 2) {
                                pinched = true
                                val zoom = event.calculateZoom()
                                if (zoom > 0f && zoom != 1f) {
                                    level = (level + kotlin.math.ln(zoom) * 2.2f).coerceIn(0f, 4f)
                                    if (kotlin.math.abs(level - size) > 0.65f) size = kotlin.math.round(level).toInt().coerceIn(0, 4)
                                }
                                event.changes.forEach { it.consume() }
                            }
                        } while (event.changes.any { it.pressed })
                        if (pinched) {
                            BriefingLook.setLevel(pinchContext, size.toFloat()) // saved once, when the fingers lift
                            level = size.toFloat()
                        }
                    }
                },
            ) {
                item { // Lede: greeting / masthead, the count, and the range chips (on a frosted strip with glass)
                    val shownStories = stories.filter { it.lead.article.title.isNotBlank() }
                    val count = if (loading || shownStories.isEmpty()) null else {
                        val n = shownStories.size
                        val srcs = shownStories.flatMap { st -> st.articles.map { StoryClusters.outlet(it.feed.name) } }.distinct().size
                        "$n ${if (n == 1) "story" else "stories"} \u00b7 $srcs ${if (srcs == 1) "source" else "sources"}"
                    }
                    me.ash.reader.brief.ui.BriefingHeader("Front page", countLine = count, onBack = onBack) {
                        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BriefingRange.entries.forEach {
                                FilterChip(selected = range == it, onClick = { viewModel.setRange(it) }, label = { Text(it.label) })
                            }
                        }
                    }
                }
                item { // Lede (owner, 8 Dec): Trending, one line that opens (it was a tab in Discover)
                    val mine = remember(stories) { stories.flatMap { st -> st.articles.map { me.ash.reader.brief.feeds.add.FollowKey.of(it.feed.url) } }.toSet() }
                    // Stories open in Lede as Discover's do: the article itself if a feed of yours has it, else it is brought in (Saved Articles).
                    val bring: me.ash.reader.brief.foryou.ForYouViewModel = hiltViewModel()
                    val scope = androidx.compose.runtime.rememberCoroutineScope()
                    val ctx = androidx.compose.ui.platform.LocalContext.current
                    var opening by remember { mutableStateOf(false) }
                    me.ash.reader.brief.feeds.add.FrontTrending(mine) { t ->
                        if (!opening) {
                            opening = true
                            scope.launch {
                                val saved = bring.bringIn(me.ash.reader.brief.foryou.ForYouItem(t.item.title, t.item.link, t.source, t.item.date, "Trending"))
                                opening = false
                                if (saved != null) onOpenArticle(saved.articleId) else me.ash.reader.brief.feeds.add.openTrendLink(ctx, t.item.link)
                            }
                        }
                    }
                }
                item { // Lede: one rounded search-style bar with a send arrow, and two scopes
                    Column(Modifier.padding(24.dp, 16.dp, 24.dp, 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val send = { if (question.isNotBlank()) viewModel.ask(question.trim(), scope, null) }
                        OutlinedTextField(
                            value = question,
                            onValueChange = { question = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_ask_ai_about_your_articles)) },
                            singleLine = true,
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(50),
                            leadingIcon = { androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Outlined.AutoAwesome, contentDescription = null) },
                            trailingIcon = {
                                androidx.compose.material3.IconButton(onClick = send) {
                                    androidx.compose.material3.Icon(
                                        androidx.compose.material.icons.Icons.AutoMirrored.Outlined.Send,
                                        contentDescription = "Ask",
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            },
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Send),
                            keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSend = { send() }),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            listOf(AskScope.All, AskScope.Week).forEach {
                                FilterChip(selected = scope == it, onClick = { scope = it }, label = { Text(if (it == AskScope.Week) "This week only" else it.label) })
                            }
                        }
                        // Lede (owner, 19 Dec: older item): on its own line, so it isn't squeezed beside the chips.
                        Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_answers_cite_their_articles_hold_a), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                ask?.let { a ->
                    item {
                        Card(
                            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                        ) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(a.question, style = MaterialTheme.typography.labelLarge)
                                when {
                                    a.error != null -> Text(a.error, style = MaterialTheme.typography.bodyMedium)
                                    a.text.isEmpty() && a.loading -> BriefLoading()
                                    else -> Text(lightMarkdown(a.text), style = MaterialTheme.typography.bodyMedium)
                                }
                                if (a.sources.isNotEmpty()) {
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        a.sources.forEachIndexed { i, s ->
                                            AssistChip(
                                                onClick = { onOpenArticle(s.article.id) },
                                                label = { Text("[${i + 1}] ${s.feed.name}", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                // Lede: Worth reading
                item {
                    Card(
                        Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(me.ash.reader.brief.ui.Corner.Card),
                        // Lede: a soft tint of the theme colour, not the heavy tertiary brown
                        colors = CardDefaults.cardColors(
                            containerColor = androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.primary, 0.10f),
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_worth_reading), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            val p = picks
                            when {
                                p == null -> {
                                    Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_the_ai_picks_only_the_stories), style = MaterialTheme.typography.bodyMedium)
                                    Button(shape = me.ash.reader.brief.ui.ledeButtonShape(), onClick = { viewModel.findWorthReading() }, enabled = stories.isNotEmpty()) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_find_them)) }
                                }
                                p.loading -> BriefLoading()
                                else -> {
                                    p.note?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                                    p.picks.filter { it.first.article.title.isNotBlank() }.forEach { (a, why) -> // Lede: no picks without a headline
                                        Column(Modifier.fillMaxWidth().clickable { onOpenArticle(a.article.id) }.padding(vertical = 4.dp)) {
                                            Text(a.article.title, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            Text("${a.feed.name} · $why", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    androidx.compose.material3.FilledTonalButton(shape = me.ash.reader.brief.ui.ledeButtonShape(), onClick = { viewModel.findWorthReading() }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_pick_again)) }
                                }
                            }
                        }
                    }
                }
                if (loading) item { me.ash.reader.brief.motion.SkeletonRows(5) } // Lede (9 Dec, #25)
                else if (stories.isEmpty()) item {
                    Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_no_stories_in_this_time_range), Modifier.padding(24.dp), style = MaterialTheme.typography.bodyMedium)
                }
                val shownStories = me.ash.reader.brief.ai.FewerTopics.sink(stories.filter { it.lead.article.title.isNotBlank() }.take(40)) { it.lead.article.title } // Lede: "See fewer" topics last
                if (size == 4) { // Lede: Pictures, two to a row
                    items(shownStories.chunked(2), key = { "pics-" + it.first().lead.article.id }) { pair ->
                        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            pair.forEach { st -> StoryPictureTile(st, Modifier.weight(1f)) { onOpenArticle(st.lead.article.id) } }
                            if (pair.size == 1) androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                        }
                    }
                } else if (pageCols.two && size != 0) { // Lede (adaptive UI, two-column pages): story cards two to a row, top-aligned
                    items(shownStories.chunked(2), key = { "pair-" + it.first().lead.article.id }) { pair ->
                        @Composable fun card(story: Story) = StoryCard(
                            story = story,
                            ai = compare[story.lead.article.id],
                            onOpen = onOpenArticle,
                            onCompare = { viewModel.compare(story) },
                            onAsk = { askSheetFor = story },
                            size = size,
                        )
                        me.ash.reader.brief.ui.adaptive.PairedCardsRow(
                            inner = 24.dp,
                            left = { card(pair[0]) },
                            right = pair.getOrNull(1)?.let { st -> { card(st) } },
                        )
                    }
                } else if (size == 0) items(shownStories, key = { it.lead.article.id }) { story ->
                    StoryHeadline(story) { onOpenArticle(story.lead.article.id) }
                } else {
                    // Lede (owner, 19 Dec, topic-folders-mockup board 6): one lead story, large with its picture, then
                    // the rest by folder (topic folders included), two each with "+ N more from …".
                    @Composable fun card(story: Story, cardSize: Int) = StoryCard(
                        story = story,
                        ai = compare[story.lead.article.id],
                        onOpen = onOpenArticle,
                        onCompare = { viewModel.compare(story) },
                        onAsk = { askSheetFor = story },
                        size = cardSize,
                    )
                    // Lede (owner, 19 Dec: older item): lead with the first of the top stories that has a picture,
                    // and never with a page the owner saved (Saved articles); the first story when none has one.
                    val withPicture = { st: me.ash.reader.brief.intel.Story ->
                        !me.ash.reader.brief.readlater.ReadLater.isSavedFeed(st.lead.feed) &&
                            me.ash.reader.brief.reading.FeedContent.listImage(st.lead.article.img, st.lead.article.link) != null
                    }
                    // Lede (19 Dec): when the top 8 have no picture (a Google News folder fills them), look a little further.
                    val lead = shownStories.take(8).firstOrNull(withPicture) ?: shownStories.take(20).firstOrNull(withPicture)
                        ?: shownStories.firstOrNull { !me.ash.reader.brief.readlater.ReadLater.isSavedFeed(it.lead.feed) } ?: shownStories.firstOrNull()
                    if (lead != null) item(key = "lead-" + lead.lead.article.id) { card(lead, maxOf(size, 3)) }
                    val sections = shownStories.filter { it !== lead }.groupBy { it.lead.feed.groupId }.toList()
                    sections.forEach { (groupId, list) ->
                        val name = groupNames[groupId] ?: "Other"
                        item(key = "sec-$groupId") {
                            Text(
                                "${name.uppercase()} · ${list.size} " + if (list.size == 1) "STORY" else "STORIES",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 14.dp, bottom = 2.dp),
                            )
                        }
                        val open = groupId in openSections
                        val shown = if (open) list else list.take(2)
                        items(shown, key = { it.lead.article.id }) { story -> card(story, size) }
                        if (!open && list.size > 2) item(key = "more-$groupId") {
                            Text(
                                "+ ${list.size - 2} more from $name",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.fillMaxWidth().clickable { openSections = openSections + groupId }.padding(horizontal = 24.dp, vertical = 10.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    askSheetFor?.let { story ->
        StoryAskSheet(
            story = story,
            ask = ask,
            onAsk = { q -> viewModel.ask(q, AskScope.Story, story) },
            onOpenArticle = onOpenArticle,
            onDismiss = { askSheetFor = null },
        )
    }
}

/** Lede: ask about one story, with a few ready questions and the answer (with its sources) right there. */
@OptIn(ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun StoryAskSheet(
    story: Story,
    ask: AskResult?,
    onAsk: (String) -> Unit,
    onOpenArticle: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var q by remember(story) { mutableStateOf("") }
    var asked by remember(story) { mutableStateOf(false) }
    me.ash.reader.brief.motion.SheetDepth.Track() // Lede (8 Dec motion batch): the page steps back
    androidx.compose.material3.ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 24.dp)
                .verticalScroll(androidx.compose.foundation.rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_ask_about_this_story), style = MaterialTheme.typography.titleLarge)
            Text(story.lead.article.title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("What happened?", "Why does it matter?", "What do the sources disagree on?", "What happens next?").forEach { s ->
                    AssistChip(onClick = { q = s; asked = true; onAsk(s) }, label = { Text(s) })
                }
            }
            val send = { if (q.isNotBlank()) { asked = true; onAsk(q.trim()) } } // Lede: the same rounded bar as the page
            OutlinedTextField(
                value = q,
                onValueChange = { q = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_your_question)) },
                singleLine = true,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(50),
                trailingIcon = {
                    androidx.compose.material3.IconButton(onClick = send) {
                        androidx.compose.material3.Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = "Ask", tint = MaterialTheme.colorScheme.primary)
                    }
                },
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Send),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSend = { send() }),
            )
            val a = ask
            if (asked && a != null) {
                Card(
                    Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(a.question, style = MaterialTheme.typography.labelLarge)
                        when {
                            a.error != null -> Text(a.error, style = MaterialTheme.typography.bodyMedium)
                            a.text.isEmpty() && a.loading -> BriefLoading()
                            else -> Text(lightMarkdown(a.text), style = MaterialTheme.typography.bodyMedium)
                        }
                        if (a.sources.isNotEmpty()) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                a.sources.forEachIndexed { i, src ->
                                    AssistChip(
                                        onClick = { onOpenArticle(src.article.id) },
                                        label = { Text("[${i + 1}] ${src.feed.name}", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Lede: the AI's answers come as light Markdown (**bold**, "* " bullets, "#" headings); draw them as such. */
private fun lightMarkdown(text: String): androidx.compose.ui.text.AnnotatedString =
    androidx.compose.ui.text.buildAnnotatedString {
        text.lines().forEachIndexed { n, raw ->
            if (n > 0) append("\n")
            var line = raw
            val bullet = Regex("^\\s*[*-]\\s+").find(line)
            if (bullet != null) { append("•  "); line = line.substring(bullet.range.last + 1) }
            val heading = Regex("^\\s*#{1,6}\\s+").find(line)
            if (heading != null) line = "**" + line.substring(heading.range.last + 1) + "**"
            val parts = line.split("**")
            parts.forEachIndexed { i, part ->
                if (i % 2 == 1) withStyle(androidx.compose.ui.text.SpanStyle(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)) { append(part) }
                else append(part)
            }
        }
    }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StoryCard(story: Story, ai: AiText?, onOpen: (String) -> Unit, onCompare: () -> Unit, onAsk: () -> Unit, size: Int = 2) {
    // Lede (owner, 19 Dec, board 6): tap opens the story, hold asks about it (the "Ask about this" chip on every card is gone).
    Card(
        Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 6.dp)
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(me.ash.reader.brief.ui.Corner.Card))
            .combinedClickable(onClick = { onOpen(story.lead.article.id) }, onLongClick = onAsk),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(me.ash.reader.brief.ui.Corner.Card), // Lede: follows Expressive / Classic
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        val picture = if (size >= 3) me.ash.reader.brief.reading.FeedContent.listImage(story.lead.article.img, story.lead.article.link) else null // Lede: large shows the lead picture
        if (picture != null) {
            me.ash.reader.ui.component.base.RYAsyncImage(
                modifier = Modifier.fillMaxWidth().height(180.dp).clickable { onOpen(story.lead.article.id) },
                data = picture,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            )
        }
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (story.developing) {
                Text("Developing story · ${story.sources} sources", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            // Lede (owner, 19 Dec, board 6): at the standard size a small picture sits beside the headline.
            val thumb = if (size == 2) remember(story.lead.article.id) { me.ash.reader.brief.reading.FeedContent.listImage(story.lead.article.img, story.lead.article.link) } else null
            Row(verticalAlignment = androidx.compose.ui.Alignment.Top) {
                Text(story.lead.article.title, style = if (size >= 3) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                if (thumb != null) me.ash.reader.ui.component.base.RYAsyncImage(
                    modifier = Modifier.padding(start = 12.dp).size(width = 76.dp, height = 58.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(me.ash.reader.brief.ui.Corner.Small)),
                    data = thumb,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                )
            }
            if (size == 1) { // Lede: compact: the newest report only
                story.articles.maxByOrNull { it.article.date }?.let { SourceLine(it, onOpen, story.lead.article.title) }
                return@Column
            }
            // Timeline: oldest report first. Lede: long stories show the 3 newest, then "+N more reports".
            var allReports by remember(story.lead.article.id) { mutableStateOf(false) }
            val timeline = story.articles.sortedBy { it.article.date }
            val hidden = if (allReports) 0 else (timeline.size - 3).coerceAtLeast(0)
            if (hidden > 0) {
                Text(
                    "+$hidden more report" + (if (hidden == 1) "" else "s"),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable { allReports = true }.padding(vertical = 4.dp),
                )
            }
            timeline.drop(hidden).forEach { a -> SourceLine(a, onOpen, story.lead.article.title) }
            if (story.articles.size > 1) {
                AssistChip(onClick = onCompare, label = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_where_sources_differ)) })
            }
            ai?.let {
                when {
                    it.error != null -> Text(it.error, style = MaterialTheme.typography.bodySmall)
                    it.text.isEmpty() && it.loading -> BriefLoading()
                    // Lede (23 Dec): laid out as the answers elsewhere are (bullets, bold, and the italic lines under
                    // the comparison that say what was read and what could not be found in it).
                    else -> me.ash.reader.brief.ai.AiMarkdown(it.text, streaming = it.loading)
                }
            }
        }
    }
}

@Composable
private fun SourceLine(a: ArticleWithFeed, onOpen: (String) -> Unit, headline: String? = null) {
    val time = android.text.format.DateUtils.getRelativeTimeSpanString(a.article.date.time).toString()
    // Lede (owner, 19 Dec, board 6): the report's own title only when it says something the headline doesn't.
    fun plain(t: String) = t.lowercase().filter { it.isLetterOrDigit() }
    val same = headline != null && plain(a.article.title).let { t -> t.isEmpty() || plain(headline).startsWith(t.take(40)) || t.startsWith(plain(headline).take(40)) }
    Text(
        if (same) "${a.feed.name} · $time" else "${a.feed.name} · $time · ${a.article.title}",
        modifier = Modifier.fillMaxWidth().clickable { onOpen(a.article.id) }.padding(vertical = 2.dp),
        style = MaterialTheme.typography.bodySmall,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

/** Lede: the Front page's pinch size, kept between visits. */
object BriefingLook {
    private fun prefs(c: android.content.Context) = c.getSharedPreferences("lede_briefing_look", android.content.Context.MODE_PRIVATE)
    fun level(c: android.content.Context): Float = prefs(c).getFloat("level", 2f)
    fun setLevel(c: android.content.Context, level: Float) = prefs(c).edit().putFloat("level", level).apply()
}

/** Lede: the Headlines size: one line per story, with how many sources have it. */
@Composable
private fun StoryHeadline(story: Story, onOpen: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(horizontal = 24.dp, vertical = 10.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
    ) {
        Text(story.lead.article.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        if (story.sources > 1) Text("${story.sources} sources", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 8.dp))
    }
}

/** Lede: the Pictures size: the lead story's picture and title; hold to see the picture large. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun StoryPictureTile(story: Story, modifier: Modifier, onOpen: () -> Unit) {
    val picture = remember(story.lead.article.id) { me.ash.reader.brief.reading.FeedContent.listImage(story.lead.article.img, story.lead.article.link) }
    var large by remember { mutableStateOf(false) }
    Column(
        modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
            .combinedClickable(onClick = onOpen, onLongClick = { if (picture != null) large = true })
            .padding(4.dp),
    ) {
        androidx.compose.foundation.layout.Box(
            Modifier.fillMaxWidth().aspectRatio(1f).clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = androidx.compose.ui.Alignment.Center,
        ) {
            if (picture != null) me.ash.reader.ui.component.base.RYAsyncImage(modifier = Modifier.fillMaxSize(), data = picture, contentScale = androidx.compose.ui.layout.ContentScale.Crop)
            else Text(story.lead.feed.name.take(1).uppercase(), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(story.lead.article.title, style = MaterialTheme.typography.labelLarge, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 2.dp))
        if (story.sources > 1) Text("${story.sources} sources", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 4.dp))
    }
    if (large && picture != null) me.ash.reader.brief.list.PictureLarge(picture) { large = false }
}
