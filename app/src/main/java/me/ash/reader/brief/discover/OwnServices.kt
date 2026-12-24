package me.ash.reader.brief.discover

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import me.ash.reader.brief.backup.ledePrefs
import androidx.compose.ui.platform.LocalContext
import java.text.DateFormat
import java.util.Date
import me.ash.reader.brief.net.LedeHttp
import me.ash.reader.brief.ui.InWindowAlertDialog
import me.ash.reader.ui.page.settings.SettingItem

/**
 * Lede (owner, 19 Dec, plan step 2, services-select-mockup): addresses of services the owner runs himself
 * (or trusts): RSSHub, RSS-Bridge and SearXNG. Public instances block apps (rsshub.app answered 403 and a
 * public SearXNG sent a block page on 19 Dec), so Lede never picks one itself: blank means everything
 * works as before. Kept in "lede_own_services", left out of backups (res/xml) like the Reddit key.
 *
 * Uses: SearXNG finds Telegram channels, news sites in languages Google News lacks (Places), and sites for
 * Describe's "Search further"; RSS-Bridge replaces the public one in Web page; an RSSHub route pasted in
 * the Add box ("/telegram/channel/durov") becomes a feed from the owner's RSSHub.
 */
object OwnServices {
    enum class Kind(val key: String, val label: String, val adds: String, val icon: ImageVector) {
        RssHub("rsshub", "RSSHub address", "Paste an RSSHub route (like /telegram/channel/durov) in the Add box to follow it", Icons.Outlined.Dns),
        RssBridge("rssbridge", "RSS-Bridge address", "Used by Web page in place of the public RSS-Bridge", Icons.Outlined.SwapHoriz),
        SearXng("searxng", "SearXNG address", "Lets Lede search the web for Telegram channels and news sites", Icons.Outlined.Search),
    }

    private const val FILE = "lede_own_services"
    private const val UA = LedeHttp.PAGE
    private var app: Context? = null
    private val addresses = mutableStateMapOf<Kind, String>()
    private val worked = mutableStateMapOf<Kind, Long>()

    fun init(context: Context) {
        if (app != null) return
        app = context.applicationContext
        val p = app!!.ledePrefs(FILE)
        Kind.entries.forEach { k ->
            p.getString(k.key, null)?.takeIf { it.isNotBlank() }?.let { addresses[k] = it }
            p.getLong(k.key + "_ok", 0L).takeIf { it > 0 }?.let { worked[k] = it }
        }
    }

    /** The address for [k] without a trailing slash, or null when not set. */
    fun get(k: Kind): String? = addresses[k]?.trimEnd('/')
    fun lastWorked(k: Kind): Long? = worked[k]

    fun set(context: Context, k: Kind, address: String?) {
        init(context)
        val a = address?.trim()?.trimEnd('/')?.let { if (it.isNotEmpty() && !it.startsWith("http")) "https://$it" else it }
        val e = context.applicationContext.ledePrefs(FILE).edit()
        if (a.isNullOrBlank()) { addresses.remove(k); worked.remove(k); e.remove(k.key).remove(k.key + "_ok") }
        else { if (addresses[k] != a) worked.remove(k); addresses[k] = a; e.putString(k.key, a) }
        e.apply()
    }

    private fun noteWorked(k: Kind) {
        val now = System.currentTimeMillis()
        worked[k] = now
        app?.ledePrefs(FILE)?.edit()?.putLong(k.key + "_ok", now)?.apply()
    }

    private fun read(url: String, accept: String = "*/*"): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12_000; readTimeout = 20_000
            setRequestProperty("User-Agent", UA)
            setRequestProperty("Accept", accept)
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) throw IOException("it answered $code")
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    // ---- RSSHub ----
    /** An RSSHub route ("/telegram/channel/durov") on the owner's RSSHub, or null when none is set. */
    fun rsshubFeed(route: String): String? = get(Kind.RssHub)?.let { it + "/" + route.trim().trimStart('/') }

    /** Whether [text] looks like an RSSHub route: starts with "/" and has at least two parts. */
    fun looksLikeRoute(text: String) = text.startsWith("/") && !text.startsWith("//") && text.trim('/').contains('/') && ' ' !in text

    // ---- RSS-Bridge ----
    const val PUBLIC_BRIDGE = "https://rss-bridge.org/bridge01/"
    fun bridgeDetect(page: String): String {
        val base = get(Kind.RssBridge)?.let { "$it/" } ?: PUBLIC_BRIDGE
        val u = page.trim().let { if (it.startsWith("http")) it else "https://$it" }
        return base + "?action=detect&format=Atom&url=" + URLEncoder.encode(u, "UTF-8")
    }

    // ---- SearXNG ----
    data class WebResult(val title: String, val url: String, val text: String)

    /**
     * A search on the owner's SearXNG (JSON must be on in its settings). [language] is a code like "gu" or
     * null for all. Throws with a plain reason when it isn't set or doesn't answer.
     */
    suspend fun search(query: String, language: String? = null, categories: String? = null): List<WebResult> = withContext(Dispatchers.IO) {
        val base = get(Kind.SearXng) ?: throw IOException("No SearXNG address set")
        val url = "$base/search?format=json&q=" + URLEncoder.encode(query, "UTF-8") +
            (language?.let { "&language=$it" } ?: "") + (categories?.let { "&categories=$it" } ?: "")
        val body = runCatching { read(url, "application/json") }.getOrElse { throw IOException("Your SearXNG didn't answer: ${it.message}") }
        val o = runCatching { JSONObject(body) }.getOrElse { throw IOException("Your SearXNG didn't send JSON (turn on search › formats › json)") }
        val arr = o.optJSONArray("results") ?: JSONArray()
        noteWorked(Kind.SearXng)
        List(arr.length()) { i -> arr.getJSONObject(i) }.mapNotNull { r ->
            val u = r.optString("url").takeIf { it.startsWith("http") } ?: return@mapNotNull null
            WebResult(r.optString("title"), u, r.optString("content"))
        }
    }

    val searchReady get() = get(Kind.SearXng) != null

    /** One real read with [address], for the Test button: a plain sentence either way. */
    suspend fun test(k: Kind, address: String): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val base = address.trim().trimEnd('/').let { if (it.startsWith("http")) it else "https://$it" }
        runCatching {
            when (k) {
                Kind.RssHub -> {
                    val body = read("$base/telegram/channel/durov")
                    val n = Regex("<item>").findAll(body).count()
                    if (n == 0 && "<rss" !in body) throw IOException("it didn't send a feed")
                    "Answered: /telegram/channel/durov, $n posts. Works."
                }
                Kind.RssBridge -> {
                    val o = JSONObject(read("$base/?action=list", "application/json"))
                    "Answered: ${o.optInt("total", o.optJSONObject("bridges")?.length() ?: 0)} bridges. Works."
                }
                Kind.SearXng -> {
                    val o = runCatching { JSONObject(read("$base/search?format=json&q=news", "application/json")) }
                        .getOrElse { throw IOException("no JSON answer (turn on search › formats › json in its settings.yml)") }
                    "Answered: ${o.optJSONArray("results")?.length() ?: 0} results for \"news\". Works."
                }
            }.also { worked[k] = System.currentTimeMillis() }.let { true to it }
        }.getOrElse { false to ("Didn't work: " + (it.message ?: "no answer")) }
    }
}

/** Lede (owner, 19 Dec, board 2): one address box for each service: address, Test, Save, Remove. */
@Composable
fun OwnServiceDialog(k: OwnServices.Kind, onDismiss: () -> Unit) {
    val context = LocalContext.current
    OwnServices.init(context)
    val scope = rememberCoroutineScope()
    var address by remember { mutableStateOf(OwnServices.get(k).orEmpty()) }
    var result by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var testing by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    val home = me.ash.reader.brief.accounts.rememberHomeNetwork() // Lede (audit, 25 Dec): a service at home needs Android's yes first
    InWindowAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(k.label) },
        text = {
            Column {
                Text(
                    when (k) {
                        OwnServices.Kind.RssHub -> "Your own RSSHub (or one you trust). Lede never uses a public one by itself."
                        OwnServices.Kind.RssBridge -> "Your own RSS-Bridge. Without one, Web page uses the public rss-bridge.org."
                        OwnServices.Kind.SearXng -> "Your own SearXNG (or one you trust). It must allow JSON answers: in its settings.yml, search › formats includes json."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedTextField(
                    value = address, onValueChange = { address = it; result = null },
                    label = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_address)) }, placeholder = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_https)) }, singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                )
                result?.let { (ok, line) ->
                    Text((if (ok) "✓ " else "") + line, style = MaterialTheme.typography.bodySmall, color = if (ok) scheme.primary else scheme.error, modifier = Modifier.padding(top = 6.dp))
                }
                Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_kept_only_on_this_phone_never), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
            }
        },
        confirmButton = {
            Row {
                if (OwnServices.get(k) != null) TextButton(onClick = { OwnServices.set(context, k, null); onDismiss() }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_remove)) }
                TextButton(onClick = onDismiss) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_cancel)) }
                TextButton(onClick = { val save = { OwnServices.set(context, k, address); onDismiss() }; home.before(address, refused = save, go = save) }, enabled = address.isNotBlank()) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_save)) }
            }
        },
        dismissButton = {
            TextButton(enabled = address.isNotBlank() && !testing, onClick = {
                home.before(address, refused = { result = false to context.getString(me.ash.reader.R.string.lede_t_home_network_blocked) }) {
                    testing = true
                    scope.launch { result = OwnServices.test(k, address); testing = false }
                }
            }) {
                Text(if (testing) "Testing…" else "Test")
            }
        },
    )
}

/** Lede (owner, 19 Dec, board 1): a row in Advanced settings › Keys & services. */
@Composable
fun OwnServiceRow(k: OwnServices.Kind) {
    val context = LocalContext.current
    OwnServices.init(context)
    var open by remember { mutableStateOf(false) }
    val address = OwnServices.get(k)
    val ok = OwnServices.lastWorked(k)
    SettingItem(
        title = k.label,
        desc = when {
            address == null -> "Not set · " + k.adds
            ok != null -> address.removePrefix("https://").removePrefix("http://") + " · worked " + DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(ok))
            else -> address.removePrefix("https://").removePrefix("http://") + " · not tested yet"
        },
        icon = k.icon,
        onClick = { open = true },
    ) {}
    if (open) OwnServiceDialog(k) { open = false }
}
