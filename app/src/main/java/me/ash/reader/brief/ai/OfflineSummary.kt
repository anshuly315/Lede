package me.ash.reader.brief.ai

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import me.ash.reader.brief.ui.isNoConnection

/**
 * Lede (owner, 25 Dec): a summary asked for with no internet is written by the AI on the phone, when there is one,
 * instead of failing because the online AI is switched on.
 *
 * With a connection it is the online AI's answer as before. Only a connection that turns out to be dead (the server
 * can't be found) moves over to the phone, and only before a word has arrived: half an answer is never swapped for
 * another one, and a refusal (a wrong key, a spent allowance) is still told as it is. [onPhone] is called when the
 * phone takes over, so the page can say who wrote it.
 */
internal fun orOnPhone(
    hasInternet: () -> Boolean,
    online: () -> Flow<String>,
    onPhone: () -> Unit,
    phone: () -> Flow<String>,
): Flow<String> = flow {
    if (hasInternet()) {
        var started = false
        var lost = false
        online()
            .catch { e -> if (!started && e.isNoConnection()) lost = true else throw e }
            .collect { started = true; emit(it) }
        if (!lost) return@flow
    }
    onPhone()
    emitAll(phone())
}
