package me.ash.reader.brief.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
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

/**
 * Lede (audit, 26 Dec, F33): the way chosen under "Open link" did not take [uri], so the phone's own choice is asked, and
 * when no app takes it either (a magnet: or tg: link without its app) that is said. This second try used to be a bare
 * one, which closed Lede. It is asked for afresh: the first try may have been tied to one browser.
 */
fun Context.openAnotherWay(uri: Uri) {
    try {
        startActivity(Intent(Intent.ACTION_VIEW, uri))
        ledeToast(this, R.string.open_link_something_wrong)
    } catch (_: Exception) {
        ledeToast(this, R.string.lede_nothing_opens_that)
    }
}
