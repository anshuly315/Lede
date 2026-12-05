package me.ash.reader.brief.reading

import android.content.Context
import androidx.core.content.edit

/**
 * Lede (5 Dec feedback): articles you asked to see in full (from a feed that sends only a summary).
 * They open in full again when you come back later, from the full text already kept, instead of
 * falling back to the feed's summary. Remembers the last 500.
 */
object FullArticleChoice {
    private const val FILE = "lede_full_articles"
    private const val MAX = 500
    @Volatile private var ids: LinkedHashSet<String>? = null
    @Volatile private var app: Context? = null

    fun init(context: Context) {
        if (ids != null) return
        app = context.applicationContext
        val saved = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString("ids", null)
        ids = LinkedHashSet(saved?.split('\n')?.filter { it.isNotBlank() } ?: emptyList())
    }

    fun has(id: String?): Boolean = id != null && ids?.contains(id) == true

    fun set(id: String?, full: Boolean) {
        val set = ids ?: return
        if (id == null) return
        synchronized(set) {
            if (full) { set.remove(id); set.add(id); while (set.size > MAX) set.remove(set.first()) } else if (!set.remove(id)) return
            app?.getSharedPreferences(FILE, Context.MODE_PRIVATE)?.edit { putString("ids", set.joinToString("\n")) }
        }
    }
}
