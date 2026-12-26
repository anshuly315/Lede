package me.ash.reader.brief.ai

import me.ash.reader.brief.ui.openOrSay
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import android.content.Intent
import android.text.format.Formatter
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import kotlinx.coroutines.launch
import me.ash.reader.brief.ui.Button
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.OutlinedButton
import me.ash.reader.brief.ui.SelectedLook
import me.ash.reader.brief.ui.SheetTitle
import androidx.compose.foundation.BorderStroke
import me.ash.reader.brief.motion.SheetDepth

/**
 * Lede (owner, 12 Dec): the size sheet that Download opens on Settings → AI model, in place of the
 * old "Download Pocket AI?" dialog. One card per [ModelSize]: what it does well, what it gives up
 * next to today's model (Standard), the phone check as chips, and a short example; "Compare the
 * examples" shows one article summarised by each. Standard is picked first, so Download straight
 * away does what it always did. Light can't be downloaded in the app (Google gates it), so its
 * card opens its page and the file picker instead (owner's pick: import only).
 *
 * The example summaries are written to show the typical difference, not saved model output.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelSizeSheet(
    /** The size on the phone now, if any. */
    current: ModelSize?,
    onDownload: (ModelSize) -> Unit,
    onImport: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val state = me.ash.reader.brief.ui.rememberFullSheetState()
    val scope = rememberCoroutineScope()
    val checks = remember { ModelSize.entries.associateWith { PhoneCheck.of(context, it) } }
    var picked by rememberSaveable {
        mutableStateOf(
            (current?.takeIf { it.url != null && it != ModelSize.Standard } ?: ModelSize.Standard).id
        )
    }
    var comparing by rememberSaveable { mutableStateOf(false) }
    val size = ModelSize.byId(picked) ?: ModelSize.Standard
    val check = checks.getValue(size)
    val close: () -> Unit = { scope.launch { state.hide() }.invokeOnCompletion { onDismiss() } }
    SheetDepth.Track()
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = state) {
        Column(modifier = Modifier.padding(horizontal = 20.dp).navigationBarsPadding().padding(bottom = 12.dp)) {
            AnimatedContent(targetState = comparing, label = "sizeSheet", modifier = Modifier.weight(1f, fill = false)) { cmp ->
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    if (cmp) {
                        SheetTitle("How the sizes differ", "One sample article, summarised the way each size typically does.")
                        CompareSizes()
                    } else {
                        SheetTitle(
                            if (current == null) "Choose a model size" else "Change size",
                            "All of them run on this phone only. Nothing leaves it. You can change size later.",
                        )
                        ModelSize.entries.forEach { s ->
                            SizeCard(
                                size = s,
                                check = checks.getValue(s),
                                selected = s.id == picked,
                                onPhone = s == current,
                                onPick = { picked = s.id },
                                onOpenPage = { context.openOrSay { context.startActivity(Intent(Intent.ACTION_VIEW, s.page.toUri())) } },
                                onImport = {
                                    onImport()
                                    close()
                                },
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                }
            }
            TextButton(onClick = { comparing = !comparing }) {
                Text(if (comparing) "‹ Back to sizes" else "Compare the examples side by side ›")
            }
            if (!comparing && check.metered && size.url != null) {
                ToneLine("You're on mobile data", Tone.Warn)
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = close) { Text(stringResourceCancel()) }
                Spacer(Modifier.width(8.dp))
                val already = size == current
                val label =
                    when {
                        already -> "On this phone"
                        !check.enoughSpace ->
                            "Free up ${Formatter.formatShortFileSize(context, check.needBytes - check.freeBytes)}"
                        else -> "Download ${Formatter.formatShortFileSize(context, size.bytes)}"
                    }
                Button(
                    onClick = {
                        onDownload(size)
                        close()
                    },
                    enabled = size.url != null && !already && check.enoughSpace,
                ) {
                    Text(label)
                }
            }
        }
    }
}

@Composable private fun stringResourceCancel() = androidx.compose.ui.res.stringResource(me.ash.reader.R.string.cancel)

private enum class Tone { Ok, Warn, Bad }

@Composable
private fun toneColours(tone: Tone): Pair<Color, Color> {
    val scheme = MaterialTheme.colorScheme
    return when (tone) {
        Tone.Ok -> scheme.surfaceContainerHighest to scheme.onSurface
        Tone.Warn -> scheme.tertiaryContainer to scheme.onTertiaryContainer
        Tone.Bad -> scheme.errorContainer to scheme.onErrorContainer
    }
}

@Composable
private fun ToneLine(text: String, tone: Tone) {
    val (back, fore) = toneColours(tone)
    Text(
        text = (if (tone == Tone.Ok) "✓  " else "!  ") + text,
        style = MaterialTheme.typography.bodyMedium,
        color = fore,
        modifier =
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(Corner.Small))
                .background(back)
                .padding(horizontal = 14.dp, vertical = 9.dp),
    )
}

@Composable
private fun Chip(text: String, tone: Tone) {
    val (back, fore) = toneColours(tone)
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = fore,
        modifier = Modifier.clip(Corner.Full).background(back).padding(horizontal = 9.dp, vertical = 3.dp),
    )
}

/** The chips under a size's name: memory fit and, when short, space. */
@Composable
private fun fitChips(size: ModelSize, check: PhoneCheck): List<Pair<String, Tone>> {
    val context = LocalContext.current
    return buildList {
        when (check.fitFor(size)) {
            PhoneCheck.Fit.Good -> add("Good fit: ${check.nominalGb} GB" to Tone.Ok)
            PhoneCheck.Fit.Okay -> add("Tight on ${check.nominalGb} GB" to Tone.Warn)
            PhoneCheck.Fit.Poor -> add("Likely too little memory: ${check.nominalGb} GB" to Tone.Bad)
        }
        if (size.url != null && !check.enoughSpace) {
            add("Free up ${Formatter.formatShortFileSize(context, check.needBytes - check.freeBytes)} first" to Tone.Bad)
        }
        when (size) {
            ModelSize.Light -> add("Fastest" to Tone.Ok)
            ModelSize.Best -> add("Slower" to Tone.Warn)
            ModelSize.Standard -> {}
        }
    }
}

/** The size's short name (Light, Standard, Best). */
internal val ModelSize.title get() = when (this) { ModelSize.Light -> "Light"; ModelSize.Standard -> "Standard"; ModelSize.Best -> "Best" }

/** How each size differs from today's model (Standard). */
private val ModelSize.versusToday: String
    get() =
        when (this) {
            ModelSize.Light ->
                "Next to today's model: 5× smaller and quicker, about half the memory. Reads only the start of long " +
                    "articles (about 4,500 letters), often drops numbers and names, weak in Hindi and other languages."
            ModelSize.Standard ->
                "Today's model. Keeps the key facts, numbers and who said what; reads long articles whole. " +
                    "Briefings, Ask AI and folder sorting are tuned for it."
            ModelSize.Best ->
                "Next to today's model: 1.1 GB bigger, about twice the memory, slower. A little more detail and better " +
                    "with other languages. Best on 12 GB phones."
        }

private const val SAMPLE_TITLE = "Night buses approved for three city routes in year-long trial"

private val ModelSize.example: String
    get() =
        when (this) {
            ModelSize.Light -> "The council approved a plan to run buses all night. The trial will start soon and workers support it."
            ModelSize.Standard ->
                "The council approved a 12-month all-night bus trial on three routes from March, costing ₹18 crore. " +
                    "It ends early if fewer than 40 people ride per hour."
            ModelSize.Best ->
                "The council approved a 12-month all-night bus trial on routes 4, 11 and 27 from March, costing ₹18 crore; " +
                    "it ends early if ridership is under 40 an hour by month nine. Unions backed it; two councillors " +
                    "opposed it over the cost."
        }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SizeCard(
    size: ModelSize,
    check: PhoneCheck,
    selected: Boolean,
    onPhone: Boolean,
    onPick: () -> Unit,
    onOpenPage: () -> Unit,
    onImport: () -> Unit,
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val downloadable = size.url != null
    // As the old dialog: too little memory is a warning (the red chip), not a stop.
    val pickable = downloadable
    val shape = RoundedCornerShape(Corner.Card)
    val chosen = selected && downloadable
    Surface(
        shape = shape,
        color = if (chosen) SelectedLook.fill(true) else scheme.surfaceContainerHigh,
        contentColor = scheme.onSurface,
        border = if (chosen) BorderStroke(SelectedLook.Ring, SelectedLook.ring(true)) else null,
        modifier = Modifier.fillMaxWidth().clip(shape).then(if (pickable) Modifier.clickable(onClick = onPick) else Modifier),
    ) {
        Column(Modifier.padding(start = 12.dp, end = 14.dp, top = 10.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (downloadable) {
                    RadioButton(selected = chosen, onClick = if (pickable) onPick else null, enabled = pickable, modifier = Modifier.size(36.dp).semantics { contentDescription = size.title })
                } else {
                    Spacer(Modifier.width(4.dp))
                }
                Text(size.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                Spacer(Modifier.width(8.dp))
                Text(
                    Formatter.formatShortFileSize(context, size.bytes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                )
                Spacer(Modifier.weight(1f))
                when {
                    onPhone -> Chip("On this phone", Tone.Ok)
                    size == ModelSize.Standard -> Chip("Recommended", Tone.Ok)
                    !downloadable -> Chip("You fetch it", Tone.Warn)
                }
            }
            Text(
                "${size.modelName} · Google",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(start = if (downloadable) 36.dp else 4.dp),
            )
            Column(Modifier.padding(start = 4.dp, top = 6.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    fitChips(size, check).forEach { (t, tone) -> Chip(t, tone) }
                }
                Text(size.versusToday, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
                Column(
                    Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(Corner.Small))
                        .background(scheme.surfaceContainerLowest).padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_example), style = MaterialTheme.typography.labelSmall, color = scheme.primary)
                    Text(size.example, style = MaterialTheme.typography.bodySmall)
                }
                if (!downloadable) {
                    Text(
                        "Google asks you to sign in to Hugging Face and accept its terms before downloading this one, " +
                            "so the app can't fetch it. Open the page, accept, download gemma3-1b-it-int4.litertlm, " +
                            "then come back and import it.",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onOpenPage) {
                            Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_hugging_face))
                        }
                        OutlinedButton(onClick = onImport) {
                            Icon(Icons.Outlined.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_import_file))
                        }
                    }
                }
            }
        }
    }
}

/** One sample article and the three summaries, under one another. */
@Composable
private fun CompareSizes() {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(Corner.Small)).background(scheme.surfaceContainerHigh)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Text(SAMPLE_TITLE, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
        Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_sample_article_1_100_words), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
    }
    Spacer(Modifier.height(10.dp))
    ModelSize.entries.forEach { s ->
        Column(
            Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(Corner.Small))
                .background(scheme.surfaceContainerLow).padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(s.title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                Spacer(Modifier.width(8.dp))
                Text(
                    Formatter.formatShortFileSize(context, s.bytes) + if (s == ModelSize.Standard) " · today's model" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
            Text(s.example, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
        }
    }
    Text(
        "Light leaves out the dates, cost and the rule for ending early. Best adds the route numbers and who " +
            "backed or opposed it. The gap is wider for long articles and for summaries in Hindi.",
        style = MaterialTheme.typography.bodySmall,
        color = scheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 2.dp, bottom = 4.dp),
    )
}
