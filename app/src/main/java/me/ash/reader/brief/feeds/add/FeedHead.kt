package me.ash.reader.brief.feeds.add

import android.content.Context
import com.rometools.rome.feed.synd.SyndFeed
import com.rometools.rome.io.SyndFeedInput
import com.rometools.rome.io.XmlReader
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.io.ByteArrayInputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import me.ash.reader.brief.discover.VirtualFeeds
import me.ash.reader.brief.feeds.FeedPictures
import me.ash.reader.brief.feeds.JsonFeed
import me.ash.reader.brief.feeds.WebFeed
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.coroutines.executeAsync
import okio.Buffer
import okio.BufferedSource

@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface FeedHeadDependencies {
    fun okHttpClient(): OkHttpClient
}

/*
 * Lede (24 Dec, after the app ran out of memory on the Add feeds page): a preview shows twelve stories, but
 * to get them the whole feed was downloaded and read. Podcast feeds list every episode ever made: of the 70
 * in Lede's own catalogue 55 are over 1 MB and four are 20 to 27 MB, and reading one of those takes over
 * 100 MB. Six previews load at once, so a page of podcast cards could ask for more than the app may have.
 *
 * A preview now reads the first megabyte only. A feed shorter than that is read whole, exactly as before. A
 * longer one is cut after its last whole story and closed, which gives the same newest stories, and the rest
 * is never downloaded. Whatever this can't read (an address that isn't a feed itself, a feed Lede builds, a
 * long JSON feed) returns null and the caller reads it the old way, so no preview is lost.
 */
internal object FeedHead {
    /** How much of a feed a preview reads. */
    const val CAP = 1024 * 1024

    /**
     * Reading a feed takes about ten times its size while it is being read, so what was read of a long one
     * (over [LONG] bytes) is turned into a feed two at a time; short ones go as many at once as the caller allows.
     * On the phone six long ones at once reached 145 MB of the 256 MB an app may use.
     */
    const val LONG = 256 * 1024
    private val longOnes = Semaphore(2)

    /** What was read of an address: [bytes], and whether that is [whole] of it. */
    class Head(val bytes: ByteArray, val whole: Boolean)

    /**
     * The feed at [link] from its first [CAP] bytes, or null when that can't be done here: a feed Lede builds
     * itself, an address that fails or isn't a feed, a long feed with no whole story in reach.
     */
    suspend fun read(context: Context, link: String): SyndFeed? {
        if (VirtualFeeds.find(link) != null || WebFeed.isWeb(link)) return null
        val client = EntryPointAccessors.fromApplication(context.applicationContext, FeedHeadDependencies::class.java).okHttpClient()
        val head: Head
        val type: String?
        try {
            client.newCall(Request.Builder().url(link).build()).executeAsync().use { response ->
                if (!response.isSuccessful) return null
                type = response.header("Content-Type")
                head = head(response.body.source(), CAP)
            } // closing it here drops the rest of a long feed unread
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return null
        }
        val feed = if (head.bytes.size > LONG) longOnes.withPermit { feedOf(head, type) } else feedOf(head, type)
        return feed?.also { FeedPictures.foundForAdding(link, it) }
    }

    /** The feed in what was read, or null. */
    internal fun feedOf(head: Head, contentType: String?): SyndFeed? {
        if (head.whole) return parse(head.bytes, contentType)
        if (JsonFeed.looksLike(head.bytes, contentType)) return null // half a JSON feed can't be closed
        return parse(cut(head.bytes) ?: return null, contentType)
    }

    /** Up to a little over [cap] bytes of [source], and whether that was all of it. */
    internal fun head(source: BufferedSource, cap: Int): Head {
        val buffer = Buffer()
        var ended = false
        while (buffer.size <= cap) {
            if (source.read(buffer, 64 * 1024L) == -1L) { ended = true; break }
        }
        return Head(buffer.readByteArray(), ended)
    }

    /**
     * [head], the start of an RSS or Atom feed, cut after its last whole story and closed so that it reads as
     * a feed again. Null when it isn't one of those, or holds no whole story.
     */
    internal fun cut(head: ByteArray): ByteArray? {
        val text = String(head, Charsets.ISO_8859_1) // one letter per byte: a place in the text is a place in the bytes
        val root = rootName(text) ?: return null
        val prefix = if (':' in root) root.substringBeforeLast(':') + ":" else ""
        val story: String
        val close: String
        when (root.substringAfterLast(':')) {
            "rss" -> { story = "item"; close = "</channel></$root>" } // RSS 0.91 to 2.0: stories sit inside the channel
            "RDF" -> { story = "item"; close = "</$root>" } // RSS 0.90 and 1.0: stories sit beside the channel
            "feed" -> { story = prefix + "entry"; close = "</$root>" } // Atom
            else -> return null
        }
        val end = lastClose(text, story) ?: return null
        return head.copyOf(end) + ("\n" + close).toByteArray(Charsets.ISO_8859_1)
    }

    /** The feed in [body], read the way the app reads feeds; null when it isn't one. */
    internal fun parse(body: ByteArray, contentType: String?): SyndFeed? = runCatching {
        val type = contentType?.let { if (it.contains("charset=", ignoreCase = true)) it else "$it; charset=UTF-8" } ?: "text/xml; charset=UTF-8"
        if (JsonFeed.looksLike(body, type)) JsonFeed.build(String(body, Charsets.UTF_8))
        else ByteArrayInputStream(body).use { SyndFeedInput().build(XmlReader(it, type)) }
    }.getOrNull()

    /** The name of the document's first element as written (rss, rdf:RDF, feed), past the XML line, comments and the doctype. */
    private fun rootName(text: String): String? {
        var i = if (text.startsWith("\u00EF\u00BB\u00BF")) 3 else 0 // the UTF-8 mark, as it reads one letter per byte
        while (i < text.length) {
            when {
                text[i].isWhitespace() -> i++
                text.startsWith("<?", i) -> i = (text.indexOf("?>", i).takeIf { it >= 0 } ?: return null) + 2
                text.startsWith("<!--", i) -> i = (text.indexOf("-->", i).takeIf { it >= 0 } ?: return null) + 3
                text.startsWith("<!", i) -> i = (text.indexOf('>', i).takeIf { it >= 0 } ?: return null) + 1
                text[i] == '<' -> {
                    var end = i + 1
                    while (end < text.length && !text[end].isWhitespace() && text[end] != '>' && text[end] != '/') end++
                    return text.substring(i + 1, end).takeIf { it.isNotEmpty() && end < text.length }
                }
                else -> return null
            }
        }
        return null
    }

    /** The place just past the last closing tag of [name] in [text], or null. */
    private fun lastClose(text: String, name: String): Int? {
        val tag = "</$name"
        var i = text.lastIndexOf(tag)
        while (i >= 0) {
            var j = i + tag.length
            while (j < text.length && text[j].isWhitespace()) j++
            if (j < text.length && text[j] == '>') return j + 1 // not a longer name such as </items>
            i = if (i == 0) -1 else text.lastIndexOf(tag, i - 1)
        }
        return null
    }
}
