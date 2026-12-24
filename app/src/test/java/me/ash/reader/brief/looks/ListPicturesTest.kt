package me.ash.reader.brief.looks

import android.content.Context
import androidx.core.content.edit
import androidx.test.core.app.ApplicationProvider
import me.ash.reader.brief.backup.ledePrefs
import me.ash.reader.brief.ui.WordCut
import me.ash.reader.brief.ui.style.BriefLook
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle
import me.ash.reader.brief.ui.style.ListMode
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Lede (owner, 24 Dec, "go ahead with your picks 80 and 92"): the list's pictures. Each look has its own start
 * (Classic: Magazine, 92 dp on the left; Expressive: Magazine, 80 dp on the right; E-ink: the newspaper list), a
 * pinch no longer takes the picture under 72 dp, and what the reader picked himself always wins.
 * Also the big list title's rule (same day): its size is held to what the longest word needs.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class ListPicturesTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private fun prefs() = context.ledePrefs("brief_look")
    private fun look(design: DesignStyle, paper: Boolean = false) { BriefStyle.setPaper(context, paper); BriefStyle.setDesign(context, design) }
    private fun fresh(write: android.content.SharedPreferences.Editor.() -> Unit = {}) {
        prefs().edit(commit = true) { clear(); write() }
        BriefLook.reload(context)
    }

    @Before fun start() { look(DesignStyle.Expressive); fresh() }
    @After fun end() { look(DesignStyle.Expressive); fresh() }

    @Test fun aNewInstall_startsEachLookItsOwnWay() {
        look(DesignStyle.Expressive)
        assertEquals(ListMode.Magazine, BriefLook.mode); assertEquals(80f, BriefLook.imageSize); assertFalse(BriefLook.imageLeft)
        look(DesignStyle.Classic)
        assertEquals(ListMode.Magazine, BriefLook.mode); assertEquals(92f, BriefLook.imageSize); assertTrue(BriefLook.imageLeft)
        assertEquals("Classic's own small corner", 8f, BriefLook.corner)
        look(DesignStyle.Classic, paper = true)
        assertEquals("E-ink keeps the newspaper list", ListMode.Text, BriefLook.mode)
    }

    @Test fun theNewspaperList_staysOneTapAway_andIsKept() {
        look(DesignStyle.Classic)
        BriefLook.setMode(context, ListMode.Text)
        BriefLook.reload(context)
        assertEquals(ListMode.Text, BriefLook.mode)
        look(DesignStyle.Expressive)
        assertEquals("a pick in Classic is Classic's alone", ListMode.Magazine, BriefLook.mode)
    }

    @Test fun whoPickedTheNewspaperListBefore_keepsIt() {
        fresh { putString("mode_classic", ListMode.Text.name); putBoolean("mode23Dec", true) }
        look(DesignStyle.Classic)
        assertEquals(ListMode.Text, BriefLook.mode)
    }

    @Test fun aSizeAPinchLeftTooSmall_isForgottenOnce() {
        fresh { putFloat("imageSize", 56.155f) } // the owner's phone, from a pinch
        look(DesignStyle.Expressive); assertEquals(80f, BriefLook.imageSize)
        look(DesignStyle.Classic); assertEquals(92f, BriefLook.imageSize)
        assertFalse(prefs().contains("imageSize"))
        assertTrue(prefs().getBoolean("image24Dec", false))
    }

    @Test fun theOldStart_writtenBackByAPinch_isNotAChoiceEither() {
        fresh { putFloat("imageSize", 80f) }
        look(DesignStyle.Classic); assertEquals(92f, BriefLook.imageSize)
    }

    @Test fun aSizeThatWasChosen_isKept_inEveryLook() {
        fresh { putFloat("imageSize", 104f) }
        look(DesignStyle.Expressive); assertEquals(104f, BriefLook.imageSize)
        look(DesignStyle.Classic); assertEquals(104f, BriefLook.imageSize)
    }

    @Test fun theCleanUp_runsOnce_aSmallSizePickedAfterwardsStays() {
        fresh()
        BriefLook.setImageSize(context, 60f) // the slider still goes down to 48
        BriefLook.reload(context)
        look(DesignStyle.Classic)
        assertEquals(60f, BriefLook.imageSize)
    }

    @Test fun theSide_followsTheLook_untilItIsPicked() {
        fresh { putBoolean("imageLeft", false) } // picked "right" before: Classic keeps it on the right
        look(DesignStyle.Classic); assertFalse(BriefLook.imageLeft)
        fresh()
        look(DesignStyle.Classic); assertTrue(BriefLook.imageLeft)
        BriefLook.setImageLeft(context, true)
        look(DesignStyle.Expressive); assertTrue("picked: now the same in every look", BriefLook.imageLeft)
    }

    @Test fun aPinch_neverTakesThePictureUnder72() {
        assertEquals(72f, BriefLook.pinchImage(0f)); assertEquals(110f, BriefLook.pinchImage(1f)); assertEquals(91f, BriefLook.pinchImage(0.5f))
        assertEquals(72f, BriefLook.pinchImage(-3f)); assertEquals(110f, BriefLook.pinchImage(9f))
        look(DesignStyle.Expressive)
        val magazine = BriefLook.pinchSteps().indexOf(ListMode.Magazine)
        BriefLook.setLevel(context, magazine + 0f)
        assertEquals(ListMode.Magazine, BriefLook.mode); assertEquals(72f, BriefLook.imageSize)
        assertEquals(magazine + 0f, BriefLook.level(), 0.001f)
    }

    @Test fun aPinchInTheTextList_doesNotFixThePictureSize() {
        look(DesignStyle.Classic)
        BriefLook.setLevel(context, BriefLook.pinchSteps().indexOf(ListMode.Text) + 0.5f)
        assertFalse("nothing about pictures was picked", prefs().contains("imageSize"))
        BriefLook.setMode(context, ListMode.Magazine)
        assertEquals(92f, BriefLook.imageSize)
    }

    @Test fun whatCountsAsNeverChosen() {
        assertTrue(BriefLook.staleImage(56.155f)); assertTrue(BriefLook.staleImage(71.9f)); assertTrue(BriefLook.staleImage(80f))
        assertFalse(BriefLook.staleImage(72f)); assertFalse(BriefLook.staleImage(92f)); assertFalse(BriefLook.staleImage(140f))
    }

    // The big list title: its largest size is what the longest word needs.
    @Test fun aTitleWhoseWordsFit_keepsItsSize() {
        assertEquals(36f, WordCut.wholeWordSize(max = 36f, floor = 20f, widestAtMax = 500f, width = 900f))
        assertEquals(36f, WordCut.wholeWordSize(36f, 20f, 900f, 900f))
    }

    @Test fun aLongWord_shrinksTheTitleUntilItFitsWhole() {
        val size = WordCut.wholeWordSize(max = 36f, floor = 20f, widestAtMax = 1200f, width = 900f)
        assertTrue("smaller than the full size: $size", size < 36f)
        assertTrue("the word now fits: ${1200f * size / 36f}", 1200f * size / 36f <= 900f)
        assertEquals("in half steps", 0f, (size * 2f) % 1f)
        assertEquals(26f, size)
    }

    @Test fun aWordTooLongEvenSmall_stopsAtTheFloor() {
        assertEquals(20f, WordCut.wholeWordSize(max = 36f, floor = 20f, widestAtMax = 5000f, width = 900f))
        assertEquals("a floor above the full size cannot raise it", 18f, WordCut.wholeWordSize(max = 18f, floor = 20f, widestAtMax = 5000f, width = 900f))
    }

    @Test fun noRoomOrNoWords_changesNothing() {
        assertEquals(36f, WordCut.wholeWordSize(36f, 20f, 0f, 900f))
        assertEquals(36f, WordCut.wholeWordSize(36f, 20f, 500f, 0f))
    }

    @Test fun aHeldTitle_keepsItsLinesInProportion() {
        val sp = androidx.compose.ui.unit.TextUnitType.Sp
        fun u(v: Float) = androidx.compose.ui.unit.TextUnit(v, sp)
        assertEquals(22f, WordCut.lineHeightFor(u(44f), u(36f), u(18f)).value)
        assertEquals("a title at its full size keeps its line height", 44f, WordCut.lineHeightFor(u(44f), u(36f), u(36f)).value)
        val none = androidx.compose.ui.unit.TextUnit.Unspecified
        assertTrue("no line height set: left alone", WordCut.lineHeightFor(none, u(36f), u(18f)) == none)
    }
}
