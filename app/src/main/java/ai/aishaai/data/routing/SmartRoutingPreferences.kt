package ai.aishaai.data.routing

import android.content.Context
import ai.aishaai.domain.model.AiModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class RotationModelEntry(
    val modelId: String,
    val label: String = "",
    val enabled: Boolean = true
)

/**
 * Preferences for Hybrid Smart Auto routing, automatic Antigravity -> OpenRouter/OpenCode fallback,
 * configurable fallback rotation order, and per-chat manual model overrides.
 */
object SmartRoutingPreferences {

    private const val PREFS = "aisha_smart_routing"
    private const val KEY_AUTO_SWITCH = "auto_switch_enabled"
    private const val KEY_HYBRID_AUTO = "hybrid_auto_mode"
    private const val KEY_ROTATION_CHAIN = "rotation_chain_json"
    private const val KEY_CHAT_OVERRIDE_PREFIX = "chat_override:"

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    val DEFAULT_ROTATION_CHAIN = listOf(
        RotationModelEntry(
            modelId = "deepseek/deepseek-v4.1-flash-1017",
            label = "DeepSeek V4.1 Flash 1017",
            enabled = true
        ),
        RotationModelEntry(
            modelId = "nvidia/nemotron-3-ultra-550b-a55b:free",
            label = "Nemotron 3 Ultra 550B Free",
            enabled = true
        )
    )

    @Volatile
    private var appContext: Context? = null

    private val _autoSwitchEnabled = MutableStateFlow(true)
    val autoSwitchEnabled: StateFlow<Boolean> = _autoSwitchEnabled.asStateFlow()

    private val _hybridAutoMode = MutableStateFlow(false)
    val hybridAutoMode: StateFlow<Boolean> = _hybridAutoMode.asStateFlow()

    private val _rotationChain = MutableStateFlow(DEFAULT_ROTATION_CHAIN)
    val rotationChain: StateFlow<List<RotationModelEntry>> = _rotationChain.asStateFlow()

    private val _chatOverrides = MutableStateFlow<Map<String, String>>(emptyMap())
    val chatOverrides: StateFlow<Map<String, String>> = _chatOverrides.asStateFlow()

    fun init(context: Context) {
        if (appContext != null) return
        synchronized(this) {
            if (appContext != null) return
            val ctx = context.applicationContext
            appContext = ctx
            val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            _autoSwitchEnabled.value = prefs.getBoolean(KEY_AUTO_SWITCH, true)
            _hybridAutoMode.value = prefs.getBoolean(KEY_HYBRID_AUTO, false)
            _rotationChain.value = loadChain(prefs)
            val overrides = HashMap<String, String>()
            for ((k, v) in prefs.all) {
                if (k.startsWith(KEY_CHAT_OVERRIDE_PREFIX) && v is String && v.isNotBlank()) {
                    overrides[k.removePrefix(KEY_CHAT_OVERRIDE_PREFIX)] = v
                }
            }
            _chatOverrides.value = overrides
        }
    }

    private fun prefs() = appContext?.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun loadChain(prefs: android.content.SharedPreferences): List<RotationModelEntry> {
        val raw = prefs.getString(KEY_ROTATION_CHAIN, null) ?: return DEFAULT_ROTATION_CHAIN
        return runCatching {
            val decoded = json.decodeFromString<List<RotationModelEntry>>(raw)
            decoded.ifEmpty { DEFAULT_ROTATION_CHAIN }
        }.getOrElse { DEFAULT_ROTATION_CHAIN }
    }

    fun setAutoSwitchEnabled(enabled: Boolean) {
        prefs()?.edit()?.putBoolean(KEY_AUTO_SWITCH, enabled)?.apply()
        _autoSwitchEnabled.value = enabled
    }

    fun setHybridAutoMode(enabled: Boolean) {
        prefs()?.edit()?.putBoolean(KEY_HYBRID_AUTO, enabled)?.apply()
        _hybridAutoMode.value = enabled
    }

    fun setRotationChain(chain: List<RotationModelEntry>) {
        val cleaned = chain.filter { it.modelId.isNotBlank() }.distinctBy { it.modelId.lowercase() }
        prefs()?.edit()?.putString(KEY_ROTATION_CHAIN, json.encodeToString(cleaned))?.apply()
        _rotationChain.value = cleaned
    }

    fun toggleRotationEntry(modelId: String, enabled: Boolean) {
        setRotationChain(_rotationChain.value.map { if (it.modelId.equals(modelId, ignoreCase = true)) it.copy(enabled = enabled) else it })
    }

    fun moveRotationEntry(fromIndex: Int, toIndex: Int) {
        val list = _rotationChain.value.toMutableList()
        if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) return
        val item = list.removeAt(fromIndex)
        list.add(toIndex, item)
        setRotationChain(list)
    }

    fun addRotationEntry(modelId: String, label: String = "") {
        val trimmed = modelId.trim()
        if (trimmed.isBlank()) return
        val existing = _rotationChain.value
        if (existing.any { it.modelId.equals(trimmed, ignoreCase = true) }) {
            toggleRotationEntry(trimmed, true)
            return
        }
        setRotationChain(existing + RotationModelEntry(trimmed, label.ifBlank { trimmed }, enabled = true))
    }

    fun removeRotationEntry(modelId: String) {
        setRotationChain(_rotationChain.value.filterNot { it.modelId.equals(modelId, ignoreCase = true) })
    }

    fun resetRotationChain() {
        setRotationChain(DEFAULT_ROTATION_CHAIN)
    }

    /** Per-chat manual override model id (null = Auto mode follows global Hybrid Auto setting). */
    fun manualOverrideFor(chatId: String?): String? {
        if (chatId.isNullOrBlank()) return null
        return _chatOverrides.value[chatId]
    }

    fun setManualOverride(chatId: String?, modelId: String?) {
        if (chatId.isNullOrBlank()) return
        val next = _chatOverrides.value.toMutableMap()
        if (modelId.isNullOrBlank()) {
            next.remove(chatId)
            prefs()?.edit()?.remove(KEY_CHAT_OVERRIDE_PREFIX + chatId)?.apply()
        } else {
            next[chatId] = modelId
            prefs()?.edit()?.putString(KEY_CHAT_OVERRIDE_PREFIX + chatId, modelId)?.apply()
        }
        _chatOverrides.value = next
    }

    fun isModelChatAndToolCapable(model: AiModel): Boolean {
        val idLow = model.id.lowercase()
        val nameLow = model.displayName.lowercase()
        if (idLow.contains(":batch") || idLow.contains(":tee") || nameLow.contains(":batch") || nameLow.contains(":tee")) {
            return false
        }
        return model.supportsTools != false
    }

    fun isOpenRouterModel(model: AiModel): Boolean {
        val pid = model.providerId.ifBlank { model.id.substringBefore('/', "") }.lowercase()
        return pid == "openrouter" || pid.startsWith("openrouter") || model.baseName.contains("openrouter", ignoreCase = true)
    }

    fun hasOpenRouterModels(availableModels: List<AiModel>): Boolean =
        availableModels.any { isOpenRouterModel(it) && isModelChatAndToolCapable(it) }

    /**
     * Resolves an ordered fallback list against [availableModels] without crashing if any configured model
     * disappeared from the remote catalog. Optionally excludes [excludeModelIds].
     */
    fun resolveFallbackModels(
        availableModels: List<AiModel>,
        excludeModelIds: Set<String> = emptySet(),
        freeOnly: Boolean = false
    ): List<AiModel> {
        val eligible = availableModels.filter { m ->
            isModelChatAndToolCapable(m) &&
                m.id !in excludeModelIds &&
                (!freeOnly || m.isFree == true)
        }
        if (eligible.isEmpty()) return emptyList()

        val ordered = mutableListOf<AiModel>()
        val seenIds = HashSet<String>()

        fun addMatch(model: AiModel?) {
            if (model != null && seenIds.add(model.id)) ordered.add(model)
        }

        // 1. User-configured rotation chain in priority order
        for (entry in _rotationChain.value) {
            if (!entry.enabled) continue
            val target = entry.modelId.trim()
            if (target.isBlank()) continue
            val match = eligible.firstOrNull { m ->
                m.id.equals(target, ignoreCase = true) ||
                    m.id.equals("openrouter/$target", ignoreCase = true) ||
                    m.id.endsWith("/$target", ignoreCase = true)
            }
            addMatch(match)
        }

        // 2. Remaining free OpenRouter models (best fallback if configured models were removed/rate-limited)
        for (m in eligible) {
            if (isOpenRouterModel(m) && m.isFree == true) addMatch(m)
        }

        // 3. Remaining OpenCode built-in free coding models (no API key required)
        for (m in eligible) {
            if (m.isFree == true) addMatch(m)
        }

        return ordered
    }
}
