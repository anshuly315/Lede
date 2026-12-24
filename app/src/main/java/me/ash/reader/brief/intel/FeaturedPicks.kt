package me.ash.reader.brief.intel

import android.content.Context
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Date
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.catch
import me.ash.reader.brief.ai.AiActions
import me.ash.reader.brief.ai.GemmaSummarizer
import me.ash.reader.brief.data.BriefArticleDao
import me.ash.reader.domain.repository.ArticleDao
import org.json.JSONArray
import org.json.JSONObject
import me.ash.reader.brief.backup.ledePrefs

/**
 * Lede: "AI picks after each refresh" (Settings → AI features → AI actions → Automatic). After new
 * articles come in, the AI picks up to 6 of today's stories worth reading, with a reason each.
 * They show in Briefing → Worth reading, and are starred if "Star the picks" is on.
 */
@Singleton
class FeaturedPicks
@Inject
constructor(
    @param:ApplicationContext private val context: Context,
    private val summarizer: GemmaSummarizer,
    private val briefDao: BriefArticleDao,
    private val articleDao: ArticleDao,
) {
    private val prefs get() = context.ledePrefs("lede_picks")

    /** Runs after a refresh, when the setting is on and an AI is ready. Never throws. */
    suspend fun afterRefresh(accountId: Int) {
        runCatching {
            if (!AiActions.picksAfterRefresh(context) || !summarizer.canGenerate()) return
            // At most once an hour, so several refreshes in a row don't keep the AI busy.
            if (System.currentTimeMillis() - prefs.getLong("time", 0) < 60 * 60_000L) return
            val day = Date(System.currentTimeMillis() - 86_400_000L)
            // Lede (owner, 24 Dec: "Tidy both"): headlines and opening lines only. It read up to 600 whole articles
            // from the database after every refresh, and used their feed, headline and first 220 letters.
            val pool = StoryClusters.group(briefDao.queryRecentLight(accountId, day, 600)).map { it.lead }.take(40)
            if (pool.size < 3) return
            val list = pool.mapIndexed { i, a -> "#${i + 1} [${a.feed.name}] ${a.article.title}. ${a.article.shortDescription.take(220)}" }.joinToString("\n")
            var text = ""
            summarizer.answer(summarizer.withLanguage(SYSTEM), "Articles:\n$list").catch { }.collect { text = it }
            val found = parse(text).mapNotNull { (n, why) -> pool.getOrNull(n - 1)?.let { it.article.id to why } }.distinctBy { it.first }
            if (found.isEmpty()) return
            prefs.edit {
                putLong("time", System.currentTimeMillis())
                putString("items", JSONArray(found.map { JSONObject().put("id", it.first).put("why", it.second) }).toString())
            }
            if (AiActions.starPicks(context)) {
                found.forEach { (id, _) -> articleDao.markAsStarredByArticleId(accountId, id, true) }
            }
        }
    }

    /** The last picks (article id, reason) and when they were made, if made in the last day. */
    fun latest(): Pair<Long, List<Pair<String, String>>>? {
        val time = prefs.getLong("time", 0)
        if (System.currentTimeMillis() - time > 86_400_000L) return null
        val raw = prefs.getString("items", null) ?: return null
        return runCatching {
            val a = JSONArray(raw)
            time to (0 until a.length()).map { a.getJSONObject(it).let { o -> o.getString("id") to o.optString("why") } }
        }.getOrNull()
    }

    companion object {
        val PICK_LINE = Regex("""#\s*(\d{1,2})\s*[:.)\-–]\s*(.+)""")

        fun parse(text: String): List<Pair<Int, String>> =
            PICK_LINE.findAll(text).mapNotNull { m ->
                m.groupValues[1].toIntOrNull()?.let { it to m.groupValues[2].trim().trimEnd('.') }
            }.toList()

        // Smart RSS's editor instruction, with a plain answer format the small on-device model gets right.
        const val SYSTEM =
            "You are an expert editor curating a featured reading list. Select the articles that are MOST " +
                "WORTH READING from the list. Be selective: it is better to return fewer articles than to include " +
                "mediocre or redundant ones. Prefer articles with significant importance or impact, genuinely new " +
                "information or insight, substance over superficiality, original reporting or expert analysis, and " +
                "lasting value. Reply with one line per pick, in the form \"#<number>: <why, at most 12 words>\", " +
                "best first, at most 6 picks. If nothing stands out, reply \"none\". Nothing else."
    }
}
