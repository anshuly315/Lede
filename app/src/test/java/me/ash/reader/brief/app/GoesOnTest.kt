package me.ash.reader.brief.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Lede (audit, 26 Dec, F93): Save for later and Follow, asked for on a page that is left at once, are still done. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class GoesOnTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Test fun workAskedForOnAPage_isDoneAfterThePageIsGone(): Unit = runBlocking {
        val app = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val page = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        var asOnThePage = false
        var asNow = false
        page.launch { delay(300); asOnThePage = true } // as it was: in the page's own scope
        val job = context.goesOn(app) { delay(300); asNow = true; null }
        page.cancel() // Back, at once
        job.join()
        delay(400)
        assertEquals("the old way finished after all", false, asOnThePage)
        assertEquals(true, asNow)
        app.cancel()
    }

    @Test fun workThatFails_closesNothing(): Unit = runBlocking {
        val app = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        context.goesOn(app) { error("no connection") }.join()
        var later = false
        context.goesOn(app) { later = true; null }.join()
        assertEquals("the app's scope still works", true, later)
        app.cancel()
    }
}
