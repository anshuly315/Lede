package me.ash.reader.brief.screens

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import me.ash.reader.brief.readaloud.TextToSpeechManager.State
import me.ash.reader.brief.reading.BottomBar
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Lede (audit, 25 Dec): the headphones in the article bar only ever started a story again; now they pause it and go on. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class ReadAloudBarTest {
    @get:Rule val rule = createComposeRule()

    private var reading by mutableStateOf<State>(State.Idle)
    private val said = mutableListOf<String>()

    private fun bar() = rule.setContent {
        BottomBar(
            isShow = true, isUnread = false, isStarred = false, isNextArticleAvailable = true, isFullContent = false,
            isBoldCharacters = false,
            onReadAloud = { said += "tap" }, readAloudState = { reading },
            onReadAloudStop = { said += "stop" }, onReadAloudSpeed = { said += "speed" },
        )
    }

    private fun now(state: State) {
        rule.runOnUiThread { reading = state; Snapshot.sendApplyNotifications() }
        rule.mainClock.advanceTimeBy(1_000)
    }

    @Test fun theHeadphonesBecomePauseAndPlay() {
        rule.mainClock.autoAdvance = false // the ring moves for as long as it reads
        bar()
        rule.mainClock.advanceTimeBy(1_000)
        rule.onNodeWithContentDescription("Read aloud").assertIsDisplayed().performClick()

        now(State.Reading(30, 100))
        rule.onNodeWithContentDescription("Read aloud").assertDoesNotExist()
        rule.onNodeWithContentDescription("Pause").assertIsDisplayed().performClick()
        rule.onNodeWithContentDescription("Pause").performTouchInput { longClick() }
        rule.mainClock.advanceTimeBy(1_000)

        now(State.Paused(30, 100))
        rule.onNodeWithContentDescription("Play").assertIsDisplayed().performTouchInput { longClick() }
        rule.mainClock.advanceTimeBy(1_000)

        now(State.Idle)
        rule.onNodeWithContentDescription("Read aloud").assertIsDisplayed()
        assertEquals(listOf("tap", "tap", "speed", "stop"), said)
    }
}
