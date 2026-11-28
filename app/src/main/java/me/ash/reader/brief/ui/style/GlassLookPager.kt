package me.ash.reader.brief.ui.style

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import me.ash.reader.brief.ui.glass.BriefGlass
import me.ash.reader.brief.ui.glass.glass
import com.kyant.backdrop.backdrops.layerBackdrop
import androidx.compose.foundation.layout.fillMaxHeight

/**
 * Lede: the four glass looks as a pager, the same way the design style is picked: swipe (or tap a
 * name) and the look is applied. Each page draws the same colourful page with a small bar on it,
 * the bar drawn the way that look treats what is behind it. Only shown while glass is on. The
 * sliders for fine-tuning are in Hidden settings.
 */
@Composable
fun GlassLookPager(visible: Boolean) {
    AnimatedVisibility(visible, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
        val context = LocalContext.current
        BriefGlass.init(context)
        val looks = BriefGlass.Look.entries
        val start = BriefGlass.currentLook()?.let { looks.indexOf(it) } ?: 1
        val pager = rememberPagerState(initialPage = start) { looks.size }
        val scope = rememberCoroutineScope()
        LaunchedEffect(pager) {
            var first = true
            snapshotFlow { pager.settledPage }.collect { page ->
                // The first settle is where it opened; applying it would undo fine-tuning.
                if (first) { first = false; return@collect }
                if (BriefGlass.currentLook() != looks[page]) BriefGlass.apply(context, looks[page])
            }
        }
        Column(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            HorizontalPager(
                state = pager,
                pageSpacing = 12.dp,
                contentPadding = PaddingValues(horizontal = 40.dp),
                modifier = Modifier.fillMaxWidth().height(150.dp),
            ) { page -> LookPreview(looks[page]) }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                looks.forEachIndexed { i, l ->
                    val on = pager.currentPage == i
                    Text(
                        l.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (on) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.clip(CircleShape)
                            .background(if (on) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                            .clickable { scope.launch { pager.animateScrollToPage(i) } }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
            Text(
                looks[pager.currentPage].description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp),
            )
        }
    }
}

/**
 * The same colourful page as the Glass page's sample, with a bar drawn by the real glass in this
 * look's values (blur, frost, tint, colour, grain, shine, rim and refraction), so what you see is
 * what the bars will look like.
 */
@Composable
private fun LookPreview(look: BriefGlass.Look) {
    val backdrop = com.kyant.backdrop.backdrops.rememberLayerBackdrop()
    val colours = listOf(Color(0xFFE76F51), Color(0xFFF4A261), Color(0xFF2A9D8F), Color(0xFF264653), Color(0xFF8E7DBE))
    val round = BriefStyle.design != DesignStyle.Classic
    val barShape = RoundedCornerShape(if (round) 32.dp else 16.dp)
    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(22.dp))) {
        Row(Modifier.matchParentSize().layerBackdrop(backdrop)) {
            colours.forEach { c ->
                Box(Modifier.weight(1f).fillMaxHeight().background(c), contentAlignment = Alignment.Center) {
                    Text("Aa", color = Color.White, style = MaterialTheme.typography.titleLarge)
                }
            }
        }
        Row(
            Modifier.align(Alignment.Center).padding(horizontal = 22.dp).fillMaxWidth().height(60.dp)
                .glass(backdrop, barShape, look = look),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(3) { i ->
                Box(Modifier.size(if (i == 1) 34.dp else 12.dp, 12.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurface.copy(alpha = if (i == 1) 0.9f else 0.6f)))
            }
        }
    }
}
