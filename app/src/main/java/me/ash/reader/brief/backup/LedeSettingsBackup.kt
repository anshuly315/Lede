package me.ash.reader.brief.backup

import android.content.Context
import androidx.core.content.edit
import org.json.JSONObject

/**
 * Lede: the app's own settings files in the backup (`lede_settings.json`): looks, glass, gestures,
 * AI actions, read aloud and the player; since 24 Dec also the top card, the Feeds and list layouts, the article
 * and floating buttons, motion, haptics and the opening (see [SettingsFiles.inBackup]). Lists of text are written too. Left out on purpose: the online AI settings (the key is
 * locked to this phone and must never be in a file), the speech engine and voice (they may not
 * exist on another phone), and which article was open.
 */
object LedeSettingsBackup {
    const val ENTRY = "lede_settings.json"

    private val FILES get() = SettingsFiles.inBackup // Lede (audit, 24 Dec, ARCH-01): the one list of settings files
    private val SKIP = mapOf(
        "read_aloud" to setOf("engine", "voice"),
        "lede_gestures" to setOf("lastArticle"),
        "lede_opening" to setOf("eink_edition", "eink_topics"), // a counter and a count of this phone's articles
    )

    fun export(context: Context): String {
        val root = JSONObject()
        for (file in FILES) {
            val all = context.getSharedPreferences(file, Context.MODE_PRIVATE).all
            if (all.isEmpty()) continue
            val obj = JSONObject()
            for ((k, v) in all) {
                if (k in SKIP[file].orEmpty() || v == null) continue
                if (v is Float && !v.isFinite()) continue // JSON has no such number; it would stop the whole backup
                if (v is Set<*>) { // a list of text (since 24 Dec); an older Lede skips a kind it does not know
                    obj.put(k, JSONObject().put("t", "ss").put("v", org.json.JSONArray(v.filterIsInstance<String>().sorted())))
                    continue
                }
                val type = when (v) { is Boolean -> "b"; is Int -> "i"; is Long -> "l"; is Float -> "f"; is String -> "s"; else -> continue }
                obj.put(k, JSONObject().put("t", type).put("v", v))
            }
            root.put(file, obj)
        }
        return root.toString()
    }

    fun restore(context: Context, text: String) {
        val root = JSONObject(text)
        for (file in root.keys()) {
            if (file !in FILES) continue // never write a file it didn't come from (or the online AI one)
            val obj = root.getJSONObject(file)
            val prefs = context.getSharedPreferences(file, Context.MODE_PRIVATE)
            val had = prefs.all
            prefs.edit {
                for (k in obj.keys()) {
                    if (k in SKIP[file].orEmpty()) continue
                    val e = obj.optJSONObject(k) ?: continue
                    // A value kept here as one kind (a number, say) is never replaced by another kind (text): the app
                    // would stop the next time it read it. A file made by hand or by another version can hold such a pair.
                    val kind = when (had[k]) { null -> null; is Boolean -> "b"; is Int -> "i"; is Long -> "l"; is Float -> "f"; is String -> "s"; is Set<*> -> "ss"; else -> "?" }
                    if (kind != null && kind != e.optString("t")) continue
                    when (e.optString("t")) {
                        // One value that does not read as its kind is left out; the others still come back.
                        "b" -> (e.opt("v") as? Boolean)?.let { putBoolean(k, it) }
                        "i" -> (e.opt("v") as? Number)?.let { putInt(k, it.toInt()) }
                        "l" -> (e.opt("v") as? Number)?.let { putLong(k, it.toLong()) }
                        "f" -> (e.opt("v") as? Number)?.let { putFloat(k, it.toFloat()) }
                        "s" -> (e.opt("v") as? String)?.let { putString(k, it) }
                        "ss" -> e.optJSONArray("v")?.let { a -> putStringSet(k, (0 until a.length()).mapNotNull { a.opt(it) as? String }.toSet()) }
                    }
                }
            }
        }
    }
}
