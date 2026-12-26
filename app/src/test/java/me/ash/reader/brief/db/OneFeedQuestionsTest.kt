package me.ash.reader.brief.db

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import java.io.File
import me.ash.reader.infrastructure.db.AndroidDatabase
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Lede (audit, 26 Dec, F99): every question about ONE feed also names the account, and SQLite then took the account's
 * index and read every story of the account: 192 ms for each feed at each refresh with 50,000 stories, 3.8 ms through
 * the feed's index. `+accountId` keeps the account out of the choice. Here each such question of ArticleDao is put to
 * the real tables and must go through the feed's index.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class OneFeedQuestionsTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val db = Room.inMemoryDatabaseBuilder(context, AndroidDatabase::class.java).allowMainThreadQueries().build()
    @After fun close() = db.close()

    private val dao: String =
        listOf(File("src/main"), File("app/src/main")).first { it.isDirectory }.resolve("java/me/ash/reader/domain/repository/ArticleDao.kt").readText()

    /** The questions about one feed, as SQLite gets them (every value a 1). */
    private val questions: List<String> =
        Regex("""@Query\(\s*(?:"{3}(.*?)"{3}|"((?:[^"\\]|\\.)*)")""", RegexOption.DOT_MATCHES_ALL).findAll(dao)
            .map { it.groupValues[1].ifEmpty { it.groupValues[2] } }
            .filter { Regex("""(?<![:\w.])(a\.)?feedId = :feedId""").containsMatchIn(it) && "(:feedId IS NULL" !in it }
            .map { it.replace(Regex(""":\w+"""), "1").trim() }
            .toList()

    private fun plan(sql: String): String =
        db.openHelper.readableDatabase.query("EXPLAIN QUERY PLAN $sql").use { c ->
            buildString { while (c.moveToNext()) appendLine(c.getString(c.getColumnIndexOrThrow("detail"))) }
        }

    @Test fun theTestLooksAtThem() = assertTrue("questions about one feed: ${questions.size}", questions.size >= 18)

    @Test fun everyQuestionAboutOneFeed_goesThroughThatFeedsIndex() {
        val wrong = questions.mapNotNull { q ->
            val plan = plan(q)
            val article = plan.lines().filter { Regex("""\b(article|a)\b""").containsMatchIn(it.substringBefore(" USING")) && "feed AS" !in it }
            if (article.any { "index_article_feedId" in it } && article.none { "index_article_accountId" in it || it.startsWith("SCAN") }) null
            else q.lineSequence().first().trim().take(60) + " -> " + plan.trim().replace("\n", " | ")
        }
        assertEquals("questions that read more than the one feed", emptyList<String>(), wrong)
    }
}
