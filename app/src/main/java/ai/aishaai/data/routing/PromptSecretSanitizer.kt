package ai.aishaai.data.routing

import ai.aishaai.domain.model.ChatAttachment

data class SanitizedPrompt(
    val text: String,
    val redactedCount: Int
)

/**
 * Scrubs API keys, auth tokens, private keys, and `.env` file secrets before any text enters a
 * handoff summary or is sent to a free model.
 */
object PromptSecretSanitizer {

    private val TOKEN_PATTERNS = listOf(
        Regex("""sk-or-v1-[A-Za-z0-9_-]{16,}"""),
        Regex("""sk-(?:proj|ant|live|test)?-?[A-Za-z0-9_-]{20,}"""),
        Regex("""AIza[0-9A-Za-z_-]{20,}"""),
        Regex("""gh[pousr]_[A-Za-z0-9]{20,}"""),
        Regex("""github_pat_[A-Za-z0-9_]{20,}"""),
        Regex("""xox[baprs]-[A-Za-z0-9-]{10,}"""),
        Regex("""(?i)(Bearer\s+)[A-Za-z0-9._\-]{12,}"""),
        Regex("""(?is)-----BEGIN [A-Z0-9 ]*PRIVATE KEY-----.*?-----END [A-Z0-9 ]*PRIVATE KEY-----""")
    )

    private val ENV_LINE_PATTERN = Regex(
        """(?im)^(\s*(?:export\s+)?[A-Z0-9_]*(?:KEY|SECRET|TOKEN|PASS|PASSWORD|AUTH|CREDENTIAL|PRIVATE|DSN|API)[A-Z0-9_]*\s*=\s*)(.+)$"""
    )

    private val ENV_PATH_PATTERN = Regex(
        """(?i)(?:^|[\s"'`(])([^\s"'`()]*/)?\.env(?:\.[A-Za-z0-9_-]+)?(?=$|[\s"'`),:])"""
    )

    fun isSensitiveAttachment(att: ChatAttachment): Boolean {
        val name = att.name.lowercase()
        val path = att.path.lowercase()
        return name == ".env" || name.startsWith(".env.") ||
            path.endsWith("/.env") || path.contains("/.env.") ||
            name.endsWith(".pem") || name.endsWith(".key") ||
            name.contains("secret") || name.contains("credential") || name.contains("keystore")
    }

    fun containsSensitiveText(input: String): Boolean {
        if (input.isBlank()) return false
        if (TOKEN_PATTERNS.any { it.containsMatchIn(input) }) return true
        if (ENV_LINE_PATTERN.containsMatchIn(input)) return true
        if (ENV_PATH_PATTERN.containsMatchIn(input)) return true
        return false
    }

    fun sanitize(input: String, redactEnvMentions: Boolean = true): SanitizedPrompt {
        if (input.isBlank()) return SanitizedPrompt(input, 0)
        var text = input
        var count = 0

        text = ENV_LINE_PATTERN.replace(text) { m ->
            count++
            "${m.groupValues[1]}[REDACTED_SECRET]"
        }
        for (pattern in TOKEN_PATTERNS) {
            text = pattern.replace(text) { m ->
                count++
                if (m.groupValues.size > 1 && m.groupValues[1].isNotEmpty() && m.value.lowercase().startsWith("bearer")) {
                    "${m.groupValues[1]}[REDACTED_TOKEN]"
                } else {
                    "[REDACTED_SECRET]"
                }
            }
        }
        if (redactEnvMentions) {
            text = ENV_PATH_PATTERN.replace(text) { m ->
                count++
                val prefix = m.value.firstOrNull()?.takeIf { it.isWhitespace() || it in "\"'`(" }?.toString().orEmpty()
                "$prefix[REDACTED_ENV_FILE]"
            }
        }
        return SanitizedPrompt(text, count)
    }
}
