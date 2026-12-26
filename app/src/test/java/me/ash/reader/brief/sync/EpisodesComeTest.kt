package me.ash.reader.brief.sync

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.sun.net.httpserver.HttpServer
import java.io.ByteArrayOutputStream
import java.net.InetSocketAddress
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.atomic.AtomicInteger
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import me.ash.reader.brief.backup.BackupLock
import me.ash.reader.brief.backup.BackupManifest
import me.ash.reader.brief.backup.BackupPasswordNeeded
import me.ash.reader.brief.backup.BackupService
import me.ash.reader.brief.backup.StarredArticleBackup
import me.ash.reader.brief.feeds.Paused
import me.ash.reader.domain.data.SyncLogger
import me.ash.reader.domain.model.account.Account
import me.ash.reader.domain.model.account.AccountType
import me.ash.reader.domain.model.feed.Feed
import me.ash.reader.domain.service.AccountService
import me.ash.reader.domain.service.LocalRssService
import me.ash.reader.infrastructure.db.AndroidDatabase
import me.ash.reader.infrastructure.preference.SettingsProvider
import me.ash.reader.infrastructure.rss.RssHelper
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.kotlin.mock
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Lede (audit, 26 Dec, F01, F02, F23): Lede's own following, refresh, clean-up and restore, over a feed served on this machine.
 * Episodes without an address, or all with the show's page, never came after the day the show was followed.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class EpisodesComeTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mostAsked = AtomicInteger() // the most values one question to the database held
    private lateinit var db: AndroidDatabase
    private lateinit var accounts: AccountService
    private lateinit var rss: RssHelper
    private lateinit var service: LocalRssService
    private val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    private val url get() = "http://127.0.0.1:${server.address.port}/feed"
    @Volatile private var body = ByteArray(0)

    @Before fun start(): Unit = runBlocking {
        db = Room.inMemoryDatabaseBuilder(context, AndroidDatabase::class.java).allowMainThreadQueries()
            .setQueryCallback({ _, values -> mostAsked.updateAndGet { maxOf(it, values.size) } }, { it.run() }).build()
        accounts = AccountService(
            context = context, accountDao = db.accountDao(), groupDao = db.groupDao(), feedDao = db.feedDao(),
            articleDao = db.articleDao(), coroutineScope = scope, settingsProvider = SettingsProvider(context, scope, Dispatchers.IO),
        )
        server.createContext("/feed") { x ->
            x.responseHeaders.add("Content-Type", "application/rss+xml")
            x.sendResponseHeaders(200, body.size.toLong()); x.responseBody.use { it.write(body) }
        }
        server.createContext("/") { x -> x.sendResponseHeaders(404, -1); x.close() }
        server.start()
        val account = accounts.addAccount(Account(name = "mine", type = AccountType.Local))
        withTimeout(10_000) { accounts.currentAccountFlow.first { it?.id == account.id } }
        rss = RssHelper(context, Dispatchers.IO, OkHttpClient())
        service = LocalRssService(
            context, db.articleDao(), db.feedDao(), rss, mock(), db.groupDao(),
            Dispatchers.IO, Dispatchers.Default, mock(), accounts, SyncLogger(context, scope),
        )
    }

    @After fun stop() { server.stop(0); scope.cancel(); db.close() }

    // ---- a show: what an episode's address looks like in the wild
    private val addresses = mapOf<String, (Int) -> String>(
        "its own address" to { "<link>https://show.example/ep/$it</link>" },
        "no address" to { "" },
        "an empty address" to { "<link/>" },
        "the show's address" to { "<link>https://show.example</link>" },
    )

    private fun day(n: Int) = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss 'GMT'", Locale.US).apply { timeZone = TimeZone.getTimeZone("GMT") }
        .format(Date(System.currentTimeMillis() - (100L - n) * 24 * 60 * 60 * 1000))

    private fun show(episodes: IntProgression, dated: Boolean = true, address: (Int) -> String) = buildString {
        append("""<?xml version="1.0" encoding="UTF-8"?><rss version="2.0"><channel><title>Show</title><link>https://show.example</link><description>d</description>""")
        for (i in episodes) append("<item><title>Episode $i</title><description>About $i</description>${address(i)}<guid isPermaLink=\"false\">guid-$i</guid>${if (dated) "<pubDate>${day(i)}</pubDate>" else ""}<enclosure url=\"https://cdn.example/$i.mp3\" length=\"1\" type=\"audio/mpeg\"/></item>")
        append("</channel></rss>")
    }.toByteArray()

    private fun titles(where: String = "1=1") = db.openHelper.readableDatabase.query("SELECT title FROM article WHERE $where").use { c -> generateSequence { if (c.moveToNext()) c.getString(0) else null }.toList() }
        .map { it.substringAfter(' ').toInt() }.sorted()

    private suspend fun follow() = service.subscribe(url, rss.searchFeed(url).feed, accounts.getDefaultGroup().id, false, false, false)
    private suspend fun refresh() { service.sync(accounts.getCurrentAccountId(), null, null) }
    private fun forgetAll() { db.openHelper.writableDatabase.apply { execSQL("DELETE FROM article"); execSQL("DELETE FROM feed"); execSQL("DELETE FROM archived_article") } }

    /** Lede (owner, 26 Dec): a paused feed is left out of the refresh, and catches up once it is switched on again. */
    @Test fun aPausedShowBringsNothingUntilItIsSwitchedOnAgain(): Unit = runBlocking {
        forgetAll()
        Paused.init(context)
        val address = addresses.values.first()
        body = show(3 downTo 1, address = address); follow()
        val id = db.openHelper.readableDatabase.query("SELECT id FROM feed").use { it.moveToFirst(); it.getString(0) }
        try {
            Paused.set(id, true)
            body = show(5 downTo 1, address = address); refresh()
            assertEquals("paused", listOf(1, 2, 3), titles())
            Paused.set(id, false)
            refresh()
            assertEquals("switched on again", listOf(1, 2, 3, 4, 5), titles())
        } finally {
            Paused.set(id, false)
        }
    }

    @Test fun newEpisodesComeWhateverTheirAddress(): Unit = runBlocking {
        for ((name, address) in addresses) {
            forgetAll()
            body = show(3 downTo 1, address = address); follow()
            assertEquals("followed, $name", listOf(1, 2, 3), titles())
            body = show(5 downTo 1, address = address); refresh()
            assertEquals("a refresh later, $name", listOf(1, 2, 3, 4, 5), titles())
            refresh()
            assertEquals("nothing new, $name", listOf(1, 2, 3, 4, 5), titles())
        }
    }

    @Test fun aShowFromAnImportGetsAllItsEpisodes(): Unit = runBlocking {
        for ((name, address) in addresses) {
            forgetAll()
            db.feedDao().insert(Feed(id = "f", name = "Show", url = url, groupId = accounts.getDefaultGroup().id, accountId = accounts.getCurrentAccountId()))
            body = show(3 downTo 1, address = address); refresh()
            assertEquals("the first refresh, $name", listOf(1, 2, 3), titles())
            body = show(5 downTo 1, address = address); refresh()
            assertEquals("the second, $name", listOf(1, 2, 3, 4, 5), titles())
        }
    }

    @Test fun aFeedWithoutDaysToo(): Unit = runBlocking {
        for ((name, address) in addresses) {
            forgetAll()
            body = show(3 downTo 1, dated = false, address = address); follow()
            body = show(5 downTo 1, dated = false, address = address); refresh(); refresh()
            assertEquals(name, listOf(1, 2, 3, 4, 5), titles())
        }
    }

    @Test fun whatTheCleanUpTookAwayStaysAwayAndTheNextEpisodesCome(): Unit = runBlocking {
        for (dated in listOf(true, false)) for ((name, address) in addresses) {
            forgetAll()
            body = show(20 downTo 1, dated, address); follow()
            // Read 40 days ago, all but the last two.
            db.openHelper.writableDatabase.execSQL("UPDATE article SET updateAt = updateAt - ${40L * 24 * 60 * 60 * 1000}, date = MIN(date, updateAt - ${40L * 24 * 60 * 60 * 1000}), isUnread = title IN ('Episode 19', 'Episode 20')")
            assertEquals("cleared, $name, dated $dated", 18, service.clearKeepArchivedArticles().size)
            refresh()
            assertEquals("a refresh later, $name, dated $dated", listOf(19, 20), titles())
            body = show(22 downTo 1, dated, address); refresh(); refresh()
            assertEquals("two new ones, $name, dated $dated", listOf(19, 20, 21, 22), titles())
        }
    }

    @Test fun aFeedWithFarMoreThanAThousandStories(): Unit = runBlocking {
        val own = addresses.getValue("its own address")
        body = show(1500 downTo 1, dated = false, address = own); refreshAfterImport()
        body = show(1505 downTo 1, dated = false, address = own); refresh()
        assertEquals((1..1505).toList(), titles())
        // Android 10 and 11 allow 999 values in one question; more was an error, and the feed stood still.
        assertTrue("one question held ${mostAsked.get()} values", mostAsked.get() <= 999)
    }

    private suspend fun refreshAfterImport() {
        db.feedDao().insert(Feed(id = "f", name = "Show", url = url, groupId = accounts.getDefaultGroup().id, accountId = accounts.getCurrentAccountId()))
        refresh()
    }

    @Test fun starredEpisodesComeBackFromABackup(): Unit = runBlocking {
        val backup = BackupService(
            context, mock(), mock(), mock(), db.articleDao(), db.briefArticleDao(), db.feedDao(), db.groupDao(), accounts, mock(), mock(), mock(), mock(), Dispatchers.IO,
        )
        for ((name, address) in addresses) {
            forgetAll()
            body = show(6 downTo 1, address = address)
            follow()
            db.openHelper.writableDatabase.execSQL("UPDATE article SET isStarred = 1 WHERE title IN ('Episode 2', 'Episode 3', 'Episode 5')")
            val file = backupOfTheStarred()

            // The same phone, the stars gone.
            db.openHelper.writableDatabase.execSQL("UPDATE article SET isStarred = 0")
            backup.restore(file)
            assertEquals("the stories are there, $name", listOf(2, 3, 5), titles("isStarred = 1"))
            assertEquals("no copies, $name", (1..6).toList(), titles())

            // A new phone: the feed, no stories yet; then the first refresh.
            db.openHelper.writableDatabase.execSQL("DELETE FROM article")
            backup.restore(file)
            assertEquals("brought back, $name", listOf(2, 3, 5), titles("isStarred = 1"))
            refresh()
            assertEquals("and the others with the refresh, $name", (1..6).toList(), titles())
            assertEquals(name, listOf(2, 3, 5), titles("isStarred = 1"))
        }
    }

    /** Lede (owner, 26 Dec): a backup behind a password is restored with it, and not without. */
    @Test fun aBackupBehindAPassword_isRestoredWithIt(): Unit = runBlocking {
        val backup = BackupService(
            context, mock(), mock(), mock(), db.articleDao(), db.briefArticleDao(), db.feedDao(), db.groupDao(), accounts, mock(), mock(), mock(), mock(), Dispatchers.IO,
        )
        forgetAll()
        body = show(4 downTo 1, address = addresses.values.first())
        follow()
        db.openHelper.writableDatabase.execSQL("UPDATE article SET isStarred = 1 WHERE title = 'Episode 2'")
        val sealed = BackupLock.seal(backupOfTheStarred(), "correct horse", rounds = 1000)
        db.openHelper.writableDatabase.execSQL("UPDATE article SET isStarred = 0")

        assertEquals(false, (runCatching { backup.restore(sealed) }.exceptionOrNull() as BackupPasswordNeeded).wrong)
        assertEquals(true, (runCatching { backup.restore(sealed, password = "something else") }.exceptionOrNull() as BackupPasswordNeeded).wrong)
        assertEquals("nothing was touched", emptyList<Int>(), titles("isStarred = 1"))
        backup.restore(sealed, password = "correct horse")
        assertEquals(listOf(2), titles("isStarred = 1"))
    }

    /** A backup file as Lede writes it, with only its list of starred stories (the other parts need the rest of the app). */
    private suspend fun backupOfTheStarred(): ByteArray = ByteArrayOutputStream().also { out ->
        val starred = db.briefArticleDao().queryForGist(accounts.getCurrentAccountId(), unreadOnly = false, starredOnly = true, limit = 100).map {
            StarredArticleBackup(it.feed.url, it.article.title, it.article.author, it.article.link, it.article.date.time, it.article.rawDescription, it.article.shortDescription, it.article.img, it.article.isUnread)
        }
        ZipOutputStream(out).use { zip ->
            fun put(name: String, words: String) { zip.putNextEntry(ZipEntry(name)); zip.write(words.toByteArray()); zip.closeEntry() }
            put("manifest.json", Json.encodeToString(BackupManifest(format = 1, app = "test", createdAt = 0)))
            put("starred.json", Json.encodeToString(starred))
        }
    }.toByteArray()
}
