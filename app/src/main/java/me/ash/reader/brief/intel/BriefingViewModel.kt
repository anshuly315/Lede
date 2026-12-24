package me.ash.reader.brief.intel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.Date
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.ash.reader.brief.ai.GemmaSummarizer
import me.ash.reader.brief.data.BriefArticleDao
import me.ash.reader.domain.model.article.ArticleWithFeed
import me.ash.reader.domain.service.AccountService
import me.ash.reader.brief.ai.AskEngine
import me.ash.reader.brief.ai.AskTools
import me.ash.reader.domain.repository.GroupDao

enum class BriefingRange(val days: Int, val label: String) {
    Today(1, "Today"),
    Three(3, "3 days"),
    Week(7, "Week"),
}

enum class AskScope(val label: String) {
    All("All sources"),
    Story("This story"),
    Week("This week"),
}

/** Lede: a worked-out answer from the AI (text so far), or why there isn't one. */
data class AiText(val text: String = "", val loading: Boolean = false, val error: String? = null)

/** Lede: the "Worth reading" picks (article and the reason), or why there are none. */
data class WorthReading(val picks: List<Pair<ArticleWithFeed, String>>, val loading: Boolean, val note: String? = null)

/** An Ask AI answer and the numbered articles it was written from (the [n] in the text). */
data class AskResult(val question: String, val text: String, val sources: List<ArticleWithFeed>, val loading: Boolean, val error: String? = null)

@HiltViewModel
class BriefingViewModel
@Inject
constructor(
    private val summarizer: GemmaSummarizer,
    private val dao: BriefArticleDao,
    private val accountService: AccountService,
    private val featured: FeaturedPicks, // Lede
    private val groupDao: GroupDao, // Lede (owner, 19 Dec): folder names for the grouped Front page
    private val askEngine: AskEngine, // Lede (owner, 23 Dec): "Where sources differ" reads the reports themselves
) : ViewModel() {
    /** Lede (owner, 19 Dec): folder id to name, for the Front page's sections. */
    val groupNames = MutableStateFlow<Map<String, String>>(emptyMap())
    val range = MutableStateFlow(BriefingRange.Three)
    val stories = MutableStateFlow<List<Story>>(emptyList())
    val loading = MutableStateFlow(true)
    val compare = MutableStateFlow<Map<String, AiText>>(emptyMap())
    val ask = MutableStateFlow<AskResult?>(null)

    private var weekArticles: List<ArticleWithFeed> = emptyList()
    private var askJob: Job? = null

    fun canGenerate() = summarizer.canGenerate()

    init { load() }

    fun setRange(r: BriefingRange) { range.value = r; picks.value = null; load() }

    private fun load() {
        viewModelScope.launch {
            loading.value = true
            val days = range.value.days
            // Lede (23 Dec): the week's headlines and opening lines without the articles' text (it was 1,500 whole
            // articles), and the grouping off the main thread (it ran there and held the page still).
            val (grouped, week) =
                withContext(Dispatchers.IO) {
                    val account = accountService.getCurrentAccountId()
                    val now = System.currentTimeMillis()
                    val wk = dao.queryRecentLight(account, Date(now - 7L * 86_400_000), 1500)
                    groupNames.value = runCatching { groupDao.queryAll(account).associate { it.id to it.name } }.getOrDefault(emptyMap())
                    val cut = now - days * 86_400_000L
                    val all = wk.filter { it.article.date.time >= cut }
                    withContext(Dispatchers.Default) { StoryClusters.group(all) } to wk
                }
            weekArticles = week
            stories.value = grouped
            loading.value = false
            // Lede: the picks made after the last refresh, if "AI picks after each refresh" is on.
            if (picks.value == null) {
                featured.latest()?.let { (_, items) ->
                    val byId = week.associateBy { it.article.id }
                    val found = items.mapNotNull { (id, why) -> byId[id]?.let { it to why } }
                    if (found.isNotEmpty()) picks.value = WorthReading(found, false, "Picked after the last refresh")
                }
            }
        }
    }

    fun key(s: Story) = s.lead.article.id

    /** "Where sources differ": one short AI read of how the outlets cover the same story. */
    fun compare(story: Story) {
        val k = key(story)
        if (compare.value[k]?.let { it.loading || it.text.isNotEmpty() } == true) return
        compare.value = compare.value + (k to AiText(loading = true))
        viewModelScope.launch {
            if (!summarizer.canGenerate()) {
                compare.value = compare.value + (k to AiText("", false, "Set up an AI model (or an online provider) in Settings first."))
                return@launch
            }
            // Lede (owner, 23 Dec): from what each outlet wrote (it was the headline and 300 characters of each),
            // their figures side by side, and the same check an answer gets (AskEngine.compare).
            var latest = ""
            var failure: String? = null
            askEngine.compare(story.articles).catch { failure = it.message ?: "The AI could not answer." }.collect {
                latest = it
                compare.value = compare.value + (k to AiText(it, loading = true))
            }
            // A failure leaves no text, so the chip can be tapped again.
            compare.value = compare.value + (k to AiText(if (failure != null) "" else latest, false, failure))
        }
    }

    /** Ask AI: pick the most relevant articles, number them, and have the answer cite them. */
    fun ask(question: String, scope: AskScope, story: Story?) {
        askJob?.cancel()
        val q = question.trim()
        if (q.isEmpty()) return
        askJob = viewModelScope.launch {
            val pool =
                when (scope) {
                    AskScope.Story -> story?.articles ?: emptyList()
                    AskScope.Week -> weekArticles
                    AskScope.All -> stories.value.flatMap { it.articles }.ifEmpty { weekArticles }
                }
            val picked = if (scope == AskScope.Story) pool.take(8) else StoryClusters.retrieve(q, pool)
            if (picked.isEmpty()) {
                ask.value = AskResult(q, "", emptyList(), false, "None of your articles in this time range mention that, so there is nothing to answer from.")
                return@launch
            }
            ask.value = AskResult(q, "", picked, true)
            // Lede (owner, 23 Dec): where the model has the room, the three best matches are read in their own
            // words (the paragraphs the question is about), not only their opening lines.
            val roomy = summarizer.askBudget() >= 9_000
            val body = picked.mapIndexed { i, a ->
                // The list holds no text now (see load), so each of the three is read by its id.
                val text = if (roomy && i < 3) withContext(Dispatchers.IO) {
                    val html = a.article.rawDescription.ifBlank { runCatching { dao.textOf(a.article.id) }.getOrNull().orEmpty() }
                    AskTools.pick(AskTools.paragraphs(html), q, room = 1_800, lead = 1).text
                } else ""
                "[${i + 1}] ${a.feed.name}, ${a.article.title}. ${text.takeIf { it.length > 700 } ?: a.article.shortDescription.take(700)}"
            }.joinToString("\n\n")
            run(
                SYS_ASK,
                "Sources:\n$body\n\nQuestion: $q",
                onUpdate = { t -> ask.value = AskResult(q, t, picked, true) },
                onDone = { t, e -> ask.value = AskResult(q, t, picked, false, e) },
            )
        }
    }

    /** Lede: "Worth reading": the AI picks only the articles worth your time, each with a short reason. */
    val picks = MutableStateFlow<WorthReading?>(null)

    fun findWorthReading() {
        val pool = stories.value.map { it.lead }.take(40)
        if (pool.isEmpty()) { picks.value = WorthReading(emptyList(), false, "No stories in this time range yet."); return }
        picks.value = WorthReading(emptyList(), true)
        viewModelScope.launch {
            val list = pool.mapIndexed { i, a -> "#${i + 1} [${a.feed.name}] ${a.article.title}. ${a.article.shortDescription.take(220)}" }.joinToString("\n")
            run(
                FeaturedPicks.SYSTEM,
                "Articles:\n$list",
                onUpdate = { },
                onDone = { text, err ->
                    val found = FeaturedPicks.parse(text).mapNotNull { (n, why) ->
                        pool.getOrNull(n - 1)?.let { it to why }
                    }.distinctBy { it.first.article.id }
                    picks.value = WorthReading(found, false, err ?: if (found.isEmpty()) "Nothing stood out in this time range." else null)
                },
            )
        }
    }

    fun clearAsk() { askJob?.cancel(); ask.value = null }

    private suspend fun run(system: String, user: String, onUpdate: (String) -> Unit, onDone: (String, String?) -> Unit) {
        if (!summarizer.canGenerate()) {
            onDone("", "Set up an AI model (or an online provider) in Settings first.")
            return
        }
        var latest = ""
        var failure: String? = null
        summarizer.answer(summarizer.withLanguage(system), user).catch { failure = it.message ?: "The AI could not answer." }.collect {
            latest = it
            onUpdate(it)
        }
        onDone(latest, failure)
    }

    private companion object {
        const val SYS_ASK =
            "Answer the question using only the numbered sources. Give the direct answer first, then the specifics " +
                "that back it (names, numbers, dates) exactly as the sources give them. After each claim put the source " +
                "number in square brackets, like [2]. Where the sources differ, say which says what. If the sources do " +
                "not answer the question, say exactly that and do not guess. At most 6 sentences."
    }
}
