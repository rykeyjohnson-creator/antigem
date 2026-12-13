package ai.aishaai.data.routing

import ai.aishaai.domain.model.ChatMessage
import ai.aishaai.domain.model.MessageRole
import ai.aishaai.domain.model.ToolCall
import ai.aishaai.domain.model.ToolType
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HandoffSummaryBuilderTest {

    @Test
    fun buildsCompactStructuredSummaryWithoutRawToolsOrSecrets() {
        val msgs = listOf(
            ChatMessage(
                id = "u1",
                conversationId = "c1",
                role = MessageRole.USER,
                content = "Add login retry button and ignore OPENROUTER_API_KEY=sk-or-v1-secret1234567890abcdef"
            ),
            ChatMessage(
                id = "a1",
                conversationId = "c1",
                role = MessageRole.ASSISTANT,
                content = "Updated LoginView.kt, hitting quota limit now.",
                toolCalls = listOf(
                    ToolCall(id = "t1", name = "edit_file", command = "edit ui/LoginView.kt", filePath = "ui/LoginView.kt", toolType = ToolType.EDIT_FILE, status = "SUCCESS"),
                    ToolCall(id = "t2", name = "edit_file", command = "edit /project/.env", filePath = "/project/.env", toolType = ToolType.EDIT_FILE, status = "SUCCESS")
                )
            )
        )

        val summary = HandoffSummaryBuilder.build(
            messages = msgs,
            nextUserPrompt = "Finish the tests",
            blockerNote = "Antigravity quota khatam"
        )

        assertTrue(summary.contains("Kaam kya tha:"))
        assertTrue(summary.contains("Kaunsi files badli: ui/LoginView.kt"))
        assertTrue(summary.contains("Abhi kahan atke:"))
        assertTrue(summary.contains("Agla step: Finish the tests"))
        assertFalse(summary.contains("/project/.env"))
        assertFalse(summary.contains("sk-or-v1-secret1234567890abcdef"))
    }
}
