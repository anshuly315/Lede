package me.ash.reader.brief.backup

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Lede (audit, 24 Dec, SEC-02): every settings file that holds a key, a secret or a login must stay out of Android's
 * cloud backup and out of a phone-to-phone transfer. The Podcast Index file had been left out of the lists.
 * A new secrets file goes in [secretFiles] and in both rule files.
 */
class BackupRulesTest {
    private val secretFiles =
        listOf("brief_online_ai", "lede_cloud_backup", "lede_reddit_key", "lede_own_services", "lede_podcast_index")

    private fun rules(name: String): String =
        listOf(File("src/main/res/xml/$name"), File("app/src/main/res/xml/$name")).first { it.isFile }.readText()

    private fun count(text: String, file: String) =
        Regex("""<exclude\s+domain="sharedpref"\s+path="${Regex.escape(file)}\.xml"\s*/>""").findAll(text).count()

    @Test fun oldStyleBackup_leavesOutEverySecretsFile() {
        val text = rules("backup_rules.xml")
        secretFiles.forEach { assertEquals("backup_rules.xml: $it", 1, count(text, it)) }
    }

    @Test fun cloudBackupAndPhoneTransfer_leaveOutEverySecretsFile() {
        val text = rules("data_extraction_rules.xml")
        val cloud = text.substringAfter("<cloud-backup>").substringBefore("</cloud-backup>")
        val transfer = text.substringAfter("<device-transfer>").substringBefore("</device-transfer>")
        secretFiles.forEach {
            assertEquals("cloud-backup: $it", 1, count(cloud, it))
            assertEquals("device-transfer: $it", 1, count(transfer, it))
        }
    }

    @Test fun theDatabaseWithServerLogins_staysOnThePhone() {
        listOf(rules("backup_rules.xml"), rules("data_extraction_rules.xml")).forEach {
            assertTrue(it.contains("""<exclude domain="database" path="." />"""))
        }
    }
}
