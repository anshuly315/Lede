package me.ash.reader.brief.ui

import android.content.Context
import me.ash.reader.R
import me.ash.reader.brief.motion.ledeToast

/**
 * Lede (owner, 24 Dec, pick 18): a dozen taps that open something outside Lede (a link in the browser, the comments
 * page, Android's voice settings, the release page) caught the failure and then did nothing at all: on a phone with
 * no browser, or none that takes that link, the tap looked dead. They go through here now and say so.
 */
inline fun Context.openOrSay(open: () -> Unit) {
    try {
        open()
    } catch (_: Exception) {
        ledeToast(this, R.string.lede_nothing_opens_that)
    }
}
