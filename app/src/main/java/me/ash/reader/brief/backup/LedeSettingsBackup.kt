package me.ash.reader.brief.backup

import android.content.Context
import androidx.core.content.edit
import org.json.JSONObject
import org.json.JSONArray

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

    /**
     * Lede (owner, 24 Dec: "Exact, with a switch"): in the file since then, the names of every settings file the
     * backup covers, whether it held a value or not (a file with nothing changed is not written at all). Only
     * with this list can a restore tell "left at its default" from "this backup knows nothing of it". An older
     * Lede reads past it.
     */
    private const val COVERS = "_covers"

    fun export(context: Context): String {
        val root = JSONObject()
        root.put(COVERS, JSONArray(FILES))
        for (file in FILES) {
            val all = context.getSharedPreferences(file, Context.MODE_PRIVATE).all
            if (all.isEmpty()) continue
            val obj = JSONObject()
            for ((k, v) in all) {
                if (k in SKIP[file].orEmpty() || v == null) continue
                if (v is Float && !v.isFinite()) continue // JSON has no such number; it would stop the whole backup
                if (v is Set<*>) { // a list of text (since 24 Dec); an older Lede skips a kind it does not know
                    obj.put(k, JSONObject().put("t", "ss").put("v", JSONArray(v.filterIsInstance<String>().sorted())))
                    continue
                }
                val type = when (v) { is Boolean -> "b"; is Int -> "i"; is Long -> "l"; is Float -> "f"; is String -> "s"; else -> continue }
                obj.put(k, JSONObject().put("t", type).put("v", v))
            }
            root.put(file, obj)
        }
        return root.toString()
    }

    private fun covered(root: JSONObject): Set<String>? =
        root.optJSONArray(COVERS)?.let { a -> (0 until a.length()).mapNotNull { a.opt(it) as? String }.toSet() }

    /** Whether this backup can replace the looks: only one that says which files it covers. Never throws. */
    fun canReplaceLooks(text: String): Boolean = runCatching { covered(JSONObject(text)) != null }.getOrDefault(false)

    /**
     * Writes the backup's settings over what is here. With [replaceLooks], and only for a backup that says what it
     * covers, the look files ([SettingsFiles.looks]) end up exactly as in the backup: a value this phone has and
     * the backup does not is removed, so it is back at Lede's own. Never removed: what [SKIP] names (this phone's
     * own counters), anything outside the look files, and a value whose entry in the backup cannot be trusted.
     */
    fun restore(context: Context, text: String, replaceLooks: Boolean = false) {
        val root = JSONObject(text)
        val replace = if (replaceLooks) covered(root).orEmpty().intersect(SettingsFiles.looks.toSet()) else emptySet()
        val named = root.keys().asSequence().toList()
        for (file in (named + replace).distinct()) {
            if (file !in FILES) continue // never write a file it didn't come from (or the online AI one)
            val obj = root.optJSONObject(file)
            if (root.has(file) && obj == null) continue // not a set of values: this file is left as it is
            val prefs = context.getSharedPreferences(file, Context.MODE_PRIVATE)
            val had = prefs.all
            val skip = SKIP[file].orEmpty()
            val bring = LinkedHashMap<String, Any>() // what the backup brings, read and checked before anything is touched
            val doubtful = HashSet<String>()         // named by the backup, but not usable: what is here stays
            if (obj != null) for (k in obj.keys()) {
                if (k in skip) continue
                val e = obj.optJSONObject(k)
                // A value kept here as one kind (a number, say) is never replaced by another kind (text): the app
                // would stop the next time it read it. A file made by hand or by another version can hold such a pair.
                val kind = when (had[k]) { null -> null; is Boolean -> "b"; is Int -> "i"; is Long -> "l"; is Float -> "f"; is String -> "s"; is Set<*> -> "ss"; else -> "?" }
                // One value that does not read as its kind is left out; the others still come back.
                val v: Any? = if (e == null || (kind != null && kind != e.optString("t"))) null else when (e.optString("t")) {
                    "b" -> e.opt("v") as? Boolean
                    "i" -> (e.opt("v") as? Number)?.toInt()
                    "l" -> (e.opt("v") as? Number)?.toLong()
                    "f" -> (e.opt("v") as? Number)?.toFloat()
                    "s" -> e.opt("v") as? String
                    "ss" -> e.optJSONArray("v")?.let { a -> (0 until a.length()).mapNotNull { a.opt(it) as? String }.toSet() }
                    else -> null
                }
                if (v != null) bring[k] = v else doubtful += k
            }
            prefs.edit {
                // Only keys that are not written below are removed, so the order of removing and writing cannot matter.
                if (file in replace) for (k in had.keys) if (k !in skip && k !in bring && k !in doubtful) remove(k)
                for ((k, v) in bring) when (v) {
                    is Boolean -> putBoolean(k, v)
                    is Int -> putInt(k, v)
                    is Long -> putLong(k, v)
                    is Float -> putFloat(k, v)
                    is String -> putString(k, v)
                    is Set<*> -> putStringSet(k, v.filterIsInstance<String>().toSet())
                }
            }
        }
    }
}
