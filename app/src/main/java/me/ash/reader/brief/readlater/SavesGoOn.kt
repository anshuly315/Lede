package me.ash.reader.brief.readlater

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async

/**
 * Lede (audit, 26 Dec, F58): a page shared to Read later is saved by the app, not by the little sheet. The save ran in
 * the sheet's own scope: Back before a slow page had answered, and nothing was saved and nothing said (seen on the
 * emulator: a page that answers after 9 s, Back after 3 s).
 *
 * The save goes on in [scope] (the app's). When no sheet is left to show how it went, [say] tells it instead. One save
 * per address at a time: a sheet made anew while it runs (the phone was turned) waits for the one already going.
 */
internal class SavesGoOn<T> {
    private val running = HashMap<String, Deferred<Result<T>>>()

    @Synchronized
    fun start(scope: CoroutineScope, key: String, sheetGone: () -> Boolean, say: suspend (Result<T>) -> Unit, work: suspend () -> T): Deferred<Result<T>> {
        running[key]?.takeIf { it.isActive }?.let { return it }
        val saving = scope.async {
            val result = runCatching { work() }
            if (sheetGone()) runCatching { say(result) }
            result
        }
        running[key] = saving
        saving.invokeOnCompletion { synchronized(this) { if (running[key] === saving) running.remove(key) } }
        return saving
    }
}
