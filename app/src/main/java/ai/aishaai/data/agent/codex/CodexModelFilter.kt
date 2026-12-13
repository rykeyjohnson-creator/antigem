package ai.aishaai.data.agent.codex

import ai.aishaai.data.agent.opencode.str
import ai.aishaai.domain.model.AiModel
import kotlinx.serialization.json.JsonObject

enum class CodexAuthRoute {
    CHATGPT_PLAN,
    OPENAI_API_KEY,
    CUSTOM_PROVIDER,
    SIGNED_OUT
}

data class CodexModelErrorKind(
    val unsupportedForChatGpt: Boolean,
    val modelNotFound: Boolean
) {
    val shouldFallback: Boolean get() = unsupportedForChatGpt || modelNotFound
}

/**
 * Pure filtering and error-classification helpers for Codex models across ChatGPT plan vs API Key routes.
 */
object CodexModelFilter {

    private val KNOWN_CHATGPT_UNSUPPORTED = listOf(
        "gpt-6-sol",
        "gpt-6.2-astra"
    )

    fun isChatGptAccount(account: CodexAccount?): Boolean =
        account?.type.equals("chatgpt", ignoreCase = true)

    fun isApiKeyAccount(account: CodexAccount?): Boolean =
        account?.type.equals("apiKey", ignoreCase = true) || account?.type.equals("api_key", ignoreCase = true)

    fun resolveAuthRoute(account: CodexAccount?, selectedModelId: String): CodexAuthRoute = when {
        codexProviderOf(selectedModelId).isNotEmpty() -> CodexAuthRoute.CUSTOM_PROVIDER
        isApiKeyAccount(account) -> CodexAuthRoute.OPENAI_API_KEY
        isChatGptAccount(account) -> CodexAuthRoute.CHATGPT_PLAN
        else -> CodexAuthRoute.SIGNED_OUT
    }

    /**
     * Returns true when [modelId] or its metadata [modelJson] indicates it is NOT supported under a ChatGPT account
     * or should not appear in the picker / fallback chain.
     */
    fun isUnsupportedForChatGpt(
        modelId: String,
        modelJson: JsonObject? = null,
        dynamicallyUnsupported: Set<String> = emptySet()
    ): Boolean {
        val low = modelId.trim().lowercase()
        if (low.isBlank()) return true
        if (dynamicallyUnsupported.any { it.equals(low, ignoreCase = true) }) return true
        if (KNOWN_CHATGPT_UNSUPPORTED.any { low == it || low.contains(it) }) return true

        if (modelJson != null) {
            if (modelJson.str("hidden").equals("true", ignoreCase = true)) return true
            if (modelJson.str("supportedInApi").equals("false", ignoreCase = true)) return true
            if (modelJson.str("supported_in_api").equals("false", ignoreCase = true)) return true
            if (modelJson.str("isSupported").equals("false", ignoreCase = true)) return true
            if (modelJson.str("chatgptSupported").equals("false", ignoreCase = true)) return true
            if (modelJson.str("unsupportedForChatgpt").equals("true", ignoreCase = true)) return true
            val notice = modelJson.str("upgrade").orEmpty().lowercase()
            if (notice.contains("not supported")) return true
        }
        return false
    }

    fun classifyModelError(message: String?, code: String? = null): CodexModelErrorKind {
        val msg = message.orEmpty().lowercase()
        val cd = code.orEmpty().lowercase()
        val unsupported = msg.contains("not supported") ||
            msg.contains("with a chatgpt account") ||
            msg.contains("unsupported model") ||
            cd == "unsupported_model"
        val notFound = cd == "model_not_found" ||
            msg.contains("model_not_found") ||
            msg.contains("model not found") ||
            msg.contains("does not exist") ||
            msg.contains("unknown model") ||
            msg.contains("invalid model")
        return CodexModelErrorKind(unsupportedForChatGpt = unsupported, modelNotFound = notFound)
    }

    /**
     * Picks the next supported Codex model after [failedModelId] without retrying anything already in [triedIds]
     * (guarantees no tight retry loop).
     */
    fun nextSupportedFallbackModel(
        models: List<AiModel>,
        failedModelId: String,
        triedIds: Set<String>,
        isChatGptAccount: Boolean,
        dynamicallyUnsupported: Set<String> = emptySet()
    ): AiModel? {
        val failedIsCustom = codexProviderOf(failedModelId).isNotEmpty()
        val eligible = models.filter { m ->
            m.id != failedModelId &&
                m.id !in triedIds &&
                (failedIsCustom || codexProviderOf(m.id).isEmpty()) &&
                (!isChatGptAccount || codexProviderOf(m.id).isNotEmpty() || !isUnsupportedForChatGpt(m.id, null, dynamicallyUnsupported))
        }
        return eligible.firstOrNull { it.isDefault } ?: eligible.firstOrNull()
    }
}
