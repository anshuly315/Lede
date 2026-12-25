package me.ash.reader.brief.ui

import java.io.EOFException
import java.io.IOException
import java.net.ConnectException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.security.cert.CertPathValidatorException
import java.security.cert.CertificateException
import javax.net.ssl.SSLHandshakeException
import javax.net.ssl.SSLPeerUnverifiedException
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

    /** Lede (25 Dec, adding PGIMER's site): the Add feed page said "java.security.cert.CertPathValidatorException: Trust anchor for…". */
    @Test
    fun aSitesCertificate_andALineThatIsCut_areSaidInWords() {
        val path = CertPathValidatorException("Trust anchor for certification path not found.")
        assertEquals(BAD_CERTIFICATE, SSLHandshakeException("java.security.cert.CertPathValidatorException: Trust anchor for certification path not found.").apply { initCause(CertificateException(path)) }.plainMessage())
        assertEquals(BAD_CERTIFICATE, SSLPeerUnverifiedException("Hostname a.b not verified").plainMessage())
        assertEquals(NO_SECURE_LINE, SSLHandshakeException("Handshake failed").plainMessage())
        assertEquals(CUT_OFF, SocketException("Connection reset").plainMessage())
        assertEquals(CUT_OFF, IOException("unexpected end of stream on https://a.b/...", EOFException("\\n not found: limit=0")).plainMessage())
        assertEquals(BAD_CERTIFICATE, plainMessageOf("javax.net.ssl.SSLHandshakeException: java.security.cert.CertPathValidatorException: Trust anchor for certification path not found.\n\tat x"))
        assertEquals(CUT_OFF, plainMessageOf("java.net.SocketException: Connection reset\n\tat x"))
    }

    @Test fun aReportKeptAsText_readsTheSameWay() {
        assertEquals(NO_CONNECTION, plainMessageOf("java.net.UnknownHostException: Unable to resolve host \"a.b\": No address\n\tat x.y(Z.kt:1)"))
        assertEquals(NO_CONNECTION, plainMessageOf("java.net.ConnectException: Failed to connect to /10.0.0.2:80"))
        assertEquals(TIMED_OUT, plainMessageOf("java.net.SocketTimeoutException: timeout\n\tat x"))
        assertEquals("account type is invalid", plainMessageOf("java.lang.IllegalStateException: account type is invalid\n\tat x"))
        assertEquals("HTTP 500: try later", plainMessageOf("java.lang.RuntimeException: java.io.IOException: HTTP 500: try later"))
        assertEquals("Something went wrong", plainMessageOf("java.lang.NullPointerException\n\tat x"))
        assertEquals("Something went wrong", plainMessageOf(""))
    }
}
