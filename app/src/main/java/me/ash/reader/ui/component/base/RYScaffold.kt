package me.ash.reader.ui.component.base

import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import me.ash.reader.brief.ui.drawSoftBackground
import me.ash.reader.brief.ui.barScrolled
import me.ash.reader.brief.ui.drawSoftBar
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.Box // Brief You
import androidx.compose.runtime.CompositionLocalProvider // Brief You
import androidx.compose.runtime.remember // Brief You
import me.ash.reader.brief.ui.CollapsedTitle // Brief You
import me.ash.reader.brief.ui.CollapsingTitle // Brief You
import me.ash.reader.brief.ui.LocalCollapsingTitle // Brief You
import me.ash.reader.brief.ui.measuresTitleBar // Brief You
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import me.ash.reader.ui.ext.surfaceColorAtElevation
import me.ash.reader.brief.ui.adaptive.ledeWideCap // Lede (adaptive UI, phase 3)
import me.ash.reader.ui.theme.palette.onDark
import androidx.compose.ui.geometry.Offset
import me.ash.reader.brief.brand.LedeOrange
import me.ash.reader.brief.ui.LocalSoftBar
import me.ash.reader.brief.ui.SoftWhere
import me.ash.reader.brief.ui.adaptive.LedeWidth
import me.ash.reader.brief.ui.style.BriefStyle

@OptIn(ExperimentalMaterial3Api::class)
@Deprecated("Use m3 Scaffold instead")
@Composable
fun RYScaffold(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    topBarTonalElevation: Dp = 0.dp,
    containerTonalElevation: Dp = 0.dp,
    floatingActionButtonPosition: FabPosition = FabPosition.End,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    topBar: (@Composable () -> Unit)? = null,
    bottomBar: (@Composable () -> Unit)? = null,
    floatingActionButton: (@Composable () -> Unit)? = null,
    contentMaxWidth: Dp? = LedeWidth.Form, // Lede (adaptive UI, phase 3): pages are capped and centred on wider windows (null: full width)
    softWhere: SoftWhere = SoftWhere.Settings, // Lede (owner, 10 Dec): which pages the soft background may show behind
    content: @Composable () -> Unit = {},
) {
    // Lede (owner, 10 Dec): the soft background (Color & style → hold Surfaces) behind the page; rows keep their own surfaces.
    val soft = me.ash.reader.brief.ui.softBackgroundOn(softWhere)
    val softColours = if (soft) me.ash.reader.brief.ui.softColours() else null
    // Brief You: the page's big title moves into the top bar as you scroll (like the article list).
    val collapsingTitle = remember { CollapsingTitle() } // Brief You
    collapsingTitle.barShowsTitle = topBar == null && (navigationIcon != null || actions != null) // Lede
    CompositionLocalProvider(LocalCollapsingTitle provides collapsingTitle) { // Brief You
    CompositionLocalProvider(LocalSoftBar provides softColours) { // Lede (owner, 10 Dec): bars sit in the soft background
    Scaffold(
        modifier =
            modifier.background(
                if (MaterialTheme.colorScheme.surface == Color.Black) Color.Black // Lede: AMOLED
                else MaterialTheme.colorScheme.surfaceColorAtElevation(
                    topBarTonalElevation,
                    color = containerColor,
                )
            ).then(if (softColours != null) Modifier.drawBehind { drawSoftBackground(softColours) } else Modifier),
        containerColor =
            if (softColours != null) Color.Transparent
            else MaterialTheme.colorScheme.surfaceColorAtElevation(
                containerTonalElevation,
                color = containerColor,
            ) onDark MaterialTheme.colorScheme.surface,
        // Lede (owner, 12 Dec): a Transparent container makes contentColorFor() fall back to the ambient (black) content
        // colour, so inherited titles went near-black on dark pages; keep page text onSurface in every theme.
        contentColor = MaterialTheme.colorScheme.onSurface,
        topBar = {
            // Lede (owner, 10 Dec, top bar A): on the soft background the bar draws its own fill and rules, by look. It
            // counts as scrolled once the page's big title has gone under it (pages with a scroll-linked bar also fill
            // through the TopAppBar's scrolled colour).
            val ink = MaterialTheme.colorScheme.onSurface
            val ruleAccent = if (me.ash.reader.brief.ui.isLedeColour()) LedeOrange else MaterialTheme.colorScheme.tertiary
            val scrolled by androidx.compose.animation.core.animateFloatAsState(
                if (softColours != null && collapsingTitle.reporter != null && !collapsingTitle.plain && collapsingTitle.shown < 0.5f) 1f else 0f,
                androidx.compose.animation.core.tween(150), label = "softBar")
            Box(Modifier.measuresTitleBar(collapsingTitle).then( // Brief You
                if (softColours != null) Modifier.drawBehind { drawSoftBar(softColours, scrolled, ink, ruleAccent) } else Modifier).then(
                // Lede (owner, 21 Dec, mock-up D): in E-ink a page's title in the bar has a ruled line under it, like print.
                if (BriefStyle.paper && collapsingTitle.plain) Modifier.drawWithContent {
                    drawContent()
                    val y = size.height - 1.dp.toPx()
                    drawLine(ink, Offset(12.dp.toPx(), y), Offset(size.width - 12.dp.toPx(), y), 2.dp.toPx())
                } else Modifier)) {
            if (topBar != null) topBar()
            else if (navigationIcon != null || actions != null) {
                TopAppBar(
                    title = { CollapsedTitle() }, // Brief You
                    navigationIcon = { navigationIcon?.invoke() },
                    actions = { actions?.invoke(this) },
                    colors =
                        // Lede (owner, 10 Dec): on the soft background the bar is clear at rest and takes the soft top colour when scrolled.
                        if (softColours != null) TopAppBarDefaults.topAppBarColors(containerColor = me.ash.reader.brief.ui.softBarRest, scrolledContainerColor = softColours.barScrolled())
                        else TopAppBarDefaults.topAppBarColors(
                            // Lede: on AMOLED black the top bar stays black, so it doesn't sit on
                            // the page as a grey slab.
                            containerColor =
                                if (MaterialTheme.colorScheme.surface == Color.Black) Color.Black
                                else MaterialTheme.colorScheme.surfaceColorAtElevation(
                                    topBarTonalElevation
                                )
                        ),
                )
            }
            } // Brief You
        },
        content = {
            val layoutDirection = LocalLayoutDirection.current
            Column(
                modifier =
                    Modifier.padding(
                        start = it.calculateStartPadding(layoutDirection),
                        end = it.calculateEndPadding(layoutDirection),
                    ).then(if (contentMaxWidth != null) Modifier.ledeWideCap(contentMaxWidth) else Modifier) // Lede (adaptive UI, phase 3)
            ) {
                Spacer(modifier = Modifier.height(it.calculateTopPadding()))
                content()
            }
        },
        bottomBar = { bottomBar?.invoke() },
        floatingActionButton = { floatingActionButton?.invoke() },
        floatingActionButtonPosition = floatingActionButtonPosition,
    )
    } // Lede: LocalSoftBar
    } // Brief You
}
