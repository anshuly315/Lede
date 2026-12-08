package me.ash.reader.brief.tour

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import me.ash.reader.brief.feeds.add.FeedCatalogue

/**
 * Lede (from Artifact): "Personalize your feed", a page of the first-run tour (and the tour from
 * Settings). Pick topics from Lede's own catalogue: a few of each topic's feeds are ticked to follow,
 * and Discover leans toward the topics. Skippable; nothing happens until Next.
 */
object TopicPicker {
    /** The topics offered (local news and other languages are better picked on the Add feeds page). */
    val topics = FeedCatalogue.Category.entries.filter { it.core && it != FeedCatalogue.Category.Local && it != FeedCatalogue.Category.Languages } // Lede (Batch C): the original twelve

    /** Words Discover searches for, per topic. */
    private val discoverWords = mapOf(
        FeedCatalogue.Category.World to "World news",
        FeedCatalogue.Category.Money to "Economy",
        FeedCatalogue.Category.Tech to "Technology",
        FeedCatalogue.Category.Science to "Science",
        FeedCatalogue.Category.Health to "Health",
        FeedCatalogue.Category.Medicine to "Medicine",
        FeedCatalogue.Category.Focus to "Mental health",
        FeedCatalogue.Category.Planet to "Climate",
        FeedCatalogue.Category.LongReads to "Long reads",
        FeedCatalogue.Category.Arts to "Books",
        FeedCatalogue.Category.Uplifting to "Good news",
        FeedCatalogue.Category.Sport to "Sport",
    )

    /** The first few English feeds of a topic, suggested to follow. */
    fun suggestions(context: Context, topic: FeedCatalogue.Category): List<FeedCatalogue.Entry> =
        FeedCatalogue.inCategory(context, topic).filter { it.language == "en" }.take(3)

    /**
     * Follows [entries] and adds the topics to Discover. The account may still be getting ready on
     * a first run, so a follow that finds no group yet tries again a few times.
     */
    fun apply(context: Context, chosen: Set<FeedCatalogue.Category>, entries: List<FeedCatalogue.Entry>, follow: (String, (String?) -> Unit) -> Unit) {
        val app = context.applicationContext
        if (chosen.isNotEmpty()) {
            val now = me.ash.reader.brief.foryou.ForYouStore.topics(app)
            val add = chosen.mapNotNull { discoverWords[it] }.filter { it !in now }
            me.ash.reader.brief.foryou.ForYouStore.setTopics(app, (now + add).distinct())
            // Lede (owner, 8 Dec): the topics picked here lead More topics in Add feeds (the rest follow in the usual order).
            me.ash.reader.brief.feeds.add.AddFeedsPrefs.init(app)
            val tiles = (chosen.toList() + me.ash.reader.brief.feeds.add.AddFeedsPrefs.tiles.orEmpty()).distinct()
            me.ash.reader.brief.feeds.add.AddFeedsPrefs.setTiles(app, tiles)
        }
        val scope = kotlinx.coroutines.MainScope()
        entries.forEach { e ->
            scope.launch {
                repeat(5) { attempt ->
                    var problem: String? = "pending"
                    val done = kotlinx.coroutines.CompletableDeferred<Unit>()
                    follow(e.url) { p -> problem = p; done.complete(Unit) }
                    done.await()
                    if (problem == null || problem?.contains("group", ignoreCase = true) != true) return@launch
                    delay(3_000L * (attempt + 1))
                }
            }
        }
    }
}

/** Lede: the tour page's content: topic chips, then the feeds ticked for the chosen topics. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TopicPickerContent(
    chosen: Set<FeedCatalogue.Category>,
    unticked: Set<String>,
    onToggleTopic: (FeedCatalogue.Category) -> Unit,
    onToggleFeed: (String) -> Unit,
) {
    val context = LocalContext.current
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        TopicPicker.topics.forEach { t ->
            FilterChip(selected = t in chosen, onClick = { onToggleTopic(t) }, label = { Text(stringResource(t.title)) })
        }
    }
    val feeds = chosen.flatMap { TopicPicker.suggestions(context, it) }.distinctBy { it.url }
    if (feeds.isNotEmpty()) {
        Spacer(Modifier.height(12.dp))
        Text("Feeds to follow", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Column {
            feeds.forEach { f ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = f.url !in unticked, onCheckedChange = { onToggleFeed(f.url) })
                    Column(Modifier.weight(1f).padding(vertical = 4.dp)) {
                        Text(f.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (f.desc.isNotBlank()) Text(f.desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}
