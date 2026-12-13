package ai.aishaai.data.routing

enum class TaskComplexity {
    LIGHT,
    HEAVY
}

data class TaskClassification(
    val complexity: TaskComplexity,
    val reason: String
)

/**
 * Classifies prompts for Hybrid Smart Auto routing.
 *
 * Rules:
 * 1. Light ONLY when clearly a single-file small edit, Q&A, or summary.
 * 2. Multi-file work, build/compile errors, terminal commands, or package/dependency changes are Heavy.
 * 3. When classification is uncertain, ALWAYS return Heavy so complex coding stays on Antigravity.
 */
object SmartTaskClassifier {

    private val HEAVY_KEYWORDS = listOf(
        // Multi-file / architectural work
        "multi-file", "multifile", "multiple files", "several files", "all files", "across files",
        "refactor", "architecture", "redesign", "migrate", "migration", "full app", "new app", "naya app",
        "create app", "build app", "implement", "feature", "module", "codebase", "entire project",
        // Build & compile errors
        "build error", "compile", "compilation", "gradle", "gradlew", "cmake", "cargo", "tsc", "webpack",
        "vite", "apk", "stacktrace", "stack trace", "exception", "crash", "lint error", "failed to build",
        "syntax error", "unresolved reference", "cannot link", "build failed",
        // Terminal / command / VCS / server work
        "terminal", "bash", "shell", "command line", "execute", "script", "git ", "commit", "merge",
        "rebase", "docker", "adb", "ssh", "deploy", "server", "daemon", "bridge",
        // Package / dependency work
        "package", "dependency", "dependencies", "install", "uninstall", "upgrade", "pnpm", "npm",
        "yarn", "pip", "pkg ", "apt", "build.gradle", "package.json", "pubspec", "requirements.txt",
        "cargo.toml", "podfile", "version catalog", "libs.versions.toml"
    )

    private val LIGHT_KEYWORDS = listOf(
        "summarize", "summary", "tl;dr", "tldr", "explain", "what is", "what does", "how does", "why does",
        "meaning", "difference between", "compare", "kya hai", "samjhao", "batao", "matlab", "short note",
        "typo", "rename", "comment", "docstring", "format", "small edit", "label", "text change"
    )

    private val FILE_MENTION_REGEX = Regex(
        """(?<![A-Za-z0-9_])[\w./-]+\.(kt|kts|java|py|js|ts|tsx|jsx|go|rs|c|cpp|h|hpp|xml|json|yaml|yml|md|sh|sql|css|html|dart|swift|gradle|toml)(?![A-Za-z0-9_])""",
        RegexOption.IGNORE_CASE
    )

    fun classify(prompt: String, attachmentCount: Int = 0): TaskClassification {
        val text = prompt.trim()
        if (text.isBlank()) return TaskClassification(TaskComplexity.HEAVY, "empty_or_attachment_default_heavy")
        if (attachmentCount > 0) return TaskClassification(TaskComplexity.HEAVY, "attachments_present")

        val lower = text.lowercase()

        // Rule 2: Heavy signals immediately win
        HEAVY_KEYWORDS.firstOrNull { lower.contains(it) }?.let { kw ->
            return TaskClassification(TaskComplexity.HEAVY, "heavy_keyword:$kw")
        }

        // Multiple distinct files mentioned -> Heavy
        val files = FILE_MENTION_REGEX.findAll(text).map { it.value.lowercase() }.toSet()
        if (files.size > 1) {
            return TaskClassification(TaskComplexity.HEAVY, "multi_file:${files.size}")
        }

        // Long or multi-paragraph prompts are treated conservatively as Heavy
        val lineCount = text.lines().count { it.isNotBlank() }
        if (text.length > 320 || lineCount > 5) {
            return TaskClassification(TaskComplexity.HEAVY, "long_or_complex_prompt")
        }

        // Explicit Light signals (Q&A, summary, or small single-file edit)
        val hasLightKeyword = LIGHT_KEYWORDS.any { lower.contains(it) }
        val isShortQuestion = text.endsWith("?") && files.isEmpty() && text.length <= 220
        if (hasLightKeyword || isShortQuestion) {
            return TaskClassification(TaskComplexity.LIGHT, if (isShortQuestion) "short_qa" else "light_edit_or_summary")
        }

        // Uncertain -> ALWAYS Heavy (never send ambiguous work to a free model by mistake)
        return TaskClassification(TaskComplexity.HEAVY, "uncertain_default_heavy")
    }

    /** Suggests an Antigravity thinking token budget when Auto mode routes a prompt to Antigravity. */
    fun recommendedAgyThinkingBudget(prompt: String, attachmentCount: Int = 0): Int {
        val lower = prompt.lowercase()
        return when {
            classify(prompt, attachmentCount).complexity == TaskComplexity.LIGHT -> 1024
            lower.contains("architecture") || lower.contains("debug") || lower.contains("refactor") ||
                lower.contains("crash") || lower.contains("build") || attachmentCount > 0 -> 8192
            else -> 4096
        }
    }
}
