package me.ash.reader.brief.accounts

import android.content.SharedPreferences
import androidx.core.content.edit

/**
 * Lede (audit, 26 Dec, F62 and F106): the Nextcloud password and the keys for Redlisten, Podcast Index and Reddit were kept as
 * they were typed, in files only Lede can open. They are sealed now with the phone's own key, as server logins and
 * the online AI's key already were ([LoginVault]).
 *
 * What was saved before is read once more and sealed then; where the phone's key store can't be used it stays as it is.
 * A sealed value that can't be opened any more reads as empty, so the reader is asked for it again, and nothing is removed.
 */
internal fun SharedPreferences.secret(name: String): String {
    val kept = getString(name, "").orEmpty()
    if (kept.isEmpty()) return ""
    if (LoginVault.isSealed(kept)) return LoginVault.open(kept).orEmpty()
    LoginVault.seal(kept)?.let { sealed -> edit { putString(name, sealed) } }
    return kept
}

/** Keeps [plain] sealed under [name]; an empty one takes the entry away. */
internal fun SharedPreferences.Editor.putSecret(name: String, plain: String): SharedPreferences.Editor =
    if (plain.isEmpty()) remove(name) else putString(name, LoginVault.seal(plain) ?: plain)
