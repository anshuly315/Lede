package me.ash.reader.brief.backup

import android.content.Context
import androidx.core.content.edit
import androidx.test.core.app.ApplicationProvider
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec
import me.ash.reader.brief.accounts.LoginVault
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Lede (owner, 26 Dec: "optional backup password would be good"): a backup behind a password opens with that password
 * and with nothing else, a file changed on the way isn't taken, and a backup is never written open while the password is on.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class BackupLockTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val zip = "PK\u0003\u0004 the backup as it always was, feeds and stars".toByteArray()
    private val few = 1000 // rounds; the real number is tried once below
    private lateinit var real: () -> SecretKey

    @Before fun standIn() { real = LoginVault.keySource; LoginVault.keySource = { SecretKeySpec(ByteArray(32) { 3 }, "AES") } }
    @After fun putBack() { LoginVault.keySource = real; context.ledePrefs(BackupLock.FILE).edit(commit = true) { clear() } }

    private fun needs(work: () -> Unit): BackupPasswordNeeded = runCatching(work).exceptionOrNull() as BackupPasswordNeeded

    @Test fun itOpensWithItsPassword_andWithNoOther() {
        val sealed = BackupLock.seal(zip, "correct horse", few)
        assertTrue(BackupLock.isSealed(sealed))
        assertFalse("what is inside can't be read from the file", String(sealed, Charsets.ISO_8859_1).contains("feeds and stars"))
        assertArrayEquals(zip, BackupLock.open(sealed, "correct horse"))
        assertTrue(needs { BackupLock.open(sealed, "correct horsf") }.wrong)
        assertTrue(needs { BackupLock.open(sealed, "") }.wrong)
    }

    @Test fun twoBackupsOfTheSameThing_areNotTheSameFile() {
        assertFalse(BackupLock.seal(zip, "correct horse", few).contentEquals(BackupLock.seal(zip, "correct horse", few)))
    }

    @Test fun aFileChangedOnTheWay_isNotTaken() {
        val sealed = BackupLock.seal(zip, "correct horse", few)
        for (at in listOf(9, 20, 35, sealed.size / 2, sealed.size - 1)) {
            val changed = sealed.copyOf().also { it[at] = (it[at] + 1).toByte() }
            assertTrue("byte $at", runCatching { BackupLock.open(changed, "correct horse") }.isFailure)
        }
        assertTrue("cut short", runCatching { BackupLock.open(sealed.copyOf(sealed.size - 5), "correct horse") }.isFailure)
    }

    /** Under ".zip" a file manager calls an encrypted backup a broken archive; the clean-up of old backups counts both kinds. */
    @Test fun aBackupBehindAPassword_hasItsOwnEnding_andStillCountsAsABackup() {
        assertEquals(".zip", BackupLock.ending(sealed = false))
        assertEquals(".ledebackup", BackupLock.ending(sealed = true))
        assertTrue(BackupLock.isBackupName("Lede-backup-2026-12-26-17-27-52.zip"))
        assertTrue(BackupLock.isBackupName("Lede-backup-2026-12-26-17-27-52.ledebackup"))
        assertFalse(BackupLock.isBackupName("Lede-backup-2026-12-26-17-27-52.opml"))
    }

    @Test fun aBackupWithoutPassword_isLeftAsItIs() {
        assertFalse(BackupLock.isSealed(zip))
        assertArrayEquals(zip, BackupLock.plain(context, zip, null))
        assertArrayEquals("off: written as before", zip, BackupLock.sealIfOn(context, zip))
    }

    @Test fun withThePasswordOn_everyBackupIsBehindIt_andThisPhoneOpensItByItself() {
        assertFalse(BackupLock.isOn(context))
        BackupLock.set(context, "correct horse")
        assertTrue(BackupLock.isOn(context))
        assertFalse("kept sealed, not as typed", context.ledePrefs(BackupLock.FILE).all.values.any { it == "correct horse" })
        val made = BackupLock.sealIfOn(context, zip) // the real number of rounds
        assertTrue(BackupLock.isSealed(made))
        assertArrayEquals(zip, BackupLock.plain(context, made, null))

        // Another phone, or this one after the password was turned off: it must be typed.
        BackupLock.set(context, null)
        assertFalse(needs { BackupLock.plain(context, made, null) }.wrong)
        assertTrue(needs { BackupLock.plain(context, made, "something else") }.wrong)
        assertArrayEquals(zip, BackupLock.plain(context, made, "correct horse"))
    }

    @Test fun aBackupMadeWithAnEarlierPassword_asksForIt() {
        val old = BackupLock.seal(zip, "the first one", few)
        BackupLock.set(context, "the second one")
        assertFalse("not 'wrong': nothing was typed yet", needs { BackupLock.plain(context, old, null) }.wrong)
        assertArrayEquals(zip, BackupLock.plain(context, old, "the first one"))
    }

    @Test fun whenThePhoneCanNoLongerReadThePassword_noBackupIsWrittenOpen() {
        BackupLock.set(context, "correct horse")
        LoginVault.keySource = { SecretKeySpec(ByteArray(32) { 9 }, "AES") } // the phone's key store has another key now
        val fault = runCatching { BackupLock.sealIfOn(context, zip) }.exceptionOrNull()
        assertEquals("The backup password can't be read on this phone. Set it again in Backup & move.", fault?.message)
    }
}
