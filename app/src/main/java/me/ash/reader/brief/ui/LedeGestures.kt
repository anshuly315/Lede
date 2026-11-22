package me.ash.reader.brief.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit

/** Lede: extra gesture settings (haptic feedback, reopening the last article on start). */
object LedeGestures {
    var haptics by mutableStateOf(true)
        private set
    var restoreLast by mutableStateOf(false)
        private set
    /** Swipe left or right on an article for the next or previous one. Off by default. */
    var swipeArticles by mutableStateOf(false)
        private set
    /** Set by the article page: true = next article, false = previous. */
    var onSwipeArticle: ((Boolean) -> Unit)? = null
    private var ready = false

    fun init(context: Context) {
        if (ready) return
        ready = true
        val p = prefs(context)
        haptics = p.getBoolean("haptics", true)
        restoreLast = p.getBoolean("restoreLast", false)
        swipeArticles = p.getBoolean("swipeArticles", false)
    }

    fun setHaptics(context: Context, on: Boolean) { haptics = on; prefs(context).edit { putBoolean("haptics", on) } }
    fun setSwipeArticles(context: Context, on: Boolean) { swipeArticles = on; prefs(context).edit { putBoolean("swipeArticles", on) } }
    fun setRestoreLast(context: Context, on: Boolean) { restoreLast = on; prefs(context).edit { putBoolean("restoreLast", on) } }

    /** The article open now (kept so it can be reopened when the app starts), or null. */
    fun lastArticle(context: Context): String? = prefs(context).getString("lastArticle", null)
    fun setLastArticle(context: Context, id: String?) = prefs(context).edit { putString("lastArticle", id) }

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences("lede_gestures", Context.MODE_PRIVATE)
}
