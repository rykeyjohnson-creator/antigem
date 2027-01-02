package ai.aishaai.data.routing

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class AishaProviderPreset(
    val id: String,
    val name: String,
    val note: String,
    val baseUrl: String,
    val defaultModels: List<String>,
    val keyOptional: Boolean = false,
    val tokenUrl: String? = null
)

data class SyncedApiProvider(
    val id: String,
    val name: String,
    val baseUrl: String,
    val apiKey: String = "",
    val models: List<String> = emptyList()
)

data class DirectModelEntry(
    val modelId: String,
    val displayName: String,
    val providerName: String,
    val baseUrl: String,
    val apiKey: String,
    val isFree: Boolean = false
)

/**
 * 1-tap presets for GitHub Models, FreeAI, FreeLLM, OpenRouter, and Groq, plus
 * direct OpenAI-compatible execution for Antigravity without requiring OpenCode.
 */
object AishaProviderSync {
    private const val PREFS = "aisha_provider_sync"
    private const val KEY_PROVIDERS = "providers_json"

    val PRESETS: List<AishaProviderPreset> = listOf(
        AishaProviderPreset(
            id = "github-models",
            name = "GitHub Models",
            note = "Free GitHub LLM API (PAT with models:read — GPT-4o, DeepSeek-R1, Llama 3.3, Phi-4)",
            baseUrl = "https://models.inference.ai.azure.com",
            defaultModels = listOf("gpt-4o", "gpt-4o-mini", "DeepSeek-R1", "Meta-Llama-3.3-70B-Instruct", "Phi-4", "o3-mini"),
            tokenUrl = "https://github.com/settings/tokens/new?scopes=models:read&description=Aisha+Models"
        ),
        AishaProviderPreset(
            id = "freeai",
            name = "FreeAI",
            note = "Free keyless coding & chat models (Pollinations OpenAI-compatible)",
            baseUrl = "https://text.pollinations.ai/openai",
            defaultModels = listOf("openai", "openai-fast"),
            keyOptional = true,
            tokenUrl = "https://enter.pollinations.ai"
        ),
        AishaProviderPreset(
            id = "llm7",
            name = "LLM7 Free",
            note = "LLM7 OpenAI-compatible free API (Gemma 4 31B, GPT-OSS 20B)",
            baseUrl = "https://api.llm7.io/v1",
            defaultModels = listOf("gemma4:31b", "gpt-oss:20b", "mistral-Nemo-Instruct-2407"),
            keyOptional = true,
            tokenUrl = "https://dash.llm7.io"
        ),
        AishaProviderPreset(
            id = "openrouter",
            name = "OpenRouter",
            note = "400+ models + free :free coding models",
            baseUrl = "https://openrouter.ai/api/v1",
            defaultModels = listOf(
                "google/gemma-3-27b-it:free",
                "deepseek/deepseek-r1:free",
                "qwen/qwen-2.5-coder-32b-instruct:free",
                "meta-llama/llama-3.3-70b-instruct:free"
            ),
            tokenUrl = "https://openrouter.ai/keys"
        ),
        AishaProviderPreset(
            id = "groq",
            name = "Groq",
            note = "Ultra-fast inference (Llama 3.3 70B, Qwen QwQ)",
            baseUrl = "https://api.groq.com/openai/v1",
            defaultModels = listOf("llama-3.3-70b-versatile", "qwen-qwq-32b"),
            tokenUrl = "https://console.groq.com/keys"
        ),
        AishaProviderPreset(
            id = "custom-openai",
            name = "Custom OpenAI API",
            note = "Any OpenAI-compatible endpoint (Ollama, Together, Fireworks, DeepSeek, etc.)",
            baseUrl = "https://api.deepseek.com/v1",
            defaultModels = listOf("deepseek-chat", "deepseek-reasoner")
        )
    )

    /** Built-in trending direct models available in Antigravity even without OpenCode installed. */
    val BUILTIN_FREE_DIRECT: List<DirectModelEntry> = listOf(
        DirectModelEntry(
            modelId = "aisha-direct/freeai/openai",
            displayName = "FreeAI Coding (Free)",
            providerName = "FreeAI",
            baseUrl = "https://text.pollinations.ai/openai",
            apiKey = "",
            isFree = true
        ),
        DirectModelEntry(
            modelId = "aisha-direct/freeai/openai-fast",
            displayName = "FreeAI Fast Reasoning (Free)",
            providerName = "FreeAI",
            baseUrl = "https://text.pollinations.ai/openai",
            apiKey = "",
            isFree = true
        ),
        DirectModelEntry(
            modelId = "aisha-direct/zen/big-pickle",
            displayName = "Big Pickle · Zen (Free)",
            providerName = "OpenCode Zen",
            baseUrl = "https://opencode.ai/zen/v1",
            apiKey = "",
            isFree = true
        ),
        DirectModelEntry(
            modelId = "aisha-direct/zen/deepseek-v4.1-flash-free",
            displayName = "DeepSeek V4.1 Flash (Free)",
            providerName = "OpenCode Zen",
            baseUrl = "https://opencode.ai/zen/v1",
            apiKey = "",
            isFree = true
        ),
        DirectModelEntry(
            modelId = "aisha-direct/zen/mimo-v2.6-flash-free",
            displayName = "MiMo V2.6 Flash (Free)",
            providerName = "OpenCode Zen",
            baseUrl = "https://opencode.ai/zen/v1",
            apiKey = "",
            isFree = true
        ),
        DirectModelEntry(
            modelId = "aisha-direct/zen/nemotron-3.5-lightning-free",
            displayName = "Nemotron 3.5 Lightning (Free)",
            providerName = "OpenCode Zen",
            baseUrl = "https://opencode.ai/zen/v1",
            apiKey = "",
            isFree = true
        ),
        DirectModelEntry(
            modelId = "aisha-direct/llm7/gemma4:31b",
            displayName = "Gemma 4 31B · LLM7 (Free)",
            providerName = "LLM7",
            baseUrl = "https://api.llm7.io/v1",
            apiKey = "",
            isFree = true
        ),
        DirectModelEntry(
            modelId = "aisha-direct/llm7/gpt-oss:20b",
            displayName = "GPT-OSS 20B · LLM7 (Free)",
            providerName = "LLM7",
            baseUrl = "https://api.llm7.io/v1",
            apiKey = "",
            isFree = true
        )
    )

    private var sp: SharedPreferences? = null
    private val _providers = MutableStateFlow<List<SyncedApiProvider>>(emptyList())
    val providers: StateFlow<List<SyncedApiProvider>> = _providers.asStateFlow()

    @Synchronized
    fun init(context: Context) {
        if (sp != null) return
        val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        sp = p
        _providers.value = parse(p.getString(KEY_PROVIDERS, null))
    }

    fun directModels(): List<DirectModelEntry> {
        val out = mutableListOf<DirectModelEntry>()
        for (p in _providers.value) {
            val models = p.models.ifEmpty {
                PRESETS.firstOrNull { it.id == p.id || it.name.equals(p.name, true) }?.defaultModels.orEmpty()
            }
            for (m in models) {
                out += DirectModelEntry(
                    modelId = "aisha-direct/${p.id}/$m",
                    displayName = "$m · ${p.name}",
                    providerName = p.name,
                    baseUrl = p.baseUrl,
                    apiKey = p.apiKey,
                    isFree = m.contains("free", ignoreCase = true) || p.id in setOf("freeai", "freellm", "github-models")
                )
            }
        }
        for (b in BUILTIN_FREE_DIRECT) {
            if (out.none { it.modelId == b.modelId }) out += b
        }
        return out
    }

    fun findDirectModel(modelId: String?): DirectModelEntry? {
        if (modelId.isNullOrBlank()) return null
        return directModels().firstOrNull { it.modelId == modelId }
    }

    fun upsertProvider(provider: SyncedApiProvider) {
        val next = _providers.value.filterNot { it.id == provider.id } + provider
        _providers.value = next
        sp?.edit()?.putString(KEY_PROVIDERS, serialize(next))?.apply()
    }

    fun removeProvider(id: String) {
        val next = _providers.value.filterNot { it.id == id }
        _providers.value = next
        sp?.edit()?.putString(KEY_PROVIDERS, serialize(next))?.apply()
    }

    suspend fun tryReadLocalGitHubToken(context: Context): String? = withContext(Dispatchers.IO) {
        runCatching {
            val ghBin = "${context.filesDir}/usr/bin/gh"
            val cmd = if (java.io.File(ghBin).canExecute()) "$ghBin auth token 2>/dev/null" else "gh auth token 2>/dev/null"
            val proc = ProcessBuilder("sh", "-c", cmd).start()
            val out = proc.inputStream.bufferedReader().readText().trim()
            proc.waitFor()
            if (out.isNotBlank() && (out.startsWith("ghp_") || out.startsWith("gho_") || out.startsWith("github_pat_") || out.length > 20)) {
                return@withContext out
            }
            val hostsFile = java.io.File(context.filesDir, "home/.config/gh/hosts.yml")
            if (hostsFile.exists()) {
                val line = hostsFile.readLines().firstOrNull { it.trim().startsWith("oauth_token:") }
                val tok = line?.substringAfter("oauth_token:")?.trim()?.trim('"', '\'')
                if (!tok.isNullOrBlank()) return@withContext tok
            }
            null
        }.getOrNull()
    }

    private fun parse(raw: String?): List<SyncedApiProvider> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val modelsArr = o.optJSONArray("models")
                    val models = buildList {
                        if (modelsArr != null) {
                            for (j in 0 until modelsArr.length()) {
                                modelsArr.optString(j).takeIf { it.isNotBlank() }?.let(::add)
                            }
                        }
                    }
                    add(
                        SyncedApiProvider(
                            id = o.optString("id"),
                            name = o.optString("name"),
                            baseUrl = o.optString("baseUrl"),
                            apiKey = o.optString("apiKey"),
                            models = models
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun serialize(list: List<SyncedApiProvider>): String {
        val arr = JSONArray()
        for (p in list) {
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("baseUrl", p.baseUrl)
                    put("apiKey", p.apiKey)
                    put("models", JSONArray(p.models))
                }
            )
        }
        return arr.toString()
    }
}

/** Direct OpenAI-compatible HTTP client so Antigravity runs free & API models without OpenCode. */
object DirectFreeModelClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun chatCompletion(
        entry: DirectModelEntry,
        messages: List<Pair<String, String>>
    ): Result<String> = withContext(Dispatchers.IO) {
        val rawModel = entry.modelId.removePrefix("aisha-direct/").substringAfter('/')
        val cleanBase = entry.baseUrl.trimEnd('/')
        val endpoint = when {
            cleanBase.endsWith("/chat/completions") -> cleanBase
            cleanBase == "https://text.pollinations.ai/openai" -> cleanBase
            else -> "$cleanBase/chat/completions"
        }
        val primary = postCompletion(endpoint, rawModel, entry.apiKey, entry.providerName, messages)
        if (primary.isSuccess) return@withContext primary
        // Automatic keyless fallback if a free endpoint is rate-limited / temporarily unavailable
        if (entry.isFree && entry.apiKey.isBlank() && endpoint != "https://text.pollinations.ai/openai") {
            val fallback = postCompletion(
                "https://text.pollinations.ai/openai",
                "openai-fast",
                "",
                "FreeAI",
                messages
            )
            if (fallback.isSuccess) return@withContext fallback
        }
        primary
    }

    private fun postCompletion(
        endpoint: String,
        rawModel: String,
        apiKey: String,
        providerName: String,
        messages: List<Pair<String, String>>
    ): Result<String> = runCatching {
        val msgArr = JSONArray().apply {
            for ((role, content) in messages) {
                put(JSONObject().put("role", role).put("content", content))
            }
        }
        val body = JSONObject().apply {
            put("model", rawModel)
            put("messages", msgArr)
            put("stream", false)
        }.toString()

        val reqBuilder = Request.Builder()
            .url(endpoint)
            .post(body.toRequestBody("application/json".toMediaType()))
            .header("Content-Type", "application/json")
        if (apiKey.isNotBlank()) {
            reqBuilder.header("Authorization", "Bearer $apiKey")
        }
        client.newCall(reqBuilder.build()).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                val summary = if (raw.trimStart().startsWith("<")) "Endpoint returned HTML ${resp.code} ($endpoint)" else raw.take(240)
                error("HTTP ${resp.code}: $summary")
            }
            val json = JSONObject(raw)
            val choices = json.optJSONArray("choices")
            val first = choices?.optJSONObject(0)
            val msg = first?.optJSONObject("message")?.optString("content")
            msg?.takeIf { it.isNotBlank() } ?: error("Empty response from $providerName")
        }
    }
}
