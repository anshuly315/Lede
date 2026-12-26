package me.ash.reader.brief.discover

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.ash.reader.brief.backup.ledePrefs
import org.json.JSONObject

/**
 * Lede (owner, 26 Dec): a subreddit's own picture. Reddit shows it to no app without a key, so it comes through the reader's
 * Redlisten key (one check, once per subreddit, and only while plenty are left) or their Reddit app key. It is kept with the other
 * pictures of Add feeds; without a key Reddit's sign stands for all of them, as before.
 */
internal object RedditIcons {
    private fun prefs(context: Context) = context.ledePrefs("lede_artwork")

    /** "space" for `https://www.reddit.com/r/space/.rss`; null for people, searches and several subreddits in one. */
    internal fun subreddit(url: String): String? = Regex("reddit\\.com/r/(\\w+)/", RegexOption.IGNORE_CASE).find(url)?.groupValues?.get(1)?.lowercase()

    /** The picture if it is known already; nothing is asked. */
    fun known(context: Context, url: String): String? = subreddit(url)?.let { prefs(context).getString("sub $it", null) }?.ifBlank { null }

    /** The picture for a subreddit that is being looked at or followed: known, or asked for this once. */
    suspend fun of(context: Context, url: String): String? = withContext(Dispatchers.IO) {
        val name = subreddit(url) ?: return@withContext null
        prefs(context).getString("sub $name", null)?.let { return@withContext it.ifBlank { null } }
        Redlisten.init(context)
        val now = System.currentTimeMillis()
        val said = try {
            when {
                RedditKey.configured -> RedditKey.get("r/$name/about", "raw_json=1")
                Redlisten.ready(now) && Redlisten.useNow(now).share < .5f -> String(Redlisten.ask(Redlisten.address("r/$name/about.json")).bytes)
                else -> null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if ((e as? Redlisten.Refused)?.unknown == true) "{}" else null // it has none: remembered, so it isn't asked again
        } ?: return@withContext null
        val icon = runCatching { iconIn(JSONObject(said).optJSONObject("data")) }.getOrNull()
        remember(context, name, icon)
        icon
    }

    /** Kept for good, so it is asked for once. */
    fun remember(context: Context, name: String, icon: String?) = prefs(context).edit { putString("sub " + name.lowercase(), icon.orEmpty()) }

    /** The picture in what Reddit says about a subreddit: its own, or the older small one. */
    fun iconIn(about: JSONObject?): String? = about?.let { d ->
        listOf("community_icon", "icon_img").firstNotNullOfOrNull { k -> d.optString(k).replace("&amp;", "&").substringBefore('?').takeIf { it.startsWith("https://") } }
    }
}
