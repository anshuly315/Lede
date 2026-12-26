package me.ash.reader.brief.backup.cloud

import me.ash.reader.brief.accounts.secret
import me.ash.reader.brief.accounts.putSecret
import android.content.Context
import android.net.Uri
import androidx.core.content.edit
import java.io.IOException
import okhttp3.Credentials
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * Nextcloud, or any WebDAV storage: no app keys, only the server, a user name and an app password
 * (Nextcloud → Settings → Security → Devices & sessions → Create new app password). Backups go into
 * a "Lede" folder in the user's files.
 *
 * The address can be the Nextcloud home page (`https://cloud.example.com`): the WebDAV path
 * (`/remote.php/dav/files/<user>`) is added. An address that is already a WebDAV one (it has
 * `remote.php`, `dav` or `webdav` in it) is used as it is, so other WebDAV services work too.
 */
object WebDavTarget : CloudTarget {
    override val id = "webdav"
    override val title = "Nextcloud"

    private const val FOLDER = "Lede"

    override fun isConnected(context: Context) = CloudBackup.prefs(context).getString("dav_url", null) != null

    override fun account(context: Context): String? {
        val p = CloudBackup.prefs(context)
        val url = p.getString("dav_url", null) ?: return null
        return p.getString("dav_user", "") + " · " + (Uri.parse(url).host ?: url)
    }

    fun savedUrl(context: Context) = CloudBackup.prefs(context).getString("dav_url", "").orEmpty()

    fun savedUser(context: Context) = CloudBackup.prefs(context).getString("dav_user", "").orEmpty()

    /** Checks the server and saves it when it works; throws with the reason otherwise. Blocking. */
    fun connect(context: Context, url: String, user: String, password: String) {
        val clean = url.trim().let { if (it.startsWith("http://") || it.startsWith("https://")) it else "https://$it" }.trimEnd('/')
        val folder = folderUrl(clean, user.trim())
        val auth = Credentials.basic(user.trim(), password, Charsets.UTF_8)
        makeFolder(folder, auth)
        propfind(folder, auth) // proves we can read it back
        CloudBackup.prefs(context).edit {
            putString("dav_url", clean)
            putString("dav_user", user.trim())
            putSecret("dav_pass", password) // Lede (audit, 26 Dec, F62): sealed
        }
    }

    private fun folderUrl(base: String, user: String): String {
        val lower = base.lowercase()
        val dav = if ("remote.php" in lower || "/dav" in lower || "webdav" in lower) base else "$base/remote.php/dav/files/${Uri.encode(user)}"
        return "$dav/$FOLDER/"
    }

    private fun saved(context: Context): Pair<String, String> {
        val p = CloudBackup.prefs(context)
        val url = checkNotNull(p.getString("dav_url", null)) { "Nextcloud is not set up" }
        val user = p.getString("dav_user", "").orEmpty()
        val password = p.secret("dav_pass")
        check(password.isNotEmpty()) { "The saved password can't be read any more. Disconnect and connect again" }
        return folderUrl(url, user) to Credentials.basic(user, password, Charsets.UTF_8)
    }

    private fun makeFolder(folder: String, auth: String) {
        CloudBackup.http
            .newCall(Request.Builder().url(folder).header("Authorization", auth).method("MKCOL", null).build())
            .execute()
            .use {
                // 405: it is already there.
                if (!it.isSuccessful && it.code != 405) throw IOException(
                    when (it.code) {
                        401 -> "Wrong user name or password"
                        404 -> "No WebDAV folder at this address"
                        else -> "HTTP ${it.code}"
                    }
                )
            }
    }

    private fun propfind(folder: String, auth: String): String {
        val body =
            """<?xml version="1.0"?><d:propfind xmlns:d="DAV:"><d:prop><d:displayname/></d:prop></d:propfind>"""
                .toRequestBody("application/xml; charset=utf-8".toMediaType())
        return CloudBackup.http
            .newCall(Request.Builder().url(folder).header("Authorization", auth).header("Depth", "1").method("PROPFIND", body).build())
            .execute()
            .bodyOrThrow()
    }

    override fun upload(context: Context, name: String, bytes: ByteArray) {
        val (folder, auth) = saved(context)
        makeFolder(folder, auth)
        CloudBackup.http
            .newCall(
                Request.Builder()
                    .url(folder + Uri.encode(name))
                    .header("Authorization", auth)
                    .put(bytes.toRequestBody(me.ash.reader.brief.backup.BackupLock.run { kind(isSealed(bytes)) }.toMediaType()))
                    .build()
            )
            .execute()
            .bodyOrThrow()
    }

    override fun list(context: Context): List<RemoteFile> {
        val (folder, auth) = saved(context)
        // Every <d:href> (any namespace prefix) is an entry; the folder itself ends with "/".
        return Regex("<(?:[A-Za-z0-9]+:)?href>([^<]+)</(?:[A-Za-z0-9]+:)?href>", RegexOption.IGNORE_CASE)
            .findAll(propfind(folder, auth))
            .map { it.groupValues[1] }
            .filterNot { it.endsWith("/") }
            .map { Uri.decode(it.substringAfterLast('/')) }
            .map { RemoteFile(it, it) }
            .toList()
    }

    override fun delete(context: Context, file: RemoteFile) {
        val (folder, auth) = saved(context)
        CloudBackup.http
            .newCall(Request.Builder().url(folder + Uri.encode(file.name)).header("Authorization", auth).delete().build())
            .execute()
            .bodyOrThrow()
    }

    override fun disconnect(context: Context) {
        CloudBackup.prefs(context).edit {
            remove("dav_url")
            remove("dav_pass")
            // The user name stays, to fill the box next time.
        }
    }
}
