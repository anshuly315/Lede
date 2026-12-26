package me.ash.reader.brief.readlater

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Lede (audit, 26 Dec, F58): a page shared to Read later was lost when the little sheet was closed before a slow page
 * had answered. The save belongs to the app now.
 */
class SavesGoOnTest {
    private val app = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Test fun theSheetClosedEarly_thePageIsStillSaved_andSaidSo() = runBlocking {
        val saves = SavesGoOn<String>()
        val pageAnswers = CompletableDeferred<Unit>()
        val said = CompletableDeferred<Result<String>>()
        var sheetUp = true
        val sheet = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        var shown: String? = null

        val saving = saves.start(app, "https://slow.example/a", { !sheetUp }, { said.complete(it) }) { pageAnswers.await(); "saved" }
        sheet.launch { shown = saving.await().getOrNull() }
        sheet.cancel(); sheetUp = false // Back, before the page has answered
        pageAnswers.complete(Unit)

        assertEquals("saved", withTimeout(5000) { saving.await() }.getOrNull())
        assertEquals("saved", withTimeout(5000) { said.await() }.getOrNull())
        assertEquals("the sheet itself was gone", null, shown)
    }

    @Test fun withTheSheetStillUp_nothingIsSaidTwice() = runBlocking {
        val saves = SavesGoOn<String>()
        var said = 0
        val saving = saves.start(app, "https://quick.example/a", { false }, { said++ }) { "saved" }
        assertEquals("saved", withTimeout(5000) { saving.await() }.getOrNull())
        assertEquals(0, said)
    }

    @Test fun aSaveThatFails_saysSo_whenNoSheetIsLeft() = runBlocking {
        val saves = SavesGoOn<String>()
        val said = CompletableDeferred<Result<String>>()
        val saving = saves.start(app, "https://gone.example/a", { true }, { said.complete(it) }) { error("no such page") }
        assertTrue(withTimeout(5000) { saving.await() }.isFailure)
        assertTrue(withTimeout(5000) { said.await() }.isFailure)
    }

    @Test fun aSheetMadeAnewWhileItSaves_waitsForTheSameSave_andALaterShareSavesAgain() = runBlocking {
        val saves = SavesGoOn<String>()
        val pageAnswers = CompletableDeferred<Unit>()
        var started = 0
        val first = saves.start(app, "https://slow.example/b", { false }, { }) { started++; pageAnswers.await(); "saved" }
        val turned = saves.start(app, "https://slow.example/b", { false }, { }) { started++; "saved twice" }
        assertSame(first, turned)
        pageAnswers.complete(Unit)
        assertEquals("saved", withTimeout(5000) { turned.await() }.getOrNull())
        assertEquals(1, started)

        val later = saves.start(app, "https://slow.example/b", { false }, { }) { started++; "saved again" }
        assertEquals("saved again", withTimeout(5000) { later.await() }.getOrNull())
        assertEquals(2, started)
    }
}
