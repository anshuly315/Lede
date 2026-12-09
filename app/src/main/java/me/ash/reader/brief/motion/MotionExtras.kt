package me.ash.reader.brief.motion

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.outlined.UnfoldMore
import androidx.compose.material.icons.outlined.ViewAgenda // Lede (9 Dec): uneven layouts
import androidx.compose.material.icons.outlined.AutoAwesomeMosaic
import androidx.compose.material.icons.outlined.Subject
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit
import me.ash.reader.ui.component.base.RYSwitch
import me.ash.reader.ui.page.settings.SettingItem

/** Lede (8 Dec motion batch): how a lead story's similar stories show. */
enum class SimilarStyle(val label: String) { Strip("Sideways strip"), Unfold("Unfold underneath") }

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

    var similar by mutableStateOf(SimilarStyle.Strip)
        private set
    var pull by mutableStateOf(PullStyle.Look)
        private set
    var hold by mutableStateOf(HoldStyle.Jelly)
        private set
    /** Pocket AI's actions fan out from the AI pill when it is held (on by default). */
    var fan by mutableStateOf(true)
        private set
    var deck by mutableStateOf(TriageDeck.Single)
        private set
    var open by mutableStateOf(OpenStyle.Grow)
        private set
    /** #26: the Pictures layout as a pinboard (two uneven columns) instead of even pairs. */
    var pinboard by mutableStateOf(false)
        private set
    /** Lede (9 Dec, 2A): the Cards layout in two uneven columns, like the pinboard. */
    var unevenCards by mutableStateOf(false)
        private set
    /** Lede (9 Dec, 2B): the Magazine layout with a rhythm: a wide story, two rows, a pair, a row with the picture flipped. */
    var magazineRhythm by mutableStateOf(false)
        private set
    /** Lede (9 Dec, 2C): the Text only layout as two uneven columns of tiles, each as long as its story's lead. */
    var unevenText by mutableStateOf(false)
        private set
    /** Lede (9 Dec, 2D): in a folder, each feed with a layout of its own keeps it, so the list is mixed. */
    var mixedFolder by mutableStateOf(false)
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
        similar = SimilarStyle.entries.firstOrNull { it.name == p.getString("similar", null) } ?: SimilarStyle.Strip
        pull = PullStyle.entries.firstOrNull { it.name == p.getString("pull", null) } ?: PullStyle.Look
        confetti = p.getBoolean("confetti", false)
        hold = HoldStyle.entries.firstOrNull { it.name == p.getString("hold", null) } ?: HoldStyle.Jelly
        fan = p.getBoolean("fan", true)
        tilt = p.getBoolean("tilt", false)
        pinboard = p.getBoolean("pinboard", false)
        unevenCards = p.getBoolean("uneven_cards", false)
        magazineRhythm = p.getBoolean("magazine_rhythm", false)
        unevenText = p.getBoolean("uneven_text", false)
        mixedFolder = p.getBoolean("mixed_folder", false)
        open = OpenStyle.entries.firstOrNull { it.name == p.getString("open", null) } ?: OpenStyle.Grow
        deck = TriageDeck.entries.firstOrNull { it.name == p.getString("deck", null) } ?: TriageDeck.Single
        ready = true
    }

    fun setSimilar(context: Context, value: SimilarStyle) { init(context); similar = value; prefs(context).edit { putString("similar", value.name) } }
    fun setPull(context: Context, value: PullStyle) { init(context); pull = value; prefs(context).edit { putString("pull", value.name) } }
    fun setHold(context: Context, value: HoldStyle) { init(context); hold = value; prefs(context).edit { putString("hold", value.name) } }
    fun setFan(context: Context, value: Boolean) { init(context); fan = value; prefs(context).edit { putBoolean("fan", value) } }
    fun setPinboard(context: Context, value: Boolean) {
        init(context)
        if (value != pinboard) ListMotion.layoutChanged()
        pinboard = value; prefs(context).edit { putBoolean("pinboard", value) }
    }
    fun setUnevenCards(context: Context, value: Boolean) { init(context); if (value != unevenCards) ListMotion.layoutChanged(); unevenCards = value; prefs(context).edit { putBoolean("uneven_cards", value) } }
    fun setMagazineRhythm(context: Context, value: Boolean) { init(context); if (value != magazineRhythm) ListMotion.layoutChanged(); magazineRhythm = value; prefs(context).edit { putBoolean("magazine_rhythm", value) } }
    fun setUnevenText(context: Context, value: Boolean) { init(context); if (value != unevenText) ListMotion.layoutChanged(); unevenText = value; prefs(context).edit { putBoolean("uneven_text", value) } }
    fun setMixedFolder(context: Context, value: Boolean) { init(context); if (value != mixedFolder) ListMotion.layoutChanged(); mixedFolder = value; prefs(context).edit { putBoolean("mixed_folder", value) } }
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
        title = "Similar stories",
        desc = MotionExtras.similar.label + ". Unfold opens them under the lead story like folded paper",
        icon = Icons.Outlined.UnfoldMore,
        onClick = { MotionExtras.setSimilar(context, SimilarStyle.entries[(MotionExtras.similar.ordinal + 1) % SimilarStyle.entries.size]) },
    ) {}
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
    // Lede (9 Dec): the pinboard's uneven feel for the other layouts, and mixed folders.
    SettingItem(
        title = "Cards layout, uneven",
        desc = "Cards in two uneven columns: tall pictures, short ones, and stories without a picture as text cards",
        icon = Icons.Outlined.ViewAgenda,
        onClick = { MotionExtras.setUnevenCards(context, !MotionExtras.unevenCards) },
    ) {
        RYSwitch(activated = MotionExtras.unevenCards) { MotionExtras.setUnevenCards(context, !MotionExtras.unevenCards) }
    }
    SettingItem(
        title = "Magazine layout with a rhythm",
        desc = "A wide story, two rows, a pair side by side, then a row with the picture on the other side, over and over",
        icon = Icons.Outlined.AutoAwesomeMosaic,
        onClick = { MotionExtras.setMagazineRhythm(context, !MotionExtras.magazineRhythm) },
    ) {
        RYSwitch(activated = MotionExtras.magazineRhythm) { MotionExtras.setMagazineRhythm(context, !MotionExtras.magazineRhythm) }
    }
    SettingItem(
        title = "Text layout as a pinboard",
        desc = "Text only stories as tiles in two uneven columns, each as long as its story's opening lines",
        icon = Icons.Outlined.Subject,
        onClick = { MotionExtras.setUnevenText(context, !MotionExtras.unevenText) },
    ) {
        RYSwitch(activated = MotionExtras.unevenText) { MotionExtras.setUnevenText(context, !MotionExtras.unevenText) }
    }
    SettingItem(
        title = "Folders show each feed's own look",
        desc = "In a folder, a feed with a layout of its own (feed options → View) keeps it, so one list mixes looks",
        icon = Icons.Outlined.FolderOpen,
        onClick = { MotionExtras.setMixedFolder(context, !MotionExtras.mixedFolder) },
    ) {
        RYSwitch(activated = MotionExtras.mixedFolder) { MotionExtras.setMixedFolder(context, !MotionExtras.mixedFolder) }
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
        title = "Tilt pictures with the phone",
        desc = "Big pictures shift a little as you tilt the phone, like a window. Uses the motion sensor",
        icon = Icons.Outlined.ScreenRotation,
        onClick = { MotionExtras.setTilt(context, !MotionExtras.tilt) },
    ) {
        RYSwitch(activated = MotionExtras.tilt) { MotionExtras.setTilt(context, !MotionExtras.tilt) }
    }
    SettingItem(
        title = "Pocket AI fan-out",
        desc = "Hold the AI button and its styles fly out around it. Off: holding opens AI settings",
        icon = Icons.Outlined.AutoAwesome,
        onClick = { MotionExtras.setFan(context, !MotionExtras.fan) },
    ) {
        RYSwitch(activated = MotionExtras.fan) { MotionExtras.setFan(context, !MotionExtras.fan) }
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
