package me.ash.reader.brief.app

// Lede (6 Dec): from Brief You (4815c0b1), for targetSdk 37.

import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.content.ContextCompat
import me.ash.reader.domain.model.account.Account
import me.ash.reader.domain.model.account.AccountType
import me.ash.reader.domain.model.account.security.FeverSecurityKey
import me.ash.reader.domain.model.account.security.FreshRSSSecurityKey
import me.ash.reader.domain.model.account.security.GoogleReaderSecurityKey

/**
 * Android 17 asks the user before an app talks to devices on the home network (a FreshRSS or
 * Miniflux server at home, a feed on a local address). This tells whether Lede needs that
 * permission, so it is asked for only by someone who uses such a server or feed.
 */
object LocalNetwork {
    const val PERMISSION = "android.permission.ACCESS_LOCAL_NETWORK"

    /** The permission exists from Android 17 (API 37). */
    val isAsked: Boolean
        get() = Build.VERSION.SDK_INT >= 37

    fun isGranted(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, PERMISSION) == PackageManager.PERMISSION_GRANTED

    /**
     * Lede (audit, 25 Dec): whether Android has to be asked before [url] can be reached at all. Without the answer
     * the connection just hangs until it times out, so a server at home could not be added (see HomeNetwork).
     */
    fun mustAsk(context: Context, url: String?): Boolean = isAsked && isAnotherMachine(url) && !isGranted(context)

    /**
     * Lede (25 Dec, phone check): a server on the phone itself ("localhost", 127.0.0.1) is no neighbour: Android lets
     * Lede reach it without that permission, so it isn't asked for.
     */
    fun isAnotherMachine(url: String?): Boolean = isLocalAddress(url) && !THIS_PHONE.containsMatchIn(url.orEmpty())

    private val THIS_PHONE = Regex("(?i)^\\s*https?://(?:[^/@?#]*@)?(?:localhost|127\\.\\d+\\.\\d+\\.\\d+|\\[::1])(?=[:/?#]|\\s*$)")

    /** The address of an account's server (null for the local account). */
    fun serverUrl(account: Account): String? =
        runCatching {
                when (account.type.id) {
                    AccountType.Fever.id -> FeverSecurityKey(account.securityKey).serverUrl
                    AccountType.GoogleReader.id -> GoogleReaderSecurityKey(account.securityKey).serverUrl
                    AccountType.FreshRSS.id -> FreshRSSSecurityKey(account.securityKey).serverUrl
                    else -> null
                }
            }
            .getOrNull()

    /** True for an address on the home network: private IPv4/IPv6 ranges and local names ("freshrss.lan", or just "nas"). */
    fun isLocalAddress(url: String?): Boolean {
        val address = url?.let { runCatching { Uri.parse(it.trim()) }.getOrNull() } ?: return false
        // Lede's own feeds have inside addresses ("briefyou://saved-for-later"); only a web address leads to a machine.
        if (address.scheme?.lowercase() !in setOf("http", "https")) return false
        val host = address.host?.lowercase()?.removeSurrounding("[", "]") ?: return false
        if (host == "localhost" || host.endsWith(".local") || host.endsWith(".lan") || host.endsWith(".home.arpa")) {
            return true
        }
        if ('.' !in host && ':' !in host) return host.isNotEmpty() // Lede (25 Dec): a bare name is a machine at home
        val v4 = host.split('.').mapNotNull { it.toIntOrNull() }
        if (v4.size == 4 && host.all { it.isDigit() || it == '.' }) {
            return v4[0] == 10 ||
                (v4[0] == 192 && v4[1] == 168) ||
                (v4[0] == 172 && v4[1] in 16..31) ||
                (v4[0] == 100 && v4[1] in 64..127) || // Lede (25 Dec): the shared range a home VPN such as Tailscale uses
                (v4[0] == 169 && v4[1] == 254)
        }
        return host.contains(':') && (host.startsWith("fc") || host.startsWith("fd") || host.startsWith("fe80:"))
    }
}
