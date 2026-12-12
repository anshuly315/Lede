package me.ash.reader.brief.triage

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import me.ash.reader.brief.motion.MotionExtras
import me.ash.reader.brief.motion.TriageDeck

/**
 * Lede (owner, 12 Dec, "Brief You ideas" phase 4): how Triage shows the unread articles.
 * Cards (one card at a time, the default) and Deck are the two existing card looks (kept in
 * [MotionExtras.deck], so Advanced settings → Motion agrees); Headlines is six headlines a page.
 * The choice is in Triage settings and in Triage's own top bar. Prefs `triage`, key `mode`.
 */
enum class TriageMode(val label: String, val description: String) {
    Cards("Cards", "One card at a time, swiped four ways"),
    Deck("Deck", "Cards in a deck, two more peeking out"),
    Headlines("Headlines", "Six headlines a page: keep a few, the rest are marked read"),
}

object TriageModes {
    private const val PREFS = "triage"
    private const val KEY = "mode"

    /** The mode in use (Compose state, so Triage changes at once). */
    var current by mutableStateOf(TriageMode.Cards)
        private set

    fun init(context: Context) {
        MotionExtras.init(context)
        current = when {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null) == TriageMode.Headlines.name -> TriageMode.Headlines
            MotionExtras.deck == TriageDeck.Deck -> TriageMode.Deck
            else -> TriageMode.Cards
        }
    }

    fun set(context: Context, mode: TriageMode) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, mode.name).apply()
        if (mode != TriageMode.Headlines) MotionExtras.setDeck(context, if (mode == TriageMode.Deck) TriageDeck.Deck else TriageDeck.Single)
        current = mode
    }
}
