package me.ash.reader.brief.ai

import me.ash.reader.brief.ui.plainMessage
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.ash.reader.domain.data.FilterState
import me.ash.reader.brief.data.BriefArticleDao
import me.ash.reader.domain.service.AccountService
import me.ash.reader.domain.service.RssService
import me.ash.reader.brief.ai.GemmaSummarizer
import me.ash.reader.brief.ai.GistItem
import me.ash.reader.brief.ai.ModelState
import me.ash.reader.brief.readaloud.TextToSpeechManager // Brief You
import org.jsoup.Jsoup
/** What the AI sheet is working on. */
sealed interface SummaryRequest {
    data class Article(val articleId: String, val title: String?, val html: String) :
        SummaryRequest

    /** Everything in the list the user is looking at (a group, a feed, or all articles). */
    data class Gist(val filterState: FilterState) : SummaryRequest

    /** Lede: the gist of stories that aren't in the app's lists (Discover's), with Ask about them. */
    data class Stories(val name: String, val items: List<GistItem>) : SummaryRequest
}

/** One question about the article and its answer (streamed in; [error] if it failed). */
/** Lede: where an AI answer comes from. */
sealed interface AiSource {
    data class Online(val name: String) : AiSource
    data object OnDevice : AiSource
    data object None : AiSource
}

data class AskTurn(
    val question: String,
    val answer: String = "",
    val done: Boolean = false,
    val error: String? = null,
)

sealed interface SummaryUiState {
    /** No model imported yet: show setup instructions. */
    data object NeedsModel : SummaryUiState

    data class Importing(val progress: Float?) : SummaryUiState

    /** Model is loading into memory, or the first tokens haven't arrived yet. */
    data class Thinking(val articleCount: Int? = null) : SummaryUiState

    data class Streaming(
        val text: String,
        val done: Boolean,
        val articleCount: Int? = null,
    ) : SummaryUiState

    /** [canAsk] (Lede, 23 Dec): there is no summary, but a question can still be asked (a story that is only a headline). */
    data class Error(val message: String, val canAsk: Boolean = false) : SummaryUiState
}

/** Lede (12 Dec): the gist card's one line, at the top of the Unread list. */
sealed interface GistLine {
    data object NeedsModel : GistLine
    /** Lede (12 Dec fixes, g): the card is open and knows how many articles there are; nothing is written until asked. */
    data class Ready(val count: Int) : GistLine
    data class Writing(val count: Int, val text: String) : GistLine
    data class Done(val count: Int, val text: String) : GistLine
    data class Error(val message: String) : GistLine
}

/**
 * Lede (12 Dec fixes, g): gists written this session, kept per list, unread set (the articles the gist is
 * written from) and length, so a gist written from the Unread list's card is the one The Lede page shows,
 * and closing and opening either again asks the AI nothing. Regenerate writes a new one. In memory only.
 */
internal object GistMemory {
    data class Key(val filter: FilterState, val ids: List<String>, val detailed: Boolean)

    private val texts = LinkedHashMap<Key, String>()

    fun get(key: Key): String? = synchronized(texts) { texts[key] }

    fun put(key: Key, text: String) = synchronized(texts) {
        if (texts.size >= 12) texts.remove(texts.keys.first())
        texts[key] = text
    }

    /** The gist's opening line, for the card: The Lede's opening sentence, else the first line without article numbers. */
    fun firstLine(text: String, streaming: Boolean): String =
        parseLedeGist(text, streaming)?.opening?.takeIf { it.isNotBlank() }
            ?: ledeGistSpoken(text).lines().firstOrNull { it.isNotBlank() }?.trim()?.trimStart('•', '-', '*', ' ')
            ?: ""
}

@HiltViewModel
class SummaryViewModel
@Inject
constructor(
    private val summarizer: GemmaSummarizer,
    private val articleDao: BriefArticleDao,
    private val accountService: AccountService,
    private val rssService: RssService,
    private val articleText: ArticleText,
    private val askEngine: AskEngine, // Lede (owner, 23 Dec)
    val textToSpeechManager: TextToSpeechManager,
) : ViewModel() {

    /** The article's text the summary was written from (the full article when it was a teaser). */
    private var articleHtml: Pair<String, String>? = null

    /**
     * Lede: who wrote the answer, for the line under the sheet's title: the online company when
     * that is on, Gemma when the on-device model is there, nothing otherwise (it used to say Gemma
     * even with no model imported).
     */
    fun source(): AiSource {
        if (_sheetOnPhone.value) return AiSource.OnDevice // Lede (owner, 25 Dec): no internet, so the phone wrote it
        val online = summarizer.online
        if (online.active()) {
            val c = online.config.value
            val name = if (c.provider == OnlineProvider.Compatible) c.model.ifBlank { "your AI service" } else c.provider.label.substringBefore(" (")
            return AiSource.Online(name)
        }
        return if (summarizer.hasModel()) AiSource.OnDevice else AiSource.None
    }

    /**
     * Lede (owner, 25 Dec): the summary on show was written by the AI on the phone because there was no internet for the
     * online one: the sheet's ([sheetOnPhone]) and the box's or an action's ([actionOnPhone]). Such a summary is kept
     * while the page is open, not saved for good: online again, the online AI writes the next one.
     */
    private val _sheetOnPhone = MutableStateFlow(false)
    val sheetOnPhone: StateFlow<Boolean> = _sheetOnPhone.asStateFlow()
    private val _actionOnPhone = MutableStateFlow(false)
    val actionOnPhone: StateFlow<Boolean> = _actionOnPhone.asStateFlow()
    private val phoneWritten = mutableSetOf<Any>() // the keys of boxTexts and styled the phone wrote
    private val phoneSummaries = mutableMapOf<String, String>() // article id to its summary

    private val _state = MutableStateFlow<SummaryUiState>(SummaryUiState.Thinking())
    val state: StateFlow<SummaryUiState> = _state.asStateFlow()

    /** Number of gist articles marked read from the sheet (null = not yet). */
    private val _gistMarkedRead = MutableStateFlow<Int?>(null)
    val gistMarkedRead: StateFlow<Int?> = _gistMarkedRead.asStateFlow()

    private var job: Job? = null
    private var importWatch: Job? = null
    private var request: SummaryRequest? = null
    private var gistItems: List<GistItem> = emptyList()
    private var startedReading = false

    /** Lede (owner, 5 Dec): the gist's length, Short or Detailed; each kept while the page is open. */
    private val _gistDetailed = MutableStateFlow(false)
    val gistDetailed: StateFlow<Boolean> = _gistDetailed.asStateFlow()
    private val gistTexts = mutableMapOf<Boolean, Pair<String, Int>>()

    fun setGistDetailed(value: Boolean) {
        if (_gistDetailed.value == value) return
        // Keep what was written in the other length, to switch back at once.
        (state.value as? SummaryUiState.Streaming)?.takeIf { it.done }?.let { gistTexts[_gistDetailed.value] = it.text to (it.articleCount ?: 0) }
        _gistDetailed.value = value
        val kept = gistTexts[value]
        if (kept != null && request is SummaryRequest.Gist) {
            job?.cancel()
            _state.value = SummaryUiState.Streaming(kept.first, done = true, kept.second)
        } else load()
    }

    /** Ask this article: the questions and answers so far. */
    private val _asks = MutableStateFlow<List<AskTurn>>(emptyList())
    val asks: StateFlow<List<AskTurn>> = _asks.asStateFlow()
    private var askJob: Job? = null

    /** Lede: the result of an AI action run on the article: (action name, text, done). */
    private val _action = MutableStateFlow<Triple<String, String, Boolean>?>(null)
    val action: StateFlow<Triple<String, String, Boolean>?> = _action.asStateFlow()
    private var actionJob: Job? = null

    /** Lede (from Artifact): the summary's style; each style's text is kept for the article while the sheet lives. */
    private val _style = MutableStateFlow(SummaryStyle.Normal)
    val style: StateFlow<SummaryStyle> = _style.asStateFlow()
    private val styled = mutableMapOf<Pair<String, SummaryStyle>, String>()

    /** Lede: shows the summary in [st] (written with [prompt] the first time, then kept). */
    fun setStyle(st: SummaryStyle, prompt: String) {
        val req = request as? SummaryRequest.Article ?: return
        _style.value = st
        lastStylePrompt = prompt
        if (st == SummaryStyle.Normal) { load(); return }
        val key = req.articleId to st
        _sheetOnPhone.value = key in phoneWritten && key in styled
        styled[key]?.let {
            job?.cancel()
            _state.value = SummaryUiState.Streaming(it, done = true, null)
            return
        }
        if (!summarizer.canGenerate()) { _state.value = SummaryUiState.NeedsModel; return }
        job?.cancel()
        _state.value = SummaryUiState.Thinking()
        job = viewModelScope.launch {
            val html = articleHtml?.takeIf { it.first == req.articleId }?.second
                ?: articleText.best(req.articleId, req.html).also { articleHtml = req.articleId to it }
            phoneWritten -= key
            collect(summarizer.runAction(prompt, req.title, html) { phoneWritten += key; _sheetOnPhone.value = true }, null)?.let { styled[key] = it }
        }
    }

    /** Lede: runs one of your AI actions on the article the sheet is about. */
    fun runAction(a: AiAction) {
        val req = request as? SummaryRequest.Article ?: return
        actionJob?.cancel()
        _action.value = Triple(a.name, "", false)
        _actionOnPhone.value = false
        actionJob = viewModelScope.launch {
            val html = articleHtml?.takeIf { it.first == req.articleId }?.second
                ?: articleText.best(req.articleId, req.html).also { articleHtml = req.articleId to it }
            var latest = ""
            summarizer.runAction(a.prompt, req.title, html) { _actionOnPhone.value = true }
                .catch { _actionOnPhone.value = false; _action.value = Triple(a.name, it.plainMessage("The AI could not answer."), true) ; latest = "" }
                .collect { latest = it; _action.value = Triple(a.name, it, false) }
            if (latest.isNotEmpty()) _action.value = Triple(a.name, latest, true)
        }
    }

    /**
     * Lede: the summary box in the article (like Smart RSS): a summary, key takeaways, a timeline
     * and background, written into [action] for [req]. Asked again for the same article, it keeps
     * what it already wrote.
     */
    fun startBox(req: SummaryRequest.Article, length: SummaryLength = SummaryLength.Detailed) {
        val old = request as? SummaryRequest.Article
        if (old?.articleId != req.articleId) {
            actionJob?.cancel()
            _action.value = null
            _boxStyle.value = SummaryStyle.Normal // Lede: each article starts in Normal
        }
        request = req
        if (_action.value != null && (actionJob?.isActive == true || _action.value?.third == true)) return
        runBox(length, _boxStyle.value, null)
    }

    // Lede: the box's style and length; each version written is kept for the article (instant to go back).
    private val _boxStyle = MutableStateFlow(SummaryStyle.Normal)
    val boxStyle: StateFlow<SummaryStyle> = _boxStyle.asStateFlow()
    private val boxTexts = mutableMapOf<Triple<String, SummaryLength, SummaryStyle>, String>()

    /** Lede: writes the box in [length] and [style] ([stylePrompt]: the style's words; null for Normal). */
    fun runBox(length: SummaryLength, style: SummaryStyle, stylePrompt: String?, again: Boolean = false) {
        val req = request as? SummaryRequest.Article ?: return
        _boxStyle.value = style
        val key = Triple(req.articleId, if (style == SummaryStyle.Normal) length else SummaryLength.Detailed, style)
        if (again) boxTexts.remove(key)
        _actionOnPhone.value = key in phoneWritten && key in boxTexts
        boxTexts[key]?.takeIf { !headlineOnly(req.html, req.title) }?.let { actionJob?.cancel(); _action.value = Triple(style.label, it, true); return }
        val prompt = when {
            style != SummaryStyle.Normal -> stylePrompt ?: style.prompt
            else -> length.instruction ?: BOX_PROMPT
        }
        actionJob?.cancel()
        _action.value = Triple(style.label, "", false)
        actionJob = viewModelScope.launch {
            val html = articleHtml?.takeIf { it.first == req.articleId }?.second
                ?: articleText.best(req.articleId, req.html).also { articleHtml = req.articleId to it }
            // Lede (owner, 21 Dec): the box says so too when there's only a headline.
            if (headlineOnly(html, req.title)) { _action.value = Triple(style.label, HEADLINE_ONLY, true); return@launch }
            var latest = ""
            phoneWritten -= key
            summarizer.runAction(prompt, req.title, html) { phoneWritten += key; _actionOnPhone.value = true }
                .catch { _actionOnPhone.value = false; _action.value = Triple(style.label, it.plainMessage("The AI could not answer."), true); latest = "" }
                .collect { latest = it; _action.value = Triple(style.label, it, false) }
            if (latest.isNotEmpty()) { _action.value = Triple(style.label, latest, true); boxTexts[key] = latest }
        }
    }

    fun start(newRequest: SummaryRequest) {
        // A different article or list starts a new conversation.
        val old = request
        val same =
            when {
                old is SummaryRequest.Article && newRequest is SummaryRequest.Article ->
                    old.articleId == newRequest.articleId
                old is SummaryRequest.Gist && newRequest is SummaryRequest.Gist ->
                    old.filterState == newRequest.filterState
                old is SummaryRequest.Stories && newRequest is SummaryRequest.Stories ->
                    old.items == newRequest.items
                else -> false
            }
        if (!same) {
            gistTexts.clear() // Lede
            _style.value = SummaryStyle.Normal // Lede: a new article starts in the Normal style
            askJob?.cancel()
            _asks.value = emptyList()
            actionJob?.cancel() // Lede
            _action.value = null // Lede
        }
        request = newRequest
        load()
    }

    /** Asks a question about the article (or the gist's list); the answer streams into [asks]. */
    fun ask(question: String) {
        val req = request ?: return
        val q = question.trim()
        if (q.isEmpty() || askJob?.isActive == true) return
        val history = _asks.value.filter { it.done && it.error == null }.map { it.question to it.answer }
        _asks.value = _asks.value + AskTurn(question = q)
        fun updateLast(change: (AskTurn) -> AskTurn) {
            _asks.value = _asks.value.toMutableList().also { list ->
                if (list.isNotEmpty()) list[list.lastIndex] = change(list.last())
            }
        }
        askJob =
            viewModelScope.launch {
                when (req) {
                        is SummaryRequest.Article -> {
                            // Lede (23 Dec): the whole article, also when the question comes before any summary
                            // (it used to be what the page showed, a teaser at times).
                            val html = articleHtml?.takeIf { it.first == req.articleId }?.second
                                ?: articleText.best(req.articleId, req.html).also { articleHtml = req.articleId to it }
                            // A video is asked about as before (the AI watches it, or reads its captions).
                            if (VideoCaptions.markedId(html) != null) summarizer.ask(req.title, html, history, q)
                            else askEngine.ask(req.articleId, req.title, html, history, q)
                        }
                        is SummaryRequest.Gist ->
                            summarizer.askGist(
                                req.filterState.group?.name ?: req.filterState.feed?.name,
                                gistItems,
                                history,
                                q,
                            )
                        is SummaryRequest.Stories -> summarizer.askGist(req.name, req.items, history, q)
                    }
                    .catch { e -> updateLast { it.copy(done = true, error = e.plainMessage("Error")) } }
                    .collect { text -> updateLast { it.copy(answer = text) } }
                updateLast { it.copy(done = true) }
            }
    }

    /** Write the summary again (Lede: replaces the saved one). */
    fun regenerate() {
        val req = request as? SummaryRequest.Article
        val st = _style.value
        if (req != null && st != SummaryStyle.Normal) { // Lede: writes this style again
            styled.remove(req.articleId to st)
            lastStylePrompt?.let { setStyle(st, it) }
            return
        }
        req?.let { summarizer.forgetSummary(it.articleId); phoneSummaries.remove(it.articleId) }
        gistTexts.remove(_gistDetailed.value) // Lede
        if (request is SummaryRequest.Gist) freshGist = true // Lede (12 Dec fixes, g): the one way to write the gist again
        load()
    }
    private var freshGist = false
    private var lastStylePrompt: String? = null

    fun retry() = load()

    /** Lede (owner, 21 Dec): only a headline (or a line or two) gives a made-up summary. */
    private fun headlineOnly(html: String, title: String?): Boolean =
        Jsoup.parse(html).text().replace(title.orEmpty(), "").trim().length < 280

    private fun load() {
        val req = request ?: return
        job?.cancel()
        _gistMarkedRead.value = null
        _sheetOnPhone.value = false
        if (!summarizer.canGenerate()) { // Lede: an online provider also works
            _state.value = SummaryUiState.NeedsModel
            return
        }
        when (req) {
            is SummaryRequest.Article -> {
                if (req.html.isBlank()) {
                    _state.value = SummaryUiState.Error("The article hasn't finished loading yet.")
                    return
                }
                // Lede: a summary written before shows at once (not for a story that is only a headline: an
                // older made-up one is skipped and the check below says so).
                summarizer.savedSummary(req.articleId)?.takeIf { !headlineOnly(req.html, req.title) }?.let {
                    _state.value = SummaryUiState.Streaming(it, done = true, null)
                    return
                }
                phoneSummaries[req.articleId]?.let {
                    _sheetOnPhone.value = true
                    _state.value = SummaryUiState.Streaming(it, done = true, null)
                    return
                }
                _state.value = SummaryUiState.Thinking()
                job =
                    viewModelScope.launch {
                        // A teaser is swapped for the full article first, so there's enough to
                        // summarise (fetched once, then kept like any full article).
                        val html =
                            articleHtml?.takeIf { it.first == req.articleId }?.second
                                ?: articleText.best(req.articleId, req.html).also {
                                    articleHtml = req.articleId to it
                                }
                        // Lede (owner, 21 Dec): only a headline (or a line or two) gives a made-up summary; say so instead.
                        if (headlineOnly(html, req.title)) {
                            _state.value = SummaryUiState.Error(HEADLINE_ONLY, canAsk = true)
                            return@launch
                        }
                        // A teaser whose full article has the story: a summary written before is still good.
                        summarizer.savedSummary(req.articleId)?.let { _state.value = SummaryUiState.Streaming(it, done = true, null); return@launch }
                        collect(summarizer.summarize(req.title, html) { _sheetOnPhone.value = true }, null)?.let {
                            if (_sheetOnPhone.value) phoneSummaries[req.articleId] = it else summarizer.saveSummary(req.articleId, it)
                        }
                    }
            }
            is SummaryRequest.Stories -> {
                if (req.items.isEmpty()) {
                    _state.value = SummaryUiState.Error("There are no stories here yet.")
                    return
                }
                gistItems = emptyList() // nothing to mark as read
                _state.value = SummaryUiState.Thinking(req.items.size)
                job = viewModelScope.launch { collect(summarizer.gist(req.name, req.items), articleCount = null) }
            }
            is SummaryRequest.Gist -> {
                _state.value = SummaryUiState.Thinking()
                job =
                    viewModelScope.launch {
                        val items = loadGistItems(req.filterState)
                        gistItems = items
                        if (items.isEmpty()) {
                            _state.value = SummaryUiState.Error("There are no articles in this list.")
                            return@launch
                        }
                        // Lede (12 Dec fixes, g): a gist already written for this list and unread set (on the card,
                        // or earlier here) is shown as it is; only Regenerate asks the AI again.
                        val key = GistMemory.Key(req.filterState, items.map { it.articleId }, _gistDetailed.value)
                        val fresh = freshGist.also { freshGist = false }
                        if (!fresh) GistMemory.get(key)?.let {
                            _state.value = SummaryUiState.Streaming(it, done = true, items.size)
                            return@launch
                        }
                        _state.value = SummaryUiState.Thinking(items.size)
                        val name = req.filterState.group?.name ?: req.filterState.feed?.name
                        collect(summarizer.gist(name, items, _gistDetailed.value), articleCount = items.size)?.let { GistMemory.put(key, it) }
                    }
            }
        }
    }

    /** Streams [flow] into the UI state. Returns the final text, or null if it failed. */
    private suspend fun collect(flow: Flow<String>, articleCount: Int?): String? {
        var latest = ""
        var failed = false
        flow
            .catch { e ->
                failed = true
                _state.value = SummaryUiState.Error(e.plainMessage(e.javaClass.simpleName))
            }
            .collect {
                latest = it
                _state.value = SummaryUiState.Streaming(it, done = false, articleCount)
            }
        if (failed) return null
        _state.value = SummaryUiState.Streaming(latest, done = true, articleCount)
        return latest
    }

    private suspend fun loadGistItems(filter: FilterState): List<GistItem> =
        withContext(Dispatchers.IO) {
            val accountId = accountService.getCurrentAccountId()
            val unread = filter.filter.isUnread()
            val starred = filter.filter.isStarred()
            val rows =
                when {
                    filter.group != null ->
                        articleDao.queryForGistByGroupId(
                            accountId, filter.group.id, unread, starred, GIST_LIMIT)
                    filter.feed != null ->
                        articleDao.queryForGistByFeedId(
                            accountId, filter.feed.id, unread, starred, GIST_LIMIT)
                    else -> articleDao.queryForGist(accountId, unread, starred, GIST_LIMIT)
                }
            rows.map {
                GistItem(it.article.id, it.feed.name, it.article.title, it.article.shortDescription, it.feed.icon)
            }
        }

    private val _line = MutableStateFlow<GistLine?>(null)
    /** Lede (12 Dec): the gist card's line (null until asked). */
    val line: StateFlow<GistLine?> = _line.asStateFlow()
    private var lineJob: Job? = null
    private var lineFilter: FilterState? = null

    private var lineItems: List<GistItem> = emptyList()
    private var lineKey: GistMemory.Key? = null

    /**
     * Lede (12 Dec fixes, g): the gist card opened for [filter]. Counts the list's articles (a database
     * read, no AI) and shows a gist already written for this list and unread set; otherwise it waits for
     * Write the gist ([writeLine]). Nothing here calls the summarizer.
     */
    fun prepareLine(filter: FilterState) {
        if (filter == lineFilter && lineJob?.isActive == true) return // still counting or writing
        lineFilter = filter
        if (!summarizer.canGenerate()) { _line.value = GistLine.NeedsModel; return }
        lineJob?.cancel()
        lineJob = viewModelScope.launch {
            val items = loadGistItems(filter)
            lineItems = items
            if (items.isEmpty()) { lineKey = null; _line.value = GistLine.Done(0, "Nothing unread here."); return@launch }
            val key = GistMemory.Key(filter, items.map { it.articleId }, false)
            lineKey = key
            val kept = GistMemory.get(key)
            _line.value = if (kept != null) GistLine.Done(items.size, GistMemory.firstLine(kept, false)) else GistLine.Ready(items.size)
        }
    }

    /**
     * Lede (12 Dec fixes, g): Write the gist on the card: writes the list's gist once (the same one The Lede
     * page shows, so Read the gist asks the AI nothing more) and shows its opening line.
     */
    fun writeLine() {
        val key = lineKey ?: return
        val items = lineItems
        val filter = lineFilter ?: return
        if (lineJob?.isActive == true) return
        if (!summarizer.canGenerate()) { _line.value = GistLine.NeedsModel; return }
        _line.value = GistLine.Writing(items.size, "")
        lineJob = viewModelScope.launch {
            var latest = ""
            var failed = false
            summarizer.gist(filter.group?.name ?: filter.feed?.name, items, false)
                .catch { e -> failed = true; _line.value = GistLine.Error(e.plainMessage("The AI could not answer.")) }
                .collect { latest = it; _line.value = GistLine.Writing(items.size, GistMemory.firstLine(it, true)) }
            if (!failed && latest.isNotBlank()) {
                GistMemory.put(key, latest)
                _line.value = GistLine.Done(items.size, GistMemory.firstLine(latest, false))
            }
        }
    }

    /** Lede (12 Dec): the articles the current gist was written from, in the numbered order the AI saw. */
    val gistArticles: List<GistItem> get() = gistItems

    /** Marks every article the gist was based on as read (synced to the account like a swipe). */
    fun markGistAsRead() {
        val ids = gistItems.map { it.articleId }.toSet()
        if (ids.isEmpty() || _gistMarkedRead.value != null) return
        _gistMarkedRead.value = ids.size
        viewModelScope.launch(Dispatchers.IO) {
            rssService.get().markStories(ids, isUnread = false) // Lede (audit, 26 Dec, F15)
        }
    }

    fun importModel(uri: Uri) {
        job?.cancel()
        summarizer.importModel(uri)
        importWatch?.cancel()
        importWatch =
            viewModelScope.launch {
                summarizer.modelState.collect { model ->
                    when (model) {
                        is ModelState.Importing ->
                            _state.value = SummaryUiState.Importing(model.progress)
                        is ModelState.Ready -> {
                            retry()
                            importWatch?.cancel()
                        }
                        is ModelState.ImportFailed -> {
                            _state.value = SummaryUiState.Error("Import failed: ${model.message}")
                            importWatch?.cancel()
                        }
                        ModelState.Missing -> Unit
                    }
                }
            }
    }

    /**
     * The name of this summary's reading aloud, so its button only controls (and shows) this
     * reading, not an article being read from its page, and the other way round.
     */
    val readKey: String
        get() =
            "summary:" +
                when (val req = request) {
                    is SummaryRequest.Article -> req.articleId
                    is SummaryRequest.Gist -> "gist"
                    is SummaryRequest.Stories -> "stories:" + req.name
                    null -> ""
                }

    /** Long press on read aloud: stop (this summary's reading only). */
    fun stopReading() {
        if (textToSpeechManager.sourceKey == readKey) textToSpeechManager.stop()
        startedReading = false
    }

    /** Reads the result aloud, or pauses or plays what is being read. */
    fun readAloud(text: String, title: String? = null, color: Int? = null) {
        val tts = textToSpeechManager
        // While this summary is being read aloud, the button pauses or plays it; otherwise it
        // starts reading the summary (stopping anything else being read).
        val mine = tts.sourceKey == readKey
        when {
            mine && tts.state is TextToSpeechManager.State.Reading -> tts.pause()
            mine && tts.state is TextToSpeechManager.State.Paused -> tts.resume()
            mine && tts.state == TextToSpeechManager.State.Preparing -> {}
            else -> {
                // Drop the bullet glyphs so they aren't read out.
                tts.readPlainText(
                    text.lines().joinToString("\n") { it.trimStart('•', '*', '-', ' ') },
                    title = title,
                    color = color,
                    key = readKey,
                )
                startedReading = true
            }
        }
    }

    /** Called when the sheet closes. */
    fun stop() {
        job?.cancel()
        askJob?.cancel()
        // An answer cut off by closing the sheet keeps what it had.
        _asks.value.lastOrNull()?.takeIf { !it.done }?.let { last ->
            _asks.value = _asks.value.dropLast(1) + last.copy(done = true)
        }
        importWatch?.cancel()
        // Closing the sheet stops the summary being read aloud (not an article read from its page).
        if (textToSpeechManager.sourceKey == readKey) textToSpeechManager.stop()
        startedReading = false
    }

    private companion object {
        const val GIST_LIMIT = 40
    }
}


/** Lede: what the summary box asks the AI for (Smart RSS's sections). */
internal const val BOX_PROMPT =
    "You write the summary box at the top of an article in a news reader app. Use exactly this layout, " +
        "in plain text with **bold** only where shown, and nothing before it:\n" +
        "Summary: 3 or 4 sentences on what the article reports and why it matters.\n" +
        "Key takeaways\n" +
        "• **A short label:** one sentence. (3 or 4 of these)\n" +
        "Timeline\n" +
        "– *When or which step:* what happened. (2 to 4 of these, in order; leave the whole Timeline " +
        "section out if the article has no order of events or steps)\n" +
        "Background: 2 or 3 sentences of context a reader needs: what the topic is and why it is studied " +
        "or debated. Keep background general and well known; do not invent specific facts.\n" +
        "Use only facts stated in the article for the summary, takeaways and timeline, and never invent " +
        "numbers, names, quotes or dates. If the article text looks cut off or behind a paywall, end with " +
        "the line: The article text looks incomplete."

private const val HEADLINE_ONLY = "This story is only a headline here, so there is nothing to summarise. Open the full article (▤) or the page first."
