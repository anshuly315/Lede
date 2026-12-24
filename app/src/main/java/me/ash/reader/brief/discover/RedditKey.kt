package me.ash.reader.brief.discover

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import me.ash.reader.brief.ui.openOrSay
import me.ash.reader.brief.backup.ledePrefs
import android.content.Intent
import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import java.util.UUID
import me.ash.reader.brief.feeds.add.FeedCatalogue
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.InWindowAlertDialog
import me.ash.reader.ui.page.settings.SettingItem

/**
 * Lede (owner, 19 Dec: "build all four boards", reddit-key-mockup): Reddit refuses apps that read it
 * without a key (seen on the phone: "blocked by network security", 403). With the owner's own Reddit
 * app ID ("installed app", no secret) Lede asks Reddit's official API for an app-only token and reads
 * public subreddits through oauth.reddit.com: no sign-in, no posting, nothing built into the app.
 *
 * The ID is kept in its own file ("lede_reddit_key"), left out of Lede's backup file and of Android's
 * backups (res/xml). Without a key Lede still tries Reddit directly; when Reddit refuses, [refused] is
 * set so the Reddit tab and Reddit feeds can say why, and it clears itself once Reddit answers again.
 */
object RedditKey {
    private const val FILE = "lede_reddit_key"
    const val UA = "android:app.lede:1.0 (by Lede RSS reader)"

    var appId by mutableStateOf(""); private set
    /** Reddit refused Lede's last request made without a key. */
    var refused by mutableStateOf(false); private set
    val configured get() = appId.isNotBlank()
    /** Reddit refuses and there is no key: the time to say so. */
    val needsKey get() = refused && !configured

    private var app: Context? = null
    private var token: String? = null
    private var tokenUntil = 0L

    private fun prefs() = app?.ledePrefs(FILE)

    fun init(context: Context) {
        if (app != null) return
        app = context.applicationContext
        val p = prefs() ?: return
        appId = p.getString("app_id", "").orEmpty()
        refused = p.getBoolean("refused", false)
    }

    fun set(context: Context, id: String) {
        init(context)
        appId = id.trim()
        synchronized(this) { token = null; tokenUntil = 0L }
        prefs()?.edit()?.putString("app_id", appId)?.apply()
    }

    private fun noteRefused() {
        if (!refused) { refused = true; prefs()?.edit()?.putBoolean("refused", true)?.apply() }
    }

    private fun noteWorked() {
        if (refused) { refused = false; prefs()?.edit()?.putBoolean("refused", false)?.apply() }
    }

    /** A stable, random ID for this phone, which Reddit asks for with app-only tokens (20 to 30 characters). */
    private fun deviceId(): String {
        val p = prefs()
        p?.getString("device_id", null)?.let { return it }
        val id = UUID.randomUUID().toString().replace("-", "").take(30)
        p?.edit()?.putString("device_id", id)?.apply()
        return id
    }

    private fun newToken(id: String): Pair<String, Long> {
        val conn = (URL("https://www.reddit.com/api/v1/access_token").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"; doOutput = true
            connectTimeout = 12_000; readTimeout = 15_000
            setRequestProperty("User-Agent", UA)
            setRequestProperty("Authorization", "Basic " + Base64.encodeToString("$id:".toByteArray(), Base64.NO_WRAP))
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
        }
        try {
            conn.outputStream.use { it.write("grant_type=https%3A%2F%2Foauth.reddit.com%2Fgrants%2Finstalled_client&device_id=${deviceId()}".toByteArray()) }
            val code = conn.responseCode
            if (code == 401 || code == 403) throw IOException("Reddit didn't accept this app ID")
            if (code !in 200..299) throw IOException("Reddit answered $code")
            val o = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            val t = o.optString("access_token").ifBlank { throw IOException(o.optString("error").ifBlank { "Reddit gave no token" }) }
            return t to System.currentTimeMillis() + (o.optLong("expires_in", 3600) - 60) * 1000
        } finally {
            conn.disconnect()
        }
    }

    @Synchronized
    private fun token(fresh: Boolean = false): String {
        if (!fresh) token?.takeIf { System.currentTimeMillis() < tokenUntil }?.let { return it }
        val (t, until) = newToken(appId)
        token = t; tokenUntil = until
        return t
    }

    private fun read(url: String, bearer: String?): Pair<Int, String?> {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12_000; readTimeout = 15_000
            setRequestProperty("User-Agent", UA)
            setRequestProperty("Accept", "application/json")
            bearer?.let { setRequestProperty("Authorization", "bearer $it") }
        }
        return try {
            val code = conn.responseCode
            code to (if (code in 200..299) conn.inputStream.bufferedReader().use { it.readText() } else null)
        } finally {
            conn.disconnect()
        }
    }

    /**
     * Reads Reddit's [path] (no leading slash, no ".json", e.g. "r/space/new") with [query]: through the
     * official API with the key, or directly without one. Throws with a plain reason when Reddit refuses.
     */
    fun get(path: String, query: String): String {
        if (configured) {
            val url = "https://oauth.reddit.com/$path?$query"
            var (code, body) = read(url, token())
            if (code == 401) { val again = read(url, token(fresh = true)); code = again.first; body = again.second }
            if (code == 401 || code == 403) throw IOException("Reddit refused the app key")
            if (body == null) throw IOException("Reddit answered $code")
            return body
        }
        val (code, body) = read("https://www.reddit.com/$path.json?$query", null)
        if (code == 401 || code == 403) { noteRefused(); throw IOException("Reddit needs an app key now") }
        if (body == null) throw IOException("Reddit answered $code")
        noteWorked()
        return body
    }

    /** One read of r/space with [id], for the Test button. A plain sentence either way. */
    suspend fun test(id: String): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        runCatching {
            val (t, _) = newToken(id.trim())
            val (code, body) = read("https://oauth.reddit.com/r/space/new?limit=50&raw_json=1", t)
            if (body == null) throw IOException("Reddit answered $code")
            val n = JSONObject(body).optJSONObject("data")?.optJSONArray("children")?.length() ?: 0
            true to "Reddit answered: r/space found, $n posts"
        }.getOrElse { false to (it.message ?: "Reddit didn't answer") }
    }
}

/**
 * Lede (owner, 19 Dec, board 2): the key box. One field (installed apps have no secret), Test makes one
 * read of r/space, Remove clears it.
 */
@Composable
fun RedditKeyDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    RedditKey.init(context)
    val scope = rememberCoroutineScope()
    var id by remember { mutableStateOf(RedditKey.appId) }
    var result by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var testing by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    InWindowAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_reddit_app_key)) },
        text = {
            Column {
                Text(
                    buildAnnotatedString {
                        append("Reddit no longer lets apps read it without a key. With your own key, Lede reads ")
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("public") }
                        append(" subreddits: no sign-in, no posting, nothing else.")
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    "1. On reddit.com/prefs/apps, choose \"create another app\".\n" +
                        "2. Pick \"installed app\". Redirect: http://localhost\n" +
                        "3. Copy the ID under the app's name and paste it here.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 8.dp),
                )
                TextButton(onClick = {
                    context.openOrSay { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.reddit.com/prefs/apps")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_open_reddit_com_prefs_apps)) }
                OutlinedTextField(
                    value = id, onValueChange = { id = it; result = null },
                    label = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_app_id)) }, singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                result?.let { (ok, line) ->
                    Text(
                        (if (ok) "✓ " else "") + line,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (ok) scheme.primary else scheme.error,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
                Text(
                    "Kept only on this phone, never in backups or exports. Reddit may ask new developers to request access first.",
                    style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        },
        confirmButton = {
            Row {
                if (RedditKey.configured) TextButton(onClick = { RedditKey.set(context, ""); onDismiss() }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_remove)) }
                TextButton(onClick = onDismiss) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_cancel)) }
                TextButton(onClick = { RedditKey.set(context, id); onDismiss() }, enabled = id.isNotBlank()) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_save)) }
            }
        },
        dismissButton = {
            TextButton(
                enabled = id.isNotBlank() && !testing,
                onClick = { testing = true; scope.launch { result = RedditKey.test(id); testing = false } },
            ) { Text(if (testing) "Testing…" else "Test") }
        },
    )
}

/** Lede (owner, 19 Dec, board 1): the row in Advanced settings → Keys. */
@Composable
fun RedditKeyRow() {
    val context = LocalContext.current
    RedditKey.init(context)
    var open by remember { mutableStateOf(false) }
    SettingItem(
        title = "Reddit app key",
        desc = if (RedditKey.configured) "Added: subreddits search and refresh through Reddit's API" else "Not added: Reddit search and subreddit feeds need one",
        icon = Icons.Outlined.Forum,
        onClick = { open = true },
    ) {}
    if (open) RedditKeyDialog { open = false }
}

/**
 * Lede (owner, 19 Dec, board 3): above the Reddit tab's results when Reddit refuses and there is no key.
 * It goes by itself once Reddit answers again or a key is added.
 */
@Composable
fun RedditNeedsKeyBanner(alone: Boolean = false) {
    // Lede (owner, 21 Dec, note 26): [alone] is the Reddit tab with nothing typed and no key: Reddit answers no app
    // without one since Nov 2026, so the tab shows only this, not a list of subreddits that can't be followed.
    if (!RedditKey.needsKey && !(alone && !RedditKey.configured)) return
    var open by remember { mutableStateOf(false) }
    var why by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(Corner.Small),
        color = scheme.tertiaryContainer,
        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_reddit_needs_an_app_key_now), style = MaterialTheme.typography.titleSmall, color = scheme.onTertiaryContainer)
            Text(
                if (alone) "Reddit stopped answering apps without one, so subreddits can't be listed, searched or followed. Type a name above to find Lemmy communities instead, or paste a subreddit link to keep it for when a key is added."
                else "Reddit stopped answering apps without one, so subreddits can't be searched or followed. Lemmy's communities below still work.",
                style = MaterialTheme.typography.bodySmall, color = scheme.onTertiaryContainer, modifier = Modifier.padding(top = 2.dp),
            )
            if (why) Text(
                "Reddit turned off its RSS in Nov 2026 and now refuses apps that read it without a key. A key is free from reddit.com/prefs/apps; Lede uses it only to read public subreddits. It lives in Advanced settings → Keys.",
                style = MaterialTheme.typography.bodySmall, color = scheme.onTertiaryContainer, modifier = Modifier.padding(top = 6.dp),
            )
            Row(Modifier.padding(top = 6.dp)) {
                Button( // Lede (owner, 19 Dec, phone check): the outlined one was faint on the note
                    onClick = { open = true }, shape = me.ash.reader.brief.ui.ledeButtonShape(),
                    colors = ButtonDefaults.buttonColors(containerColor = scheme.onTertiaryContainer, contentColor = scheme.tertiaryContainer),
                ) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_add_a_key)) }
                Spacer(Modifier.padding(start = 8.dp))
                TextButton(onClick = { why = !why }, colors = ButtonDefaults.textButtonColors(contentColor = scheme.onTertiaryContainer)) { Text(if (why) "Less" else "What's this?") }
            }
        }
    }
    if (open) RedditKeyDialog { open = false }
}

/**
 * Lede (owner, 19 Dec, board 4): at the top of a Reddit feed's sheet when it can't refresh for want of a
 * key: Add a key, or move the feed to a Lemmy community of the same name (through the usual address box,
 * so nothing changes until it is confirmed there).
 */
@Composable
fun RedditFeedKeyNotice(url: String?, name: String?, onUseAddress: (String) -> Unit) {
    if (url == null || !RedditFeed.handles(url) || !RedditKey.needsKey) return
    val sub = remember(url) { Regex("/r/([\\w]+)", RegexOption.IGNORE_CASE).find(url)?.groupValues?.get(1) }
    var lemmy by remember(url) { mutableStateOf<FeedCatalogue.Entry?>(null) }
    LaunchedEffect(sub) {
        if (sub != null) lemmy = runCatching { LemmyProvider.search(SearchSpec(sub)).firstOrNull() }.getOrNull()
    }
    var open by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(Corner.Small),
        color = scheme.tertiaryContainer,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text("${name ?: "This feed"} isn't refreshing", style = MaterialTheme.typography.titleSmall, color = scheme.onTertiaryContainer)
            Text(
                "Reddit refuses apps without a key since Nov 2026. Its older posts stay.",
                style = MaterialTheme.typography.bodySmall, color = scheme.onTertiaryContainer, modifier = Modifier.padding(top = 2.dp),
            )
            Row(Modifier.padding(top = 6.dp)) {
                Button( // Lede (owner, 19 Dec, phone check): the outlined one was faint on the note
                    onClick = { open = true }, shape = me.ash.reader.brief.ui.ledeButtonShape(),
                    colors = ButtonDefaults.buttonColors(containerColor = scheme.onTertiaryContainer, contentColor = scheme.tertiaryContainer),
                ) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_add_a_key)) }
                lemmy?.let { e ->
                    Spacer(Modifier.padding(start = 8.dp))
                    OutlinedButton(onClick = { onUseAddress(e.url) }, shape = me.ash.reader.brief.ui.ledeButtonShape(), colors = ButtonDefaults.outlinedButtonColors(contentColor = scheme.onTertiaryContainer), border = BorderStroke(1.dp, scheme.onTertiaryContainer)) {
                        Text("Try Lemmy's ${e.title}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
    if (open) RedditKeyDialog { open = false }
}
