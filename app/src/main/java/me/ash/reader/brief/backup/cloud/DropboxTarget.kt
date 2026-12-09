package me.ash.reader.brief.backup.cloud

import android.content.Context
import androidx.core.content.edit
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/**
 * Dropbox: backups go into Lede's own App folder (Dropbox → Apps → Lede), the only place the app
 * can see. Sign-in through the browser ([CloudAuth]); the refresh token is kept, and a fresh
 * access token (4 hours) is fetched when needed.
 */
object DropboxTarget : CloudTarget, BrowserSignIn {
    override val id = "dropbox"
    override val title = "Dropbox"
    override val host = "dropbox"
    override val configured get() = CloudKeys.DROPBOX_APP_KEY.isNotBlank()

    private val JSON = "application/json".toMediaType()

    override fun isConnected(context: Context) = configured && CloudBackup.prefs(context).getString("db_refresh", null) != null

    override fun account(context: Context): String? = CloudBackup.prefs(context).getString("db_account", null)

    fun signIn(context: Context) =
        CloudAuth.start(
            context,
            host,
            "https://www.dropbox.com/oauth2/authorize",
            mapOf("client_id" to CloudKeys.DROPBOX_APP_KEY, "token_access_type" to "offline"),
        )

    override fun finishSignIn(context: Context, code: String, verifier: String) {
        val json =
            CloudAuth.tokenRequest(
                "https://api.dropboxapi.com/oauth2/token",
                mapOf(
                    "grant_type" to "authorization_code",
                    "code" to code,
                    "client_id" to CloudKeys.DROPBOX_APP_KEY,
                    "code_verifier" to verifier,
                    "redirect_uri" to CloudAuth.redirectUri(host),
                ),
            )
        save(context, json)
        val email =
            runCatching {
                    JSONObject(rpc(context, "https://api.dropboxapi.com/2/users/get_current_account", "null"))
                        .optString("email")
                        .ifBlank { null }
                }
                .getOrNull()
        CloudBackup.prefs(context).edit { putString("db_account", email) }
    }

    private fun save(context: Context, json: JSONObject) {
        CloudBackup.prefs(context).edit {
            json.optString("refresh_token").ifBlank { null }?.let { putString("db_refresh", it) }
            putString("db_access", json.getString("access_token"))
            putLong("db_expiry", System.currentTimeMillis() + json.optLong("expires_in", 3600) * 1000)
        }
    }

    private fun token(context: Context): String {
        val p = CloudBackup.prefs(context)
        val access = p.getString("db_access", null)
        if (access != null && p.getLong("db_expiry", 0) > System.currentTimeMillis() + 60_000) return access
        val refresh = checkNotNull(p.getString("db_refresh", null)) { "Not signed in to Dropbox" }
        val json =
            CloudAuth.tokenRequest(
                "https://api.dropboxapi.com/oauth2/token",
                mapOf("grant_type" to "refresh_token", "refresh_token" to refresh, "client_id" to CloudKeys.DROPBOX_APP_KEY),
            )
        save(context, json)
        return json.getString("access_token")
    }

    private fun rpc(context: Context, url: String, body: String): String =
        CloudBackup.http
            .newCall(
                Request.Builder()
                    .url(url)
                    .header("Authorization", "Bearer " + token(context))
                    .post(body.toRequestBody(JSON))
                    .build()
            )
            .execute()
            .bodyOrThrow()

    override fun upload(context: Context, name: String, bytes: ByteArray) {
        val arg = JSONObject().put("path", "/$name").put("mode", "overwrite").put("mute", true).toString()
        CloudBackup.http
            .newCall(
                Request.Builder()
                    .url("https://content.dropboxapi.com/2/files/upload")
                    .header("Authorization", "Bearer " + token(context))
                    .header("Dropbox-API-Arg", arg)
                    .post(bytes.toRequestBody("application/octet-stream".toMediaType()))
                    .build()
            )
            .execute()
            .bodyOrThrow()
    }

    override fun list(context: Context): List<RemoteFile> {
        val json = JSONObject(rpc(context, "https://api.dropboxapi.com/2/files/list_folder", JSONObject().put("path", "").toString()))
        val entries = json.getJSONArray("entries")
        return (0 until entries.length())
            .map { entries.getJSONObject(it) }
            .filter { it.optString(".tag") == "file" }
            .map { RemoteFile(it.getString("path_lower"), it.getString("name")) }
    }

    override fun delete(context: Context, file: RemoteFile) {
        rpc(context, "https://api.dropboxapi.com/2/files/delete_v2", JSONObject().put("path", file.id).toString())
    }

    override fun disconnect(context: Context) {
        // Tell Dropbox to drop the token too; forget it here either way.
        runCatching { rpc(context, "https://api.dropboxapi.com/2/auth/token/revoke", "null") }
        CloudBackup.prefs(context).edit {
            remove("db_refresh")
            remove("db_access")
            remove("db_expiry")
            remove("db_account")
        }
    }
}
