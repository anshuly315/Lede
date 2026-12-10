package me.ash.reader.ui.component.base

import androidx.compose.ui.draw.drawBehind
import me.ash.reader.brief.ui.drawSoftBackground
import me.ash.reader.brief.ui.barScrolled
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
    contentMaxWidth: Dp? = me.ash.reader.brief.ui.adaptive.LedeWidth.Form, // Lede (adaptive UI, phase 3): pages are capped and centred on wider windows (null: full width)
    softWhere: me.ash.reader.brief.ui.SoftWhere = me.ash.reader.brief.ui.SoftWhere.Settings, // Lede (owner, 10 Dec): which pages the soft background may show behind
    content: @Composable () -> Unit = {},
) {
    // Lede (owner, 10 Dec): the soft background (Color & style → hold Surfaces) behind the page; rows keep their own surfaces.
    val soft = me.ash.reader.brief.ui.softBackgroundOn(softWhere)
    val softColours = if (soft) me.ash.reader.brief.ui.softColours() else null
    // Brief You: the page's big title moves into the top bar as you scroll (like the article list).
    val collapsingTitle = remember { CollapsingTitle() } // Brief You
    CompositionLocalProvider(LocalCollapsingTitle provides collapsingTitle) { // Brief You
    androidx.compose.runtime.CompositionLocalProvider(me.ash.reader.brief.ui.LocalSoftBar provides softColours) { // Lede (owner, 10 Dec): bars sit in the soft background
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
        topBar = {
            Box(Modifier.measuresTitleBar(collapsingTitle)) { // Brief You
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
