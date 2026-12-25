package me.ash.reader.brief.feeds

import android.content.Context
import com.rometools.rome.feed.synd.SyndFeed
import java.io.IOException
import java.nio.charset.Charset
import javax.net.ssl.SSLException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import me.ash.reader.brief.readlater.BrowserSites
import me.ash.reader.brief.readlater.HiddenPage
import okhttp3.OkHttpClient
import okhttp3.coroutines.executeAsync
import org.jsoup.Jsoup

/**
 * Lede (owner, 25 Dec: "improve the app page reader as needed"): gets the page behind a web feed ([WebFeed]). The
 * preview, the follow and every refresh come through here, so what the preview shows is what the refreshes read.
 *
 * Most pages are asked for plainly. Some notice boards fill their list in with scripts after the page has opened, and
 * some sites answer only a browser: those are opened in the hidden browser Lede already uses for full articles
 * ([HiddenPage]), and the feed's address remembers it ([WebFeed.isLive]). A site that refuses that too is left alone.
 */
object WebPages {

    /** The site answered with its protection's page, or a plain no. */
    class Refused : IOException("This site turned Lede away, and the phone's browser view too. It may be down, or answer only certain networks: try again later, or with Wi-Fi in place of mobile data (or the other way round).")

    /** The site answered with an error. */
    class Answered(val code: Int) : IOException(
        when (code) {
            404, 410 -> "There's no page at this address (the site answered $code)."
            401, 403, 406, 451 -> "This site turned Lede away (it answered $code)."
            429 -> "This site asks for a pause between visits (it answered 429). Try again later."
            in 500..599 -> "This site has a problem of its own at the moment (it answered $code). Try again later."
            else -> "The site answered $code."
        }
    )

    /** What was found: the address to follow (which remembers a page that needs the browser), the page and its stories. */
    class Look(val address: String, val html: String, val feed: SyndFeed)

    private const val MAX_BYTES = 12L * 1024 * 1024

    /**
     * What "Try it" shows (owner, 25 Dec: "give some generic site"): the World Health Organization's outbreak notices, a
     * page of dated notices from all over the world, with no feed.
     */
    const val EXAMPLE = "https://www.who.int/emergencies/disease-outbreak-news"

    /** The HTML behind [address], read the way the address says. */
    suspend fun html(context: Context, client: OkHttpClient, address: String): String {
        return (if (WebFeed.isLive(address)) live(context, address) ?: throw Refused() else plain(context, client, WebFeed.pageOf(address))).also { SignedLinks.keep(context, address, it) }
    }

    /** The first look at a page: plainly, then in the hidden browser when that gave no list, or one too short to trust. */
    suspend fun look(context: Context, client: OkHttpClient, address: String): Look = lookAt(context, client, address).also { SignedLinks.keep(context, it.address, it.html) }

    private suspend fun lookAt(context: Context, client: OkHttpClient, address: String): Look {
        val page = WebFeed.pageOf(address)
        var html: String? = null
        var first: SyndFeed? = null
        var problem: Throwable? = null
        if (!WebFeed.isLive(address)) {
            try {
                html = plain(context, client, page)
                val feed = withContext(Dispatchers.Default) { WebFeed.build(address, html) }
                if (isEnough(address, feed)) return Look(address, html, feed)
                first = feed
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!worthABrowser(e)) throw e
                problem = e
            }
        }
        val shown = live(context, address)
        if (shown != null) {
            val opened = WebFeed.asLive(address)
            val feed = withContext(Dispatchers.Default) { WebFeed.build(opened, shown) }
            if (first == null || html == null || feed.entries.size > first.entries.size) return Look(opened, shown, feed)
        }
        return Look(address, html ?: throw (problem ?: Refused()), first ?: throw (problem ?: Refused()))
    }

    /** Whether [feed] is the page's list, not only what stood there before its scripts ran. Words the reader gave may well leave only a few. */
    private fun isEnough(address: String, feed: SyndFeed): Boolean =
        (feed.entries.isNotEmpty() && WebFeed.isAsked(address)) || !PageStories.isThin(feed.entries.size, feed.entries.count { it.publishedDate != null })

    /** A site's front page, by its address: "/", "/home", "/en/index.php". */
    private val FRONT = Regex("(?i)://[^/]+/?(?:(?:[^/?]+/){0,3}(?:index|home|default|main|welcome|landing)[^/?]*|[a-z]{2}(?:-[a-z]{2})?)?/?(?:\\?.*)?$")

    /** Other pages of the site to try, by name: when this one gave no list, or is only the site's entrance. */
    fun elsewhere(look: Look): List<Pair<String, String>> {
        val page = WebFeed.pageOf(look.address)
        return if (look.feed.entries.isEmpty() || FRONT.containsMatchIn(page)) PageStories.boards(look.html, page) else emptyList()
    }

    /** A refusal, a server that stumbles over an app's request, or a certificate only browsers can complete. */
    private fun worthABrowser(e: Exception) = e is Refused || e is SSLException || (e is Answered && e.code in setOf(401, 403, 406, 500, 503))

    private suspend fun plain(context: Context, client: OkHttpClient, page: String): String = withContext(Dispatchers.IO) {
        BrowserSites.init(context)
        client.newCall(BrowserSites.pageRequest(page)).executeAsync().use { answer ->
            if (!answer.isSuccessful) throw if (answer.code == 403) Refused() else Answered(answer.code)
            val source = answer.body.source()
            source.request(MAX_BYTES)
            val bytes = source.buffer.readByteArray(minOf(source.buffer.size, MAX_BYTES))
            val html = String(bytes, answer.body.contentType()?.charset() ?: charsetIn(bytes))
            if (isRefusal(html)) throw Refused()
            html
        }
    }

    private val CHARSET = Regex("(?i)<meta[^>]{0,120}charset\\s*=\\s*[\"']?([\\w-]{3,20})")

    /** The page's own word for how its letters are written, for a site that doesn't say so in its answer. */
    internal fun charsetIn(bytes: ByteArray): Charset =
        CHARSET.find(String(bytes, 0, minOf(bytes.size, 4096), Charsets.ISO_8859_1))?.groupValues?.get(1)
            ?.let { runCatching { Charset.forName(it) }.getOrNull() } ?: Charsets.UTF_8

    /** One hidden page at a time: a refresh reads many feeds at once, and each of these is a whole browser view. */
    private val one = Mutex()

    private suspend fun live(context: Context, address: String): String? {
        val page = WebFeed.pageOf(address)
        if (BrowserSites.isReddit(page)) return null
        val html = one.withLock { HiddenPage.html(context, page) { isEnough(address, WebFeed.build(address, it)) } } ?: return null
        return html.takeUnless(::isRefusal)
    }

    private val TURNED_AWAY = Regex("(?i)this page can.t be displayed|access denied|request rejected|incident id|support id|request blocked|attention required|just a moment|unusual traffic|verify you are (a )?human|checking your browser|enable cookies")

    /** A protection's page: hardly any words, and those say no. Such a page comes with an ordinary "all is well" answer. */
    fun isRefusal(html: String): Boolean {
        if (html.length > 60_000) return false
        val doc = Jsoup.parse(html)
        val words = doc.title() + " " + doc.body().text()
        return words.length < 900 && TURNED_AWAY.containsMatchIn(words)
    }
}
