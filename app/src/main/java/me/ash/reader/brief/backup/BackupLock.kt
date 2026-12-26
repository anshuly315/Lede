package me.ash.reader.brief.backup

import android.content.Context
import androidx.core.content.edit
import java.nio.ByteBuffer
import java.security.GeneralSecurityException
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import me.ash.reader.brief.accounts.putSecret
import me.ash.reader.brief.accounts.secret

/** A backup behind a password can't be opened: none was given and none is kept here, or ([wrong]) the one tried isn't it. */
class BackupPasswordNeeded(val wrong: Boolean) :
    Exception(if (wrong) "That password doesn't open this backup" else "This backup has a password")

/**
 * Lede (owner, 26 Dec: "optional backup password would be good"): with a password set, every backup Lede makes is
 * encrypted with it (the saved file, automatic backups, the copy in Google's backup, Nextcloud). Off until one is set;
 * backups made before stay as they are, and OPML files are never encrypted (other readers must open them).
 *
 * The file: 8 bytes "LEDEBK1" and a zero, the number of rounds (4 bytes), a salt (16), a nonce (12), then the ZIP
 * encrypted with AES-256-GCM. The key comes from the password by PBKDF2-HMAC-SHA256. tools/open_lede_backup.py opens
 * such a file on a computer. The password is kept on this phone only, sealed by the phone's key store, so automatic
 * backups can use it; it is in no backup. Nobody can open these files without it, Lede included.
 */
object BackupLock {
    const val FILE = "lede_backup_lock"
    private const val KEY = "password"
    const val MIN = 8
    const val ROUNDS = 600_000

    /**
     * A backup behind a password is no ZIP any more, and its name says so: under ".zip" a file manager calls it a
     * broken archive. Restoring goes by what is in the file, never by its name.
     */
    const val SEALED_END = ".ledebackup"
    fun ending(sealed: Boolean) = if (sealed) SEALED_END else ".zip"
    fun kind(sealed: Boolean) = if (sealed) "application/octet-stream" else "application/zip"
    /** Whether a file of this name is one of Lede's backups, of either kind (the clean-up of old ones counts both). */
    fun isBackupName(name: String) = name.endsWith(".zip") || name.endsWith(SEALED_END)
    private const val MOST_ROUNDS = 5_000_000 // a made-up file can't keep the phone busy for hours
    private val MAGIC = byteArrayOf('L'.code.toByte(), 'E'.code.toByte(), 'D'.code.toByte(), 'E'.code.toByte(), 'B'.code.toByte(), 'K'.code.toByte(), '1'.code.toByte(), 0)
    private const val SALT = 16
    private const val NONCE = 12
    private const val HEAD = 8 + 4 + SALT + NONCE

    fun isOn(context: Context): Boolean = context.ledePrefs(FILE).contains(KEY)

    /** [password] null: off again. Backups already made keep the password they were made with. */
    fun set(context: Context, password: String?) {
        context.ledePrefs(FILE).edit(commit = true) { if (password == null) remove(KEY) else putSecret(KEY, password) }
    }

    private fun kept(context: Context): String? = runCatching { context.ledePrefs(FILE).secret(KEY) }.getOrNull()?.takeIf { it.isNotEmpty() }

    fun isSealed(bytes: ByteArray): Boolean = bytes.size > HEAD && MAGIC.indices.all { bytes[it] == MAGIC[it] }

    fun seal(plain: ByteArray, password: String, rounds: Int = ROUNDS): ByteArray {
        val random = SecureRandom()
        val salt = ByteArray(SALT).also(random::nextBytes)
        val nonce = ByteArray(NONCE).also(random::nextBytes)
        val head = ByteBuffer.allocate(HEAD).put(MAGIC).putInt(rounds).put(salt).put(nonce).array()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key(password, salt, rounds), GCMParameterSpec(128, nonce))
        cipher.updateAAD(head)
        return head + cipher.doFinal(plain)
    }

    /** The ZIP inside. A file that isn't behind a password comes back as it is. */
    fun open(sealed: ByteArray, password: String): ByteArray {
        if (!isSealed(sealed)) return sealed
        val head = ByteBuffer.wrap(sealed, 0, HEAD)
        head.position(MAGIC.size)
        val rounds = head.int
        if (rounds !in 1..MOST_ROUNDS) error("This backup file is damaged")
        val salt = ByteArray(SALT).also { head.get(it) }
        val nonce = ByteArray(NONCE).also { head.get(it) }
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key(password, salt, rounds), GCMParameterSpec(128, nonce))
            cipher.updateAAD(sealed, 0, HEAD)
            cipher.doFinal(sealed, HEAD, sealed.size - HEAD)
        } catch (e: GeneralSecurityException) {
            throw BackupPasswordNeeded(wrong = true) // a wrong password and a changed file look the same
        }
    }

    /**
     * What a new backup is written as. With the password on but unreadable (the phone's key store lost its key), this
     * fails: a backup the reader believes to be encrypted is never written open.
     */
    fun sealIfOn(context: Context, plain: ByteArray): ByteArray {
        if (!isOn(context)) return plain
        val password = kept(context) ?: error("The backup password can't be read on this phone. Set it again in Backup & move.")
        return seal(plain, password)
    }

    /** The ZIP to restore from: opened with [password] when one is given, else with the one kept on this phone. */
    fun plain(context: Context, bytes: ByteArray, password: String?): ByteArray {
        if (!isSealed(bytes)) return bytes
        if (password != null) return open(bytes, password)
        val own = kept(context) ?: throw BackupPasswordNeeded(wrong = false)
        return try { open(bytes, own) } catch (e: BackupPasswordNeeded) { throw BackupPasswordNeeded(wrong = false) }
    }

    private fun key(password: String, salt: ByteArray, rounds: Int): SecretKeySpec {
        val spec = PBEKeySpec(password.toCharArray(), salt, rounds, 256)
        return try { SecretKeySpec(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded, "AES") } finally { spec.clearPassword() }
    }
}
