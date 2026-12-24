package me.ash.reader.brief.feeds

import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okio.Buffer
import okio.BufferedSource
import okio.Source
import okio.Timeout
import okio.buffer
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Lede (owner, 24 Dec): a refresh and a follow read a long feed one at a time ([LongFeeds]). These check the rule
 * itself with made-up bytes: nothing is cut or changed, short feeds are not held up, two long ones never overlap,
 * and a site that hangs up on a waiting feed is asked once more.
 */
class LongFeedsTest {
    private fun bytes(n: Int) = ByteArray(n) { (it % 251).toByte() }
    private fun source(b: ByteArray): BufferedSource = Buffer().write(b)

    /** A site that sends the first [n] bytes of [b] and then drops the line. */
    private fun hangsUpAfter(b: ByteArray, n: Int): BufferedSource = object : Source {
        var at = 0
        override fun read(sink: Buffer, byteCount: Long): Long {
            if (at >= n) throw IOException("connection reset")
            val k = minOf(byteCount.toInt(), n - at, 512)
            sink.write(b, at, k); at += k
            return k.toLong()
        }
        override fun timeout(): Timeout = Timeout.NONE
        override fun close() {}
    }.buffer()

    @Test fun aShortFeed_goesStraightThrough_whole() = runBlocking {
        val body = bytes(900)
        val got = LongFeeds.read(source(body), long = 1000) { assertFalse("a short feed takes no turn", LongFeeds.busy); it }
        assertArrayEquals(body, got)
    }

    @Test fun aFeedExactlyAtTheLine_isShort() = runBlocking {
        val body = bytes(1000)
        val got = LongFeeds.read(source(body), long = 1000) { assertFalse(LongFeeds.busy); it }
        assertArrayEquals(body, got)
    }

    @Test fun anEmptyReply_isAnEmptyFeed_notAFailure() = runBlocking {
        assertEquals(0, LongFeeds.read(source(ByteArray(0)), long = 1000) { it.size })
    }

    @Test fun aLongFeed_isReadWhole_inItsTurn() = runBlocking {
        val body = bytes(300_000)
        val got = LongFeeds.read(source(body), long = 1000) { assertTrue("a long feed holds the turn", LongFeeds.busy); it }
        assertArrayEquals("not one byte cut or changed", body, got)
        assertFalse("the turn is given back", LongFeeds.busy)
    }

    @Test fun longFeeds_neverOverlap() = runBlocking {
        val now = AtomicInteger(); val most = AtomicInteger()
        val sizes = (1..8).map { i ->
            async(Dispatchers.Default) {
                LongFeeds.read(source(bytes(4000 + i)), long = 1000) {
                    val n = now.incrementAndGet(); most.updateAndGet { m -> maxOf(m, n) }
                    delay(15)
                    now.decrementAndGet()
                    it.size
                }
            }
        }.awaitAll()
        assertEquals((1..8).map { 4000 + it }, sizes)
        assertEquals("only one long feed in memory at a time", 1, most.get())
    }

    @Test fun shortFeeds_areNotHeldUp_byALongOne() = runBlocking {
        val letGo = CompletableDeferred<Unit>()
        val long = async(Dispatchers.Default) { LongFeeds.read(source(bytes(4000)), long = 1000) { letGo.await(); it.size } }
        withTimeout(5000) { while (!LongFeeds.busy) delay(1) }
        val short = withTimeout(5000) { LongFeeds.read(source(bytes(500)), long = 1000) { it.size } } // would time out if it waited
        assertEquals(500, short)
        letGo.complete(Unit)
        assertEquals(4000, long.await())
    }

    @Test fun aSiteThatHangsUpOnAWaitingFeed_isAskedOnceMore() = runBlocking {
        val whole = bytes(5000)
        var asked = 0
        val got = LongFeeds.read(hangsUpAfter(whole, 1500), long = 1000, again = { asked++; whole }) { it }
        assertArrayEquals(whole, got)
        assertEquals(1, asked)
    }

    @Test fun withNoSecondWay_theFailureIsPassedOn_andTheTurnIsFree() = runBlocking {
        val failed = runCatching { LongFeeds.read(hangsUpAfter(bytes(5000), 1500), long = 1000) { it } }.exceptionOrNull()
        assertTrue("an IOException, as before: $failed", failed is IOException)
        assertFalse(LongFeeds.busy)
        assertEquals(4000, LongFeeds.read(source(bytes(4000)), long = 1000) { it.size }) // the next long feed still loads
    }

    @Test fun aFailureWhileReadingTheStories_freesTheTurn() = runBlocking {
        val failed = runCatching { LongFeeds.read(source(bytes(4000)), long = 1000) { error("not a feed") } }.exceptionOrNull()
        assertTrue(failed is IllegalStateException)
        assertFalse(LongFeeds.busy)
    }

    @Test fun theLine_isOneMegabyte() {
        assertEquals(1024 * 1024, LongFeeds.LONG)
    }
}
