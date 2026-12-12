package me.ash.reader.brief.feeds.add

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.lastOrNull
import kotlinx.coroutines.withContext
import me.ash.reader.brief.ai.summarizerOf
import me.ash.reader.brief.feeds.WebFeed

/**
 * Lede (owner, 12 Dec): when "Follow any website" lists the wrong links, the AI (on-device model or the
 * online provider that is on) is shown the groups of similar links on the page and picks the one that
 * holds the stories. Its pick is saved as a CSS selector in the feed's address, so every later refresh
 * is plain reading of the page: the AI is asked once, when following, never at refresh.
 */
object WebFeedAi {

    fun ready(context: Context): Boolean = runCatching { summarizerOf(context).canGenerate() }.getOrDefault(false)

    /** The selector for the story list on [page], or null when the AI found none (or isn't set up). */
    suspend fun pickStories(context: Context, page: String, html: String): String? {
        val groups = withContext(Dispatchers.Default) { WebFeed.groups(page, html) }
        if (groups.isEmpty()) return null
        if (groups.size == 1) return groups.first().selector
        val ai = summarizerOf(context)
        if (!ai.canGenerate()) return null
        val prompt = buildString {
            append("Page: ").append(page).append("\n\n")
            groups.forEachIndexed { i, g ->
                append(i + 1).append(". (").append(g.size).append(" links) ")
                append(g.samples.joinToString(" | ")).append('\n')
            }
        }
        val answer = runCatching { ai.answer(SYSTEM, prompt).lastOrNull() }.getOrNull().orEmpty()
        val n = Regex("\\d+").find(answer)?.value?.toIntOrNull() ?: return null
        if (n == 0) return null
        return groups.getOrNull(n - 1)?.selector
    }

    private const val SYSTEM =
        "You are given numbered groups of links found on one web page, each with a few of its link texts. " +
            "Pick the group that is the page's list of articles, posts or news stories (headlines a reader " +
            "would follow), not menus, tags, categories, authors or footer links. " +
            "Answer with the group's number only. If none is a list of stories, answer 0."
}
