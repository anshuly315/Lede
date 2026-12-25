package me.ash.reader.brief.readlater

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Test

/** Lede (25 Dec): opening one notice of a site that needs a browser started seven browsers at once. */
class HiddenTurnsTest {
    private val turns = HiddenTurns()
    private val begun = mutableListOf<String>()
    private val loaded = HashMap<String, CompletableDeferred<Unit>>()

    private fun CoroutineScope.page(url: String, ahead: Boolean = true): Job = launch(start = CoroutineStart.UNDISPATCHED) {
        turns.take(url, ahead) { begun += url; loaded.getOrPut(url) { CompletableDeferred() }.await() }
    }

    private suspend fun settle() = repeat(6) { yield() }

    private suspend fun done(url: String) { loaded.getValue(url).complete(Unit); settle() }

    @Test fun pagesGotReadyAhead_goOneAtATime_inTheOrderAsked() = runBlocking {
        listOf("a", "b", "c").forEach { page(it) }
        assertEquals(listOf("a"), begun)
        done("a")
        assertEquals(listOf("a", "b"), begun)
        done("b"); done("c")
        page("d")
        assertEquals("the line is free again", listOf("a", "b", "c", "d"), begun)
        done("d")
    }

    @Test fun theStoryOnTheScreen_waitsForNobody() = runBlocking {
        page("next"); page("after")
        page("open", ahead = false)
        assertEquals(listOf("next", "open"), begun)
        done("open")
        assertEquals("the line moves only when its own page is done", listOf("next", "open"), begun)
        done("next")
        assertEquals(listOf("next", "open", "after"), begun)
        done("after")
    }

    @Test fun aStoryTurnedTo_stopsWaiting() = runBlocking {
        listOf("a", "b", "c", "d").forEach { page(it) }
        turns.first("c"); settle()
        assertEquals(listOf("a", "c"), begun)
        done("c")
        assertEquals("it had left the line, so nobody moves up", listOf("a", "c"), begun)
        done("a")
        assertEquals(listOf("a", "c", "b"), begun)
        page("c")
        assertEquals("the story on the screen, asked for once more", listOf("a", "c", "b", "c"), begun)
        done("b"); done("d")
        assertEquals("d", begun.last())
    }

    @Test fun oneCalledOff_holdsUpNobody() = runBlocking {
        val first = page("a")
        val second = page("b")
        page("c"); page("d")
        second.cancelAndJoin(); settle()
        assertEquals(listOf("a"), begun)
        first.cancelAndJoin(); settle()
        assertEquals(listOf("a", "c"), begun)
        done("c"); done("d")
        assertEquals(listOf("a", "c", "d"), begun)
    }

    @Test fun oneGivenItsTurnWhileCalledOff_passesItOn() = runBlocking {
        page("a")
        val second = page("b")
        page("c")
        loaded.getValue("a").complete(Unit)
        yield() // "a" is done and the turn is b's, which hasn't woken up yet
        second.cancel(); settle()
        done("c")
        assertEquals("c", begun.last())
    }

    @Test fun aPageThatFails_passesTheTurnOn() = runBlocking {
        val failed = launch { runCatching { turns.take("a", true) { yield(); error("no page") } } }
        yield()
        page("b"); failed.join(); settle()
        assertEquals(listOf("b"), begun)
        done("b")
    }
}
