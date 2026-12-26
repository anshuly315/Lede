package me.ash.reader.ui.widget

import me.ash.reader.brief.reading.shownSummary
import me.ash.reader.brief.reading.FeedContent // Brief You
import android.content.Context
import android.graphics.Bitmap
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import coil3.imageLoader // Brief You: Coil 3
import coil3.toBitmap // Brief You: Coil 3
import coil3.request.ImageRequest // Brief You: Coil 3
import coil3.size.Dimension // Brief You: Coil 3
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import me.ash.reader.R
import me.ash.reader.domain.repository.ArticleDao
import me.ash.reader.domain.repository.FeedDao
import me.ash.reader.domain.repository.GroupDao
import me.ash.reader.domain.service.AccountService
import me.ash.reader.infrastructure.di.ApplicationScope
import me.ash.reader.domain.model.article.ArticleWithFeed

internal val Context.widgetDataStore by preferencesDataStore("widgets")

@Singleton
class WidgetRepository
@Inject
constructor(
    @ApplicationContext private val context: Context,
    @ApplicationScope private val coroutineScope: CoroutineScope,
    private val articleDao: ArticleDao,
    private val feedDao: FeedDao,
    private val groupDao: GroupDao,
    private val accountService: AccountService,
) {

    private val json = Json { ignoreUnknownKeys = true }

    private fun Context.getConfigFlow(
        widgetId: Int,
        default: WidgetConfig = WidgetConfig.default(accountService.getCurrentAccountId()),
    ): Flow<WidgetConfig> =
        widgetDataStore.data.map {
            val string = it[stringPreferencesKey(widgetId.toString())]
            if (string == null) default
            else
                runCatching { json.decodeFromString<WidgetConfig>(string) }
                    .getOrDefault(default)
        }

    private suspend fun Context.writeConfig(widgetId: Int, config: WidgetConfig) =
        withContext(Dispatchers.IO) {
            widgetDataStore.edit { preferences ->
                val configString =
                    runCatching { json.encodeToString(config) }.getOrNull() ?: return@edit
                preferences[stringPreferencesKey(widgetId.toString())] = configString
            }
        }

    fun getCurrentDataSources(): Flow<List<NamedDataSource>> =
        accountService.currentAccountFlow.mapNotNull { account ->
            val accountId = account?.id ?: return@mapNotNull null // Lede (audit, 26 Dec, F98): not known yet; it comes a moment later
            val feeds = feedDao.queryAll(accountId)
            val groups = groupDao.queryAll(accountId)
            buildList {
                add(NamedDataSource(name = account.name, DataSource.Account(accountId)))
                groups.mapTo(this) {
                    NamedDataSource(name = it.name, dataSource = DataSource.Group(it.id))
                }
                feeds.mapTo(this) {
                    NamedDataSource(name = it.name, dataSource = DataSource.Feed(it.id))
                }
            }
        }

    /**
     * Lede (11 Dec, owner): the folder's or feed's name for a widget's title, or null for "all feeds".
     */
    suspend fun sourceName(dataSource: DataSource): String? =
        when (dataSource) {
            is DataSource.Account -> null
            is DataSource.Feed -> feedDao.queryById(dataSource.feedId)?.name
            is DataSource.Group -> groupDao.queryById(dataSource.groupId)?.name
        }

    fun getDefaultConfig() = WidgetConfig.default(accountService.getCurrentAccountId())

    suspend fun writeConfig(widgetId: Int, config: WidgetConfig) =
        context.writeConfig(widgetId, config)

    suspend fun getConfig(widgetId: Int): WidgetConfig = getConfigFlow(widgetId).first()

    fun getConfigFlow(widgetId: Int): Flow<WidgetConfig> = context.getConfigFlow(widgetId)

    fun clearConfig(widgetIds: IntArray) =
        coroutineScope.launch(Dispatchers.IO) {
            context.widgetDataStore.edit { preferences ->
                widgetIds.forEach { preferences.remove(stringPreferencesKey(it.toString())) }
            }
        }

    private fun getArticles(dataSource: DataSource): Flow<List<Article>> =
        when (dataSource) {
            is DataSource.Account ->
                articleDao.queryLatestUnreadArticles(accountId = dataSource.accountId)
            is DataSource.Feed ->
                articleDao.queryLatestUnreadArticlesFromFeed(feedId = dataSource.feedId)
            is DataSource.Group ->
                articleDao.queryLatestUnreadArticlesFromGroup(groupId = dataSource.groupId)
        }.map { items ->
            items.map { (article, feed) ->
                Article(
                    title = article.title,
                    imgUrl = FeedContent.listImage(article.img, article.link), // Brief You
                    feedName = feed.name,
                    id = article.id,
                    date = article.date.time, // Lede (round 7)
                    feedIcon = feed.icon,
                    desc = article.shortDescription.shownSummary(), // Lede (10 Dec): the card's line under the title
                )
            }
        }

    fun getData(dataSource: DataSource): Flow<WidgetData> {
        return getArticles(dataSource).map { articles ->
            val title =
                when (dataSource) {
                    is DataSource.Account -> context.getString(R.string.unread)
                    is DataSource.Feed ->
                        feedDao.queryById(dataSource.feedId)?.name
                            ?: context.getString(R.string.unread)
                    is DataSource.Group ->
                        groupDao.queryById(dataSource.groupId)?.name
                            ?: context.getString(R.string.unread)
                }
            // Lede (round 7, after Smart RSS): the unread count, and small pictures for the first rows.
            val unread = runCatching {
                when (dataSource) {
                    is DataSource.Account -> articleDao.countUnreadInAccount(dataSource.accountId)
                    is DataSource.Feed -> articleDao.countUnreadInFeed(dataSource.feedId)
                    is DataSource.Group -> articleDao.countUnreadInGroup(dataSource.groupId)
                }
            }.getOrDefault(articles.size)
            val icons = HashMap<String, Bitmap?>()
            val withPictures = articles.mapIndexed { i, a ->
                a.copy(
                    thumb = if (i < 6) runCatching { fetchBitmap(a.imgUrl, 160) }.getOrNull() else null,
                    icon = a.feedIcon?.let { url -> icons.getOrPut(url) { runCatching { fetchBitmap(url, 48) }.getOrNull() } },
                )
            }
            WidgetData(title, withPictures, unread)
        }
    }

    suspend fun fetchBitmap(imgUrl: String?, px: Int = 600): Bitmap? {
        if (imgUrl == null) return null
        return withContext(Dispatchers.IO) {
            val link = imgUrl
            val imageLoader = context.imageLoader
            imageLoader
                .execute(
                    ImageRequest.Builder(context)
                        .data(link)
                        .size(width = Dimension.Pixels(px), height = if (px < 600) Dimension.Pixels(px) else Dimension.Undefined)
                        .build()
                )
                .image // Brief You: Coil 3
                ?.toBitmap() // Brief You
        }
    }

    @InstallIn(SingletonComponent::class)
    @EntryPoint
    interface WidgetEntryPoint {
        fun repository(): WidgetRepository
    }

    companion object {
        fun get(context: Context): WidgetRepository {
            return EntryPointAccessors.fromApplication(
                    context.applicationContext,
                    WidgetEntryPoint::class.java,
                )
                .repository()
        }
    }
}

/** Lede (11 Dec): whether an article belongs to a widget's chosen feed or folder ("all" for an account). */
fun DataSource.includes(article: ArticleWithFeed): Boolean =
    when (this) {
        is DataSource.Account -> true
        is DataSource.Feed -> article.feed.id == feedId
        is DataSource.Group -> article.feed.groupId == groupId
    }

data class NamedDataSource(val name: String, val dataSource: DataSource)

data class WidgetData(val title: String, val articles: List<Article>, val unread: Int = articles.size)

data class Article(
    val id: String,
    val title: String,
    val imgUrl: String? = null,
    val feedName: String,
    val date: Long = 0L, // Lede (round 7)
    val feedIcon: String? = null,
    val thumb: Bitmap? = null,
    val icon: Bitmap? = null,
    val desc: String = "", // Lede (10 Dec)
)
