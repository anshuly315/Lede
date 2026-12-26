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
import androidx.glance.ColorFilter
import androidx.glance.LocalContext
import androidx.glance.appwidget.GlanceAppWidgetManager
import me.ash.reader.brief.intel.Story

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
        deps(context).rssService().get().markStories(setOf(articleId), isUnread = false) // Lede (audit, 26 Dec, F15)

    private fun minutes(a: ArticleWithFeed): Int {
        val words = (a.article.fullContent ?: a.article.rawDescription).split(Regex("\\s+")).size
        return (words / 220).coerceAtLeast(1)
    }

    /** The day's stories, the ones most outlets carry first (Lede's Briefing, no AI needed). */
    suspend fun briefing(context: Context, source: DataSource? = null, limit: Int = 6): List<WidgetStory> = withContext(Dispatchers.IO) {
        runCatching {
            val d = deps(context)
            val recent = d.briefDao().queryRecentForFilters(d.accountService().getCurrentAccountId(), Date(System.currentTimeMillis() - 86_400_000L), 600)
                .filter { source?.includes(it) ?: true } // Lede (11 Dec): a folder or feed picked for this widget
            StoryClusters.group(recent)
                .sortedWith(compareByDescending<Story> { it.sources }.thenByDescending { it.lead.article.date.time })
                .take(limit)
                .map { s -> WidgetStory(s.lead.article.id, s.lead.article.title, s.lead.feed.name, s.sources, s.lead.article.date.time) }
        }.onFailure { Timber.w(it, "widget: briefing") }.getOrDefault(emptyList())
    }

    /** The AI's picks after the last refresh (empty when "AI picks after each refresh" is off or found none). */
    suspend fun worthReading(context: Context, source: DataSource? = null): List<WidgetPick> = withContext(Dispatchers.IO) {
        runCatching {
            val d = deps(context)
            val (_, items) = d.featuredPicks().latest() ?: return@runCatching emptyList()
            items.mapNotNull { (id, why) ->
                d.articleDao().queryById(id)
                    ?.takeIf { source?.includes(it) ?: true } // Lede (11 Dec)
                    ?.let { WidgetPick(id, it.article.title, it.feed.name, why, minutes(it)) }
            }
        }.onFailure { Timber.w(it, "widget: worth reading") }.getOrDefault(emptyList())
    }

    /** Starred articles not read yet, newest first. */
    suspend fun readLater(context: Context, source: DataSource? = null): ReadLaterData = withContext(Dispatchers.IO) {
        runCatching {
            val d = deps(context)
            val unread = d.briefDao().queryStarredPage(d.accountService().getCurrentAccountId(), 200, 0)
                .filter { it.article.isUnread && (source?.includes(it) ?: true) } // Lede (11 Dec)
            ReadLaterData(unread.size, unread.take(8).map { WidgetPick(it.article.id, it.article.title, it.feed.name, "", minutes(it)) })
        }.onFailure { Timber.w(it, "widget: read later") }.getOrDefault(ReadLaterData(0, emptyList()))
    }

    /**
     * Lede (11 Dec, owner): the feed or folder picked for this widget (Settings → Widgets → On your
     * home screen, or the launcher's widget settings), and its name for the title (null = all feeds).
     */
    suspend fun source(context: Context, id: GlanceId): Pair<DataSource?, String?> = runCatching {
        val repo = WidgetRepository.get(context)
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        val ds = repo.getConfig(appWidgetId).dataSource
        if (ds is DataSource.Account) null to null else ds to repo.sourceName(ds)
    }.getOrDefault(null to null)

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
    Row(GlanceModifier.fillMaxWidth().padding(bottom = if (isShort()) 6.dp else 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Image(
            provider = ImageProvider(icon),
            contentDescription = null,
            colorFilter = if (tinted) ColorFilter.tint(GlanceTheme.colors.tertiary) else null,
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
private fun Meta(text: String, lines: Int = 1, modifier: GlanceModifier = GlanceModifier) {
    Text(text, style = TextStyle(fontSize = 11.sp, color = GlanceTheme.colors.onSurfaceVariant), maxLines = lines, modifier = modifier)
}

@Composable
private fun Chip(text: String) {
    Text(
        text,
        style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GlanceTheme.colors.onSecondaryContainer),
        maxLines = 1,
        modifier = GlanceModifier.background(GlanceTheme.colors.secondaryContainer).cornerRadius(10.dp).padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

/** Lede (12 Dec): the empty-state note, centred in the space under the title so the card isn't top-heavy. */
@Composable
private fun androidx.glance.layout.ColumnScope.EmptyNote(text: String) {
    Box(GlanceModifier.fillMaxWidth().defaultWeight(), contentAlignment = Alignment.CenterStart) {
        Text(text, style = TextStyle(fontSize = 13.sp, color = GlanceTheme.colors.onSurfaceVariant), maxLines = 4)
    }
}

/**
 * Lede (12 Dec): a short widget (under 160 dp, like a 4×2 Briefing) uses a tighter frame, so the
 * space under the title fits two rows of one-line headlines instead of one two-line row and a gap.
 */
@Composable
private fun isShort(): Boolean = LocalSize.current.height < 160.dp

/** The frame's padding: 14 dp, or 12 dp on a short widget. */
@Composable
private fun framePad(): Dp = if (isShort()) 12.dp else 14.dp

/** The height taken above the rows: the frame's top and bottom and the title line. */
@Composable
private fun rowsTop(): Dp = if (isShort()) 48.dp else 58.dp

/**
 * Lede (12 Dec): how a list widget lays out its rows: two-line headlines when two or more such rows
 * fit (or no more one-line rows would), otherwise one-line headlines so the card isn't half empty.
 */
private class RowPlan(val count: Int, val lines: Int)

@Composable
private fun planRows(tallRow: Dp, shortRow: Dp = 34.dp): RowPlan {
    val tall = rowsLeft(tallRow, rowsTop())
    val short = rowsLeft(shortRow, rowsTop())
    return if (tall >= 2 || short <= tall) RowPlan(tall.coerceAtLeast(1), 2) else RowPlan(short.coerceAtLeast(1), 1)
}

/**
 * Lede (11 Dec): rows of [rowHeight] that fit below [top] (the frame's 14 dp top and bottom and the
 * title line), grown by the phone's text size, so no last row is cut at the bottom edge.
 */
@Composable
private fun rowsLeft(rowHeight: Dp, top: Dp): Int {
    val scale = LocalContext.current.resources.configuration.fontScale.coerceAtLeast(1f)
    return ((LocalSize.current.height - top * scale) / (rowHeight * scale)).toInt().coerceAtLeast(0)
}

/** Lede (11 Dec): "Briefing · Tech" when the widget shows one folder or feed. */
private fun titleWith(title: String, sourceName: String?): String =
    if (sourceName.isNullOrBlank()) title else "$title · $sourceName"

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
        Column(GlanceModifier.fillMaxSize().padding(framePad()).clickable(onClick)) { content(this) }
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

/** What a sourced widget drew last: its feed or folder (null = all feeds), the data and the source's name. */
private class Sourced<T>(val source: DataSource?, val data: T, val name: String?)

/**
 * Lede (12 Dec): like [ledeContent], for a widget that shows one feed or folder. The data is loaded
 * again inside the running widget whenever its feed or folder changes, so picking one in the picker
 * (Done) redraws it at once; before, the data was loaded once before the widget started and
 * update() only drew that old data again until something else redrew it.
 */
private suspend fun <T> GlanceAppWidget.ledeSourcedContent(
    context: Context,
    id: GlanceId,
    load: suspend (DataSource?) -> T,
    content: @Composable (data: T, sourceName: String?) -> Unit,
) {
    val repo = WidgetRepository.get(context)
    val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
    val configFlow = repo.getConfigFlow(appWidgetId)
    val (source0, name0) = LedeWidgetData.source(context, id)
    val first = Sourced(source0, load(source0), name0)
    val styleFlow = LedeWidgetStyle.flow(context)
    val initialStyle = LedeWidgetStyle.get(context)
    provideContent {
        val style = styleFlow.collectAsStateValue(initialStyle)
        val picked = configFlow.collectAsStateValue(null as WidgetConfig?)?.dataSource
        val shown = androidx.compose.runtime.produceState(first, picked) {
            if (picked == null) return@produceState
            val source = if (picked is DataSource.Account) null else picked
            if (source == value.source) return@produceState
            val name = source?.let { runCatching { repo.sourceName(it) }.getOrNull() }
            value = Sourced(source, load(source), name)
        }.value
        LedeWidgetTheme(context, style) { content(shown.data, shown.name) }
    }
}

// ---------- Briefing ----------

class BriefingWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = BriefingWidget()
}

class BriefingWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        ledeSourcedContent(context, id, { LedeWidgetData.briefing(context, it) }) { stories, name -> BriefingContent(context, stories, name) }
    }
}

@Composable
private fun BriefingContent(context: Context, stories: List<WidgetStory>, sourceName: String? = null) {
    Frame(openApp()) {
        WidgetTitle(titleWith("Briefing", sourceName), trailing = if (stories.isNotEmpty()) "today" else null)
        if (stories.isEmpty()) {
            EmptyNote("No stories yet today. They appear after the next refresh.")
        } else {
            val wide = LocalSize.current.width >= 250.dp
            // Lede (11 Dec): a row is two headline lines, the source line with its chip, and the gap (was 58 dp: the last "sources" chip was cut).
            // Lede (12 Dec): one-line headlines when only one two-line row would fit (a 4×2 showed one story and an empty half).
            // Lede (12 Dec, round 2): a one-line row measures about 29 dp plus its gap (34 dp counted, so the
            // last row is never cut); the rows are spread over the card so the spare space isn't left at the bottom.
            val plan = planRows(70.dp)
            val shown = stories.take(plan.count)
            val spread = shown.size == plan.count && shown.size > 1
            shown.forEachIndexed { i, s ->
                if (i > 0) Spacer(if (spread) GlanceModifier.defaultWeight().height(4.dp) else GlanceModifier.height(8.dp))
                Column(GlanceModifier.fillMaxWidth().clickable(openArticle(context, s.id))) {
                    Headline(s.title, lines = plan.lines)
                    // The feed's name gives way (…) so the "sources" chip keeps its full width.
                    Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Meta(s.feedName + " · " + age(s.date), modifier = GlanceModifier.defaultWeight())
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
        ledeSourcedContent(context, id, { LedeWidgetData.worthReading(context, it) }) { picks, name -> WorthReadingContent(context, picks, name) }
    }
}

@Composable
private fun WorthReadingContent(context: Context, picks: List<WidgetPick>, sourceName: String? = null) {
    Frame(openApp()) {
        WidgetTitle(if (sourceName == null) "Worth reading today" else titleWith("Worth reading", sourceName), icon = R.drawable.ic_widget_auto_awesome, tinted = true)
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
            // Lede (11 Dec): only whole rows under the first pick (it takes about 190 dp with the title).
            val more = rowsLeft(64.dp, top = 190.dp).coerceAtMost(picks.size - 1)
            if (more > 0) {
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
        ledeSourcedContent(context, id, { LedeWidgetData.readLater(context, it) }) { data, name -> ReadLaterContent(context, data, name) }
    }
}

@Composable
private fun ReadLaterContent(context: Context, data: ReadLaterData, sourceName: String? = null) {
    Frame(openApp()) {
        WidgetTitle(titleWith("Read later", sourceName) + " · ${data.count}", icon = R.drawable.ic_widget_bookmark, tinted = true)
        if (data.items.isEmpty()) {
            EmptyNote("Nothing saved. Star an article, or share a page to Lede's Read later.")
        } else {
            // Lede (11 Dec): 64 dp rows (52 was too small for two lines and the source line);
            // Lede (12 Dec): one-line headlines when that fits more than one row.
            val plan = planRows(64.dp, shortRow = 34.dp)
            val spread = data.items.size >= plan.count && plan.count > 1
            data.items.take(plan.count).forEachIndexed { i, p ->
                if (i > 0) Spacer(if (spread) GlanceModifier.defaultWeight().height(4.dp) else GlanceModifier.height(8.dp))
                Column(GlanceModifier.fillMaxWidth().clickable(openArticle(context, p.id))) {
                    Headline(p.title, lines = plan.lines)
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
                        colorFilter = ColorFilter.tint(GlanceTheme.colors.onPrimary),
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
