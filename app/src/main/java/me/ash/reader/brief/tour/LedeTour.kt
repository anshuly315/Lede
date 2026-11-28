package me.ash.reader.brief.tour

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.SwipeUp
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import kotlinx.coroutines.launch

/**
 * Lede: the what's-new cards (roadmap item 20; the first-run tour is BriefTour). Short cards you can
 * skip, shown once after an update per [WHATS_NEW_ID]. Settings → About → "What's new" shows them again.
 */
object LedeTour {
    /** Change when the what's-new cards change, so they show once more after an update. */
    private const val WHATS_NEW_ID = "1.1-a"

    data class Card(val icon: ImageVector, val title: String, val text: String)

    val whatsNew = listOf(
        Card(Icons.Outlined.Explore, "For you", "Stories on topics you choose, under Wikimedia's picture of the day. Swipe past All to open it. Save a story for later or follow its site from the ⋮ menu."),
        Card(Icons.Outlined.SwipeUp, "Briefing from Feeds", "Swipe up past the end of the Feeds list to open Briefing, with a greeting in Expressive or a masthead in Classic."),
        Card(Icons.Outlined.AutoAwesome, "Summary box", "A summary box under the headline of each article: write, listen, copy, share or ask."),
        Card(Icons.Outlined.TextFields, "Reading", "Font chips in Reading style, Fast Reading, and the E-ink look's newspaper-style list."),
        Card(Icons.Outlined.RecordVoiceOver, "Lede voices", "Natural Piper voices for reading aloud, downloaded only when you pick one (Settings → Read aloud)."),
        Card(Icons.Outlined.Gesture, "Small touches", "The sync signal turns grey when a sync fails, Add Feed shows what you already follow, and the article pill's padding can be set."),
    )

    var cards by mutableStateOf<List<Card>>(emptyList())
        private set

    /** Called once per fresh launch, after the opening animation. */
    fun checkOnLaunch(context: Context) {
        val p = prefs(context)
        val info = runCatching { context.packageManager.getPackageInfo(context.packageName, 0) }.getOrNull()
        val fresh = info != null && info.firstInstallTime == info.lastUpdateTime
        // A fresh install already gets the first-run tour (BriefTour); it skips these cards.
        if (p.getString("whats_new_seen", null) != WHATS_NEW_ID) {
            if (!fresh) cards = whatsNew
            p.edit { putString("whats_new_seen", WHATS_NEW_ID) }
        }
    }

    /** Settings → About → What's new. */
    fun showWhatsNew() { cards = whatsNew }

    fun dismiss() { cards = emptyList() }

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences("lede_tour", Context.MODE_PRIVATE)
}

/** Draws the tour over the app while it has cards. */
@Composable
fun LedeTourHost() {
    val cards = LedeTour.cards
    AnimatedVisibility(visible = cards.isNotEmpty(), enter = fadeIn(), exit = fadeOut()) {
        val shown = remember(cards.isNotEmpty()) { cards }
        if (shown.isEmpty()) return@AnimatedVisibility
        val pager = rememberPagerState { shown.size }
        val scope = rememberCoroutineScope()
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
            contentAlignment = Alignment.BottomCenter,
        ) {
            Surface(
                shape = RoundedCornerShape(me.ash.reader.brief.ui.Corner.Banner),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(16.dp)
                    .widthIn(max = 480.dp)
                    .fillMaxWidth(),
            ) {
                Column(Modifier.padding(vertical = 20.dp)) {
                    HorizontalPager(state = pager, modifier = Modifier.fillMaxWidth().height(250.dp)) { i ->
                        val c = shown[i]
                        Column(
                            Modifier.fillMaxSize().padding(horizontal = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(72.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(c.icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(36.dp))
                                }
                            }
                            Spacer(Modifier.height(16.dp))
                            Text(c.title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), textAlign = TextAlign.Center)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                c.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                    // Dots
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.Center) {
                        repeat(shown.size) { i ->
                            Box(
                                Modifier
                                    .padding(3.dp)
                                    .size(if (i == pager.currentPage) 8.dp else 6.dp)
                                    .background(
                                        if (i == pager.currentPage) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                        CircleShape,
                                    )
                            )
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val last = pager.currentPage == shown.lastIndex
                        TextButton(onClick = { LedeTour.dismiss() }, enabled = !last) { Text(if (last) "" else "Skip") }
                        Button(onClick = {
                            if (last) LedeTour.dismiss() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
                        }) { Text(if (last) "Done" else "Next") }
                    }
                }
            }
        }
    }
}
