package me.ash.reader.brief.feeds

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import me.ash.reader.brief.backup.ledePrefs

/**
 * Lede (owner, 8 Dec, after Feed Canary in the RSS toolbox): remembers when a feed first failed to
 * load, and forgets it as soon as it works again. A feed that has failed for a week is "broken", and
 * the Feeds page says so, so dead feeds don't sit there unnoticed.
 */
object FeedHealth {
    private const val FILE = "lede_feed_health"
    private const val WEEK = 7L * 24 * 60 * 60 * 1000
    /** Bumped on each change, so the Feeds page redraws. */
    var version by mutableIntStateOf(0); private set

    private fun prefs(c: Context) = c.applicationContext.ledePrefs(FILE)

    fun failed(context: Context, feedId: String, name: String) {
        val p = prefs(context)
        if (!p.contains("since_$feedId")) { p.edit().putLong("since_$feedId", System.currentTimeMillis()).putString("name_$feedId", name).apply(); version++ }
    }

    fun worked(context: Context, feedId: String) {
        val p = prefs(context)
        if (p.contains("since_$feedId")) { p.edit().remove("since_$feedId").remove("name_$feedId").apply(); version++ }
    }

    /** The feeds (id to name) that have failed for at least a week. */
    fun broken(context: Context): List<Pair<String, String>> {
        val p = prefs(context)
        val now = System.currentTimeMillis()
        return p.all.keys.filter { it.startsWith("since_") }.mapNotNull { k ->
            val id = k.removePrefix("since_")
            val since = p.getLong(k, now)
            if (now - since >= WEEK) id to (p.getString("name_$id", null) ?: "A feed") else null
        }
    }

    fun forget(context: Context, feedId: String) = worked(context, feedId)

    /** Lede (12 Dec): every feed that failed at its last try (not only the ones failing for a week). */
    fun failing(context: Context): Set<String> =
        prefs(context).all.keys.filter { it.startsWith("since_") }.map { it.removePrefix("since_") }.toSet()

    /**
     * Lede (12 Dec, after Brief You): tries only the failing feeds again, not a full sync. A feed that
     * loads now leaves the note by itself ([worked]).
     */
    fun retry(context: Context) {
        val ids = failing(context)
        if (ids.isEmpty()) return
        runCatching {
            dagger.hilt.android.EntryPointAccessors
                .fromApplication(context.applicationContext, me.ash.reader.brief.player.BriefPlayer.Deps::class.java)
                .rssService().get().doSyncFeedsOneTime(ids)
        }
    }
}


/** Lede (owner, 8 Dec): a small note on the Feeds page when feeds have failed for a week; tap to see which. */
@androidx.compose.runtime.Composable
fun BrokenFeedsNote() {
    val context = androidx.compose.ui.platform.LocalContext.current
    @Suppress("UNUSED_VARIABLE") val v = FeedHealth.version
    val broken = androidx.compose.runtime.remember(v) { FeedHealth.broken(context) }
    if (broken.isEmpty()) return
    var open by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    val scheme = androidx.compose.material3.MaterialTheme.colorScheme
    androidx.compose.material3.Surface(
        shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
        color = scheme.tertiaryContainer,
        modifier = androidx.compose.ui.Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth(),
        onClick = { open = !open },
    ) {
        androidx.compose.foundation.layout.Column(androidx.compose.ui.Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            androidx.compose.material3.Text(
                if (broken.size == 1) "${broken[0].second} hasn't worked for a week" else "${broken.size} feeds haven't worked for a week",
                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium, color = scheme.onTertiaryContainer,
            )
            if (open) {
                broken.forEach { (id, name) ->
                    androidx.compose.foundation.layout.Row(androidx.compose.ui.Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        androidx.compose.material3.Text(name, style = androidx.compose.material3.MaterialTheme.typography.bodyMedium, color = scheme.onTertiaryContainer, modifier = androidx.compose.ui.Modifier.weight(1f))
                        androidx.compose.material3.TextButton(onClick = { FeedHealth.forget(context, id) }) { androidx.compose.material3.Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_dismiss)) }
                    }
                }
                // Lede (12 Dec, after Brief You): only these feeds are fetched again, not everything.
                androidx.compose.material3.FilledTonalButton(
                    shape = me.ash.reader.brief.ui.ledeButtonShape(),
                    onClick = {
                        FeedHealth.retry(context)
                        me.ash.reader.brief.motion.ledeToast(context, if (broken.size == 1) "Trying it again" else "Trying them again")
                    },
                    modifier = androidx.compose.ui.Modifier.padding(top = 8.dp),
                ) { androidx.compose.material3.Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_try_again)) }
                androidx.compose.material3.Text(
                    "The site may have moved its feed or stopped. Hold the feed on the Feeds page to edit or remove it.",
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall, color = scheme.onTertiaryContainer, modifier = androidx.compose.ui.Modifier.padding(top = 6.dp),
                )
            }
        }
    }
}
