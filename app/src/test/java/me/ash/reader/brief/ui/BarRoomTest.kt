package me.ash.reader.brief.ui

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

/** The room beside the bar's tabs: as set where it fits, less on a narrow bar, so the icons keep their size. */
class BarRoomTest {
    @Test fun aWideBar_keepsTheRoomThatWasSet() = assertEquals(56.dp, tabSide(400.dp, 48.dp, 8.dp))

    /** The preview in Bar & buttons is 48 dp narrower than the screen: the pill was squeezed to a third of its size. */
    @Test fun aNarrowBar_takesItFromTheSides_notFromTheIcons() {
        val side = tabSide(280.dp, 48.dp, 8.dp)
        assertEquals(36.dp, side)
        assertEquals("three tabs of 64 and the two gaps", 280.dp, side * 2 + 64.dp * 3 + 8.dp * 2)
        assertEquals(0.dp, tabSide(150.dp, 48.dp, 8.dp))
    }
}
