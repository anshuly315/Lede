package me.ash.reader.brief.foryou

import android.content.Context
import java.net.URLEncoder
import me.ash.reader.brief.backup.ledePrefs

/**
 * Lede (owner, 8 Dec, after NewsBlur's and Inoreader's Google News): Google News' own sections and
 * searches as feeds, in an edition (language and region). Used by Discover's For you and by Add feeds.
 */
object GoogleNews {
    enum class Edition(val label: String, val lang: String, val region: String) {
        IndiaEnglish("India · English", "en", "IN"),
        IndiaHindi("India · हिन्दी", "hi", "IN"),
        UsEnglish("United States · English", "en", "US"),
        UkEnglish("United Kingdom · English", "en", "GB"),
        World("World · English", "en", "US"),
        // Lede (owner, 19 Dec): more Indian editions, checked on 19 Dec (Kannada and Urdu fall back to Hindi, so not here).
        // Added at the end: the chosen edition is kept by its position.
        IndiaBengali("India · বাংলা", "bn", "IN"),
        IndiaMarathi("India · मराठी", "mr", "IN"),
        IndiaTamil("India · தமிழ்", "ta", "IN"),
        IndiaTelugu("India · తెలుగు", "te", "IN"),
        IndiaMalayalam("India · മലയാളം", "ml", "IN"),
        IndiaGujarati("India · ગુજરાતી", "gu", "IN"),
        IndiaPunjabi("India · ਪੰਜਾਬੀ", "pa", "IN");
        val hl get() = if (lang == "en") "en-$region" else lang
        val ceid get() = "$region:$lang"
    }

    enum class Section(val id: String, val label: String, val desc: String) {
        Top("", "Top stories", "Google's top stories now"),
        Nation("NATION", "India", "News from your country"),
        World("WORLD", "World", "International news"),
        Business("BUSINESS", "Business", "Markets, companies and the economy"),
        Technology("TECHNOLOGY", "Technology", "Tech and gadgets"),
        Science("SCIENCE", "Science", "Science and research"),
        Health("HEALTH", "Health", "Health and medicine"),
        Entertainment("ENTERTAINMENT", "Entertainment", "Films, TV and music"),
        Sports("SPORTS", "Sports", "Sport"),
    }

    private fun prefs(c: Context) = c.applicationContext.ledePrefs("brief_foryou")
    fun edition(c: Context): Edition = Edition.entries.getOrElse(prefs(c).getInt("edition", 0)) { Edition.IndiaEnglish }
    fun setEdition(c: Context, e: Edition) = prefs(c).edit().putInt("edition", e.ordinal).apply()

    fun sectionFeed(s: Section, e: Edition): String =
        if (s.id.isEmpty()) "https://news.google.com/rss?hl=${e.hl}&gl=${e.region}&ceid=${e.ceid}"
        else "https://news.google.com/rss/headlines/section/topic/${s.id}?hl=${e.hl}&gl=${e.region}&ceid=${e.ceid}"

    fun searchFeed(term: String, e: Edition, days: Int? = null): String {
        val q = URLEncoder.encode(if (days != null) "$term when:${days}d" else term, "UTF-8")
        return "https://news.google.com/rss/search?q=$q&hl=${e.hl}&gl=${e.region}&ceid=${e.ceid}"
    }
}
