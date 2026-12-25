package me.ash.reader.brief.foryou

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import me.ash.reader.brief.backup.ledePrefs
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.ViewModel
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.InputStream
import java.net.URI
import java.util.Calendar
import java.util.Date
import java.util.TimeZone
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import me.ash.reader.brief.ai.GemmaSummarizer
import me.ash.reader.brief.data.BriefArticleDao
import me.ash.reader.brief.motion.FluidMorph
import me.ash.reader.brief.net.LedeHttp
import me.ash.reader.brief.readlater.ReadLater
import me.ash.reader.brief.ui.LedeDuration
import me.ash.reader.brief.ui.LightStatusIconsWhile
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle
import me.ash.reader.brief.ui.style.LedeMotion
import me.ash.reader.domain.service.RssService
import me.ash.reader.infrastructure.rss.RssHelper
import me.ash.reader.ui.component.base.RYAsyncImage
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser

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

    private fun prefs(context: Context) = context.applicationContext.ledePrefs(FILE)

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
                setRequestProperty("User-Agent", LedeHttp.PAGE)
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
                setRequestProperty("User-Agent", LedeHttp.PAGE)
                try { inputStream.bufferedReader().readText() } finally { disconnect() }
            }
            val sg = Regex("data-n-a-sg=\"([^\"]+)\"").find(page)?.groupValues?.get(1) ?: return@runCatching null
            val ts = Regex("data-n-a-ts=\"([^\"]+)\"").find(page)?.groupValues?.get(1) ?: return@runCatching null
            // 2. The same call Google's page makes to turn it into the publisher's address.
            val inner = "[\"garturlreq\",[[\"X\",\"X\",[\"X\",\"X\"],null,null,1,1,\"US:en\",null,1,null,null,null,null,null,0,1],\"X\",\"X\",1,[1,1,1],1,1,null,0,0,null,0],\"$id\",$ts,\"$sg\"]"
            val outer = "[[[\"Fbv4je\"," + JSONObject.quote(inner) + ",null,\"generic\"]]]"
            val body = "f.req=" + URLEncoder.encode(outer, "UTF-8")
            val conn = (URL("https://news.google.com/_/DotsSplashUi/data/batchexecute").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 10_000; readTimeout = 15_000
                setRequestProperty("Content-Type", "application/x-www-form-urlencoded;charset=UTF-8")
                setRequestProperty("User-Agent", LedeHttp.PAGE)
            }
            val response = try {
                conn.outputStream.use { it.write(body.toByteArray()) }
                conn.inputStream.bufferedReader().readText()
            } finally { conn.disconnect() }
            // The reply is ")]}'" then a JSON array whose first row holds, as text, [..., "<address>", ...].
            val json = JSONArray(response.substringAfter("\n\n"))
            val text = json.getJSONArray(0).getString(2)
            JSONArray(text).getString(1).takeIf { it.startsWith("http") }
        }.getOrNull()
    }

    private fun parse(stream: InputStream, topic: String): List<ForYouItem> {
        val parser = Xml.newPullParser()
        parser.setInput(stream, null)
        val out = mutableListOf<ForYouItem>()
        var title = ""; var link = ""; var date = 0L; var source = ""
        var inItem = false
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "item" -> { inItem = true; title = ""; link = ""; date = 0L; source = "" }
                    "title" -> if (inItem) title = parser.nextText()
                    "link" -> if (inItem) link = parser.nextText()
                    "pubDate" -> if (inItem) date = runCatching { dateFormat.parse(parser.nextText())?.time }.getOrNull() ?: 0L
                    "source" -> if (inItem) source = parser.nextText()
                }
                XmlPullParser.END_TAG -> if (parser.name == "item") {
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

    private fun today(): String = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())

    /** The picture of the day, fetched once a day (and its image loaded), ready before Discover opens. */
    suspend fun warmPicture(context: Context) {
        val pic = pictureOfTheDay() ?: return
        runCatching {
            SingletonImageLoader.get(context).execute(ImageRequest.Builder(context).data(pic.url).build()) // Brief You: Coil 3
        }
    }

    suspend fun pictureOfTheDay(): Picture? {
        if (cachedDay == today()) cachedPicture?.let { return it }
        return fetchPictureOfTheDay()?.also { cachedPicture = it; cachedDay = today() }
    }

    private val olderPictures = ConcurrentHashMap<Int, Picture>()

    /** Lede (Batch E): the picture of [daysBack] days ago (0 = today's), for swiping through the week's pictures. */
    suspend fun pictureForDay(daysBack: Int): Picture? {
        if (daysBack <= 0) return pictureOfTheDay()
        olderPictures[daysBack]?.let { return it }
        return fetchPictureOfTheDay(daysBack)?.also { olderPictures[daysBack] = it }
    }

    private suspend fun fetchPictureOfTheDay(startBack: Int = 0): Picture? = withContext(Dispatchers.IO) {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        for (back in startBack..startBack + 1) { // today's may not be out yet in UTC: fall back to yesterday's
            val c = cal.clone() as Calendar
            c.add(Calendar.DAY_OF_MONTH, -back)
            val day = String.format(Locale.US, "%04d/%02d/%02d", c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))
            val found = runCatching {
                val conn = (URL("https://en.wikipedia.org/api/rest_v1/feed/featured/$day").openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10_000; readTimeout = 15_000
                    setRequestProperty("User-Agent", LedeHttp.APP)
                    setRequestProperty("Accept", "application/json")
                }
                val text = try { conn.inputStream.bufferedReader().readText() } finally { conn.disconnect() }
                val image = JSONObject(text).optJSONObject("image") ?: return@runCatching null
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
                    setRequestProperty("User-Agent", LedeHttp.PAGE)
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

internal fun ago(ms: Long): String {
    if (ms <= 0) return ""
    val min = ((System.currentTimeMillis() - ms) / 60_000).coerceAtLeast(0)
    return when {
        min < 60 -> "${min}m"
        min < 60 * 24 -> "${min / 60}h"
        else -> "${min / 60 / 24}d"
    }
}

@HiltViewModel
class ForYouViewModel @Inject constructor(
    private val readLater: ReadLater,
    private val rssService: RssService,
    private val rssHelper: RssHelper,
    private val articles: BriefArticleDao, // Lede
    private val ai: GemmaSummarizer, // Lede (owner, 19 Dec): names topic folders
) : ViewModel() {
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
    suspend fun makeTopicFolder(context: Context, name: String, words: List<String>, leaveOut: List<String>, edition: GoogleNews.Edition): String = runCatching {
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
    suspend fun bringIn(item: ForYouItem): ReadLater.Saved? {
        // Lede (owner, 6 Dec evening): Trending's stories are often already in Lede (from feeds you follow): open that one.
        runCatching { articles.byLink(item.link) }.getOrNull()?.let { a ->
            return ReadLater.Saved(a.id, a.feedId, a.title, item.source, a.img, null, alreadySaved = true)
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
        val origin = runCatching { URI(real).let { it.scheme + "://" + it.host } }.getOrNull()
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

internal enum class Day { Today, Yesterday, Earlier }

internal fun dayOf(ms: Long): Day {
    if (ms <= 0) return Day.Earlier
    val cal = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }
    val today = cal.timeInMillis
    return when {
        ms >= today -> Day.Today
        ms >= today - 24L * 60 * 60 * 1000 -> Day.Yesterday
        else -> Day.Earlier
    }
}

/** How dark the picture of the day is made at its top edge, for the clock and the back arrow. */
private const val PICTURE_TOP = 0.55f

/**
 * Lede: the For you header from the mockups (final1), full width under the status bar with the back
 * arrow on the picture. Glass off (B): Wikimedia's picture of the day, sharp, darkened at the
 * bottom, "For you", the date and the credit. Glass on (G): the same picture blurred, with a frosted
 * card holding "For you" and the top story ("TOP STORY · SOURCE · 2h", its headline, "Tap to read"),
 * and the credit under it.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun PictureHeader(todayPicture: ForYouFetcher.Picture, top: ForYouItem?, onBack: () -> Unit, onOpenTop: (ForYouItem) -> Unit, onPictureShown: (ForYouFetcher.Picture) -> Unit = {}) {
    val context = LocalContext.current
    // Lede (Batch E): swipe the picture sideways for the week's earlier pictures (and back); the old one
    // melts away (blurs, sags and drips down as it fades) while the new one comes into focus.
    var daysBack by remember { mutableStateOf(0) }
    var picture by remember { mutableStateOf(todayPicture) }
    var previous by remember { mutableStateOf<ForYouFetcher.Picture?>(null) }
    val melt = remember { Animatable(1f) }
    val morph = remember { FluidMorph() } // Lede: Zenith's fluid morph (Android 13+)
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
            runCatching { SingletonImageLoader.get(context).execute(ImageRequest.Builder(context).data(next.url).build()) } // Brief You: Coil 3
            previous = picture
            picture = next
            onPictureShown(next)
            melt.snapTo(0f)
            melt.animateTo(1f, androidx.compose.animation.core.tween(FluidMorph.DURATION_MS, easing = FluidMorph.Easing))
            previous = null
        }
    }
    val classic = BriefStyle.design == DesignStyle.Classic
    val glass = me.ash.reader.brief.ui.glass.glassActive()
    val credit = listOfNotNull("Picture of the day", "Wikimedia Commons", picture.artist?.let { "Photo: $it" }, picture.license).joinToString(" \u00b7 ")
    val date = remember { SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date()) }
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
    val blurDp by androidx.compose.animation.core.animateDpAsState(if (glass && !revealed) 22.dp else 0.dp, androidx.compose.animation.core.tween(LedeDuration.Standard), label = "pictureBlur")
    val overlay by androidx.compose.animation.core.animateFloatAsState(if (revealed) 0f else 1f, androidx.compose.animation.core.tween(LedeDuration.Standard), label = "pictureOverlay")
    val haptic = LocalHapticFeedback.current
    LightStatusIconsWhile(true) // Lede (25 Dec): the clock stayed dark on a dark picture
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
        RYAsyncImage(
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
                        renderEffect = if ((1f - m) > 0.02f) BlurEffect(16.dp.toPx() * (1f - m), 16.dp.toPx() * (1f - m)) else null
                    } else renderEffect = null
                },
            data = picture.url,
            contentScale = ContentScale.Crop,
            contentDescription = picture.title,
        )
        previous?.let { old ->
            RYAsyncImage(
                modifier = Modifier.matchParentSize()
                    .graphicsLayer {
                        if (fluid) {
                            // ...while the old one melts away through a noise mask from the middle out
                            val sm = m * m * (3f - 2f * m)
                            scaleX = 1f + 0.035f * sm; scaleY = scaleX
                            compositingStrategy = CompositingStrategy.Offscreen
                            renderEffect = morph.effect(false, m, meltDir, meltSeed, size.width, size.height)
                        } else {
                            transformOrigin = TransformOrigin(0.5f, 0f)
                            scaleY = 1f + 0.35f * m * m
                            translationY = 30.dp.toPx() * m
                            alpha = (1f - m).coerceIn(0f, 1f)
                            renderEffect = if (m > 0.02f) BlurEffect(22.dp.toPx() * m, 22.dp.toPx() * m) else null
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
            Modifier.matchParentSize().semantics { contentDescription = "Picture of the day" } // Lede (audit, 24 Dec, A11Y-01): it had actions but no name
                .combinedClickable(
                onClickLabel = "Show the picture",
                onLongClickLabel = "Full screen",
                onClick = { revealed = !revealed },
                onLongClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); fullScreen = true },
            )
        )
        Box(
            Modifier.matchParentSize().graphicsLayer { alpha = overlay }.background(
                // Lede (25 Dec): firmer at the very top, where the clock and the back arrow stand (white on a bright sky was 2 : 1)
                if (glass) Brush.verticalGradient(0f to Color.Black.copy(alpha = PICTURE_TOP), 0.30f to Color.Black.copy(alpha = 0.20f), 1f to Color.Black.copy(alpha = 0.35f))
                else Brush.verticalGradient(0.0f to Color.Black.copy(alpha = PICTURE_TOP), 0.30f to Color.Transparent, 0.55f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.78f))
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
                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.50f)),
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
    morph: FluidMorph,
    meltDir: Float,
    meltSeed: Float,
    credit: String,
    onSwipe: (Int) -> Unit,
    onClose: () -> Unit,
) {
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        var scale by remember { mutableStateOf(1f) }
        var offset by remember { mutableStateOf(Offset.Zero) }
        LaunchedEffect(picture.url) { scale = 1f; offset = Offset.Zero }
        val zoom = androidx.compose.foundation.gestures.rememberTransformableState { z, pan, _ ->
            scale = (scale * z).coerceIn(1f, 5f)
            offset = if (scale == 1f) Offset.Zero else offset + pan
        }
        val fluid = morph.supported
        val still = BriefStyle.paper || LedeMotion.factor == 0f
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
            RYAsyncImage(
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
            if (previous != null && !still) RYAsyncImage(
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    if (fluid) {
                        val sm = melt * melt * (3f - 2f * melt)
                        scaleX = 1f + 0.035f * sm; scaleY = scaleX
                        compositingStrategy = CompositingStrategy.Offscreen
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
                Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_swipe_for_other_days), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.6f), modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}
