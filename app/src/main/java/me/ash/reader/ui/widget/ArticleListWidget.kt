package me.ash.reader.ui.widget

import android.annotation.SuppressLint
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceComposable
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.size
import androidx.glance.layout.padding
import androidx.glance.preview.ExperimentalGlancePreviewApi
import androidx.glance.preview.Preview
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import dagger.hilt.android.AndroidEntryPoint
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import me.ash.reader.R
import me.ash.reader.infrastructure.android.MainActivity
import me.ash.reader.ui.ext.collectAsStateValue
import android.os.Build
import androidx.glance.ColorFilter
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.layout.Row
import androidx.work.WorkManager
import me.ash.reader.domain.service.SyncWorker

@AndroidEntryPoint
class ArticleListWidgetReceiver : GlanceAppWidgetReceiver() {
    @Inject lateinit var repository: WidgetRepository

    override val glanceAppWidget: GlanceAppWidget = ArticleListWidget()

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        repository.clearConfig(appWidgetIds)
    }
}

class ArticleListWidget() : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override val stateDefinition: GlanceStateDefinition<*>?
        get() =
            object : GlanceStateDefinition<Preferences> {
                override fun getLocation(context: Context, fileKey: String): File {
                    TODO("Not yet implemented")
                }

                override suspend fun getDataStore(
                    context: Context,
                    fileKey: String,
                ): DataStore<Preferences> {
                    return context.widgetDataStore
                }
            }

    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        val repository = WidgetRepository.get(context)
        val config = repository.getDefaultConfig()
        val data = withContext(Dispatchers.IO) { repository.getData(config.dataSource).first() }
        val style = LedeWidgetStyle.get(context) // Lede (10 Dec): Settings → Widgets
        provideContent {
            LedeWidgetTheme(context, style) {
                WidgetContainer {
                    ArticleList(data.title, data.articles, config.dataSource, config.theme, unread = data.unread)
                }
            }
        }
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = WidgetRepository.get(context)
        val widgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        val initialConfig = repository.getConfig(widgetId)
        val configFlow = repository.getConfigFlow(widgetId)

        val initialData =
            withContext(Dispatchers.IO) { repository.getData(initialConfig.dataSource).first() }
        val styleFlow = LedeWidgetStyle.flow(context) // Lede (10 Dec): Settings → Widgets
        val initialStyle = styleFlow.first()

        provideContent {
            val config = configFlow.collectAsStateValue(initialConfig)
            val (theme, dataSource) = config
            val style = styleFlow.collectAsStateValue(initialStyle)

            val data =
                remember(dataSource) { repository.getData(dataSource) }
                    .collectAsStateValue(initialData)

            LedeWidgetTheme(context, style) { WidgetContainer { ArticleList(data.title, data.articles, dataSource, theme, unread = data.unread) } }
        }
    }
}

@GlanceComposable
@Composable
fun WidgetContainer(modifier: GlanceModifier = GlanceModifier, content: @Composable () -> Unit) {
    Box(
        modifier
            .fillMaxSize()
            .background(widgetBackground()) // Lede (10 Dec): solid or see-through, day or night (Settings → Widgets)
            .appWidgetBackground()
            .widgetCornerRadius(),
        content = { content() },
    )
}

private fun GlanceModifier.widgetCornerRadius(): GlanceModifier {
    val cornerRadiusModifier =
        if (Build.VERSION.SDK_INT >= 31) {
            GlanceModifier.cornerRadius(android.R.dimen.system_app_widget_background_radius)
        } else {
            GlanceModifier
        }

    return this.then(cornerRadiusModifier)
}

@GlanceComposable
@Composable
fun Header(text: String, theme: Theme, modifier: GlanceModifier = GlanceModifier) {
    val widgetHeight = LocalSize.current.height
    val widgetWidth = LocalSize.current.width

    val isLargeVariant = widgetHeight > 240.dp && widgetWidth > 300.dp

    val fontSize =
        if (isLargeVariant) {
            20.sp
        } else {
            18.sp
        }

    val topPadding = if (isLargeVariant) 28.dp else 24.dp

    val bottomPadding = if (isLargeVariant) 10.dp else 8.dp

    Column(
        modifier =
            modifier.padding(top = topPadding, bottom = bottomPadding).padding(horizontal = 12.dp)
    ) {
        Text(
            text = text,
            style =
                TextStyle(
                    fontSize = fontSize,
                    fontWeight = FontWeight.Bold,
                    color = GlanceTheme.colors.onSurface,
                    fontFamily =
                        when (theme) {
                            Theme.Serif -> FontFamily.Serif
                            Theme.SansSerif -> FontFamily.SansSerif
                        },
                ),
            maxLines = 1,
        )
    }
}

@Composable
fun ArticleList(
    title: String,
    items: List<Article>,
    dataSource: DataSource,
    theme: Theme,
    modifier: GlanceModifier = GlanceModifier,
    unread: Int = items.size,
) {
    val context = LocalContext.current

    if (items.isEmpty()) {
        Column(
            modifier =
                modifier
                    .fillMaxSize()
                    .clickable(
                        actionStartActivity<MainActivity>(makeActionParameters(null, dataSource))
                    )
        ) {
            ListHeader(title, 0, dataSource)
            Text(
                text = context.getString(R.string.no_unread_articles),
                style =
                    TextStyle(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = GlanceTheme.colors.primary,
                        fontFamily = FontFamily.SansSerif,
                    ),
                maxLines = 1,
                modifier = GlanceModifier.padding(horizontal = 12.dp),
            )
        }
    } else {
        Column(
            modifier =
                modifier.clickable(
                    actionStartActivity<MainActivity>(makeActionParameters(null, dataSource))
                )
        ) {
            ListHeader(title, unread, dataSource) // Lede (round 7, after Smart RSS)

            LazyColumn() {
                items(items) {
                    ArticleItem(
                        article = it,
                        theme = theme,
                        modifier =
                            GlanceModifier.clickable(
                                actionStartActivity<MainActivity>(
                                    makeActionParameters(it, dataSource)
                                )
                            ),
                    )
                }
                item { Spacer(modifier = GlanceModifier.height(12.dp)) }
            }
        }
    }
}

/** Lede (round 7, after Smart RSS): the app icon, the list's name with its unread count, and Refresh. */
@GlanceComposable
@Composable
fun ListHeader(title: String, unread: Int, dataSource: DataSource) {
    Row(
        modifier = GlanceModifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            provider = ImageProvider(R.drawable.ic_launcher_pure),
            contentDescription = null,
            modifier = GlanceModifier.size(20.dp).cornerRadius(5.dp),
        )
        Text(
            text = if (unread > 0) "$title · $unread" else title,
            style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = GlanceTheme.colors.tertiary), // Lede (10 Dec): the accent, as in the mock-up
            maxLines = 1,
            modifier = GlanceModifier.defaultWeight().padding(start = 8.dp),
        )
        Image(
            provider = ImageProvider(R.drawable.ic_widget_refresh),
            contentDescription = "Refresh",
            colorFilter = ColorFilter.tint(GlanceTheme.colors.onSurfaceVariant),
            modifier = GlanceModifier.size(36.dp).padding(8.dp).clickable(androidx.glance.appwidget.action.actionRunCallback<RefreshFeedsAction>()),
        )
    }
}

/** Lede: the widget's Refresh button refreshes the feeds, as pulling the list does. */
class RefreshFeedsAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        // Lede (12 Dec): the sync needs the account (without it the job stopped at once and nothing refreshed).
        SyncWorker.enqueueOneTimeWork(
            WorkManager.getInstance(context),
            androidx.work.workDataOf("accountId" to LedeWidgetData.accountId(context)),
        )
    }
}

@GlanceComposable
@Composable
fun ArticleItem(article: Article, theme: Theme, modifier: GlanceModifier = GlanceModifier) {
    val family = when (theme) {
        Theme.Serif -> FontFamily.Serif
        Theme.SansSerif -> FontFamily.SansSerif
    }
    // Lede (round 7, after Smart RSS): the feed's icon, the title, the feed and how old it is, and a small picture.
    // Lede (10 Dec): with Pictures off (Settings → Widgets, the default) a small unread dot instead, as in the mock-up.
    val look = LocalWidgetLook.current
    val pictures = look?.style?.pictures ?: true
    val titleFamily = if (look?.style?.serif == true) FontFamily.Serif else family
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.Top,
    ) {
        if (!pictures) {
            Box(GlanceModifier.padding(top = 6.dp)) { Box(GlanceModifier.size(7.dp).cornerRadius(4.dp).background(GlanceTheme.colors.primary)) {} }
        } else if (article.icon != null) {
            Image(
                provider = ImageProvider(article.icon),
                contentDescription = null,
                modifier = GlanceModifier.size(18.dp).cornerRadius(5.dp),
            )
        } else {
            Box(GlanceModifier.size(18.dp).cornerRadius(5.dp).background(GlanceTheme.colors.primaryContainer)) {}
        }
        Column(GlanceModifier.defaultWeight().padding(start = 10.dp, end = 8.dp)) {
            Text(
                text = article.title,
                style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = GlanceTheme.colors.onSurface, fontFamily = titleFamily),
                maxLines = 2,
            )
            Text(
                text = article.feedName + (if (article.date > 0) " · " + ageOf(article.date) else ""),
                style = TextStyle(fontSize = 11.sp, color = GlanceTheme.colors.onSurfaceVariant),
                maxLines = 1,
            )
        }
        if (pictures && article.thumb != null && LocalSize.current.width >= 220.dp) {
            Image(
                provider = ImageProvider(article.thumb),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = GlanceModifier.size(44.dp).cornerRadius(8.dp),
            )
        }
    }
}

private fun ageOf(time: Long): String {
    val m = ((System.currentTimeMillis() - time) / 60_000).coerceAtLeast(0)
    return when {
        m < 60 -> "${m}m"
        m < 24 * 60 -> "${m / 60}h"
        else -> "${m / (24 * 60)}d"
    }
}

private val previewArticles =
    listOf<Article>(
        Article(
            title = "5 Takeaways From Lorde’s New Album Virgin",
            feedName = "Pitchfork",
            id = "",
        ),
        Article(
            title =
                "Big Thief’s Adrianne Lenker Announces Live Album, Shares Previously Unreleased Song “Happiness”",
            feedName = "Pitchfork",
            id = "",
        ),
        Article(
            title = "Haruomi Hosono on the Music That Made Him",
            feedName = "Pitchfork",
            id = "",
        ),
        Article(
            title = "Faye Webster Announces Orchestral Tour Dates",
            feedName = "Pitchfork",
            id = "",
        ),
        Article(
            title =
                "Big Thief’s Adrianne Lenker Announces Live Album, Shares Previously Unreleased Song “Happiness”",
            feedName = "Pitchfork",
            id = "",
        ),
        Article(
            title = "Faye Webster Announces Orchestral Tour Dates",
            feedName = "Pitchfork",
            id = "",
        ),
    )

@OptIn(ExperimentalGlancePreviewApi::class)
@Composable
@GlanceComposable
@Preview(widthDp = 200, heightDp = 200)
@Preview(widthDp = 306, heightDp = 276)
@Preview(widthDp = 360, heightDp = 360)
@Preview(widthDp = 488, heightDp = 672)
private fun PreviewArticleList() {

    GlanceTheme {
        // create your AppWidget here
        WidgetContainer {
            ArticleList("Media", previewArticles, DataSource.Account(0), Theme.SansSerif)
        }
    }
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Composable
@GlanceComposable
@Preview(widthDp = 200, heightDp = 200)
@Preview(widthDp = 240, heightDp = 300)
@Preview(widthDp = 360, heightDp = 360)
private fun PreviewArticleListSerif() {

    GlanceTheme {
        // create your AppWidget here
        WidgetContainer {
            ArticleList("Media", previewArticles, DataSource.Account(0), Theme.Serif)
        }
    }
}

@SuppressLint("RestrictedApi")
@OptIn(ExperimentalGlancePreviewApi::class)
@Composable
@GlanceComposable
@Preview(widthDp = 120, heightDp = 120)
@Preview(widthDp = 150, heightDp = 150)
private fun PreviewArticleCard() {
    GlanceTheme {
        // create your AppWidget here
        WidgetContainer {
            Box(contentAlignment = Alignment.BottomStart, modifier = GlanceModifier.fillMaxSize()) {
                Image(
                    provider = ImageProvider(resId = R.drawable.animation),
                    contentDescription = null,
                    colorFilter = null,
                    contentScale = ContentScale.Fit,
                    modifier = GlanceModifier.fillMaxSize(),
                )
                Spacer(
                    modifier =
                        GlanceModifier.fillMaxSize()
                            .background(ImageProvider(R.drawable.scrim_gradient))
                )
                Column(GlanceModifier.padding(8.dp)) {
                    Text(
                        "Lede",
                        style =
                            TextStyle(
                                color = ColorProvider(Color.White),
                                fontFamily = FontFamily.SansSerif,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                        maxLines = 1,
                    )
                    Text(
                        "Article of the Day",
                        style =
                            TextStyle(
                                color = ColorProvider(Color.White),
                                fontFamily = FontFamily.Serif,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                    )
                }
            }
        }
    }
}
