package me.ash.reader.brief.ai

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import me.ash.reader.brief.ui.Corner

/**
 * Lede: "Online AI (optional)" in Settings → AI features. Off by default. The on-device model is
 * still the default; this only sends requests to a company when the switch is on and a key is saved.
 */
@Composable
fun OnlineAiCard(online: OnlineAi) {
    val config by online.config.collectAsState()
    val uriHandler = LocalUriHandler.current
    var picking by remember { mutableStateOf(false) }
    // Drafts are kept per provider, so switching providers shows that provider's own settings.
    var keyDraft by remember(config.provider) { mutableStateOf("") }
    var baseDraft by remember(config.provider, config.baseUrl) { mutableStateOf(config.baseUrl) }
    var modelDraft by remember(config.provider, config.model) { mutableStateOf(config.model) }

    Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = "Online AI (optional)",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
        )
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = me.ash.reader.brief.ui.groupShape(0, if (config.enabled) 3 else 1),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Use an online provider", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Off by default. Free to use here; the provider may charge you for your own key.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = config.enabled, onCheckedChange = online::setEnabled)
            }
        }
        if (config.enabled) {
            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                shape = me.ash.reader.brief.ui.groupShape(1, 3),
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.WarningAmber, contentDescription = null)
                    Spacer(Modifier.padding(start = 12.dp))
                    Text(
                        "While this is on, the text of the article you ask about is sent to the company you pick below.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = me.ash.reader.brief.ui.groupShape(2, 3),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("AI Provider", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Column {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().clickable { picking = true },
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(config.provider.label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                                Icon(Icons.Outlined.ArrowDropDown, contentDescription = null)
                            }
                        }
                        DropdownMenu(expanded = picking, onDismissRequest = { picking = false }) {
                            OnlineProvider.entries.forEach { p ->
                                DropdownMenuItem(text = { Text(p.label) }, onClick = { online.setProvider(p); picking = false })
                            }
                        }
                    }
                    Text(
                        "Tap to see all 11. \"OpenAI Compatible\" works with any service that uses the OpenAI format: type its Base URL and your key.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = keyDraft,
                        onValueChange = { keyDraft = it },
                        label = { Text("API Key") },
                        placeholder = { Text(if (config.hasKey) "Saved on this phone (type to replace)" else "Paste your key") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = baseDraft,
                        onValueChange = { baseDraft = it },
                        label = { Text("Base URL") },
                        supportingText = { Text("The web address the app sends your request to. Leave as it is unless you know you need another.") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = modelDraft,
                        onValueChange = { modelDraft = it },
                        label = { Text("Model") },
                        supportingText = {
                            Text(
                                if (config.provider.defaultModel.isEmpty()) "Type the model (or endpoint) name this service gives you."
                                else "A default is filled in; type another model name to change it."
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = {
                                if (keyDraft.isNotBlank()) { online.setKey(keyDraft); keyDraft = "" }
                                online.setBaseUrl(baseDraft)
                                online.setModel(modelDraft)
                            }
                        ) { Text("Save") }
                        if (config.provider.keyPage.isNotEmpty()) {
                            TextButton(onClick = { uriHandler.openUri(config.provider.keyPage) }) { Text("Get a key") }
                        }
                    }
                    Text(
                        if (config.hasKey) "A key is saved, encrypted on this phone. It is only sent to the company you picked."
                        else "No key saved yet. Your key stays on this phone, encrypted, and is only sent to the company you picked.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
    Spacer(modifier = Modifier.height(20.dp))
}
