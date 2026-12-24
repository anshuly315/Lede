package me.ash.reader.brief.ai

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import me.ash.reader.brief.backup.ledePrefs

/**
 * Lede: the optional online AI. Off by default. While it is on, every request that would go to the
 * on-device model (summaries, translation, the briefing, Ask AI) goes to the chosen company instead,
 * and the article text in it leaves the phone. The key is kept encrypted with the Android Keystore
 * and is only ever sent to the chosen company's address.
 */
enum class OnlineProvider(
    val label: String,
    val baseUrl: String,
    val defaultModel: String,
    val format: Format,
    val keyPage: String,
) {
    Gemini("Gemini (Google)", "https://generativelanguage.googleapis.com", "gemini-2.5-flash", Format.Gemini, "https://aistudio.google.com/apikey"),
    ChatGpt("ChatGPT (OpenAI)", "https://api.openai.com/v1", "gpt-4o-mini", Format.OpenAi, "https://platform.openai.com/api-keys"),
    Claude("Claude (Anthropic)", "https://api.anthropic.com", "claude-haiku-5-5", Format.Anthropic, "https://console.anthropic.com/settings/keys"),
    Compatible("OpenAI Compatible", "", "", Format.OpenAi, "");

    enum class Format { OpenAi, Anthropic, Gemini }
}

data class OnlineConfig(
    val enabled: Boolean,
    val provider: OnlineProvider,
    val baseUrl: String,
    val model: String,
    val hasKey: Boolean,
)

class OnlineAi(context: Context) {
    private val prefs = context.applicationContext.ledePrefs("brief_online_ai")
    private val client =
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .callTimeout(150, TimeUnit.SECONDS)
            .build()

    private val _config = MutableStateFlow(read())
    val config: StateFlow<OnlineConfig> = _config.asStateFlow()

    private fun provider(): OnlineProvider =
        runCatching { OnlineProvider.valueOf(prefs.getString("provider", null) ?: "") }.getOrDefault(OnlineProvider.ChatGpt)

    private fun read(): OnlineConfig {
        val p = provider()
        return OnlineConfig(
            enabled = prefs.getBoolean("enabled", false),
            provider = p,
            baseUrl = prefs.getString("${p.name}_base", null) ?: p.baseUrl,
            model = prefs.getString("${p.name}_model", null) ?: p.defaultModel,
            hasKey = !prefs.getString("${p.name}_key", null).isNullOrEmpty(),
        )
    }

    fun setEnabled(on: Boolean) { prefs.edit().putBoolean("enabled", on).apply(); _config.value = read() }
    fun setProvider(p: OnlineProvider) { prefs.edit().putString("provider", p.name).apply(); _config.value = read() }
    fun setBaseUrl(url: String) {
        val p = provider()
        val v = url.trim()
        prefs.edit().apply { if (v.isEmpty() || v == p.baseUrl) remove("${p.name}_base") else putString("${p.name}_base", v) }.apply()
        _config.value = read()
    }
    fun setModel(model: String) {
        val p = provider()
        val v = model.trim()
        prefs.edit().apply { if (v.isEmpty() || v == p.defaultModel) remove("${p.name}_model") else putString("${p.name}_model", v) }.apply()
        _config.value = read()
    }
    fun setKey(key: String) {
        val p = provider()
        val v = key.trim()
        prefs.edit().apply { if (v.isEmpty()) remove("${p.name}_key") else putString("${p.name}_key", KeyVault.encrypt(v)) }.apply()
        _config.value = read()
    }

    private fun key(p: OnlineProvider): String? = prefs.getString("${p.name}_key", null)?.let { KeyVault.decrypt(it) }

    /** Whether requests go online now: the switch is on and the provider is ready to use. */
    fun active(): Boolean {
        val c = _config.value
        if (!c.enabled) return false
        // A service of your own may not need a key; the companies do.
        return c.hasKey || c.provider == OnlineProvider.Compatible
    }

    /**
     * The answer as it is written (Lede: streamed, like Smart RSS): each emission is the text so far.
     * If the company answers with an error, or streaming gives nothing, [complete] asks once more the
     * plain way, which also explains the error and replaces a retired model.
     */
    /**
     * Lede (owner, 23 Dec): the sites Gemini's own web search read for the last answer asked with [stream]'s
     * `search`, by name. Empty when it did not search.
     */
    @Volatile var lastSearched: List<String> = emptyList()
        private set

    /**
     * Lede (23 Dec): why the last answer asked with [stream] stopped before the model had finished it: "length"
     * (its length limit), "recitation" (Gemini stops when its wording runs too close to a published text),
     * "safety", "connection" (the reply ended without the provider saying it was finished), or the provider's own
     * word. "" when the model finished by itself.
     */
    @Volatile var lastCut: String = ""
        private set

    /** Lede (23 Dec): whether the provider can look things up itself: Gemini, with its Google Search tool. */
    fun canSearch(): Boolean = active() && _config.value.provider.format == OnlineProvider.Format.Gemini

    fun stream(system: String, user: String, video: String? = null, search: Boolean = false): Flow<String> =
        flow {
            lastSearched = emptyList()
            lastCut = ""
            var finish: String? = null
            val c = _config.value
            val p = c.provider
            val key = key(p).orEmpty()
            val base = normalizedBase(c.baseUrl, p)
            val model = c.model.trim().removePrefix("models/")
            if (!(base.startsWith("https://") || base.startsWith("http://")) || model.isEmpty()) {
                emit(complete(system, user, video = video))
                return@flow
            }
            val so = StringBuilder()
            val searching = search && p.format == OnlineProvider.Format.Gemini
            var response = runCatching { client.newCall(buildRequest(system, user, base, model, key, p, stream = true, video = video, search = searching)).execute() }.getOrNull()
            if (searching && (response == null || !response.isSuccessful)) {
                // The model or the key's plan has no search: the answer is written without it, not lost.
                response?.close()
                response = runCatching { client.newCall(buildRequest(system, user, base, model, key, p, stream = true, video = video)).execute() }.getOrNull()
            }
            val sites = LinkedHashSet<String>()
            if (response == null || !response.isSuccessful) {
                response?.close()
                emit(complete(system, user, video = video))
                return@flow
            }
            response.use { r ->
                val source = r.body?.source()
                while (source != null && !source.exhausted()) {
                    val line = source.readUtf8Line() ?: break
                    if (!line.startsWith("data:")) continue
                    val data = line.removePrefix("data:").trim()
                    if (data == "[DONE]") break
                    val event = runCatching { JSONObject(data) }.getOrNull() ?: continue
                    if (searching) runCatching { searchedSites(event, sites) }
                    runCatching { finishOf(p.format, event) }.getOrNull()?.let { finish = it }
                    val piece = runCatching { streamPiece(p.format, event) }.getOrNull().orEmpty()
                    if (piece.isNotEmpty()) {
                        so.append(piece)
                        emit(so.toString())
                    }
                }
            }
            lastSearched = sites.toList()
            // Gemini and Anthropic always say why an answer ended; a reply that just stops was cut on the way.
            lastCut = if (finish == null && so.isNotEmpty() && p.format != OnlineProvider.Format.OpenAi) "connection" else cutOf(finish)
            // The reason and the length only, never the words: to tell a cut answer from a short one.
            android.util.Log.i("LedeAi", "stream ended: finish=$finish, ${so.length} characters")
            if (so.isEmpty()) emit(complete(system, user, video = video))
        }.flowOn(Dispatchers.IO)

    /** The sites named in a streamed Gemini event's search record (groundingMetadata), added to [into]. */
    private fun searchedSites(event: JSONObject, into: MutableSet<String>) {
        val chunks = event.optJSONArray("candidates")?.optJSONObject(0)?.optJSONObject("groundingMetadata")?.optJSONArray("groundingChunks") ?: return
        for (i in 0 until chunks.length()) {
            chunks.optJSONObject(i)?.optJSONObject("web")?.optString("title")?.takeIf { it.isNotBlank() }?.let { if (into.size < 8) into += it }
        }
    }

    /** The reason one streamed event gives for the answer ending, or null when it gives none. */
    private fun finishOf(format: OnlineProvider.Format, json: JSONObject): String? =
        when (format) {
            OnlineProvider.Format.OpenAi -> json.optJSONArray("choices")?.optJSONObject(0)?.opt("finish_reason") as? String
            OnlineProvider.Format.Anthropic ->
                if (json.optString("type") == "message_delta") json.optJSONObject("delta")?.opt("stop_reason") as? String else null
            OnlineProvider.Format.Gemini -> json.optJSONArray("candidates")?.optJSONObject(0)?.opt("finishReason") as? String
        }?.takeIf { it.isNotBlank() }

    /** [lastCut] for a provider's finish word: "" for the ordinary endings. */
    private fun cutOf(finish: String?): String =
        when (val f = finish?.lowercase().orEmpty()) {
            "", "stop", "end_turn", "stop_sequence", "finish_reason_unspecified", "tool_calls", "tool_use" -> ""
            "max_tokens", "length" -> "length"
            "recitation" -> "recitation"
            "safety", "content_filter", "prohibited_content", "blocklist", "spii", "refusal" -> "safety"
            else -> f
        }

    /** The new text in one streamed event. */
    private fun streamPiece(format: OnlineProvider.Format, json: JSONObject): String =
        when (format) {
            OnlineProvider.Format.OpenAi ->
                json.optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("delta")?.opt("content") as? String ?: ""
            OnlineProvider.Format.Anthropic ->
                if (json.optString("type") == "content_block_delta") json.optJSONObject("delta")?.opt("text") as? String ?: "" else ""
            OnlineProvider.Format.Gemini -> {
                val parts = json.optJSONArray("candidates")?.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts")
                buildString {
                    if (parts != null) for (i in 0 until parts.length()) {
                        val part = parts.getJSONObject(i)
                        if (!part.optBoolean("thought")) append(part.opt("text") as? String ?: "")
                    }
                }
            }
        }

    /** Lede (18 Dec): Gemini reads a YouTube [video] link itself (other providers can't, so they never get one). */
    fun readsVideoLinks(): Boolean = active() && _config.value.provider.format == OnlineProvider.Format.Gemini

    private fun buildRequest(
        system: String, user: String, base: String, model: String, key: String, p: OnlineProvider, stream: Boolean,
        video: String? = null,
        search: Boolean = false, // Lede (23 Dec): Gemini may search the web itself
    ): Request =
    when (p.format) {
                OnlineProvider.Format.OpenAi -> {
                    val body = JSONObject()
                        .put("model", model)
                        .put("stream", stream)
                        .put("messages", JSONArray()
                            .put(JSONObject().put("role", "system").put("content", system))
                            .put(JSONObject().put("role", "user").put("content", user)))
                    Request.Builder().url("$base/chat/completions")
                        .apply { if (key.isNotEmpty()) header("Authorization", "Bearer $key") }
                        .post(body.toString().toRequestBody(JSON))
                }
                OnlineProvider.Format.Anthropic -> {
                    val body = JSONObject()
                        .put("model", model)
                        .put("max_tokens", 1500)
                        .apply { if (stream) put("stream", true) }
                        .put("system", system)
                        .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", user)))
                    Request.Builder().url("$base/v1/messages")
                        .header("x-api-key", key)
                        .header("anthropic-version", "2023-06-01")
                        .post(body.toString().toRequestBody(JSON))
                }
                OnlineProvider.Format.Gemini -> {
                    // Lede (18 Dec): a YouTube video goes first as a file Gemini watches (public videos only),
                    // at low detail, so an hour-long video still fits and costs less.
                    val parts = JSONArray()
                    if (video != null) parts.put(JSONObject().put("fileData", JSONObject().put("fileUri", video)))
                    parts.put(JSONObject().put("text", user))
                    val body = JSONObject()
                        .put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", system))))
                        .put("contents", JSONArray().put(JSONObject().put("role", "user").put("parts", parts)))
                        .apply { if (video != null) put("generationConfig", JSONObject().put("mediaResolution", "MEDIA_RESOLUTION_LOW")) }
                        .apply { if (search) put("tools", JSONArray().put(JSONObject().put("google_search", JSONObject()))) }
                    Request.Builder().url(if (stream) "$base/v1beta/models/$model:streamGenerateContent?alt=sse" else "$base/v1beta/models/$model:generateContent")
                        .header("x-goog-api-key", key)
                        .post(body.toString().toRequestBody(JSON))
                }
            }.build()


    suspend fun complete(system: String, user: String, retry: Boolean = true, video: String? = null): String =
        withContext(Dispatchers.IO) {
            val c = _config.value
            val p = c.provider
            val key = key(p).orEmpty()
            val base = normalizedBase(c.baseUrl, p)
            require(base.startsWith("https://") || base.startsWith("http://")) { "Type the provider's address (Base URL) first." }
            val model = c.model.trim().removePrefix("models/")
            require(model.isNotEmpty()) { "Type a model name for ${p.label}." }
            val request = buildRequest(system, user, base, model, key, p, stream = false, video = if (p.format == OnlineProvider.Format.Gemini) video else null)
            client.newCall(request).execute().use { response ->
                val text = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    // A model name that no longer exists (companies retire them): pick a current one
                    // from the company's own list, keep it, and ask again once.
                    // Lede (18 Dec): not for a video request, whose errors (too long, private) can name the model too.
                    if (retry && video == null && (response.code == 404 || (response.code == 400 && text.contains("model", true)))) {
                        val better = runCatching { pickModel(listModels()) }.getOrNull()
                        if (better != null && better != model) {
                            setModel(better)
                            return@withContext complete(system, user, retry = false, video = video)
                        }
                    }
                    throw IllegalStateException(errorMessage(response.code, text, p))
                }
                val json = JSONObject(text)
                val answer =
                    when (p.format) {
                        OnlineProvider.Format.OpenAi ->
                            json.getJSONArray("choices").getJSONObject(0).getJSONObject("message").optString("content")
                        OnlineProvider.Format.Anthropic -> {
                            val parts = json.getJSONArray("content")
                            buildString { for (i in 0 until parts.length()) append(parts.getJSONObject(i).optString("text")) }
                        }
                        OnlineProvider.Format.Gemini -> {
                            val candidate = json.optJSONArray("candidates")?.optJSONObject(0)
                            val parts = candidate?.optJSONObject("content")?.optJSONArray("parts")
                            if (parts == null) {
                                val blocked = json.optJSONObject("promptFeedback")?.optString("blockReason").orEmpty()
                                val finish = candidate?.optString("finishReason").orEmpty()
                                throw IllegalStateException(
                                    when {
                                        blocked.isNotBlank() -> "Gemini refused this article ($blocked)."
                                        finish == "MAX_TOKENS" -> "Gemini ran out of room before answering. Try a shorter request or another model."
                                        finish.isNotBlank() -> "Gemini stopped without an answer ($finish)."
                                        else -> "Gemini sent an answer Lede couldn't read."
                                    }
                                )
                            }
                            // Skip the model's "thinking" parts; keep only the answer.
                            buildString {
                                for (i in 0 until parts.length()) {
                                    val part = parts.getJSONObject(i)
                                    if (!part.optBoolean("thought")) append(part.optString("text"))
                                }
                            }
                        }
                    }
                answer.trim().ifEmpty { throw IllegalStateException("${p.label} sent an empty answer.") }
            }
        }

    /** The address without a version on the end (people paste ".../v1beta" or ".../v1"), as the requests add it. */
    private fun normalizedBase(url: String, p: OnlineProvider): String {
        var b = url.trim().trimEnd('/')
        when (p.format) {
            OnlineProvider.Format.Gemini -> b = b.removeSuffix("/v1beta").removeSuffix("/v1")
            OnlineProvider.Format.Anthropic -> b = b.removeSuffix("/v1")
            OnlineProvider.Format.OpenAi -> b = b.removeSuffix("/chat/completions")
        }
        return b
    }

    /** The models the key can use, as the company lists them (newest names as they give them). */
    suspend fun listModels(): List<String> =
        withContext(Dispatchers.IO) {
            val c = _config.value
            val p = c.provider
            val key = key(p).orEmpty()
            val base = normalizedBase(c.baseUrl, p)
            val request =
                when (p.format) {
                    OnlineProvider.Format.OpenAi ->
                        Request.Builder().url("$base/models").apply { if (key.isNotEmpty()) header("Authorization", "Bearer $key") }
                    OnlineProvider.Format.Anthropic ->
                        Request.Builder().url("$base/v1/models?limit=100").header("x-api-key", key).header("anthropic-version", "2023-06-01")
                    OnlineProvider.Format.Gemini ->
                        Request.Builder().url("$base/v1beta/models?pageSize=200").header("x-goog-api-key", key)
                }.get().build()
            client.newCall(request).execute().use { response ->
                val text = response.body?.string().orEmpty()
                if (!response.isSuccessful) throw IllegalStateException(errorMessage(response.code, text, p))
                val json = JSONObject(text)
                when (p.format) {
                    OnlineProvider.Format.Gemini -> {
                        val a = json.optJSONArray("models") ?: JSONArray()
                        (0 until a.length()).map { a.getJSONObject(it) }
                            .filter { m ->
                                val methods = m.optJSONArray("supportedGenerationMethods")
                                methods == null || (0 until methods.length()).any { methods.getString(it) == "generateContent" }
                            }
                            .onEach { m ->
                                // Lede: what the provider says about each model, for the model picker.
                                val id = m.getString("name").removePrefix("models/")
                                val limit = m.optInt("inputTokenLimit", 0)
                                modelDetails[id] = ModelDetail(m.optString("description").takeIf { it.isNotBlank() }, limit.takeIf { it > 0 })
                            }
                            .map { it.getString("name").removePrefix("models/") }
                            .filter { it.startsWith("gemini") && !it.contains("embedding") && !it.contains("image") && !it.contains("tts") && !it.contains("live") }
                    }
                    else -> {
                        val a = json.optJSONArray("data") ?: JSONArray()
                        (0 until a.length()).map { a.getJSONObject(it) }.onEach { m ->
                            val limit = m.optInt("context_length", m.optInt("context_window", 0))
                            modelDetails[m.getString("id")] = ModelDetail(
                                m.optString("display_name").takeIf { it.isNotBlank() && it != m.getString("id") },
                                limit.takeIf { it > 0 },
                            )
                        }.map { it.getString("id") }
                    }
                }
            }
        }

    /** Lede: what a provider said about a model (its description or name, and how much it reads). */
    data class ModelDetail(val about: String?, val inputTokens: Int?)

    private val modelDetails = java.util.concurrent.ConcurrentHashMap<String, ModelDetail>()

    /**
     * Lede: one short line about a model for the picker: a plain note by its family (fast, strongest,
     * small…), then how much text it takes in when the provider says, then the provider's own words.
     */
    fun modelNote(id: String): String {
        val m = id.lowercase()
        val family = when {
            "nano" in m -> "Tiny, quickest and cheapest"
            "lite" in m -> "Light: very fast and cheap"
            "flash" in m -> "Fast and cheap, good for summaries"
            "haiku" in m -> "Fast and cheap, good for summaries"
            "mini" in m || "small" in m -> "Small, fast and cheap"
            "sonnet" in m -> "Balanced: strong and fairly fast"
            "opus" in m || "pro" in m || m.startsWith("o3") || m.startsWith("o1") -> "Strongest, slower and costs more"
            "gpt" in m || "llama" in m || "qwen" in m || "mistral" in m -> "General-purpose model"
            else -> null
        }
        val detail = modelDetails[id]
        val reads = detail?.inputTokens?.let { t ->
            val words = t * 3 / 4
            "reads up to " + if (words >= 1_000_000) "${words / 1_000_000}M words" else "${words / 1000}k words"
        }
        val extra = listOfNotNull(
            if ("preview" in m || "exp" in m) "test version, may change" else null,
            reads,
        )
        val first = family ?: detail?.about?.substringBefore(". ")?.take(70)
        return (listOfNotNull(first) + extra).joinToString(" · ").replaceFirstChar { it.uppercase() }
    }

    /** A sensible model from the list: a fast one (flash, mini, haiku) if there is one. */
    fun pickModel(models: List<String>): String? {
        val stable = models.filterNot { it.contains("preview") || it.contains("exp") }.ifEmpty { models }
        return stable.firstOrNull { it.contains("flash") && !it.contains("lite") }
            ?: stable.firstOrNull { it.contains("flash") || it.contains("mini") || it.contains("haiku") }
            ?: stable.firstOrNull()
    }

    /** "Test": a tiny request; returns null when it works, or what went wrong in plain words. */
    suspend fun test(): String? =
        runCatching { complete("Reply with the single word OK.", "Say OK.") }
            .fold(onSuccess = { null }, onFailure = { it.message ?: it.javaClass.simpleName })

    private fun errorMessage(code: Int, body: String, p: OnlineProvider): String {
        val detail = runCatching {
            val j = JSONObject(body)
            j.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() } ?: j.optString("message")
        }.getOrNull().orEmpty().take(200)
        val keyProblem = body.contains("API_KEY_INVALID") || body.contains("API key not valid", true) ||
            body.contains("invalid x-api-key", true) || body.contains("invalid_api_key", true)
        val head =
            when {
                keyProblem -> "${p.label} rejected the key. Copy it again from the key page and paste it in Settings → AI features."
                else -> when (code) {
                400 -> "${p.label} did not accept the request (check the model name)."
                401, 403 -> "${p.label} rejected the key. Check it in Settings → AI features."
                404 -> "${p.label} could not find that model or address."
                429 -> "${p.label} says the limit is reached. Try again later."
                in 500..599 -> "${p.label} had a problem. Try again in a moment."
                else -> "${p.label} answered with error $code."
                }
            }
        return if (detail.isNotBlank()) "$head $detail" else head
    }

    companion object {
        private val JSON = "application/json; charset=utf-8".toMediaType()

        /** Which company a pasted key belongs to, from how it starts (null when it can't tell). */
        fun providerForKey(key: String): OnlineProvider? {
            val k = key.trim()
            return when {
                k.startsWith("AIza") -> OnlineProvider.Gemini
                k.startsWith("sk-ant-") -> OnlineProvider.Claude
                k.startsWith("sk-proj-") || k.startsWith("sk-svcacct-") || (k.startsWith("sk-") && k.length > 40) -> OnlineProvider.ChatGpt
                else -> null
            }
        }
    }
}

/** Keeps the key encrypted with a key that never leaves the phone's secure hardware (Android Keystore). */
private object KeyVault {
    private const val ALIAS = "lede_online_ai"

    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }

    fun encrypt(value: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val encrypted = cipher.doFinal(value.toByteArray())
        return Base64.encodeToString(cipher.iv + encrypted, Base64.NO_WRAP)
    }

    fun decrypt(value: String): String? =
        runCatching {
            val raw = Base64.decode(value, Base64.NO_WRAP)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, raw.copyOfRange(0, 12)))
            String(cipher.doFinal(raw, 12, raw.size - 12))
        }.getOrNull()
}
