package me.ash.reader.brief.readlater

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred

/**
 * Lede (25 Dec): whose page the hidden browser opens next. The stories beside the open one are got ready too, and on a
 * site that shows itself only to a browser that meant seven browsers at once: 15 seconds for what one does in four. Those
 * got ready ahead wait here for one another. The story on the screen ([first]) waits for nobody.
 */
internal class HiddenTurns {
    private class Waiting(val url: String) {
        val go = CompletableDeferred<Unit>()
        var holds = true
    }

    private val waiting = ArrayDeque<Waiting>()
    private var busy = false
    private var first: String? = null

    /** The page of the story on the screen now. If it was waiting for its turn, it waits no longer. */
    @Synchronized
    fun first(url: String) {
        first = url
        waiting.filter { it.url == url }.forEach { waiting.remove(it); it.holds = false; it.go.complete(Unit) }
    }

    suspend fun <T> take(url: String, ahead: Boolean, block: suspend () -> T): T {
        val holds = ahead && enter(url)
        try { return block() } finally { if (holds) pass() }
    }

    /** True with the turn taken, false when [url] needs none. */
    private suspend fun enter(url: String): Boolean {
        val mine = synchronized(this) {
            if (url == first) return false
            if (!busy) { busy = true; return true }
            Waiting(url).also(waiting::add)
        }
        try {
            mine.go.await()
        } catch (e: CancellationException) {
            // Given the turn while it was being called off: the next one gets it.
            if (synchronized(this) { !waiting.remove(mine) && mine.holds }) pass()
            throw e
        }
        return mine.holds
    }

    @Synchronized
    private fun pass() {
        val next = waiting.removeFirstOrNull()
        if (next == null) busy = false else next.go.complete(Unit)
    }
}
