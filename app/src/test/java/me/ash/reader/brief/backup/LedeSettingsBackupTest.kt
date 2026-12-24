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

    @Test fun aNumberJsonCannotHold_isLeftOut_andTheRestStillGoes() {
        prefs("lede_glass_piece").edit().putFloat("glow_size", Float.NaN).putFloat("edge", Float.POSITIVE_INFINITY).putFloat("tint", 0.25f).commit()
        // Why it matters: this is what the export did with every value, and JSON refuses such a number outright.
        assertTrue(runCatching { JSONObject().put("v", Float.NaN) }.isFailure)
        val root = JSONObject(LedeSettingsBackup.export(context))
        assertFalse(root.getJSONObject("lede_glass_piece").has("glow_size"))
        assertFalse(root.getJSONObject("lede_glass_piece").has("edge"))
        assertTrue(root.getJSONObject("lede_glass_piece").has("tint"))
    }

    @Test fun aValueOfAnotherKind_neverReplacesTheOneThatIsThere() {
        // The app reads "level" as a number. Text written over it would stop the app the next time it read it.
        prefs("lede_feed_density").edit().clear().putInt("level", 2).commit()
        val file = JSONObject().put("lede_feed_density", JSONObject()
            .put("level", JSONObject().put("t", "s").put("v", "three"))
            .put("other", JSONObject().put("t", "i").put("v", 5)))
        LedeSettingsBackup.restore(context, file.toString())
        assertEquals(2, prefs("lede_feed_density").getInt("level", 0))
        assertEquals(5, prefs("lede_feed_density").getInt("other", 0))
    }

    @Test fun aBrokenEntry_isSkipped_andTheOthersStillComeBack() {
        prefs("lede_top_card").edit().clear().commit()
        val file = JSONObject().put("lede_top_card", JSONObject()
            .put("broken", "not an entry")
            .put("wrong", JSONObject().put("t", "i").put("v", "words"))
            .put("empty", JSONObject().put("t", "s"))
            .put("look", JSONObject().put("t", "s").put("v", "Numbers")))
        // Why it matters: each of these reads is what the restore did before, and each one stops with an error.
        assertTrue(runCatching { file.getJSONObject("lede_top_card").getJSONObject("broken") }.isFailure)
        assertTrue(runCatching { file.getJSONObject("lede_top_card").getJSONObject("wrong").getInt("v") }.isFailure)
        assertTrue(runCatching { file.getJSONObject("lede_top_card").getJSONObject("empty").getString("v") }.isFailure)
        LedeSettingsBackup.restore(context, file.toString())
        assertEquals("Numbers", prefs("lede_top_card").getString("look", null))
        assertFalse(prefs("lede_top_card").contains("wrong"))
        assertFalse(prefs("lede_top_card").contains("empty"))
    }

    @Test fun afterARestoreThatBroughtSettings_theMessageSaysToReopen() {
        val both = restoreMessage(context, BackupService.RestoreResult(listOf(BackupService.Part.Settings), emptyList()))
        assertTrue(both, "reopen" in both)
        val feedsOnly = restoreMessage(context, BackupService.RestoreResult(listOf(BackupService.Part.Subscriptions), emptyList()))
        assertFalse(feedsOnly, "reopen" in feedsOnly)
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

    // Lede (owner, 24 Dec: "Exact, with a switch"): "Replace my current looks" in the restore dialog.

    @Test fun replaceLooks_putsBackALookChangedHere_thatTheBackupLeftAtItsDefault() {
        listOf("lede_top_card", "lede_feeds_layout").forEach { prefs(it).edit().clear().commit() }
        prefs("lede_top_card").edit().putString("look", "Numbers").commit()
        val file = LedeSettingsBackup.export(context) // the feeds layout: nothing changed, so nothing written
        prefs("lede_feeds_layout").edit().putString("layout", "Grid").commit() // changed here after the backup
        prefs("lede_top_card").edit().putString("look", "Greeting").putBoolean("extra", true).commit()

        LedeSettingsBackup.restore(context, file) // the switch off: added to what is here, as before
        assertEquals("Grid", prefs("lede_feeds_layout").getString("layout", null))
        assertTrue(prefs("lede_top_card").contains("extra"))
        assertEquals("Numbers", prefs("lede_top_card").getString("look", null))

        LedeSettingsBackup.restore(context, file, replaceLooks = true)
        assertFalse(prefs("lede_feeds_layout").contains("layout"))
        assertFalse(prefs("lede_top_card").contains("extra"))
        assertEquals("Numbers", prefs("lede_top_card").getString("look", null))
    }

    @Test fun replaceLooks_leavesWhatIsNotALook_andThisPhonesOwnCounters() {
        listOf("lede_ai_actions", "lede_switches", "lede_opening").forEach { prefs(it).edit().clear().commit() }
        val file = LedeSettingsBackup.export(context)
        prefs("lede_ai_actions").edit().putString("custom", "made after the backup").commit()
        prefs("lede_switches").edit().putBoolean("prepare_ai", false).commit()
        prefs("lede_opening").edit().putInt("eink_edition", 17).putString("kind", "Style").commit()
        LedeSettingsBackup.restore(context, file, replaceLooks = true)
        assertEquals("made after the backup", prefs("lede_ai_actions").getString("custom", null))
        assertFalse(prefs("lede_switches").getBoolean("prepare_ai", true))
        assertEquals(17, prefs("lede_opening").getInt("eink_edition", 0)) // this phone's own counter
        assertFalse(prefs("lede_opening").contains("kind"))               // a look: back at Lede's own
    }

    @Test fun aBackupThatDoesNotSayWhatItCovers_isOnlyEverAddedToWhatIsHere() {
        prefs("lede_feeds_layout").edit().clear().putString("layout", "Grid").commit()
        val older = JSONObject().put("lede_top_card", JSONObject().put("look", JSONObject().put("t", "s").put("v", "Numbers")))
        assertFalse(LedeSettingsBackup.canReplaceLooks(older.toString()))
        assertFalse(LedeSettingsBackup.canReplaceLooks("not a backup"))
        assertTrue(LedeSettingsBackup.canReplaceLooks(LedeSettingsBackup.export(context)))
        LedeSettingsBackup.restore(context, older.toString(), replaceLooks = true)
        assertEquals("Grid", prefs("lede_feeds_layout").getString("layout", null))
        assertEquals("Numbers", prefs("lede_top_card").getString("look", null))
    }

    @Test fun replaceLooks_keepsAValueWhoseEntryInTheBackupCannotBeTrusted() {
        prefs("lede_feed_density").edit().clear().putInt("level", 3).commit()
        prefs("lede_top_card").edit().clear().putString("look", "Numbers").commit()
        val file = JSONObject(LedeSettingsBackup.export(context))
        file.put("lede_feed_density", JSONObject().put("level", JSONObject().put("t", "s").put("v", "three"))) // text where a number is kept
        file.put("lede_top_card", "not a set of values")
        LedeSettingsBackup.restore(context, file.toString(), replaceLooks = true)
        assertEquals(3, prefs("lede_feed_density").getInt("level", 0))
        assertEquals("Numbers", prefs("lede_top_card").getString("look", null))
    }

    @Test fun theBackupSaysWhatItCovers_underANameNoSettingsFileHas() {
        val covers = JSONObject(LedeSettingsBackup.export(context)).getJSONArray("_covers")
        assertEquals(SettingsFiles.inBackup.toSet(), (0 until covers.length()).map { covers.getString(it) }.toSet())
        assertFalse("_covers" in SettingsFiles.all) // so a Lede from before this reads past it
    }
}
