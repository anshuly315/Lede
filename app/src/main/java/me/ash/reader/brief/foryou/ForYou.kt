package me.ash.reader.brief.foryou

import kotlinx.coroutines.flow.lastOrNull
import me.ash.reader.brief.motion.slowDrift
import me.ash.reader.brief.motion.tiltWithPhone
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.outlined.ExpandMore
import me.ash.reader.brief.motion.holdCapture // Lede (Batch E)
import androidx.compose.ui.draw.clipToBounds // Lede (Batch E)
import androidx.compose.foundation.gestures.detectHorizontalDragGestures // Lede (Batch E)

import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.combinedClickable
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Xml
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.material.icons.outlined.Info
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import kotlinx.coroutines.flow.first
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.ash.reader.R
import me.ash.reader.brief.ui.BriefDropdownMenu
import me.ash.reader.brief.ui.BriefLoading
import me.ash.reader.brief.ui.Corner
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.mutableFloatStateOf
import me.ash.reader.brief.ui.TextButton
import me.ash.reader.ui.component.base.DisplayText
import me.ash.reader.ui.component.base.FeedbackIconButton
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.theme.palette.onLight
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Locale
import me.ash.reader.brief.ui.openOrSay

/**
 * Brief You: "For you", a Discover-like page. Google has no public Discover feed, so this is built
 * from what Google does publish: its News search feeds, one per topic you pick. Nothing about you
 * is sent anywhere except the topic words. Not interested / Hide source are remembered on the phone.
 */
data class ForYouItem(
    val title: String,
    val link: String,
    val source: String,
    val publishedMs: Long,
    val topic: String,
)

object ForYouStore {
    private const val FILE = "brief_foryou"
    private val DEFAULT_TOPICS = listOf("Psychiatry", "Mental health", "Medical education", "Health policy India")

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    /** Lede: the size of Discover's stories, pinched with two fingers: 0 compact, 1 standard, 2 large. */
    /** Lede: 0 Headlines, 1 compact, 2 standard, 3 large, 4 Pictures (the old 0–2 scale moves up one). */
    fun cardLevel(context: Context): Float = prefs(context).run { if (contains("cardLevel5")) getFloat("cardLevel5", 2f) else getFloat("cardLevel", 1f) + 1f }
    fun setCardLevel(context: Context, level: Float) = prefs(context).edit().putFloat("cardLevel5", level).apply()

    /**
     * Lede (owner, 24 Dec, pick 7): "Swipe for earlier pictures" sat in faint grey over every day's photo for good.
     * It shows on the first three days' openings of Discover (once counted per run of the app), then no more.
     */
    private var swipeHintAsked = false
    private var swipeHintShows = false
    fun swipeHint(context: Context): Boolean {
        if (!swipeHintAsked) {
            swipeHintAsked = true
            val shown = prefs(context).getInt("swipeHintShown", 0)
            swipeHintShows = shown < 3
            if (swipeHintShows) prefs(context).edit().putInt("swipeHintShown", shown + 1).apply()
        }
        return swipeHintShows
    }

    /** Lede: open Discover's stories straight in the browser instead of the reader. */
    fun openInBrowser(context: Context): Boolean = prefs(context).getBoolean("openInBrowser", false)
    fun setOpenInBrowser(context: Context, on: Boolean) = prefs(context).edit().putBoolean("openInBrowser", on).apply()

    fun topics(context: Context): List<String> =
        prefs(context).getString("topics", null)?.split('\n')?.filter { it.isNotBlank() } ?: DEFAULT_TOPICS

    fun setTopics(context: Context, topics: List<String>) =
        prefs(context).edit().putString("topics", topics.joinToString("\n")).apply()

    fun hiddenLinks(context: Context): Set<String> = prefs(context).getStringSet("hiddenLinks", emptySet()) ?: emptySet()
    fun hiddenSources(context: Context): Set<String> = prefs(context).getStringSet("hiddenSources", emptySet()) ?: emptySet()

    fun hideLink(context: Context, link: String) =
        prefs(context).edit().putStringSet("hiddenLinks", (hiddenLinks(context) + link).toList().takeLast(500).toSet()).apply()

    fun hideSource(context: Context, source: String) =
        prefs(context).edit().putStringSet("hiddenSources", hiddenSources(context) + source).apply()
}

object ForYouFetcher {
    private val dateFormat get() = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss zzz", Locale.US)

    /** Google News' search feed for one topic, last week, in the chosen edition (Lede, 8 Dec). */
    suspend fun fetch(topic: String, edition: GoogleNews.Edition = GoogleNews.Edition.IndiaEnglish): List<ForYouItem> =
        fetchUrl(GoogleNews.searchFeed(topic, edition, days = 7), topic)

    /** Lede (owner, 8 Dec): any Google News feed (a section or a search), its stories in Google's order. */
    suspend fun fetchUrl(address: String, label: String): List<ForYouItem> = withContext(Dispatchers.IO) {
        runCatching {
            val url = URL(address)
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 15_000
                setRequestProperty("User-Agent", me.ash.reader.brief.net.LedeHttp.PAGE)
            }
            try {
                conn.inputStream.use { parse(it, label) }
            } finally {
                conn.disconnect()
            }
        }.getOrDefault(emptyList())
    }

    /** Lede (owner, 8 Dec): one of Google News' own sections; Top keeps Google's order, Newest sorts by time. */
    suspend fun forSection(section: GoogleNews.Section, edition: GoogleNews.Edition, top: Boolean): List<ForYouItem> {
        val list = fetchUrl(GoogleNews.sectionFeed(section, edition), section.label).take(60)
        return if (top) list else list.sortedByDescending { it.publishedMs }
    }

    /**
     * Google News links are redirects (news.google.com/rss/articles/...). This asks Google for the
     * real address the same way its own page does, so the story can be opened in the app. Null when
     * it can't be worked out (Google changed something, or no connection).
     */
    suspend fun resolve(link: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val id = Regex("articles/([^?/]+)").find(link)?.groupValues?.get(1) ?: return@runCatching null
            if (!link.contains("news.google.com")) return@runCatching link
            // 1. The article page carries a signature and timestamp for this story.
            val page = (URL("https://news.google.com/rss/articles/$id").openConnection() as HttpURLConnection).run {
                connectTimeout = 10_000; readTimeout = 15_000
                setRequestProperty("User-Agent", me.ash.reader.brief.net.LedeHttp.PAGE)
                try { inputStream.bufferedReader().readText() } finally { disconnect() }
            }
            val sg = Regex("data-n-a-sg=\"([^\"]+)\"").find(page)?.groupValues?.get(1) ?: return@runCatching null
            val ts = Regex("data-n-a-ts=\"([^\"]+)\"").find(page)?.groupValues?.get(1) ?: return@runCatching null
            // 2. The same call Google's page makes to turn it into the publisher's address.
            val inner = "[\"garturlreq\",[[\"X\",\"X\",[\"X\",\"X\"],null,null,1,1,\"US:en\",null,1,null,null,null,null,null,0,1],\"X\",\"X\",1,[1,1,1],1,1,null,0,0,null,0],\"$id\",$ts,\"$sg\"]"
            val outer = "[[[\"Fbv4je\"," + org.json.JSONObject.quote(inner) + ",null,\"generic\"]]]"
            val body = "f.req=" + URLEncoder.encode(outer, "UTF-8")
            val conn = (URL("https://news.google.com/_/DotsSplashUi/data/batchexecute").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 10_000; readTimeout = 15_000
                setRequestProperty("Content-Type", "application/x-www-form-urlencoded;charset=UTF-8")
                setRequestProperty("User-Agent", me.ash.reader.brief.net.LedeHttp.PAGE)
            }
            val response = try {
                conn.outputStream.use { it.write(body.toByteArray()) }
                conn.inputStream.bufferedReader().readText()
            } finally { conn.disconnect() }
            // The reply is ")]}'" then a JSON array whose first row holds, as text, [..., "<address>", ...].
            val json = org.json.JSONArray(response.substringAfter("\n\n"))
            val text = json.getJSONArray(0).getString(2)
            org.json.JSONArray(text).getString(1).takeIf { it.startsWith("http") }
        }.getOrNull()
    }

    private fun parse(stream: java.io.InputStream, topic: String): List<ForYouItem> {
        val parser = Xml.newPullParser()
        parser.setInput(stream, null)
        val out = mutableListOf<ForYouItem>()
        var title = ""; var link = ""; var date = 0L; var source = ""
        var inItem = false
        var event = parser.eventType
        while (event != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
            when (event) {
                org.xmlpull.v1.XmlPullParser.START_TAG -> when (parser.name) {
                    "item" -> { inItem = true; title = ""; link = ""; date = 0L; source = "" }
                    "title" -> if (inItem) title = parser.nextText()
                    "link" -> if (inItem) link = parser.nextText()
                    "pubDate" -> if (inItem) date = runCatching { dateFormat.parse(parser.nextText())?.time }.getOrNull() ?: 0L
                    "source" -> if (inItem) source = parser.nextText()
                }
                org.xmlpull.v1.XmlPullParser.END_TAG -> if (parser.name == "item") {
                    inItem = false
                    val clean = if (source.isNotBlank() && title.endsWith(" - $source")) title.removeSuffix(" - $source") else title
                    if (clean.isNotBlank() && link.isNotBlank()) out += ForYouItem(clean.trim(), link.trim(), source.trim(), date, topic)
                }
            }
            event = parser.next()
        }
        return out
    }

    /** Lede: Wikimedia's picture of the day (with who made it and under which licence), or null offline. */
    data class Picture(val url: String, val title: String, val artist: String?, val license: String?, val page: String?)

    /**
     * Lede: the picture already fetched today, so Discover opens with it in place instead of
     * swapping it in partway through the page sliding in.
     */
    @Volatile var cachedPicture: Picture? = null
        private set
    @Volatile private var cachedDay: String? = null

    private fun today(): String = java.text.SimpleDateFormat("yyyyMMdd", Locale.US).format(java.util.Date())

    /** The picture of the day, fetched once a day (and its image loaded), ready before Discover opens. */
    suspend fun warmPicture(context: android.content.Context) {
        val pic = pictureOfTheDay() ?: return
        runCatching {
            coil3.SingletonImageLoader.get(context).execute(coil3.request.ImageRequest.Builder(context).data(pic.url).build()) // Brief You: Coil 3
        }
    }

    suspend fun pictureOfTheDay(): Picture? {
        if (cachedDay == today()) cachedPicture?.let { return it }
        return fetchPictureOfTheDay()?.also { cachedPicture = it; cachedDay = today() }
    }

    private val olderPictures = java.util.concurrent.ConcurrentHashMap<Int, Picture>()

    /** Lede (Batch E): the picture of [daysBack] days ago (0 = today's), for swiping through the week's pictures. */
    suspend fun pictureForDay(daysBack: Int): Picture? {
        if (daysBack <= 0) return pictureOfTheDay()
        olderPictures[daysBack]?.let { return it }
        return fetchPictureOfTheDay(daysBack)?.also { olderPictures[daysBack] = it }
    }

    private suspend fun fetchPictureOfTheDay(startBack: Int = 0): Picture? = withContext(Dispatchers.IO) {
        val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
        for (back in startBack..startBack + 1) { // today's may not be out yet in UTC: fall back to yesterday's
            val c = cal.clone() as java.util.Calendar
            c.add(java.util.Calendar.DAY_OF_MONTH, -back)
            val day = String.format(Locale.US, "%04d/%02d/%02d", c.get(java.util.Calendar.YEAR), c.get(java.util.Calendar.MONTH) + 1, c.get(java.util.Calendar.DAY_OF_MONTH))
            val found = runCatching {
                val conn = (URL("https://en.wikipedia.org/api/rest_v1/feed/featured/$day").openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10_000; readTimeout = 15_000
                    setRequestProperty("User-Agent", me.ash.reader.brief.net.LedeHttp.APP)
                    setRequestProperty("Accept", "application/json")
                }
                val text = try { conn.inputStream.bufferedReader().readText() } finally { conn.disconnect() }
                val image = org.json.JSONObject(text).optJSONObject("image") ?: return@runCatching null
                if (image.optString("type", "image") == "video") return@runCatching null
                val url = (image.optJSONObject("thumbnail") ?: image.optJSONObject("image"))?.optString("source").orEmpty()
                if (url.isBlank()) return@runCatching null
                val artist = image.optJSONObject("artist")?.optString("text")?.takeIf { it.isNotBlank() }
                    ?: image.optJSONObject("credit")?.optString("text")?.takeIf { it.isNotBlank() }
                Picture(
                    url = url,
                    title = image.optJSONObject("description")?.optString("text").orEmpty(),
                    artist = artist,
                    license = image.optJSONObject("license")?.optString("type")?.takeIf { it.isNotBlank() },
                    page = image.optString("file_page").takeIf { it.isNotBlank() },
                )
            }.getOrNull()
            if (found != null) return@withContext found
        }
        null
    }

    /** Lede: a story's picture (its page's og:image), found by opening the story's real address. Null when there isn't one. */
    suspend fun imageFor(link: String): String? = metaFor(link, "").image.ifEmpty { null }

    /**
     * Lede (owner, 23 Dec): the picture and the summary a story's page gives of itself, read in the one request
     * the picture already took (the first 200 KB of the page). Kept by [DiscoverKept], so a story is asked once.
     */
    suspend fun metaFor(link: String, title: String): DiscoverKept.Meta {
        DiscoverKept.metaOf(link)?.let { return it }
        val found = withContext(Dispatchers.IO) {
            runCatching {
                val real = resolve(link) ?: return@runCatching null
                val conn = (URL(real).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8_000; readTimeout = 10_000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", me.ash.reader.brief.net.LedeHttp.PAGE)
                }
                val html = try {
                    conn.inputStream.use { ins ->
                        val buf = ByteArray(200_000)
                        var n = 0
                        while (n < buf.size) { val r = ins.read(buf, n, buf.size - n); if (r < 0) break; n += r }
                        DiscoverKept.decodePage(buf, n, conn.contentType)
                    }
                } finally { conn.disconnect() }
                DiscoverKept.pageMeta(html, real, title)
            }.getOrNull()
        } ?: DiscoverKept.Meta()
        DiscoverKept.putMeta(link, found)
        return found
    }

    private fun words(title: String): Set<String> =
        title.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).filter { it.length > 2 }.toSet()

    private fun alike(a: Set<String>, b: Set<String>): Boolean {
        if (a.isEmpty() || b.isEmpty()) return false
        val common = a.intersect(b).size.toFloat()
        return common / (a.size + b.size - common) >= 0.6f
    }

    /**
     * All topics at once, interleaved (one story from each in turn, newest first) so no topic floods
     * the page. The same story is shown once: a headline that reads (nearly) the same as one already
     * taken is dropped, whichever source or topic it came from.
     */
    suspend fun forYou(topics: List<String>, edition: GoogleNews.Edition = GoogleNews.Edition.IndiaEnglish, top: Boolean = false): List<ForYouItem> = coroutineScope {
        // Lede (owner, 8 Dec): Top keeps Google's own order for each topic (closer to what Google News shows); Newest sorts by time.
        val lists = topics.map { t -> async { fetch(t, edition).let { l -> if (top) l else l.sortedByDescending { it.publishedMs } }.take(if (top) 15 else 12) } }.awaitAll()
        val seenKeys = HashSet<String>()
        val seenWords = mutableListOf<Set<String>>()
        val result = mutableListOf<ForYouItem>()
        var i = 0
        while (lists.any { i < it.size }) {
            lists.forEach { l ->
                l.getOrNull(i)?.let {
                    val w = words(it.title)
                    val key = it.source.lowercase() + "|" + it.title.lowercase().take(60)
                    if (seenKeys.add(key) && seenWords.none { s -> alike(s, w) }) {
                        seenWords += w
                        result += it
                    }
                }
            }
            i++
        }
        result
    }
}

private fun ago(ms: Long): String {
    if (ms <= 0) return ""
    val min = ((System.currentTimeMillis() - ms) / 60_000).coerceAtLeast(0)
    return when {
        min < 60 -> "${min}m"
        min < 60 * 24 -> "${min / 60}h"
        else -> "${min / 60 / 24}d"
    }
}

@dagger.hilt.android.lifecycle.HiltViewModel
class ForYouViewModel @javax.inject.Inject constructor(
    private val readLater: me.ash.reader.brief.readlater.ReadLater,
    private val rssService: me.ash.reader.domain.service.RssService,
    private val rssHelper: me.ash.reader.infrastructure.rss.RssHelper,
    private val articles: me.ash.reader.brief.data.BriefArticleDao, // Lede
    private val ai: me.ash.reader.brief.ai.GemmaSummarizer, // Lede (owner, 19 Dec): names topic folders
) : androidx.lifecycle.ViewModel() {
    /** Lede (owner, 19 Dec): the AI's short folder name for [words]; null when no AI is set up or it fails. */
    suspend fun suggestFolderName(words: List<String>): String? {
        if (!ai.canGenerate()) return null
        return kotlinx.coroutines.withTimeoutOrNull<String?>(25_000) {
            ai.answer(
                "You name news folders. Reply with only the folder name: 1 to 4 words, Title Case, no quotes, no punctuation at the end.",
                "Words the folder's articles mention: " + words.joinToString(", "),
            ).lastOrNull()
        }?.lineSequence()?.firstOrNull { it.isNotBlank() }
    }

    /**
     * Lede (owner, 19 Dec: "google news only"): a new folder named [name] holding one Google News search feed
     * for [words] without [leaveOut], remembered as a topic folder. Returns a short message for a toast.
     */
    suspend fun makeTopicFolder(context: android.content.Context, name: String, words: List<String>, leaveOut: List<String>, edition: GoogleNews.Edition): String = runCatching {
        val url = GoogleNews.searchFeed(TopicFolders.query(words, leaveOut), edition)
        val result = rssHelper.searchFeed(url)
        val service = rssService.get()
        val groupId = service.addGroup(null, name)
        service.subscribe(
            searchedFeed = result.feed.apply { title = name },
            feedLink = result.feedLink,
            groupId = groupId,
            isNotification = false,
            isFullContent = false,
            isBrowser = false,
        )
        TopicFolders.add(context, TopicFolder(groupId, name, words, leaveOut))
        "Made the folder \"$name\" on the Feeds page"
    }.getOrElse { "Couldn't make the folder: " + (it.message ?: "no answer from Google News") }

    /** Brings the story into the app (as an unstarred article in "Saved Articles") and returns where to find it; null if that wasn't possible. */
    suspend fun bringIn(item: ForYouItem): me.ash.reader.brief.readlater.ReadLater.Saved? {
        // Lede (owner, 6 Dec evening): Trending's stories are often already in Lede (from feeds you follow): open that one.
        runCatching { articles.byLink(item.link) }.getOrNull()?.let { a ->
            return me.ash.reader.brief.readlater.ReadLater.Saved(a.id, a.feedId, a.title, item.source, a.img, null, alreadySaved = true)
        }
        if (!readLater.canSave()) return null
        val real = ForYouFetcher.resolve(item.link) ?: return null
        // Lede: kept even when the page couldn't be read now, so the story opens in Lede (its full text can be fetched there).
        return runCatching { readLater.save(real, item.title, star = false) }.getOrNull()
    }

    /** Lede: Save for later puts the story in the Saved group (not Starred). Returns a short message for a toast. */
    suspend fun saveForLater(item: ForYouItem): String {
        if (!readLater.canSave()) return "Saving needs a local account"
        val real = ForYouFetcher.resolve(item.link) ?: return "Couldn't open that story to save it"
        val saved = runCatching { readLater.save(real, item.title, star = false, forYou = true) }.getOrNull()
            ?: return "Couldn't save it"
        return if (saved.alreadySaved) "Already saved \u2726" else "Saved \u2726 (in Saved on the Feeds page)"
    }

    /** Lede (8 Dec): follows a feed address as given (Discover → Follow). Returns a short message for a toast. */
    suspend fun followFeed(url: String, name: String): String = runCatching {
        val result = rssHelper.searchFeed(url)
        if (rssService.get().isFeedExist(result.feedLink)) return@runCatching "Already following $name"
        val groupId = rssService.get().pullGroups().first().firstOrNull()?.id ?: return@runCatching "Couldn't add it"
        rssService.get().subscribe(
            searchedFeed = result.feed.apply { if (name.isNotBlank()) title = name },
            feedLink = result.feedLink,
            groupId = groupId,
            isNotification = false,
            isFullContent = false,
            isBrowser = false,
        )
        "Now following $name"
    }.getOrElse { "Couldn't follow $name" }

    /** Lede: follows the story's website (finds its feed from the address). Returns a short message for a toast. */
    suspend fun follow(item: ForYouItem): String {
        val real = ForYouFetcher.resolve(item.link) ?: return "Couldn't find that website"
        val origin = runCatching { java.net.URI(real).let { it.scheme + "://" + it.host } }.getOrNull()
            ?: return "Couldn't find that website"
        return runCatching {
            val result = rssHelper.searchFeed(origin)
            if (rssService.get().isFeedExist(result.feedLink)) return@runCatching "Already following ${item.source.ifBlank { origin }}"
            val groupId = rssService.get().pullGroups().first().firstOrNull()?.id ?: return@runCatching "Couldn't add it"
            rssService.get().subscribe(
                searchedFeed = result.feed,
                feedLink = result.feedLink,
                groupId = groupId,
                isNotification = false,
                isFullContent = false,
                isBrowser = false,
            )
            "Now following ${item.source.ifBlank { origin }}"
        }.getOrElse { "This website has no feed to follow" }
    }
}

private enum class Day { Today, Yesterday, Earlier }

private fun dayOf(ms: Long): Day {
    if (ms <= 0) return Day.Earlier
    val cal = java.util.Calendar.getInstance().apply {
        set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0)
        set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
    }
    val today = cal.timeInMillis
    return when {
        ms >= today -> Day.Today
        ms >= today - 24L * 60 * 60 * 1000 -> Day.Yesterday
        else -> Day.Earlier
    }
}

/**
 * Lede: the For you header from the mockups (final1), full width under the status bar with the back
 * arrow on the picture. Glass off (B): Wikimedia's picture of the day, sharp, darkened at the
 * bottom, "For you", the date and the credit. Glass on (G): the same picture blurred, with a frosted
 * card holding "For you" and the top story ("TOP STORY · SOURCE · 2h", its headline, "Tap to read"),
 * and the credit under it.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun PictureHeader(todayPicture: ForYouFetcher.Picture, top: ForYouItem?, onBack: () -> Unit, onOpenTop: (ForYouItem) -> Unit, onPictureShown: (ForYouFetcher.Picture) -> Unit = {}) {
    val context = LocalContext.current
    // Lede (Batch E): swipe the picture sideways for the week's earlier pictures (and back); the old one
    // melts away (blurs, sags and drips down as it fades) while the new one comes into focus.
    var daysBack by remember { mutableStateOf(0) }
    var picture by remember { mutableStateOf(todayPicture) }
    var previous by remember { mutableStateOf<ForYouFetcher.Picture?>(null) }
    val melt = remember { androidx.compose.animation.core.Animatable(1f) }
    val morph = remember { me.ash.reader.brief.motion.FluidMorph() } // Lede: Zenith's fluid morph (Android 13+)
    var meltDir by remember { mutableStateOf(1f) }
    var meltSeed by remember { mutableStateOf(0f) }
    val pictureScope = androidx.compose.runtime.rememberCoroutineScope()
    LaunchedEffect(todayPicture) { if (daysBack == 0) picture = todayPicture }
    fun showDay(back: Int) {
        val b = back.coerceIn(0, 6)
        if (b == daysBack) return
        meltDir = if (b > daysBack) 1f else -1f
        meltSeed = (System.nanoTime() % 1000L) / 100f
        daysBack = b
        pictureScope.launch {
            val next = ForYouFetcher.pictureForDay(b) ?: return@launch
            if (next.url == picture.url) return@launch
            runCatching { coil3.SingletonImageLoader.get(context).execute(coil3.request.ImageRequest.Builder(context).data(next.url).build()) } // Brief You: Coil 3
            previous = picture
            picture = next
            onPictureShown(next)
            melt.snapTo(0f)
            melt.animateTo(1f, androidx.compose.animation.core.tween(me.ash.reader.brief.motion.FluidMorph.DURATION_MS, easing = me.ash.reader.brief.motion.FluidMorph.Easing))
            previous = null
        }
    }
    val classic = me.ash.reader.brief.ui.style.BriefStyle.design == me.ash.reader.brief.ui.style.DesignStyle.Classic
    val glass = me.ash.reader.brief.ui.glass.glassActive()
    val credit = listOfNotNull("Picture of the day", "Wikimedia Commons", picture.artist?.let { "Photo: $it" }, picture.license).joinToString(" \u00b7 ")
    val date = remember { java.text.SimpleDateFormat("EEEE, d MMMM", java.util.Locale.getDefault()).format(java.util.Date()) }
    val openCredit = Modifier.clickable(enabled = picture.page != null) {
        picture.page?.let { context.openOrSay { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(it)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
    }
    val titleStyle = MaterialTheme.typography.displaySmall.copy(
        fontWeight = FontWeight.Bold,
        fontFamily = if (classic) FontFamily.Serif else MaterialTheme.typography.displaySmall.fontFamily,
    )
    // Lede: tap the picture to see it clearly (the card and blur fade away; tap again to bring them
    // back); press and hold to see it full screen.
    var revealed by remember { mutableStateOf(false) }
    var fullScreen by remember { mutableStateOf(false) }
    val blurDp by androidx.compose.animation.core.animateDpAsState(if (glass && !revealed) 22.dp else 0.dp, androidx.compose.animation.core.tween(me.ash.reader.brief.ui.LedeDuration.Standard), label = "pictureBlur")
    val overlay by androidx.compose.animation.core.animateFloatAsState(if (revealed) 0f else 1f, androidx.compose.animation.core.tween(me.ash.reader.brief.ui.LedeDuration.Standard), label = "pictureOverlay")
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    Box(Modifier.fillMaxWidth().height(me.ash.reader.brief.ui.adaptive.shortSafeHeight(330.dp)).clipToBounds() // Lede (adaptive UI, phase 3): no taller than 45% of a short window
        .pointerInput(Unit) {
            var dx = 0f
            detectHorizontalDragGestures(
                onDragStart = { dx = 0f },
                onHorizontalDrag = { change, d -> change.consume(); dx += d },
                onDragEnd = { if (kotlin.math.abs(dx) > 80.dp.toPx()) showDay(daysBack + if (dx < 0) 1 else -1) },
            )
        }) {
        val m = melt.value
        val fluid = morph.supported
        me.ash.reader.ui.component.base.RYAsyncImage(
            modifier = Modifier.matchParentSize()
                .slowDrift().tiltWithPhone() // Lede (9 Dec, #30, #29): drifts slowly, tilts with the phone
                .then(if (blurDp > 0.dp) Modifier.blur(blurDp) else Modifier)
                .graphicsLayer {
                    val p = previous
                    if (p != null && fluid) {
                        // Zenith's fluid morph: the new picture starts warped and settles sharp
                        val ease = (1f - m) * (1f - m)
                        scaleX = 1f + 0.045f * ease; scaleY = scaleX
                        renderEffect = morph.effect(true, m, meltDir, meltSeed, size.width, size.height)
                    } else if (p != null) {
                        alpha = m
                        renderEffect = if ((1f - m) > 0.02f) androidx.compose.ui.graphics.BlurEffect(16.dp.toPx() * (1f - m), 16.dp.toPx() * (1f - m)) else null
                    } else renderEffect = null
                },
            data = picture.url,
            contentScale = ContentScale.Crop,
            contentDescription = picture.title,
        )
        previous?.let { old ->
            me.ash.reader.ui.component.base.RYAsyncImage(
                modifier = Modifier.matchParentSize()
                    .graphicsLayer {
                        if (fluid) {
                            // ...while the old one melts away through a noise mask from the middle out
                            val sm = m * m * (3f - 2f * m)
                            scaleX = 1f + 0.035f * sm; scaleY = scaleX
                            compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
                            renderEffect = morph.effect(false, m, meltDir, meltSeed, size.width, size.height)
                        } else {
                            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0f)
                            scaleY = 1f + 0.35f * m * m
                            translationY = 30.dp.toPx() * m
                            alpha = (1f - m).coerceIn(0f, 1f)
                            renderEffect = if (m > 0.02f) androidx.compose.ui.graphics.BlurEffect(22.dp.toPx() * m, 22.dp.toPx() * m) else null
                        }
                    },
                data = old.url,
                contentScale = ContentScale.Crop,
                contentDescription = null,
            )
        }
        if (daysBack > 0 || (previous == null && ForYouStore.swipeHint(context))) Text(
            if (daysBack == 0) "Swipe for earlier pictures" else "$daysBack day${if (daysBack == 1) "" else "s"} ago",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.75f),
            modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(top = 18.dp, end = 16.dp).graphicsLayer { alpha = overlay },
        )
        Box(
            Modifier.matchParentSize().combinedClickable(
                onClickLabel = "Show the picture",
                onLongClickLabel = "Full screen",
                onClick = { revealed = !revealed },
                onLongClick = { haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); fullScreen = true },
            )
        )
        Box(
            Modifier.matchParentSize().graphicsLayer { alpha = overlay }.background(
                if (glass) Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.15f), Color.Black.copy(alpha = 0.35f)))
                else Brush.verticalGradient(0.0f to Color.Black.copy(alpha = 0.30f), 0.30f to Color.Transparent, 0.55f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.78f))
            )
        )
        IconButton(onClick = onBack, modifier = Modifier.statusBarsPadding().padding(start = 4.dp, top = 4.dp)) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.back), tint = Color.White)
        }
        if (fullScreen) PictureFullScreen(picture, previous, melt.value, morph, meltDir, meltSeed, credit, onSwipe = { step -> showDay(daysBack + step) }) { fullScreen = false }
        if (revealed) {
            // Only the credit while the picture is shown clearly.
            Text(credit, style = MaterialTheme.typography.labelSmall, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.BottomStart).padding(16.dp).background(Color.Black.copy(alpha = 0.35f), RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 4.dp).then(openCredit))
        }
        if (glass) {
            Column(Modifier.align(Alignment.BottomStart).padding(16.dp).graphicsLayer { alpha = overlay }) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White.copy(alpha = 0.20f),
                    border = androidx.compose.foundation.BorderStroke(0.8.dp, Color.White.copy(alpha = 0.50f)),
                    modifier = Modifier.fillMaxWidth().then(if (top != null) Modifier.clickable { onOpenTop(top) } else Modifier),
                ) {
                    Column(Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
                        Text(stringResource(R.string.for_you), style = titleStyle, color = Color.White)
                        if (top != null) {
                            Text(
                                listOf("TOP STORY", top.source.uppercase(), ago(top.publishedMs)).filter { it.isNotBlank() }.joinToString(" \u00b7 "),
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                                color = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.padding(top = 8.dp),
                            )
                            Text(top.title, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
                            Text("Tap to read \u2192", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.8f), modifier = Modifier.padding(top = 6.dp))
                        } else {
                            Text(date, style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.9f))
                        }
                    }
                }
                Text(credit, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp, start = 4.dp).then(openCredit))
            }
        } else {
            Column(Modifier.align(Alignment.BottomStart).padding(start = 24.dp, end = 24.dp, bottom = 16.dp).graphicsLayer { alpha = overlay }) {
                Text(stringResource(R.string.for_you), style = titleStyle, color = Color.White)
                Text(date, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.9f))
                Text(credit, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f), maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 14.dp).then(openCredit))
            }
        }
    }
}

/** Lede: the picture of the day full screen: pinch to zoom, drag to move, its title and credit at the bottom. */
/**
 * The picture full screen. Lede (owner, 8 Dec): swiping sideways changes the picture here too, with the
 * same fluid melt as the header (Zenith's, as when a song's cover changes); pinch to zoom stays.
 */
@Composable
private fun PictureFullScreen(
    picture: ForYouFetcher.Picture,
    previous: ForYouFetcher.Picture?,
    melt: Float,
    morph: me.ash.reader.brief.motion.FluidMorph,
    meltDir: Float,
    meltSeed: Float,
    credit: String,
    onSwipe: (Int) -> Unit,
    onClose: () -> Unit,
) {
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onClose,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        var scale by remember { mutableStateOf(1f) }
        var offset by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
        LaunchedEffect(picture.url) { scale = 1f; offset = androidx.compose.ui.geometry.Offset.Zero }
        val zoom = androidx.compose.foundation.gestures.rememberTransformableState { z, pan, _ ->
            scale = (scale * z).coerceIn(1f, 5f)
            offset = if (scale == 1f) androidx.compose.ui.geometry.Offset.Zero else offset + pan
        }
        val fluid = morph.supported
        val still = me.ash.reader.brief.ui.style.BriefStyle.paper || me.ash.reader.brief.ui.style.LedeMotion.factor == 0f
        var drag by remember { mutableStateOf(0f) }
        val swipe by androidx.compose.runtime.rememberUpdatedState(onSwipe) // Lede: the newest day, not the one the dialog opened on
        Box(Modifier.fillMaxSize().background(Color.Black)
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { drag = 0f },
                    onHorizontalDrag = { change, d -> if (scale == 1f) { change.consume(); drag += d } },
                    onDragEnd = { if (kotlin.math.abs(drag) > 56.dp.toPx()) swipe(if (drag < 0) 1 else -1); drag = 0f },
                    onDragCancel = { drag = 0f },
                )
            }) {
            me.ash.reader.ui.component.base.RYAsyncImage(
                modifier = Modifier.fillMaxSize()
                    // Lede (owner, 8 Dec): the pinch took every one-finger drag, so the swipe never reached the page; it pans only when zoomed in.
                    .transformable(zoom, canPan = { scale > 1f })
                    .graphicsLayer {
                        scaleX = scale; scaleY = scale; translationX = offset.x + drag * 0.25f; translationY = offset.y
                        val p = previous
                        if (p != null && fluid && !still) {
                            val ease = (1f - melt) * (1f - melt)
                            scaleX = scale * (1f + 0.045f * ease); scaleY = scaleX
                            renderEffect = morph.effect(true, melt, meltDir, meltSeed, size.width, size.height)
                        } else if (p != null && !still) {
                            alpha = melt
                            renderEffect = null
                        } else renderEffect = null
                    },
                data = picture.url,
                contentScale = ContentScale.Fit,
                contentDescription = picture.title,
            )
            if (previous != null && !still) me.ash.reader.ui.component.base.RYAsyncImage(
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    if (fluid) {
                        val sm = melt * melt * (3f - 2f * melt)
                        scaleX = 1f + 0.035f * sm; scaleY = scaleX
                        compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
                        renderEffect = morph.effect(false, melt, meltDir, meltSeed, size.width, size.height)
                    } else alpha = (1f - melt).coerceIn(0f, 1f)
                },
                data = previous.url,
                contentScale = ContentScale.Fit,
                contentDescription = null,
            )
            IconButton(onClick = onClose, modifier = Modifier.statusBarsPadding().padding(8.dp)) {
                Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.close), tint = Color.White)
            }
            Column(
                Modifier.align(Alignment.BottomStart).fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f))))
                    .navigationBarsPadding().padding(20.dp)
            ) {
                if (picture.title.isNotBlank()) picture.title.let { Text(it, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis) }
                Text(credit, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text("Swipe for other days", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.6f), modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
@Suppress("DEPRECATION")
@Composable
fun ForYouPage(onBack: () -> Unit, onOpenArticle: ((String) -> Unit)? = null, viewModel: ForYouViewModel = androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel()) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var topics by remember { mutableStateOf(ForYouStore.topics(context)) }
    var reload by remember { mutableIntStateOf(0) }
    var hiddenLinks by remember { mutableStateOf(ForYouStore.hiddenLinks(context)) }
    var hiddenSources by remember { mutableStateOf(ForYouStore.hiddenSources(context)) }
    var addVisible by remember { mutableStateOf(false) }
    var folderSheetFor by remember { mutableStateOf<List<String>?>(null) } // Lede (owner, 19 Dec): the New topic folder sheet, with these topics picked
    var askFolderFor by remember { mutableStateOf<String?>(null) } // Lede (owner, 19 Dec): "Make a folder for …?" after adding a topic
    var infoVisible by remember { mutableStateOf(false) }
    var opening by remember { mutableStateOf<String?>(null) }
    var picture by remember { mutableStateOf(ForYouFetcher.cachedPicture) } // Lede: ready from the warm-up
    var shownPicture by remember { mutableStateOf<ForYouFetcher.Picture?>(null) } // Lede (Batch E): the picture swiped to
    // Lede (owner, 6 Dec): For you / Trending (Trending moved here from Add feeds).
    val trendingMode = false // Lede (owner, 8 Dec): Trending is on the Front page now (FrontTrending)
    val followMode = false // Lede (owner, 8 Dec, later): the Follow tab was tried and taken out the same day
    var optionsVisible by remember { mutableStateOf(false) }
    var trendingWindow by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableIntStateOf(1) }
    // Lede (owner, 8 Dec, after NewsBlur's and Inoreader's Google News): edition, Top or Newest, and Google's sections.
    var edition by remember { mutableStateOf(GoogleNews.edition(context)) }
    var topOrder by remember { mutableStateOf(context.getSharedPreferences("brief_foryou", Context.MODE_PRIVATE).getBoolean("top", true)) }
    var section by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<String?>(null) } // null: your topics
    // Lede (owner, 23 Dec): the page opens with the list it showed last (DiscoverKept) and fetches behind it. A page
    // that comes back from a story finds the very list it was showing (shownStamp is kept with the page), so the
    // reader is where they were, with no fetching and no placeholders.
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    var shownStamp by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableLongStateOf(0L) }
    val startKey = remember { DiscoverKept.key(section, topics, edition.name, topOrder) }
    val startList = remember { DiscoverKept.atOnce(startKey, shownStamp) }
    var shownKey by remember { mutableStateOf(if (startList != null) startKey else null) }
    var items by remember { mutableStateOf(startList?.items ?: emptyList()) }
    var loading by remember { mutableStateOf(startList == null) }
    var reloadDone by remember { mutableIntStateOf(0) }
    // story link -> its page's picture and summary ("" = none); what is already known is there from the first frame
    val images = remember { androidx.compose.runtime.mutableStateMapOf<String, String>().apply { items.forEach { st -> DiscoverKept.metaOf(st.link)?.let { put(st.link, it.image) } } } }
    val summaries = remember { androidx.compose.runtime.mutableStateMapOf<String, String>().apply { items.forEach { st -> DiscoverKept.metaOf(st.link)?.let { put(st.link, it.summary) } } } }
    val sharedSummaries by remember { androidx.compose.runtime.derivedStateOf { DiscoverKept.shared(summaries.values) } } // a site's blurb on several stories
    // Lede (owner, 8 Dec): with no topics the page was empty; it shows Google News' Top stories until you add one.
    LaunchedEffect(topics.isEmpty()) { if (topics.isEmpty() && section == null) section = GoogleNews.Section.Top.name }
    val trends = if (trendingMode) me.ash.reader.brief.feeds.add.rememberTrending(listOf(12, 24, 24 * 7)[trendingWindow]) else null
    LaunchedEffect(trends) { trends?.forEach { t -> if (images[t.item.link].isNullOrEmpty()) images[t.item.link] = t.item.image.orEmpty() } }
    val trendItems = remember(trends) {
        trends?.distinctBy { it.item.link }?.map { t -> ForYouItem(t.item.title, t.item.link, t.source + if (t.sources > 1) " · ${t.sources} sites" else "", t.item.date, "Trending") } // distinct: the list keys by link
    }
    val toast: (String) -> Unit = { me.ash.reader.brief.motion.ledeToast(context, it) }

    var inBrowser by remember { mutableStateOf(ForYouStore.openInBrowser(context)) }
    // Lede: pinch the stories smaller (a compact list with small pictures) or bigger (large pictures).
    var cardLevel by remember { mutableFloatStateOf(ForYouStore.cardLevel(context)) }
    // Lede: Headlines … Pictures. The size changes only when the pinch has gone well past a step, so a
    // pinch redraws the stories only when the size really changes (not on every frame), and a finger
    // resting near a boundary doesn't flick between two sizes.
    var shownSize by remember { androidx.compose.runtime.mutableIntStateOf(kotlin.math.round(cardLevel).toInt().coerceIn(0, 4)) }
    val cardSize = shownSize
    val openStory: (ForYouItem) -> Unit = { item ->
        if (inBrowser) {
            // Lede: straight to the web page in the browser; nothing is saved.
            runCatching { uriHandlerOpen(context, item.link) }
        } else if (opening == null) {
            opening = item.link
            scope.launch {
                val saved = viewModel.bringIn(item)
                opening = null
                if (saved != null && onOpenArticle != null) {
                    onOpenArticle(saved.articleId) // Lede: Back returns here, not to the Saved list
                } else if (saved != null) {
                    context.startActivity(
                        Intent(context, me.ash.reader.infrastructure.android.MainActivity::class.java)
                            .putExtra(me.ash.reader.ui.page.common.ExtraName.ARTICLE_ID, saved.articleId)
                            .putExtra(me.ash.reader.ui.page.common.ExtraName.FEED_ID, saved.feedId)
                    )
                } else {
                    // Couldn't bring it in: the browser still has it.
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.link)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                }
            }
        }
    }

    LaunchedEffect(Unit) { picture = ForYouFetcher.pictureOfTheDay() }
    LaunchedEffect(topics, reload, edition, topOrder, section) {
        val key = DiscoverKept.key(section, topics, edition.name, topOrder)
        val manual = reload != reloadDone
        reloadDone = reload
        fun show(kept: DiscoverKept.Kept) { items = kept.items; shownKey = key; shownStamp = kept.savedMs; DiscoverKept.setShown(key, kept) }
        // A new list is not put under a reader who has scrolled on; it is there at the next opening.
        fun nearTop() = listState.firstVisibleItemIndex <= 2
        var have = shownKey == key && items.isNotEmpty()
        val kept = DiscoverKept.read(context, key)
        if (kept != null && (!have || (kept.savedMs != shownStamp && nearTop()))) { show(kept); have = true }
        loading = !have
        val now = System.currentTimeMillis()
        if (have && !manual && kept != null && now - kept.savedMs < DiscoverKept.FRESH_MS) return@LaunchedEffect
        val sec = GoogleNews.Section.entries.firstOrNull { it.name == section }
        val fresh = if (sec != null) ForYouFetcher.forSection(sec, edition, topOrder) else ForYouFetcher.forYou(topics, edition, topOrder)
        if (fresh.isNotEmpty()) {
            val newest = DiscoverKept.write(context, key, fresh)
            if (!have || manual || nearTop()) show(newest)
        } else if (!have) {
            items = emptyList(); shownKey = key
        } else if (kept != null && (manual || now - kept.savedMs > 3_600_000L)) {
            toast("Couldn't refresh Discover. These are the stories from " + android.text.format.DateUtils.getRelativeTimeSpanString(kept.savedMs, now, android.text.format.DateUtils.MINUTE_IN_MILLIS) + ".")
        }
        loading = false
    }
    me.ash.reader.brief.ai.FewerTopics.init(context)
    val shown = me.ash.reader.brief.ai.FewerTopics.sink(items.filter { it.link !in hiddenLinks && it.source !in hiddenSources }) { it.title } // Lede: "See fewer" topics last
    // Pictures: the hero first, then the next few, a few at a time (each needs the story's page).
    val pictureCount = if (cardSize == 4) 30 else 10 // Lede: Pictures needs more of them
    LaunchedEffect(shown.take(pictureCount).map { it.link }) {
        DiscoverKept.loadMeta(context) // Lede (23 Dec): what earlier openings found, so those stories are not asked again
        val gate = kotlinx.coroutines.sync.Semaphore(3)
        var found = false
        try {
            coroutineScope {
                shown.take(pictureCount).forEach { s ->
                    val known = DiscoverKept.metaOf(s.link)
                    if (known != null) { images[s.link] = known.image; summaries[s.link] = known.summary }
                    else if (images[s.link] == null) launch {
                        gate.acquire()
                        try {
                            val m = ForYouFetcher.metaFor(s.link, s.title) // the picture and, from the same page, the summary
                            images[s.link] = m.image; summaries[s.link] = m.summary
                            if (!m.empty) found = true
                        } finally { gate.release() }
                    }
                }
            }
        } finally {
            if (found) kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) { DiscoverKept.saveMeta(context) }
        }
    }

    val classicStyle = me.ash.reader.brief.ui.style.BriefStyle.design == me.ash.reader.brief.ui.style.DesignStyle.Classic
    val glassStyle = me.ash.reader.brief.ui.glass.glassActive()

    // Lede: the story's actions, for its ⋮ and for the hold menu (Batch E).
    @Composable
    fun androidx.compose.foundation.layout.ColumnScope.storyMenu(item: ForYouItem, close: () -> Unit) {
                            DropdownMenuItem(
                                text = { Text("Save for later") },
                                onClick = {
                                    close()
                                    scope.launch { toast(viewModel.saveForLater(item)) }
                                },
                            )
                            if (item.source.isNotBlank()) {
                                DropdownMenuItem(
                                    text = { Text("Follow ${item.source}") },
                                    onClick = {
                                        close()
                                        scope.launch { toast(viewModel.follow(item)) }
                                    },
                                )
                            }
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.for_you_not_interested)) },
                                onClick = {
                                    close()
                                    ForYouStore.hideLink(context, item.link)
                                    hiddenLinks = ForYouStore.hiddenLinks(context)
                                },
                            )
                            if (item.source.isNotBlank()) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.for_you_hide_source, item.source)) },
                                    onClick = {
                                        close()
                                        ForYouStore.hideSource(context, item.source)
                                        hiddenSources = ForYouStore.hiddenSources(context)
                                    },
                                )
                            }
                            }

    @Composable
    fun StoryCard(item: ForYouItem, hero: Boolean) {
        var menu by remember { mutableStateOf(false) }
        val cap = me.ash.reader.brief.motion.rememberHoldCapture() // Lede (Batch E)
        val image = images[item.link]?.takeIf { it.isNotEmpty() }
        val compact = cardSize == 1 && !hero
        val large = cardSize >= 3
        if (cardSize == 0 && !hero) { // Lede: Headlines: one line per story, the same row (size, margins) as the lists' Headlines
            val look = me.ash.reader.brief.list.ListLook.current().copy(showIcon = false, showTime = true)
            me.ash.reader.brief.list.HeadlineRow(
                look = look, feedName = item.source, feedIconUrl = null, title = item.title, timeLabel = ago(item.publishedMs),
                isStarred = false, onClick = { openStory(item) },
                onLongClick = { if (me.ash.reader.brief.motion.HoldMenu.enabled) me.ash.reader.brief.motion.openHoldMenu(cap, onTap = { openStory(item) }) { close -> storyMenu(item, close) } else menu = true },
                modifier = Modifier.fillMaxWidth().holdCapture(cap),
            )
            if (menu) BriefDropdownMenu(expanded = true, onDismissRequest = { menu = false }) { storyMenu(item) { menu = false } }
            return
        }
        Surface(
            shape = RoundedCornerShape(if (classicStyle) 0.dp else if (glassStyle) 28.dp else Corner.Small),
            color = when {
                classicStyle -> Color.Transparent
                glassStyle -> MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                else -> MaterialTheme.colorScheme.surfaceContainerHigh
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (classicStyle) 0.dp else 16.dp, vertical = if (classicStyle) 0.dp else 4.dp)
                .holdCapture(cap) // Lede (Batch E): held, the card lifts and its menu grows from it
                .combinedClickable(
                    onClick = { openStory(item) },
                    onLongClick = {
                        if (me.ash.reader.brief.motion.HoldMenu.enabled) me.ash.reader.brief.motion.openHoldMenu(cap, onTap = { openStory(item) }) { close -> storyMenu(item, close) }
                        else menu = true
                    },
                ),
        ) {
            Column {
                if (image != null && (hero || !classicStyle) && !compact) {
                    me.ash.reader.ui.component.base.RYAsyncImage(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (hero) (if (large) 260.dp else 200.dp) else if (large) 220.dp else 150.dp)
                            .then(if (classicStyle) Modifier.clipToBounds() else Modifier.clip(RoundedCornerShape(topStart = if (glassStyle) 28.dp else Corner.Small, topEnd = if (glassStyle) 28.dp else Corner.Small)))
                            .then(if (hero) Modifier.tiltWithPhone() else Modifier), // Lede (9 Dec, #29): the lead picture tilts with the phone
                        data = image,
                        contentScale = ContentScale.Crop,
                    )
                }
                Row(modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp), verticalAlignment = Alignment.Top) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            listOf(item.source, ago(item.publishedMs)).filter { it.isNotBlank() }.joinToString(" · "),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            item.title,
                            style = if (hero || large) MaterialTheme.typography.titleLarge else if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                            maxLines = if (hero) 5 else if (compact) 3 else 4,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                        // Lede (owner, 23 Dec): what the story's own page says it is about, at the sizes with room for it.
                        val summary = summaries[item.link]?.takeIf { it.isNotEmpty() && it !in sharedSummaries && (hero || cardSize >= 2) }
                        if (summary != null) {
                            Text(
                                summary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = if (hero || large) 3 else 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                        if (opening == item.link) {
                            Text(
                                stringResource(R.string.for_you_opening),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                        if (topics.size >= 2) { // the topic only says something when you follow more than one
                            Text(
                                item.topic,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                    }
                    if (compact && image != null) { // Lede: the compact size keeps a small picture beside the title
                        me.ash.reader.ui.component.base.RYAsyncImage(
                            modifier = Modifier.padding(start = 12.dp, top = 2.dp).size(64.dp).clip(RoundedCornerShape(Corner.Inner)),
                            data = image,
                            contentScale = ContentScale.Crop,
                        )
                    }
                    Box {
                        IconButton(onClick = { menu = true }) {
                            Icon(Icons.Outlined.MoreVert, contentDescription = "More options")
                        }
                        BriefDropdownMenu(expanded = menu, onDismissRequest = { menu = false }) { storyMenu(item) { menu = false } }
                    }
                }
            }
        }
    }

    // Lede: full-bleed header (picture or scene) under the status bar, so no top bar.
    DiscoverPictureTheme(shownPicture ?: picture) { // Lede (Batch E): Discover in the colours of the picture shown
    androidx.compose.material3.Surface(color = MaterialTheme.colorScheme.surface onLight MaterialTheme.colorScheme.inverseOnSurface) {
        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) { // Lede (adaptive UI): was Box; the list's own width decides the columns
            // Lede (adaptive UI, two-column pages): from 960 dp of list width (beside the rail) the stories go two to a
            // row, capped at 1040 dp; below that one column centred at 640 dp; on a phone no change.
            val pageCols = me.ash.reader.brief.ui.adaptive.ledePageColumns(maxWidth)
            val wideSide = pageCols.side // Lede (adaptive UI, phase 3): centred on wider windows, scrolls full width
            val picCols = me.ash.reader.brief.ui.adaptive.ledeColumns(minOf(maxWidth, if (pageCols.two) me.ash.reader.brief.ui.adaptive.LedeWidth.TwoColumn else me.ash.reader.brief.ui.adaptive.LedeWidth.List) - 32.dp, phone = 2, minTile = 200.dp, max = 4) // Lede (adaptive UI, phase 3): photos two to a row on a phone
            LazyColumn(state = listState, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = wideSide), modifier = Modifier.pointerInput(Unit) {
                // Lede: two fingers pinch the stories bigger or smaller; one finger scrolls as before.
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                    var pinched = false // Lede
                    do {
                        val event = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                        if (event.changes.count { it.pressed } >= 2) {
                            pinched = true
                            val zoom = event.calculateZoom()
                            if (zoom > 0f && zoom != 1f) {
                                cardLevel = (cardLevel + kotlin.math.ln(zoom) * 2.2f).coerceIn(0f, 4f)
                                if (kotlin.math.abs(cardLevel - shownSize) > 0.65f) shownSize = kotlin.math.round(cardLevel).toInt().coerceIn(0, 4)
                            }
                            event.changes.forEach { it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                    if (pinched) {
                        ForYouStore.setCardLevel(context, shownSize.toFloat()) // Lede: saved once, when the fingers lift
                        cardLevel = shownSize.toFloat()
                    }
                }
            }) {
                item {
                    // The picture of the day when there is one; otherwise the same header Briefing has.
                    val pic = picture
                    if (pic != null) PictureHeader(pic, shown.firstOrNull(), onBack, openStory, onPictureShown = { shownPicture = it })
                    else me.ash.reader.brief.ui.BriefingHeader(stringResource(R.string.for_you), countLine = null, onBack = onBack)
                }
                item { // Lede (owner, 8 Dec, later): one thin line: the two tabs, and on the right a small menu (For you) or Today | This week (Trending)
                    var sectionOpen by remember { mutableStateOf(false) }
                    val nation = if (edition.region == "IN") "India" else "Your country"
                    fun nameOf(sec: GoogleNews.Section) = if (sec == GoogleNews.Section.Nation) nation else sec.label
                    @Composable fun word(text: String, on: Boolean, small: Boolean = false, onClick: () -> Unit) {
                        Column(Modifier.clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null, onClick = onClick).padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text, style = if (small) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleSmall, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                            if (!small) Box(Modifier.padding(top = 4.dp).size(width = 28.dp, height = 2.dp).background(if (on) MaterialTheme.colorScheme.primary else Color.Transparent))
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 8.dp, top = 4.dp).height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                        // Lede (owner, 8 Dec): Trending moved to the Front page, so there are no tabs here.
                        // Lede (owner, 8 Dec): no second "Discover" under the header; the section menu is the line's own label.
                        Box {
                            Row(Modifier.clickable { sectionOpen = true }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(GoogleNews.Section.entries.firstOrNull { it.name == section }?.let { nameOf(it) } ?: "Your topics", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                Icon(Icons.Outlined.ExpandMore, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                            }
                            me.ash.reader.brief.ui.BriefDropdownMenu(expanded = sectionOpen, onDismissRequest = { sectionOpen = false }) {
                                androidx.compose.material3.DropdownMenuItem(text = { Text("Your topics") }, onClick = { section = null; sectionOpen = false })
                                GoogleNews.Section.entries.forEach { sec -> androidx.compose.material3.DropdownMenuItem(text = { Text(nameOf(sec)) }, onClick = { section = sec.name; sectionOpen = false }) }
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = { optionsVisible = true }) { Icon(Icons.Outlined.Tune, contentDescription = "Discover options", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp)) }
                    }
                    androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                }
                if (followMode) item { Spacer(Modifier.height(24.dp)) } else run {
                val listed = if (trendingMode) trendItems.orEmpty() else shown // Lede
                if (if (trendingMode) trendItems == null else loading) {
                    item {
                        me.ash.reader.brief.motion.SkeletonRows(6) // Lede (9 Dec, #25): story-shaped placeholders that shine
                    }
                } else if (trendingMode && listed.isEmpty()) {
                    item { Text("Nothing trending in this window yet.", modifier = Modifier.padding(24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                } else if (shown.isEmpty() && !trendingMode) {
                    item {
                        Text(
                            stringResource(if (topics.isEmpty()) R.string.for_you_no_topics else R.string.for_you_empty),
                            modifier = Modifier.padding(24.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    // The newest story is the hero; the rest follow under Today / Yesterday / Earlier.
                    // With glass and a picture, the top story is already on the header's card (G).
                    val topInHeader = glassStyle && picture != null && !trendingMode
                    val rest = if (topInHeader) listed.drop(1) else listed
                    val hero = rest.firstOrNull()
                    if (hero != null) item(key = "hero-" + hero.link) { StoryCard(hero, hero = true) }
                    val grouped = rest.drop(1).groupBy { dayOf(it.publishedMs) }
                    Day.entries.forEach { day ->
                        val list = grouped[day].orEmpty()
                        if (list.isNotEmpty()) {
                            item(key = "day-" + day.name) {
                                me.ash.reader.ui.component.base.Subtitle(
                                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                                    text = day.name,
                                )
                            }
                            if (cardSize == 4) { // Lede: Pictures, two to a row
                                items(list.chunked(picCols), key = { "pics-" + it.first().link }) { pair ->
                                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        pair.forEach { st ->
                                            DiscoverPictureTile(st, images[st.link]?.takeIf { it.isNotEmpty() }, Modifier.weight(1f)) { openStory(st) }
                                        }
                                        repeat(picCols - pair.size) { Spacer(Modifier.weight(1f)) } // Lede (adaptive UI): was one Spacer for an odd story out
                                    }
                                }
                            } else if (pageCols.two) { // Lede (adaptive UI, two-column pages): two stories to a row, top-aligned
                                items(list.chunked(2), key = { "pair-" + it.first().link }) { pair ->
                                    me.ash.reader.brief.ui.adaptive.PairedCardsRow(
                                        inner = if (classicStyle) 0.dp else 16.dp,
                                        left = { StoryCard(pair[0], hero = false) },
                                        right = pair.getOrNull(1)?.let { st -> { StoryCard(st, hero = false) } },
                                    )
                                }
                            } else items(list, key = { it.link }) { StoryCard(it, hero = false) }
                        }
                    }
                }
                } // Lede: end of the story list (not on Follow)
                item { Spacer(Modifier.height(96.dp)) } // Lede (24 Dec): was 48, less than the AI Gist button, which then hid the last story's menu
            }

            // Lede (24 Dec, seen on the phone): once the picture has scrolled away, the stories ran under the clock and
            // the status icons with nothing behind them. From then on a strip in the page's colour sits behind them.
            val pastHeader by remember { androidx.compose.runtime.derivedStateOf { listState.firstVisibleItemIndex > 0 } }
            val stripColour = MaterialTheme.colorScheme.surface onLight MaterialTheme.colorScheme.inverseOnSurface
            androidx.compose.animation.AnimatedVisibility(
                visible = pastHeader, enter = androidx.compose.animation.fadeIn(), exit = androidx.compose.animation.fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                Box(Modifier.fillMaxWidth().windowInsetsTopHeight(androidx.compose.foundation.layout.WindowInsets.statusBars).background(stripColour))
            }

            // Lede: the AI on Discover's stories: their gist, and questions about them.
            var showGist by remember { mutableStateOf(false) }
            if (shown.isNotEmpty()) {
                androidx.compose.material3.ExtendedFloatingActionButton(
                    onClick = { showGist = true },
                    // Lede (owner, 24 Dec, pick 5): the wide button covered story text and menus. Full at the top of the
                    // page; once the stories are scrolling under it, a round icon (it then carries the name for TalkBack).
                    icon = { Icon(Icons.Outlined.AutoAwesome, contentDescription = if (pastHeader) stringResource(R.string.flow_fab_gist) else null) },
                    text = { Text(stringResource(R.string.flow_fab_gist)) },
                    expanded = !pastHeader,
                    modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(16.dp),
                )
            }
            if (showGist) {
                val discoverName = stringResource(R.string.for_you)
                val stories = remember(shown) {
                    shown.take(40).map { me.ash.reader.brief.ai.GistItem(articleId = it.link, feedName = it.source, title = it.title, description = it.topic) }
                }
                me.ash.reader.brief.ai.SummarySheet(
                    requestKey = stories,
                    request = me.ash.reader.brief.ai.SummaryRequest.Stories(discoverName, stories),
                    heading = stringResource(R.string.ai_gist_of, discoverName),
                    onDismissRequest = { showGist = false },
                )
            }
        }
    }
    } // Lede (Batch E): picture colours

    if (optionsVisible) {
        // Lede (owner, 8 Dec, later): what used to sit above the stories (edition, Top / Newest, topics) lives here.
        var editionOpen by remember { mutableStateOf(false) }
        me.ash.reader.brief.motion.SheetDepth.Track() // Lede (8 Dec motion batch): the page steps back
        androidx.compose.material3.ModalBottomSheet(onDismissRequest = { optionsVisible = false }) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 24.dp)) {
                Text("Discover options", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 8.dp))
                Box {
                    Row(Modifier.fillMaxWidth().clickable { editionOpen = true }.padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Edition", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Text(edition.label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Icon(Icons.Outlined.ExpandMore, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    me.ash.reader.brief.ui.BriefDropdownMenu(expanded = editionOpen, onDismissRequest = { editionOpen = false }) {
                        GoogleNews.Edition.entries.forEach { e -> androidx.compose.material3.DropdownMenuItem(text = { Text(e.label) }, onClick = { edition = e; GoogleNews.setEdition(context, e); editionOpen = false }) }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Order", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    me.ash.reader.brief.ui.JoinedChoices(
                        count = 2, selected = if (topOrder) 0 else 1,
                        onPick = { i -> topOrder = i == 0; context.getSharedPreferences("brief_foryou", Context.MODE_PRIVATE).edit().putBoolean("top", topOrder).apply() },
                        modifier = Modifier.size(width = 150.dp, height = 40.dp),
                    ) { i, on -> me.ash.reader.brief.ui.JoinedLabel(if (i == 0) "Top" else "Newest", on) }
                }
                Text("Your topics", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 10.dp, bottom = 2.dp))
                FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    topics.forEach { t ->
                        InputChip(
                            selected = false, onClick = { topics = topics - t; ForYouStore.setTopics(context, topics) }, label = { Text(t) }, // Lede (design round 1): the whole chip removes, not only the 18 dp cross
                            trailingIcon = {
                                Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.for_you_remove_topic),
                                    modifier = Modifier.size(18.dp))
                            },
                        )
                    }
                    AssistChip(onClick = { addVisible = true }, label = { Text("+ " + stringResource(R.string.for_you_add_topic)) })
                }
                // Lede (owner, 19 Dec, board 1): topics made into folders on the Feeds page, and the ones made so far.
                Row(Modifier.fillMaxWidth().padding(top = 6.dp).clickable { folderSheetFor = emptyList(); optionsVisible = false }.padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Make a topic folder", style = MaterialTheme.typography.bodyLarge)
                        Text("Pick topics and words; Lede keeps a folder of only matching articles", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.Outlined.Add, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                @Suppress("UNUSED_VARIABLE") val tv = TopicFolders.version
                val made = TopicFolders.all(context).values.toList()
                if (made.isNotEmpty()) {
                    Text("Topic folders", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 6.dp, bottom = 2.dp))
                    made.forEach { f ->
                        Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                            Text(f.name, style = MaterialTheme.typography.bodyLarge)
                            Text(TopicFolders.line(f) + (if (f.leaveOut.isNotEmpty()) " · without " + f.leaveOut.joinToString(", ") else ""), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                // Google News as a feed: the section on screen, or each of your topics as a search.
                val sec = GoogleNews.Section.entries.firstOrNull { it.name == section }
                Row(Modifier.fillMaxWidth().clickable {
                    scope.launch {
                        if (sec != null) toast(viewModel.followFeed(GoogleNews.sectionFeed(sec, edition), "Google News: " + sec.label))
                        else topics.forEach { t -> toast(viewModel.followFeed(GoogleNews.searchFeed(t, edition), "Google News: $t")) }
                    }
                    optionsVisible = false
                }.padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(if (sec != null) "Follow ${sec.label} as a feed" else "Follow your topics as feeds", style = MaterialTheme.typography.bodyLarge)
                        Text("Adds Google News for it to your Feeds page", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.Outlined.Add, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(Modifier.fillMaxWidth().clickable { reload++; optionsVisible = false }.padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.for_you_refresh), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Icon(Icons.Outlined.Refresh, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(Modifier.fillMaxWidth().clickable { infoVisible = true; optionsVisible = false }.padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("How this page is made", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Icon(Icons.Outlined.Info, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
    if (infoVisible) {
        me.ash.reader.brief.ui.InWindowAlertDialog(
            onDismissRequest = { infoVisible = false },
            title = { Text("How this page is made") },
            text = {
                Column {
                    Text(stringResource(R.string.for_you_source_note) + "\n\nThe picture at the top is Wikimedia Commons' picture of the day. Not interested and Hide source are remembered on this phone only.\n\nTrending shows the stories covered by the most sites today or this week, worked out on your phone; where it looks (Lede's catalogue, your feeds or both) is in Advanced settings.")
                    // Lede: Discover's own way of opening stories, apart from the other articles.
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
                            .clickable { inBrowser = !inBrowser; ForYouStore.setOpenInBrowser(context, inBrowser) },
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Open stories in the browser", style = MaterialTheme.typography.bodyLarge)
                            Text("Only on this page; other articles open as usual", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        me.ash.reader.ui.component.base.RYSwitch(activated = inBrowser, onClick = { inBrowser = !inBrowser; ForYouStore.setOpenInBrowser(context, inBrowser) })
                    }
                }
            },
            confirmButton = { TextButton(onClick = { infoVisible = false }) { Text("OK") } },
        )
    }
    if (addVisible) {
        var text by remember { mutableStateOf("") }
        me.ash.reader.brief.ui.InWindowAlertDialog(
            onDismissRequest = { addVisible = false },
            title = { Text(stringResource(R.string.for_you_add_topic)) },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.for_you_topic_hint)) },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val t = text.trim()
                        if (t.isNotEmpty() && t !in topics) {
                            topics = topics + t
                            ForYouStore.setTopics(context, topics)
                            askFolderFor = t // Lede (owner, 19 Dec): offer a folder for the new topic
                        }
                        addVisible = false
                    },
                ) { Text(stringResource(R.string.for_you_add)) }
            },
            dismissButton = { TextButton(onClick = { addVisible = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    askFolderFor?.let { t ->
        MakeFolderPrompt(t, onMake = { askFolderFor = null; folderSheetFor = listOf(t) }, onDismiss = { askFolderFor = null })
    }
    folderSheetFor?.let { picked ->
        TopicFolderSheet(
            topics = topics,
            picked = picked,
            edition = edition.label,
            suggestName = { w -> viewModel.suggestFolderName(w) },
            onMake = { name, words, out ->
                folderSheetFor = null
                scope.launch { toast(viewModel.makeTopicFolder(context, name, words, out, edition)) }
            },
            onDismiss = { folderSheetFor = null },
        )
    }
}


/** Lede: opens [link] in the browser. */
private fun uriHandlerOpen(context: Context, link: String) {
    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

/** Lede: Discover's Pictures size: the story's picture with its title under it; hold to see the picture large. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun DiscoverPictureTile(item: ForYouItem, image: String?, modifier: Modifier, onOpen: () -> Unit) {
    var large by remember { mutableStateOf(false) }
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(onClick = onOpen, onLongClick = { if (image != null) large = true })
            .padding(4.dp),
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh), contentAlignment = Alignment.Center) {
            if (image != null) me.ash.reader.ui.component.base.RYAsyncImage(modifier = Modifier.fillMaxSize(), data = image, contentScale = ContentScale.Crop)
            else Text(item.source.take(1).uppercase(), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(item.title, style = MaterialTheme.typography.labelLarge, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 2.dp))
    }
    if (large && image != null) me.ash.reader.brief.list.PictureLarge(image) { large = false }
}


/**
 * Lede (Batch E, after SolCube's picture-derived colours): Discover drawn in a Material scheme made from
 * the picture of the day's main colour, like the reading page does with an article's picture. Follows
 * Colour & style → picture colours, and never in E-ink.
 */
@Composable
private fun DiscoverPictureTheme(picture: ForYouFetcher.Picture?, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val on = me.ash.reader.brief.ui.style.BriefStyle.pictureColors && !me.ash.reader.brief.ui.style.BriefStyle.paper
    val url = picture?.url?.takeIf { on }
    var seed by remember(url) { mutableStateOf(url?.let { me.ash.reader.brief.feeds.FeedAccent.knownPictureColor(it).second }) }
    LaunchedEffect(url) { if (url != null && seed == null) seed = me.ash.reader.brief.feeds.FeedAccent.pictureColor(context, url) }
    val isDark = me.ash.reader.infrastructure.preference.LocalDarkTheme.current.isDarkTheme()
    val isAmoled = isDark && me.ash.reader.infrastructure.preference.LocalAmoledDarkTheme.current.value
    val s = seed
    val scheme = remember(s, isDark, isAmoled) { s?.let { me.ash.reader.brief.ui.pictureColorScheme(Color(it), isDark, isAmoled) } }
    if (scheme == null) content() else MaterialTheme(colorScheme = scheme, content = content)
}


/**
 * Lede (owner, 8 Dec): Trending's "Sites to follow": from NewsBlur's catalogue, the sites most of its
 * readers follow (Popular), or well-liked smaller ones (Hidden gems). NewsBlur's own live trending is
 * worked out on its server from its readers, so Lede uses the catalogue's reader counts instead.
 */
