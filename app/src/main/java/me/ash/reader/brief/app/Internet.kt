package me.ash.reader.brief.app

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

/**
 * Lede (audit, 25 Dec): whether the phone is on a network that leads to the internet. True when Android won't say, so
 * Lede tries and lets the request itself fail. The refresh, a summary, the full article and a saved page ask this to
 * choose their words (and the summary, who writes it).
 */
fun Context.hasInternet(): Boolean = runCatching {
    val cm = getSystemService(ConnectivityManager::class.java)
    cm.getNetworkCapabilities(cm.activeNetwork)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
}.getOrDefault(true)
