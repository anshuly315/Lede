package me.ash.reader.brief.webview

import me.ash.reader.infrastructure.preference.SAME_AS_IMAGES
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Lede (26 Dec, seen on the owner's phone): an article with an animated picture blinked, text there in one frame and
 * gone in the next, while only a strip of it was on screen. The web view draws the article in very tall tiles; the
 * moving picture had its tile drawn again on every frame, and the web view's memory allowance, which follows how much
 * of it is on screen, didn't hold two such tiles. What moves is therefore drawn on a sheet of its own.
 *
 * Filmed on the phone with a test page: 34 of 36 frames changed with the text's whole strip before, only the picture's
 * own corner after. This test keeps the styles that do it.
 */
class MovingPicturesTest {

    private fun rule(css: String, selector: String): String {
        val at = css.indexOf(selector + " {")
        assertTrue("no rule for $selector", at >= 0)
        return css.substring(at, css.indexOf('}', at))
    }

    @Test
    fun aMovingPicture_isDrawnOnASheetOfItsOwn() {
        val css = MediaStyle.css(imageMaximize = false, videoCorners = SAME_AS_IMAGES, videoPadding = SAME_AS_IMAGES, videoMaximize = false)
        assertTrue(rule(css, "img[src*=\".gif\" i]").contains("will-change: transform"))
    }

    @Test
    fun theSameWithEverySettingOfThePage() {
        val css = MediaStyle.css(imageMaximize = true, videoCorners = 12, videoPadding = 8, videoMaximize = true)
        assertTrue(rule(css, "img[src*=\".gif\" i]").contains("will-change: transform"))
    }

    @Test
    fun theLoadingShape_turnsOnItsOwnSheet_andStopsOnceThePictureIsThere() {
        val css = ImagePlaceholders.css(boxColor = 0xFFEEEEEE.toInt(), indicatorColor = 0xFF224488.toInt())
        assertTrue(rule(css, ".brief-box::after").contains("will-change: transform"))
        assertTrue(rule(css, ".brief-box.brief-loaded::after").contains("visibility: hidden"))
    }
}
