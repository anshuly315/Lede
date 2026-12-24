package me.ash.reader.brief.screens

import android.content.ActivityNotFoundException
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import me.ash.reader.brief.ui.openOrSay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowToast

/**
 * Lede (owner, 24 Dec, pick 18): a tap that opens something outside Lede says so when nothing on the phone takes it.
 * A phone with a browser never shows this, so it is checked here.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class OpenOrSayTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Test fun nothingToOpenIt_saysSo() {
        context.openOrSay { throw ActivityNotFoundException("No Activity found to handle Intent") }
        assertEquals("Nothing on this phone could open that.", ShadowToast.getTextOfLatestToast())
    }

    @Test fun opened_saysNothing() {
        var opened = 0
        context.openOrSay { opened++ }
        assertEquals(1, opened)
        assertNull(ShadowToast.getLatestToast())
    }
}
