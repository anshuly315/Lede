package me.ash.reader.brief.ai

import kotlinx.coroutines.launch
import androidx.compose.runtime.LaunchedEffect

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
import androidx.compose.foundation.Image
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import me.ash.reader.brief.ui.BriefCircularProgress
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.pickOne
import me.ash.reader.ui.component.base.RYSwitch
import me.ash.reader.ui.component.base.RadioDialog
import me.ash.reader.ui.component.base.RadioDialogOption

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
    // Lede (audit, 25 Dec): an AI server at home (Ollama) hung until it timed out, as Android 17 had not been asked.
    val context = androidx.compose.ui.platform.LocalContext.current
    val home = me.ash.reader.brief.accounts.rememberHomeNetwork()
    var allowed by remember { mutableStateOf(0) }
    var testing by remember { mutableStateOf(false) }
    var testResult by remember(config.provider) { mutableStateOf<String?>(null) }
    var testOk by remember { mutableStateOf(false) }
    var models by remember(config.provider) { mutableStateOf<List<String>?>(null) }
    var modelsError by remember(config.provider) { mutableStateOf<String?>(null) }
    var loadingModels by remember { mutableStateOf(false) }
    var choosingModel by remember { mutableStateOf(false) }

    Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            "Online AI (optional)",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(start = 8.dp, top = 8.dp),
        )
        Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = RoundedCornerShape(Corner.Card)) {
            Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_use_an_online_provider), style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Off by default. Free to use here; the provider may charge you for your own key.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(12.dp))
                RYSwitch(activated = config.enabled, label = androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_use_an_online_provider), onClick = { online.setEnabled(!config.enabled) })
            }
        }
        if (config.enabled) {
            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                shape = RoundedCornerShape(Corner.Card),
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
                shape = RoundedCornerShape(Corner.Card),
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
                label = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_api_key)) },
                placeholder = { Text(if (config.hasKey) "Saved on this phone (paste to replace)" else "Paste your key") },
                supportingText = { if (config.hasKey) Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_key_saved)) },
                singleLine = true,
                shape = RoundedCornerShape(Corner.Card),
                visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = {
                    IconButton(onClick = { showKey = !showKey }) {
                        Icon(if (showKey) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, contentDescription = "Show or hide the key")
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            // Lede: a pasted key that belongs to another company (Gemini keys start "AIza", Claude's "sk-ant-").
            OnlineAi.providerForKey(keyDraft)?.takeIf { it != config.provider && config.provider != OnlineProvider.Compatible }?.let { other ->
                Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = RoundedCornerShape(Corner.Small)) {
                    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("This looks like a ${other.label} key.", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        TextButton(onClick = {
                            val key = keyDraft.trim()
                            online.setProvider(other)
                            online.setKey(key)
                        }) { Text("Switch to ${other.label}") }
                    }
                }
            }

            // Lede: the address. The three companies have a fixed one (hidden unless changed);
            // "OpenAI Compatible" needs one, so its field is always shown.
            val needsAddress = config.provider == OnlineProvider.Compatible
            val customAddress = config.baseUrl.trim().trimEnd('/') != config.provider.baseUrl.trimEnd('/')
            var showAddress by remember(config.provider) { mutableStateOf(needsAddress || customAddress) }
            if (showAddress) {
                OutlinedTextField(
                    value = baseDraft,
                    onValueChange = { baseDraft = it; online.setBaseUrl(it.trim()) },
                    label = { Text(if (needsAddress) "Base URL (needed)" else "Base URL") },
                    placeholder = { if (needsAddress) Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_http_192_168_1_5_11434)) },
                    supportingText = {
                        Text(
                            if (needsAddress) "The address of the service, ending before /chat/completions. For example Ollama: http://<computer>:11434/v1, LM Studio: http://<computer>:1234/v1."
                            else "Only for a proxy or your own server. The arrow puts back $label's address."
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(Corner.Card),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    trailingIcon = {
                        if (!needsAddress) {
                            IconButton(onClick = { baseDraft = config.provider.baseUrl; online.setBaseUrl(config.provider.baseUrl); showAddress = false }) {
                                Icon(Icons.Outlined.Refresh, contentDescription = "Back to the usual address")
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                Text(
                    "Address: $label's own (no Base URL needed). Change it only for a proxy or your own server.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp).clickable { showAddress = true },
                )
            }

            // Lede: like Feeder and Smart RSS, the models are found by themselves a moment after the
            // key or address changes, and a model the company no longer lists is replaced.
            LaunchedEffect(config.provider, config.hasKey, config.baseUrl, keyDraft, allowed) {
                models = null
                modelsError = null
                if (!config.hasKey && config.provider != OnlineProvider.Compatible) return@LaunchedEffect
                if (config.provider == OnlineProvider.Compatible && !config.baseUrl.startsWith("http")) return@LaunchedEffect
                if (me.ash.reader.brief.app.LocalNetwork.mustAsk(context, config.baseUrl)) {
                    modelsError = context.getString(me.ash.reader.R.string.lede_t_home_network_test)
                    return@LaunchedEffect
                }
                kotlinx.coroutines.delay(750)
                loadingModels = true
                runCatching { online.listModels() }
                    .onSuccess { list ->
                        models = list
                        if (list.isEmpty()) modelsError = "No models came back. Type the model name yourself."
                        else if (config.model.trim().removePrefix("models/") !in list) {
                            online.pickModel(list)?.let { online.setModel(it); modelDraft = it }
                        }
                    }
                    .onFailure { modelsError = "Couldn't find the models: ${it.message}" }
                loadingModels = false
            }
            OutlinedTextField(
                value = modelDraft,
                onValueChange = { modelDraft = it; online.setModel(it.trim()) },
                label = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_model)) },
                supportingText = {
                    Text(
                        when {
                            loadingModels -> "Finding $label's models…"
                            modelsError != null -> modelsError!!
                            models?.isNotEmpty() == true -> online.modelNote(modelDraft.trim()).takeIf { it.isNotEmpty() }
                                ?.let { "$it. ${models!!.size} models found; tap the arrow to choose." }
                                ?: "${models!!.size} models found. Tap the arrow to choose another."
                            config.provider.defaultModel.isEmpty() -> "Type the model name this service gives you."
                            else -> "Paste your key and the models are found by themselves."
                        },
                        color = if (modelsError != null) MaterialTheme.colorScheme.error else Color.Unspecified,
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(Corner.Card),
                trailingIcon = {
                    if (loadingModels) {
                        BriefCircularProgress(Modifier.size(22.dp), strokeWidth = 2.dp)
                    } else {
                        IconButton(enabled = models?.isNotEmpty() == true, onClick = { choosingModel = true }) {
                            Icon(Icons.Outlined.ArrowDropDown, contentDescription = "Choose from $label's models")
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            if (config.provider.keyPage.isNotEmpty()) {
                OutlinedButton(
                    shape = me.ash.reader.brief.ui.ledeButtonShape(),
                    onClick = { uriHandler.openUri(config.provider.keyPage) },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Get $label API Key")
                }
            }
            // Smart RSS-style "Test": one tiny request, so a wrong key or model shows here, not later.
            Button(
                shape = me.ash.reader.brief.ui.ledeButtonShape(),
                onClick = {
                    testResult = null
                    home.before(config.baseUrl, refused = { testOk = false; testResult = context.getString(me.ash.reader.R.string.lede_t_home_network_blocked) }) {
                        allowed++
                        testing = true
                        scope.launch {
                            val problem = online.test()
                            testing = false
                            testResult = problem ?: "Works. ${config.provider.label} answered with ${online.config.value.model}."
                            testOk = problem == null
                        }
                    }
                },
                enabled = !testing && (config.hasKey || config.provider == OnlineProvider.Compatible),
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text(if (testing) "Testing…" else "Test") }
            testResult?.let {
                Surface(
                    color = if (testOk) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(Corner.Small),
                ) { Text(it, modifier = Modifier.fillMaxWidth().padding(14.dp), style = MaterialTheme.typography.bodyMedium) }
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

    models?.takeIf { it.isNotEmpty() && choosingModel }?.let { list ->
        RadioDialog(
            visible = true,
            title = "Model",
            options = list.map { m ->
                RadioDialogOption(text = m, selected = m == config.model, desc = online.modelNote(m).takeIf { it.isNotEmpty() }) {
                    online.setModel(m); modelDraft = m
                }
            },
        ) { choosingModel = false }
    }

    if (picking) {
        Dialog(onDismissRequest = { picking = false }) {
            Surface(shape = RoundedCornerShape(Corner.Tile), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Column(Modifier.padding(vertical = 12.dp)) {
                    Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_ai_provider), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp))
                    OnlineProvider.entries.forEach { p ->
                        val selected = p == config.provider
                        Row(
                            Modifier.fillMaxWidth()
                                .background(if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                                .pickOne(selected) { online.setProvider(p); picking = false }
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
        Image(painterResource(logo), contentDescription = null, modifier = Modifier.size(24.dp))
    }
}
