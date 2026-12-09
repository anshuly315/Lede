package me.ash.reader.brief.backup.cloud

import android.content.Context
import android.content.Intent
import androidx.activity.result.IntentSenderRequest
import androidx.core.content.edit
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Tasks
import java.util.concurrent.TimeUnit
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/**
 * Google Drive: backups go into a "Lede backups" folder that Lede makes. It asks only for
 * `drive.file`, so it can see the files it made and nothing else in the Drive (Google counts that
 * as a light permission and doesn't review it).
 *
 * Sign-in is Google Play services' account sheet (no key in the app: Google recognises Lede by its
 * package name and signing fingerprint, registered in a Google Cloud project; see
 * docs/cloud-backup-setup.md). Play services keeps the grant; each backup asks it for a fresh
 * access token, which it gives without showing anything while the grant stands.
 */
object GoogleDriveTarget : CloudTarget {
    override val id = "gdrive"
    override val title = "Google Drive"

    private const val SCOPE = "https://www.googleapis.com/auth/drive.file"
    private const val FOLDER = "Lede backups"
    private const val FOLDER_MIME = "application/vnd.google-apps.folder"
    private const val API = "https://www.googleapis.com/drive/v3/files"

    private fun request() = AuthorizationRequest.builder().setRequestedScopes(listOf(Scope(SCOPE))).build()

    override fun isConnected(context: Context) = CloudBackup.prefs(context).getBoolean("gd_connected", false)

    override fun account(context: Context): String? = CloudBackup.prefs(context).getString("gd_account", null)

    /**
     * Starts the sign-in. When Google needs to show its account sheet, [launch] gets it to start
     * (with an `ActivityResultContracts.StartIntentSenderForResult` launcher, whose result goes to
     * [finishSignIn]); when access was already granted it finishes at once.
     */
    fun signIn(context: Context, launch: (IntentSenderRequest) -> Unit, onError: (String) -> Unit) {
        Identity.getAuthorizationClient(context)
            .authorize(request())
            .addOnSuccessListener { result ->
                val pending = result.pendingIntent
                if (result.hasResolution() && pending != null) {
                    launch(IntentSenderRequest.Builder(pending.intentSender).build())
                } else {
                    connected(context, result)
                }
            }
            .addOnFailureListener { onError(it.message ?: "Google sign-in is not available") }
    }

    /** The account sheet's answer. False when it was cancelled or failed. */
    fun finishSignIn(context: Context, data: Intent?): Boolean =
        runCatching { Identity.getAuthorizationClient(context).getAuthorizationResultFromIntent(data ?: return false) }
            .getOrNull()
            ?.takeIf { it.accessToken != null }
            ?.let { connected(context, it); true } ?: false

    private fun connected(context: Context, result: AuthorizationResult) {
        @Suppress("DEPRECATION")
        val email = runCatching { result.toGoogleSignInAccount()?.email }.getOrNull()
        CloudBackup.prefs(context).edit {
            putBoolean("gd_connected", true)
            putString("gd_account", email)
            remove("gd_folder")
        }
        CloudSignIn.connected(context, this)
    }

    /** Blocking: a fresh access token from Play services, or an error asking to sign in again. */
    private fun token(context: Context): String {
        val result = Tasks.await(Identity.getAuthorizationClient(context).authorize(request()), 60, TimeUnit.SECONDS)
        check(!result.hasResolution()) { "Google needs you to sign in again: Advanced settings → Cloud backup" }
        return checkNotNull(result.accessToken) { "Google gave no access" }
    }

    private fun call(token: String, builder: Request.Builder): String =
        CloudBackup.http.newCall(builder.header("Authorization", "Bearer $token").build()).execute().bodyOrThrow()

    /** The "Lede backups" folder's id: remembered, found, or made. */
    private fun folder(context: Context, token: String): String {
        CloudBackup.prefs(context).getString("gd_folder", null)?.let { return it }
        val q = "name = '$FOLDER' and mimeType = '$FOLDER_MIME' and trashed = false"
        val url = API.toHttpUrl().newBuilder().addQueryParameter("q", q).addQueryParameter("fields", "files(id)").build()
        val found = JSONObject(call(token, Request.Builder().url(url).get())).getJSONArray("files")
        val id =
            if (found.length() > 0) found.getJSONObject(0).getString("id")
            else {
                val meta = JSONObject().put("name", FOLDER).put("mimeType", FOLDER_MIME).toString()
                JSONObject(call(token, Request.Builder().url("$API?fields=id").post(meta.toRequestBody("application/json".toMediaType()))))
                    .getString("id")
            }
        CloudBackup.prefs(context).edit { putString("gd_folder", id) }
        return id
    }

    override fun upload(context: Context, name: String, bytes: ByteArray) {
        val token = token(context)
        val parent = folder(context, token)
        val meta = JSONObject().put("name", name).put("parents", org.json.JSONArray().put(parent)).toString()
        val body =
            MultipartBody.Builder()
                .setType("multipart/related".toMediaType())
                .addPart(meta.toRequestBody("application/json; charset=UTF-8".toMediaType()))
                .addPart(bytes.toRequestBody("application/zip".toMediaType()))
                .build()
        runCatching {
            call(token, Request.Builder().url("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id").post(body))
        }.onFailure {
            // The folder may have been deleted in Drive: look for it (or make it) again next time.
            CloudBackup.prefs(context).edit { remove("gd_folder") }
            throw it
        }
    }

    override fun list(context: Context): List<RemoteFile> {
        val token = token(context)
        val q = "'${folder(context, token)}' in parents and trashed = false"
        val url =
            API.toHttpUrl().newBuilder()
                .addQueryParameter("q", q)
                .addQueryParameter("fields", "files(id,name)")
                .addQueryParameter("pageSize", "200")
                .build()
        val files = JSONObject(call(token, Request.Builder().url(url).get())).getJSONArray("files")
        return (0 until files.length()).map { files.getJSONObject(it) }.map { RemoteFile(it.getString("id"), it.getString("name")) }
    }

    override fun delete(context: Context, file: RemoteFile) {
        call(token(context), Request.Builder().url("$API/${file.id}").delete())
    }

    override fun disconnect(context: Context) {
        // Lede forgets it; the grant itself is removed at myaccount.google.com → Security → Third-party apps.
        CloudBackup.prefs(context).edit {
            remove("gd_connected")
            remove("gd_account")
            remove("gd_folder")
        }
    }
}
