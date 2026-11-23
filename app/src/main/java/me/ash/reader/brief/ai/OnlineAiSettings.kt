package me.ash.reader.brief.ai

import kotlinx.coroutines.launch

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import me.ash.reader.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog

/**
 * Lede: "Online AI (optional)" in Settings → AI features. Off by default. The on-device model is
 * still the default; this only sends requests to a company when the switch is on and a key is saved.
 * Laid out like the mockup: the switch, the warning, a provider picker, then that provider's settings.
 */
@Composable
fun OnlineAiCard(online: OnlineAi) {
    val config by online.config.collectAsState()
    val uriHandler = LocalUriHandler.current
    var picking by remember { mutableStateOf(false) }
    var showKey by remember { mutableStateOf(false) }
    // Drafts are kept per provider, so switching providers shows that provider's own settings.
    var keyDraft by remember(config.provider) { mutableStateOf("") }
    var baseDraft by remember(config.provider, config.baseUrl) { mutableStateOf(config.baseUrl) }
    var modelDraft by remember(config.provider, config.model) { mutableStateOf(config.model) }
    val label = config.provider.label
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var testing by remember { mutableStateOf(false) }
    var testResult by remember(config.provider) { mutableStateOf<String?>(null) }
    var testOk by remember { mutableStateOf(false) }
    var models by remember(config.provider) { mutableStateOf<List<String>?>(null) }
    var modelsError by remember(config.provider) { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            "Online AI (optional)",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(start = 8.dp, top = 8.dp),
        )
        Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = RoundedCornerShape(24.dp)) {
            Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Use an online provider", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Off by default. Free to use here; the provider may charge you for your own key.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(checked = config.enabled, onCheckedChange = online::setEnabled)
            }
        }
        if (config.enabled) {
            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                shape = RoundedCornerShape(20.dp),
            ) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.WarningAmber, contentDescription = null)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        "While this is on, the text of the article you ask about is sent to the company you pick below.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }

            SectionTitle("AI Provider")
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth().clickable { picking = true },
            ) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    ProviderTile(config.provider)
                    Spacer(Modifier.width(14.dp))
                    Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    Icon(Icons.Outlined.ArrowDropDown, contentDescription = null)
                }
            }
            Text(
                "Tap to see all ${OnlineProvider.entries.size}: ${OnlineProvider.entries.joinToString(", ") { it.label }}. " +
                    "\"OpenAI Compatible\" is your own address, for any service that uses the OpenAI format.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp),
            )

            SectionTitle("$label configuration")
            OutlinedTextField(
                value = keyDraft,
                // Saved as soon as it is pasted or typed (the save button was easy to miss).
                onValueChange = { keyDraft = it; if (it.isNotBlank()) online.setKey(it.trim()) },
                label = { Text("API Key") },
                placeholder = { Text(if (config.hasKey) "Saved on this phone (paste to replace)" else "Paste your key") },
                supportingText = { if (config.hasKey) Text("Key saved ✓") },
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
                visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = {
                    Row {
                        IconButton(onClick = { showKey = !showKey }) {
                            Icon(if (showKey) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, contentDescription = "Show or hide the key")
                        }

                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = baseDraft,
                onValueChange = { baseDraft = it; online.setBaseUrl(it.trim()) },
                label = { Text("Base URL (optional)") },
                supportingText = { Text("Leave as it is unless you know you need another address.") },
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                trailingIcon = {
                    IconButton(onClick = { baseDraft = config.provider.baseUrl; online.setBaseUrl(config.provider.baseUrl) }) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Back to the usual address")
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = modelDraft,
                onValueChange = { modelDraft = it; online.setModel(it.trim()) },
                label = { Text("Model (optional)") },
                supportingText = {
                    Text(
                        if (config.provider.defaultModel.isEmpty()) "Type the model (or endpoint) name this service gives you."
                        else "A default is filled in; type another model name to change it."
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
                trailingIcon = {
                    Row {
                        IconButton(onClick = {
                            modelsError = null
                            scope.launch {
                                runCatching { online.listModels() }
                                    .onSuccess { models = it; if (it.isEmpty()) modelsError = "No models came back for this key." }
                                    .onFailure { modelsError = it.message }
                            }
                        }) { Icon(Icons.Outlined.ArrowDropDown, contentDescription = "Choose from the company's models") }
                        IconButton(onClick = { modelDraft = config.provider.defaultModel; online.setModel(config.provider.defaultModel) }) {
                            Icon(Icons.Outlined.Refresh, contentDescription = "Back to the usual model")
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("What is the Base URL?", style = MaterialTheme.typography.titleSmall)
                    }
                    Text(
                        "It is the web address the app sends your request to. Each company has its own, and the app fills it in for you. " +
                            "You only change it to use something else that speaks the same way: your own server, a program running on your PC or home network, " +
                            "a company proxy, or another service that copies the OpenAI format. For normal use, leave it alone.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            if (config.provider.keyPage.isNotEmpty()) {
                OutlinedButton(
                    onClick = { uriHandler.openUri(config.provider.keyPage) },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Get $label API Key")
                }
            }
            // Smart RSS-style "Test": one tiny request, so a wrong key or model shows here, not later.
            androidx.compose.material3.Button(
                onClick = {
                    testing = true
                    testResult = null
                    scope.launch {
                        val problem = online.test()
                        testing = false
                        testResult = problem ?: "Works. ${config.provider.label} answered with ${online.config.value.model}."
                        testOk = problem == null
                    }
                },
                enabled = !testing && (config.hasKey || config.provider == OnlineProvider.Compatible),
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text(if (testing) "Testing…" else "Test") }
            testResult?.let {
                Surface(
                    color = if (testOk) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(16.dp),
                ) { Text(it, modifier = Modifier.fillMaxWidth().padding(14.dp), style = MaterialTheme.typography.bodyMedium) }
            }
            modelsError?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 8.dp))
            }
            Text(
                if (config.hasKey) "A key is saved, encrypted on this phone. It is only sent to the company you picked."
                else "No key saved yet. Your key stays on this phone, encrypted, and is only sent to the company you picked.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        }
    }
    Spacer(modifier = Modifier.height(20.dp))

    models?.takeIf { it.isNotEmpty() }?.let { list ->
        me.ash.reader.ui.component.base.RadioDialog(
            visible = true,
            title = "Model",
            options = list.map { m ->
                me.ash.reader.ui.component.base.RadioDialogOption(text = m, selected = m == config.model) {
                    online.setModel(m); modelDraft = m
                }
            },
        ) { models = null }
    }

    if (picking) {
        Dialog(onDismissRequest = { picking = false }) {
            Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Column(Modifier.padding(vertical = 12.dp)) {
                    Text("AI Provider", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp))
                    OnlineProvider.entries.forEach { p ->
                        val selected = p == config.provider
                        Row(
                            Modifier.fillMaxWidth()
                                .background(if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                                .clickable { online.setProvider(p); picking = false }
                                .padding(horizontal = 24.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ProviderTile(p)
                            Spacer(Modifier.width(16.dp))
                            Text(p.label, style = MaterialTheme.typography.bodyLarge, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) =
    Text(text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 8.dp, top = 8.dp))

/** The provider's logo (from the open-source Lobe Icons set, MIT) on a white round tile. */
@Composable
private fun ProviderTile(provider: OnlineProvider) {
    val logo = when (provider) {
        OnlineProvider.Gemini -> R.drawable.ic_ai_gemini
        OnlineProvider.ChatGpt, OnlineProvider.Compatible -> R.drawable.ic_ai_chatgpt
        OnlineProvider.Claude -> R.drawable.ic_ai_claude
    }
    Box(Modifier.size(36.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
        androidx.compose.foundation.Image(painterResource(logo), contentDescription = null, modifier = Modifier.size(24.dp))
    }
}
