package me.ash.reader.brief.backup

import android.content.Context
import androidx.core.content.edit
import org.json.JSONObject

/**
 * Lede: the app's own settings files in the backup (`lede_settings.json`): looks, glass, gestures,
 * AI actions, read aloud and the player. Left out on purpose: the online AI settings (the key is
 * locked to this phone and must never be in a file), the speech engine and voice (they may not
 * exist on another phone), and which article was open.
 */
object LedeSettingsBackup {
    const val ENTRY = "lede_settings.json"

    private val FILES = listOf("brief_look", "brief_style", "brief_glass", "brief_player", "lede_ai_actions", "lede_gestures", "read_aloud", "translate", "notification_digest", "lede_learn", "lede_pronunciation", "lede_voice_eq", "lede_settings_header")
    private val SKIP = mapOf("read_aloud" to setOf("engine", "voice"), "lede_gestures" to setOf("lastArticle"))

    fun export(context: Context): String {
        val root = JSONObject()
        for (file in FILES) {
            val all = context.getSharedPreferences(file, Context.MODE_PRIVATE).all
            if (all.isEmpty()) continue
            val obj = JSONObject()
            for ((k, v) in all) {
                if (k in SKIP[file].orEmpty() || v == null) continue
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
            context.getSharedPreferences(file, Context.MODE_PRIVATE).edit {
                for (k in obj.keys()) {
                    if (k in SKIP[file].orEmpty()) continue
                    val e = obj.getJSONObject(k)
                    when (e.getString("t")) {
                        "b" -> putBoolean(k, e.getBoolean("v"))
                        "i" -> putInt(k, e.getInt("v"))
                        "l" -> putLong(k, e.getLong("v"))
                        "f" -> putFloat(k, e.getDouble("v").toFloat())
                        "s" -> putString(k, e.getString("v"))
                    }
                }
            }
        }
    }
}
