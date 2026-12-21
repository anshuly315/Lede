package me.ash.reader.brief.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import me.ash.reader.ui.component.base.RYSwitch
import me.ash.reader.ui.component.base.Subtitle
import me.ash.reader.ui.page.settings.SettingItem

/**
 * Lede (owner, 6 Dec): Gestures → Haptics. How strongly Lede buzzes (Off / Light / Strong), a Try it row
 * that plays each kind in turn, and a switch for each kind of feedback.
 */
@Composable
fun HapticsSettingsSection() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    LedeHaptics.init(context)
    val on = LedeHaptics.strength != HapticStrength.Off
    // Lede (owner, 21 Dec, note 17): short by default (strength, Try it); what buzzes opens on a hold of the heading.
    val whatOpen = rememberHoldOpen(listOf("Taps on buttons, tiles and chips", "Switches and sliders (ticks)", "Swipes and pulls past the line", "Holds and menus"))
    RevealSubtitle("Haptics", open = whatOpen.value, onToggle = { whatOpen.value = !whatOpen.value })
    SettingGroup {
        Text(
            "How strongly Lede buzzes on taps, swipes and holds.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
        )
        JoinedChoices(
            count = HapticStrength.entries.size,
            selected = LedeHaptics.strength.ordinal,
            onPick = { LedeHaptics.setStrength(context, HapticStrength.entries[it]) },
            modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 8.dp),
        ) { i, _ ->
            Text(HapticStrength.entries[i].label, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
        }
        SettingItem(
            title = "Try it",
            desc = "A tap, a tick, a swipe past the line, a hold",
            enabled = on,
            onClick = {
                scope.launch {
                    LedeHaptics.tap(); delay(450)
                    LedeHaptics.tick(); delay(450)
                    LedeHaptics.threshold(); delay(550)
                    LedeHaptics.hold()
                }
            },
        ) {}
    }
    HoldOptions(whatOpen.value, "What buzzes") {
        SettingItem(
            title = "Taps on buttons, tiles and chips",
            enabled = on,
            onClick = { LedeHaptics.setTaps(context, !LedeHaptics.taps) },
        ) { RYSwitch(activated = LedeHaptics.taps, enable = on) { LedeHaptics.setTaps(context, !LedeHaptics.taps) } }
        SettingItem(
            title = "Switches and sliders (ticks)",
            enabled = on,
            onClick = { LedeHaptics.setTicks(context, !LedeHaptics.ticks) },
        ) { RYSwitch(activated = LedeHaptics.ticks, enable = on) { LedeHaptics.setTicks(context, !LedeHaptics.ticks) } }
        SettingItem(
            title = "Swipes and pulls past the line",
            enabled = on,
            onClick = { LedeHaptics.setSwipes(context, !LedeHaptics.swipes) },
        ) { RYSwitch(activated = LedeHaptics.swipes, enable = on) { LedeHaptics.setSwipes(context, !LedeHaptics.swipes) } }
        SettingItem(
            title = "Holds and menus",
            enabled = on,
            onClick = { LedeHaptics.setHolds(context, !LedeHaptics.holds) },
        ) { RYSwitch(activated = LedeHaptics.holds, enable = on) { LedeHaptics.setHolds(context, !LedeHaptics.holds) } }
    }
    Spacer(Modifier.height(24.dp))
}
