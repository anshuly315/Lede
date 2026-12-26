package me.ash.reader.brief.brand

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Test

/**
 * Lede (audit, 26 Dec, F89): the name on top of Feeds, the lists and the settings kept an endless animation going for
 * its refresh waves, refresh or not: 62 to 82 ms of main-thread work every second with nothing drawn. The loop now runs
 * only while a refresh does. This only guards the file against the endless kind coming back; how much work a resting
 * page does is measured on a phone.
 */
class WavesRestTest {
    @Test fun theNameOnTop_hasNoEndlessAnimation() {
        val file = listOf(File("src/main"), File("app/src/main")).first { it.isDirectory }.resolve("java/me/ash/reader/brief/brand/LedeWordmark.kt")
        val code = file.readText()
        assertFalse(Regex("""rememberInfiniteTransition\(|infiniteRepeatable\(""").containsMatchIn(code))
    }
}
