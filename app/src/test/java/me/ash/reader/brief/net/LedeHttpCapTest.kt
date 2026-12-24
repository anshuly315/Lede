package me.ash.reader.brief.net

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Lede (audit, 24 Dec, PERF-02): a network answer is read up to a limit and no further. */
class LedeHttpCapTest {
    @Test fun anAnswerWithinTheLimit_isReadWhole() {
        val text = "Lede reads feeds. " + "नमस्ते ".repeat(50)
        assertEquals(text, LedeHttp.readCapped(ByteArrayInputStream(text.toByteArray()), 10_000))
    }

    @Test fun anAnswerExactlyAtTheLimit_isRead() {
        val bytes = ByteArray(4096) { 'a'.code.toByte() }
        assertEquals(4096, LedeHttp.readCapped(ByteArrayInputStream(bytes), 4096)?.length)
    }

    @Test fun anAnswerOverTheLimit_isRefused() {
        assertNull(LedeHttp.readCapped(ByteArrayInputStream(ByteArray(4097)), 4096))
    }

    @Test fun aSmallGzipThatUnpacksHuge_isRefused() {
        val packed = ByteArrayOutputStream().also { out -> GZIPOutputStream(out).use { it.write(ByteArray(8 * 1024 * 1024)) } }.toByteArray()
        assertTrue("the packed bomb is small", packed.size < 64 * 1024)
        assertNull(LedeHttp.readCapped(GZIPInputStream(ByteArrayInputStream(packed)), 1024 * 1024))
    }
}
