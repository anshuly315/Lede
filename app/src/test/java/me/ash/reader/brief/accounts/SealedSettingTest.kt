package me.ash.reader.brief.accounts

import android.content.Context
import androidx.core.content.edit
import androidx.test.core.app.ApplicationProvider
import java.io.IOException
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec
import me.ash.reader.brief.backup.cloud.CloudBackup
import me.ash.reader.brief.backup.cloud.WebDavTarget
import me.ash.reader.brief.backup.ledePrefs
import me.ash.reader.brief.discover.Redlisten
import me.ash.reader.brief.feeds.add.PodcastIndex
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Lede (audit, 26 Dec, F62 and F106): keys and passwords in settings files are sealed, and none saved before is lost on the way. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class SealedSettingTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private lateinit var real: () -> SecretKey
    private val phoneKey: SecretKey = SecretKeySpec(ByteArray(32) { it.toByte() }, "AES")
    private val prefs get() = context.ledePrefs("lede_podcast_index")

    @Before fun standIn() { real = LoginVault.keySource; LoginVault.keySource = { phoneKey }; Redlisten.readAgain(context) }
    @After fun putBack() {
        LoginVault.keySource = real
        listOf("lede_podcast_index", "lede_redlisten_key", "lede_cloud_backup").forEach { context.ledePrefs(it).edit(commit = true) { clear() } }
        Redlisten.readAgain(context)
    }

    private fun kept(file: String) = context.ledePrefs(file).all.values.joinToString(" ")

    @Test fun sealed_andReadBack() {
        prefs.edit(commit = true) { putSecret("key", "pass word ₹ नमस्ते") }
        assertTrue(LoginVault.isSealed(prefs.getString("key", null)))
        assertEquals("pass word ₹ नमस्ते", prefs.secret("key"))
        prefs.edit(commit = true) { putSecret("key", "") }
        assertFalse(prefs.contains("key"))
        assertEquals("", prefs.secret("key"))
    }

    @Test fun anOldOne_isReadOnce_andSealed() {
        prefs.edit(commit = true) { putString("key", "typed-before") }
        assertEquals("typed-before", prefs.secret("key"))
        assertTrue(LoginVault.isSealed(prefs.getString("key", null)))
        assertEquals("typed-before", prefs.secret("key"))
    }

    @Test fun withoutAKeyStore_itStaysAsItIs() {
        LoginVault.keySource = { throw IllegalStateException("no key store") }
        prefs.edit(commit = true) { putSecret("key", "typed-now") }
        assertEquals("typed-now", prefs.getString("key", null))
        assertEquals("typed-now", prefs.secret("key"))
    }

    @Test fun oneThatCantBeOpened_isAskedForAgain_andNotRemoved() {
        prefs.edit(commit = true) { putSecret("key", "secret") }
        LoginVault.keySource = { SecretKeySpec(ByteArray(32) { 9 }, "AES") } // the phone's key is another one now
        assertEquals("", prefs.secret("key"))
        assertTrue(prefs.contains("key"))
    }

    @Test fun theAppsOwnKeys_areNotReadableInTheirFiles() {
        PodcastIndex.set(context, "podcast-key", "podcast-secret")
        assertFalse(kept("lede_podcast_index"), kept("lede_podcast_index").contains("podcast-"))
        assertEquals("podcast-key", prefs.secret("key"))
        assertEquals("podcast-secret", prefs.secret("secret"))
        Redlisten.set(context, "redlisten-key")
        assertFalse(kept("lede_redlisten_key"), kept("lede_redlisten_key").contains("redlisten-"))
        assertTrue(LoginVault.isSealed(context.ledePrefs("lede_redlisten_key").getString("key", null)))
        Redlisten.readAgain(context)
        assertEquals("redlisten-key", Redlisten.key)
        Redlisten.set(context, "")
        assertEquals("", kept("lede_redlisten_key"))
    }

    /** A Nextcloud password that can't be read any more says so, and isn't sent as an empty one. */
    @Test fun nextcloud_passwordGone() {
        CloudBackup.prefs(context).edit(commit = true) { putString("dav_url", "http://127.0.0.1:9").putString("dav_user", "me").putSecret("dav_pass", "secret") }
        assertFalse(CloudBackup.prefs(context).all.values.toString().contains("secret"))
        assertTrue(runCatching { WebDavTarget.list(context) }.exceptionOrNull() is IOException) // it is asked for: nobody answers there
        LoginVault.keySource = { SecretKeySpec(ByteArray(32) { 9 }, "AES") }
        assertTrue(runCatching { WebDavTarget.list(context) }.exceptionOrNull()!!.message!!.startsWith("The saved password can't be read"))
    }
}
