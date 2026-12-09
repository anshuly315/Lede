@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package me.ash.reader.brief.ai

import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Close
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.OutlinedButton // Brief You
import androidx.compose.foundation.BorderStroke
import me.ash.reader.brief.ui.GoogleSansWideFontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.material3.toShape
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.CircularWavyProgressIndicator
import me.ash.reader.brief.ui.FilledTonalButton // Brief You
import androidx.compose.material3.ButtonDefaults
import me.ash.reader.brief.ui.Button // Brief You
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import me.ash.reader.brief.ui.InWindowAlertDialog
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Downloading
import androidx.compose.material.icons.outlined.AutoAwesome
import android.content.Intent
import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import me.ash.reader.brief.ui.TextButton // Brief You
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import me.ash.reader.R
import me.ash.reader.brief.ai.GemmaSummarizer
import me.ash.reader.brief.ai.ModelState
import me.ash.reader.ui.component.base.DisplayText
import me.ash.reader.ui.component.base.FeedbackIconButton
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.component.base.Subtitle
import me.ash.reader.ui.ext.collectAsStateValue
import me.ash.reader.ui.theme.palette.onLight

private enum class PromptKind {
    Article,
    Gist,
    Card,
}

@Composable
fun AiSettingsPage(
    onBack: () -> Unit,
    /** Lede: "prompts" shows only the Briefing prompts (their own page); null is the main page. */
    only: String? = null,
    viewModel: AiSettingsViewModel = hiltViewModel(),
) {
    val backStack = me.ash.reader.brief.ui.LocalBackStack.current
    val context = LocalContext.current
    val model = viewModel.modelState.collectAsStateValue()
    val articlePrompt = viewModel.articlePrompt.collectAsStateValue()
    val gistPrompt = viewModel.gistPrompt.collectAsStateValue()
    val cardPrompt = viewModel.cardPrompt.collectAsStateValue()
    var editing by rememberSaveable { mutableStateOf<PromptKind?>(null) }
    var downloadAsk by rememberSaveable { mutableStateOf(false) }
    var languageDialog by rememberSaveable { mutableStateOf(false) } // Lede
    var allLanguagesDialog by rememberSaveable { mutableStateOf(false) } // Lede
    val summaryLanguage = viewModel.summaryLanguage.collectAsStateValue() // Lede
    if (downloadAsk) {
        DownloadDialog(
            onDownload = {
                downloadAsk = false
                viewModel.startDownload()
            },
            onOpenPage = {
                downloadAsk = false
                context.startActivity(Intent(Intent.ACTION_VIEW, GemmaSummarizer.MODEL_PAGE.toUri()))
            },
            onDismiss = { downloadAsk = false },
        )
    }

    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri?.let(viewModel::importModel)
        }

    // Read You's settings-page scaffold (deprecated by Read You, but all of Read You's settings
    // pages still use it), so this page looks like the others.
    @Suppress("DEPRECATION")
    RYScaffold(
        containerColor =
            MaterialTheme.colorScheme.surface onLight MaterialTheme.colorScheme.inverseOnSurface,
        navigationIcon = {
            FeedbackIconButton(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.back),
                tint = MaterialTheme.colorScheme.onSurface,
                onClick = onBack,
            )
        },
        content = {
            me.ash.reader.brief.ui.LedeSettingsPage(gap = 6.dp) { // Lede (owner, 6 Dec evening): fills the page; scrolls only if it must
                if (only == "prompts") item {
                    DisplayText(text = stringResource(R.string.ai_settings_instructions), desc = "")
                }
                if (only == null) item {
                    DisplayText(text = stringResource(R.string.ai_settings), desc = "")
                    Spacer(modifier = Modifier.height(8.dp))
                    // The model at a glance, with what to do next right inside the card.
                    ModelHero(
                        model = model,
                        // The phone check first, then the download inside the app.
                        onDownload = { downloadAsk = true },
                        onImport = { picker.launch(arrayOf("*/*")) },
                        onRemove = viewModel::removeModel,
                        onCancelDownload = viewModel::cancelDownload,
                    )
                }
                if (only == null) item { // Lede (from Brief You): load the on-phone model at start, or when first used
                    val switchCtx = androidx.compose.ui.platform.LocalContext.current
                    me.ash.reader.brief.ui.LedeSwitches.init(switchCtx)
                    val aiOpen = me.ash.reader.brief.ui.rememberHoldOpen(listOf("Where the AI summary shows", "Summary length and style in the box", "Pocket AI look", "Plain headlines"))
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "At start")
                    me.ash.reader.brief.ui.SettingGroup {
                        me.ash.reader.ui.page.settings.SettingItem(
                            title = "Prepare the model at start",
                            desc = "Loads the model when the app opens, so the first summary is quick. Off, it loads when first used and saves memory.",
                            onClick = { me.ash.reader.brief.ui.LedeSwitches.setPrepareAi(switchCtx, !me.ash.reader.brief.ui.LedeSwitches.prepareAi) },
                            onLongClick = { aiOpen.value = !aiOpen.value }, revealOpen = aiOpen.value, // Lede (owner, 9 Dec): hold for the AI options that were in Advanced
                        ) {
                            me.ash.reader.ui.component.base.RYSwitch(activated = me.ash.reader.brief.ui.LedeSwitches.prepareAi) {
                                me.ash.reader.brief.ui.LedeSwitches.setPrepareAi(switchCtx, !me.ash.reader.brief.ui.LedeSwitches.prepareAi)
                            }
                        }
                    }
                    me.ash.reader.brief.ui.HoldOptions(aiOpen.value, "Summaries and Pocket AI") { me.ash.reader.brief.ui.style.AiHoldOptions() }
                    Spacer(modifier = Modifier.height(20.dp))
                }
                if (only == null) item { // Lede: optional online providers, folded (owner, 6 Dec evening)
                    me.ash.reader.brief.ui.LedeFold(
                        icon = Icons.Outlined.Cloud, title = "Online AI",
                        summary = "Optional providers, used only when you choose them",
                        keys = listOf("Online AI"),
                    ) { OnlineAiCard(viewModel.online) }
                }
                // Lede: AI actions and Briefing prompts each have their own page.
                if (only == null) item {
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Your instructions")
                    me.ash.reader.brief.ui.SettingGroup {
                        // Lede: which language summaries, gists, answers and actions are written in
                        me.ash.reader.ui.page.settings.SettingItem(
                            title = "Summary language",
                            desc = summaryLanguage.ifBlank { "Same as the article" },
                            icon = Icons.Outlined.Translate,
                            onClick = { languageDialog = true },
                        ) {}
                        me.ash.reader.ui.page.settings.SettingItem(
                            title = "AI actions",
                            desc = "Your own buttons under a summary, such as Keywords or Explain simply",
                            icon = Icons.Outlined.AutoAwesome,
                            onClick = {
                                @Suppress("UNCHECKED_CAST")
                                (backStack as? MutableList<Any>)?.add(me.ash.reader.ui.page.nav3.key.Route.AiActions)
                            },
                        ) {}
                        // Lede: how the AI writes (its instructions) is in Hidden settings
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
                if (only == "prompts") item {
                    // The three instructions as connected cards, each with a preview of its text.
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        PromptCard(
                            icon = Icons.AutoMirrored.Outlined.Article,
                            title = stringResource(R.string.ai_settings_article_prompt),
                            text = articlePrompt,
                            edited = articlePrompt.trim() != GemmaSummarizer.DEFAULT_ARTICLE_PROMPT.trim(),
                            shape = me.ash.reader.brief.ui.groupShape(0, 3),
                            onClick = { editing = PromptKind.Article },
                        )
                        PromptCard(
                            icon = Icons.Outlined.Newspaper,
                            title = stringResource(R.string.ai_settings_gist_prompt),
                            text = gistPrompt,
                            edited = gistPrompt.trim() != GemmaSummarizer.DEFAULT_GIST_PROMPT.trim(),
                            shape = me.ash.reader.brief.ui.groupShape(1, 3),
                            onClick = { editing = PromptKind.Gist },
                        )
                        PromptCard(
                            icon = Icons.Outlined.Style,
                            title = stringResource(R.string.ai_settings_card_prompt),
                            text = cardPrompt,
                            edited = cardPrompt.trim() != GemmaSummarizer.DEFAULT_CARD_PROMPT.trim(),
                            shape = me.ash.reader.brief.ui.groupShape(2, 3),
                            onClick = { editing = PromptKind.Card },
                        )
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                }
                if (only == null) item {
                    // Privacy, as a soft card with a lock on an Expressive shape.
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        shape = RoundedCornerShape(Corner.Card),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier =
                                    Modifier.size(40.dp)
                                        .clip(me.ash.reader.brief.list.ledeBadgeShape(MaterialShapes.Cookie4Sided.toShape()))
                                        .background(
                                            MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.1f)
                                        ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(14.dp))
                            Text(
                                text = stringResource(R.string.ai_settings_privacy),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                    Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                }
            }
        },
    )

    me.ash.reader.ui.component.base.RadioDialog( // Lede
        visible = languageDialog,
        title = "Summary language",
        options = (
            listOf("" to "Same as the article") +
                LedeLanguages.SHORT.map { LedeLanguages.englishName(it) to LedeLanguages.label(it) }
            ).map { (value, label) ->
                me.ash.reader.ui.component.base.RadioDialogOption(text = label, selected = summaryLanguage == value) { viewModel.setSummaryLanguage(value) }
            } + listOfNotNull(
                // A language chosen from the long list stays visible here.
                summaryLanguage.takeIf { it.isNotBlank() && LedeLanguages.tagOf(it)?.let(LedeLanguages::isShort) != true }?.let {
                    me.ash.reader.ui.component.base.RadioDialogOption(text = it, selected = true) {}
                },
                me.ash.reader.ui.component.base.RadioDialogOption(text = "All languages…", desc = "More languages the AI can write in") { allLanguagesDialog = true },
            ),
    ) { languageDialog = false }
    me.ash.reader.ui.component.base.RadioDialog( // Lede: the long list
        visible = allLanguagesDialog,
        title = "All languages",
        options = LedeLanguages.ALL.map { tag ->
            val value = LedeLanguages.englishName(tag)
            me.ash.reader.ui.component.base.RadioDialogOption(text = LedeLanguages.label(tag), selected = summaryLanguage == value) { viewModel.setSummaryLanguage(value) }
        },
    ) { allLanguagesDialog = false }

    when (editing) {
        PromptKind.Article ->
            PromptDialog(
                title = stringResource(R.string.ai_settings_article_prompt),
                initial = articlePrompt,
                default = GemmaSummarizer.DEFAULT_ARTICLE_PROMPT,
                onSave = viewModel::setArticlePrompt,
                onDismiss = { editing = null },
            )
        PromptKind.Gist ->
            PromptDialog(
                title = stringResource(R.string.ai_settings_gist_prompt),
                initial = gistPrompt,
                default = GemmaSummarizer.DEFAULT_GIST_PROMPT,
                onSave = viewModel::setGistPrompt,
                onDismiss = { editing = null },
            )
        PromptKind.Card ->
            PromptDialog(
                title = stringResource(R.string.ai_settings_card_prompt),
                initial = cardPrompt,
                default = GemmaSummarizer.DEFAULT_CARD_PROMPT,
                onSave = viewModel::setCardPrompt,
                onDismiss = { editing = null },
            )
        null -> Unit
    }
}

@Composable
private fun PromptDialog(
    title: String,
    initial: String,
    default: String,
    onSave: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember { mutableStateOf(initial) }
    InWindowAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp, max = 360.dp),
                textStyle = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(if (text.trim() == default) null else text.trim())
                    onDismiss()
                }
            ) {
                Text(stringResource(R.string.ai_settings_save))
            }
        },
        dismissButton = {
            TextButton(onClick = { text = default }) {
                Text(stringResource(R.string.ai_settings_reset))
            }
        },
    )
}

/**
 * The model at a glance, Material 3 Expressive: its name, where it stands (ready with its size,
 * importing with a wavy ring, missing, or failed) on an Expressive shape, and the next step as
 * buttons inside the card.
 */
@Composable
private fun ModelHero(
    model: ModelState,
    onDownload: () -> Unit,
    onImport: () -> Unit,
    onRemove: () -> Unit,
    onCancelDownload: () -> Unit,
) {
    // Lede: one compact row: the Lede AI mark (its ring fills while the model downloads, then it
    // pops into place), the name, what state it is in, and one action. Everything else is in ⋮.
    val context = LocalContext.current
    val failed = model is ModelState.ImportFailed
    val scheme = MaterialTheme.colorScheme
    var menu by remember { mutableStateOf(false) }
    Surface(
        color = if (failed) scheme.errorContainer else me.ash.reader.brief.ui.lookCardFill().first, // Lede: follows the design
        border = if (failed) null else me.ash.reader.brief.ui.lookCardFill().second,
        contentColor = if (failed) scheme.onErrorContainer else scheme.onSurface,
        shape = RoundedCornerShape(Corner.Banner),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
    ) {
        Column(modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (failed) Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(scheme.error.copy(alpha = 0.12f)),
                ) {
                    Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = scheme.error, modifier = Modifier.size(26.dp))
                } else me.ash.reader.brief.ai.AiBrainBadge(
                    progress = (model as? ModelState.Importing)?.progress,
                    ready = model is ModelState.Ready,
                )
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.ai_model_name),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    )
                    Text(
                        text =
                            when (model) {
                                is ModelState.Ready ->
                                    stringResource(R.string.ai_model_ready, Formatter.formatShortFileSize(context, model.sizeBytes))
                                is ModelState.Importing ->
                                    when {
                                        !model.downloading -> stringResource(R.string.ai_model_tile_importing_label)
                                        model.waiting -> stringResource(R.string.ai_download_waiting)
                                        model.progress != null ->
                                            stringResource(
                                                R.string.ai_download_progress,
                                                (model.progress * 100).toInt(),
                                                Formatter.formatShortFileSize(context, ModelDownload.MODEL_BYTES),
                                            )
                                        else -> stringResource(R.string.ai_download_starting)
                                    }
                                is ModelState.ImportFailed -> model.message
                                ModelState.Missing -> stringResource(R.string.ai_model_tile_missing_label)
                            },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (failed) scheme.onErrorContainer else scheme.onSurfaceVariant,
                        maxLines = 2,
                    )
                }
                when (model) {
                    ModelState.Missing, is ModelState.ImportFailed ->
                        FilledTonalButton(onClick = onDownload, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp)) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.ai_model_download), maxLines = 1)
                        }
                    is ModelState.Importing ->
                        if (model.downloading) {
                            androidx.compose.material3.IconButton(onClick = onCancelDownload) {
                                Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.ai_download_cancel))
                            }
                        }
                    is ModelState.Ready -> {}
                }
                if (model !is ModelState.Importing) Box {
                    androidx.compose.material3.IconButton(onClick = { menu = true }) {
                        Icon(Icons.Outlined.MoreVert, contentDescription = null)
                    }
                    me.ash.reader.brief.ui.BriefDropdownMenu(expanded = menu, onDismissRequest = { menu = false }) { // Lede: the jelly menu
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text(stringResource(if (model is ModelState.Ready) R.string.ai_model_replace else R.string.ai_model_import)) },
                            leadingIcon = { Icon(Icons.Outlined.FileOpen, contentDescription = null) },
                            onClick = { menu = false; onImport() },
                        )
                        if (model is ModelState.Ready) {
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text(stringResource(R.string.ai_settings_remove), color = scheme.error) },
                                leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = scheme.error) },
                                onClick = { menu = false; onRemove() },
                            )
                        }
                        androidx.compose.material3.HorizontalDivider()
                        // Credit for the model (Apache 2.0); opens its page.
                        androidx.compose.material3.DropdownMenuItem(
                            text = {
                                Column {
                                    Text("Runs Gemma 4 E2B by Google", style = MaterialTheme.typography.bodyMedium)
                                    Text("Apache 2.0 licence", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                                }
                            },
                            leadingIcon = { Icon(Icons.Outlined.Info, contentDescription = null) },
                            onClick = {
                                menu = false
                                context.startActivity(Intent(Intent.ACTION_VIEW, GemmaSummarizer.MODEL_PAGE.toUri()))
                            },
                        )
                    }
                }
            }
            if (model == ModelState.Missing) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.ai_settings_download_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 8.dp),
                )
            }
        }
    }
}

/** One of the AI's instructions: its name, whether it's yours or the default, and a preview. */
@Composable
private fun PromptCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    text: String,
    edited: Boolean,
    shape: RoundedCornerShape,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = shape,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
            Box(
                modifier =
                    Modifier.size(40.dp)
                        .clip(me.ash.reader.brief.list.ledeBadgeShape(MaterialShapes.Cookie4Sided.toShape()))
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        color =
                            if (edited) MaterialTheme.colorScheme.tertiaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor =
                            if (edited) MaterialTheme.colorScheme.onTertiaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        shape = CircleShape,
                    ) {
                        Text(
                            text = stringResource(if (edited) R.string.ai_prompt_edited else R.string.ai_prompt_default),
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = text.trim(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Before downloading 2.6 GB: what this phone can expect (memory), whether there's room, and a
 * warning on mobile data. With too little room it can't start; the model page is still offered.
 */
@Composable
private fun DownloadDialog(onDownload: () -> Unit, onOpenPage: () -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val check = remember { PhoneCheck.of(context) }
    // Each row: its text and how it reads (fine, a heads-up, or something that stops it working).
    val rows = buildList {
        add(
            when (check.fit) {
                PhoneCheck.Fit.Good -> stringResource(R.string.ai_check_memory_good, check.nominalGb) to CheckTone.Ok
                PhoneCheck.Fit.Okay -> stringResource(R.string.ai_check_memory_okay, check.nominalGb) to CheckTone.Warn
                PhoneCheck.Fit.Poor -> stringResource(R.string.ai_check_memory_poor, check.nominalGb) to CheckTone.Bad
            }
        )
        add(
            if (check.enoughSpace)
                stringResource(R.string.ai_check_space_ok, Formatter.formatShortFileSize(context, check.freeBytes)) to CheckTone.Ok
            else
                stringResource(R.string.ai_check_space_low, Formatter.formatShortFileSize(context, check.needBytes - check.freeBytes)) to CheckTone.Bad
        )
        if (check.metered) add(stringResource(R.string.ai_check_metered) to CheckTone.Warn)
    }
    InWindowAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.ai_download_title_ask)) },
        text = {
            Column {
                Text(
                    stringResource(R.string.ai_download_desc, Formatter.formatShortFileSize(context, ModelDownload.MODEL_BYTES)),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(14.dp))
                rows.forEachIndexed { i, (text, tone) ->
                    val scheme = MaterialTheme.colorScheme
                    // The dialog is surfaceContainerHigh, so fine rows sit one tone up to show.
                    val (back, fore) =
                        when (tone) {
                            CheckTone.Ok -> scheme.surfaceContainerHighest to scheme.onSurface
                            CheckTone.Warn -> scheme.tertiaryContainer to scheme.onTertiaryContainer
                            CheckTone.Bad -> scheme.errorContainer to scheme.onErrorContainer
                        }
                    Text(
                        text = (if (tone == CheckTone.Ok) "✓  " else "!  ") + text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = fore,
                        modifier =
                            Modifier.fillMaxWidth()
                                .padding(vertical = me.ash.reader.brief.ui.Group.Gap / 2)
                                .clip(me.ash.reader.brief.ui.nestedGroupShape(i, rows.size))
                                .background(back)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                }
            }
        },
        confirmButton = {
            if (check.enoughSpace) {
                TextButton(onClick = onDownload) { Text(stringResource(R.string.ai_download_start)) }
            } else {
                TextButton(onClick = onOpenPage) { Text(stringResource(R.string.ai_download_page)) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

private enum class CheckTone { Ok, Warn, Bad }
