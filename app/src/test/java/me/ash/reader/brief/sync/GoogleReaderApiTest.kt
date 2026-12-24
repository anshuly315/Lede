package me.ash.reader.brief.sync

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import me.ash.reader.domain.data.SyncLogger
import me.ash.reader.infrastructure.rss.provider.greader.GoogleReaderAPI
import me.ash.reader.infrastructure.rss.provider.greader.GoogleReaderAPI.Companion.isValidItemId
import me.ash.reader.infrastructure.rss.provider.greader.GoogleReaderAPI.Companion.longId
import me.ash.reader.infrastructure.rss.provider.greader.GoogleReaderAPI.Companion.ofCategoryStreamIdToId
import me.ash.reader.infrastructure.rss.provider.greader.GoogleReaderAPI.Companion.ofFeedStreamIdToId
import me.ash.reader.infrastructure.rss.provider.greader.GoogleReaderAPI.Companion.shortId
import me.ash.reader.infrastructure.rss.provider.greader.GoogleReaderAPI.Companion.wireId
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Lede (audit, 24 Dec, TEST-01): the Google Reader sync client (FreshRSS, Miniflux, The Old Reader, Inoreader and
 * others speak it) against a small server on this computer. Checks what Lede sends when it signs in, reads the
 * feed list and marks articles read, and what it does with a wrong password and a login that has expired.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class GoogleReaderApiTest {
    private data class Seen(val method: String, val path: String, val query: String, val body: String, val authorization: String?)

    private lateinit var server: HttpServer
    private val seen = CopyOnWriteArrayList<Seen>()
    @Volatile private var loginStatus = 200
    @Volatile private var loginReply = "SID=none\nLSID=none\nAuth=LOGIN-1\n"
    @Volatile private var logins = 0
    /** How many reads of the feed list are refused (401) before one is answered. */
    @Volatile private var refuseLists = 0
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Before fun start() {
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { exchange ->
            val path = exchange.requestURI.path
            val body = exchange.requestBody.readBytes().toString(Charsets.UTF_8)
            seen += Seen(exchange.requestMethod, path, exchange.requestURI.rawQuery.orEmpty(), body, exchange.requestHeaders.getFirst("Authorization"))
            var status = 200
            val reply = when {
                path.endsWith("accounts/ClientLogin") -> { logins++; status = loginStatus; loginReply.replace("LOGIN-1", "LOGIN-$logins") }
                path.endsWith("reader/api/0/token") -> "ACTION-TOKEN"
                path.endsWith("reader/api/0/subscription/list") ->
                    if (refuseLists > 0) { refuseLists--; status = 401; "Unauthorized" }
                    else """{"subscriptions":[{"id":"feed/7","title":"Phys.org","categories":[{"id":"user/-/label/Science","label":"Science"}],"url":"https://phys.org/rss-feed/","htmlUrl":"https://phys.org/","iconUrl":"","sortid":"1"}]}"""
                path.endsWith("reader/api/0/edit-tag") -> "OK"
                else -> { status = 404; "not here" }
            }
            val bytes = reply.toByteArray()
            exchange.sendResponseHeaders(status, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.start()
        GoogleReaderAPI.clearInstance()
    }

    @After fun stop() { server.stop(0); GoogleReaderAPI.clearInstance() }

    private fun api(password: String = "secret") = GoogleReaderAPI.getInstance(
        context = context,
        serverUrl = "http://127.0.0.1:${server.address.port}/api/greader.php/",
        username = "anshul",
        password = password,
        syncLogger = SyncLogger(context, CoroutineScope(Dispatchers.Unconfined)),
    )

    @Test fun signIn_sendsNameAndPasswordOnce_thenAsksForTheActionToken() = runBlocking {
        assertTrue(api().validCredentials())
        val login = seen.first { it.path.endsWith("accounts/ClientLogin") }
        assertEquals("POST", login.method)
        assertTrue(login.body.contains("Email=anshul"))
        assertTrue(login.body.contains("Passwd=secret"))
        assertTrue(login.body.contains("service=reader"))
        assertEquals("", login.query) // the password travels in the form, never in the address
        val token = seen.first { it.path.endsWith("reader/api/0/token") }
        assertEquals("GoogleLogin auth=LOGIN-1", token.authorization)
    }

    @Test fun aWrongPassword_isNotAccepted() = runBlocking {
        loginStatus = 401
        assertFalse(api("wrong").validCredentials())
        assertTrue(seen.none { it.path.endsWith("reader/api/0/token") })
    }

    @Test fun aServerThatAnswersTheSignInAsJson_isUnderstoodToo() = runBlocking {
        loginReply = """{"SID":"x","LSID":"y","Auth":"LOGIN-1"}""" // Miniflux answers this way
        assertTrue(api().validCredentials())
        assertEquals("GoogleLogin auth=LOGIN-1", seen.first { it.path.endsWith("reader/api/0/token") }.authorization)
    }

    @Test fun theFeedList_isRead_withItsFolder_andTheLoginInTheHeader() = runBlocking {
        val list = api().getSubscriptionList()!!
        assertEquals(1, list.subscriptions.size)
        assertEquals("feed/7", list.subscriptions[0].id)
        assertEquals("Science", list.subscriptions[0].categories!![0].label)
        val asked = seen.first { it.path.endsWith("reader/api/0/subscription/list") }
        assertEquals("GoogleLogin auth=LOGIN-1", asked.authorization)
        assertTrue(asked.query.startsWith("output=json"))
        assertEquals(1, logins) // signed in once, without being told to
    }

    @Test fun markingRead_sendsTheArticles_theReadTag_andTheActionToken() = runBlocking {
        val result = api().editTag(itemIds = listOf("123", "5f1a2b3c4d5e6f708192a3b4"), mark = GoogleReaderAPI.Stream.Read.tag)
        assertTrue(result.isSuccess)
        val sent = seen.first { it.path.endsWith("reader/api/0/edit-tag") }
        assertEquals("POST", sent.method)
        val form = java.net.URLDecoder.decode(sent.body, "UTF-8")
        assertTrue(form.contains("i=123"))
        // The Old Reader's 24-letter IDs are stored bare and sent in the long form.
        assertTrue(form.contains("i=tag:google.com,2005:reader/item/5f1a2b3c4d5e6f708192a3b4"))
        assertTrue(form.contains("a=user/-/state/com.google/read"))
        assertTrue(form.contains("T=ACTION-TOKEN"))
    }

    @Test fun aLoginThatExpired_isRenewedOnce_andTheRequestRepeated() = runBlocking {
        val api = api()
        assertTrue(api.validCredentials())
        refuseLists = 1
        val list = api.getSubscriptionList()
        assertEquals(1, list?.subscriptions?.size)
        assertEquals(2, logins)
        val asks = seen.filter { it.path.endsWith("reader/api/0/subscription/list") }
        assertEquals(listOf("GoogleLogin auth=LOGIN-1", "GoogleLogin auth=LOGIN-2"), asks.map { it.authorization })
    }

    @Test fun articleIds_inAllThreeForms() {
        val long = "tag:google.com,2005:reader/item/000000000000001f"
        assertEquals("31", long.shortId)
        assertEquals(long, "31".longId)
        assertTrue(long.isValidItemId())
        assertTrue("31".isValidItemId())
        val old = "5f1a2b3c4d5e6f708192a3b4"
        assertTrue(old.isValidItemId())
        assertEquals("tag:google.com,2005:reader/item/$old", old.wireId)
        assertEquals(old, "tag:google.com,2005:reader/item/$old".shortId)
        assertFalse("not-an-id".isValidItemId())
        assertEquals("31", "31".wireId)
    }

    @Test fun feedAndFolderNames_comeOutOfTheirStreamIds() {
        assertEquals("7", "feed/7".ofFeedStreamIdToId())
        assertEquals("Science", "user/-/label/Science".ofCategoryStreamIdToId())
        assertEquals("Science", "user/1234/label/Science".ofCategoryStreamIdToId())
    }
}
