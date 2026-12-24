package me.ash.reader.brief.webview

import android.webkit.WebView

/*
 * Lede (24 Dec, after a crash on the phone): a web view that sits in a scrolling list must not take the
 * screen's focus from a touch.
 *
 * A touch inside a web view gives it the focus. If it is then taken off the screen while it holds it,
 * Android at once asks the page to choose what to focus next, in the middle of the page's own update. The
 * list answers by laying out more rows to look for something, and when rows of that list are being
 * updated in the same moment, Compose 1.13 stops the app ("pending composition has not been applied",
 * then "layout state is not idle before measure starts").
 *
 * A web view that a touch can't focus never starts that. Touches inside it work as before (YouTube's own
 * buttons need no focus), and a keyboard can still move into it.
 */
internal fun WebView.noTouchFocus() {
    isFocusableInTouchMode = false
}
