package me.ash.reader.brief.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.Slideshow
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import kotlinx.coroutines.delay
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.compositeOver
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.LedeHaptics
import me.ash.reader.brief.ui.SelectedLook
import me.ash.reader.brief.ui.selectedLookClip
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.LedeMotion
import me.ash.reader.brief.ui.style.MotionLevel
import me.ash.reader.ui.component.base.RYSwitch
import me.ash.reader.ui.component.base.RadioDialog
import me.ash.reader.ui.component.base.RadioDialogOption
import me.ash.reader.ui.page.settings.SettingItem

/**
 * Lede (owner, 9 Dec, motion mock-up): the shorter Motion panel held open under "Design style".
 * A small looping preview (a story opening in the chosen style), Full / Fast / Off, then four
 * compact tiles that each open their choices. How things move (springy, smooth or still) follows
 * the design style, so there is no separate "Animation style" any more.
 */
@Composable
fun MotionPanel(onOpening: () -> Unit) {
    val context = LocalContext.current
    MotionExtras.init(context)
    LedeMotion.init(context)
    me.ash.reader.brief.splash.OpeningPrefs.init(context)
    var sheet by remember { mutableStateOf<String?>(null) }
    // Lede (owner, 13 Dec): no preview in the panel any more; [MotionPreview] stays unused for now
    // Lede (owner, 12 Dec): E-ink is always still, so only Triage cards (which works without motion) shows there;
    // the other rows come back with the other looks, their choices kept.
    val paper = me.ash.reader.brief.ui.style.BriefStyle.paper

    // Lede (owner, 21 Dec, note 18): Triage cards is set in Startup & alerts only (Triage mode, the same setting).
    // Lede (owner, 21 Dec, notes 1 and 13, remaining-notes board): every row is a plain setting row, so the card is
    // even; a two-choice setting switches in place instead of opening a sheet; shorter names.
    // Lede (owner, 24 Dec): E-ink has two openings now (the icon in ink, or the masthead), so this one row shows there.
    if (paper) StartUpRow(onOpening)
    if (!paper) {
        val levels = listOf(MotionLevel.Full, MotionLevel.Fast, MotionLevel.Off)
        val level = if (LedeMotion.level == MotionLevel.System) MotionLevel.Full else LedeMotion.level
        SettingItem(title = "Speed", icon = Icons.Outlined.Speed, onClick = { LedeMotion.set(context, levels[(levels.indexOf(level) + 1) % levels.size]) }) {
            InlineChoice(listOf("Full", "Fast", "Off"), levels.indexOf(level)) { LedeMotion.set(context, levels[it]) }
        }
        SettingItem(title = "A story opens", desc = MotionExtras.open.label, icon = Icons.Outlined.OpenInFull, onClick = { MotionExtras.setOpen(context, OpenStyle.entries[(MotionExtras.open.ordinal + 1) % OpenStyle.entries.size]) }) {
            InlineChoice(listOf("Grows", "Parts"), MotionExtras.open.ordinal) { MotionExtras.setOpen(context, OpenStyle.entries[it]) }
        }
        SettingItem(title = "Held menus", desc = MotionExtras.hold.label, icon = Icons.Outlined.TouchApp, onClick = { MotionExtras.setHold(context, HoldStyle.entries[(MotionExtras.hold.ordinal + 1) % HoldStyle.entries.size]) }) {
            InlineChoice(listOf("Wobble", "Flip"), MotionExtras.hold.ordinal) { MotionExtras.setHold(context, HoldStyle.entries[it]) }
        }
        StartUpRow(onOpening)
        SettingItem(
            title = "Tilt pictures",
            desc = "Big pictures shift a little as you tilt the phone",
            icon = Icons.Outlined.ScreenRotation,
            onClick = { MotionExtras.setTilt(context, !MotionExtras.tilt) },
        ) { RYSwitch(activated = MotionExtras.tilt) { MotionExtras.setTilt(context, !MotionExtras.tilt) } }
        SettingItem(
            title = "Confetti",
            desc = "A short burst when you are all caught up",
            icon = Icons.Outlined.AutoAwesome,
            onClick = { MotionExtras.setConfetti(context, !MotionExtras.confetti) },
        ) { RYSwitch(activated = MotionExtras.confetti) { MotionExtras.setConfetti(context, !MotionExtras.confetti) } }
    }
}

/** Lede (owner, 21 Dec, note 13): a small set of choices at a row's end, in the shared selected look. */
@Composable
private fun InlineChoice(labels: List<String>, selected: Int, onPick: (Int) -> Unit) {
    val shape = RoundedCornerShape(Corner.Small)
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        labels.forEachIndexed { i, label ->
            val on = i == selected
            Box(
                Modifier.height(36.dp).selectedLookClip(on, shape).clickable { LedeHaptics.tap(); onPick(i) }.padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = SelectedLook.weight(on), color = SelectedLook.content(on), maxLines = 1)
            }
        }
    }
}

/** Full / Fast / Off in the shared selected look. "System" (Android's own speed) shows as Full. */
@Composable
private fun SpeedRow() {
    val context = LocalContext.current
    val shape = RoundedCornerShape(Corner.Small)
    val picks = listOf(MotionLevel.Full to "Full", MotionLevel.Fast to "Fast", MotionLevel.Off to "Off")
    val current = if (LedeMotion.level == MotionLevel.System) MotionLevel.Full else LedeMotion.level
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        picks.forEach { (level, label) ->
            val on = level == current
            Box(
                Modifier.weight(1f).height(44.dp)
                    .selectedLookClip(on, shape)
                    .clickable { LedeHaptics.tap(); LedeMotion.set(context, level) },
                contentAlignment = Alignment.Center,
            ) {
                Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = SelectedLook.weight(on), color = SelectedLook.content(on))
            }
        }
    }
}

@Composable
private fun MotionTile(title: String, value: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier
            .clip(RoundedCornerShape(Corner.Small))
            .background(scheme.surfaceContainerHigh)
            .clickable { LedeHaptics.tap(); onClick() }
            .padding(12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(8.dp))
        Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            value.substringBefore(","), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant,
            maxLines = 2, overflow = TextOverflow.Ellipsis, minLines = 2,
        )
    }
}

private val Scenes = listOf("open" to "Opening a story", "deck" to "Triage cards", "hold" to "Hold menu")

/**
 * Lede (owner, 13 Dec): a small looping preview of the motion choices, each in turn (or the one picked
 * below it or on a tile): a story opening (grows out of its row, or the others part around it),
 * Triage cards (one card waiting behind, or a deck), and the hold menu (grows with a wobble, or flips
 * in row by row). Springy in Expressive, smooth in Classic; still with motion Off.
 */
@Composable
private fun MotionPreview(scene: String, onScene: (String) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val still = LedeMotion.factor == 0f
    val choice: Any = when (scene) { "deck" -> MotionExtras.deck; "hold" -> MotionExtras.hold; else -> MotionExtras.open }
    val p = remember { Animatable(0f) }
    LaunchedEffect(still, LedeMotion.bouncy, LedeMotion.level, scene, choice) {
        val next = Scenes[(Scenes.indexOfFirst { it.first == scene } + 1) % Scenes.size].first
        if (still) { p.snapTo(if (scene == "deck") 0f else 1f); delay(3000); onScene(next); return@LaunchedEffect }
        p.snapTo(0f)
        repeat(2) {
            delay(900)
            p.animateTo(1f, if (LedeMotion.bouncy) spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow) else tween(me.ash.reader.brief.ui.LedeDuration.Emphasized))
            delay(1300)
            if (scene == "deck") p.snapTo(0f) else p.animateTo(0f, tween(me.ash.reader.brief.ui.LedeDuration.Standard)) // a swiped card does not come back
        }
        onScene(next)
    }
    val h = 112.dp
    BoxWithConstraints(
        Modifier.fillMaxWidth().height(h).clip(RoundedCornerShape(Corner.Small)).background(scheme.surfaceContainerLow),
    ) {
        when (scene) {
            "deck" -> DeckScene(maxWidth, h, p.value)
            "hold" -> HoldScene(maxWidth, h, p.value)
            else -> OpenScene(maxWidth, h, p.value)
        }
    }
    Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Scenes.forEach { (key, label) ->
            val on = key == scene
            Text(
                label, style = MaterialTheme.typography.labelSmall,
                fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                color = if (on) scheme.primary else scheme.onSurfaceVariant,
                modifier = Modifier.clip(RoundedCornerShape(4.dp)).clickable { LedeHaptics.tap(); onScene(key) }.padding(horizontal = 6.dp, vertical = 4.dp),
            )
        }
    }
    // Lede (phone check, 10 Dec): the caption sits under the preview; inside it, the rows ran over it.
    Text(
        if (still) "Changes appear at once" else when (scene) {
            "deck" -> MotionExtras.deck.label
            "hold" -> MotionExtras.hold.label
            else -> if (MotionExtras.open == OpenStyle.Part) "The others part around it" else "The story grows out of its row"
        },
        style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, textAlign = TextAlign.End,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.fillMaxWidth().padding(end = 10.dp),
    )
}

/** Three stories; the middle one opens into a card (grows, or the others part around it). */
@Composable
private fun OpenScene(w: Dp, h: Dp, t: Float) {
    val scheme = MaterialTheme.colorScheme
    val part = MotionExtras.open == OpenStyle.Part
    val rowH = 22.dp
    val gap = 10.dp
    val top0 = (h - rowH * 3 - gap * 2) / 2
    // the other two rows: fade (grow) or slide out to the edges (part)
    val push: Dp = if (part) lerp(0.dp, 40.dp, t.coerceIn(0f, 1.2f)) else 0.dp
    val others = if (part) 1f else (1f - t).coerceIn(0f, 1f)
    PreviewRow(top0 - push, w, rowH, others, scheme.onSurface.copy(alpha = 0.16f))
    PreviewRow(top0 + (rowH + gap) * 2 + push, w, rowH, others, scheme.onSurface.copy(alpha = 0.16f))
    // the middle story opens into a card
    val y = lerp(top0 + rowH + gap, 10.dp, t)
    val ch = lerp(rowH, h - 20.dp, t)
    val inset = lerp(14.dp, 10.dp, t)
    Box(
        Modifier.offset(x = inset, y = y).width(w - inset * 2).height(ch)
            .clip(RoundedCornerShape(lerp(6.dp, 14.dp, t.coerceIn(0f, 1f))))
            .background(if (BriefStyle.paper) scheme.surfaceContainerHighest else scheme.primaryContainer),
    ) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            Box(Modifier.fillMaxWidth(0.6f).height(8.dp).clip(RoundedCornerShape(4.dp)).background(scheme.onPrimaryContainer.copy(alpha = 0.55f)))
            if (t > 0.35f) {
                val a = ((t - 0.35f) / 0.65f).coerceIn(0f, 1f)
                repeat(3) { i ->
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.fillMaxWidth(if (i == 2) 0.5f else 0.9f).height(6.dp).clip(RoundedCornerShape(3.dp)).background(scheme.onPrimaryContainer.copy(alpha = 0.25f * a)))
                }
            }
        }
    }
}

/** A Triage card swiped away to the right; the card(s) behind come forward (one waiting, or a deck). */
@Composable
private fun DeckScene(w: Dp, h: Dp, t: Float) {
    val scheme = MaterialTheme.colorScheme
    val behind = if (MotionExtras.deck == TriageDeck.Deck) 2 else 1
    val cw = w * 0.5f
    val ch = h - 28.dp
    val x0 = (w - cw) / 2
    // back to front: the cards behind sit a little lower and smaller, and step forward as the top card leaves
    val front = if (BriefStyle.paper) scheme.surfaceContainerHighest else scheme.primaryContainer
    val waiting = scheme.onSurface.copy(alpha = 0.18f).compositeOver(scheme.surfaceContainerLow)
    for (i in behind downTo 1) {
        val depth = i - t.coerceIn(0f, 1f)
        Box(
            Modifier.offset(x = x0, y = 12.dp).width(cw).height(ch)
                .graphicsLayer { translationY = depth * 7.dp.toPx(); scaleX = 1f - depth * 0.07f; scaleY = 1f - depth * 0.07f }
                .clip(RoundedCornerShape(10.dp)).background(androidx.compose.ui.graphics.lerp(waiting, front, (1f - depth).coerceIn(0f, 1f))),
        )
    }
    Box(
        Modifier.offset(x = x0, y = 12.dp).width(cw).height(ch)
            .graphicsLayer { translationX = t * (w * 0.75f).toPx(); rotationZ = t * 14f; alpha = (1f - t * 1.15f).coerceIn(0f, 1f) }
            .clip(RoundedCornerShape(10.dp)).background(front),
    ) {
        Column(Modifier.padding(10.dp)) {
            Box(Modifier.fillMaxWidth(0.8f).height(8.dp).clip(RoundedCornerShape(4.dp)).background(scheme.onPrimaryContainer.copy(alpha = 0.55f)))
            repeat(2) {
                Spacer(Modifier.height(7.dp))
                Box(Modifier.fillMaxWidth(0.9f).height(6.dp).clip(RoundedCornerShape(3.dp)).background(scheme.onPrimaryContainer.copy(alpha = 0.25f)))
            }
        }
    }
}

/** A held story row and its menu: grows with a wobble, or its rows flip in one by one. */
@Composable
private fun HoldScene(w: Dp, h: Dp, t: Float) {
    val scheme = MaterialTheme.colorScheme
    val flip = MotionExtras.hold == HoldStyle.Flip
    val rowH = 20.dp
    PreviewRow(10.dp, w, rowH, 1f, if (t > 0.05f) scheme.primaryContainer else scheme.onSurface.copy(alpha = 0.16f))
    val mw = w * 0.55f
    val itemH = 16.dp
    Column(
        Modifier.offset(x = 28.dp, y = 10.dp + rowH + 6.dp).width(mw)
            .graphicsLayer {
                if (!flip) { val s = t.coerceAtLeast(0f); scaleX = s; scaleY = s; alpha = t.coerceIn(0f, 1f) }
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.1f, 0f)
            }
            .clip(RoundedCornerShape(10.dp)).background(scheme.secondaryContainer).padding(6.dp),
    ) {
        repeat(3) { i ->
            val k = if (flip) ((t - i * 0.18f) / 0.64f).coerceIn(0f, 1f) else 1f
            if (i > 0) Spacer(Modifier.height(4.dp))
            Box(
                Modifier.fillMaxWidth(if (i == 1) 0.7f else 0.9f).height(itemH)
                    .graphicsLayer { rotationX = (1f - k) * -90f; alpha = k }
                    .clip(RoundedCornerShape(4.dp)).background(scheme.onSecondaryContainer.copy(alpha = 0.3f)),
            )
        }
    }
}

@Composable
private fun PreviewRow(y: Dp, w: Dp, h: Dp, alpha: Float, color: androidx.compose.ui.graphics.Color) {
    if (alpha <= 0f) return
    Box(
        Modifier.offset(x = 14.dp, y = y).width(w - 28.dp).height(h)
            .clip(RoundedCornerShape(6.dp)).background(color.copy(alpha = color.alpha * alpha)),
    )
}

/** The row that leads to the Opening page; it names what plays in this look. */
@Composable
private fun StartUpRow(onOpening: () -> Unit) {
    SettingItem(title = "Start-up animation", desc = run {
            // Lede (20 Dec): the Icon opening is the default; the tile names what plays in this style.
            val icon = me.ash.reader.brief.splash.OpeningPrefs.kind == me.ash.reader.brief.splash.OpeningKind.Icon
            when (me.ash.reader.brief.looks.StartStyle.current()) { me.ash.reader.brief.looks.StartStyle.Expressive -> if (icon) "Icon" else "Expressive"; me.ash.reader.brief.looks.StartStyle.Classic -> if (icon) "Icon and Signal" else "Classic Signal"; me.ash.reader.brief.looks.StartStyle.Eink -> if (icon) "Icon, printed in ink" else "Masthead" }
        }, icon = Icons.Outlined.Slideshow, onClick = onOpening) {}
}
