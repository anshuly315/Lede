package me.ash.reader.brief.net

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.sun.net.httpserver.HttpServer
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.InetSocketAddress
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import me.ash.reader.brief.feeds.LongFeeds
import me.ash.reader.infrastructure.rss.RssHelper
import okhttp3.OkHttpClient
import okio.Buffer
import okio.buffer
import okio.source
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Lede (audit, 26 Dec, F03): the address of a radio station never ends. Followed as a feed, or linked by a story whose full
 * text was wanted, it was read until the memory was full and Lede closed.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class AtMostTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private lateinit var server: HttpServer
    private val sent = AtomicLong()
    private val sending = AtomicInteger()
    private val base get() = "http://127.0.0.1:${server.address.port}"
    private lateinit var rss: RssHelper

    @Before fun start() {
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.executor = Executors.newCachedThreadPool()
        // Never ends, and says what it is only at /radio.
        server.createContext("/") { x ->
            val path = x.requestURI.path
            x.responseHeaders.add("Content-Type", when (path) { "/radio" -> "audio/mpeg"; "/pack" -> "application/zip"; "/page" -> "text/html"; else -> "application/rss+xml" })
            sending.incrementAndGet()
            runCatching {
                x.sendResponseHeaders(if (path == "/none") 404 else 200, 0)
                val chunk = ByteArray(64 * 1024) { 'x'.code.toByte() }
                // At most 64 MB a second: on closing, OkHttp reads on for a tenth of a second, which is a lot without any network between.
                x.responseBody.use { out -> if (path != "/none") while (sent.get() < 400L * 1024 * 1024) { out.write(chunk); sent.addAndGet(chunk.size.toLong()); Thread.sleep(1) } }
            }
            sending.decrementAndGet()
        }
        server.start()
        rss = RssHelper(context, Dispatchers.IO, OkHttpClient())
    }

    @After fun stop() { server.stop(0) }

    private fun fails(what: String, most: Long, act: suspend () -> Any?): Throwable = runBlocking {
        while (sending.get() > 0) Thread.sleep(5)
        sent.set(0)
        val fault = withTimeout(60_000) { runCatching { act() }.exceptionOrNull() } ?: error("$what: nothing went wrong")
        assertTrue("$what read ${sent.get() / 1024 / 1024} MB", sent.get() <= most * 1024 * 1024)
        fault
    }

    @Test fun aRadioStation_isLeftAtOnce() {
        fails("followed", 14) { rss.searchFeed("$base/radio") }
        val story = fails("full text", 14) { rss.parseFullContent("$base/radio", "A story") }
        assertTrue(story.toString(), story is NotToReadException)
        assertTrue(fails("full text of a packed file", 14) { rss.parseFullContent("$base/pack", "A story") } is NotToReadException)
    }

    @Test fun whatNeverEnds_isGivenUp() {
        fails("a feed that never ends", 60) { rss.searchFeed("$base/feed") }
        val page = fails("a page that never ends", 30) { rss.parseFullContent("$base/page", "A story") }
        assertTrue(page.toString(), page is TooLongException)
    }

    @Test fun aLongFeed_hasRoom_butNotForEver() = runBlocking {
        val mine = ByteArray(300) { it.toByte() }
        assertEquals("the longest there are still come whole", 300, LongFeeds.read(Buffer().write(mine), long = 100, most = 300) { it.size })
        var asked = 0
        try {
            LongFeeds.read(Buffer().write(mine), long = 100, again = { asked++; mine }, most = 200) { it.size }
            fail("more than allowed was read")
        } catch (e: TooLongException) { /* as it should */ }
        assertEquals("asking again would bring the same", 0, asked)
        assertEquals("the next long feed isn't held up", 150, LongFeeds.read(Buffer().write(ByteArray(150)), long = 100, most = 200) { it.size })
    }

    @Test fun copyAtMost() {
        fun copy(n: Int, most: Long) = ByteArrayOutputStream().also { ByteArrayInputStream(ByteArray(n)).copyAtMost(it, most) }.size()
        assertEquals(500, copy(500, 500))
        assertTrue(runCatching { copy(501, 500) }.exceptionOrNull() is TooLongException)
        val endless = object : InputStream() { override fun read() = 1 }
        assertTrue(runCatching { endless.copyAtMost(ByteArrayOutputStream(), 1_000_000) }.exceptionOrNull() is TooLongException)
    }
}
