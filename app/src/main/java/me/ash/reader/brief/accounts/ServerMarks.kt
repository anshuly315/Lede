package me.ash.reader.brief.accounts

import android.content.Context
import androidx.core.content.edit
import me.ash.reader.brief.backup.ledePrefs

/**
 * Lede (audit, 26 Dec, F09, F11, F15): what an account's server has still to be told: the stories read, unread, starred or
 * unstarred on this phone. The server was told once, at that moment. Without a connection that was lost (kept only
 * while Lede ran, or not at all), and the next refresh put the stories back the way the server had them.
 *
 * They wait here until the server has taken them, and a refresh leaves those stories alone meanwhile. The ids are the
 * server's own (without the account's number in front). A mark takes its opposite away.
 */
object ServerMarks {
    enum class Mark(internal val key: String) {
        Read("r"), Unread("u"), Star("s"), Unstar("x");

        val opposite: Mark get() = when (this) { Read -> Unread; Unread -> Read; Star -> Unstar; Unstar -> Star }
    }

    private const val FILE = "lede_server_marks"
    private fun name(accountId: Int, mark: Mark) = "$accountId.${mark.key}"
    private fun Context.kept(accountId: Int, mark: Mark): Set<String> = ledePrefs(FILE).getStringSet(name(accountId, mark), emptySet()).orEmpty()

    @Synchronized fun add(context: Context, accountId: Int, mark: Mark, ids: Collection<String>) {
        if (ids.isEmpty()) return
        val new = ids.toSet()
        val other = context.kept(accountId, mark.opposite)
        context.ledePrefs(FILE).edit(commit = true) {
            putStringSet(name(accountId, mark), context.kept(accountId, mark) + new)
            if (other.any { it in new }) putStringSet(name(accountId, mark.opposite), other - new)
        }
    }

    /** The server has these now (or will never take them). */
    @Synchronized fun told(context: Context, accountId: Int, mark: Mark, ids: Collection<String>) {
        if (ids.isEmpty()) return
        val left = context.kept(accountId, mark) - ids.toSet()
        context.ledePrefs(FILE).edit(commit = true) { if (left.isEmpty()) remove(name(accountId, mark)) else putStringSet(name(accountId, mark), left) }
    }

    @Synchronized fun waiting(context: Context, accountId: Int, mark: Mark): Set<String> = context.kept(accountId, mark).toSet()

    /** Everything that waits, by mark. */
    fun waiting(context: Context, accountId: Int): Map<Mark, Set<String>> = Mark.entries.associateWith { waiting(context, accountId, it) }

    /** The account is gone. */
    @Synchronized fun forget(context: Context, accountId: Int) {
        context.ledePrefs(FILE).edit(commit = true) { Mark.entries.forEach { remove(name(accountId, it)) } }
    }
}
