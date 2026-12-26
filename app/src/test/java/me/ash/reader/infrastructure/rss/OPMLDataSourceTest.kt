package me.ash.reader.infrastructure.rss

import android.content.Context
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.runBlocking
import me.ash.reader.domain.model.group.Group
import me.ash.reader.domain.model.group.GroupWithFeed
import org.junit.Assert
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.junit.MockitoJUnitRunner
import org.mockito.kotlin.mock

internal const val OPML_TEMPLATE: String = """
<opml version="1.0">
    <head>
        <title>Import OPML Unit Test👿</title>
    </head>
     <body>
        {{var}}
    </body>
</opml>
"""

@RunWith(MockitoJUnitRunner::class)
class OPMLDataSourceTest {

    @Mock
    private lateinit var mockContext: Context

    @Mock
    private lateinit var mockIODispatcher: CoroutineDispatcher

    private lateinit var opmlDataSource: OPMLDataSource

    private val defaultGroup = Group(id = "1", name = "Default", accountId = 1)

    private lateinit var mockObject: OPMLDataSourceTest

    @Before
    fun setUp() {
        mockContext = mock<Context> { }
        mockIODispatcher = mock<CoroutineDispatcher> {}
        opmlDataSource = OPMLDataSource(mockContext, mockIODispatcher)
    }

    private fun fill(value: String): String = OPML_TEMPLATE.replace("{{var}}", value)

    private fun parse(opml: String): List<GroupWithFeed> = runBlocking {
        opmlDataSource.parseFileInputStream(
            inputStream = opml.byteInputStream(Charsets.UTF_8),
            defaultGroup = defaultGroup,
            targetAccountId = 1
        )
    }

    @Test
    fun testEmptyTitle() {
        val opml = fill("""
            <outline text="Blogs" title="Blogs">
                <outline type="rss" xmlUrl="https://ash7.io/index.xml" htmlUrl="https://ash7.io"/>
            </outline>
        """)
        val result = parse(opml)
        Assert.assertEquals(2, result.size)
        Assert.assertEquals("Default", result[0].group.name)
        Assert.assertEquals(0, result[0].feeds.size)
        Assert.assertEquals("Blogs", result[1].group.name)
        Assert.assertEquals(1, result[1].feeds.size)
        Assert.assertEquals("ash7.io", result[1].feeds[0].name)
        Assert.assertEquals("https://ash7.io/index.xml", result[1].feeds[0].url)
    }

    @Test
    fun testTopLevelFeedUsesDefaultGroup() {
        val opml = fill("""
            <outline type="rss" text="Loose Feed" xmlUrl="https://loose.example/feed.xml"/>
        """)
        val result = parse(opml)
        Assert.assertEquals(1, result.size)
        Assert.assertEquals(defaultGroup.id, result[0].feeds[0].groupId)
        Assert.assertEquals("Loose Feed", result[0].feeds[0].name)
    }

    /** Lede (audit, 26 Dec, F05): the inner folder's feeds were left out, and nothing said so. */
    @Test
    fun aFolderInsideAFolder_bringsItsFeeds_asAFolderNamedAfterBoth() {
        val result = parse(fill("""
            <outline text="News">
                <outline type="rss" text="World" xmlUrl="https://world.example/feed.xml"/>
                <outline text="Europe">
                    <outline type="rss" text="Paris" xmlUrl="https://paris.example/feed.xml"/>
                    <outline text="North">
                        <outline type="rss" text="Oslo" xmlUrl="https://oslo.example/feed.xml"/>
                    </outline>
                </outline>
                <outline type="rss" text="Science" xmlUrl="https://science.example/feed.xml"/>
            </outline>
        """))
        val folders = result.associate { it.group.name to it.feeds.map { f -> f.name } }
        Assert.assertEquals(
            mapOf(
                "Default" to emptyList(),
                "News" to listOf("World", "Science"),
                "News / Europe" to listOf("Paris"),
                "News / Europe / North" to listOf("Oslo"),
            ),
            folders,
        )
        result.forEach { g -> g.feeds.forEach { Assert.assertEquals(g.group.id, it.groupId) } }
    }

    /** Lede (audit, 26 Dec, F21): Lede's own backup writes the default folder where it stands; its feeds landed in the folder before it. */
    @Test
    fun theDefaultFoldersFeeds_stayInIt_whenItIsNotTheFirstInTheFile() {
        val result = parse(fill("""
            <outline text="Blogs">
                <outline type="rss" text="A blog" xmlUrl="https://blog.example/feed.xml"/>
            </outline>
            <outline text="Default" isDefault="true">
                <outline type="rss" text="Loose" xmlUrl="https://loose.example/feed.xml"/>
            </outline>
        """))
        Assert.assertEquals(listOf("Default", "Blogs"), result.map { it.group.name })
        Assert.assertEquals(listOf("Loose"), result[0].feeds.map { it.name })
        Assert.assertEquals(listOf("A blog"), result[1].feeds.map { it.name })
    }

    @Test
    fun testReadYouAttributesAndFallbackName() {
        val opml = fill("""
            <outline text="Blogs" title="Blogs">
                <outline type="rss" xmlUrl="https://ash7.io/index.xml"
                    isNotification="true" isFullContent="true" isBrowser="true"/>
            </outline>
        """)
        val feed = parse(opml)[1].feeds[0]
        Assert.assertEquals("ash7.io", feed.name)
        Assert.assertTrue(feed.isNotification)
        Assert.assertTrue(feed.isFullContent)
        Assert.assertTrue(feed.isBrowser)
    }
}
