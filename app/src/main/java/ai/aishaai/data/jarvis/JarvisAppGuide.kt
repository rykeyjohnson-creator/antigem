package ai.aishaai.data.jarvis

/**
 * What Aisha knows about using Aisha ("how do I add an MCP server", "where is the theme"), so it can guide the user by
 * voice. The settings pages come from the app's own list, so their names are always the real ones.
 */
object JarvisAppGuide {

    class Entry(val topic: String, val keywords: List<String>, val text: String)

    private fun settingsPages(): String = runCatching {
        ai.aishaai.ui.settings.SettingsSection.values()
            .filter { it != ai.aishaai.ui.settings.SettingsSection.MAIN && it != ai.aishaai.ui.settings.SettingsSection.CLAUDE_PAGE &&
                it != ai.aishaai.ui.settings.SettingsSection.TERMUX_ONLY &&
                (it != ai.aishaai.ui.settings.SettingsSection.DONATE || ai.aishaai.ui.donate.Donate.enabled) }
            .joinToString("\n") { "- ${it.title} (jarvis_open_settings section=${it.name.lowercase()}): ${it.subtitle}" }
    }.getOrDefault("")

    private val entries: List<Entry> by lazy {
        listOf(
            Entry("overview", listOf("what is", "antigem", "aisha", "app", "features", "can you", "overview"), """
Aisha Code runs five coding agents on the phone: Antigravity (agy), OpenCode, Claude Code, Codex, and DeepSeek Harness (dsh), plus on-device local models.
It includes a full Linux terminal, IDE code editor with Git & GitHub, in-app browser, VoiceStudio built-in Hindi/English voice & 2D voiceovers, notes & to-dos, interactive pets, custom plugins, mini apps, network interceptor, Android automation, and 11+ built-in MCP servers.
Screens: chat, ide, terminal, browser, notes, files (jarvis_open_screen). Settings: open the side drawer and tap Settings, or ask Aisha (jarvis_open_settings).
""".trim()),
            Entry("settings", listOf("settings", "where", "find", "page", "menu", "option", "configure"), "Settings pages:\n" + settingsPages()),
            Entry("agents", listOf("agent", "antigravity", "claude", "opencode", "codex", "dsh", "deepseek", "both", "turn on", "enable", "switch agent", "new chat agent"), """
Settings → Agents turns Antigravity, OpenCode, Claude Code, Codex, or DeepSeek Harness on or off.
By default Antigravity and OpenCode are enabled. Which agent new chats use is set via new_chat_agent (or the agent chip). Aisha's 24x7 Call Agent can run on any enabled agent (auto-picks Antigravity or OpenCode if unset) and speaks via VoiceStudio.
""".trim()),
            Entry("claude", listOf("claude", "sign in", "login", "install claude", "provider", "openrouter", "kimi", "deepseek", "effort", "thinking", "permission mode", "claude.md", "memory"), """
Claude Code: Settings → Claude Code has the account (install or update the CLI, sign in with a Claude subscription or a Console
account), models and chat defaults (model, effort, thinking), permission rules and the default permission mode, the sandbox,
MCP servers, plugins and marketplaces, CLAUDE.md and memory. Third-party providers (any Anthropic-compatible API such as
OpenRouter, Kimi, DeepSeek) are added there with their own key; their models show in the model picker. In a chat you can change
model, effort, thinking and permission mode any time (jarvis_set_model / set_effort / set_thinking / set_permission_mode).
""".trim()),
            Entry("antigravity", listOf("antigravity", "agy", "google", "quota", "gemini", "sign in google", "hub"), """
Antigravity: the app talks to the agy language server (the hub). Sign in with Google from the account area; the model picker
shows live quota. Settings → Antigravity → Commands & Permissions has the auto-run policy, the sandbox and tool approvals; per-project rules
are there too. MCP servers, skills and Google plugins are in Settings → Antigravity → MCP Servers and Skills & Plugins.
""".trim()),
            Entry("mcp", listOf("mcp", "server", "tool", "jarvis mcp", "browser mcp", "terminal mcp", "android mcp", "notes mcp", "add mcp", "preset"), """
MCP servers give agents full-system tools. Built-in servers: Browser (browser_mcp), Terminal (terminal_mcp), Android Phone Automation (android_automation_mcp), Notes & To-dos (notes_mcp), Theme (theme_mcp), Language (language_mcp), Pet (pet_mcp), Custom Plugin Developer (custom_plugin_developer_mcp), Mini App Developer (mini_app_developer_mcp), Network Interceptor (network_mcp), Google Flow (google_flow_mcp), Teams (team), and Aisha (jarvis_mcp).
Aisha automatically has access to ALL 11+ built-in MCP servers through `jarvis_mcp_list_tools` and `jarvis_mcp_call`. Coding agents can also add individual presets in Settings → Antigravity / Claude / OpenCode / Codex / DeepSeek → MCP.
""".trim()),
            Entry("voicestudio", listOf("voice studio", "voicestudio", "tts", "voiceover", "piper", "hindi voice", "api key"), """
Settings → VoiceStudio uses a built-in on-device Sherpa-ONNX (Piper Hindi & English) TTS engine by default — zero Server URL or API key required. It downloads compact (~21 MB) verified voice models (Priyamvada Hindi Female, Rohan Hindi Male, Amy English Female) automatically on first speak, or you can switch to Custom Server mode to connect a PC/LAN VoiceStudio FastAPI server.
""".trim()),
            Entry("plugins", listOf("plugin", "extension", "skill", "install plugin", "/plu"), """
Custom Aisha plugins (Settings → Custom Aisha Plugins) add MCP tools and skills. Install from a ZIP or a GitHub repository;
enable, disable, reload and update without restarting. In a chat, type /plu: to use a plugin or one of its skills.
Your own slash commands that expand into full prompts are in Settings → Slash Commands.
""".trim()),
            Entry("terminal", listOf("terminal", "shell", "linux", "ssh", "apt", "pkg", "command line", "font", "theme terminal"), """
The terminal is a full Linux environment (apt/pkg, bash, Python, Node.js, Git, Go). Multiple sessions, themes, font sizes and
quick keys. Settings → Terminal & Shell has SSH options, local tools and styling. Settings → ADB Connect links the terminal's adb
to this phone over Wireless debugging.
""".trim()),
            Entry("ide", listOf("ide", "editor", "code", "file", "project", "open project", "git", "commit", "push", "clone"), """
The IDE screen is a code editor with tabs, find and replace, a file explorer and a terminal sheet. Projects are folders; the
active project is where new chats work. Git: clone, status, diffs, commit, pull and push from the source control view.
Aisha can open projects and files (jarvis_ide_open_project, jarvis_ide_open_file) and search code (jarvis_ide_search_code).
""".trim()),
            Entry("github", listOf("github", "gh", "repo", "repository", "repositories", "clone", "push", "pull", "commit", "private repo", "new repo", "git login", "git credentials"), """
Settings → GitHub (Native system) installs the GitHub CLI (gh) with pkg and signs in with the browser (a one-time code) or a
token. After sign-in git uses that login for github.com by itself (gh auth setup-git) and gets a commit identity from the
profile, so clone, pull, commit and push work in the terminal, the IDE and agent commands, private repositories too. The page
shows the account and its repositories (tap one to clone and open it). In server mode it is the server's gh and git; gh must
be installed there by the user. Aisha: jarvis_github_status, jarvis_github_list_repos, jarvis_github_clone (clones and makes it
the active project), jarvis_github_create_repo (new private/public repository, optionally linked to a project and pushed);
commits and later pushes are plain git commands.
""".trim()),
            Entry("browser", listOf("browser", "web", "page", "url", "devtools", "eruda", "desktop mode"), """
The in-app browser previews local dev servers and web apps; desktop and mobile modes and Eruda DevTools are built in.
jarvis_open_url opens a page there.
""".trim()),
            Entry("notes", listOf("note", "notes", "todo", "to-do", "list", "reminder"), """
Notes and to-do lists are on the notes screen and in the floating bubble. Agents can read and change them through the Notes MCP
(add the Notes preset in MCP settings).
""".trim()),
            Entry("appearance", listOf("theme", "dark", "light", "font", "size", "appearance", "look", "bubble", "switcher", "floating"), """
Settings → Themes: the mode (Light, Dark or Auto), and a gallery to pick one light theme and one dark theme (light:
Porcelain (default), Lavender, Sky (these three recommended), Sakura, Mint, Linen, Paper, Solarized Light; dark: Discord (default),
Obsidian, Midnight Aurora (these three recommended), Graphite, Midnight, High Contrast, Amber Night (Aisha's original dark look), Mocha, Neon City,
Aurora, Nord, Dracula, Velvet, Deep Ocean, Ember, Forest, Sunset, Solarized Dark, plus custom ones; the chat, the IDE editor, the terminal and the code blocks all follow it). Settings → Appearance: chat font size, Group Agent Steps (on by default: runs of thinking and tool calls fold into one
progress pill once a run has "Fold after" steps, 2+ by default, 1+ = every run; off: every step is a tile), message stats (token/cache/time under replies) on or off, the chat header icons, the floating switcher (always on: its layout, items and their order) and the separate terminal app icon.
"Vibrate when a chat finishes" is in Settings → Agents. Grouping the chat list by project is the folder icon at the top of the
chat list sidebar (next to Search).
Aisha switches with jarvis_set_setting key=theme (or theme_mode) when the user allowed app settings. New themes are made by any chat
with the Theme MCP (Theme preset in Settings → Antigravity → MCP Servers or Claude Code → MCP): "create a neon cyberpunk dark theme".
""".trim()),
            Entry("backups", listOf("backup", "restore", "rootfs", "uninstall", "clear data", "update", "apk"), """
Settings → Backups & Restore backs up and restores the Linux rootfs (saved in a folder the user picks), projects and the chats
of Antigravity, Claude Code, Codex and OpenCode (the user ticks which agents) to phone storage. Aisha's own app settings are
not backed up. Data Loss Protection has an uninstall shield and a guard against Clear data. App updates are checked in the app.
""".trim()),
            Entry("server_mode", listOf("server", "vps", "remote", "ssh server", "server mode"), """
Server mode (Settings → Servers): the bridge, the Antigravity hub, Claude Code, projects and the shell run on your own Linux server,
the phone only shows the UI. Turn on Remote server (SSH), enter the bridge and hub addresses, SSH host, user and key, Save, Reopen.
The full guide is docs/remote-server.md in the Aisha repository.
""".trim()),
            Entry("jarvis", listOf("aisha", "jarvis", "voice", "hands-free", "hands free", "wake", "trigger", "orb", "listen", "send", "quiet", "headset", "tile"), """
Aisha (Settings → Aisha): talk to the app hands-free. Triggers: tap the orb, the notification's Talk button, the Quick Settings
tile "Aisha", a headset / Bluetooth button (one press talks or sends, two presses stop), or a wake phrase while hands-free is on.
Long-press the orb for the Aisha panel (tasks, conversation, typing, quick switches).
Sending: by default nothing is sent while you pause to think; end with a send phrase ("send it", "send kar do", "bhej do") or tap
Send / press the headset button. A cancel phrase ("scratch that", "never mind", "rehne do") throws the message away. Both phrase
lists are editable in Settings → Aisha → Listening & sending (the phrase lists open with Edit), where "Send automatically when I pause" can also be switched on.
After Aisha speaks it listens for a reply when it expects one (or always / never); with no word at all for a few seconds the
mic closes. Settings → Aisha → Personality & you: whom Aisha speaks as (female, male, neutral: matters in Hindi and similar
languages) and notes about you (what to call you, language, context), sent with the first message of every Aisha chat.
The side-talk filter ignores what you say to other people. Quiet mode shows answers instead of speaking. Keep-screen-on, orb size and look are in the Look section.
Aisha's own options can be changed by voice (jarvis_set_setting keys starting with jarvis_).
""".trim()),
            Entry("tasks", listOf("task", "background", "monitor", "manager", "running", "progress", "status", "redirect"), """
Big jobs run as Aisha tasks: each in its own chat that Aisha watches. Aisha says when one finishes, fails, gets stuck, needs an
approval or asks a question, and can pass your answer or a new direction on. Ask "how is the build going", "tell the build to also
run the tests", "stop the build". The tasks are listed in the Aisha panel (long-press the orb) with open and stop buttons.
""".trim()),
            Entry("troubleshooting", listOf("not working", "problem", "error", "broken", "fix", "cannot", "can't", "offline", "doesn't", "mic", "microphone"), """
Aisha can't control the app: the Aisha MCP server is not added to the agent running Aisha (Settings → Aisha → Setup → Add).
Aisha doesn't hear: allow the microphone (Setup), or switch Voice input to "This device". Aisha is silent: check the voice in
Voice output (Test voice) and that quiet mode is off. Wake phrase doesn't work: hands-free must be on, Trigger set to Wake phrase.
Chats don't answer: jarvis_get_health shows the bridge, the hub and Claude Code; restart the server from Settings → Servers.
""".trim())
        )
    }

    fun topics(): List<String> = entries.map { it.topic }

    /** The entries that best match [query] (a topic name or words), best first. */
    fun lookup(query: String, max: Int = 3): List<Entry> {
        val q = query.lowercase().trim()
        entries.firstOrNull { it.topic == q }?.let { return listOf(it) }
        val words = Regex("[a-z0-9.-]+").findAll(q).map { it.value }.filter { it.length > 2 }.toSet()
        return entries.map { e ->
            var score = 0
            e.keywords.forEach { k -> if (q.contains(k)) score += 3 + k.length / 4 else if (k.split(' ').any { it in words }) score += 1 }
            if (e.topic in words) score += 4
            e to score
        }.filter { it.second > 0 }.sortedByDescending { it.second }.take(max).map { it.first }
    }
}
