package me.ash.reader.brief.feeds

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import me.ash.reader.brief.backup.ledePrefs

/**
 * Lede (owner, 17-19 Dec): the Feeds page's top card has three looks to pick from. [Art] is the
 * card with the sun and moon artwork (14 Dec), [Greeting] is Brief You's own animated hero card
 * (HomeHero.kt, ported 19 Dec on the owner's word), [Plain] the card as it was before the artwork.
 * Art and Plain keep the hold for the gist and Triage and the "Busiest" line; the Brief You card
 * works as it does in Brief You (tap to open, "triage them" chip on a big pile). Chosen on Settings → Feeds page.
 */
enum class TopCardLook(val label: String, val desc: String) {
    Art("Lede art", "Sun by day, moon by night"),
    Greeting("Greeting", "A greeting and the count in a cookie"), // Lede (owner, 20 Dec): renamed from "Brief You"; it is still Brief You's card (credited in HomeHero.kt and Help)
    Plain("Plain", "The card without artwork"),
    Numbers("Numbers", "The count in serif and the busiest folder, no artwork"), // Lede (owner, 20 Dec, docs/DESIGN-ADDITIONS.md)
}

object TopCard {
    var look by mutableStateOf(TopCardLook.Art) // Lede (owner, 23 Dec): new installs get Numbers, set at the end of first start; existing ones keep Art
        private set
    private var ready = false

    /** Lede (26 Dec, LookReset): reads the settings file again. */
    internal fun readAgain(context: Context) { ready = false; init(context) }

    fun init(context: Context) {
        if (ready) return
        ready = true
        look = runCatching { TopCardLook.valueOf(prefs(context).getString("look", null)!!) }.getOrDefault(TopCardLook.Art)
    }

    fun set(context: Context, value: TopCardLook) {
        look = value
        prefs(context).edit { putString("look", value.name) }
    }

    private fun prefs(context: Context) = context.applicationContext.ledePrefs("lede_top_card")
}
