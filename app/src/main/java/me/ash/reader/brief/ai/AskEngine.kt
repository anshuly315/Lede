package me.ash.reader.brief.ai

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import me.ash.reader.brief.data.BriefArticleDao
import me.ash.reader.brief.intel.StoryClusters
import me.ash.reader.domain.model.article.ArticleWithFeed
import me.ash.reader.domain.service.RssService

/**
 * Lede (owner, 23 Dec): "Ask about it", worked out in steps instead of one request with the start of the article.
 *
 * 1. The paragraphs of the article the question is about, from the whole of it ([AskTools.pick]).
 * 2. Other outlets' reports of the same story, from the reader's own feeds, read in their own words.
 * 3. Earlier coverage of its subject from the reader's feeds, oldest first: the background.
 * 4. With [AskReach.Web]: what a search outside the feeds finds ([AskWeb]): more reports, Wikipedia on who and
 *    what, the paper behind a study.
 * 5. The AI answers as an editor would: the answer first, the specifics with the source after each, who says what
 *    where the reports differ, the background marked as background, its own knowledge marked as its own.
 * 6. Code, not the AI, looks for the answer's numbers and quotes in what it was given and says which are not there.
 *
 * A small on-device model reads a short window, so it gets other reports or background only when the question
 * asks for them ([AskTools.intent]); the larger ones and an online provider get them whenever there are any.
 * With [AskReach.Feeds] (the start) nothing leaves the phone that did not before.
 */
@Singleton
class AskEngine
@Inject
constructor(
    @ApplicationContext private val context: Context,
    private val summarizer: GemmaSummarizer,
    private val dao: BriefArticleDao,
    private val rssService: RssService,
    private val articleText: ArticleText,
    private val web: AskWeb,
) {
    /** A report with where it is from: the reader's feeds, or the search outside them. */
    private class Report(val row: AskTools.Row, val outside: Boolean)

    /** The answer as it is written (a line saying what is being read comes first, while that takes time). */
    fun ask(
        articleId: String,
        title: String?,
        html: String,
        history: List<Pair<String, String>>,
        question: String,
    ): Flow<String> = flow {
        val q = question.take(500)
        val reach = AskReach.of(context)
        val budget = summarizer.askBudget()
        val small = budget < SMALL_BELOW
        val intent = AskTools.intent(q)

        // The conversation so far: the last turns in full, the questions before them in a line.
        val turns = history.map { it.first to it.second.substringBefore(FOOTER).trim() }
        val keep = if (small) 2 else 3
        val talk = buildString {
            val older = turns.dropLast(keep)
            if (older.isNotEmpty()) append("Asked earlier in this conversation: ").append(older.takeLast(6).joinToString("; ") { it.first.take(120) }).append("\n\n")
            for ((pq, pa) in turns.takeLast(keep)) {
                append("Question: ").append(pq.take(300)).append('\n')
                append("Answer: ").append(pa.take(if (small) 350 else 700)).append("\n\n")
            }
        }
        val room = (budget - talk.length - q.length - (if (small) 1_300 else 1_800)).coerceAtLeast(1_500)
        val paras = withContext(Dispatchers.Default) { AskTools.paragraphs(html) }

        // 2 and 3: what else the reader's feeds have on it.
        val self = if (reach == AskReach.Article) null else withContext(Dispatchers.IO) { runCatching { rssService.get().findArticleById(articleId) }.getOrNull() }
        val selfRow = self?.let { AskTools.Row(it.article.id, it.article.title, it.article.shortDescription, it.article.date.time, it.feed.name, it.article.link) }
        val wantSame = !small || intent == AskIntent.Compare
        val wantEarlier = !small || intent == AskIntent.Background
        val inFeeds = if (self != null && selfRow != null && (wantSame || wantEarlier)) withContext(Dispatchers.IO) { runCatching { find(self, selfRow, q) }.getOrDefault(AskTools.Related()) } else AskTools.Related()

        // 4: and what a search outside finds.
        var outside = AskWeb.Finds()
        if (reach == AskReach.Web && selfRow != null) {
            emit("Searching outside your feeds…")
            outside = withTimeoutOrNull(WEB_MS) { runCatching { web.find(selfRow, paras) }.getOrNull() } ?: AskWeb.Finds()
        }

        val same = if (!wantSame) emptyList() else
            (inFeeds.same.map { Report(it, false) } + outside.reports.map { Report(it, true) })
                .distinctBy { StoryClusters.outlet(it.row.feed) }.take(if (small) 2 else 5)
        val earlier = if (!wantEarlier) emptyList() else
            (inFeeds.earlier.map { Report(it, false) } + outside.earlier.map { Report(it, true) })
                .distinctBy { StoryClusters.tokens(it.row.title).sorted().joinToString(" ") }
                .sortedBy { it.row.date }.takeLast(if (small) 3 else 6)
        val references = if (small && intent != AskIntent.Background) emptyList() else outside.references.take(if (small) 1 else 2)
        val studies = if (small && intent == AskIntent.Compare) emptyList() else outside.studies.take(if (small) 1 else 2)

        // How the room is shared: the article keeps most of it unless the question is about the others.
        val refPer = if (small) 450 else 900
        val studyPer = if (small) 500 else 1_100
        val fixed = references.size * (refPer + 40) + studies.size * (studyPer + 120)
        val sameShare = when { same.isEmpty() -> 0.0; intent == AskIntent.Compare -> 0.45; intent == AskIntent.Background -> 0.15; else -> 0.22 }
        val earlierShare = when { earlier.isEmpty() -> 0.0; intent == AskIntent.Background -> 0.27; else -> 0.09 }
        val samePer = if (same.isEmpty()) 0 else ((room - fixed) * sameShare / same.size).toInt().coerceIn(350, 2_600)
        val earlierPer = if (earlier.isEmpty()) 0 else ((room - fixed) * earlierShare / earlier.size).toInt().coerceIn(140, 700)

        if (same.any { !it.outside }) emit(if (same.size == 1) "Reading another report of this story…" else "Reading ${same.size} other reports of this story…")
        val key = "$q ${title.orEmpty()}"
        val sameTexts = coroutineScope {
            same.map { r ->
                async(Dispatchers.IO) {
                    val text = if (r.outside) outside.texts[r.row.id].orEmpty() else textOf(r.row)
                    AskTools.pick(AskTools.paragraphs(text), key, room = samePer, lead = 1).text.ifBlank { r.row.desc.replace(Regex("\\s+"), " ").trim().take(samePer) }
                }
            }.awaitAll()
        }
        val earlierTexts = earlier.map { it.row.desc.replace(Regex("\\s+"), " ").trim().take(earlierPer) }

        // 1: the article itself, in what is left.
        val others = fixed + sameTexts.sumOf { it.length + 90 } + earlierTexts.sumOf { it.length + 110 }
        val picked = withContext(Dispatchers.Default) {
            AskTools.pick(paras, q, room = (room - others).coerceAtLeast(1_200), earlier = turns.takeLast(2).map { it.first })
        }

        // 5: the request.
        val day = SimpleDateFormat("d MMM yyyy", Locale.ENGLISH)
        val short = SimpleDateFormat("d MMM", Locale.ENGLISH)
        val user = buildString {
            append("Today is ").append(day.format(Date())).append(".\n\n")
            append("Article [A]")
            self?.let { append(": ").append(it.feed.name).append(", ").append(day.format(it.article.date)) }
            append('\n')
            if (!title.isNullOrBlank()) append("Title: ").append(title).append('\n')
            if (picked.partial) append("(The paragraphs closest to the question; […] marks text left out.)\n")
            append(picked.text).append("\n\n")
            if (same.isNotEmpty()) {
                append("Other reports of the same story:\n")
                same.forEachIndexed { i, r ->
                    append('[').append(i + 1).append("] ").append(outletName(r.row.feed)).append(", ").append(day.format(Date(r.row.date))).append(": ").append(r.row.title).append('\n')
                    if (sameTexts[i].isNotBlank()) append(sameTexts[i]).append('\n')
                    append('\n')
                }
            } else if (intent == AskIntent.Compare && reach != AskReach.Article) {
                append("Other reports of the same story: none were found.\n\n")
            }
            if (earlier.isNotEmpty()) {
                append("Earlier coverage, oldest first:\n")
                earlier.forEachIndexed { i, r ->
                    append("[B").append(i + 1).append("] ").append(day.format(Date(r.row.date))).append(", ").append(outletName(r.row.feed)).append(": ").append(r.row.title)
                    if (earlierTexts[i].isNotBlank()) append(". ").append(earlierTexts[i])
                    append('\n')
                }
                append('\n')
            } else if (intent == AskIntent.Background && reach != AskReach.Article) {
                append("Earlier coverage: none was found.\n\n")
            }
            if (references.isNotEmpty()) {
                append("Reference:\n")
                references.forEachIndexed { i, r -> append("[W").append(i + 1).append("] ").append(r.from).append(", ").append(r.title).append(": ").append(r.text.take(refPer)).append('\n') }
                append('\n')
            }
            if (studies.isNotEmpty()) {
                append("The research itself:\n")
                studies.forEachIndexed { i, s ->
                    append("[S").append(i + 1).append("] ").append(s.title)
                    if (s.where.isNotBlank() || s.year.isNotBlank()) append(" (").append(listOf(s.where, s.year).filter { it.isNotBlank() }.joinToString(", ")).append(')')
                    append(": ").append(s.abstract.take(studyPer)).append('\n')
                }
                append('\n')
            }
            append(talk)
            append("Question: ").append(q)
        }
        val searching = reach == AskReach.Web && AskSource.Gemini.on(context) && summarizer.online.canSearch()
        val system = buildString {
            append(SYS_BASE)
            if (same.isNotEmpty()) append(SYS_OTHERS)
            if (earlier.isNotEmpty()) append(SYS_EARLIER)
            if (references.isNotEmpty()) append(SYS_REFERENCE)
            if (studies.isNotEmpty()) append(SYS_STUDY)
            if (searching) append(SYS_SEARCH)
            append(if (reach == AskReach.Article) SYS_ONLY else SYS_OWN)
            append(if (same.isNotEmpty() || earlier.isNotEmpty() || references.isNotEmpty() || studies.isNotEmpty() || intent != AskIntent.Article) SYS_LONG else SYS_SHORT)
        }
        var last = ""
        val answer = if (searching) summarizer.answerSearching(summarizer.withLanguage(system), user) else summarizer.answer(summarizer.withLanguage(system), user)
        answer.collect { last = it; emit(it) }
        if (last.isBlank()) return@flow
        val searched = if (searching) summarizer.online.lastSearched else emptyList()

        // 6: what the answer says that the sources do not.
        val given = buildString {
            append(title.orEmpty()).append('\n').append(paras.joinToString("\n")).append('\n')
            append(day.format(Date())).append('\n') // the dates the request states count as given
            self?.let { append(day.format(it.article.date)).append('\n') }
            same.forEachIndexed { i, r -> append(r.row.title).append('\n').append(sameTexts[i]).append('\n').append(day.format(Date(r.row.date))).append('\n') }
            earlier.forEachIndexed { i, r -> append(r.row.title).append('\n').append(earlierTexts[i]).append('\n').append(day.format(Date(r.row.date))).append('\n') }
            references.forEach { append(it.title).append('\n').append(it.text.take(refPer)).append('\n') }
            studies.forEach { append(it.title).append('\n').append(it.year).append('\n').append(it.abstract.take(studyPer)).append('\n') }
            append(turns.joinToString("\n") { it.second })
        }
        val check = withContext(Dispatchers.Default) { AskTools.check(last, given, q) }
        val foot = buildString {
            if (same.isNotEmpty() || earlier.isNotEmpty() || references.isNotEmpty() || studies.isNotEmpty()) {
                append("*Read for this answer: [A] this article")
                same.forEachIndexed { i, r -> append(" · [").append(i + 1).append("] ").append(outletName(r.row.feed)).append(if (r.outside) " (web)" else "") }
                earlier.forEachIndexed { i, r -> append(" · [B").append(i + 1).append("] ").append(outletName(r.row.feed)).append(", ").append(short.format(Date(r.row.date))).append(if (r.outside) " (web)" else "") }
                references.forEachIndexed { i, r -> append(" · [W").append(i + 1).append("] ").append(r.from).append(": ").append(r.title) }
                studies.forEachIndexed { i, s -> append(" · [S").append(i + 1).append("] ").append(s.where.ifBlank { "the paper" }).append(if (s.year.isNotBlank()) " " + s.year else "") }
                append("*\n")
            }
            if (searched.isNotEmpty()) append("*Gemini also searched: ").append(searched.joinToString(", ")).append("*\n")
            if (intent == AskIntent.Compare && same.isEmpty() && reach != AskReach.Article) {
                append(if (reach == AskReach.Web) "*No other report of this story was found in your feeds or outside them.*\n" else "*No other report of this story was found in your feeds.*\n")
            }
            if (!check.clean) {
                val items = check.numbers + check.quotes.map { "“" + it.take(60) + (if (it.length > 60) "…" else "") + "”" }
                append(if (searched.isNotEmpty()) "*Not in what Lede read (it may come from Gemini's search): " else "*Not found in what was read: ")
                append(items.joinToString(", ")).append(". Check before relying on it.*\n")
            }
            cutLine()?.let { append(it).append('\n') }
        }
        if (foot.isNotEmpty()) emit(last.trimEnd() + FOOTER + foot.trimEnd())
    }

    /** A line saying the provider stopped the answer before its end, and why; null when it finished. */
    private fun cutLine(): String? {
        if (!summarizer.online.active()) return null
        return when (val cut = summarizer.online.lastCut) {
            "" -> null
            "length" -> "*The answer stops early: the model reached its length limit.*"
            "recitation" -> "*The answer stops early: Gemini ends an answer whose wording comes too close to a published text.*"
            "safety" -> "*The answer stops early: the provider's content filter ended it.*"
            "connection" -> "*The answer stops early: the connection ended before the model had finished. Ask again for the rest.*"
            else -> "*The answer stops early: the provider ended it ($cut).*"
        }
    }

    /**
     * Lede (owner, 23 Dec): "Where sources differ" on the Front page, from what each outlet wrote and not from its
     * headline and opening lines. One report an outlet, each read in its own words (the paragraphs about the story,
     * the ones with figures first), compared point by point with every outlet's version side by side. Then code
     * looks for the comparison's numbers and quotes in what was read, as it does for an answer.
     */
    fun compare(articles: List<ArticleWithFeed>): Flow<String> = flow {
        val budget = summarizer.askBudget()
        val small = budget < SMALL_BELOW
        val outlets = articles.distinctBy { StoryClusters.outlet(it.feed.name) }
        // Two reports from one outlet are still two reports: compared as they are when no second outlet has the story.
        val byOutlet = outlets.size >= 2
        val reports = (if (byOutlet) outlets else articles).take(if (small) 3 else 5)
        if (reports.size < 2) throw IllegalStateException("There is only one report of this story, so there is nothing to compare.")
        emit("Reading ${reports.size} reports…")
        val names = reports.map { if (byOutlet) outletName(it.feed.name) else it.feed.name }
        val per = ((budget - (if (small) 1_300 else 1_700)) / reports.size).coerceIn(450, 4_500)
        val key = reports.joinToString(" ") { it.article.title }
        val texts = coroutineScope {
            reports.map { r ->
                async(Dispatchers.IO) {
                    val a = r.article
                    val html = withTimeoutOrNull(FETCH_MS) { runCatching { articleText.best(a) }.getOrNull() }
                        ?: a.rawDescription.ifBlank { runCatching { dao.textOf(a.id) }.getOrNull().orEmpty() }
                    AskTools.pick(AskTools.paragraphs(html), key, room = per, lead = 2, figures = true).text
                        .ifBlank { a.shortDescription.replace(Regex("\\s+"), " ").trim().take(per) }
                }
            }.awaitAll()
        }
        if (texts.count { it.isNotBlank() } < 2) throw IllegalStateException("The reports could not be read. Tap again to retry.")
        // A report Lede has only the opening lines of cannot be said to leave something out.
        val thin = texts.map { it.length < THIN_BELOW }

        val day = SimpleDateFormat("d MMM yyyy", Locale.ENGLISH)
        val stamp = SimpleDateFormat("d MMM yyyy, HH:mm", Locale.ENGLISH)
        val user = buildString {
            append("Today is ").append(day.format(Date())).append(".\n\nReports of one story:\n\n")
            reports.forEachIndexed { i, r ->
                append('[').append(i + 1).append("] ").append(names[i]).append(", ").append(stamp.format(r.article.date)).append(": ").append(r.article.title).append('\n')
                if (thin[i]) append("(opening lines only)\n")
                append(texts[i]).append("\n\n")
            }
        }
        var last = ""
        summarizer.answer(summarizer.withLanguage(if (small) SYS_COMPARE_SMALL else SYS_COMPARE), user.trimEnd()).collect { last = it; emit(it) }
        if (last.isBlank()) throw IllegalStateException("The AI gave no answer. Tap again to retry.")

        val check = withContext(Dispatchers.Default) { AskTools.check(last, user) }
        val foot = buildString {
            append("*Read: ")
            reports.indices.forEach { i ->
                if (i > 0) append(" · ")
                append('[').append(i + 1).append("] ").append(names[i]).append(if (thin[i]) " (opening lines only)" else "")
            }
            val left = if (byOutlet) outlets.size - reports.size else articles.size - reports.size
            if (left > 0) append(" · ").append(left).append(" more not read")
            append("*\n")
            if (!check.clean) {
                val items = check.numbers + check.quotes.map { "“" + it.take(60) + (if (it.length > 60) "…" else "") + "”" }
                append("*Not found in what was read: ").append(items.joinToString(", ")).append(". Check before relying on it.*\n")
            }
            cutLine()?.let { append(it).append('\n') }
        }
        emit(last.trimEnd() + FOOTER + foot.trimEnd())
    }

    /** Other reports and earlier coverage of [self]'s story, among the reader's articles of the month before it. */
    private suspend fun find(self: ArticleWithFeed, row: AskTools.Row, question: String): AskTools.Related {
        val a = self.article
        val rows = dao.storyRows(a.accountId, Date(row.date - 30L * DAY), Date(row.date + 3L * DAY), 4_000)
            .map { AskTools.Row(it.id, it.title, it.shortDescription, it.date.time, it.feedName, it.link) }
        return withContext(Dispatchers.Default) { AskTools.related(row, rows, question) }
    }

    /** A report's text: the whole article where it can be had in a few seconds, else what the feed sent. */
    private suspend fun textOf(row: AskTools.Row): String {
        val article = runCatching { rssService.get().findArticleById(row.id)?.article }.getOrNull() ?: return row.desc
        val stored = article.rawDescription.ifBlank { article.shortDescription }
        return withTimeoutOrNull(FETCH_MS) { runCatching { articleText.best(article) }.getOrNull() } ?: stored
    }

    /** "The Hindu" from "The Hindu - National", in the feed's own capitals. */
    private fun outletName(feed: String): String =
        feed.split(" › ", " > ", " - ", " – ", " — ", " | ", ": ").first().trim().ifBlank { StoryClusters.outlet(feed) }

    companion object {
        /** Separates the answer from the lines the app adds under it (a rule the answer view does not draw). */
        const val FOOTER = "\n\n---\n"
        private const val DAY = 86_400_000L
        private const val FETCH_MS = 8_000L
        private const val WEB_MS = 14_000L
        /** Below this many characters in all, the model is a small on-device one. */
        private const val SMALL_BELOW = 6_000

        private const val SYS_BASE =
            "You are a sharp news editor answering a reader's question about an article, tagged [A]. Give the direct " +
                "answer in the first sentence. Then give the specifics that back it: names, numbers, dates and short " +
                "quotes, copied exactly as the sources write them, with the source tag after each fact, like [A]. Be " +
                "concrete; no filler such as \"the article discusses\". Never invent a number, a name or a quote. If " +
                "the sources do not answer the question, say so plainly first."
        private const val SYS_OTHERS =
            " Other outlets' reports of the same story are tagged [1], [2]. When they bear on the question, say " +
                "where the reports agree, where they differ in facts, numbers or emphasis, and what only one of them " +
                "reports, naming the outlet. If they do not differ, say that in one line."
        private const val SYS_EARLIER =
            " Earlier coverage is tagged [B1], [B2], with dates. When it helps, add a short paragraph that starts " +
                "with \"Background:\" and says what led to this, with the dates."
        private const val SYS_REFERENCE =
            " Reference entries are tagged [W1], [W2]. Use them for who or what something is and for its history, " +
                "with the tag."
        private const val SYS_STUDY =
            " The research paper the story reports is tagged [S1]. Say what the paper itself found and how (who was " +
                "studied, how many, what was measured), and where the article claims more or less than the paper does."
        private const val SYS_SEARCH =
            " You can search the web. Do so for background and to settle facts the sources leave open, and say " +
                "which facts come from your search."
        private const val SYS_OWN =
            " You may add what you know yourself, to explain a term or give context, only in a last paragraph that " +
                "starts with \"From general knowledge:\"; keep it to what you are sure of."
        private const val SYS_ONLY = " Use only the article; add nothing from outside it."
        private const val SYS_SHORT = " Write 2 to 5 sentences."

        /** A report shorter than this is its opening lines, not the report. */
        private const val THIN_BELOW = 400
        private const val SYS_COMPARE =
            "You are a news editor comparing how outlets report one story. Each report is tagged [1], [2], with its " +
                "outlet and when it was published. Answer in at most 6 short bullet points, each starting with two " +
                "or three words in bold that name the point. First, in one bullet, what all the reports agree on. " +
                "Then every point where they differ in facts, numbers, dates, names or quotes: give each outlet's " +
                "version side by side, naming the outlet and adding its tag, like \"The Hindu says 12 dead [1]; BBC " +
                "says at least 15 [2]\"; where the later report is probably just newer, say so. Then what only one " +
                "outlet reports. Last, if it is clear, how their emphasis differs. Copy numbers, names and quotes " +
                "exactly as the reports write them; never invent one. A report marked \"opening lines only\" is " +
                "incomplete, so do not say what it leaves out. If the reports do not differ, say so in one line."
        private const val SYS_COMPARE_SMALL =
            "You compare news reports of one story, tagged [1], [2]. In at most 4 short bullet points say what they " +
                "agree on, then where they differ in facts or numbers, giving each outlet's version with its tag, " +
                "then what only one reports. Copy numbers and names exactly; never invent one. If they do not " +
                "differ, say so in one line."
        private const val SYS_LONG = " Write at most three short paragraphs."
    }
}
