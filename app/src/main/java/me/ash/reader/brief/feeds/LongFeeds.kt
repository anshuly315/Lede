package me.ash.reader.brief.feeds

import java.io.IOException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okio.Buffer
import okio.BufferedSource

/*
 * Lede (owner, 24 Dec: "refresh and follow reading whole feeds ... go ahead"): the refresh reads sixteen feeds at
 * once, and a feed is read whole before it is turned into stories. That is fine for the usual feed of a few hundred
 * kilobytes. A podcast feed lists every episode ever made: 5 to 27 MB, and reading one takes five to seven times its
 * size in memory. Several of those side by side is how the Add feeds page ran out of memory on 24 Dec (fixed there
 * by reading only the first megabyte, see FeedHead). A refresh cannot cut a feed short, because some feeds list
 * their oldest story first, so here a long feed is still read whole, but only one long feed at a time.
 *
 * What does not change: which stories a refresh or a follow finds, and how many short feeds load side by side.
 */
object LongFeeds {
    /** A feed over this many bytes waits its turn. */
    const val LONG = 1024 * 1024

    private val oneAtATime = Mutex()

    /** Whether a long feed is being read right now (for tests). */
    internal val busy: Boolean get() = oneAtATime.isLocked

    /**
     * Reads [source] to its end and gives the bytes to [use].
     *
     * A feed of up to [long] bytes goes straight through, as it always did. A longer one stops after its first
     * [long] bytes and waits for its turn; the rest is downloaded, and [use] runs, while no other long feed is in
     * memory. If the site hung up while it waited, [again] fetches it afresh once (without it the failure is
     * passed on, and the feed is tried at the next refresh like any other failure).
     */
    suspend fun <T> read(
        source: BufferedSource,
        long: Int = LONG,
        again: (suspend () -> ByteArray)? = null,
        use: suspend (ByteArray) -> T,
    ): T {
        val buffer = Buffer()
        var ended = false
        while (buffer.size <= long) {
            if (source.read(buffer, 64 * 1024L) == -1L) { ended = true; break }
        }
        if (ended) return use(buffer.readByteArray())
        return oneAtATime.withLock {
            val bytes = try {
                buffer.writeAll(source)
                buffer.readByteArray()
            } catch (e: IOException) {
                buffer.clear()
                again?.invoke() ?: throw e
            }
            use(bytes)
        }
    }
}
