package ai.aishaai.data.agent.codex

import ai.aishaai.domain.model.AiModel
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CodexModelFilterTest {

    @Test
    fun hidesUnsupportedChatGptModelsFromPickerAndFallbackChain() {
        assertTrue(CodexModelFilter.isUnsupportedForChatGpt("gpt-6-sol"))
        assertTrue(CodexModelFilter.isUnsupportedForChatGpt("gpt-6.2-astra"))
        assertTrue(
            CodexModelFilter.isUnsupportedForChatGpt(
                "experimental-codex",
                buildJsonObject { put("supportedInApi", false) }
            )
        )
        assertTrue(
            CodexModelFilter.isUnsupportedForChatGpt(
                "custom-x",
                dynamicallyUnsupported = setOf("custom-x")
            )
        )
        assertFalse(CodexModelFilter.isUnsupportedForChatGpt("gpt-5.3-codex"))
    }

    @Test
    fun nextSupportedFallbackNeverLoopsAndSkipsUnsupportedModels() {
        val models = listOf(
            AiModel(id = "gpt-6-sol", displayName = "GPT-6 Sol"),
            AiModel(id = "gpt-5.3-codex", displayName = "GPT-5.3 Codex", isDefault = true),
            AiModel(id = "gpt-5.1-codex-mini", displayName = "GPT-5.1 Mini")
        )

        // Failed on gpt-6.2-astra -> picks gpt-5.3-codex (skips gpt-6-sol)
        val first = CodexModelFilter.nextSupportedFallbackModel(
            models = models,
            failedModelId = "gpt-6.2-astra",
            triedIds = setOf("gpt-6.2-astra"),
            isChatGptAccount = true
        )
        assertEquals("gpt-5.3-codex", first?.id)

        // Failed on gpt-5.3-codex too -> picks gpt-5.1-codex-mini
        val second = CodexModelFilter.nextSupportedFallbackModel(
            models = models,
            failedModelId = "gpt-5.3-codex",
            triedIds = setOf("gpt-6.2-astra", "gpt-5.3-codex"),
            isChatGptAccount = true
        )
        assertEquals("gpt-5.1-codex-mini", second?.id)

        // Exhausted all supported models -> returns null (no loop)
        val noneLeft = CodexModelFilter.nextSupportedFallbackModel(
            models = models,
            failedModelId = "gpt-5.1-codex-mini",
            triedIds = setOf("gpt-6.2-astra", "gpt-5.3-codex", "gpt-5.1-codex-mini"),
            isChatGptAccount = true
        )
        assertNull(noneLeft)
    }

    @Test
    fun classifiesModelNotFoundAndChatGptUnsupportedDistinctly() {
        val e1 = CodexModelFilter.classifyModelError("The model 'gpt-6-sol' is not supported when using Codex with a ChatGPT account")
        assertTrue(e1.unsupportedForChatGpt)
        assertTrue(e1.shouldFallback)

        val e2 = CodexModelFilter.classifyModelError("model does not exist", code = "model_not_found")
        assertTrue(e2.modelNotFound)
        assertTrue(e2.shouldFallback)

        val e3 = CodexModelFilter.classifyModelError("network timeout")
        assertFalse(e3.shouldFallback)
    }

    @Test
    fun resolvesChatGptPlanVsApiKeyRouteDistinctly() {
        assertEquals(
            CodexAuthRoute.CHATGPT_PLAN,
            CodexModelFilter.resolveAuthRoute(CodexAccount("chatgpt", "u@example.com", "plus"), "gpt-5.3-codex")
        )
        assertEquals(
            CodexAuthRoute.OPENAI_API_KEY,
            CodexModelFilter.resolveAuthRoute(CodexAccount("apiKey", null, null), "gpt-5.3-codex")
        )
        assertEquals(
            CodexAuthRoute.CUSTOM_PROVIDER,
            CodexModelFilter.resolveAuthRoute(CodexAccount("chatgpt", "u@example.com", "plus"), "@openrouter/deepseek")
        )
        assertEquals(
            CodexAuthRoute.SIGNED_OUT,
            CodexModelFilter.resolveAuthRoute(null, "gpt-5.3-codex")
        )
    }
}
