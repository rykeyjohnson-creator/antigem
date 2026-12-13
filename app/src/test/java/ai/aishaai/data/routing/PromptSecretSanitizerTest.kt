package ai.aishaai.data.routing

import ai.aishaai.domain.model.ChatAttachment
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PromptSecretSanitizerTest {

    @Test
    fun scrubsApiKeysTokensAndEnvSecrets() {
        val raw = """
            Check config:
            OPENROUTER_API_KEY=sk-or-v1-1234567890abcdef1234567890
            Authorization: Bearer super_secret_token_value_12345
            Google key AIzaSyD1234567890abcdefghijklmno
            Read /app/.env.local before continuing
        """.trimIndent()

        val result = PromptSecretSanitizer.sanitize(raw, redactEnvMentions = true)
        assertTrue(result.redactedCount >= 3)
        assertFalse(result.text.contains("sk-or-v1-"))
        assertFalse(result.text.contains("super_secret_token_value_12345"))
        assertFalse(result.text.contains("AIzaSyD"))
        assertFalse(result.text.contains(".env.local"))
        assertTrue(result.text.contains("[REDACTED"))
    }

    @Test
    fun detectsSensitiveAttachmentsOnly() {
        assertTrue(PromptSecretSanitizer.isSensitiveAttachment(ChatAttachment(name = ".env", path = "/repo/.env")))
        assertTrue(PromptSecretSanitizer.isSensitiveAttachment(ChatAttachment(name = ".env.production", path = "/repo/.env.production")))
        assertTrue(PromptSecretSanitizer.isSensitiveAttachment(ChatAttachment(name = "server.pem", path = "/keys/server.pem")))
        assertFalse(PromptSecretSanitizer.isSensitiveAttachment(ChatAttachment(name = "MainActivity.kt", path = "/src/MainActivity.kt")))
    }
}
