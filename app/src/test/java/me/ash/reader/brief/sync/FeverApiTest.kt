package me.ash.reader.brief.sync

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.runBlocking
import me.ash.reader.infrastructure.exception.FeverAPIException
import me.ash.reader.infrastructure.rss.provider.fever.FeverAPI
import me.ash.reader.infrastructure.rss.provider.fever.FeverDTO
import me.ash.reader.ui.ext.md5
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
 * Lede (audit, 24 Dec, TEST-01): the Fever sync client (FreshRSS, Tiny Tiny RSS, Miniflux and others speak it)
 * against a small server on this computer that answers the way a real one does. Checks what Lede sends (the key,
 * the request) and what it makes of the answers, including the wrong ones.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class FeverApiTest {
    private data class Seen(val query: String, val body: String, val authorization: String?)

    private lateinit var server: HttpServer
    private val seen = CopyOnWriteArrayList<Seen>()
    @Volatile private var status = 200
    @Volatile private var reply: (String) -> String = { """{"api_version":3,"auth":1}""" }
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Before fun start() {
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/api/fever.php") { exchange ->
            val body = exchange.requestBody.readBytes().toString(Charsets.UTF_8)
            val query = exchange.requestURI.rawQuery.orEmpty()
            seen += Seen(query, body, exchange.requestHeaders.getFirst("Authorization"))
            val bytes = reply(query).toByteArray()
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(status, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.start()
        FeverAPI.clearInstance()
    }

    @After fun stop() { server.stop(0); FeverAPI.clearInstance() }

    private fun api(password: String = "secret", httpUser: String? = null, httpPassword: String? = null) =
        FeverAPI.getInstance(context, "http://127.0.0.1:${server.address.port}/api/fever.php", "anshul", password, httpUser, httpPassword)

    private fun failsWith(message: String, call: suspend () -> Unit) {
        try {
            runBlocking { call() }
            fail("expected: $message")
        } catch (e: FeverAPIException) {
            assertEquals(message, e.message)
        }
    }

    @Test fun signingIn_sendsTheKeyNotThePassword() = runBlocking {
        assertEquals(1, api().validCredentials())
        val request = seen.single()
        assertEquals("api_key=" + "anshul:secret".md5(), request.body)
        assertTrue(request.query, request.query.startsWith("api="))
        assertTrue("the password itself is never sent", "secret" !in request.body && "secret" !in request.query)
        assertEquals(null, request.authorization)
    }

    @Test fun aServerBehindAPassword_getsItAsBasicAuth() = runBlocking {
        api(httpUser = "gate", httpPassword = "keeper").validCredentials()
        assertEquals("Basic " + java.util.Base64.getEncoder().encodeToString("gate:keeper".toByteArray()), seen.single().authorization)
    }

    @Test fun aWrongPassword_isUnauthorized() {
        reply = { """{"api_version":3,"auth":0}""" }
        failsWith("Unauthorized") { api("wrong").validCredentials() }
    }

    @Test fun a401_isUnauthorized_andAnotherErrorIsForbidden() {
        status = 401
        failsWith("Unauthorized") { api().validCredentials() }
        status = 500
        failsWith("Forbidden") { api().validCredentials() }
    }

    @Test fun anAnswerThatIsNotJson_isReportedNotCrashed() {
        reply = { "<html>Maintenance</html>" }
        failsWith("Unable to parse response") { api().validCredentials() }
    }

    @Test fun feedsAndFolders_areRead() = runBlocking {
        reply = { query ->
            when {
                "feeds" in query -> """{"api_version":3,"auth":1,"feeds":[
                    {"id":7,"favicon_id":2,"title":"The Hindu","url":"https://www.thehindu.com/feeder/default.rss","site_url":"https://www.thehindu.com","is_spark":0,"last_updated_on_time":1796119200},
                    {"id":9,"favicon_id":3,"title":"Nature","url":"https://www.nature.com/nature.rss","site_url":"https://www.nature.com","is_spark":0,"last_updated_on_time":1796119200}],
                    "feeds_groups":[{"group_id":1,"feed_ids":"7,9"}]}"""
                "groups" in query -> """{"api_version":3,"auth":1,"groups":[{"id":1,"title":"News"}],"feeds_groups":[{"group_id":1,"feed_ids":"7,9"}]}"""
                else -> """{"api_version":3,"auth":1}"""
            }
        }
        val feeds = api().getFeeds()
        assertEquals(listOf("The Hindu", "Nature"), feeds.feeds?.map { it.title })
        assertEquals("https://www.nature.com/nature.rss", feeds.feeds?.get(1)?.url)
        assertEquals("7,9", feeds.feeds_groups?.single()?.feed_ids)
        val groups = api().getGroups()
        assertEquals("News", groups.groups?.single()?.title)
        assertEquals(1, groups.groups?.single()?.id)
    }

    @Test fun articles_areRead_withTheirReadAndSavedMarks() = runBlocking {
        reply = { """{"api_version":3,"auth":1,"total_items":2,"items":[
            {"id":"101","feed_id":7,"title":"Monsoon arrives","author":"Staff","html":"<p>Rain.</p>","url":"https://example.org/a","is_saved":0,"is_read":0,"created_on_time":1796119200},
            {"id":"102","feed_id":9,"title":"A new result","author":"","html":"<p>Data.</p>","url":"https://example.org/b","is_saved":1,"is_read":1,"created_on_time":1796119300}]}""" }
        val items = api().getItemsSince("100")
        assertTrue(seen.last().query, seen.last().query.contains("since_id=100"))
        assertEquals(2, items.items?.size)
        val second = items.items!![1]
        assertEquals("102", second.id)
        assertEquals(9, second.feed_id)
        assertEquals(1, second.is_saved)
        assertEquals(1, second.is_read)
        assertEquals(1796119300L, second.created_on_time)
    }

    @Test fun markingRead_andStarring_askForExactlyThat() = runBlocking {
        api().markItem(FeverDTO.StatusEnum.Read, "101")
        assertTrue(seen.last().query, seen.last().query.endsWith("mark=item&as=read&id=101"))
        api().markItem(FeverDTO.StatusEnum.Saved, "102")
        assertTrue(seen.last().query, seen.last().query.endsWith("mark=item&as=saved&id=102"))
        api().markFeed(FeverDTO.StatusEnum.Read, 7, 1796119200)
        assertTrue(seen.last().query, seen.last().query.endsWith("mark=feed&as=read&id=7&before=1796119200"))
        api().markGroup(FeverDTO.StatusEnum.Read, 1, 1796119200)
        assertTrue(seen.last().query, seen.last().query.endsWith("mark=group&as=read&id=1&before=1796119200"))
        assertTrue("every request carries the key", seen.all { it.body == "api_key=" + "anshul:secret".md5() })
    }
}
