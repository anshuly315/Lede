package me.ash.reader.brief.feeds

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit

/**
 * Lede (owner, 17-19 Dec): the Feeds page's top card has three looks to pick from. [Art] is the
 * card with the sun and moon artwork (14 Dec), [Greeting] a Brief You-style greeting with the big
 * count, [Plain] the card as it was before the artwork. The words, the tap, the hold for the gist
 * and Triage and the "Busiest" line are the same in all three. Chosen on Settings → Feeds page.
 */
enum class TopCardLook(val label: String, val desc: String) {
    Art("Lede art", "Sun by day, moon by night"),
    Greeting("Greeting", "A greeting, the big count and \"triage them\""),
    Plain("Plain", "The card without artwork"),
}

object TopCard {
    var look by mutableStateOf(TopCardLook.Art)
        private set
    private var ready = false

    fun init(context: Context) {
        if (ready) return
        ready = true
        look = runCatching { TopCardLook.valueOf(prefs(context).getString("look", null)!!) }.getOrDefault(TopCardLook.Art)
    }

    fun set(context: Context, value: TopCardLook) {
        look = value
        prefs(context).edit { putString("look", value.name) }
    }

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences("lede_top_card", Context.MODE_PRIVATE)
}

/** What the Greeting look shows beside the card's usual words. */
data class TopCardNumbers(val count: Int, val feeds: Int, val groups: Int)
