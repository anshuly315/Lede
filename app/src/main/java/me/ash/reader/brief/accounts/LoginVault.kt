package me.ash.reader.brief.accounts

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import me.ash.reader.domain.model.account.AccountType
import me.ash.reader.domain.model.account.security.DESUtils
import me.ash.reader.domain.repository.AccountDao

/**
 * Lede (audit, 24 Dec, SEC-03): a sync server's address, user name and password used to be stored with a cipher
 * key that is printed in Read You's public source, so anyone holding the database file could read them. They are
 * sealed now with a key that the phone's secure hardware makes and never gives out (Android Keystore), the same
 * way the online AI key already is.
 *
 * Nothing is lost on the way: a value in the old form is still read, [migrate] re-seals the rows that exist, and
 * where the Keystore can't be used the old form stays. The built-in "Local" account has nothing secret and is left
 * exactly as it was.
 */
object LoginVault {
    /** Marks a value sealed by this vault; the old form is plain Base64, which never contains a colon. */
    const val PREFIX = "ks1:"
    private const val ALIAS = "lede_server_logins"

    /** Where the key comes from. Tests put a plain key here, since they have no Android Keystore. */
    @Volatile internal var keySource: () -> SecretKey = ::keystoreKey

    private fun keystoreKey(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }

    fun isSealed(value: String?): Boolean = value?.startsWith(PREFIX) == true

    /** [plain] sealed, or null when this phone's Keystore can't be used (the caller then keeps the old form). */
    fun seal(plain: String): String? =
        runCatching {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, keySource())
            val sealed = PREFIX + Base64.encodeToString(cipher.iv + cipher.doFinal(plain.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP)
            sealed.takeIf { open(it) == plain } // never hand out something that can't be read back
        }.getOrNull()

    /** What [sealed] holds, or null when it can't be read (damaged, or the key is gone). */
    fun open(sealed: String): String? =
        runCatching {
            val raw = Base64.decode(sealed.removePrefix(PREFIX), Base64.NO_WRAP)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, keySource(), GCMParameterSpec(128, raw.copyOfRange(0, 12)))
            String(cipher.doFinal(raw, 12, raw.size - 12), Charsets.UTF_8)
        }.getOrNull()

    /**
     * Re-seals the server logins saved in the old form. Runs at every start and does nothing once they are done.
     * A row is swapped only if it still holds exactly what was read, so a save going on elsewhere is never undone.
     * Returns how many rows it changed.
     */
    suspend fun migrate(dao: AccountDao): Int =
        runCatching {
            var changed = 0
            for (account in dao.queryAll()) {
                val id = account.id ?: continue
                val old = account.securityKey ?: continue
                if (account.type.id == AccountType.Local.id || old.isEmpty() || isSealed(old)) continue
                val plain = runCatching { DESUtils.decrypt(old) }.getOrNull() ?: continue
                val sealed = seal(plain) ?: break // no usable Keystore: leave every row as it is
                changed += dao.resealLogin(id, old, sealed)
            }
            changed
        }.getOrDefault(0)
}
