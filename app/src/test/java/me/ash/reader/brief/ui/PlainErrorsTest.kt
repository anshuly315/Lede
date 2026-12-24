package me.ash.reader.brief.ui

import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Lede (audit, 25 Dec, the phone with its network off): the AI card, a translation and the Add feed page showed
 * "Unable to resolve host "generativelanguage.googleapis.com": No address associated with hostname".
 */
class PlainErrorsTest {
    private val raw = "Unable to resolve host \"generativelanguage.googleapis.com\": No address associated with hostname"

    @Test
    fun aServerThatCannotBeFoundReadsAsAConnectionProblem() {
        assertEquals(NO_CONNECTION, UnknownHostException(raw).plainMessage())
        assertEquals(NO_CONNECTION, ConnectException("Failed to connect to /10.0.0.1:443").plainMessage())
    }

    @Test
    fun theSameFailureWrappedInAnotherIsStillFound() {
        assertEquals(NO_CONNECTION, IOException("request failed", UnknownHostException(raw)).plainMessage())
        assertEquals(NO_CONNECTION, RuntimeException(IllegalStateException(IOException(ConnectException("refused")))).plainMessage())
    }

    @Test
    fun theWordsAloneAreEnough_whenTheFailureWasCopiedIntoAnotherKind() {
        // The AI's own error type carries only the message of what went wrong underneath.
        assertEquals(NO_CONNECTION, IllegalStateException(raw).plainMessage("The AI could not answer."))
        assertEquals(NO_CONNECTION, IOException("connect failed: ENETUNREACH (Network is unreachable)").plainMessage())
    }

    @Test
    fun aSlowServerReadsAsATimeOut() {
        assertEquals(TIMED_OUT, SocketTimeoutException("timeout").plainMessage())
        assertEquals(TIMED_OUT, IOException("x", SocketTimeoutException("Read timed out")).plainMessage())
    }

    @Test
    fun anyOtherFailureKeepsItsOwnWords_andOneWithoutWordsGetsTheFallback() {
        assertEquals("This feed has no stories", IllegalStateException("This feed has no stories").plainMessage())
        assertEquals("The AI could not answer.", IllegalStateException().plainMessage("The AI could not answer."))
        assertEquals("Couldn't follow this", RuntimeException("  ").plainMessage("Couldn't follow this"))
    }

    @Test
    fun theShownWordsNeverCarryAServerName() {
        val shown = UnknownHostException(raw).plainMessage()
        assertFalse(shown.contains("googleapis"))
        assertFalse(shown.contains("hostname"))
        assertTrue(UnknownHostException(raw).isNoConnection())
        assertFalse(IllegalArgumentException("bad address").isNoConnection())
    }

    @Test
    fun aFailureThatCausesItselfDoesNotLoopForEver() {
        val a = RuntimeException("a")
        val b = RuntimeException("b", a)
        a.initCause(b)
        assertEquals("b", b.plainMessage())
    }
}
