package me.ash.reader.brief.motion

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit
import me.ash.reader.ui.component.base.RYSwitch
import me.ash.reader.ui.page.settings.SettingItem

/** Lede (9 Dec): how the hold menu opens. */
enum class HoldStyle(val label: String) { Jelly("Grows with a wobble"), Flip("Flip in, row by row") }

/** Lede (9 Dec, #23): what happens to the list when a story opens. */
enum class OpenStyle(val label: String) { Grow("The story grows out of its row"), Part("The other stories part around it") }

/** Lede (9 Dec, Yalantis Koloda): how Triage's card stack looks. */
enum class TriageDeck(val label: String) { Single("One card waiting behind"), Deck("A deck, two more cards peeking out") }

/** Lede (8 Dec motion batch): what pulling down to sync looks like on the article lists. */
enum class PullStyle(val label: String) { Look("Follows the look"), Elastic("Elastic") }

/**
 * Lede (8 Dec motion batch, from the fantastic-ios-animation list): the few motion choices that
 * are rarely changed and live in Advanced settings → Motion. Everything else in the batch simply
 * follows App animations ([me.ash.reader.brief.ui.style.LedeMotion]). Prefs `lede_motion_extras`.
 */
object MotionExtras {
    private const val FILE = "lede_motion_extras"
    private var ready = false

    var pull by mutableStateOf(PullStyle.Look)
        private set
    var hold by mutableStateOf(HoldStyle.Jelly)
        private set
    var deck by mutableStateOf(TriageDeck.Single)
        private set
    var open by mutableStateOf(OpenStyle.Grow)
        private set
    /** #26: the Pictures layout as a pinboard (two uneven columns) instead of even pairs. */
    var pinboard by mutableStateOf(false)
        private set
    /** #39: shake the phone to undo the last mark read / star (off by default). */
    var shakeUndo by mutableStateOf(false)
        private set
    /** #29: big pictures tilt with the phone (off by default: it listens to the motion sensor). */
    var tilt by mutableStateOf(false)
        private set
    /** Confetti when the Unread list empties: off by default. */
    var confetti by mutableStateOf(false)
        private set

    fun init(context: Context) {
        if (ready) return
        val p = prefs(context)
        pull = PullStyle.entries.firstOrNull { it.name == p.getString("pull", null) } ?: PullStyle.Look
        confetti = p.getBoolean("confetti", false)
        hold = HoldStyle.entries.firstOrNull { it.name == p.getString("hold", null) } ?: HoldStyle.Jelly
        tilt = p.getBoolean("tilt", false)
        shakeUndo = p.getBoolean("shakeUndo", false)
        pinboard = p.getBoolean("pinboard", false)
        open = OpenStyle.entries.firstOrNull { it.name == p.getString("open", null) } ?: OpenStyle.Grow
        deck = TriageDeck.entries.firstOrNull { it.name == p.getString("deck", null) } ?: TriageDeck.Single
        ready = true
    }

    fun setPull(context: Context, value: PullStyle) { init(context); pull = value; prefs(context).edit { putString("pull", value.name) } }
    fun setHold(context: Context, value: HoldStyle) { init(context); hold = value; prefs(context).edit { putString("hold", value.name) } }
    fun setPinboard(context: Context, value: Boolean) {
        init(context)
        if (value != pinboard) ListMotion.layoutChanged()
        pinboard = value; prefs(context).edit { putBoolean("pinboard", value) }
    }
    fun setShakeUndo(context: Context, value: Boolean) { init(context); shakeUndo = value; prefs(context).edit { putBoolean("shakeUndo", value) } }
    fun setTilt(context: Context, value: Boolean) { init(context); tilt = value; prefs(context).edit { putBoolean("tilt", value) } }
    fun setOpen(context: Context, value: OpenStyle) { init(context); open = value; prefs(context).edit { putString("open", value.name) } }
    fun setDeck(context: Context, value: TriageDeck) { init(context); deck = value; prefs(context).edit { putString("deck", value.name) } }
    fun setConfetti(context: Context, value: Boolean) { init(context); confetti = value; prefs(context).edit { putBoolean("confetti", value) } }

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
}

/** The rows in Advanced settings → Motion (tapping a choice row steps to the next choice). */
@Composable
fun MotionExtrasRows() {
    val context = LocalContext.current
    MotionExtras.init(context)
    SettingItem(
        title = "Hold menu",
        desc = MotionExtras.hold.label,
        icon = Icons.Outlined.TouchApp,
        onClick = { MotionExtras.setHold(context, HoldStyle.entries[(MotionExtras.hold.ordinal + 1) % HoldStyle.entries.size]) },
    ) {}
    SettingItem(
        title = "Pull to sync",
        desc = MotionExtras.pull.label + ". Elastic stretches the top edge like a sheet of liquid",
        icon = Icons.Outlined.Refresh,
        onClick = { MotionExtras.setPull(context, PullStyle.entries[(MotionExtras.pull.ordinal + 1) % PullStyle.entries.size]) },
    ) {}
    SettingItem(
        title = "Pictures layout as a pinboard",
        desc = "The Pictures layout in two uneven columns, packed like a pinboard, instead of even pairs",
        icon = Icons.Outlined.Dashboard,
        onClick = { MotionExtras.setPinboard(context, !MotionExtras.pinboard) },
    ) {
        RYSwitch(activated = MotionExtras.pinboard) { MotionExtras.setPinboard(context, !MotionExtras.pinboard) }
    }
    SettingItem(
        title = "Opening a story",
        desc = MotionExtras.open.label,
        icon = Icons.Outlined.OpenInFull,
        onClick = { MotionExtras.setOpen(context, OpenStyle.entries[(MotionExtras.open.ordinal + 1) % OpenStyle.entries.size]) },
    ) {}
    SettingItem(
        title = "Triage cards",
        desc = MotionExtras.deck.label + ". Deck stacks them like a hand of cards that tilt from below",
        icon = Icons.Outlined.Style,
        onClick = { MotionExtras.setDeck(context, TriageDeck.entries[(MotionExtras.deck.ordinal + 1) % TriageDeck.entries.size]) },
    ) {}
    SettingItem(
        title = "Shake to undo",
        desc = "Shake the phone to undo the last story you marked read or starred (within 30 seconds)",
        icon = Icons.Outlined.Vibration,
        onClick = { MotionExtras.setShakeUndo(context, !MotionExtras.shakeUndo) },
    ) {
        RYSwitch(activated = MotionExtras.shakeUndo) { MotionExtras.setShakeUndo(context, !MotionExtras.shakeUndo) }
    }
    SettingItem(
        title = "Tilt pictures with the phone",
        desc = "Big pictures shift a little as you tilt the phone, like a window. Uses the motion sensor",
        icon = Icons.Outlined.ScreenRotation,
        onClick = { MotionExtras.setTilt(context, !MotionExtras.tilt) },
    ) {
        RYSwitch(activated = MotionExtras.tilt) { MotionExtras.setTilt(context, !MotionExtras.tilt) }
    }
    SettingItem(
        title = "Confetti when all caught up",
        desc = "A short burst in your colours when the last unread story is read",
        icon = Icons.Outlined.AutoAwesome,
        onClick = { MotionExtras.setConfetti(context, !MotionExtras.confetti) },
    ) {
        RYSwitch(activated = MotionExtras.confetti) { MotionExtras.setConfetti(context, !MotionExtras.confetti) }
    }
}
