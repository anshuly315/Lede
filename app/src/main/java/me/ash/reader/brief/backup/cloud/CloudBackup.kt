package me.ash.reader.brief.backup.cloud

import android.content.Context
import androidx.compose.runtime.mutableIntStateOf
import androidx.core.content.edit
import me.ash.reader.brief.backup.AutoBackup
import me.ash.reader.ui.ext.showToast
import me.ash.reader.ui.ext.showToastLong
import java.io.IOException
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import okhttp3.Response
import me.ash.reader.brief.backup.ledePrefs

/**
 * Lede (owner, 9 Dec): automatic backups can also go to the cloud (since 12 Dec: Nextcloud or any WebDAV
 * server only; the owner had Dropbox, OneDrive and Google Drive taken out). The same zip that
 * [me.ash.reader.brief.backup.AutoBackup] writes into the chosen folder is uploaded to every
 * service that is connected here (Advanced settings → Cloud backup), and older copies beyond
 * "keep" are deleted there too. Restoring needs nothing new: download the zip from the service's
 * app or website, or pick it straight from the cloud in *Restore from backup*.
 *
 * Sign-ins (tokens, the WebDAV password) live in their own preferences file, which is left out of
 * Android's cloud backup, of moving to a new phone and of Lede's own backup file.
 */
object CloudBackup {
    internal const val PREFS = "lede_cloud_backup"

    internal fun prefs(context: Context) = context.ledePrefs(PREFS)

    /** Bumped whenever a service connects, disconnects or backs up, so the settings redraw. */
    val changes = mutableIntStateOf(0)

    internal fun changed() { changes.intValue++ }

    internal val http: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(2, TimeUnit.MINUTES)
            .writeTimeout(5, TimeUnit.MINUTES)
            .build()
    }

    /** In the order the tiles show. */
    val targets: List<CloudTarget> by lazy { listOf(WebDavTarget) } // Lede (owner, 12 Dec): Dropbox, OneDrive and Google Drive removed

    fun connected(context: Context): List<CloudTarget> = targets.filter { it.isConnected(context) }

    fun anyConnected(context: Context): Boolean = targets.any { it.isConnected(context) }

    /**
     * Uploads [bytes] as [name] to every connected service, then keeps the newest [keep] files
     * whose names start with [prefix]. Blocking (call it off the main thread). True when every
     * connected service took it (also when none is connected).
     */
    fun uploadAll(context: Context, name: String, bytes: ByteArray, prefix: String, keep: Int): Boolean {
        var allOk = true
        for (t in connected(context)) {
            val result = runCatching {
                t.upload(context, name, bytes)
                runCatching { prune(context, t, prefix, keep) } // a failed clean-up still counts as backed up
            }
            prefs(context).edit {
                if (result.isSuccess) {
                    putLong("${t.id}_last_ok", System.currentTimeMillis())
                    remove("${t.id}_error")
                } else {
                    putLong("${t.id}_last_fail", System.currentTimeMillis())
                    putString("${t.id}_error", result.exceptionOrNull()?.message?.take(200) ?: "Unknown error")
                }
            }
            if (result.isFailure) allOk = false
        }
        changed()
        return allOk
    }

    private fun prune(context: Context, t: CloudTarget, prefix: String, keep: Int) {
        t.list(context)
            .filter { it.name.startsWith(prefix) && me.ash.reader.brief.backup.BackupLock.isBackupName(it.name) }
            .sortedByDescending { it.name } // the date is in the name
            .drop(keep.coerceAtLeast(1))
            .forEach { runCatching { t.delete(context, it) } }
    }

    fun lastOk(context: Context, t: CloudTarget): Long = prefs(context).getLong("${t.id}_last_ok", 0)

    /** When the last upload failed and why, if that is newer than the last good one. */
    fun lastFailure(context: Context, t: CloudTarget): Pair<Long, String>? {
        val p = prefs(context)
        val fail = p.getLong("${t.id}_last_fail", 0)
        return if (fail > 0 && fail > lastOk(context, t)) fail to p.getString("${t.id}_error", "").orEmpty() else null
    }

    internal fun forgetHistory(context: Context, t: CloudTarget) {
        prefs(context).edit {
            remove("${t.id}_last_ok")
            remove("${t.id}_last_fail")
            remove("${t.id}_error")
        }
    }
}

/** One file in a service's backup folder. [id] is whatever the service needs to delete it. */
data class RemoteFile(val id: String, val name: String)

/** A place backups can go. Every call that talks to the service blocks and throws on failure. */
interface CloudTarget {
    val id: String
    val title: String

    fun isConnected(context: Context): Boolean

    /** Who is signed in ("name@example.com"), when known. */
    fun account(context: Context): String?

    fun disconnect(context: Context)

    fun upload(context: Context, name: String, bytes: ByteArray)

    fun list(context: Context): List<RemoteFile>

    fun delete(context: Context, file: RemoteFile)
}

/** Throws with the service's own words when the call didn't work; returns the body otherwise. */
internal fun Response.bodyOrThrow(): String = use {
    val text = it.body?.string().orEmpty()
    if (!it.isSuccessful) throw IOException("HTTP ${it.code}: " + text.take(200))
    text
}

/** What happens once a service is connected or disconnected. */
internal object CloudSignIn {
    fun connected(context: Context, target: CloudTarget) {
        CloudBackup.forgetHistory(context, target)
        CloudBackup.changed()
        // Cloud backups ride on the automatic backups: turn them on (weekly) if they were off.
        if (AutoBackup.frequency(context) == AutoBackup.Frequency.Off) {
            AutoBackup.setFrequency(context, AutoBackup.Frequency.Weekly)
            context.showToastLong("${target.title} connected. Automatic backups are now on, weekly, while charging")
        } else {
            AutoBackup.schedule(context)
            context.showToast("${target.title} connected")
        }
    }

    /** After [CloudTarget.disconnect]. */
    fun disconnected(context: Context, target: CloudTarget) {
        CloudBackup.forgetHistory(context, target)
        CloudBackup.changed()
        AutoBackup.schedule(context)
    }
}
