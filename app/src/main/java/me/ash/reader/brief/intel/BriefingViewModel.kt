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
) : ViewModel() {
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
            val (all, week) =
                withContext(Dispatchers.IO) {
                    val account = accountService.getCurrentAccountId()
                    val now = System.currentTimeMillis()
                    val wk = dao.queryRecentForFilters(account, Date(now - 7L * 86_400_000), 1500)
                    val cut = now - days * 86_400_000L
                    wk.filter { it.article.date.time >= cut } to wk
                }
            weekArticles = week
            stories.value = StoryClusters.group(all)
            loading.value = false
        }
    }

    fun key(s: Story) = s.lead.article.id

    /** "Where sources differ": one short AI read of how the outlets cover the same story. */
    fun compare(story: Story) {
        val k = key(story)
        if (compare.value[k]?.let { it.loading || it.text.isNotEmpty() } == true) return
        compare.value = compare.value + (k to AiText(loading = true))
        viewModelScope.launch {
            val body = story.articles.take(8).joinToString("\n") {
                "- ${it.feed.name}: ${it.article.title}. ${it.article.shortDescription.take(300)}"
            }
            run(
                SYS_COMPARE,
                "Reports of one story:\n$body",
                onUpdate = { t -> compare.value = compare.value + (k to AiText(t, loading = true)) },
                onDone = { t, e -> compare.value = compare.value + (k to AiText(t, false, e)) },
            )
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
            val body = picked.mapIndexed { i, a ->
                "[${i + 1}] ${a.feed.name}, ${a.article.title}. ${a.article.shortDescription.take(700)}"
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
                SYS_PICKS,
                "Articles:\n$list",
                onUpdate = { },
                onDone = { text, err ->
                    val found = PICK_LINE.findAll(text).mapNotNull { m ->
                        val n = m.groupValues[1].toIntOrNull() ?: return@mapNotNull null
                        pool.getOrNull(n - 1)?.let { it to m.groupValues[2].trim().trimEnd('.') }
                    }.distinctBy { it.first.article.id }.toList()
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
        val PICK_LINE = Regex("""#\s*(\d{1,2})\s*[:.)\-–]\s*(.+)""")
        // Smart RSS's editor instruction, with a plain answer format the small on-device model gets right.
        const val SYS_PICKS =
            "You are an expert editor curating a featured reading list. Select the articles that are MOST " +
                "WORTH READING from the list. Be selective: it is better to return fewer articles than to include " +
                "mediocre or redundant ones. Prefer articles with significant importance or impact, genuinely new " +
                "information or insight, substance over superficiality, original reporting or expert analysis, and " +
                "lasting value. Reply with one line per pick, in the form \"#<number>: <why, at most 12 words>\", " +
                "best first, at most 6 picks. If nothing stands out, reply \"none\". Nothing else."
        const val SYS_COMPARE =
            "You compare news reports of one story. In at most 4 short bullet points say what the outlets agree on and " +
                "where they differ in facts, numbers or framing. Use only the text given. If they do not differ, say so."
        const val SYS_ASK =
            "Answer the question using only the numbered sources. After each claim put the source number in square " +
                "brackets, like [2]. Be brief. If the sources do not answer the question, say exactly that and do not guess."
    }
}
