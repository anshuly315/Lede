package me.ash.reader.brief.screens

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.window.Dialog
import me.ash.reader.brief.motion.LedeToast
import me.ash.reader.brief.motion.LedeToastCard
import me.ash.reader.brief.motion.LedeToastHost
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Lede (audit, 25 Dec): a page that is a window of its own (Add feeds) shows Lede's messages itself; the app's are behind it. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class ToastInWindowTest {
    @get:Rule val rule = createComposeRule()

    @Test fun aMessageShows_inTheWindowOnTop() {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            LedeToastHost()
            Dialog(onDismissRequest = {}) { Text("Add Feed"); LedeToastCard() }
        }
        rule.runOnUiThread { assertTrue(LedeToast.show("Couldn't follow this", long = false)) }
        rule.mainClock.advanceTimeBy(1_000)
        rule.onNode(hasText("Couldn't follow this") and hasAnyAncestor(isDialog())).assertIsDisplayed()
    }
}
