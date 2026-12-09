package me.ash.reader.brief.backup.cloud

import android.content.Context
import android.net.Uri
import androidx.core.content.edit
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/**
 * OneDrive (personal Microsoft accounts): backups go into Lede's own app folder (OneDrive → Apps →
 * Lede), the only place it can see (`Files.ReadWrite.AppFolder`). Sign-in through the browser
 * ([CloudAuth]); Microsoft hands out a new refresh token with each access token, and both are kept.
 */
object OneDriveTarget : CloudTarget, BrowserSignIn {
    override val id = "onedrive"
    override val title = "OneDrive"
    override val host = "onedrive"
    override val configured get() = CloudKeys.ONEDRIVE_CLIENT_ID.isNotBlank()

    private const val AUTHORITY = "https://login.microsoftonline.com/consumers/oauth2/v2.0"
    private const val SCOPES = "Files.ReadWrite.AppFolder User.Read offline_access"
    private const val GRAPH = "https://graph.microsoft.com/v1.0"

    override fun isConnected(context: Context) = configured && CloudBackup.prefs(context).getString("od_refresh", null) != null

    override fun account(context: Context): String? = CloudBackup.prefs(context).getString("od_account", null)

    fun signIn(context: Context) =
        CloudAuth.start(
            context,
            host,
            "$AUTHORITY/authorize",
            mapOf("client_id" to CloudKeys.ONEDRIVE_CLIENT_ID, "scope" to SCOPES, "response_mode" to "query", "prompt" to "select_account"),
        )

    override fun finishSignIn(context: Context, code: String, verifier: String) {
        val json =
            CloudAuth.tokenRequest(
                "$AUTHORITY/token",
                mapOf(
                    "client_id" to CloudKeys.ONEDRIVE_CLIENT_ID,
                    "grant_type" to "authorization_code",
                    "code" to code,
                    "redirect_uri" to CloudAuth.redirectUri(host),
                    "code_verifier" to verifier,
                    "scope" to SCOPES,
                ),
            )
        save(context, json)
        val who =
            runCatching {
                    val me = JSONObject(get(context, "$GRAPH/me"))
                    me.optString("userPrincipalName").ifBlank { me.optString("displayName") }.ifBlank { null }
                }
                .getOrNull()
        CloudBackup.prefs(context).edit { putString("od_account", who) }
    }

    private fun save(context: Context, json: JSONObject) {
        CloudBackup.prefs(context).edit {
            json.optString("refresh_token").ifBlank { null }?.let { putString("od_refresh", it) }
            putString("od_access", json.getString("access_token"))
            putLong("od_expiry", System.currentTimeMillis() + json.optLong("expires_in", 3600) * 1000)
        }
    }

    private fun token(context: Context): String {
        val p = CloudBackup.prefs(context)
        val access = p.getString("od_access", null)
        if (access != null && p.getLong("od_expiry", 0) > System.currentTimeMillis() + 60_000) return access
        val refresh = checkNotNull(p.getString("od_refresh", null)) { "Not signed in to OneDrive" }
        val json =
            CloudAuth.tokenRequest(
                "$AUTHORITY/token",
                mapOf(
                    "client_id" to CloudKeys.ONEDRIVE_CLIENT_ID,
                    "grant_type" to "refresh_token",
                    "refresh_token" to refresh,
                    "scope" to SCOPES,
                ),
            )
        save(context, json)
        return json.getString("access_token")
    }

    private fun request(context: Context, url: String) =
        Request.Builder().url(url).header("Authorization", "Bearer " + token(context))

    private fun get(context: Context, url: String): String =
        CloudBackup.http.newCall(request(context, url).get().build()).execute().bodyOrThrow()

    override fun upload(context: Context, name: String, bytes: ByteArray) {
        // A simple upload takes files up to 250 MB; a Lede backup is a few MB.
        val url = "$GRAPH/me/drive/special/approot:/" + Uri.encode(name) + ":/content"
        CloudBackup.http
            .newCall(request(context, url).put(bytes.toRequestBody("application/zip".toMediaType())).build())
            .execute()
            .bodyOrThrow()
    }

    override fun list(context: Context): List<RemoteFile> {
        val json = JSONObject(get(context, "$GRAPH/me/drive/special/approot/children?\$select=id,name&\$top=200"))
        val items = json.getJSONArray("value")
        return (0 until items.length()).map { items.getJSONObject(it) }.map { RemoteFile(it.getString("id"), it.getString("name")) }
    }

    override fun delete(context: Context, file: RemoteFile) {
        CloudBackup.http.newCall(request(context, "$GRAPH/me/drive/items/" + Uri.encode(file.id)).delete().build()).execute().bodyOrThrow()
    }

    override fun disconnect(context: Context) {
        CloudBackup.prefs(context).edit {
            remove("od_refresh")
            remove("od_access")
            remove("od_expiry")
            remove("od_account")
        }
    }
}
