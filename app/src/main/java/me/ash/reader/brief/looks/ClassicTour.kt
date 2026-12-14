package me.ash.reader.brief.looks

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import me.ash.reader.R
import me.ash.reader.brief.tour.Interests
import me.ash.reader.brief.ui.GoogleSansFontFamily
import me.ash.reader.brief.ui.LedeHaptics
import me.ash.reader.brief.ui.NewsreaderFontFamily

// Lede (startup v2, owner 14 Dec): the Classic tour ("B + C"). A flat page: Skip top left and three dashes top right,
// an ink double rule, the big centred wordmark, NEWS, UNDERSTOOD., a full-width orange rule, then a large serif
// headline on the left. From Topics on the wordmark has glided to the top left and the pages are ruled: Topics is a
// ruled index of square cells, Hold for more square rows. Buttons have 10 dp corners. No circle, no rounded sheet.

/** The wordmark's height (dp) centred on Welcome and small at the top left from Topics on, and where its top sits. */
private const val MARK_BIG = 64f
private const val MARK_SMALL = 28f
private const val MARK_Y_BIG = 78f
private const val MARK_Y_SMALL = 18f

@Composable
internal fun BoxScope.ClassicBackground(f: TourFrame) {
    val dark = LocalStylePalette.current.dark
    Canvas(Modifier.matchParentSize()) {
        // A faint warm light from the top right, as on the owner's picture; none at night.
        if (!dark) drawRect(Brush.radialGradient(listOf(Color(0x40FFD6B8), Color(0x00FFD6B8)), center = Offset(size.width * .72f, size.height * .2f), radius = size.width * .8f))
    }
}

@Composable
internal fun BoxScope.ClassicShared(f: TourFrame) {
    GlidingWordmark(MARK_BIG.dp) { markW, boxW, d ->
        val k = eIO(f.pos().coerceIn(0f, 1f))
        val s = mixf(1f, MARK_SMALL / MARK_BIG, k)
        val x = mixf((boxW - markW) / 2f, 24f * d, k)
        val y = f.top.value * d + mixf(MARK_Y_BIG, MARK_Y_SMALL, k) * d
        Offset(x, y) to s
    }
    ProgressDashes(f, Modifier.align(Alignment.TopEnd).padding(end = 24.dp, top = f.top + 30.dp))
}

/** Classic's kicker: small orange capitals. */
@Composable
private fun Kicker(text: String) {
    Text(text.uppercase(), style = TextStyle(fontFamily = GoogleSansFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, letterSpacing = .14.em), color = LocalStylePalette.current.kicker)
}

/** An ink rule [h] thick. */
@Composable
private fun Rule(h: Float = 1f, color: Color = LocalStylePalette.current.rule) {
    Box(Modifier.fillMaxWidth().height(h.dp).background(color))
}

@Composable
internal fun ClassicPage(f: TourFrame, index: Int) {
    when (index) {
        0 -> ClassicWelcome(f)
        1 -> ClassicTopics(f)
        else -> ClassicHold(f)
    }
}

@Composable
private fun ClassicWelcome(f: TourFrame) {
    val scheme = MaterialTheme.colorScheme
    val pal = LocalStylePalette.current
    Box {
        Text(
            stringResource(R.string.tour_skip), style = SansLabel.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium), color = pal.muted,
            modifier = Modifier.padding(start = 12.dp, top = f.top + 18.dp).clip(RoundedCornerShape(50)).clickable(enabled = !f.preview) { f.nav.onSkip() }.padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
    PageColumn(f, topGap = 62.dp) {
        // The ink double rule over the masthead.
        Rule(2f, pal.rule); Spacer(Modifier.height(3.dp)); Rule(1f, pal.rule)
        Spacer(Modifier.height((MARK_BIG + 18f).dp)) // the wordmark sits here (drawn once, it glides)
        Text("NEWS, UNDERSTOOD.", style = TextStyle(fontFamily = GoogleSansFontFamily, fontWeight = FontWeight.Medium, fontSize = 13.sp, letterSpacing = .2.em), color = pal.muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(14.dp))
        Rule(3f, pal.accent)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Spacer(Modifier.height(20.dp))
            Kicker("Welcome to Lede")
            Spacer(Modifier.height(6.dp))
            Text(
                buildAnnotatedString {
                    append("Read what matters.\n")
                    withStyle(SpanStyle(color = pal.blue)) { append("Skip the rest.") }
                },
                style = TextStyle(fontFamily = NewsreaderFontFamily, fontWeight = FontWeight.Bold, fontSize = 40.sp, lineHeight = 42.sp, letterSpacing = (-.01).em),
                color = scheme.onSurface,
            )
            Spacer(Modifier.height(14.dp))
            Text("Your feeds, and the AI that sums them up, stay on this phone.", style = SansBody.copy(fontSize = 15.5.sp, lineHeight = 22.sp), color = pal.muted)
            Spacer(Modifier.height(18.dp))
            Rule(1f, pal.hairline)
            listOf(Icons.AutoMirrored.Rounded.Sort to "Pick what you read about", Icons.Rounded.RadioButtonChecked to "Hold things for more").forEach { (icon, text) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 15.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(icon, null, tint = pal.accent, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(18.dp))
                    Text(text, style = SansBody.copy(fontSize = 16.sp), color = scheme.onSurface)
                }
                Rule(1f, pal.hairline)
            }
        }
        Spacer(Modifier.height(12.dp))
        PageButtons(f, 0)
    }
}

@Composable
private fun ClassicTitle(kicker: String, title: String, trailing: (@Composable () -> Unit)? = null) {
    val scheme = MaterialTheme.colorScheme
    Kicker(kicker)
    Spacer(Modifier.height(6.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = TextStyle(fontFamily = NewsreaderFontFamily, fontWeight = FontWeight.Bold, fontSize = 31.sp, lineHeight = 34.sp), color = scheme.onSurface, modifier = Modifier.weight(1f))
        if (trailing != null) trailing()
    }
    Spacer(Modifier.height(16.dp))
    Rule(2f)
}

@Composable
private fun ClassicTopics(f: TourFrame) {
    val scheme = MaterialTheme.colorScheme
    val pal = LocalStylePalette.current
    val context = LocalContext.current
    val all = remember { Interests.all(context) }
    var expanded by remember { mutableStateOf(false) }
    val chosen = f.ui.chosen
    PageColumn(f, topGap = 76.dp) {
        ClassicTitle("Your signal", "What do you read about?")
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
            Text("${chosen.size} picked", style = SansLabel.copy(fontSize = 14.sp), color = scheme.onSurface, modifier = Modifier.weight(1f))
            Text("Change this any time", style = SansBody.copy(fontSize = 13.5.sp), color = pal.muted)
        }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val cellH = 40.dp
            val rows = ((maxHeight - 36.dp) / cellH).toInt().coerceIn(1, 14)
            val ordered = (all.take(Interests.FIRST) + all.drop(Interests.FIRST).filter { it.key in chosen } + all.drop(Interests.FIRST)).distinct()
            val shown = if (expanded) all else ordered.take(rows * 2)
            Column(Modifier.then(if (expanded) Modifier.verticalScroll(rememberScrollState()) else Modifier)) {
                // The ruled index: square cells, a 4 dp colour bar per topic; a picked cell turns navy with a white tick.
                Column(Modifier.border(1.dp, pal.hairline)) {
                    shown.chunked(2).forEach { pair ->
                        Row {
                            pair.forEach { interest ->
                                val on = interest.key in chosen
                                Row(
                                    Modifier.weight(1f).height(cellH).border(.5.dp, pal.hairline)
                                        .background(if (on) scheme.primary else Color.Transparent)
                                        .clickable(enabled = !f.preview) { LedeHaptics.tick(); f.ui.onToggle(interest.key) }
                                        .padding(start = 10.dp, end = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(Modifier.width(4.dp).height(18.dp).background(Interests.colour(interest, all.indexOf(interest))))
                                    Spacer(Modifier.width(10.dp))
                                    Text(topicName(interest), style = SansBody.copy(fontSize = 14.5.sp), color = if (on) scheme.onPrimary else scheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    if (on) Icon(Icons.Rounded.Check, null, tint = scheme.onPrimary, modifier = Modifier.size(16.dp))
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
                if (!expanded && all.size > shown.size) Text(
                    "+ ${all.size - shown.size} more", style = SansLabel.copy(fontSize = 14.sp), color = pal.blue,
                    modifier = Modifier.padding(top = 4.dp).clip(RoundedCornerShape(6.dp)).clickable(enabled = !f.preview) { expanded = true }.padding(vertical = 8.dp, horizontal = 2.dp),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        PageButtons(f, 1)
    }
}

@Composable
private fun ClassicHold(f: TourFrame) {
    val scheme = MaterialTheme.colorScheme
    val pal = LocalStylePalette.current
    PageColumn(f, topGap = 76.dp) {
        ClassicTitle("One last thing", "Hold for more") {
            // The tonal disc with the hand: the bridge's opening starts from it.
            Box(
                Modifier.size(48.dp).onGloballyPositioned { if (!f.preview) TourHandoff.centre = it.boundsInWindow().center }
                    .clip(CircleShape).background(scheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.TouchApp, null, tint = scheme.onPrimaryContainer, modifier = Modifier.size(24.dp))
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("Press and hold any story, folder or setting to see what else it can do.", style = SansBody, color = pal.muted)
        Spacer(Modifier.height(16.dp))
        Column(Modifier.weight(1f)) {
            HoldDemoRows(f)
            Spacer(Modifier.height(20.dp))
            InSettingsLine(f)
        }
        TermsLine(f)
        PageButtons(f, 2)
    }
}
