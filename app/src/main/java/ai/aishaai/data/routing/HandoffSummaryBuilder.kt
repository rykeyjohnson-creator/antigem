package ai.aishaai.data.routing

import ai.aishaai.data.remote.PromptExpansion
import ai.aishaai.domain.model.ChatMessage
import ai.aishaai.domain.model.MessageRole
import ai.aishaai.domain.model.ToolType

/**
 * Builds a concise, secret-redacted handoff summary when switching models or falling back across providers.
 * Raw tool-call histories are never copied, preventing 400 invalid-request errors on the target model.
 */
object HandoffSummaryBuilder {

    fun build(
        messages: List<ChatMessage>,
        nextUserPrompt: String?,
        blockerNote: String? = null
    ): String {
        val visibleUsers = messages.filter { it.role == MessageRole.USER }
            .map { PromptExpansion.collapse(it.content).trim() }
            .filter { it.isNotBlank() }

        val taskGoal = when {
            visibleUsers.isEmpty() -> "Continue the current coding task."
            visibleUsers.size == 1 -> visibleUsers.first().take(350)
            else -> buildString {
                append(visibleUsers.first().take(200))
                if (visibleUsers.last() != visibleUsers.first()) {
                    append(" | Latest: ").append(visibleUsers.last().take(200))
                }
            }
        }

        val modifiedFiles = LinkedHashSet<String>()
        for (m in messages) {
            for (tc in m.toolCalls) {
                val isChange = tc.toolType == ToolType.EDIT_FILE ||
                    tc.name.contains("edit", ignoreCase = true) ||
                    tc.name.contains("write", ignoreCase = true) ||
                    tc.createdFile
                val fp = tc.filePath?.trim().orEmpty()
                if (isChange && fp.isNotBlank() && !isEnvPath(fp)) {
                    modifiedFiles.add(fp)
                }
            }
        }

        val lastAssistant = messages.lastOrNull { it.role == MessageRole.ASSISTANT && it.content.isNotBlank() }
        val lastCleanReply = lastAssistant?.content
            ?.replace(Regex("""<!--.*?-->""", RegexOption.DOT_MATCHES_ALL), " ")
            ?.replace(Regex("""\s+"""), " ")
            ?.trim()
            ?.take(280)

        val stuckAt = listOfNotNull(
            blockerNote?.takeIf { it.isNotBlank() }?.take(200),
            lastCleanReply?.takeIf { it.isNotBlank() }
        ).joinToString(" — ").ifBlank { "Switching model mid-task to continue." }

        val nextStep = nextUserPrompt?.trim()?.takeIf { it.isNotBlank() }?.take(600)
            ?: "Continue from where the previous model stopped and complete the remaining work."

        val filesText = if (modifiedFiles.isEmpty()) "None recorded yet"
        else modifiedFiles.take(15).joinToString(", ")

        val rawSummary = buildString {
            appendLine("[Context Handoff Summary — continue in this fresh session]")
            appendLine("- Kaam kya tha: $taskGoal")
            appendLine("- Kaunsi files badli: $filesText")
            appendLine("- Abhi kahan atke: $stuckAt")
            appendLine("- Agla step: $nextStep")
        }.trim()

        return PromptSecretSanitizer.sanitize(rawSummary, redactEnvMentions = true).text
    }

    private fun isEnvPath(path: String): Boolean {
        val name = path.substringAfterLast('/').lowercase()
        return name == ".env" || name.startsWith(".env.") || name.endsWith(".pem") || name.endsWith(".key")
    }
}
