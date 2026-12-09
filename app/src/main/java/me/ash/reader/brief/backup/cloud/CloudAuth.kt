package me.ash.reader.brief.backup.cloud

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.core.content.edit
import androidx.lifecycle.lifecycleScope
import java.security.MessageDigest
import java.security.SecureRandom
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.ash.reader.brief.backup.AutoBackup
import me.ash.reader.ui.ext.showToast
import me.ash.reader.ui.ext.showToastLong
import okhttp3.FormBody
import okhttp3.Request
import org.json.JSONObject

/**
 * The browser sign-in that Dropbox and OneDrive use (OAuth with PKCE: no secret in the app). Lede
 * opens the service's sign-in page in the browser; the service sends the browser back to
 * `lede.cloud://<service>?code=…`, which [CloudAuthActivity] catches and trades for tokens.
 */
internal object CloudAuth {
    const val SCHEME = "lede.cloud"

    fun redirectUri(host: String) = "$SCHEME://$host"

    private fun random(bytes: Int): String {
        val b = ByteArray(bytes).also { SecureRandom().nextBytes(it) }
        return Base64.encodeToString(b, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    private fun challenge(verifier: String): String =
        Base64.encodeToString(
            MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII)),
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING,
        )

    /**
     * Opens [authorizeUrl] in the browser with the PKCE challenge and a state added; the verifier
     * and state are kept for [CloudAuthActivity] (in prefs, so they survive Lede being closed).
     */
    fun start(context: Context, host: String, authorizeUrl: String, params: Map<String, String>) {
        val verifier = random(48)
        val state = random(16)
        CloudBackup.prefs(context).edit {
            putString("${host}_pkce", verifier)
            putString("${host}_state", state)
        }
        val uri =
            Uri.parse(authorizeUrl).buildUpon().apply {
                params.forEach { (k, v) -> appendQueryParameter(k, v) }
                appendQueryParameter("response_type", "code")
                appendQueryParameter("redirect_uri", redirectUri(host))
                appendQueryParameter("code_challenge", challenge(verifier))
                appendQueryParameter("code_challenge_method", "S256")
                appendQueryParameter("state", state)
            }.build()
        context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun verifier(context: Context, host: String): String? = CloudBackup.prefs(context).getString("${host}_pkce", null)

    fun stateMatches(context: Context, host: String, state: String?): Boolean =
        state != null && state == CloudBackup.prefs(context).getString("${host}_state", null)

    fun clear(context: Context, host: String) =
        CloudBackup.prefs(context).edit {
            remove("${host}_pkce")
            remove("${host}_state")
        }

    /** POSTs a token request; returns the JSON answer or throws. */
    fun tokenRequest(url: String, form: Map<String, String>): JSONObject {
        val body = FormBody.Builder().apply { form.forEach { (k, v) -> add(k, v) } }.build()
        val text = CloudBackup.http.newCall(Request.Builder().url(url).post(body).build()).execute().bodyOrThrow()
        return JSONObject(text)
    }
}

/** A service that signs in through [CloudAuth]: it trades the code for tokens. */
internal interface BrowserSignIn {
    val host: String

    /** Blocking: trades [code] for tokens and remembers who signed in. */
    fun finishSignIn(context: Context, code: String, verifier: String)
}

/**
 * Catches the browser coming back from a Dropbox or OneDrive sign-in, finishes it, and closes,
 * which leaves Lede where it was (Advanced settings).
 */
class CloudAuthActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handle(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    private fun handle(intent: Intent?) {
        val data = intent?.data
        val target = CloudBackup.targets.filterIsInstance<BrowserSignIn>().firstOrNull { it.host == data?.host }
        if (data == null || target == null) {
            finish()
            return
        }
        val app = applicationContext
        val code = data.getQueryParameter("code")
        val verifier = CloudAuth.verifier(app, target.host)
        val title = (target as CloudTarget).title
        if (code == null || verifier == null || !CloudAuth.stateMatches(app, target.host, data.getQueryParameter("state"))) {
            // Cancelled on the sign-in page, or an old link.
            val why = data.getQueryParameter("error_description") ?: data.getQueryParameter("error")
            app.showToastLong("$title: not connected" + (why?.let { ". $it" } ?: ""))
            CloudAuth.clear(app, target.host)
            finish()
            return
        }
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { target.finishSignIn(app, code, verifier) } }
            CloudAuth.clear(app, target.host)
            if (result.isSuccess) {
                CloudSignIn.connected(app, target as CloudTarget)
            } else {
                app.showToastLong("$title: sign-in failed. ${result.exceptionOrNull()?.message.orEmpty()}")
            }
            finish()
        }
    }
}

/** What happens once any service is connected. */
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

    /** After [CloudTarget.disconnect] (which may use the network, so it runs off the main thread). */
    fun disconnected(context: Context, target: CloudTarget) {
        CloudBackup.forgetHistory(context, target)
        CloudBackup.changed()
        AutoBackup.schedule(context)
    }
}
