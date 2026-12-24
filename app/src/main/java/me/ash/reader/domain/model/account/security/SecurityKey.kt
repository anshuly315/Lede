package me.ash.reader.domain.model.account.security

import com.google.gson.Gson
import me.ash.reader.brief.accounts.LoginVault

abstract class SecurityKey {

    // Lede (audit, 24 Dec, SEC-03): logins are sealed by LoginVault (Android Keystore) now. A value in the old form
    // (the fixed cipher key below) is still read; a sealed one that can no longer be opened reads as an empty login
    // (the owner types it in again) instead of crashing.
    fun <T> decode(value: String?, classOfT: Class<T>): T {
        val stored = value?.ifEmpty { DESUtils.empty } ?: DESUtils.empty
        val json = if (LoginVault.isSealed(stored)) LoginVault.open(stored) ?: "{}" else DESUtils.decrypt(stored)
        return Gson().fromJson(json, classOfT)
    }

    /** The form kept in the database. The Local account has nothing secret and keeps the old form, as does a phone without a usable Keystore. */
    override fun toString(): String {
        val json = Gson().toJson(this)
        if (this is LocalSecurityKey) return DESUtils.encrypt(json)
        return LoginVault.seal(json) ?: DESUtils.encrypt(json)
    }

    // Compared by what they hold: the sealed form is different every time it is made.
    override fun equals(other: Any?): Boolean {
        return other is SecurityKey && Gson().toJson(this) == Gson().toJson(other)
    }

    override fun hashCode(): Int {
        return javaClass.hashCode()
    }
}
