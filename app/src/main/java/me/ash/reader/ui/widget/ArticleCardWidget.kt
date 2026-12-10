package me.ash.reader.ui.widget

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import me.ash.reader.R
import me.ash.reader.infrastructure.android.MainActivity
import me.ash.reader.ui.ext.collectAsStateValue
import timber.log.Timber
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.width
import androidx.glance.text.TextAlign
import kotlinx.coroutines.flow.combine

@AndroidEntryPoint
class ArticleCardWidgetReceiver : GlanceAppWidgetReceiver() {
    @Inject lateinit var repository: WidgetRepository
    override val glanceAppWidget: GlanceAppWidget = ArticleCardWidget()

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        repository.clearConfig(appWidgetIds)
    }
}

class ArticleCardWidget() : GlanceAppWidget() {
    // Lede (10 Dec): resizable; a picture on top with the text under it when there is room, the
    // picture behind the text when small.
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        runCatching {
                val repository = WidgetRepository.get(context)
                val config = repository.getDefaultConfig()
                val data =
                    withContext(Dispatchers.IO) { repository.getData(config.dataSource).first() }
                val article = cardOrder(data.articles).firstOrNull()
                val bitmap = repository.fetchBitmap(article?.imgUrl)
                val style = LedeWidgetStyle.get(context)

                provideContent {
                    LedeWidgetTheme(context, style) {
                        ArticleCard(article = article, dataSource = config.dataSource, bitmap = bitmap)
                    }
                }
            }
            .onFailure { Timber.e(it) }
    }

    @SuppressLint("RestrictedApi")
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = WidgetRepository.get(context)
        val widgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)

        val initialConfig = repository.getConfig(widgetId)
        val configFlow = repository.getConfigFlow(widgetId)
        val indexFlow = context.widgetDataStore.data.map { it[cardIndexKey(widgetId)] ?: 0 }
        val styleFlow = LedeWidgetStyle.flow(context)
        val initialStyle = styleFlow.first()

        val initialData =
            withContext(Dispatchers.IO) { repository.getData(initialConfig.dataSource).first() }
        val initialIndex = indexFlow.first()
        val initialArticle = pick(cardOrder(initialData.articles), initialIndex)
        val initialBitmap = repository.fetchBitmap(initialArticle?.imgUrl)

        provideContent {
            val (_, dataSource) = configFlow.collectAsStateValue(initialConfig)
            val style = styleFlow.collectAsStateValue(initialStyle)

            val articleFlow =
                remember(dataSource) {
                    repository.getData(dataSource).combine(indexFlow) { data, i -> pick(cardOrder(data.articles), i) }
                }

            val article = articleFlow.collectAsStateValue(initialArticle)

            val bitmap =
                remember(dataSource) { articleFlow.map { repository.fetchBitmap(it?.imgUrl) } }
                    .collectAsStateValue(initialBitmap)

            LedeWidgetTheme(context, style) { ArticleCard(article = article, dataSource = dataSource, bitmap = bitmap) }
        }
    }
}

/** Lede (10 Dec): articles with a picture first, then the rest, newest first in each. */
internal fun cardOrder(articles: List<Article>): List<Article> =
    articles.filter { !it.imgUrl.isNullOrEmpty() } + articles.filter { it.imgUrl.isNullOrEmpty() }

private fun pick(list: List<Article>, index: Int): Article? =
    if (list.isEmpty()) null else list[Math.floorMod(index, list.size)]

internal fun cardIndexKey(widgetId: Int) = intPreferencesKey("card_index_$widgetId")

/** Lede (10 Dec): the card's Next: the next article in the list (round again at the end). */
class CardNextAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val widgetId = GlanceAppWidgetManager(context).getAppWidgetId(glanceId)
        context.widgetDataStore.edit { it[cardIndexKey(widgetId)] = (it[cardIndexKey(widgetId)] ?: 0) + 1 }
        ArticleCardWidget().update(context, glanceId)
    }
}

/** Lede (10 Dec): the card's Mark read: this article is marked read (through the account), the next one shows. */
class CardMarkReadAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val id = parameters[ArticleIdKey] ?: return
        runCatching { LedeWidgetData.markRead(context, id) }.onFailure { Timber.w(it, "widget: mark read") }
        ArticleCardWidget().update(context, glanceId)
    }
}

internal val ArticleIdKey = ActionParameters.Key<String>("lede_article_id")

@SuppressLint("RestrictedApi")
@Composable
fun ArticleCard(
    article: Article?,
    bitmap: Bitmap?,
    dataSource: DataSource,
    modifier: GlanceModifier = GlanceModifier,
) {
    val context = LocalContext.current
    val size = LocalSize.current
    val look = LocalWidgetLook.current
    val parameters = makeActionParameters(article, dataSource)
    val tall = size.height >= 200.dp && size.width >= 180.dp

    WidgetContainer(modifier = modifier) {
        if (article == null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = GlanceModifier.fillMaxSize().clickable(actionStartActivity<MainActivity>(parameters)),
            ) {
                Text(
                    context.getString(R.string.no_unread_articles),
                    style = TextStyle(color = GlanceTheme.colors.primary, fontSize = 13.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
                    modifier = GlanceModifier.padding(12.dp),
                )
            }
        } else if (tall) {
            // Picture on top (about 45 %), then feed, title, a line of text and the three buttons.
            Column(GlanceModifier.fillMaxSize()) {
                if (bitmap != null) {
                    Box(
                        contentAlignment = Alignment.TopStart,
                        modifier = GlanceModifier.fillMaxWidth().height(size.height * 0.42f)
                            .clickable(actionStartActivity<MainActivity>(parameters)),
                    ) {
                        Spacer(GlanceModifier.fillMaxSize().background(imageProvider = ImageProvider(bitmap), contentScale = ContentScale.Crop))
                        Box(GlanceModifier.padding(10.dp)) {
                            Text(
                                article.feedName,
                                style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                modifier = GlanceModifier.background(GlanceTheme.colors.surface).cornerRadius(12.dp).padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
                Column(
                    GlanceModifier.defaultWeight().fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 10.dp)
                        .clickable(actionStartActivity<MainActivity>(parameters))
                ) {
                    if (bitmap == null) {
                        Text(article.feedName, style = TextStyle(color = GlanceTheme.colors.tertiary, fontSize = 12.sp, fontWeight = FontWeight.Bold), maxLines = 1)
                    }
                    Text(
                        article.title,
                        style = TextStyle(color = GlanceTheme.colors.onSurface, fontFamily = look?.headlineFont ?: FontFamily.SansSerif, fontSize = 17.sp, fontWeight = FontWeight.Bold),
                        maxLines = 3,
                    )
                    if (article.desc.isNotBlank() && size.height >= 260.dp) {
                        Text(
                            article.desc,
                            style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 13.sp),
                            maxLines = 2,
                            modifier = GlanceModifier.padding(top = 4.dp),
                        )
                    }
                }
                Row(GlanceModifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 12.dp, top = 6.dp)) {
                    CardChip("Open", primary = true, GlanceModifier.clickable(actionStartActivity<MainActivity>(parameters)))
                    Spacer(GlanceModifier.width(6.dp))
                    CardChip("Next", primary = false, GlanceModifier.clickable(actionRunCallback<CardNextAction>()))
                    Spacer(GlanceModifier.width(6.dp))
                    CardChip("Mark read", primary = false, GlanceModifier.clickable(actionRunCallback<CardMarkReadAction>(actionParametersOf(ArticleIdKey to article.id))))
                }
            }
        } else {
            // Small: the picture behind the text, as before.
            Box(
                contentAlignment = Alignment.BottomStart,
                modifier = GlanceModifier.fillMaxSize().clickable(actionStartActivity<MainActivity>(parameters)),
            ) {
                if (bitmap != null) {
                    Spacer(GlanceModifier.fillMaxSize().background(imageProvider = ImageProvider(bitmap), contentScale = ContentScale.Crop))
                    Spacer(GlanceModifier.fillMaxSize().background(imageProvider = ImageProvider(R.drawable.scrim_gradient)))
                }
                val titleColor = if (bitmap != null) ColorProvider(Color.White) else GlanceTheme.colors.onSurface
                val feedColor = if (bitmap != null) ColorProvider(Color.White) else GlanceTheme.colors.tertiary
                Column(GlanceModifier.padding(12.dp)) {
                    Text(article.feedName, style = TextStyle(color = feedColor, fontSize = 12.sp, fontWeight = FontWeight.Bold), maxLines = 1)
                    Text(
                        article.title,
                        style = TextStyle(color = titleColor, fontFamily = look?.headlineFont ?: FontFamily.Serif, fontSize = 16.sp, fontWeight = FontWeight.Bold),
                        maxLines = 6,
                    )
                }
            }
        }
    }
}

@Composable
private fun CardChip(label: String, primary: Boolean, modifier: GlanceModifier) {
    Text(
        label,
        style = TextStyle(
            color = if (primary) GlanceTheme.colors.onPrimaryContainer else GlanceTheme.colors.onSurface,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
        ),
        maxLines = 1,
        modifier = modifier
            .background(if (primary) GlanceTheme.colors.primaryContainer else GlanceTheme.colors.surfaceVariant)
            .cornerRadius(14.dp)
            .padding(horizontal = 12.dp, vertical = 7.dp),
    )
}
