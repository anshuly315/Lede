package me.ash.reader.brief.looks

import android.content.Context
import androidx.core.content.edit
import androidx.test.core.app.ApplicationProvider
import me.ash.reader.brief.backup.ledePrefs
import me.ash.reader.brief.ui.style.BriefLook
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Lede (owner, 25 Dec): pinching the list to resize it is off to start with, in every look. The switch
 * ("Pinch to resize the list", List defaults) still turns it on, and whatever was stored is kept as it is.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class PinchDefaultTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private fun prefs() = context.ledePrefs("brief_look")
    private fun look(design: DesignStyle, paper: Boolean = false) { BriefStyle.setPaper(context, paper); BriefStyle.setDesign(context, design) }
    private fun fresh(write: android.content.SharedPreferences.Editor.() -> Unit = {}) {
        prefs().edit(commit = true) { clear(); write() }
        BriefLook.reload(context)
    }

    @Before fun start() { look(DesignStyle.Expressive); fresh() }
    @After fun end() { look(DesignStyle.Expressive); fresh() }

    @Test fun aNewInstall_startsWithPinchOff_inEveryLook() {
        assertFalse("nothing is stored on a new install", prefs().contains("pinchResize"))
        look(DesignStyle.Expressive); assertFalse("Expressive", BriefLook.pinchResize)
        look(DesignStyle.Classic); assertFalse("Classic", BriefLook.pinchResize)
        look(DesignStyle.Classic, paper = true); assertFalse("E-ink", BriefLook.pinchResize)
    }

    @Test fun aStoredOn_isKept() {
        fresh { putBoolean("pinchResize", true) }
        assertTrue(BriefLook.pinchResize)
        look(DesignStyle.Classic); assertTrue("changing the look does not drop it", BriefLook.pinchResize)
        look(DesignStyle.Classic, paper = true); assertTrue(BriefLook.pinchResize)
    }

    @Test fun aStoredOff_isKept() {
        fresh { putBoolean("pinchResize", false) }
        assertFalse(BriefLook.pinchResize)
    }

    @Test fun theSwitch_isRemembered_bothWays() {
        BriefLook.setPinchResize(context, true)
        assertTrue("stored", prefs().getBoolean("pinchResize", false))
        BriefLook.reload(context)
        assertTrue("on after the app starts again", BriefLook.pinchResize)
        BriefLook.setPinchResize(context, false)
        BriefLook.reload(context)
        assertFalse("off after the app starts again", BriefLook.pinchResize)
    }
}
