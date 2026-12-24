package me.ash.reader.brief.feeds

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Lede (audit, 24 Dec, TEST-01): a setting that is chosen is still chosen after the app starts again. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class TopCardSettingTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    /** What a fresh start of the app does: forget what is in memory and read the file again. */
    private fun restart() {
        TopCard::class.java.getDeclaredField("ready").apply { isAccessible = true }.setBoolean(null, false)
        TopCard.init(context)
    }

    private val file get() = context.getSharedPreferences("lede_top_card", Context.MODE_PRIVATE)

    @Test fun choosingALook_writesItDown() {
        TopCardLook.entries.forEach { look ->
            TopCard.set(context, look)
            assertEquals(look, TopCard.look)
            assertEquals(look.name, file.getString("look", null))
        }
    }

    @Test fun everyLook_isReadBackAfterARestart() {
        TopCardLook.entries.forEach { look ->
            TopCard.set(context, TopCardLook.entries.first { it != look }) // what is in memory differs from the file below
            file.edit().putString("look", look.name).commit()
            restart()
            assertEquals(look, TopCard.look)
        }
    }

    @Test fun aNameFromANewerOrBrokenFile_fallsBackToLedeArt_insteadOfCrashing() {
        file.edit().putString("look", "NoSuchLook").commit()
        restart()
        assertEquals(TopCardLook.Art, TopCard.look)
    }
}
