package me.ash.reader.brief.ui

import android.content.Context
import android.os.Looper
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import me.ash.reader.brief.backup.SettingsFiles
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle
import me.ash.reader.brief.ui.style.LookReset
import me.ash.reader.ui.ext.DataStoreKey
import me.ash.reader.ui.ext.dataStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * Lede (owner, 26 Dec: "a button to get back default settings of the particular style back to how it is when its freshly
 * installed"): what goes back, what stays, and that Undo brings every value back.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class LookResetTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private fun prefs(file: String) = context.getSharedPreferences(file, Context.MODE_PRIVATE)

    /** Runs [block] on the app's main thread, as the button does. */
    private fun <T : Any> main(block: suspend () -> T): T {
        var out: Result<T>? = null
        CoroutineScope(Dispatchers.Main).launch { out = runCatching { block() } }
        val until = System.currentTimeMillis() + 30_000
        while (out == null && System.currentTimeMillis() < until) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(4) }
        return (out ?: error("it never ended")).getOrThrow()
    }

    /**
     * The app's objects live on from one test class to the next, but the main thread's queue does not: a list change another
     * class had started waits for ever for its turn there and keeps the lock. In the app the queue never goes away.
     */
    private fun freeTheLock() {
        val lock = BriefStyle::class.java.getDeclaredField("fontSwitch").apply { isAccessible = true }.get(BriefStyle) as Mutex
        if (lock.isLocked) lock.unlock()
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T : Any> key(name: String) = DataStoreKey.keys.getValue(name).key as Preferences.Key<T>
    private fun store(): Map<String, Any> = main { context.dataStore.data.first().asMap().mapKeys { it.key.name } }

    @Test fun everyLookFile_isInExactlyOneOfTheThreeLists() {
        val three = listOf(LookReset.emptied, LookReset.sorted, LookReset.left)
        assertEquals("a file in two lists", three.sumOf { it.size }, three.flatten().toSet().size)
        assertEquals("decide for a new look file whether the reset empties it, sorts it or leaves it", SettingsFiles.looks.toSet(), three.flatten().toSet())
    }

    @Test fun whatAStyleKeepsForItself_staysWhenAnotherIsReset() {
        for ((look, others) in mapOf("Classic" to listOf("Expressive", "Eink"), "Expressive" to listOf("Classic", "Eink"), "Eink" to listOf("Classic", "Expressive"))) {
            for (o in others) {
                assertTrue(LookReset.stays("brief_style", "list_desc_$o", look))
                assertTrue(LookReset.stays("brief_style", "font_app_$o", look))
                assertTrue(LookReset.stays("brief_look", "mode_${o.lowercase()}", look))
                assertTrue(LookReset.stays("lede_tab_marks", "${o.lowercase()}.Underline", look))
            }
            assertFalse(LookReset.stays("brief_style", "list_desc_$look", look))
            assertFalse(LookReset.stays("brief_style", "font_reading_$look", look))
            assertFalse(LookReset.stays("brief_look", "mode_${look.lowercase()}", look))
            assertFalse(LookReset.stays("lede_tab_marks", "${look.lowercase()}.Underline", look))
            assertTrue("the style itself", LookReset.stays("brief_style", "design", look) && LookReset.stays("brief_style", "paper", look))
        }
    }

    @Test fun expressiveGoesBackToItsOwnLook_andUndoBringsEverythingBack() {
        freeTheLock()
        // Its own things, the others' things, and things that are not about looks.
        prefs("brief_style").edit().putBoolean("lists22Dec", true).putBoolean("lists23Dec", true).putString("design", "Expressive").putBoolean("paper", false)
            .putInt("font_app_Expressive", 3).putInt("font_app_Classic", 4).putInt("list_desc_Classic", 2).commit()
        prefs("brief_look").edit().putString("mode_expressive", "Cards").putString("mode_classic", "Compact").putFloat("corner", 0.4f).commit()
        prefs("lede_top_card").edit().putString("look", "Numbers").commit()
        prefs("lede_opening").edit().putString("kind", "Style").putInt("eink_edition", 41).commit()
        prefs("lede_colours").edit().putString("mine", "#112233").commit()
        prefs("lede_list_look").edit().putString("feed 1", "Cards").commit()
        prefs("lede_haptics").edit().putInt("level", 2).commit()
        main { context.dataStore.edit { it[key<Int>(DataStoreKey.themeIndex)] = 5; it[key<Int>(DataStoreKey.currentAccountId)] = 7; it[key<Int>(DataStoreKey.readingTextFontSize)] = 21 } }
        BriefStyle.readAgain(context)
        assertEquals(DesignStyle.Expressive, BriefStyle.design)
        val files = SettingsFiles.looks.associateWith { prefs(it).all.toMap() }
        val stored = store()

        val before = main { LookReset.toOwnLook(context) }

        assertFalse(prefs("lede_top_card").contains("look"))
        assertFalse(prefs("brief_style").contains("font_app_Expressive"))
        assertFalse(prefs("brief_look").contains("mode_expressive"))
        assertFalse(prefs("brief_look").contains("corner"))
        assertFalse(prefs("lede_opening").contains("kind"))
        assertEquals("Expressive", prefs("brief_style").getString("design", null))
        assertEquals(4, prefs("brief_style").getInt("font_app_Classic", 0))
        assertEquals(2, prefs("brief_style").getInt("list_desc_Classic", 0))
        assertEquals("Compact", prefs("brief_look").getString("mode_classic", null))
        assertEquals(41, prefs("lede_opening").getInt("eink_edition", 0))
        assertEquals("#112233", prefs("lede_colours").getString("mine", null))
        assertEquals("Cards", prefs("lede_list_look").getString("feed 1", null))
        assertEquals(2, prefs("lede_haptics").getInt("level", 0))
        val now = store()
        assertFalse(DataStoreKey.themeIndex in now)
        assertFalse(DataStoreKey.readingTextFontSize in now)
        assertEquals("the account is not a look", 7, now[DataStoreKey.currentAccountId])
        assertEquals(DesignStyle.Expressive, BriefStyle.design)

        main { LookReset.undo(context, before) }

        for ((file, was) in files) assertEquals(file, was, prefs(file).all.filterKeys { it in was })
        val again = store()
        for ((name, was) in stored) assertEquals(name, was, again[name])
    }
}
