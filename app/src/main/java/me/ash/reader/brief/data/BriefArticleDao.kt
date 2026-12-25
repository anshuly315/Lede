package me.ash.reader.brief.data

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.util.Date
import me.ash.reader.domain.model.article.ArticleWithFeed
import me.ash.reader.infrastructure.db.AndroidDatabase
import kotlinx.coroutines.flow.Flow
import me.ash.reader.domain.model.article.Article

/**
 * Brief You's own article queries (kept out of Read You's ArticleDao): recent articles for the
 * filters, every article id, and the articles for an AI gist. Read You's database lists it with
 * one line (AndroidDatabase.briefArticleDao). Queries only: no new tables, so the database schema
 * is Read You's.
 */
/** Lede (23 Dec): an article's headline and opening lines without its text, for finding other reports and earlier coverage. */
data class StoryRow(val id: String, val title: String, val shortDescription: String, val date: Date, val link: String, val feedName: String)

/** A feed's id and how many of its articles fall in a period. */
data class FeedPosts(val feedId: String, val n: Int)

@Dao
interface BriefArticleDao {

    /** Lede (8 Dec): how many articles each feed brought since [since], for the "Rarely posts first" sort. */
    @Query("SELECT feedId AS feedId, COUNT(*) AS n FROM article WHERE accountId = :accountId AND date > :since GROUP BY feedId")
    suspend fun postsPerFeed(accountId: Int, since: Date): List<FeedPosts>

    /** Starred articles of an account, newest first, for their offline copies. */
    @Transaction
    @Query("SELECT * FROM article WHERE accountId = :accountId AND isStarred = 1 ORDER BY date DESC")
    suspend fun queryStarred(accountId: Int): List<ArticleWithFeed>

    /** A page of [queryStarred], so a big library is never held in memory at once. */
    @Transaction
    @Query("SELECT * FROM article WHERE accountId = :accountId AND isStarred = 1 ORDER BY date DESC LIMIT :limit OFFSET :offset")
    suspend fun queryStarredPage(accountId: Int, limit: Int, offset: Int): List<ArticleWithFeed>

    /** The starred articles' ids as they change, to keep their offline copies in step. */
    @Query("SELECT id FROM article WHERE isStarred = 1")
    fun starredIdsFlow(): Flow<List<String>>

    /**
     * One article's text, to work out its reading time once (the lists leave the text out; see
     * ListReadingTime).
     */
    @Query("SELECT rawDescription FROM article WHERE id = :id")
    suspend fun textOf(id: String): String?

    /** Every starred article's id (all accounts), so copies of unstarred ones can go. */
    @Query("SELECT id FROM article WHERE isStarred = 1")
    suspend fun queryStarredIds(): List<String>

    /**
     * Lede: recent articles with no picture, for "Find pictures" (Feeder's thumbnails from the article page). Not those of a
     * followed page (owner, 25 Dec: "if there is no image in notice maybe don't get them"): a college gives all its pages
     * its own sign as their picture.
     */
    @Query(
        """
        SELECT id, link FROM article
        WHERE accountId = :accountId
        AND feedId NOT IN (SELECT id FROM feed WHERE url LIKE '%#lede-web%')
        AND (img IS NULL OR img = '')
        AND date >= :since
        AND link != ''
        ORDER BY date DESC
        LIMIT :limit
        """
    )
    suspend fun queryWithoutPicture(accountId: Int, since: Date, limit: Int): List<ArticleLink>

    /** Lede: sets the picture found on the article's page. */
    @Query("UPDATE article SET img = :img WHERE id = :id AND (img IS NULL OR img = '')")
    suspend fun setPicture(id: String, img: String)

    /** Lede (owner, 14 Dec): how many articles an account holds, to tell how many a refresh brought. */
    @Query("SELECT COUNT(*) FROM article WHERE accountId = :accountId")
    suspend fun countAll(accountId: Int): Int

    /** Lede: a feed's newest articles (to tell a podcast by its episodes). */
    @Query("SELECT * FROM article WHERE feedId = :feedId ORDER BY date DESC LIMIT :limit")
    suspend fun latestOfFeed(feedId: String, limit: Int): List<Article>

    /** Lede (6 Dec evening): an article already in Lede with this address (Discover's Trending opens it in Lede). */
    @Query("SELECT * FROM article WHERE link = :link ORDER BY date DESC LIMIT 1")
    suspend fun byLink(link: String): Article?

    /** Every article id, so the filters' log can drop entries whose article is gone. */
    @Query("SELECT id FROM article")
    suspend fun queryAllIds(): List<String>

    /** Lede (23 Dec): headlines and opening lines between two dates, newest first (Ask about it: other reports, earlier coverage). */
    @Query(
        """
        SELECT a.id AS id, a.title AS title, a.shortDescription AS shortDescription, a.date AS date, a.link AS link, f.name AS feedName
        FROM article AS a INNER JOIN feed AS f ON a.feedId = f.id
        WHERE a.accountId = :accountId AND a.date >= :since AND a.date <= :until
        ORDER BY a.date DESC
        LIMIT :limit
        """
    )
    suspend fun storyRows(accountId: Int, since: Date, until: Date, limit: Int): List<StoryRow>

    /** Recent articles for mute filters and duplicate detection. */
    @Transaction
    @Query(
        """
        SELECT * FROM article
        WHERE accountId = :accountId
        AND date >= :since
        ORDER BY date DESC
        LIMIT :limit
        """
    )
    suspend fun queryRecentForFilters(accountId: Int, since: Date, limit: Int): List<ArticleWithFeed>

    /**
     * Lede (23 Dec): [queryRecentForFilters] without the articles' text, for pages that group and list by headline
     * and opening lines. The Front page read up to 1,500 whole articles to show their headlines; an article's text
     * is read by id when it is wanted ([textOf]).
     */
    @Transaction
    @Query(
        """
        SELECT id, date, title, author, '' AS rawDescription, shortDescription, NULL AS fullContent, img, link, feedId, accountId, isUnread, isStarred, isReadLater, updateAt FROM article
        WHERE accountId = :accountId
        AND date >= :since
        ORDER BY date DESC
        LIMIT :limit
        """
    )
    suspend fun queryRecentLight(accountId: Int, since: Date, limit: Int): List<ArticleWithFeed>

    /** Articles for an AI gist of everything, matching the list the user is looking at. */
    @Transaction
    @Query(
        """
        SELECT * FROM article
        WHERE accountId = :accountId
        AND (:unreadOnly = 0 OR isUnread = 1)
        AND (:starredOnly = 0 OR isStarred = 1)
        ORDER BY date DESC
        LIMIT :limit
        """
    )
    suspend fun queryForGist(
        accountId: Int,
        unreadOnly: Boolean,
        starredOnly: Boolean,
        limit: Int,
    ): List<ArticleWithFeed>

    /** Articles for an AI gist of a group. */
    @Transaction
    @Query(
        """
        SELECT a.* FROM article AS a
        LEFT JOIN feed AS f ON a.feedId = f.id
        WHERE a.accountId = :accountId
        AND f.groupId = :groupId
        AND (:unreadOnly = 0 OR a.isUnread = 1)
        AND (:starredOnly = 0 OR a.isStarred = 1)
        ORDER BY a.date DESC
        LIMIT :limit
        """
    )
    suspend fun queryForGistByGroupId(
        accountId: Int,
        groupId: String,
        unreadOnly: Boolean,
        starredOnly: Boolean,
        limit: Int,
    ): List<ArticleWithFeed>

    /** Articles for an AI gist of a feed. */
    @Transaction
    @Query(
        """
        SELECT * FROM article
        WHERE accountId = :accountId
        AND feedId = :feedId
        AND (:unreadOnly = 0 OR isUnread = 1)
        AND (:starredOnly = 0 OR isStarred = 1)
        ORDER BY date DESC
        LIMIT :limit
        """
    )
    suspend fun queryForGistByFeedId(
        accountId: Int,
        feedId: String,
        unreadOnly: Boolean,
        starredOnly: Boolean,
        limit: Int,
    ): List<ArticleWithFeed>

    /** Every unread article's title with its feed and group, as they change (watched counts at home). */
    @Query(
        """
        SELECT a.feedId AS feedId, f.groupId AS groupId, a.title AS title FROM article AS a
        LEFT JOIN feed AS f ON a.feedId = f.id
        WHERE a.accountId = :accountId AND a.isUnread = 1
        """
    )
    fun unreadTitles(accountId: Int): Flow<List<UnreadTitle>>

    /** Which of [ids] are still articles (for the tidy-up of Brief You's own notes). */
    @Query("SELECT id FROM article WHERE id IN (:ids)")
    suspend fun existingIds(ids: List<String>): List<String>

    /** Every feed's id, in every account (for the tidy-up of custom icons). */
    @Query("SELECT id FROM feed")
    suspend fun allFeedIds(): List<String>

    /** Every feed's address, in every account (for the tidy-up of noted feed pictures). */
    @Query("SELECT url FROM feed")
    suspend fun allFeedUrls(): List<String>

    /** Every group's id, in every account (for the tidy-up of group icons). */
    @Query("SELECT id FROM `group`")
    suspend fun allGroupIds(): List<String>

    /** Every account's id (for the tidy-up of what deleted accounts left). */
    @Query("SELECT id FROM account")
    suspend fun allAccountIds(): List<Int>

    /** An account's article ids (for the tidy-up of saved full-text pages). */
    @Query("SELECT id FROM article WHERE accountId = :accountId")
    suspend fun articleIds(accountId: Int): List<String>

    /** Forgets cleared articles' links of a local feed (see ArchivedLinks). */
    @Query("DELETE FROM archived_article WHERE feedId = :feedId AND link IN (:links)")
    suspend fun forgetArchivedLinks(feedId: String, links: List<String>)

    /**
     * Forgets the cleared articles' links of accounts that aren't local: only local feeds read
     * them (FreshRSS, Google Reader and the others never add an article twice).
     */
    @Query(
        "DELETE FROM archived_article WHERE feedId IN " +
            "(SELECT f.id FROM feed AS f JOIN account AS a ON f.accountId = a.id WHERE a.type != 1)"
    )
    suspend fun forgetArchivedLinksNotLocal()
}

/** An unread article's title and where it is. */
data class UnreadTitle(val feedId: String, val groupId: String?, val title: String)

@Module
@InstallIn(SingletonComponent::class)
object BriefDataModule {
    @Provides
    fun provideBriefArticleDao(androidDatabase: AndroidDatabase): BriefArticleDao =
        androidDatabase.briefArticleDao()

}

/** Lede: an article's id and link. */
data class ArticleLink(val id: String, val link: String)
