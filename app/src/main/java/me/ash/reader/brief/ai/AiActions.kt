package me.ash.reader.brief.ai

import android.content.Context
import androidx.core.content.edit
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject
import me.ash.reader.brief.backup.ledePrefs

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

    /** What each of Lede's own actions gives you. Its row in Settings showed the first two lines of a long instruction, cut off (owner, 25 Dec). */
    private val says = mapOf(
        "keywords" to "The main topics, people and places",
        "simple" to "In plain words, for someone new to the topic",
        "facts" to "The facts and numbers, most important first",
        "t_eli5" to "Five short sentences with an everyday comparison",
        "t_background" to "The history and context, then what is new",
        "t_terms" to "Technical words and abbreviations, each explained",
        "t_questions" to "Three important questions it leaves open",
        "t_claims" to "Each main claim, and the evidence given for it",
        "t_sides" to "Who disagrees, and what each side says",
        "t_numbers" to "What each number measures and compares to",
        "t_bias" to "Its choice of words, what it stresses and what it leaves out",
        "t_clinical" to "Who it applies to, what changes, how strong the evidence is",
        "t_study" to "Who took part, what was compared, the main result, the limits",
        "t_teach" to "Four points for students and a question to discuss",
        "t_actions" to "Practical steps a reader could take",
        "t_vocab" to "Eight words for a language learner, with their meaning",
        "t_tweet" to "The whole article in one sentence",
        "t_headline" to "A calm headline of under 12 words",
    )

    /** The line under [action]'s name: what it gives you, or your own words, whole, once you wrote or changed them. */
    fun line(action: AiAction): String =
        (defaults + templates.flatMap { it.second }).firstOrNull { it.prompt == action.prompt }?.let { says[it.id] } ?: action.prompt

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

    private fun prefs(context: Context) = context.applicationContext.ledePrefs(PREFS)

    // Lede: Auto AI action, run when an article opens: "" = off, "summary" = the summary only,
    // or an action's id (the summary opens with that action run under it).
    private const val KEY_AUTO = "auto_action"
    const val AUTO_SUMMARY = "summary"

    fun autoAction(context: Context): String = prefs(context).getString(KEY_AUTO, "") ?: ""

    fun setAutoAction(context: Context, value: String) = prefs(context).edit { putString(KEY_AUTO, value) }

    /** The name shown for the auto setting. */
    fun autoLabel(context: Context): String {
        init(context)
        return when (val v = autoAction(context)) {
            "" -> "Off"
            AUTO_SUMMARY -> "Summary"
            else -> _list.value.firstOrNull { it.id == v }?.let { "Summary + ${it.name}" } ?: "Off"
        }
    }

    // Lede: after each refresh the AI picks a few articles worth reading from what is new today.
    private const val KEY_PICKS = "picks_after_refresh"
    private const val KEY_STAR_PICKS = "star_picks"

    fun picksAfterRefresh(context: Context): Boolean = prefs(context).getBoolean(KEY_PICKS, false)

    fun setPicksAfterRefresh(context: Context, on: Boolean) = prefs(context).edit { putBoolean(KEY_PICKS, on) }

    fun starPicks(context: Context): Boolean = prefs(context).getBoolean(KEY_STAR_PICKS, false)

    fun setStarPicks(context: Context, on: Boolean) = prefs(context).edit { putBoolean(KEY_STAR_PICKS, on) }

    /** Lede: ready-made actions to add with one tap (Smart RSS-style template library). */
    val templates: List<Pair<String, List<AiAction>>> = listOf(
        "Understand" to listOf(
            AiAction("t_eli5", "Explain like I'm 12", "Explain this article to a curious 12-year-old in 5 short sentences, with one everyday comparison.", false),
            AiAction("t_background", "Background", "What background does a reader need to understand this article? Give 3 to 5 short bullet points about the history and context, then one line on what is new here."),
            AiAction("t_terms", "Hard words", "List the technical words and abbreviations in this article with a plain one-line meaning for each."),
            AiAction("t_questions", "Questions to ask", "What are the 3 most important questions this article leaves unanswered? One line each."),
        ),
        "Check" to listOf(
            AiAction("t_claims", "Check the claims", "List the main claims in this article. For each, say what evidence the article gives (a source, data, a quote, or none). Do not judge whether they are true beyond what the article says."),
            AiAction("t_sides", "Both sides", "Who disagrees about this story, and what does each side say? Use only what the article reports; say if only one side is given."),
            AiAction("t_numbers", "Numbers in context", "List every number in this article and say in a few words what each one measures and compares to, if the article says."),
            AiAction("t_bias", "Tone and framing", "Describe the article's tone and framing in 3 short bullet points: word choices, what is emphasised, and what is left out, using only the text."),
        ),
        "Work and study" to listOf(
            AiAction("t_clinical", "Clinical takeaways", "If this article is about health or medicine, give the clinical takeaways for a doctor in 3 bullet points: who it applies to, what changes in practice, and the strength of the evidence (study type and size if given). If it is not about health, say so."),
            AiAction("t_study", "Study design", "If this article reports a study, give: design, participants (number and who), what was compared, main result with numbers, and limitations mentioned. Otherwise say it reports no study."),
            AiAction("t_teach", "Teaching points", "Turn this article into 4 teaching points for students, each one sentence, plus one question to start a discussion."),
            AiAction("t_actions", "What to do", "List practical actions a reader could take after reading this article, as short bullet points. Only use what the article supports."),
        ),
        "Language" to listOf(
            AiAction("t_vocab", "Useful words", "Pick 8 useful words or phrases from this article for a language learner, in {language}, each with a short English meaning."),
            AiAction("t_tweet", "In one line", "Say what this article is about in one sentence of at most 25 words."),
            AiAction("t_headline", "Plain headline", "Write a plain, non-sensational headline for this article, under 12 words."),
        ),
    )

    fun addTemplate(context: Context, t: AiAction) = add(context, t.name, t.prompt)
}
