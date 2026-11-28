package me.ash.reader.brief.intel

import androidx.compose.ui.text.withStyle
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
    var question by remember { mutableStateOf("") }
    var scope by remember { mutableStateOf(AskScope.All) }
    // Lede: "Ask about this" opens a sheet for that story. It used to only switch the scope of the
    // question box at the top of the page, which was scrolled out of sight, so nothing seemed to happen.
    var askSheetFor by remember { mutableStateOf<Story?>(null) }

    RYScaffold(
        containerColor = MaterialTheme.colorScheme.surface onLight MaterialTheme.colorScheme.inverseOnSurface,
        navigationIcon = {
            FeedbackIconButton(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.back),
                tint = MaterialTheme.colorScheme.onSurface,
                onClick = onBack,
            )
        },
        content = {
            LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 48.dp)) {
                item { // Lede: greeting / masthead, the count, and the range chips (on a frosted strip with glass)
                    val shownStories = stories.filter { it.lead.article.title.isNotBlank() }
                    val count = if (loading || shownStories.isEmpty()) null else {
                        val n = shownStories.size
                        val srcs = shownStories.flatMap { st -> st.articles.map { StoryClusters.outlet(it.feed.name) } }.distinct().size
                        "$n ${if (n == 1) "story" else "stories"} \u00b7 $srcs ${if (srcs == 1) "source" else "sources"}"
                    }
                    me.ash.reader.brief.ui.LedeHeader("Briefing", countLine = count) {
                        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BriefingRange.entries.forEach {
                                FilterChip(selected = range == it, onClick = { viewModel.setRange(it) }, label = { Text(it.label) })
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
                            placeholder = { Text("Ask AI about your articles") },
                            singleLine = true,
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(50),
                            leadingIcon = { androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Outlined.AutoAwesome, contentDescription = null) },
                            trailingIcon = {
                                androidx.compose.material3.IconButton(onClick = send) {
                                    androidx.compose.material3.Icon(
                                        androidx.compose.material.icons.Icons.AutoMirrored.Rounded.Send,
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
                            Text("Answers cite their articles", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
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
                            Text("Worth reading", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            val p = picks
                            when {
                                p == null -> {
                                    Text("The AI picks only the stories worth your time, with a reason for each.", style = MaterialTheme.typography.bodyMedium)
                                    Button(onClick = { viewModel.findWorthReading() }, enabled = stories.isNotEmpty()) { Text("Find them") }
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
                                    androidx.compose.material3.FilledTonalButton(onClick = { viewModel.findWorthReading() }) { Text("Pick again") }
                                }
                            }
                        }
                    }
                }
                if (loading) item { BriefLoading() }
                else if (stories.isEmpty()) item {
                    Text("No stories in this time range yet.", Modifier.padding(24.dp), style = MaterialTheme.typography.bodyMedium)
                }
                items(stories.filter { it.lead.article.title.isNotBlank() }.take(40), key = { it.lead.article.id }) { story ->
                    StoryCard(
                        story = story,
                        ai = compare[story.lead.article.id],
                        onOpen = onOpenArticle,
                        onCompare = { viewModel.compare(story) },
                        onAsk = { askSheetFor = story },
                    )
                }
            }
        },
    )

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
    androidx.compose.material3.ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 24.dp)
                .verticalScroll(androidx.compose.foundation.rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Ask about this story", style = MaterialTheme.typography.titleLarge)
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
                placeholder = { Text("Your question") },
                singleLine = true,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(50),
                trailingIcon = {
                    androidx.compose.material3.IconButton(onClick = send) {
                        androidx.compose.material3.Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Ask", tint = MaterialTheme.colorScheme.primary)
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
private fun StoryCard(story: Story, ai: AiText?, onOpen: (String) -> Unit, onCompare: () -> Unit, onAsk: () -> Unit) {
    Card(
        Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 6.dp),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(me.ash.reader.brief.ui.Corner.Card), // Lede: follows Expressive / Classic
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (story.developing) {
                Text("Developing story · ${story.sources} sources", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            Text(story.lead.article.title, style = MaterialTheme.typography.titleMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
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
            timeline.drop(hidden).forEach { a -> SourceLine(a, onOpen) }
            if (story.articles.size > 1) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip(onClick = onCompare, label = { Text("Where sources differ") })
                    AssistChip(onClick = onAsk, label = { Text("Ask about this") })
                }
            } else {
                AssistChip(onClick = onAsk, label = { Text("Ask about this") })
            }
            ai?.let {
                when {
                    it.error != null -> Text(it.error, style = MaterialTheme.typography.bodySmall)
                    it.text.isEmpty() && it.loading -> BriefLoading()
                    else -> Text(lightMarkdown(it.text), style = MaterialTheme.typography.bodyMedium) // Lede: no raw **…**
                }
            }
        }
    }
}

@Composable
private fun SourceLine(a: ArticleWithFeed, onOpen: (String) -> Unit) {
    val time = android.text.format.DateUtils.getRelativeTimeSpanString(a.article.date.time).toString()
    Text(
        "${a.feed.name} · $time · ${a.article.title}",
        modifier = Modifier.fillMaxWidth().clickable { onOpen(a.article.id) }.padding(vertical = 2.dp),
        style = MaterialTheme.typography.bodySmall,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}
