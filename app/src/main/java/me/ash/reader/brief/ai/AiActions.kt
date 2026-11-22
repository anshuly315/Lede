package me.ash.reader.brief.ai

import android.content.Context
import androidx.core.content.edit
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject

/** Lede: one of your own AI actions: a name and the instruction the AI follows on the article. */
data class AiAction(val id: String, val name: String, val prompt: String, val builtIn: Boolean = false)

/**
 * Lede: your AI actions, in your order. They show as buttons under an article's summary; tapping
 * one runs its instruction on the article. Kept on the phone (a small JSON list in preferences).
 */
object AiActions {
    private const val PREFS = "lede_ai_actions"
    private const val KEY = "actions"

    val defaults = listOf(
        AiAction("keywords", "Keywords", "List the main topics, people, places and organisations in this article as short bullet points. No explanations.", true),
        AiAction("simple", "Explain simply", "Explain this article in plain, simple words for someone new to the topic, in at most 5 short sentences.", true),
        AiAction("facts", "Key facts", "List the key facts and numbers in this article as short bullet points, most important first. Only use what the article says.", true),
    )

    private val _list = MutableStateFlow<List<AiAction>>(emptyList())
    val list: StateFlow<List<AiAction>> get() = _list
    private var ready = false

    fun init(context: Context) {
        if (ready) return
        ready = true
        val raw = prefs(context).getString(KEY, null)
        _list.value = if (raw == null) defaults else runCatching { parse(raw) }.getOrDefault(defaults)
    }

    fun add(context: Context, name: String, prompt: String) =
        save(context, _list.value + AiAction(UUID.randomUUID().toString(), name.trim(), prompt.trim()))

    fun update(context: Context, action: AiAction, name: String, prompt: String) =
        save(context, _list.value.map { if (it.id == action.id) it.copy(name = name.trim(), prompt = prompt.trim()) else it })

    fun delete(context: Context, action: AiAction) = save(context, _list.value.filterNot { it.id == action.id })

    fun move(context: Context, from: Int, to: Int) {
        val l = _list.value.toMutableList()
        if (from !in l.indices || to !in l.indices || from == to) return
        l.add(to, l.removeAt(from))
        save(context, l)
    }

    fun reset(context: Context) = save(context, defaults)

    /** An action is "edited" if it is a default whose words were changed. */
    fun edited(action: AiAction): Boolean =
        action.builtIn && defaults.firstOrNull { it.id == action.id }?.let { it.name != action.name || it.prompt != action.prompt } == true

    private fun save(context: Context, l: List<AiAction>) {
        _list.value = l
        prefs(context).edit { putString(KEY, JSONArray(l.map { JSONObject().put("id", it.id).put("name", it.name).put("prompt", it.prompt).put("builtIn", it.builtIn) }).toString()) }
    }

    private fun parse(raw: String): List<AiAction> {
        val a = JSONArray(raw)
        return (0 until a.length()).map { i ->
            val o = a.getJSONObject(i)
            AiAction(o.getString("id"), o.getString("name"), o.getString("prompt"), o.optBoolean("builtIn"))
        }
    }

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
