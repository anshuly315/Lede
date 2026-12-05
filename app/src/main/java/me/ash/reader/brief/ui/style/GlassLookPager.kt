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
 * Lede: the four glass looks as four small tiles in one row (tap one to apply it), each a colourful
 * strip with a small bar drawn the way that look treats what is behind it. Only shown while glass is
 * on. The sliders for fine-tuning are in Hidden settings.
 */
@Composable
fun GlassLookPager(visible: Boolean) {
    AnimatedVisibility(visible, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
        val context = LocalContext.current
        BriefGlass.init(context)
        val current = BriefGlass.currentLook()
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BriefGlass.Look.entries.forEach { look ->
                val on = current == look
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable { BriefGlass.apply(context, look) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier.fillMaxWidth().height(40.dp)
                            .border(2.dp, if (on) MaterialTheme.colorScheme.primary else Color.Transparent, RoundedCornerShape(12.dp))
                            .padding(3.dp),
                    ) { LookPreview(look) }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        look.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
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
    val barShape = RoundedCornerShape(if (round) 8.dp else 4.dp)
    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(9.dp))) {
        Row(Modifier.matchParentSize().layerBackdrop(backdrop)) {
            colours.forEach { c -> Box(Modifier.weight(1f).fillMaxHeight().background(c)) }
        }
        Box(Modifier.align(Alignment.Center).padding(horizontal = 8.dp).fillMaxWidth().height(16.dp).glass(backdrop, barShape, look = look))
    }
}
