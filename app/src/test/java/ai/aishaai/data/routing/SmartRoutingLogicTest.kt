package ai.aishaai.data.routing

import ai.aishaai.data.agent.opencode.OpenCodeErrorKind
import ai.aishaai.data.agent.opencode.classifyOpenCodeError
import ai.aishaai.domain.model.AgentKind
import ai.aishaai.domain.model.AiModel
import ai.aishaai.domain.model.ChatMessage
import ai.aishaai.domain.model.MessageRole
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartRoutingLogicTest {

    @Test
    fun filtersBatchTeeAndNonToolModelsOut() {
        val batch = AiModel(id = "openrouter/openai/gpt-4o:batch", displayName = "GPT-4o:batch", supportsTools = true)
        val tee = AiModel(id = "openrouter/model:tee", displayName = "Model Tee", supportsTools = true)
        val noTools = AiModel(id = "openrouter/some/chat-only", displayName = "Chat Only", supportsTools = false)
        val valid = AiModel(id = "openrouter/deepseek/deepseek-v4.1-flash-1017", displayName = "DeepSeek V4.1", supportsTools = true, isFree = true)

        assertFalse(SmartRoutingPreferences.isModelChatAndToolCapable(batch))
        assertFalse(SmartRoutingPreferences.isModelChatAndToolCapable(tee))
        assertFalse(SmartRoutingPreferences.isModelChatAndToolCapable(noTools))
        assertTrue(SmartRoutingPreferences.isModelChatAndToolCapable(valid))
    }

    @Test
    fun resolveFallbackModelsFollowsChainAndSkipsMissingCatalogEntriesWithoutCrashing() {
        val catalog = listOf(
            AiModel(id = "openrouter/paid/claude-sonnet", displayName = "Sonnet Paid", providerId = "openrouter", isFree = false, supportsTools = true),
            AiModel(id = "openrouter/nvidia/nemotron-3-ultra-550b-a55b:free", displayName = "Nemotron Free", providerId = "openrouter", isFree = true, supportsTools = true),
            AiModel(id = "opencode/big-pickle", displayName = "Big Pickle", providerId = "opencode", isFree = true, supportsTools = true),
            AiModel(id = "openrouter/bad/model:batch", displayName = "Bad Batch", providerId = "openrouter", isFree = true, supportsTools = true)
        )

        // Default chain starts with deepseek/deepseek-v4.1-flash-1017 (intentionally missing from catalog above)
        // followed by nvidia/nemotron-3-ultra-550b-a55b:free -> must skip missing model safely and pick nemotron first.
        val resolved = SmartRoutingPreferences.resolveFallbackModels(catalog, freeOnly = true)
        assertEquals(
            listOf("openrouter/nvidia/nemotron-3-ultra-550b-a55b:free", "opencode/big-pickle"),
            resolved.map { it.id }
        )
    }

    @Test
    fun classifies401And402And429ErrorsDistinctly() {
        assertEquals(OpenCodeErrorKind.AUTH_401, classifyOpenCodeError(buildJsonObject { put("status", 401); put("message", "Unauthorized") }))
        assertEquals(OpenCodeErrorKind.AUTH_401, classifyOpenCodeError(null, "Invalid API key provided"))
        assertEquals(OpenCodeErrorKind.CREDITS_402, classifyOpenCodeError(buildJsonObject { put("status", 402); put("message", "Insufficient credits") }))
        assertEquals(OpenCodeErrorKind.CREDITS_402, classifyOpenCodeError(null, "You need more credits (402)"))
        assertEquals(OpenCodeErrorKind.RATE_LIMIT_429, classifyOpenCodeError(buildJsonObject { put("status", 429); put("message", "Too many requests") }))
        assertEquals(OpenCodeErrorKind.RATE_LIMIT_429, classifyOpenCodeError(null, "Provider rate limit reached"))
        assertEquals(OpenCodeErrorKind.OTHER, classifyOpenCodeError(null, "Socket closed unexpectedly"))
    }

    @Test
    fun hybridCrossAgentAutoDefaultsOffSoChatsStayInActiveAgentUntilAutoSwitchTriggers() {
        assertTrue(SmartRoutingPreferences.autoSwitchEnabled.value)
        assertFalse(SmartRoutingPreferences.hybridAutoMode.value)
    }

    @Test
    fun continuationStoreKeepsAgyRootAgentAndUpdatesFreeModelInPlace() {
        val rootId = "agy-root-test-1"
        val childSes = "ses_free_child_1"
        try {
            ChatContinuationStore.appendSegment(
                rootChatId = rootId,
                rootAgent = AgentKind.AGY,
                segment = ContinuationSegment(AgentKind.OPENCODE, childSes, "opencode/big-pickle", "Initial free"),
                snapshotBeforeSwitch = listOf(ChatMessage(id = "m1", conversationId = rootId, role = MessageRole.USER, content = "hi"))
            )
            assertEquals(AgentKind.AGY, ChatContinuationStore.threadForSession(childSes)?.rootAgent)
            assertEquals(rootId, ChatContinuationStore.threadForSession(childSes)?.rootChatId)
            assertTrue(childSes in ChatContinuationStore.hiddenChildSessionIds())

            ChatContinuationStore.updateLatestSegmentModel(rootId, "openrouter/nvidia/nemotron-3-ultra-550b-a55b:free", "Updated")
            assertEquals(
                "openrouter/nvidia/nemotron-3-ultra-550b-a55b:free",
                ChatContinuationStore.activeSegment(rootId)?.modelId
            )
        } finally {
            ChatContinuationStore.deleteThread(rootId)
        }
    }
}
