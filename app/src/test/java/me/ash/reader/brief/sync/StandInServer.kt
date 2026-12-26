package me.ash.reader.brief.sync

import android.content.Context
import androidx.room.Room
import com.sun.net.httpserver.HttpServer
import java.io.File
import java.net.InetSocketAddress
import java.net.URLDecoder
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CopyOnWriteArraySet
import java.util.concurrent.Executors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeout
import me.ash.reader.domain.data.SyncLogger
import me.ash.reader.domain.model.account.Account
import me.ash.reader.domain.model.account.AccountType
import me.ash.reader.domain.model.account.security.FeverSecurityKey
import me.ash.reader.domain.model.account.security.GoogleReaderSecurityKey
import me.ash.reader.domain.model.feed.Feed
import me.ash.reader.domain.model.group.Group
import me.ash.reader.domain.service.AccountService
import me.ash.reader.domain.service.FeverRssService
import me.ash.reader.domain.service.GoogleReaderRssService
import me.ash.reader.domain.service.RssService
import me.ash.reader.infrastructure.db.AndroidDatabase
import me.ash.reader.infrastructure.di.CoroutineScopeModule
import me.ash.reader.infrastructure.preference.SettingsProvider
import me.ash.reader.infrastructure.rss.RssHelper
import me.ash.reader.infrastructure.rss.provider.greader.GoogleReaderAPI
import okhttp3.OkHttpClient
import org.mockito.kotlin.mock

/**
 * For the tests of accounts on a server: Lede's own services over a database in memory, and a small stand-in on this machine
 * that speaks as FreshRSS does (one feed, stories "1001" to "1004", who read and starred what).
 */
internal class StandInServer(private val context: Context) : AutoCloseable {
    // ---- the server's own state
    val all = CopyOnWriteArrayList(listOf("1001", "1002", "1003", "1004"))
    val starred = CopyOnWriteArraySet<String>()
    val read = CopyOnWriteArraySet<String>()

    /** What it was told to change, one line each. */
    val asked = CopyOnWriteArrayList<String>()
    @Volatile var takesMarks = true
    @Volatile var tellsStars = true
    @Volatile var takesFeedChanges = true

    val scope: CoroutineScope = CoroutineScopeModule.provideCoroutineScope(Dispatchers.Default) // the app's own
    val db: AndroidDatabase = Room.inMemoryDatabaseBuilder(context, AndroidDatabase::class.java).allowMainThreadQueries().build()
    val accounts = AccountService(
        context = context, accountDao = db.accountDao(), groupDao = db.groupDao(), feedDao = db.feedDao(),
        articleDao = db.articleDao(), coroutineScope = scope, settingsProvider = SettingsProvider(context, scope, Dispatchers.IO),
    )
    private val logger = SyncLogger(context, scope)
    private val helper = RssHelper(context, Dispatchers.IO, OkHttpClient())
    val google = GoogleReaderRssService(
        context, db.articleDao(), db.feedDao(), helper, mock(), db.groupDao(),
        Dispatchers.IO, Dispatchers.IO, Dispatchers.Default, mock(), accounts, logger,
    )
    private val fever = FeverRssService(
        context, db.articleDao(), db.feedDao(), helper, mock(), db.groupDao(),
        Dispatchers.IO, Dispatchers.IO, Dispatchers.Default, mock(), accounts, logger,
    )
    val service = RssService(scope, accounts, mock(), fever, google)
    private val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)

    init {
        server.executor = Executors.newCachedThreadPool()
        server.createContext("/") { x ->
            val (code, words) = answer(x.requestURI.path.trimStart('/'), x.requestURI.query.orEmpty(), URLDecoder.decode(x.requestBody.readBytes().toString(Charsets.UTF_8), "UTF-8"))
            val bytes = words.toByteArray()
            x.sendResponseHeaders(code, bytes.size.toLong()); x.responseBody.use { it.write(bytes) }
        }
        server.start()
        GoogleReaderAPI.clearInstance()
    }

    private fun answer(path: String, q: String, form: String): Pair<Int, String> {
        fun ids(of: Collection<String>) = 200 to """{"itemRefs":[${of.joinToString(",") { "{\"id\":\"$it\"}" }}]}"""
        val named = Regex("i=([^&]+)").findAll(form).map { shortId(it.groupValues[1]) }.toList()
        return when {
            path.endsWith("accounts/ClientLogin") -> 200 to "SID=none\nLSID=none\nAuth=LOGIN\n"
            path.endsWith("api/0/token") -> 200 to "TOKEN"
            path.endsWith("subscription/list") -> 200 to
                """{"subscriptions":[{"id":"feed/1","title":"Blog","categories":[{"id":"user/-/label/News","label":"News"}],"url":"https://blog.example/feed","htmlUrl":"https://blog.example"}]}"""
            path.endsWith("subscription/edit") -> if (takesFeedChanges) { asked += form; 200 to "OK" } else 500 to "<html><body><h1>500</h1>Internal error</body></html>"
            path.endsWith("stream/items/ids") -> when {
                "com.google/starred" in q -> if (tellsStars) ids(starred) else 503 to "busy"
                "xt=" in q -> ids(all - read)
                else -> ids(read)
            }
            path.endsWith("items/contents") -> 200 to """{"id":"x","updated":1766700000,"items":[${named.joinToString(",") { story(it) }}]}"""
            path.endsWith("edit-tag") -> if (!takesMarks) 503 to "busy" else {
                asked += form
                if ("a=user/-/state/com.google/starred" in form) starred += named
                if ("r=user/-/state/com.google/starred" in form) starred -= named.toSet()
                if ("a=user/-/state/com.google/read" in form) read += named
                if ("r=user/-/state/com.google/read" in form) read -= named.toSet()
                200 to "OK"
            }
            else -> 200 to "{}"
        }
    }

    private fun story(id: String) =
        """{"id":"${longId(id)}","published":1766600000,"title":"Story $id","canonical":[{"href":"https://blog.example/$id"}],"origin":{"streamId":"feed/1","htmlUrl":"https://blog.example","title":"Blog"},"summary":{"content":"<p>Words of $id</p>"}}"""

    private fun longId(short: String) = "tag:google.com,2005:reader/item/" + short.toLong().toString(16).padStart(16, '0')
    private fun shortId(id: String) = if ("/" in id) id.substringAfterLast('/').toLong(16).toString() else id

    /** Signs in and returns the account's number. [reachable] false: an address where nobody answers. */
    suspend fun signIn(kind: AccountType, reachable: Boolean = true): Int {
        val url = if (reachable) "http://127.0.0.1:${server.address.port}/" else "http://127.0.0.1:9/"
        val key = if (kind.id == AccountType.Fever.id) FeverSecurityKey(url, "me", "secret", null).toString() else GoogleReaderSecurityKey(url, "me", "secret", null).toString()
        val account = accounts.addAccount(Account(name = "server", type = kind, securityKey = key))
        withTimeout(10_000) { accounts.currentAccountFlow.first { it?.id == account.id } }
        return account.id!!
    }

    /** The folder "News" with the feed "Blog", as after a first refresh, without asking the server. */
    suspend fun oneFeed(id: Int): Feed {
        db.groupDao().insert(Group(id = "$id\$News", name = "News", accountId = id))
        val feed = Feed(id = "$id\$1", name = "Blog", url = "https://blog.example/feed", groupId = "$id\$News", accountId = id)
        db.feedDao().insert(feed)
        return feed
    }

    fun starredHere(id: Int) = db.articleDao().queryMetadataAll(id).filter { it.isStarred }.map { it.id.substringAfter('$') }.sorted()
    fun unreadHere(id: Int) = db.articleDao().queryMetadataAll(id).filter { it.isUnread }.map { it.id.substringAfter('$') }.sorted()

    override fun close() {
        server.stop(0)
        GoogleReaderAPI.clearInstance()
        scope.cancel()
        db.close()
        File(context.cacheDir, "diff").deleteRecursively()
    }
}
