package me.ash.reader.brief.ui

import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.outlined.Style
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.combinedClickable
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.LedeMotion
import me.ash.reader.brief.backup.ledePrefs
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.runtime.DisposableEffect
import me.ash.reader.brief.ui.glass.BriefGlass
import me.ash.reader.brief.ui.glass.GlassOrSurface
import me.ash.reader.brief.ui.style.DesignStyle

/*
 * Lede (owner, 18-19 Dec, after Smart RSS): the list's Mark as read and AI buttons can leave the top
 * bar. Mark as read floats in a bottom corner; the AI button (a small ✦) can sit beside the list's
 * title, by the bottom bar (it follows the bar's style) or float in a corner. A floating button
 * blurs the page and pops its choices out above itself ([PopOutMenu]). Choices: the list's View
 * menu, and Settings → Gestures. Mockup: project files lede/floating-buttons/mockup.png.
 */

/** Where the list's Mark as read button sits. */
enum class MarkReadSpot(val label: String) { TopBar("Top bar"), Left("Bottom left"), Right("Bottom right") }

/** Where the list's AI (gist / Triage) button sits. */
enum class AiSpot(val label: String) { TopBar("Top bar"), Title("Beside title"), Bar("By the bar"), Left("Bottom left"), Right("Bottom right") }

/** What a tap on the AI button does. */
// Lede (owner, 21 Dec, note 11, AI button board B and D): Split widens the title's ✦ into Gist | Triage (elsewhere it
// opens the pop-out); Hold is a tap for the gist and a hold for Triage (the hold works on the title's ✦).
enum class AiTap(val label: String) { Card("Gist card"), PopOut("Pop-out: Gist + Triage"), Split("Splits: Gist | Triage"), Hold("Tap: Gist, hold: Triage") }

object LedeButtons {
    var markRead by mutableStateOf(MarkReadSpot.TopBar)
        private set
    var ai by mutableStateOf(AiSpot.TopBar)
        private set
    var aiTap by mutableStateOf(AiTap.Card)
        private set
    /** Two fingers pinching on an article change its text size (owner, 17 Dec). */
    var pinchText by mutableStateOf(true)
        private set

    // Lede (owner, 21 Dec, note 9, board 4): each of the list's top buttons can be switched off.
    var showSearch by mutableStateOf(true)
        private set
    var showMarkRead by mutableStateOf(true)
        private set
    var showAi by mutableStateOf(true)
        private set
    fun setShown(context: Context, key: String, on: Boolean) {
        when (key) { "showSearch" -> showSearch = on; "showMarkRead" -> showMarkRead = on; "showAi" -> showAi = on; else -> return }
        prefs(context).edit { putBoolean(key, on) }
    }

    /** How many pop-outs are open on the list (one at most, two for a frame while one hands over to the other). */
    internal var popCount by mutableStateOf(0)

    /** A pop-out is open on the list: the page behind it blurs. */
    val popOpen: Boolean get() = popCount > 0

    private var ready = false

    /** Lede (26 Dec, LookReset): reads the settings file again. */
    internal fun readAgain(context: Context) { ready = false; init(context) }

    fun init(context: Context) {
        if (ready) return
        ready = true
        val p = prefs(context)
        markRead = runCatching { MarkReadSpot.valueOf(p.getString("markRead", null)!!) }.getOrDefault(MarkReadSpot.TopBar)
        ai = runCatching { AiSpot.valueOf(p.getString("ai", null)!!) }.getOrDefault(AiSpot.TopBar)
        // Lede (owner, 21 Dec, note 10): "By the bar" caused trouble and is no longer offered; it becomes "Beside title".
        if (ai == AiSpot.Bar) { ai = AiSpot.Title; p.edit { putString("ai", ai.name) } }
        aiTap = runCatching { AiTap.valueOf(p.getString("aiTap", null)!!) }.getOrDefault(AiTap.Card)
        pinchText = p.getBoolean("pinchText", true)
        showSearch = p.getBoolean("showSearch", true); showMarkRead = p.getBoolean("showMarkRead", true); showAi = p.getBoolean("showAi", true)
    }

    /** Both buttons can't share a corner: picking the AI button's corner moves the AI button to the other one. */
    fun setMarkRead(context: Context, spot: MarkReadSpot) {
        markRead = spot
        if (spot == MarkReadSpot.Left && ai == AiSpot.Left) setAi(context, AiSpot.Right)
        else if (spot == MarkReadSpot.Right && ai == AiSpot.Right) setAi(context, AiSpot.Left)
        prefs(context).edit { putString("markRead", spot.name) }
    }

    fun setAi(context: Context, spot: AiSpot) {
        ai = spot
        if (spot == AiSpot.Left && markRead == MarkReadSpot.Left) { markRead = MarkReadSpot.Right; prefs(context).edit { putString("markRead", markRead.name) } }
        else if (spot == AiSpot.Right && markRead == MarkReadSpot.Right) { markRead = MarkReadSpot.Left; prefs(context).edit { putString("markRead", markRead.name) } }
        prefs(context).edit { putString("ai", spot.name) }
    }

    fun setAiTap(context: Context, tap: AiTap) { aiTap = tap; prefs(context).edit { putString("aiTap", tap.name) } }
    fun setPinchText(context: Context, on: Boolean) { pinchText = on; prefs(context).edit { putBoolean("pinchText", on) } }

    private fun prefs(context: Context) = context.applicationContext.ledePrefs("lede_buttons")
}

/** The page's blur while a pop-out is open (Android 12 and later; older phones only get the dim). */
fun Modifier.popOutBlur(): Modifier =
    if (LedeButtons.popOpen && !BriefStyle.paper && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
        this.then(Modifier.graphicsLayer { renderEffect = pageBlur() })
    else this

@RequiresApi(Build.VERSION_CODES.S)
private fun pageBlur(): androidx.compose.ui.graphics.RenderEffect =
    android.graphics.RenderEffect.createBlurEffect(28f, 28f, Shader.TileMode.CLAMP).asComposeRenderEffect()

/** One choice of a pop-out. [primary] is drawn filled (the main action). */
data class PopItem(val label: String, val icon: ImageVector?, val badge: String? = null, val primary: Boolean = false, val onClick: () -> Unit)

/**
 * The floating button's look: a rounded square (mark as read) or a circle (AI), tonal, glass when
 * Glass → Floating buttons is on; an ink outline in E-ink. [open] fills it (it shows ✕ then).
 */
@Composable
fun LedeFloatingButton(
    icon: ImageVector,
    description: String,
    modifier: Modifier = Modifier,
    round: Boolean = false,
    open: Boolean = false,
    size: Dp = 46.dp, // Lede (design round 2, 20 Dec): was 52 dp; smaller, so it covers less of a headline (the touch area is still 48 dp)
    onClick: () -> Unit,
) {
    val paper = BriefStyle.paper
    val shape: Shape = if (paper) RoundedCornerShape(Corner.Inner) else if (round) CircleShape else RoundedCornerShape(Corner.Small)
    val fill = if (paper) MaterialTheme.colorScheme.surface else if (open) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer
    val ink = if (paper) MaterialTheme.colorScheme.onSurface else if (open) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer
    GlassOrSurface(
        shape = shape,
        color = fill,
        contentColor = ink,
        shadowElevation = if (paper) 0.dp else LedeElevation.Floating,
        enabled = BriefGlass.fabGlass && !paper && !open,
    ) {
        Box(
            modifier = modifier
                .size(size)
                .then(if (paper) Modifier.border(1.5.dp, MaterialTheme.colorScheme.onSurface, shape) else Modifier)
                .clickable(role = Role.Button) {
                    if (LedeGestures.haptics) LedeHaptics.tap()
                    onClick()
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (open) Icons.Outlined.Close else icon,
                contentDescription = description,
                modifier = Modifier.size(if (size < 44.dp) 18.dp else 22.dp),
            )
        }
    }
}

/**
 * The pop-out: a dim over the whole page (the page itself blurs, see [popOutBlur]), and the
 * choices stacked above the button, each springing up a moment after the one below it. A tap
 * outside or Back closes it. [alignEnd] puts it on the right; [bottom] is the space under the
 * lowest choice (the button's height and the bar's).
 */
@Composable
fun PopOutMenu(
    open: Boolean,
    alignEnd: Boolean,
    bottom: Dp,
    items: List<PopItem>,
    onDismiss: () -> Unit,
    side: Dp = 16.dp,
) {
    DisposableEffect(open) {
        if (open) LedeButtons.popCount++
        onDispose { if (open) LedeButtons.popCount-- }
    }
    val shown by animateFloatAsState(if (open) 1f else 0f, tween((220 * LedeMotion.factor).toInt().coerceAtLeast(0)), label = "popDim")
    if (!open && shown == 0f) return
    BackHandler(open) { onDismiss() }
    val paper = BriefStyle.paper
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = shown }
            .background(if (paper) Color.White.copy(alpha = 0.55f) else Color(0xFF141828).copy(alpha = 0.30f))
            .tapCloses { onDismiss() },
    ) {
        // Lede (owner, 19 Dec, pop-out mock-up): one joined menu of equal-width rows instead of separate pills. It clears the
        // navigation bar as the button does (it overlapped the button before); its shape follows the design: Classic's small
        // corners, a rounded card in Expressive, square with an ink line in E-ink. Expressive's rows rise one after another;
        // Classic's menu fades and slides up once; E-ink's just appears.
        val expressive = BriefStyle.design == DesignStyle.Expressive && !paper
        // Lede (owner, 21 Dec, note 11): the same surface as the app's other menus (BriefDropdownMenu) in each style:
        // E-ink square with an ink line and no shadow; Classic 4 dp with a hairline and no shadow; Expressive 20 dp with a
        // shadow; with glass a hairline too. Always solid, so it stays readable.
        val classicLook = BriefStyle.design == DesignStyle.Classic && !paper
        val glassLook = me.ash.reader.brief.ui.glass.glassActive()
        val cardShape = RoundedCornerShape(if (paper) 2.dp else if (classicLook) 4.dp else 20.dp)
        val rise by animateFloatAsState(
            if (open) 1f else 0f,
            when {
                LedeMotion.factor == 0f -> tween(0)
                expressive -> spring(dampingRatio = LedeMotion.bounce(0.7f), stiffness = 480f)
                else -> tween((200 * LedeMotion.factor).toInt(), easing = FastOutSlowInEasing)
            },
            label = "popMenu",
        )
        Column(
            modifier = Modifier
                .align(if (alignEnd) Alignment.BottomEnd else Alignment.BottomStart)
                .navigationBarsPadding()
                .padding(start = side, end = side, bottom = bottom)
                .width(IntrinsicSize.Max)
                .graphicsLayer {
                    alpha = rise.coerceIn(0f, 1f)
                    translationY = (1f - rise) * 16.dp.toPx()
                    transformOrigin = TransformOrigin(if (alignEnd) 1f else 0f, 1f)
                    if (expressive) { scaleX = 0.9f + 0.1f * rise; scaleY = 0.9f + 0.1f * rise }
                }
                .then(if (paper || classicLook) Modifier else Modifier.shadow(6.dp, cardShape))
                .clip(cardShape)
                .background(if (paper) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceContainerHigh)
                .then(
                    if (paper) Modifier.border(1.dp, MaterialTheme.colorScheme.onSurface, cardShape)
                    else if (classicLook || glassLook) Modifier.border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, cardShape)
                    else Modifier,
                ),
        ) {
            items.forEachIndexed { i, item ->
                if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(if (paper) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)))
                // The lowest choice comes first, then the ones above it (Expressive only).
                val fromBottom = items.size - 1 - i
                PopRow(item, alignEnd, open, delayMs = fromBottom * 35, stagger = expressive) { item.onClick(); onDismiss() }
            }
        }
    }
}

@Composable
private fun PopRow(item: PopItem, alignEnd: Boolean, open: Boolean, delayMs: Int, stagger: Boolean, onClick: () -> Unit) {
    val paper = BriefStyle.paper
    var go by remember { mutableStateOf(!stagger) }
    LaunchedEffect(open) {
        if (!stagger) return@LaunchedEffect
        if (open && LedeMotion.factor > 0f) kotlinx.coroutines.delay((delayMs * LedeMotion.factor).toLong())
        go = open
    }
    val t by animateFloatAsState(
        if (go) 1f else 0f,
        if (LedeMotion.factor == 0f || !stagger) tween(0) else spring(dampingRatio = LedeMotion.bounce(0.62f), stiffness = 520f),
        label = "popRow",
    )
    val fill = when {
        paper -> Color.Transparent
        item.primary -> MaterialTheme.colorScheme.primary
        else -> Color.Transparent
    }
    val ink = if (item.primary && !paper) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(fill)
            .clickable {
                if (LedeGestures.haptics) LedeHaptics.tap()
                onClick()
            }
            .graphicsLayer {
                alpha = t.coerceIn(0f, 1f)
                translationY = (1f - t) * 14.dp.toPx()
            }
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (alignEnd) Arrangement.End else Arrangement.Start,
    ) {
        val mark: @Composable () -> Unit = {
            Box(
                Modifier
                    .height(26.dp).widthIn(min = 26.dp) // Lede (21 Dec): grows for a count of two or three figures
                    .clip(if (paper) RoundedCornerShape(Corner.Inner) else if (BriefStyle.design == DesignStyle.Expressive) CircleShape else RoundedCornerShape(6.dp))
                    .background(if (paper) Color.Transparent else if (item.primary) Color.White.copy(alpha = 0.22f) else MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                if (item.icon != null) Icon(item.icon, null, Modifier.size(15.dp), tint = if (paper) ink else if (item.primary) ink else MaterialTheme.colorScheme.onSecondaryContainer)
                else Text(item.badge.orEmpty(), maxLines = 1, modifier = Modifier.padding(horizontal = 6.dp), style = MaterialTheme.typography.labelMedium, color = if (item.primary && !paper) ink else MaterialTheme.colorScheme.onSecondaryContainer)
            }
        }
        // The mark sits on the button's side, so the words line up away from the screen edge.
        if (!alignEnd) { mark(); Spacer(Modifier.width(10.dp)) }
        Text(item.label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = ink)
        if (alignEnd) { Spacer(Modifier.width(10.dp)); mark() }
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
fun TitleAiButton(open: Boolean, description: String, onLongClick: (() -> Unit)? = null, onClick: () -> Unit) {
    val paper = BriefStyle.paper
    val shape = if (paper) RoundedCornerShape(Corner.Inner) else CircleShape
    Box(
        Modifier
            .size(30.dp)
            .clip(shape)
            .background(if (paper) Color.Transparent else if (open) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer)
            .then(if (paper) Modifier.border(1.5.dp, MaterialTheme.colorScheme.onSurface, shape) else Modifier)
            .combinedClickable(
                role = Role.Button,
                onLongClick = onLongClick?.let { hold -> { if (LedeGestures.haptics) LedeHaptics.hold(); hold() } },
            ) {
                if (LedeGestures.haptics) LedeHaptics.tap()
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            if (open) Icons.Outlined.Close else Icons.Outlined.AutoAwesome,
            contentDescription = description,
            modifier = Modifier.size(16.dp),
            tint = if (paper) MaterialTheme.colorScheme.onSurface else if (open) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
        )
    }
}

/** Lede (19 Dec): what the list asks the bottom bar to show beside it (AI button "By the bar"). */
data class BarAiButton(val open: Boolean, val onTap: () -> Unit)

/**
 * Lede (owner, 21 Dec, note 11, board B): the title's ✦ widened into two halves, Gist | Triage, in the title row
 * itself: no dim, nothing over the list. The filled half is the main one. Square with an ink line in E-ink, 4 dp in
 * Classic, a pill in Expressive.
 */
@Composable
fun TitleAiSplit(onGist: () -> Unit, onTriage: () -> Unit) {
    val paper = BriefStyle.paper
    val scheme = MaterialTheme.colorScheme
    val classic = BriefStyle.design == DesignStyle.Classic && !paper
    val shape = if (paper) RoundedCornerShape(Corner.Inner) else if (classic) RoundedCornerShape(4.dp) else CircleShape
    Row(
        Modifier.height(34.dp).clip(shape)
            .then(if (paper) Modifier.border(1.5.dp, scheme.onSurface, shape) else if (classic) Modifier.border(0.5.dp, scheme.outlineVariant, shape) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        @Composable
        fun half(label: String, icon: ImageVector, main: Boolean, onClick: () -> Unit) {
            val fill = if (paper) (if (main) scheme.onSurface else scheme.surface) else if (main) scheme.primary else scheme.secondaryContainer
            val ink = if (paper) (if (main) scheme.surface else scheme.onSurface) else if (main) scheme.onPrimary else scheme.onSecondaryContainer
            Row(
                Modifier.fillMaxHeight().background(fill).clickable { if (LedeGestures.haptics) LedeHaptics.tap(); onClick() }.padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(icon, null, Modifier.size(15.dp), tint = ink)
                Spacer(Modifier.width(6.dp))
                Text(label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = ink, maxLines = 1)
            }
        }
        half("Gist", Icons.Outlined.AutoAwesome, true, onGist)
        half("Triage", Icons.Outlined.Style, false, onTriage)
    }
}
