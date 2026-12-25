package me.ash.reader.brief.update

import com.google.gson.Gson
import java.io.File
import me.ash.reader.domain.model.general.Version
import me.ash.reader.domain.model.general.toVersion
import me.ash.reader.infrastructure.net.LatestRelease
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Lede (owner, 25 Dec: "push on GitHub so I can update from phone only"): the phone sees a newer build as newer. */
class PublishedUpdateTest {
    private val none = Version()
    private val repo: File = listOf(File("."), File("..")).first { File(it, "tools/upload.sh").isFile }

    @Test fun aBuildTypesEnding_doesNotHideTheNumber() {
        assertEquals("1.1.0.2071", "1.1.0.2071-nightly".toVersion().toString())
        assertEquals("1.1.2", "1.1.2-dev".toVersion().toString())
        assertEquals("1.1.0", "1.1.0-nightly".toVersion().toString())
        assertEquals("0.0.0", "nightly".toVersion().toString())
        assertEquals("0.0.0", null.toVersion().toString())
    }

    @Test fun aNewerBuildIsOffered_theSameOneIsNot() {
        assertTrue("1.1.0.2071".toVersion().whetherNeedUpdate("1.1.0-nightly".toVersion(), none))
        assertTrue("1.1.0.2072".toVersion().whetherNeedUpdate("1.1.0.2071-nightly".toVersion(), none))
        assertFalse("1.1.0.2072".toVersion().whetherNeedUpdate("1.1.0.2072-nightly".toVersion(), none))
        assertFalse("1.1.0.2071".toVersion().whetherNeedUpdate("1.1.0.2072-nightly".toVersion(), none))
        assertFalse("1.1.0.2072".toVersion().whetherNeedUpdate("1.1.0.2071-nightly".toVersion(), "1.1.0.2072".toVersion())) // "Skip this version"
    }

    @Test fun whatUploadWrites_isWhatTheCheckReads() {
        val release = Gson().fromJson(
            """{"html_url":"https://example.org","tag_name":"1.1.0.2072","name":"Lede Nightly 1.1.0.2072","draft":false,"prerelease":false,
               "published_at":"2026-12-25T05:00:00Z","body":"- Text","assets":[{"name":"Lede-1.1.0.2072.apk","size":37916275,
               "browser_download_url":"https://example.org/Lede-1.1.0.2072.apk"}]}""", LatestRelease::class.java)
        assertTrue(release.tag_name.toVersion().whetherNeedUpdate("1.1.0.2071-nightly".toVersion(), none))
        assertEquals(37916275, release.assets!!.single().size)
        val script = File(repo, "tools/upload.sh").readText()
        for (field in listOf("tag_name", "body", "published_at", "assets", "size", "browser_download_url")) assertTrue(field, "$field=" in script)
    }

    /** The old address was the release tagged "nightly": its tag holds no version, so no update was ever offered. */
    @Test fun theNightlyAsksWhereBuildsArePut() {
        val values = File(repo, "app/src/nightly/res/values/nightly.xml").readText()
        assertTrue("raw.githubusercontent.com/anshuly315/Lede-releases/builds/release.json" in values)
        val script = File(repo, "tools/upload.sh").readText()
        assertTrue("repo=anshuly315/Lede-releases" in script && "\"release.json\"" in script && "--force" in script && " builds" in script)
        assertTrue("CI_BUILD_NUMBER" in File(repo, "tools/publish.sh").readText())
    }
}
