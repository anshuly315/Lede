package me.ash.reader.brief.backup

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Lede (owner, 24 Dec: "lede backup can carry the looks"): what goes into `lede_settings.json` and what comes
 * back. The looks travel; a secrets file never does, in either direction, whatever the file says.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class LedeSettingsBackupTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private fun prefs(file: String) = context.getSharedPreferences(file, Context.MODE_PRIVATE)

    @Test fun theLooks_goOutAndComeBack_withTheirTypes() {
        prefs("lede_top_card").edit().putString("look", "Numbers").commit()
        prefs("lede_feeds_layout").edit().putString("layout", "Grid").putBoolean("rowIcons", false).commit()
        prefs("lede_feed_density").edit().putInt("level", 3).commit()
        prefs("lede_glass_piece").edit().putFloat("glow_size", 1.5f).commit()
        val file = LedeSettingsBackup.export(context)
        listOf("lede_top_card", "lede_feeds_layout", "lede_feed_density", "lede_glass_piece").forEach { prefs(it).edit().clear().commit() }
        LedeSettingsBackup.restore(context, file)
        assertEquals("Numbers", prefs("lede_top_card").getString("look", null))
        assertEquals("Grid", prefs("lede_feeds_layout").getString("layout", null))
        assertFalse(prefs("lede_feeds_layout").getBoolean("rowIcons", true))
        assertEquals(3, prefs("lede_feed_density").getInt("level", 0))
        assertEquals(1.5f, prefs("lede_glass_piece").getFloat("glow_size", 0f), 0.0001f)
    }

    @Test fun aListOfText_goesOutAndComesBack() {
        prefs("lede_buttons").edit().putStringSet("hidden", setOf("share", "translate")).commit()
        val file = LedeSettingsBackup.export(context)
        prefs("lede_buttons").edit().clear().commit()
        LedeSettingsBackup.restore(context, file)
        assertEquals(setOf("share", "translate"), prefs("lede_buttons").getStringSet("hidden", null))
    }

    @Test fun aKindOfValueThisVersionDoesNotKnow_isSkipped_notAnError() {
        val file = JSONObject().put("lede_top_card", JSONObject()
            .put("look", JSONObject().put("t", "s").put("v", "Numbers"))
            .put("later", JSONObject().put("t", "zz").put("v", "from a newer Lede")))
        prefs("lede_top_card").edit().clear().commit()
        LedeSettingsBackup.restore(context, file.toString())
        assertEquals("Numbers", prefs("lede_top_card").getString("look", null))
        assertFalse(prefs("lede_top_card").contains("later"))
    }

    @Test fun aSecretsFile_isNeverWritten_andNeverReadBack() {
        SettingsFiles.secret.forEach { prefs(it).edit().putString("key", "do-not-leak").commit() }
        val file = LedeSettingsBackup.export(context)
        assertFalse(file.contains("do-not-leak"))
        SettingsFiles.secret.forEach { assertFalse(JSONObject(file).has(it)) }
        // A file made by hand (or by a newer version) that names a secrets file: it is not written here.
        val planted = JSONObject().put("brief_online_ai", JSONObject().put("key", JSONObject().put("t", "s").put("v", "planted")))
        prefs("brief_online_ai").edit().clear().commit()
        LedeSettingsBackup.restore(context, planted.toString())
        assertEquals(null, prefs("brief_online_ai").getString("key", null))
    }

    @Test fun whatBelongsToThisPhone_staysOut_evenInsideALookFile() {
        prefs("lede_opening").edit().putString("kind", "Style").putInt("eink_edition", 41).putInt("eink_topics", 6).commit()
        prefs("new_since_refresh").edit().putInt("1", 12).commit()
        val root = JSONObject(LedeSettingsBackup.export(context))
        assertTrue(root.getJSONObject("lede_opening").has("kind"))
        assertFalse(root.getJSONObject("lede_opening").has("eink_edition"))
        assertFalse(root.getJSONObject("lede_opening").has("eink_topics"))
        assertFalse(root.has("new_since_refresh"))
    }
}
