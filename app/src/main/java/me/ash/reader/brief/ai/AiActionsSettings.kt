package me.ash.reader.brief.ai

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DragIndicator
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlin.math.roundToInt
import me.ash.reader.brief.ui.groupShape
import me.ash.reader.ui.component.base.Subtitle
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.graphics.Shape
import me.ash.reader.brief.ui.BriefDropdownMenu
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.Group
import me.ash.reader.brief.ui.InWindowAlertDialog
import me.ash.reader.brief.ui.LedeHaptics
import me.ash.reader.ui.component.base.DisplayText
import me.ash.reader.ui.component.base.FeedbackIconButton
import me.ash.reader.ui.component.base.RYScaffold

/**
 * Lede: Settings → AI features → AI actions. Your own named actions, in your order: hold the handle
 * and drag to reorder, tap to edit, ⋮ to delete, + Add for a new one. They show under a summary.
 */
@Composable
fun AiActionsSection() {
    val context = LocalContext.current
    AiActions.init(context)
    val actions by AiActions.list.collectAsState()
    var editing by remember { mutableStateOf<AiAction?>(null) }
    var adding by remember { mutableStateOf(false) }
    var dragging by remember { mutableIntStateOf(-1) }
    var dragY by remember { mutableFloatStateOf(0f) }
    val heights = remember { mutableStateMapOf<Int, Int>() }

    Row(Modifier.padding(start = 24.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Subtitle(text = "AI actions", modifier = Modifier.weight(1f))
        FilledTonalButton(shape = me.ash.reader.brief.ui.ledeButtonShape(), onClick = { adding = true }) {
            Icon(Icons.Outlined.Add, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_add))
        }
    }
    Text(
        "Buttons under an article's summary. Hold ⋮⋮ and drag to change the order.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
    )
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        actions.forEachIndexed { index, action ->
            val lifted = dragging == index
            val elevation by animateDpAsState(if (lifted) 8.dp else 0.dp, label = "lift")
            Box(
                Modifier
                    .zIndex(if (lifted) 1f else 0f)
                    .offset { IntOffset(0, if (lifted) dragY.roundToInt() else 0) }
                    .onSizeChanged { heights[index] = it.height }
                    .shadow(elevation, groupShape(index, actions.size)),
            ) {
                ActionRow(
                    action = action,
                    shape = groupShape(index, actions.size),
                    onEdit = { editing = action },
                    onDelete = { AiActions.delete(context, action) },
                    handle = Modifier.pointerInput(actions.size) {
                        detectDragGestures(
                            onDragStart = { dragging = index; dragY = 0f; LedeHaptics.threshold() }, // Lede (9 Dec): a buzz as the row lifts
                            onDragEnd = { dragging = -1; dragY = 0f },
                            onDragCancel = { dragging = -1; dragY = 0f },
                        ) { change, amount ->
                            change.consume()
                            dragY += amount.y
                            val i = dragging
                            val h = (heights[i] ?: 200).toFloat()
                            if (dragY > h * 0.6f && i < actions.lastIndex) {
                                AiActions.move(context, i, i + 1); dragging = i + 1; dragY -= h
                            } else if (dragY < -h * 0.6f && i > 0) {
                                AiActions.move(context, i, i - 1); dragging = i - 1; dragY += h
                            }
                        }
                    },
                )
            }
        }
        if (actions.isEmpty()) {
            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_no_actions_tap_add_to_make), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(8.dp))
        }
    }
    if (actions != AiActions.defaults) {
        TextButton(onClick = { AiActions.reset(context) }, modifier = Modifier.padding(horizontal = 16.dp)) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_restore_the_default_actions)) }
    }
    Spacer(Modifier.height(20.dp))

    if (adding) ActionDialog(null, onDismiss = { adding = false }) { n, p -> AiActions.add(context, n, p); adding = false }
    editing?.let { a -> ActionDialog(a, onDismiss = { editing = null }) { n, p -> AiActions.update(context, a, n, p); editing = null } }
}

@Composable
private fun ActionRow(action: AiAction, shape: Shape, onEdit: () -> Unit, onDelete: () -> Unit, handle: Modifier) {
    var menu by remember { mutableStateOf(false) }
    Surface(onClick = onEdit, shape = shape, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 4.dp, end = 4.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(handle.size(40.dp), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.DragIndicator, "Drag to reorder", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Box(Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.AutoAwesome, null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(action.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    if (action.builtIn) {
                        Spacer(Modifier.width(8.dp))
                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHighest) {
                            Text(if (AiActions.edited(action)) "Edited" else "Default", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                        }
                    }
                }
                Text(action.prompt, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreVert, "More") }
                BriefDropdownMenu(expanded = menu, onDismissRequest = { menu = false }) { // Lede: the jelly menu
                    DropdownMenuItem(text = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_edit)) }, onClick = { menu = false; onEdit() })
                    DropdownMenuItem(text = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_delete)) }, onClick = { menu = false; onDelete() })
                }
            }
        }
    }
}

@Composable
private fun ActionDialog(action: AiAction?, onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    var name by remember { mutableStateOf(action?.name ?: "") }
    var prompt by remember { mutableStateOf(action?.prompt ?: "") }
    InWindowAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (action == null) "New AI action" else "Edit AI action") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_name)) }, singleLine = true, shape = RoundedCornerShape(Corner.Small), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    prompt, { prompt = it },
                    label = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_instruction)) },
                    supportingText = { Text("What the AI should do with the article, e.g. \"List three questions this article leaves open.\" You can write {title}, {content} and {language}; they are filled in for you.") },
                    minLines = 4, shape = RoundedCornerShape(Corner.Small), modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = { TextButton(enabled = name.isNotBlank() && prompt.isNotBlank(), onClick = { onSave(name, prompt) }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_cancel)) } },
    )
}

/** Lede: Settings → AI features → AI actions, as a page of its own. */
@Composable
fun AiActionsPage(onBack: () -> Unit) {
    @Suppress("DEPRECATION")
    RYScaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        navigationIcon = {
            FeedbackIconButton(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = androidx.compose.ui.res.stringResource(me.ash.reader.R.string.back),
                tint = MaterialTheme.colorScheme.onSurface,
                onClick = onBack,
            )
        },
        content = {
            LazyColumn {
                item { DisplayText(text = "AI actions", desc = "") }
                item { AiActionsSection() }
                item { AiExtrasSection() } // Lede: templates, Auto AI action, picks after refresh
                item { AskSourcesSection() } // Lede (owner, 23 Dec): what Ask about it reads from
                item { SummaryStylesSection() } // Lede: the summary styles' words (from Artifact)
                item { Spacer(Modifier.height(32.dp)) }
            }
        },
    )
}

/** Lede: the words each summary style sends to the AI, editable (Reset brings back Lede's). */
@Composable
private fun SummaryStylesSection() {
    val context = LocalContext.current
    var editing by remember { mutableStateOf<SummaryStyle?>(null) }
    var version by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    Subtitle(modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp), text = "Summary styles")
    Text(
        "The chips above an article's summary. Tap one to change what it asks the AI.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 24.dp),
    )
    Spacer(Modifier.height(8.dp))
    val styles = SummaryStyle.entries.filter { it != SummaryStyle.Normal }
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(Group.Gap)) {
        styles.forEachIndexed { i, st ->
            @Suppress("UNUSED_VARIABLE") val v = version
            Surface(
                onClick = { editing = st },
                shape = me.ash.reader.brief.ui.groupShape(i, styles.size),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text(st.label + if (SummaryStyle.edited(context, st)) "  ·  edited" else "", style = MaterialTheme.typography.titleSmall)
                    Text(SummaryStyle.promptOf(context, st), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
    editing?.let { st ->
        var prompt by remember(st) { mutableStateOf(SummaryStyle.promptOf(context, st)) }
        InWindowAlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(st.label) },
            text = {
                OutlinedTextField(prompt, { prompt = it }, label = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_instruction)) }, minLines = 4, shape = RoundedCornerShape(Corner.Small), modifier = Modifier.fillMaxWidth())
            },
            confirmButton = { TextButton(enabled = prompt.isNotBlank(), onClick = { SummaryStyle.setPrompt(context, st, prompt); version++; editing = null }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_save)) } },
            dismissButton = { TextButton(onClick = { SummaryStyle.setPrompt(context, st, null); version++; editing = null }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_reset)) } },
        )
    }
}
