package me.ash.reader.brief.readaloud

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Lede (audit, 25 Dec): the first story read by a Lede voice after a start was silent, because loading the voice stopped
 * the reading that had asked for it. The native engine can't run here, so [PiperEngine.open] stands in for it.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class VoiceLoadTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val usual = PiperEngine.open

    @After fun putBack() { PiperEngine.stop(); PiperEngine.open = usual }

    private fun read(onError: () -> Unit = {}, onCut: () -> Unit = {}) = PiperEngine.speak(
        context, PiperVoices.all.first(), listOf(0 to "One sentence."), 1f, { _, _ -> }, {}, onError, onCut,
    )

    @Test fun loadingAVoice_doesNotStopTheReadingThatNeedsIt() {
        val told = CountDownLatch(1)
        var going = false
        PiperEngine.open = {
            Thread.sleep(200) // the reading has been put down as the current one by now
            going = PiperEngine.speaking
            error("no engine in a test")
        }
        read(onError = { told.countDown() })
        assertTrue("the voice was never opened", told.await(20, TimeUnit.SECONDS))
        assertTrue("the reading was stopped by its own voice loading", going)
    }

    @Test fun aReadingCutOffByAnotherVoice_saysSo() {
        val opening = CountDownLatch(1)
        val goOn = CountDownLatch(1)
        val cut = CountDownLatch(1)
        PiperEngine.open = { opening.countDown(); goOn.await(20, TimeUnit.SECONDS); error("no engine in a test") }
        read(onCut = { cut.countDown() })
        assertTrue(opening.await(20, TimeUnit.SECONDS))
        PiperEngine.stop()
        assertFalse(PiperEngine.speaking)
        goOn.countDown()
        assertTrue("nobody was told that the reading ended", cut.await(20, TimeUnit.SECONDS))
    }
}
