package me.ash.reader.brief.readaloud

import android.content.Context
import androidx.compose.runtime.mutableStateListOf
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject
import me.ash.reader.brief.backup.ledePrefs

/**
 * Lede: pronunciation rules for read aloud (like AstraRead's): tell every voice how to say a name or a
 * word. A rule changes only what is heard, never the article. "Say it as" left empty skips the word
 * (handy for things like "[Ding!]"). Whole words only, any capitals.
 */
object Pronunciation {
    data class Rule(val word: String, val sayAs: String)

    /** The rules, newest first. */
    val rules = mutableStateListOf<Rule>()

    private var ready = false
    private var compiled: List<Pair<Regex, String>> = emptyList()

    fun init(context: Context) {
        if (ready) return
        ready = true
        val json = prefs(context).getString("rules", null) ?: return
        runCatching {
            val a = JSONArray(json)
            for (i in 0 until a.length()) a.getJSONObject(i).let { rules += Rule(it.getString("word"), it.optString("sayAs")) }
        }
        compile()
    }

    fun add(context: Context, word: String, sayAs: String) {
        init(context)
        val w = word.trim()
        if (w.isEmpty()) return
        rules.removeAll { it.word.equals(w, ignoreCase = true) }
        rules.add(0, Rule(w, sayAs.trim()))
        save(context)
    }

    fun remove(context: Context, rule: Rule) {
        init(context)
        rules.remove(rule)
        save(context)
    }

    /** [text] as it should be heard. */
    fun apply(context: Context, text: String): String {
        init(context)
        if (compiled.isEmpty()) return text
        var out = text
        for ((re, sayAs) in compiled) out = re.replace(out, Regex.escapeReplacement(sayAs))
        return out.replace(Regex(" {2,}"), " ")
    }

    private fun compile() {
        compiled = rules.map { r ->
            // Whole words: not inside a longer word (letters or digits on either side).
            Regex("(?<![\\p{L}\\p{N}])" + Regex.escape(r.word) + "(?![\\p{L}\\p{N}])", RegexOption.IGNORE_CASE) to r.sayAs
        }
    }

    private fun save(context: Context) {
        compile()
        val a = JSONArray()
        rules.forEach { a.put(JSONObject().put("word", it.word).put("sayAs", it.sayAs)) }
        prefs(context).edit { putString("rules", a.toString()) }
    }

    private fun prefs(context: Context) = context.applicationContext.ledePrefs("lede_pronunciation")
}
