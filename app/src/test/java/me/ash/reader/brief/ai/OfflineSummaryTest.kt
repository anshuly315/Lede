package me.ash.reader.brief.ai

import java.net.UnknownHostException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Lede (owner, 25 Dec: "yes fix all five"): Summarize with no internet is written by the AI on the phone. */
class OfflineSummaryTest {
    private var toldPhone = false
    private var askedOnline = false

    private fun run(internet: Boolean, online: Flow<String>): Result<List<String>> = runBlocking {
        runCatching {
            orOnPhone(
                hasInternet = { internet },
                online = { askedOnline = true; online },
                onPhone = { toldPhone = true },
                phone = { flowOf("phone", "phone wrote it") },
            ).toList()
        }
    }

    private val deadServer = java.io.IOException("Unable to resolve host \"ai.example\"", UnknownHostException("ai.example"))

    @Test fun withNoInternet_thePhoneWrites_andTheServerIsNotTried() {
        assertEquals(listOf("phone", "phone wrote it"), run(internet = false, online = flowOf("online")).getOrThrow())
        assertTrue(toldPhone)
        assertFalse("nothing sent to a server that can't be reached", askedOnline)
    }

    @Test fun withInternet_theOnlineAnswerIsKeptAsItIs() {
        assertEquals(listOf("on", "online"), run(internet = true, online = flowOf("on", "online")).getOrThrow())
        assertFalse(toldPhone)
    }

    @Test fun aConnectionThatTurnsOutDead_movesOverToThePhone() {
        assertEquals(listOf("phone", "phone wrote it"), run(internet = true, online = flow { throw deadServer }).getOrThrow())
        assertTrue(toldPhone)
    }

    @Test fun halfAnAnswerIsNeverSwappedForAnother() {
        val r = run(internet = true, online = flow { emit("The first half"); throw deadServer })
        assertTrue(r.isFailure)
        assertFalse(toldPhone)
    }

    @Test fun aRefusalIsStillToldAsItIs() {
        val r = run(internet = true, online = flow { throw IllegalStateException("The key was refused") })
        assertEquals("The key was refused", r.exceptionOrNull()?.message)
        assertFalse("the phone must not hide a wrong key", toldPhone)
    }
}
