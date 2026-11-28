package me.ash.reader.brief.ui.style

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import me.ash.reader.brief.ui.glass.BriefGlass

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

/** A colourful page with a bar on it, the bar drawn in the look's way. */
@Composable
private fun LookPreview(look: BriefGlass.Look) {
    val dark = MaterialTheme.colorScheme.surface.let { 0.2126f * it.red + 0.7152f * it.green + 0.0722f * it.blue } < 0.5f
    val stripes = listOf(Color(0xFFFF9E5E), Color(0xFF4F8DF5), Color(0xFFFFD36B), Color(0xFF7ED6A5))
    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(22.dp))) {
        // The page behind: bold stripes and two headline-like lines, so blur and clarity both show.
        val page = Modifier.fillMaxSize().drawBehind {
            val w = 26.dp.toPx()
            var x = -size.height
            var i = 0
            while (x < size.width + size.height) {
                val p = androidx.compose.ui.graphics.Path().apply {
                    moveTo(x, size.height); lineTo(x + w, size.height); lineTo(x + w + size.height, 0f); lineTo(x + size.height, 0f); close()
                }
                drawPath(p, stripes[i % stripes.size]); x += w; i++
            }
            drawRoundRect(Color.Black.copy(alpha = 0.75f), Offset(18.dp.toPx(), 18.dp.toPx()), androidx.compose.ui.geometry.Size(size.width * 0.6f, 10.dp.toPx()), androidx.compose.ui.geometry.CornerRadius(5.dp.toPx()))
            drawRoundRect(Color.Black.copy(alpha = 0.5f), Offset(18.dp.toPx(), 36.dp.toPx()), androidx.compose.ui.geometry.Size(size.width * 0.4f, 8.dp.toPx()), androidx.compose.ui.geometry.CornerRadius(4.dp.toPx()))
        }
        Box(page)
        val shape = RoundedCornerShape(28.dp)
        val barMod = Modifier.align(Alignment.BottomCenter).padding(12.dp).fillMaxWidth().height(52.dp)
        val tintBase = if (dark) Color(0xFF15171C) else Color.White
        // What is behind the bar, blurred by the look's blur, then its frost, rim and shine on top.
        Box(barMod.clip(shape)) {
            Box(page.blur((look.blur * 0.6f).coerceAtLeast(0.1f).dp))
            Box(Modifier.fillMaxSize().background(tintBase.copy(alpha = look.frost / 100f * 0.95f)))
            if (look.grain > 0f) Box(Modifier.fillMaxSize().drawBehind {
                val rnd = java.util.Random(7)
                repeat((look.grain * 30).toInt()) {
                    drawCircle(Color.White.copy(alpha = 0.18f), 0.6.dp.toPx(), Offset(rnd.nextFloat() * size.width, rnd.nextFloat() * size.height))
                }
            })
            if (look.shine > 0f) Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.White.copy(alpha = look.shine / 100f), Color.Transparent))))
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                repeat(3) { i ->
                    Box(Modifier.size(if (i == 1) 30.dp else 10.dp, 10.dp).clip(CircleShape).background(if (dark) Color.White else Color.Black.copy(alpha = 0.75f)))
                }
            }
        }
        Box(barMod.border(if (look.refraction) 1.5.dp else 1.dp, Color.White.copy(alpha = look.rim / 100f * 0.8f), shape))
    }
}
