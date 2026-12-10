package me.ash.reader.ui.widget

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.time.LocalDate
import java.util.Date
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.ash.reader.R
import me.ash.reader.brief.data.BriefArticleDao
import me.ash.reader.brief.intel.FeaturedPicks
import me.ash.reader.brief.intel.StoryClusters
import me.ash.reader.brief.media.ArticleExtras
import me.ash.reader.brief.player.BriefPlayer
import me.ash.reader.brief.stats.ReadingStats
import me.ash.reader.domain.model.article.ArticleWithFeed
import me.ash.reader.domain.repository.ArticleDao
import me.ash.reader.domain.service.AccountService
import me.ash.reader.domain.service.RssService
import me.ash.reader.infrastructure.android.MainActivity
import me.ash.reader.ui.ext.collectAsStateValue
import me.ash.reader.ui.page.common.ExtraName
import timber.log.Timber

/*
 * Lede (10 Dec 2026, owner's picks from the widget mock-ups): five widgets of Lede's own, all
 * resizable, all drawn in the look from Settings → Widgets (day/night, colours, background, font).
 *   Briefing      the day's biggest stories across your feeds, with how many outlets carry each
 *   Worth reading the AI's picks after the last refresh (AI actions → Automatic)
 *   Read later    your starred, still-unread articles
 *   Listen        the last podcast or video, with play / pause
 *   Reading week  your streak and the last seven days
 * Each loads its data when the widget is drawn (WidgetUpdateWorker redraws them after syncs).
 */

// ---------- Data ----------

@EntryPoint
@InstallIn(SingletonComponent::class)
interface LedeWidgetEntryPoint {
    fun briefDao(): BriefArticleDao
    fun articleDao(): ArticleDao
    fun accountService(): AccountService
    fun featuredPicks(): FeaturedPicks
    fun rssService(): RssService
}

data class WidgetStory(val id: String, val title: String, val feedName: String, val sources: Int, val date: Long)

data class WidgetPick(val id: String, val title: String, val feedName: String, val why: String, val minutes: Int)

data class ReadLaterData(val count: Int, val items: List<WidgetPick>)

data class WeekData(val streak: Int, val weekArticles: Int, val weekMinutes: Long, val days: List<Int>)

data class ListenData(val title: String, val feedName: String, val playing: Boolean, val hasItem: Boolean)

object LedeWidgetData {
    private fun deps(context: Context) =
        EntryPointAccessors.fromApplication(context.applicationContext, LedeWidgetEntryPoint::class.java)

    fun accountId(context: Context): Int = deps(context).accountService().getCurrentAccountId()

    suspend fun markRead(context: Context, articleId: String) =
        deps(context).rssService().get().batchMarkAsRead(setOf(articleId), isUnread = false)

    private fun minutes(a: ArticleWithFeed): Int {
        val words = (a.article.fullContent ?: a.article.rawDescription).split(Regex("\\s+")).size
        return (words / 220).coerceAtLeast(1)
    }

    /** The day's stories, the ones most outlets carry first (Lede's Briefing, no AI needed). */
    suspend fun briefing(context: Context, limit: Int = 6): List<WidgetStory> = withContext(Dispatchers.IO) {
        runCatching {
            val d = deps(context)
            val recent = d.briefDao().queryRecentForFilters(d.accountService().getCurrentAccountId(), Date(System.currentTimeMillis() - 86_400_000L), 600)
            StoryClusters.group(recent)
                .sortedWith(compareByDescending<me.ash.reader.brief.intel.Story> { it.sources }.thenByDescending { it.lead.article.date.time })
                .take(limit)
                .map { s -> WidgetStory(s.lead.article.id, s.lead.article.title, s.lead.feed.name, s.sources, s.lead.article.date.time) }
        }.onFailure { Timber.w(it, "widget: briefing") }.getOrDefault(emptyList())
    }

    /** The AI's picks after the last refresh (empty when "AI picks after each refresh" is off or found none). */
    suspend fun worthReading(context: Context): List<WidgetPick> = withContext(Dispatchers.IO) {
        runCatching {
            val d = deps(context)
            val (_, items) = d.featuredPicks().latest() ?: return@runCatching emptyList()
            items.mapNotNull { (id, why) ->
                d.articleDao().queryById(id)?.let { WidgetPick(id, it.article.title, it.feed.name, why, minutes(it)) }
            }
        }.onFailure { Timber.w(it, "widget: worth reading") }.getOrDefault(emptyList())
    }

    /** Starred articles not read yet, newest first. */
    suspend fun readLater(context: Context): ReadLaterData = withContext(Dispatchers.IO) {
        runCatching {
            val d = deps(context)
            val unread = d.briefDao().queryStarredPage(d.accountService().getCurrentAccountId(), 200, 0).filter { it.article.isUnread }
            ReadLaterData(unread.size, unread.take(8).map { WidgetPick(it.article.id, it.article.title, it.feed.name, "", minutes(it)) })
        }.onFailure { Timber.w(it, "widget: read later") }.getOrDefault(ReadLaterData(0, emptyList()))
    }

    fun week(context: Context): WeekData {
        val data = runCatching { ReadingStats.load(context) }.getOrNull() ?: return WeekData(0, 0, 0, List(7) { 0 })
        val today = LocalDate.now()
        val days = (6 downTo 0).map { data.days[today.minusDays(it.toLong()).toString()]?.articles ?: 0 }
        var streak = 0
        var day = if ((data.days[today.toString()]?.articles ?: 0) > 0) today else today.minusDays(1)
        while ((data.days[day.toString()]?.articles ?: 0) > 0) { streak++; day = day.minusDays(1) }
        val seconds = (0..6).sumOf { data.days[today.minusDays(it.toLong()).toString()]?.seconds ?: 0L }
        return WeekData(streak, days.sum(), seconds / 60, days)
    }

    fun listen(context: Context): ListenData {
        val state = BriefPlayer.state.value
        state.now?.let { return ListenData(it.title, it.feedName, state.isPlaying, true) }
        val last = BriefPlayer.lastItem(context)?.first ?: return ListenData("", "", false, false)
        return ListenData(last.mediaMetadata.title?.toString().orEmpty(), last.mediaMetadata.artist?.toString().orEmpty(), false, true)
    }
}

/** Opens an article in Lede. */
private fun openArticle(context: Context, id: String): Action =
    actionStartActivity<MainActivity>(
        actionParametersOf(
            ActionParameters.Key<String>(ExtraName.ARTICLE_ID) to id,
            ActionParameters.Key<Int>(ExtraName.ACCOUNT_ID) to LedeWidgetData.accountId(context),
        )
    )

private fun openApp(): Action = actionStartActivity<MainActivity>()

// ---------- Shared parts ----------

/** A widget's top line: Lede's mark (or an icon), a name in the accent colour, and an optional count. */
@Composable
private fun WidgetTitle(title: String, icon: Int = R.drawable.ic_launcher_pure, tinted: Boolean = false, trailing: String? = null) {
    Row(GlanceModifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Image(
            provider = ImageProvider(icon),
            contentDescription = null,
            colorFilter = if (tinted) androidx.glance.ColorFilter.tint(GlanceTheme.colors.tertiary) else null,
            modifier = GlanceModifier.size(18.dp).cornerRadius(5.dp),
        )
        Text(
            title,
            style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = GlanceTheme.colors.tertiary),
            maxLines = 1,
            modifier = GlanceModifier.defaultWeight().padding(start = 8.dp),
        )
        if (trailing != null) Text(trailing, style = TextStyle(fontSize = 11.sp, color = GlanceTheme.colors.onSurfaceVariant), maxLines = 1)
    }
}

@Composable
private fun Headline(text: String, size: Int = 14, lines: Int = 2) {
    val look = LocalWidgetLook.current
    Text(
        text,
        style = TextStyle(fontSize = size.sp, fontWeight = FontWeight.Bold, color = GlanceTheme.colors.onSurface, fontFamily = look?.headlineFont),
        maxLines = lines,
    )
}

@Composable
private fun Meta(text: String, lines: Int = 1) {
    Text(text, style = TextStyle(fontSize = 11.sp, color = GlanceTheme.colors.onSurfaceVariant), maxLines = lines)
}

@Composable
private fun Chip(text: String) {
    Text(
        text,
        style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GlanceTheme.colors.onSecondaryContainer),
        maxLines = 1,
        modifier = GlanceModifier.background(GlanceTheme.colors.secondaryContainer).cornerRadius(10.dp).padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

@Composable
private fun EmptyNote(text: String) {
    Text(text, style = TextStyle(fontSize = 13.sp, color = GlanceTheme.colors.onSurfaceVariant), maxLines = 4)
}

/** How many rows of [rowHeight] fit under a title line, at least one. */
@Composable
private fun rowsThatFit(rowHeight: Dp, top: Dp = 44.dp): Int =
    ((LocalSize.current.height - top) / rowHeight).toInt().coerceAtLeast(1)

private fun age(time: Long): String {
    val m = ((System.currentTimeMillis() - time) / 60_000).coerceAtLeast(0)
    return when {
        m < 60 -> "${m} min"
        m < 24 * 60 -> "${m / 60} h"
        else -> "${m / (24 * 60)} d"
    }
}

/** The usual frame: the background from Settings → Widgets, 14 dp in, the whole widget opening [onClick]. */
@Composable
private fun Frame(onClick: Action, content: @Composable androidx.glance.layout.ColumnScope.() -> Unit) {
    WidgetContainer {
        Column(GlanceModifier.fillMaxSize().padding(14.dp).clickable(onClick)) { content(this) }
    }
}

/** Loads the look, then draws [content] in it (the look updates live when changed in Settings). */
private suspend fun GlanceAppWidget.ledeContent(context: Context, content: @Composable () -> Unit) {
    val styleFlow = LedeWidgetStyle.flow(context)
    val initial = LedeWidgetStyle.get(context)
    provideContent {
        val style = styleFlow.collectAsStateValue(initial)
        LedeWidgetTheme(context, style) { content() }
    }
}

// ---------- Briefing ----------

class BriefingWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = BriefingWidget()
}

class BriefingWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val stories = LedeWidgetData.briefing(context)
        ledeContent(context) { BriefingContent(context, stories) }
    }
}

@Composable
private fun BriefingContent(context: Context, stories: List<WidgetStory>) {
    Frame(openApp()) {
        WidgetTitle("Briefing", trailing = if (stories.isNotEmpty()) "today" else null)
        if (stories.isEmpty()) {
            EmptyNote("No stories yet today. They appear after the next refresh.")
        } else {
            val wide = LocalSize.current.width >= 250.dp
            stories.take(rowsThatFit(58.dp)).forEach { s ->
                Column(GlanceModifier.fillMaxWidth().padding(bottom = 8.dp).clickable(openArticle(context, s.id))) {
                    Headline(s.title, lines = 2)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Meta(s.feedName + " · " + age(s.date))
                        if (s.sources >= 2 && wide) {
                            Spacer(GlanceModifier.width(6.dp))
                            Chip("${s.sources} sources")
                        }
                    }
                }
            }
        }
    }
}

// ---------- Worth reading ----------

class WorthReadingWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WorthReadingWidget()
}

class WorthReadingWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val picks = LedeWidgetData.worthReading(context)
        ledeContent(context) { WorthReadingContent(context, picks) }
    }
}

@Composable
private fun WorthReadingContent(context: Context, picks: List<WidgetPick>) {
    Frame(openApp()) {
        WidgetTitle("Worth reading today", icon = R.drawable.ic_widget_auto_awesome, tinted = true)
        if (picks.isEmpty()) {
            EmptyNote("No picks yet. Turn on AI picks after each refresh in Settings → AI → AI actions.")
        } else {
            val first = picks.first()
            Column(GlanceModifier.fillMaxWidth().clickable(openArticle(context, first.id))) {
                Headline(first.title, size = 17, lines = 3)
                Meta(first.feedName + " · " + first.minutes + " min read")
                if (first.why.isNotBlank() && LocalSize.current.height >= 150.dp) {
                    Spacer(GlanceModifier.height(4.dp))
                    Meta(first.why, lines = 2)
                }
            }
            val more = (rowsThatFit(52.dp, top = 150.dp) - 0).coerceAtMost(picks.size - 1)
            if (LocalSize.current.height >= 220.dp) {
                picks.drop(1).take(more).forEach { p ->
                    Column(GlanceModifier.fillMaxWidth().padding(top = 10.dp).clickable(openArticle(context, p.id))) {
                        Headline(p.title, lines = 2)
                        Meta(p.feedName + " · " + p.minutes + " min")
                    }
                }
            }
        }
    }
}

// ---------- Read later ----------

class ReadLaterWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ReadLaterWidget()
}

class ReadLaterWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = LedeWidgetData.readLater(context)
        ledeContent(context) { ReadLaterContent(context, data) }
    }
}

@Composable
private fun ReadLaterContent(context: Context, data: ReadLaterData) {
    Frame(openApp()) {
        WidgetTitle("Read later · ${data.count}", icon = R.drawable.ic_widget_bookmark, tinted = true)
        if (data.items.isEmpty()) {
            EmptyNote("Nothing saved. Star an article, or share a page to Lede's Read later.")
        } else {
            val rows = rowsThatFit(52.dp)
            data.items.take(rows).forEachIndexed { i, p ->
                Column(GlanceModifier.fillMaxWidth().padding(bottom = 8.dp).clickable(openArticle(context, p.id))) {
                    Headline(p.title, lines = if (rows == 1) 3 else 2)
                    Meta((if (i == 0) "Next of ${data.count} · " else "") + p.feedName + " · " + p.minutes + " min")
                }
            }
        }
    }
}

// ---------- Listen ----------

class ListenWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ListenWidget()
}

class ListenWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = LedeWidgetData.listen(context)
        ledeContent(context) { ListenContent(data) }
    }
}

/** Lede: the Listen widget's button: plays the last episode or video from where it stopped, or pauses it. */
class ListenPlayAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        withContext(Dispatchers.Main) {
            runCatching {
                val state = BriefPlayer.state.value
                if (state.now != null) {
                    BriefPlayer.toggle(context.applicationContext)
                } else {
                    val (item, _) = BriefPlayer.lastItem(context) ?: return@runCatching
                    val extras = item.mediaMetadata.extras
                    BriefPlayer.play(
                        context.applicationContext,
                        BriefPlayer.Now(
                            articleId = item.mediaId,
                            url = extras?.getString("brief_url") ?: item.localConfiguration?.uri?.toString() ?: return@runCatching,
                            kind = if (extras?.getBoolean(BriefPlayer.EXTRA_VIDEO) == true) ArticleExtras.VIDEO else ArticleExtras.AUDIO,
                            title = item.mediaMetadata.title?.toString().orEmpty(),
                            feedName = item.mediaMetadata.artist?.toString().orEmpty(),
                            artwork = extras?.getString("brief_art"),
                        ),
                    )
                }
            }.onFailure { Timber.w(it, "widget: listen") }
        }
        // The player's state changes a moment later; draw again then.
        kotlinx.coroutines.delay(1_200)
        ListenWidget().update(context, glanceId)
    }
}

@Composable
private fun ListenContent(data: ListenData) {
    Frame(openApp()) {
        WidgetTitle("Listen", icon = R.drawable.ic_widget_headphones, tinted = true)
        if (!data.hasItem) {
            EmptyNote("Nothing played yet. Podcasts and videos from your feeds play here.")
        } else {
            Headline(data.title, lines = if (LocalSize.current.height >= 160.dp) 3 else 2)
            Meta(data.feedName)
            Spacer(GlanceModifier.defaultWeight())
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = GlanceModifier.size(44.dp).cornerRadius(22.dp).background(GlanceTheme.colors.primary)
                        .clickable(actionRunCallback<ListenPlayAction>()),
                ) {
                    Image(
                        provider = ImageProvider(if (data.playing) R.drawable.ic_widget_pause else R.drawable.ic_widget_play),
                        contentDescription = if (data.playing) "Pause" else "Play",
                        colorFilter = androidx.glance.ColorFilter.tint(GlanceTheme.colors.onPrimary),
                        modifier = GlanceModifier.size(22.dp),
                    )
                }
                Spacer(GlanceModifier.width(10.dp))
                Meta(if (data.playing) "Playing" else "Pick up where you left off")
            }
        }
    }
}

// ---------- Reading week ----------

class ReadingWeekWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ReadingWeekWidget()
}

class ReadingWeekWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = LedeWidgetData.week(context)
        ledeContent(context) { ReadingWeekContent(data) }
    }
}

@Composable
private fun ReadingWeekContent(data: WeekData) {
    val size = LocalSize.current
    WidgetContainer {
        Row(
            GlanceModifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp).clickable(openApp()),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "${data.streak}",
                style = TextStyle(fontSize = 34.sp, fontWeight = FontWeight.Bold, color = GlanceTheme.colors.onSurface),
                maxLines = 1,
            )
            Column(GlanceModifier.defaultWeight().padding(start = 12.dp)) {
                Text(
                    "day reading streak",
                    style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = GlanceTheme.colors.onSurface),
                    maxLines = 1,
                )
                val h = data.weekMinutes / 60
                val m = data.weekMinutes % 60
                Meta("${data.weekArticles} articles this week · " + (if (h > 0) "$h h $m min" else "$m min"), lines = 2)
            }
            if (size.width >= 250.dp) {
                // The last seven days as bars, today in the main colour.
                val max = (data.days.maxOrNull() ?: 0).coerceAtLeast(1)
                val tall = 30
                Row(verticalAlignment = Alignment.Bottom, modifier = GlanceModifier.height(tall.dp)) {
                    data.days.forEachIndexed { i, n ->
                        val h = (4 + (tall - 4) * n / max).dp
                        Box(GlanceModifier.width(7.dp).height(h).cornerRadius(2.dp).background(if (i == 6) GlanceTheme.colors.primary else GlanceTheme.colors.primaryContainer)) {}
                        if (i < 6) Spacer(GlanceModifier.width(3.dp))
                    }
                }
            }
        }
    }
}
