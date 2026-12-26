package me.ash.reader.brief.data

import android.content.Context
import androidx.compose.runtime.snapshots.Snapshot
import androidx.test.core.app.ApplicationProvider
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import me.ash.reader.brief.sync.StandInServer
import me.ash.reader.domain.data.Diff
import me.ash.reader.domain.data.DiffFile
import me.ash.reader.domain.data.DiffMapHolder
import me.ash.reader.domain.model.account.AccountType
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
 * Lede (audit, 26 Dec, F12): the stories just read wait in a small file until they are in the database. A phone that stopped while
 * it was written left half a file, and Lede closed at every start after that.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class ReadMarksFileTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private lateinit var folder: File
    private val fell = CopyOnWriteArrayList<Throwable>()
    private var before: Thread.UncaughtExceptionHandler? = null
    private val marks = mapOf("1\$a" to Diff(isUnread = false, articleId = "1\$a", feedId = "1\$f"), "1\$b" to Diff(isUnread = true, articleId = "1\$b", feedId = "1\$f"))

    @Before fun start() {
        before = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { _, e -> fell += e }
        folder = File(context.cacheDir, "marks-test").apply { deleteRecursively(); mkdirs() }
    }

    @After fun stop() { Thread.setDefaultUncaughtExceptionHandler(before); folder.deleteRecursively() }

    @Test fun whatIsKept_comesBack_andNothingIsLeftBeside() {
        val file = File(folder, "deeper/diff_map.json")
        DiffFile.write(file, marks)
        assertEquals(marks, DiffFile.read(file))
        assertEquals(listOf("diff_map.json"), file.parentFile!!.list()!!.toList())
        DiffFile.write(file, emptyMap())
        assertFalse("no marks, no file", file.exists())
        assertEquals(emptyMap<String, Diff>(), DiffFile.read(file))
    }

    @Test fun halfAFile_isDropped() {
        for (broken in listOf("""{"1${'$'}a":{"isUnread":false,"articleId":"1${'$'}a","fee""", "", "null", "[1,2]", "\u0000\u0000\u0000", """{"1${'$'}a":null}""")) {
            val file = File(folder, "diff_map.json").apply { writeText(broken) }
            assertEquals(broken, emptyMap<String, Diff>(), DiffFile.read(file))
        }
    }

    /** The whole way: a start with half a file closes nothing, and the next mark is kept again. */
    @Test fun aStartWithHalfAFile() {
        StandInServer(context).use { app ->
            runBlocking {
                val id = app.signIn(AccountType.Local)
                val file = File(context.cacheDir, "diff/$id/diff_map.json")
                file.parentFile!!.mkdirs()
                file.writeText("""{"$id${'$'}1001":{"isUnread":false,"articleId":"$id${'$'}1001","fee""")
                val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default) // without the app's net, so a fault would show
                DiffMapHolder(context, scope, Dispatchers.IO, app.accounts, app.service)
                val gone = withTimeoutOrNull(15_000) { while (file.exists()) delay(50); true }
                assertTrue("the broken file is still there", gone == true)
                delay(300)
                assertEquals(emptyList<Throwable>(), fell.toList())
                scope.cancel()
                Snapshot.sendApplyNotifications()
            }
        }
    }
}
