package me.ash.reader.brief.accounts

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec
import kotlinx.coroutines.runBlocking
import me.ash.reader.domain.model.account.Account
import me.ash.reader.domain.model.account.AccountType
import me.ash.reader.domain.model.account.security.DESUtils
import me.ash.reader.domain.model.account.security.FeverSecurityKey
import me.ash.reader.domain.model.account.security.LocalSecurityKey
import me.ash.reader.infrastructure.db.AndroidDatabase
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Lede (audit, 24 Dec, SEC-03): server logins move from Read You's fixed cipher key to a key of the phone's own,
 * and no login may be lost on the way. Tests have no Android Keystore, so a plain key stands in for it; with
 * nothing standing in, the vault behaves as on a phone whose Keystore can't be used.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class LoginVaultTest {
    private lateinit var real: () -> SecretKey
    private val phoneKey: SecretKey = SecretKeySpec(ByteArray(32) { it.toByte() }, "AES")
    private val otherKey: SecretKey = SecretKeySpec(ByteArray(32) { (it + 7).toByte() }, "AES")

    private fun login() = FeverSecurityKey("https://rss.example.org/api/fever.php", "anshul", "pass word ₹ नमस्ते", null)
    private fun oldForm(k: FeverSecurityKey) = DESUtils.encrypt(com.google.gson.Gson().toJson(k))

    @Before fun standIn() { real = LoginVault.keySource; LoginVault.keySource = { phoneKey } }
    @After fun putBack() { LoginVault.keySource = real }

    @Test fun aLogin_isSealed_andReadsBackWhole() {
        val stored = login().toString()
        assertTrue(stored, LoginVault.isSealed(stored))
        assertFalse("the password is not in what is stored", stored.contains("pass"))
        val back = FeverSecurityKey(stored)
        assertEquals("https://rss.example.org/api/fever.php", back.serverUrl)
        assertEquals("anshul", back.username)
        assertEquals("pass word ₹ नमस्ते", back.password)
    }

    @Test fun sealingTwice_givesDifferentText_butEqualLogins() {
        assertNotEquals(login().toString(), login().toString())
        assertEquals(login(), FeverSecurityKey(login().toString()))
        assertNotEquals(login(), FeverSecurityKey("https://rss.example.org/api/fever.php", "anshul", "another", null))
    }

    @Test fun aLoginSavedByAnOlderVersion_isStillRead() {
        val back = FeverSecurityKey(oldForm(login()))
        assertEquals("anshul", back.username)
        assertEquals("pass word ₹ नमस्ते", back.password)
    }

    @Test fun theLocalAccount_keepsItsOldForm_andAnEmptyValueStillReads() {
        assertFalse(LoginVault.isSealed(LocalSecurityKey().toString()))
        assertNull(FeverSecurityKey("").password)
        assertNull(FeverSecurityKey(null).password)
    }

    @Test fun withoutAUsableKeystore_theOldFormIsKept_andStillWorks() {
        LoginVault.keySource = real // Robolectric has no AndroidKeyStore, like a phone whose Keystore fails
        val stored = login().toString()
        assertFalse(LoginVault.isSealed(stored))
        assertEquals("pass word ₹ नमस्ते", FeverSecurityKey(stored).password)
    }

    @Test fun aSealedLoginWhoseKeyIsGone_readsAsEmpty_insteadOfCrashing() {
        val stored = login().toString()
        LoginVault.keySource = { otherKey }
        assertNull(LoginVault.open(stored))
        val back = FeverSecurityKey(stored)
        assertNull(back.password)
        assertNull(back.serverUrl)
        assertNull(LoginVault.open(LoginVault.PREFIX + "not base64 at all !!"))
    }

    @Test fun existingRows_areResealedOnce_andOnlyServerAccounts() = runBlocking {
        val context: Context = ApplicationProvider.getApplicationContext()
        val db = Room.inMemoryDatabaseBuilder(context, AndroidDatabase::class.java).allowMainThreadQueries().build()
        try {
            val dao = db.accountDao()
            val local = dao.insert(Account(name = "Local", type = AccountType.Local)).toInt()
            val fever = dao.insert(Account(name = "Server", type = AccountType.Fever, securityKey = oldForm(login()))).toInt()
            val localBefore = dao.queryById(local)!!.securityKey

            LoginVault.keySource = real // no Keystore: nothing may change
            assertEquals(0, LoginVault.migrate(dao))
            assertFalse(LoginVault.isSealed(dao.queryById(fever)!!.securityKey))

            LoginVault.keySource = { phoneKey }
            assertEquals(1, LoginVault.migrate(dao))
            val sealed = dao.queryById(fever)!!.securityKey
            assertTrue(LoginVault.isSealed(sealed))
            assertEquals(login(), FeverSecurityKey(sealed))
            assertEquals("the Local account's row is untouched", localBefore, dao.queryById(local)!!.securityKey)

            assertEquals("a second start changes nothing", 0, LoginVault.migrate(dao))
            assertEquals(sealed, dao.queryById(fever)!!.securityKey)
        } finally {
            db.close()
        }
    }

    @Test fun aRowSomeoneElseJustChanged_isNotOverwritten() = runBlocking {
        val context: Context = ApplicationProvider.getApplicationContext()
        val db = Room.inMemoryDatabaseBuilder(context, AndroidDatabase::class.java).allowMainThreadQueries().build()
        try {
            val dao = db.accountDao()
            val id = dao.insert(Account(name = "Server", type = AccountType.Fever, securityKey = "newer value")).toInt()
            assertEquals(0, dao.resealLogin(id, old = "what was read earlier", sealed = "ks1:stale"))
            assertEquals("newer value", dao.queryById(id)!!.securityKey)
        } finally {
            db.close()
        }
    }
}
