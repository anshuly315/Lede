package me.ash.reader.brief.backup

import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Lede (review, 24 Dec): a part the backup writes and the restore does not unpack is lost without a word.
 * `lede_settings.json` (Lede's own settings: looks, gestures, AI actions) was written into every backup from
 * 22 Nov and never read back, because the restore's list of parts did not name it.
 *
 * The parts are read from the source, so one added to the backup later and forgotten in the restore fails here.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class BackupPartsTest {
    private fun nameOf(token: String): String {
        val owner = if ("." in token) Class.forName("me.ash.reader.brief.backup." + token.substringBeforeLast(".")) else BackupService::class.java
        return owner.getField(token.substringAfterLast(".")).get(null) as String
    }

    @Test fun everyPartABackupWrites_isUnpackedByARestore() {
        val source = File("src/main/java/me/ash/reader/brief/backup/BackupService.kt").readText()
        val tokens = Regex("""zip\.put\(\s*([A-Za-z_][A-Za-z0-9_.]*)\s*,""").findAll(source).map { it.groupValues[1] }.toSet()
        assertTrue("the backup's parts were not found in the source: $tokens", tokens.size >= 12)
        val names = tokens.map(::nameOf).toSet()
        assertTrue(LedeSettingsBackup.ENTRY in names)
        val bytes = ByteArrayOutputStream().also { out ->
            ZipOutputStream(out).use { zip -> names.forEach { zip.putNextEntry(ZipEntry(it)); zip.write("{}".toByteArray()); zip.closeEntry() } }
        }.toByteArray()
        assertEquals("written by a backup, not unpacked by a restore: ${names - BackupService.readZip(bytes).keys}", names, BackupService.readZip(bytes).keys)
    }

    @Test fun aFileThatIsNotABackup_isRefused_andAnUnknownPartIsIgnored() {
        val bytes = ByteArrayOutputStream().also { out ->
            ZipOutputStream(out).use { zip ->
                zip.putNextEntry(ZipEntry("something_else.txt")); zip.write("x".toByteArray()); zip.closeEntry()
                zip.putNextEntry(ZipEntry(BackupService.MANIFEST)); zip.write("{}".toByteArray()); zip.closeEntry()
            }
        }.toByteArray()
        assertEquals(setOf(BackupService.MANIFEST), BackupService.readZip(bytes).keys)
        assertTrue(runCatching { BackupService.readZip("not a zip".toByteArray()) }.isFailure)
    }
}
