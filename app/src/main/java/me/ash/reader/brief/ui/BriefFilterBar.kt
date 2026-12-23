package me.ash.reader.brief.ui

import me.ash.reader.brief.ui.drawGlowRect
import me.ash.reader.brief.motion.tabIconMotion
import me.ash.reader.brief.motion.tabTick
import me.ash.reader.brief.motion.tabUnderline
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import me.ash.reader.brief.ui.adaptive.ledeWideCap // Lede (adaptive UI, phase 3)
import me.ash.reader.brief.ui.glass.tabPillDrag
import me.ash.reader.brief.ui.glass.tabPillOrigin
import me.ash.reader.brief.ui.glass.tabPillSlot
import me.ash.reader.brief.ui.glass.tabPillNear

// Brief You's copy of Read You's filter bar (ui/component/FilterBar.kt), which it rewrote: a
// taller, floating bar with rounded corners and a fade behind it. Read You's original stays
// untouched.

import android.os.Build
import kotlinx.coroutines.launch
import android.view.SoundEffectConstants
import androidx.compose.foundation.background
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import me.ash.reader.brief.ui.adaptive.ledeEdgeRules // Lede
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import me.ash.reader.domain.model.general.Filter
import me.ash.reader.infrastructure.preference.FlowFilterBarStylePreference
import me.ash.reader.infrastructure.preference.LocalThemeIndex
import me.ash.reader.ui.ext.surfaceColorAtElevation
import me.ash.reader.ui.theme.palette.onDark

/** Lede: the compact bar's height: 56 dp, or the Thickness set on the Bottom bar page. */
fun compactBarHeight(): Float =
    me.ash.reader.brief.ui.style.BriefLook.barHeight.let { if (it >= 0f) it.coerceIn(48f, 80f) else 56f }

/** A tall bar, like a music player's. Taller than the stock navigation bar. */
fun filterBarContainerHeight(filterBarStyle: Int): Dp =
    // Brief You: the height can be set (Color & Style > Bottom bar); automatic is 88/76 dp, or 72 in Classic.
    if (me.ash.reader.brief.ui.style.BriefLook.compactBar) compactBarHeight().dp else me.ash.reader.brief.ui.style.BriefLook.barHeightDp(filterBarStyle != FlowFilterBarStylePreference.Icon.value).dp.let { if (me.ash.reader.brief.ui.adaptive.LedeShortWindow.on) minOf(it, me.ash.reader.brief.ui.adaptive.LedeEdgeBarHeight) else it } // Lede (phone test, 10 Dec): a phone on its side keeps a 64 dp bar, not a quarter of the screen

/**
 * The gap under everything that floats at the bottom of the screen: the reading page's pill (above
 * the system gesture bar), and the article list's AI gist / Triage button and pull-up hint (above
 * the bottom bar).
 */
val FloatingBarGap = 12.dp

// Lede (design system): the bar's own Classic values, kept as they are (Corner's Classic steps differ).
/** Classic's floating (compact) bar. */
private val ClassicCompactBarCorner = 22.dp
private val ClassicCompactBarShadow = 2.dp
/** Classic's pill around a tab with a name, and the compact bar's pills. */
// Lede (owner, 11 Dec): E-ink (Classic underneath) gets the nearly square Corner.Inner instead.
private val ClassicPillCorner get() = if (me.ash.reader.brief.ui.style.BriefStyle.paper) Corner.Inner else 16.dp
/** Classic's small square behind an icon-only tab. */
private val ClassicIconPillCorner get() = if (me.ash.reader.brief.ui.style.BriefStyle.paper) Corner.Inner else 8.dp

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun BriefFilterBar(
    modifier: Modifier = Modifier,
    filter: Filter,
    filterBarStyle: Int,
    filterBarFilled: Boolean,
    filterBarPadding: Dp,
    filterBarTonalElevation: Dp,
    filterOnClick: (Filter) -> Unit = {},
    /** Lede (owner, 19 Dec): the list's AI button "By the bar"; null on Feeds and in previews. */
    ai: BarAiButton? = null,
) {
    val view = LocalView.current
    val themeIndex = LocalThemeIndex.current
    @Suppress("NAME_SHADOWING") val filterBarStyle = if (me.ash.reader.brief.ui.adaptive.LedeShortWindow.on) FlowFilterBarStylePreference.Icon.value else filterBarStyle // Lede (phone test, 10 Dec): icons only on a phone on its side, the labels had no room
    me.ash.reader.brief.ui.glass.BriefGlass.init(view.context)
    val glassBar = me.ash.reader.brief.ui.glass.BriefGlass.barGlass && me.ash.reader.brief.ui.glass.glassActive() && me.ash.reader.brief.ui.glass.GlassHost.backdrop != null
    // Lede: the selected tab's pill slides (and can be dragged) between tabs, after SimpMusic's glass tab bar.
    // Lede (owner, 21 Dec, classic-bar-motion mock-up): how the chosen tab shows, mixed per style (TabMarks).
    me.ash.reader.brief.motion.TabMarks.init(LocalView.current.context)
    val marks = me.ash.reader.brief.motion.TabMarks
    val marksOn = !me.ash.reader.brief.ui.style.BriefLook.compactBar
    val pillOn = !marksOn || marks.on(me.ash.reader.brief.motion.TabMarks.Mark.Pill)
    val sliding = me.ash.reader.brief.ui.glass.BriefGlass.slidingTabs && pillOn
    val tabCenters = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateMapOf<Int, Float>() }
    val boxLeft = androidx.compose.runtime.remember { floatArrayOf(0f) }
    val pill = me.ash.reader.brief.ui.glass.rememberTabPillState()
    me.ash.reader.brief.ui.GlassPiece.init(androidx.compose.ui.platform.LocalContext.current)
    // Lede: the pill sets off the moment a tab is touched. The real filter comes back through the
    // settings store a few frames later, which made the pill trail the finger; until it arrives the
    // tab just picked counts as selected.
    val picked = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<Int?>(null) }
    androidx.compose.runtime.LaunchedEffect(filter) { picked.value = null }
    // Lede: switching the list is heavy (the new list loads and lays out on the main thread), which froze
    // the pill for a few hundred ms right as it set off. The pill now slides first and the list switches
    // once it has arrived (or at once when the pill doesn't slide).
    val pickScope = androidx.compose.runtime.rememberCoroutineScope()
    val pendingPick = androidx.compose.runtime.remember { arrayOfNulls<kotlinx.coroutines.Job>(1) }
    val pendingFilter = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<Filter?>(null) }
    val pickNow: (Filter) -> Unit = pickNow@{ f ->
        picked.value = Filter.values.indexOf(f)
        if (!sliding) filterOnClick(f) else {
            val pending = pendingPick[0]?.takeIf { it.isActive }
            // The press already set this tab off (its click on release asks again): don't wait twice.
            if (pending != null && pendingFilter.value == f) return@pickNow
            if (pending == null && f == filter) { filterOnClick(f); return@pickNow } // the current tab again: as before
            pendingFilter.value = f
            pending?.cancel()
            pendingPick[0] = pickScope.launch {
                kotlinx.coroutines.delay(200)
                filterOnClick(f)
            }
        }
    }
    val selectedIndex = picked.value ?: Filter.values.indexOf(filter)
    // Lede: with sliding tabs a tab lights up when the pill reaches it, not the moment it is tapped.
    fun lit(item: Filter): Boolean = if (sliding && pill.over >= 0) pill.over == Filter.values.indexOf(item) else selectedIndex == Filter.values.indexOf(item)
    val density = androidx.compose.ui.platform.LocalDensity.current
    // Lede (owner, 9 Dec): the shared selected look (Selected.kt): soft fill and a ring, as every picker.
    // Lede (owner, 21 Dec): the plain pill's own tint, when one is picked (the glass pill has its own).
    val indicatorColor = me.ash.reader.brief.ui.GlassPiece.tintPlain.takeIf { it >= 0f && !glassBar }
        ?.let { MaterialTheme.colorScheme.primary.copy(alpha = it / 100f) } ?: me.ash.reader.brief.ui.SelectedLook.fill(true)

    val containerHeight = filterBarContainerHeight(filterBarStyle)
    // Brief You: Classic Material 3 is a flat full-width bar; Expressive is the floating rounded bar.
    me.ash.reader.brief.ui.style.BriefStyle.init(LocalView.current.context)
    me.ash.reader.brief.ui.style.BriefLook.init(LocalView.current.context)
    // Lede (owner, 12 Dec): the bar follows the style. E-ink always draws the flat, docked strip (whatever
    // design is underneath), with a square ink outline round the picked tab and no motion.
    val paper = me.ash.reader.brief.ui.style.BriefStyle.paper
    val classic = me.ash.reader.brief.ui.style.BriefStyle.design == me.ash.reader.brief.ui.style.DesignStyle.Classic || paper
    val selectedOn = if (paper) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.contentColorFor(indicatorColor)

    val edge = me.ash.reader.brief.ui.adaptive.ledeClassicEdgeBar() // Lede (owner, 10 Dec): Classic edge to edge on a phone on its side and beside a story
    val compactBar = me.ash.reader.brief.ui.style.BriefLook.compactBar && !edge // Lede: && !edge
    // A compact bar floats (rounded, a little above the bottom), in Classic too.
    val insideInsets = classic && !compactBar && (me.ash.reader.brief.ui.style.BriefLook.barBottom == 0f || edge) // Lede: || edge
    // A fade to black behind the bar: clear at the top, fully black from the bottom of the bar down
    // to the screen edge, so nothing shows below the bar. On a light theme it fades into the page
    // color instead, since black would look harsh there.
    // Lede: the page's own colour (it was pure black in dark mode, which showed as a black box when the page
    // colour isn't pure black, e.g. around the compact bar).
    val scrim = MaterialTheme.colorScheme.background

    // Brief You: a floating bar with rounded corners (not a full-width strip, and not a pill). It
    // sits right on top of the system gesture area, with side margins and a little room above.
    val compact = me.ash.reader.brief.ui.style.BriefLook.compactBar && !edge // Lede: && !edge
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            modifier
                .then(if (classic || compact) Modifier else Modifier.drawBehind { // Lede: a floating compact bar has no fade box behind it
                    // Where the bar ends: everything from there down is solid.
                    val barBottom = (FILTER_BAR_TOP_PADDING + containerHeight).toPx()
                    val solidFrom = (barBottom / size.height).coerceIn(0.3f, 1f)
                    drawRect(
                        Brush.verticalGradient(
                            0f to scrim.copy(alpha = 0f),
                            solidFrom to scrim,
                            1f to scrim,
                        )
                    )
                })
                // Brief You: a flat Classic bar with no gap below it draws itself down to the screen edge (insets inside it).
                .then(if (insideInsets) Modifier else Modifier.windowInsetsPadding(NavigationBarDefaults.windowInsets))
                .then(if (edge) Modifier else Modifier.padding(start = me.ash.reader.brief.ui.style.BriefLook.barSideDp().dp, end = me.ash.reader.brief.ui.style.BriefLook.barSideDp().dp, top = if (classic && !compactBar) 0.dp else FILTER_BAR_TOP_PADDING, bottom = if (classic && compactBar) maxOf(me.ash.reader.brief.ui.style.BriefLook.barBottom, 8f).dp else me.ash.reader.brief.ui.style.BriefLook.barBottom.dp)) // Lede: no margins edge to edge
    ) {
    // Lede (owner, 13 Dec): E-ink's compact bar is flat paper (the page's own colour) in an ink line, like a card.
    val paperCompact = paper && compactBar
    // Lede (owner, 24 Dec): at night the floating bar was the page's own colour with a faint tint (and plain black in
    // AMOLED), so only its buttons showed. It now takes a lifted grey there, and a hairline (GlassOrSurface.edgeInDark).
    val nightPage = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val barColor = if (paperCompact) MaterialTheme.colorScheme.surface else if (classic) MaterialTheme.colorScheme.surfaceContainer
        else if (nightPage) (if (MaterialTheme.colorScheme.surface == androidx.compose.ui.graphics.Color.Black) androidx.compose.ui.graphics.Color(0xFF1C1C1E) else MaterialTheme.colorScheme.surfaceContainerHigh)
        else MaterialTheme.colorScheme.surfaceColorAtElevation(filterBarTonalElevation)
    // Brief You: glass when the switch is on (needs a glass source on the page behind it).
    // Lede (SolCube-style): the whole bar expands a little while a finger is on it, so the pill grows
    // inside it instead of being cut off at the bar's edge.
    val solCubeBar = sliding && me.ash.reader.brief.ui.style.BriefStyle.barFeel() == me.ash.reader.brief.ui.style.BarFeel.Spring // Lede (12 Dec): follows the style
    val barGrow by androidx.compose.animation.core.animateFloatAsState(
        if (solCubeBar && (pill.pressed || pill.dragCenter != null)) 1f else 0f,
        androidx.compose.animation.core.spring(dampingRatio = me.ash.reader.brief.ui.style.LedeMotion.bounce(0.62f), stiffness = 420f),
        label = "barGrow",
    )
    val compactBarShape = RoundedCornerShape(if (edge) 0.dp else if (classic && !compactBar) me.ash.reader.brief.ui.style.BriefLook.classicBarCorner().dp else if (paperCompact) Corner.Card else if (classic) ClassicCompactBarCorner else 32.dp)
    // Lede (owner, 19 Dec): the AI button by the bar. Beside a floating bar (Compact, Expressive) it is a round button of its
    // own; in Classic's docked strip (and edge to edge) it is a fourth spot inside the strip, after a thin divider.
    val aiInside = ai != null && (edge || (classic && !compactBar))
    val aiBeside = ai != null && !aiInside
    Row(verticalAlignment = Alignment.CenterVertically) {
    Box(Modifier.then(if (aiBeside) Modifier.weight(1f, fill = !compact) else Modifier).then(if (compact || edge) Modifier else Modifier.ledeWideCap(me.ash.reader.brief.ui.adaptive.LedeWidth.List)).graphicsLayer { // Lede (adaptive UI, phase 3): the full bar is capped at 640 dp and centred on wider windows
        scaleX = 1f + 0.05f * barGrow
        scaleY = 1f + 0.14f * barGrow
        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f) // grows upward from its bottom edge
    }) {
    me.ash.reader.brief.ui.glass.GlassOrSurface(
        color = barColor,
        contentColor = MaterialTheme.colorScheme.contentColorFor(barColor),
        shape = compactBarShape, // Brief You: same shape type for both designs
        shadowElevation = if (paperCompact || (classic && !compactBar)) 0.dp else if (classic) ClassicCompactBarShadow else LedeElevation.Floating, // Lede (13 Dec): no shadow in E-ink
        enabled = me.ash.reader.brief.ui.glass.BriefGlass.barGlass && !paper, // Lede: Glass → Where the glass shows (never in E-ink)
        followScroll = true, // Lede (owner, 14 Dec): frosts a little more once the list is scrolled
        edgeInDark = !classic && !paper,
    ) {
        Box(
            modifier = Modifier
                .then(if (compact) Modifier else Modifier.fillMaxWidth())
                .then(if (edge) Modifier.ledeEdgeRules(MaterialTheme.colorScheme.outlineVariant, endRule = me.ash.reader.brief.ui.adaptive.LedeListAlone.twoPanes, top = paper || me.ash.reader.brief.ui.style.BriefStyle.barRules) else Modifier) // Lede
                .then(if (paperCompact) Modifier.border(1.5.dp, MaterialTheme.colorScheme.onSurface, compactBarShape) else Modifier) // Lede (owner, 13 Dec): the docked E-ink bar's 1.5 dp ink line, all round
                .then(if (!edge && classic && !compactBar && (paper || me.ash.reader.brief.ui.style.BriefStyle.barRules)) Modifier.classicBarRules(paper, MaterialTheme.colorScheme.onSurface, MaterialTheme.colorScheme.background.luminance() < 0.5f) else Modifier) // Lede (owner, 12 Dec)
                .then(if (marksOn && marks.on(me.ash.reader.brief.motion.TabMarks.Mark.Tick) && !edge && classic && !compactBar) { // Lede (owner, 21 Dec): with the top line off too
                    val target = (tabCenters[selectedIndex] ?: 0f) - boxLeft[0]
                    val tickX = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(target) }
                    androidx.compose.runtime.LaunchedEffect(target) {
                        if (marks.still || tickX.value <= 0f) tickX.snapTo(target)
                        else tickX.animateTo(target, androidx.compose.animation.core.tween((240 * me.ash.reader.brief.ui.style.LedeMotion.factor.coerceAtLeast(0.05f)).toInt(), easing = androidx.compose.animation.core.FastOutSlowInEasing))
                    }
                    Modifier.onGloballyPositioned { boxLeft[0] = it.positionInRoot().x }.then(Modifier.tabTick({ tickX.value }, marks.accent()))
                } else Modifier)
                .then(if (sliding) Modifier.tabPillOrigin(pill).tabPillDrag(pill) { i ->
                Filter.values.getOrNull(i)?.let { picked ->
                    if (me.ash.reader.brief.ui.LedeGestures.haptics) me.ash.reader.brief.ui.LedeHaptics.tick()
                    pickNow(picked)
                }
            } else Modifier),
        ) {
        if (sliding && !compact) { // Lede: the compact bar draws its own pill (CompactMorphTabs)
            Box(Modifier.matchParentSize()) {
                me.ash.reader.brief.ui.glass.SlidingTabPill(
                    state = pill,
                    selected = selectedIndex,
                    backdrop = if (glassBar) me.ash.reader.brief.ui.glass.GlassHost.backdrop else null,
                    shape = if (compact) RoundedCornerShape(if (classic) ClassicPillCorner else 50.dp) else if (classic) RoundedCornerShape(if (filterBarStyle != FlowFilterBarStylePreference.Icon.value) ClassicPillCorner else ClassicIconPillCorner) else Corner.Full,
                    color = if (glassBar) MaterialTheme.colorScheme.primary.copy(alpha = me.ash.reader.brief.ui.GlassPiece.tint / 100f) else indicatorColor,
                )
            }
        }
        // Lede: the compact bar keeps one width (room for the longest name), so it does not grow and shrink.
        val measurer = androidx.compose.ui.text.rememberTextMeasurer()
        val labelStyle = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.8.sp)
        val names = Filter.values.map { it.toName().uppercase() }
        val compactMin = with(density) {
            val longest = names.maxOf { measurer.measure(it, labelStyle).size.width }.toDp()
            longest + me.ash.reader.brief.ui.style.BriefLook.labelGap.dp + (if (sliding) 48.dp else 52.dp) * Filter.values.size + 4.dp * (Filter.values.size - 1) + 12.dp // Lede: the sliding tabs' own width, so no slack on one side
        }
        Row(
            modifier =
            Modifier
                .then(if (compact) Modifier.widthIn(min = compactMin) else Modifier)
                .then(if (insideInsets) Modifier.windowInsetsPadding(NavigationBarDefaults.windowInsets) else Modifier)
                .then(if (compact) Modifier.padding(horizontal = 6.dp) else Modifier.fillMaxWidth())
                .then(if (aiInside) Modifier.padding(end = 52.dp) else Modifier) // Lede (19 Dec): room for the AI spot
                .then(if (edge) Modifier.height(me.ash.reader.brief.ui.adaptive.LedeEdgeBarHeight) else Modifier.defaultMinSize(minHeight = if (compact) 56.dp else containerHeight)) // Lede: one height with the story's bar
                .selectableGroup(),
            horizontalArrangement = if (edge) Arrangement.SpaceEvenly else Arrangement.spacedBy(if (compact) 4.dp else 8.dp, Alignment.CenterHorizontally), // Lede: spread edge to edge
            verticalAlignment = Alignment.CenterVertically,
        ) {

            if (compact && sliding) {
                // Lede: one animated position drives the pill, the names and the tab widths together.
                me.ash.reader.brief.ui.CompactMorphTabs(
                    tabs = Filter.values.map { me.ash.reader.brief.ui.CompactTab(it.toName().uppercase(), it.iconOutline, if (filterBarFilled) it.iconFilled else it.iconOutline) },
                    selected = selectedIndex,
                    pillColor = if (paper) Color.Transparent else if (glassBar) MaterialTheme.colorScheme.primary.copy(alpha = 0.26f) else indicatorColor,
                    selectedContent = if (glassBar) MaterialTheme.colorScheme.onSurface else selectedOn,
                    content = MaterialTheme.colorScheme.onSurfaceVariant,
                    labelStyle = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.8.sp),
                    labelGap = me.ash.reader.brief.ui.style.BriefLook.labelGap.dp,
                    pillShapeRadius = if (classic) ClassicPillCorner else 50.dp,
                ) { i ->
                    view.playSoundEffect(SoundEffectConstants.CLICK)
                    if (me.ash.reader.brief.ui.LedeGestures.haptics) me.ash.reader.brief.ui.LedeHaptics.tick()
                    pickNow(Filter.values[i])
                }
            } else if (compact) {
                // Brief You: the small bar (like Capy Reader's): icons, and the name beside the selected one.
                // Lede: no tap flash beside the sliding pill.
                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.material3.LocalRippleConfiguration provides (if (sliding) null else androidx.compose.material3.LocalRippleConfiguration.current)
                ) {
                Filter.values.forEach { item ->
                    val selected = lit(item)
                    val itemName = item.toName()
                    val latestClick by androidx.compose.runtime.rememberUpdatedState(filterOnClick)
                    val chip by androidx.compose.animation.animateColorAsState(
                        targetValue = if (paper) Color.Transparent else if (selected && !sliding) (if (glassBar) MaterialTheme.colorScheme.primary.copy(alpha = 0.30f) else indicatorColor) else Color.Transparent,
                        label = "compactChip",
                    )
                    // Lede: the tab is Capy Reader's own: a plain Surface button (its click is the standard one, so
                    // every tab takes a tap, selected or not) with the colour fade and the label that opens beside
                    // the picked icon. The springy wiggle stays on the regular (non-compact) bar.
                    val latestSelect by androidx.compose.runtime.rememberUpdatedState(item)
                    Surface(
                        onClick = {
                            view.playSoundEffect(SoundEffectConstants.CLICK)
                            pickNow(latestSelect)
                        },
                        selected = selected,
                        shape = RoundedCornerShape(if (classic) ClassicPillCorner else 50.dp),
                        color = chip,
                        border = if (paper && selected) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.onSurface) else null, // Lede (13 Dec): E-ink's ink ring
                        modifier = Modifier
                            .tabPillSlot(pill, Filter.values.indexOf(item))
                            .semantics { role = androidx.compose.ui.semantics.Role.Tab },
                    ) {
                    Row(
                        modifier = Modifier
                            .tabPillNear(pill, Filter.values.indexOf(item)) // Lede: SolCube-style growth as the pill passes
                            .defaultMinSize(minWidth = 48.dp, minHeight = 40.dp)
                            .padding(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Lede: hold an unlabelled tab for its name (not with the sliding pill, whose hold is the slide).
                        me.ash.reader.brief.ui.LongPressHint(if (sliding || selected) null else itemName) {
                        Icon(
                            imageVector = if (selected && filterBarFilled) item.iconFilled else item.iconOutline,
                            contentDescription = item.toName(),
                            modifier = Modifier.tabIconMotion(me.ash.reader.brief.motion.tabMoveAt(Filter.values.indexOf(item)), selected), // Lede (8 Dec motion batch)
                            tint = if (selected) {
                                if (glassBar) MaterialTheme.colorScheme.onSurface else selectedOn
                            } else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        }
                        androidx.compose.animation.AnimatedVisibility(
                            // Lede: the label opens with the tab picked, at the same time as the pill sets
                            // off, so the pill glides to a tab already growing instead of arriving and then
                            // being pushed by the label (that read as two jerks).
                            visible = if (sliding) selectedIndex == Filter.values.indexOf(item) else selected,
                            // Lede: the label opens on the pill's own spring and its text fades in as the pill arrives.
                            // Lede: the old name fades almost at once; the new one opens on the pill's own
                            // spring and its text only shows once the pill is nearly there, so no letters
                            // sit outside the pill while it travels.
                            enter = if (paper) androidx.compose.animation.EnterTransition.None else androidx.compose.animation.expandHorizontally(androidx.compose.animation.core.spring(dampingRatio = 1f, stiffness = 1400f)) +
                                androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(me.ash.reader.brief.ui.LedeDuration.Quick, delayMillis = if (sliding) 130 else 0)),
                            exit = if (paper) androidx.compose.animation.ExitTransition.None else androidx.compose.animation.shrinkHorizontally(androidx.compose.animation.core.spring(dampingRatio = 1f, stiffness = 1400f)) +
                                androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(60)),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Spacer(Modifier.width(me.ash.reader.brief.ui.style.BriefLook.labelGap.dp))
                                Text(
                                    text = item.toName().uppercase(),
                                    style = MaterialTheme.typography.labelMedium,
                                    letterSpacing = 0.8.sp,
                                    maxLines = 1,
                                    color = if (glassBar) MaterialTheme.colorScheme.onSurface else selectedOn,
                                )
                            }
                        }
                    }
                    } // Lede: Surface
                }
                } // Lede: ripple
            } else {
            Spacer(modifier = Modifier.width(filterBarPadding.coerceAtMost(MAX_BAR_PADDING.dp)))
            // Brief You: Classic and glass have no pill-shaped press highlight around a tab (its own square marks the selected one).
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.material3.LocalRippleConfiguration provides null // Lede: no grey press pill; the tab's own highlight swells instead
            ) {
            Filter.values.forEach { item ->
                val interaction = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()
                val wholeTab = sliding && filterBarStyle != FlowFilterBarStylePreference.Icon.value
                NavigationBarItem(
                    interactionSource = interaction,
                    // Lede: with labels, the sliding pill wraps the whole tab (icon and name), as in SimpMusic.
                    modifier = Modifier.height(containerHeight),
                    alwaysShowLabel = false,
                    // Lede: the name is drawn inside the icon slot, so the gap between icon and name is ours
                    // (Bottom bar → Icon to label gap) and the pill wraps both evenly.
                    icon = {
                        val glyph: @Composable () -> Unit = {
                            // Lede (owner, 21 Dec): Classic's quiet own move draws the fill in; Bold name makes the icon solid.
                            if (marksOn && marks.look() == "classic" && marks.on(me.ash.reader.brief.motion.TabMarks.Mark.Own)) me.ash.reader.brief.motion.QuietOwnIcon(
                                item.iconOutline, item.iconFilled, Filter.values.indexOf(item), lit(item), item.toName(),
                            ) else Icon(
                                imageVector = if (lit(item) && (filterBarFilled || (marksOn && marks.on(me.ash.reader.brief.motion.TabMarks.Mark.Bold)))) {
                                    item.iconFilled
                                } else {
                                    item.iconOutline
                                },
                                contentDescription = item.toName(),
                                modifier = Modifier.tabIconMotion(me.ash.reader.brief.motion.tabMoveAt(Filter.values.indexOf(item)), lit(item)), // Lede (8 Dec motion batch)
                            )
                        }
                        // Lede: the pill is measured around the icon and the name together (with room around
                        // them), so it grows with the gap and with longer names instead of staying a circle.
                        androidx.compose.foundation.layout.Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = (if (wholeTab) Modifier.widthIn(min = 48.dp).tabPillSlot(
                                pill, Filter.values.indexOf(item),
                                insetX = with(density) { -16.dp.toPx() },
                                insetY = with(density) { -2.dp.toPx() },
                            ) else Modifier).then(if (wholeTab) Modifier.tabPillNear(pill, Filter.values.indexOf(item)) else Modifier) // Lede: grows after the slot is measured (never around a measured child)
                                .onGloballyPositioned { c -> tabCenters[Filter.values.indexOf(item)] = c.boundsInRoot().center.x }, // Lede (21 Dec): for the tick
                        ) {
                        // Brief You: the bar draws its own indicator, which wiggles a little when its tab is picked.
                        // Classic: a small rounded square, Expressive: a pill. With glass on it is a translucent tint.
                        BarIndicator(
                            selected = filter == item,
                            pressed = pressed,
                            shape = if (classic) RoundedCornerShape(ClassicIconPillCorner) else Corner.Full,
                            color = if (sliding || paper || !pillOn) Color.Transparent else if (glassBar) MaterialTheme.colorScheme.primary.copy(alpha = 0.30f) else indicatorColor,
                            outline = if (paper && !sliding && pillOn) MaterialTheme.colorScheme.onSurface else null, // Lede (12 Dec): E-ink's ink outline
                            modifier = if (wholeTab) Modifier else Modifier.tabPillSlot(pill, Filter.values.indexOf(item)),
                        ) {
                            // Lede: hold an unlabelled tab for its name (not with the sliding pill, whose hold is the slide).
                            val labelShown = filterBarStyle == FlowFilterBarStylePreference.IconLabel.value ||
                                (filterBarStyle != FlowFilterBarStylePreference.Icon.value && lit(item))
                            me.ash.reader.brief.ui.LongPressHint(if (sliding || labelShown) null else item.toName()) { glyph() }
                        }
                        if (filterBarStyle != FlowFilterBarStylePreference.Icon.value) {
                            androidx.compose.animation.AnimatedVisibility(
                                visible = filterBarStyle == FlowFilterBarStylePreference.IconLabel.value || lit(item),
                            ) {
                                androidx.compose.foundation.layout.Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Spacer(Modifier.height(me.ash.reader.brief.ui.style.BriefLook.labelGap.dp))
                                    Text(
                                        // Lede (owner, 12 Dec): Classic prints the names in small capitals; E-ink makes the picked one bold.
                                        text = if (classic && !paper) item.toName().uppercase() else item.toName(),
                                        // Lede (owner, 21 Dec): Bold name turns the chosen name bold (500 to 800) per style.
                                        style = (if (classic && !paper) MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.9.sp) else MaterialTheme.typography.labelMedium)
                                            .copy(fontWeight = androidx.compose.ui.text.font.FontWeight(run {
                                                val boldOn = if (marksOn) marks.on(me.ash.reader.brief.motion.TabMarks.Mark.Bold) else paper
                                                val target = if (boldOn) (if (lit(item)) (if (paper) 700 else 800) else 500) else (if (classic && !paper) 600 else 500)
                                                val w by androidx.compose.animation.core.animateIntAsState(target, androidx.compose.animation.core.tween(if (marks.still) 0 else 240), label = "tabWeight")
                                                w
                                            })),
                                        modifier = if (marksOn && marks.on(me.ash.reader.brief.motion.TabMarks.Mark.Underline)) Modifier.tabUnderline(lit(item), marks.accent()) else Modifier,
                                        color = if (lit(item)) (if (glassBar) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface) else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                        }
                    },
                    label = null,
                    selected = lit(item),
                    onClick = {
//                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        view.playSoundEffect(SoundEffectConstants.CLICK)
                        pickNow(item)
                    },
                    colors = NavigationBarItemDefaults.colors(
                        indicatorColor = Color.Transparent,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        selectedIconColor = if (glassBar) MaterialTheme.colorScheme.onSurface else selectedOn,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        selectedTextColor = MaterialTheme.colorScheme.onSurface
                    )
                )
            }
            }
            Spacer(modifier = Modifier.width(filterBarPadding.coerceAtMost(MAX_BAR_PADDING.dp)))
            } // Brief You: not compact
        }
        if (aiInside && ai != null) {
            // Lede (owner, 19 Dec): Classic's fourth spot: a hairline divider, then the ✦ in the accent colour.
            Row(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .then(if (insideInsets) Modifier.windowInsetsPadding(NavigationBarDefaults.windowInsets) else Modifier),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.width(1.dp).height(28.dp).background(MaterialTheme.colorScheme.outlineVariant))
                Box(
                    modifier = Modifier
                        .size(width = 51.dp, height = 48.dp)
                        .clickable(onClickLabel = "AI gist") {
                            view.playSoundEffect(SoundEffectConstants.CLICK)
                            if (me.ash.reader.brief.ui.LedeGestures.haptics) me.ash.reader.brief.ui.LedeHaptics.tap()
                            ai.onTap()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    androidx.compose.material3.Icon(
                        if (ai.open) androidx.compose.material.icons.Icons.Outlined.Close else androidx.compose.material.icons.Icons.Outlined.AutoAwesome,
                        contentDescription = if (ai.open) "Close the gist" else "AI gist",
                        tint = if (paper) MaterialTheme.colorScheme.onSurface else if (ai.open) MaterialTheme.colorScheme.primary else (if (classic) me.ash.reader.brief.ui.LedeBrand.Orange else MaterialTheme.colorScheme.primary),
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
        } // Lede: the box holding the sliding pill
    }
    // Lede (owner, 9 Dec, pill mock-up): the pill's glow, drawn over the bar but outside its clip (a
    // halo around the pill, never inside it), so it is not cut off or boxy in dark mode.
    if (sliding && !compact && !paper && me.ash.reader.brief.ui.GlassPiece.glow > 0f) { // Lede (12 Dec): no glow in E-ink
        val glowColour = MaterialTheme.colorScheme.primary
        Box(Modifier.matchParentSize().drawBehind {
            pill.pillRect?.let { r ->
                drawGlowRect(r.topLeft, r.size, pill.pillRadius, glowColour, me.ash.reader.brief.ui.GlassPiece.glow / 100f, pill.pillLift, cutOut = true)
            }
        })
    }
    } // Lede: SolCube expand
    if (aiBeside && ai != null) {
        // Lede (owner, 19 Dec): a round ✦ right beside the floating bar, as tall as the Compact bar.
        Spacer(Modifier.width(8.dp))
        LedeFloatingButton(
            icon = androidx.compose.material.icons.Icons.Outlined.AutoAwesome,
            description = if (ai.open) "Close the gist" else "AI gist",
            round = true,
            open = ai.open,
            size = if (compact) 56.dp else 52.dp,
            onClick = ai.onTap,
        )
    }
    } // Lede: the Row with the AI button

    } // Brief You
}

/** A tab's highlight: it wiggles a little (a small turn and swell, settling like a spring) each time its tab is picked. */
@Composable
private fun BarIndicator(
    selected: Boolean,
    pressed: Boolean,
    shape: androidx.compose.ui.graphics.Shape,
    color: Color,
    modifier: Modifier = Modifier,
    outline: Color? = null,
    content: @Composable () -> Unit,
) {
    val wiggle = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(0f) }
    val glowInk = MaterialTheme.colorScheme.primary
    val edgeSoft = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
    androidx.compose.runtime.LaunchedEffect(selected) {
        // Lede (owner, 19 Dec): the highlight's little turn and swell belong to Expressive; Classic and E-ink keep it still.
        if (selected && me.ash.reader.brief.ui.style.LedeMotion.bouncy && !me.ash.reader.brief.motion.TabMarks.still) {
            wiggle.snapTo(1f)
            wiggle.animateTo(
                0f,
                androidx.compose.animation.core.spring(
                    dampingRatio = me.ash.reader.brief.ui.style.LedeMotion.bounce(0.6f), // Lede: settles quickly instead of wobbling
                    stiffness = androidx.compose.animation.core.Spring.StiffnessMedium,
                ),
            )
        }
    }
    // Held down: the highlight swells under the finger, like a drop of glass, and springs back when let go.
    val swell by androidx.compose.animation.core.animateFloatAsState(
        // Lede (owner, 19 Dec): Expressive swells like a drop; Classic only a touch; E-ink not at all.
        targetValue = if (!pressed || me.ash.reader.brief.ui.style.LedeMotion.still || me.ash.reader.brief.motion.TabMarks.still) 1f else if (me.ash.reader.brief.ui.style.LedeMotion.bouncy) 1.22f else 1.06f,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = me.ash.reader.brief.ui.style.LedeMotion.bounce(0.5f),
            stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow,
        ),
        label = "swell",
    )
    Box(
        modifier = modifier
            .graphicsLayer {
                val w = wiggle.value
                rotationZ = 2f * w
                scaleX = (1f + 0.10f * w) * swell
                scaleY = (1f + 0.10f * w) * swell
            }
            // Lede (owner, 21 Dec): the glow around the plain pill too (it was only round the sliding one).
            .then(if (selected && color != Color.Transparent && !me.ash.reader.brief.ui.style.BriefStyle.paper) Modifier.glassGlow(glowInk, 16.dp) else Modifier)
            .clip(shape)
            .background(if (selected) color else if (pressed) color.copy(alpha = color.alpha * 0.7f) else Color.Transparent)
            .then(if (outline != null && selected) Modifier.border(2.dp, outline, shape) else Modifier) // Lede (12 Dec): E-ink
            // Lede (owner, 21 Dec): the plain pill's edge (Soft: a faint line; Clear: an accent line).
            .then(if (outline == null && selected && color != Color.Transparent && me.ash.reader.brief.ui.GlassPiece.edgePlain > 0)
                Modifier.border(if (me.ash.reader.brief.ui.GlassPiece.edgePlain == 1) 1.dp else 1.5.dp, if (me.ash.reader.brief.ui.GlassPiece.edgePlain == 1) edgeSoft else glowInk.copy(alpha = 0.7f), shape) else Modifier)
            .padding(horizontal = 20.dp, vertical = 4.dp)
    ) { content() }
}

/** Lede: past this the tabs no longer fit and overlap. */
const val MAX_BAR_PADDING = 48

/**
 * Lede (owner, 12 Dec): the docked bar's top edge. Classic prints a thin ink line with a faint orange hairline just
 * under it (as the Classic banner and top bar); E-ink has a single 1.5 dp ink line.
 */
private fun Modifier.classicBarRules(paper: Boolean, ink: Color, night: Boolean): Modifier = drawWithContent {
    drawContent()
    if (paper) {
        drawRect(ink, size = androidx.compose.ui.geometry.Size(size.width, 1.5.dp.toPx()))
    } else {
        drawRect(ink.copy(alpha = 0.85f), size = androidx.compose.ui.geometry.Size(size.width, 1.dp.toPx()))
        // Lede (owner, 13 Dec, "toned down"): the orange rule is a 1 dp hairline at 45 % (it was 2 dp, full strength).
        drawRect(
            (if (night) LedeBrand.OrangeLight else LedeBrand.Orange).copy(alpha = 0.45f),
            topLeft = androidx.compose.ui.geometry.Offset(0f, 3.dp.toPx()),
            size = androidx.compose.ui.geometry.Size(size.width, 1.dp.toPx()),
        )
    }
}

/**
 * Lede (owner, 19 Dec, choice B): whether the bottom bar is a docked strip (Classic, E-ink, or edge to edge) rather than a
 * floating bar. There the AI button set to "By the bar" sits beside the list's title instead, so the strip keeps three
 * centred tabs; beside a floating bar it stays a round button of its own.
 */
@Composable
fun barIsDocked(): Boolean {
    val edge = me.ash.reader.brief.ui.adaptive.ledeClassicEdgeBar()
    val classic = me.ash.reader.brief.ui.style.BriefStyle.design == me.ash.reader.brief.ui.style.DesignStyle.Classic || me.ash.reader.brief.ui.style.BriefStyle.paper
    return edge || (classic && !me.ash.reader.brief.ui.style.BriefLook.compactBar)
}
