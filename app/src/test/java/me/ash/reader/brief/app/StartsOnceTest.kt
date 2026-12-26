package me.ash.reader.brief.app

import android.content.Intent
import android.net.Uri
import me.ash.reader.infrastructure.android.LaunchAction
import me.ash.reader.infrastructure.android.fromRecents
import me.ash.reader.infrastructure.android.getLaunchAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Lede (audit, 26 Dec, F14): a shared address or an alert's story is opened once, not again when Android makes the screen anew. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class StartsOnceTest {
    private fun once(start: Intent, wanted: LaunchAction) {
        assertEquals(wanted, start.getLaunchAction())
        assertNull("done already", start.getLaunchAction())
    }

    @Test fun anAddressOpenedWithLede() = once(Intent(Intent.ACTION_VIEW, Uri.parse("https://blog.example/feed")), LaunchAction.Subscribe("https://blog.example/feed"))

    @Test fun anAddressSharedToLede() =
        once(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "https://blog.example"), LaunchAction.Subscribe("https://blog.example"))

    @Test fun anAlertsStory() =
        once(Intent().putExtra("article.id", "1\$a").putExtra("feed.id", "1\$f"), LaunchAction.OpenArticle("1\$a", "1\$f", null))

    @Test fun aStartWithNothingToDo() {
        assertNull(Intent(Intent.ACTION_MAIN).getLaunchAction())
        assertNull("a share with no words", Intent(Intent.ACTION_SEND).setType("text/plain").getLaunchAction())
    }

    @Test fun pickedFromTheRecentApps() {
        assertTrue(Intent(Intent.ACTION_VIEW).addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY).fromRecents())
        assertFalse(Intent(Intent.ACTION_VIEW).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).fromRecents())
    }
}
