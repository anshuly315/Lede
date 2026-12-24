package me.ash.reader.brief.splash

import androidx.compose.ui.graphics.Color
import me.ash.reader.brief.looks.EinkEdition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Lede (review, 24 Dec): two rules of the E-ink openings that a recording on one phone at noon cannot show.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class EinkOpeningRulesTest {
    @Test fun theFirstStepStartsOnTheColourTheLaunchPageReallyHad() {
        // A dark look: Lede's dark launch colour, on any phone. Recorded on the owner's vivo with dark paper: the
        // launch page was this dark blue; starting on vivo's near-black instead showed as a jump (r156).
        assertEquals(Color(0xFF0A1A3A), LaunchIcon.pageColour(lookIsDark = true, makerPaintedDark = true))
        assertEquals(Color(0xFF0A1A3A), LaunchIcon.pageColour(lookIsDark = true, makerPaintedDark = false))
        // A light look: Lede's light launch colour, or vivo's own dark page when that maker painted it at night.
        assertEquals(Color(0xFFF3F6FB), LaunchIcon.pageColour(lookIsDark = false, makerPaintedDark = false))
        assertEquals(LaunchIcon.MAKER_DARK, LaunchIcon.pageColour(lookIsDark = false, makerPaintedDark = true))
    }

    // Audit, 25 Dec, the owner's phone at night with a light look: the launch page was dark, and the app's own night
    // mode said "day" (Lede sets it from its look), so the guess never held and the page cut from dark to light.
    @Test fun aLightLookStartsOnTheDarkTheLaunchPageReallyHad_readOffTheLaunchView() {
        val vivoNight = 0xFF080C12.toInt()
        assertEquals(Color(vivoNight), LaunchIcon.darkStart(lookIsDark = false, seen = vivoNight, guessed = false))
        assertEquals("Lede's own light launch page: nothing to fade from", null, LaunchIcon.darkStart(lookIsDark = false, seen = 0xFFF3F6FB.toInt(), guessed = true))
        assertEquals("a dark look has Lede's dark page under it already", null, LaunchIcon.darkStart(lookIsDark = true, seen = vivoNight, guessed = true))
        assertEquals("no colour from the view: the old guess", LaunchIcon.MAKER_DARK, LaunchIcon.darkStart(lookIsDark = false, seen = null, guessed = true))
        assertEquals(null, LaunchIcon.darkStart(lookIsDark = false, seen = null, guessed = false))
        // E-ink's first step takes the colour that was seen, too, whatever the guess says.
        assertEquals(Color(vivoNight), LaunchIcon.pageColour(lookIsDark = false, makerPaintedDark = false, seen = vivoNight))
        assertEquals(Color(0xFFF3F6FB), LaunchIcon.pageColour(lookIsDark = false, makerPaintedDark = true, seen = 0xFFF3F6FB.toInt()))
    }

    @Test fun aLateFrame_holdsThePicture_itDoesNotLeapOverTheOnesBetween() {
        // The app drew nothing for half a second while starting: on paper that counts as 50 ms, so the grey step
        // and the first ink page (250 ms each) are still shown. Recorded on the phone: both were skipped before.
        assertEquals(50f, me.ash.reader.brief.looks.stepMs(530_000_000L, 50f), 0.001f)
        assertEquals(8.3f, me.ash.reader.brief.looks.stepMs(8_300_000L, 50f), 0.001f) // an ordinary frame: as it is
        // Without a limit (every other use): plain real time, as before.
        assertEquals(530f, me.ash.reader.brief.looks.stepMs(530_000_000L, Float.POSITIVE_INFINITY), 0.001f)
        assertEquals(0f, me.ash.reader.brief.looks.stepMs(-5L, 50f), 0.001f)
    }

    @Test fun theMastheadsRightBox_hasANumberOrIsNotThere() {
        val before = EinkEdition.topics
        try {
            EinkEdition.topics = 6
            assertEquals("6", EinkEdition.ears.second?.second)
            EinkEdition.topics = 0 // nothing new in any folder: no "News in 0 of your topics"
            assertNull(EinkEdition.ears.second)
            EinkEdition.topics = null // not counted yet
            assertNull(EinkEdition.ears.second)
            EinkEdition.topics = 1
            assertNotNull(EinkEdition.ears.second)
        } finally { EinkEdition.topics = before }
    }
}
