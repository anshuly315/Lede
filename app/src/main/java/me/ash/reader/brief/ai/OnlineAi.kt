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
    OpenRouter("OpenRouter", "https://openrouter.ai/api/v1", "openai/gpt-4o-mini", Format.OpenAi, "https://openrouter.ai/keys"),
    Mistral("Mistral", "https://api.mistral.ai/v1", "mistral-small-latest", Format.OpenAi, "https://console.mistral.ai/api-keys"),
    DeepSeek("DeepSeek", "https://api.deepseek.com/v1", "deepseek-chat", Format.OpenAi, "https://platform.deepseek.com/api_keys"),
    ChatGlm("ChatGLM (Zhipu)", "https://open.bigmodel.cn/api/paas/v4", "glm-4-flash", Format.OpenAi, "https://open.bigmodel.cn/usercenter/apikeys"),
    Qwen("Qwen (Alibaba)", "https://dashscope.aliyuncs.com/compatible-mode/v1", "qwen-turbo", Format.OpenAi, "https://bailian.console.aliyun.com/?apiKey=1"),
    Doubao("Doubao (ByteDance)", "https://ark.cn-beijing.volces.com/api/v3", "", Format.OpenAi, "https://console.volcengine.com/ark"),
    SiliconFlow("SiliconFlow", "https://api.siliconflow.cn/v1", "Qwen/Qwen2.5-7B-Instruct", Format.OpenAi, "https://cloud.siliconflow.cn/account/ak"),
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
    private val prefs = context.applicationContext.getSharedPreferences("brief_online_ai", Context.MODE_PRIVATE)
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

    /** One answer from the chosen company; the flow emits it once, whole. */
    fun stream(system: String, user: String): Flow<String> =
        flow { emit(complete(system, user)) }.flowOn(Dispatchers.IO)

    suspend fun complete(system: String, user: String): String =
        withContext(Dispatchers.IO) {
            val c = _config.value
            val p = c.provider
            val key = key(p).orEmpty()
            val base = c.baseUrl.trim().trimEnd('/')
            require(base.startsWith("https://") || base.startsWith("http://")) { "Type the provider's address (Base URL) first." }
            val model = c.model.trim()
            require(model.isNotEmpty()) { "Type a model name for ${p.label}." }
            val request =
                when (p.format) {
                    OnlineProvider.Format.OpenAi -> {
                        val body = JSONObject()
                            .put("model", model)
                            .put("stream", false)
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
                            .put("system", system)
                            .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", user)))
                        Request.Builder().url("$base/v1/messages")
                            .header("x-api-key", key)
                            .header("anthropic-version", "2023-06-01")
                            .post(body.toString().toRequestBody(JSON))
                    }
                    OnlineProvider.Format.Gemini -> {
                        val body = JSONObject()
                            .put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", system))))
                            .put("contents", JSONArray().put(JSONObject().put("role", "user")
                                .put("parts", JSONArray().put(JSONObject().put("text", user)))))
                        Request.Builder().url("$base/v1beta/models/$model:generateContent")
                            .header("x-goog-api-key", key)
                            .post(body.toString().toRequestBody(JSON))
                    }
                }.build()
            client.newCall(request).execute().use { response ->
                val text = response.body?.string().orEmpty()
                if (!response.isSuccessful) throw IllegalStateException(errorMessage(response.code, text, p))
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
                            val parts = json.getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts")
                            buildString { for (i in 0 until parts.length()) append(parts.getJSONObject(i).optString("text")) }
                        }
                    }
                answer.trim().ifEmpty { throw IllegalStateException("${p.label} sent an empty answer.") }
            }
        }

    private fun errorMessage(code: Int, body: String, p: OnlineProvider): String {
        val detail = runCatching {
            val j = JSONObject(body)
            j.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() } ?: j.optString("message")
        }.getOrNull().orEmpty().take(200)
        val head =
            when (code) {
                400 -> "${p.label} did not accept the request (check the model name)."
                401, 403 -> "${p.label} rejected the key. Check it in Settings → AI features."
                404 -> "${p.label} could not find that model or address."
                429 -> "${p.label} says the limit is reached. Try again later."
                in 500..599 -> "${p.label} had a problem. Try again in a moment."
                else -> "${p.label} answered with error $code."
            }
        return if (detail.isNotBlank()) "$head $detail" else head
    }

    private companion object {
        val JSON = "application/json; charset=utf-8".toMediaType()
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
