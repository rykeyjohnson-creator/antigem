# Task F1b: "Aisha Engine" Design Plan

Every technical claim below is tagged `[READ-FROM-CODE]` (verified directly from source files in `/data/user/0/ai.antigem/files/home/projects/antigem` or `/data/user/0/ai.antigem/files/home/projects/aisha-code`) or `[GUESS]` (inferred without direct line-by-line verification).

**Goal:** Inside the existing Antigravity-style chat UI (same look, memory/history, checkpoints, and tools), selecting a model such as DeepSeek V4 or any OpenRouter/free/BYOK model runs **in-process** via `AishaEngineBackend` — without routing through the Google Antigravity hub and without requiring the OpenCode runtime (`"Install Free Coding Engine"`).

---

## 1. How Agent Backends Plug into the Chat UI

### Interface & Shared Session Store
- **Common Contract (`AgentChatBackend`):** `app/src/main/java/ai/aishaai/data/agent/AgentChatBackend.kt` defines the interface implemented by every backend (`AgyChatBackend`, `ClaudeChatBackend`, `OpenCodeChatBackend`, `CodexChatBackend`, `DshChatBackend`, `LocalChatBackend`): `[READ-FROM-CODE]`
  - **Observable State (`StateFlow`):** `kind: AgentKind`, `conversations: StateFlow<List<Conversation>>`, `currentConversation: StateFlow<Conversation?>`, `messages: StateFlow<List<ChatMessage>>`, `isStreaming: StateFlow<Boolean>`, `isLoadingConversation: StateFlow<Boolean>`, `conversationError: StateFlow<String?>`. `[READ-FROM-CODE]`
  - **Actions:** `startNewChat()`, `selectConversation(id)`, `sendMessage(content, delivery)`, `stopStreaming()`, `deleteConversation(id)`, `forkConversation(id)`, `retryConnections()`, `onAppForegrounded()`, `checkpointKey(message)`, `hasOlderHistory(id)`, `loadOlder()`, `trimToNewest()`, `requestToolDetail(toolCall)`. `[READ-FROM-CODE]`
- **Shared Screen State (`ChatSessionStore`):** `app/src/main/java/ai/aishaai/data/agent/ChatSessionStore.kt` holds `currentConversation`, `newChatDraftId`, `attachments`, `terminatedToolDialog`, and terminal callbacks `onTurnEnded(AgentKind, String, Boolean, Boolean)` and `onThreadMoved(AgentKind, String, String)`. `[READ-FROM-CODE]`
- **UI Routing (`ChatViewModel`):** `ChatViewModel.backendOf(agent)` (`app/src/main/java/ai/aishaai/ui/chat/ChatViewModel.kt:2044`) selects the active `AgentChatBackend` by `AgentKind`. `[READ-FROM-CODE]`

### Events Emitted to the UI
- **Text Stream & Tool Calls:** Emitted reactively by updating `messages: StateFlow<List<ChatMessage>>` (with streaming `content`, `thought`, `toolCalls: List<ToolCall>`, `TokenUsage`, and `checkpointKey`). `[READ-FROM-CODE]`
- **Approvals:** Exposed per backend via `pendingPermissions` flows (e.g., `OpenCodeChatBackend.pendingPermissions: StateFlow<List<OpenCodeTranscript.Permission>>` at `OpenCodeChatBackend.kt:143`) or AGY hub pending steps. `[READ-FROM-CODE]`
- **Turn Completion & Fallback:** `OpenCodeChatBackend` exposes `onTurnFinished` and `onTurnErrorForFallback(sessionId, modelId, kind, message, lastPrompt)` (`OpenCodeChatBackend.kt:162-168`, wired in `ChatViewModel.kt:110`); `ChatSessionStore.onTurnEnded` and `ChatCompletionMonitor` notify queue/Jarvis listeners. `[READ-FROM-CODE]`
- **Checkpoints:** `ProjectCheckpoints` (`app/src/main/java/ai/aishaai/data/checkpoint/ProjectCheckpoints.kt`) creates pre-turn snapshots (`beforeTurn`) via `AgyBridgeService` and attaches `checkpointKey` to `ChatMessage`. `[READ-FROM-CODE]`

### Where Chat History & Memory Are Stored
- **Daemon/Bridge-Backed Agents (`AGY`, `CLAUDE`, `OPENCODE`, `CODEX`, `DSH`):** Sessions and transcripts live in their respective daemon/CLI/hub stores (e.g., AGY hub cascades, OpenCode `/session`, Claude CLI store). `[READ-FROM-CODE]`
- **In-Process Local Agent (`LocalChatBackend`):** `LocalChatStore` (`app/src/main/java/ai/aishaai/data/agent/local/LocalChatStore.kt:55-59`) persists each chat as a JSON file in `context.filesDir/local_chats/<id>.json` (`LocalChat` + `LocalMessage` with compaction `"summary"` support). `[READ-FROM-CODE]`
- **Agent Memory:** `AgentMemory` (`app/src/main/java/ai/aishaai/data/memory/AgentMemory.kt`) + `MemorySync` + `MemoryBridgeClient` store settings in `SharedPreferences("agent_memory")` and persistent memory/cleaned chat copies in `~/.antigem/memory` via Go `agy_ide_bridge` (`pkg/memory`). `[READ-FROM-CODE]`

---

## 2. Tools Chats Can Call Today & In-Process Reachability

### Currently Exposed Tools & Routes
- **Local MCP Server (`AndroidLocalBridgeServer`, `127.0.0.1:8767` release / `8768` debug, auth `X-Device-Id` via `LocalServerAuth`):** `[READ-FROM-CODE]`
  - `/browser` (`browser_mcp`) + `/api/browser/*` REST
  - `/terminal` (`terminal_mcp`: `terminal_list_sessions`, `terminal_send_command`, etc.) + `/api/terminal/*` REST
  - `/notes` (`notes_mcp`)
  - `/android` (`android_automation_mcp`)
  - `/aisha` (`aisha_mcp`) & `/jarvis` (`jarvis_mcp`, deprecated alias)
  - `/theme` (`theme_mcp`), `/language` (`language_mcp`), `/pet` (`pet_mcp`)
  - `/extension_developer` (`custom_plugin_developer_mcp`), `/mini_app_developer` (`mini_app_developer_mcp`)
  - `/google_flow` (`google_flow_mcp`), `/team` & `/team/s/<token>` (`TeamMcp`), `/network` (`network_mcp` proxied to Go `NetcapManager`), `/api/device/exec` & `/api/device/exit` (Shizuku/root) `[READ-FROM-CODE]`
- **IDE Bridge (`agy_ide_bridge` Go daemon, `IdeApiClient.kt`):** Project listing, file read/write/search, git status/diff/commit, and `ProjectCheckpoints`. `[READ-FROM-CODE]` *(Exact Go handler routes for every git/file endpoint were not all read line-by-line `[GUESS]`.)*

### Can an In-Process Agent Call the Same Tools?
**Yes.** An in-process Kotlin backend (`AishaEngineBackend`) can call:
1. All local MCP tools over HTTP `POST http://127.0.0.1:<DEFAULT_PORT>/<endpoint>` with `X-Device-Id: LocalServerAuth.key(app)` (or in-process via `AndroidLocalBridgeServer.instance.callMcpAsJarvis(...)` / `callMcpInProcess(...)`). `[READ-FROM-CODE]`
2. IDE file/git/checkpoint/memory operations via `IdeApiClient`, `ProjectCheckpoints`, and `MemorySync`. `[READ-FROM-CODE]`

---

## 3. `AishaEngineBackend` Architecture Design

*(All items in Section 3 are proposed design `[GUESS]` built on the verified contracts above `[READ-FROM-CODE]`.)*

### Core Components
1. **`AishaEngineBackend : AgentChatBackend`** (`app/src/main/java/ai/aishaai/data/agent/aisha/AishaEngineBackend.kt`):
   - Stores conversations locally via a JSON store modeled on `LocalChatStore` (`filesDir/aisha_chats/<id>.json`), plus `AgentMemory` + `MemorySync` integration on first/completed turns.
   - Emits `messages`, `isStreaming`, `conversations`, `pendingPermissions`, `notice`, and `conversationError` to `ChatViewModel` identically to `OpenCodeChatBackend` / `LocalChatBackend`.
2. **Streaming OpenAI-Compatible Client (`AishaOpenAiClient.kt`):**
   - Uses OkHttp SSE (`Accept: text/event-stream`) against `<baseUrl>/chat/completions` with `stream: true`.
   - Assembles `choices[0].delta.content`, `choices[0].delta.reasoning_content`, and incremental `choices[0].delta.tool_calls` (merging by `index`).
   - Supports immediate cancellation via `Call.cancel()` + coroutine `Job.cancel()` in `stopStreaming()`.
3. **Tool-Calling Loop (`AishaToolLoop.kt`):**
   - Bounded loop (`MAX_ROUNDS = 12`), converting enabled MCP tools into OpenAI `tools` (`type: "function"`, name `<server>__<tool>`).
   - Emits `ToolCall` cards (`RUNNING` → `COMPLETED` / `ERROR`) into `_messages` as each tool executes, and appends assistant `tool_calls` + `role: "tool"` messages to the request history.
4. **MCP Client (`AishaMcpHttpClient.kt`):**
   - Connects to `http://127.0.0.1:${AndroidLocalBridgeServer.DEFAULT_PORT}/<endpoint>` with `X-Device-Id: LocalServerAuth.key(app)` (JSON-RPC 2.0 `initialize`, `tools/list`, `tools/call`).
   - Can optionally bypass HTTP serialization via `AndroidLocalBridgeServer.callMcpAsJarvis()` for lower latency.
5. **Provider Registry (`AishaProviderRegistry.kt`):**
   - Built-in provider definitions:
     - **OpenRouter:** `https://openrouter.ai/api/v1` (headers: `Authorization: Bearer <key>`, `HTTP-Referer`, `X-Title: Aisha Code`)
     - **Google AI Studio:** `https://generativelanguage.googleapis.com/v1beta/openai/` (Bearer Gemini API key)
     - **Custom OpenAI-Compatible:** user-configured `baseUrl` + optional API key (DeepSeek, Groq, NVIDIA, Ollama, vLLM).
   - API keys stored in Android Keystore-backed `EncryptedSharedPreferences` (never written into `aisha_chats/*.json`).
6. **Per-Model Capability Flags (`AishaModelCapabilities`):**
   - `id`, `providerId`, `supportsTools: Boolean`, `supportsStreaming: Boolean`, `supportsReasoning: Boolean`, `contextWindowTokens: Int`, `maxOutputTokens: Int`.
   - If `supportsTools == false`, omit `tools` and `tool_choice` from the payload so plain chat models still work.
7. **Auto-Fallback Chain on `429` / Timeout / `5xx`:**
   - Reuses `SmartRoutingPreferences.rotationChain` (`app/src/main/java/ai/aishaai/data/routing/SmartRoutingPreferences.kt`).
   - On HTTP `429`, `SocketTimeoutException`, or `502/503`, advances to the next enabled model in `rotationChain`, updates `_notice` (e.g., `"429 rate limit — switching to <model>"`), and retries the turn cleanly.
8. **Approvals & Checkpoints:**
   - **Approvals:** Classifies tool calls into `READ` (auto-approved) vs `WRITE`/`RISKY` (reusing `JarvisController.bashRisk` / `MiniAppMcpAccess.isSensitiveTool` rules); pauses the loop on `CompletableDeferred<Boolean>` and publishes to `pendingPermissions` so the existing chat approval UI can Approve / Deny.
   - **Checkpoints:** Calls `ProjectCheckpoints.beforeTurn(...)` before executing a turn and attaches the resulting `checkpointKey` to the user `ChatMessage`.

### Files to Create & Change
- **Create:**
  - `app/src/main/java/ai/aishaai/data/agent/aisha/AishaEngineBackend.kt`
  - `app/src/main/java/ai/aishaai/data/agent/aisha/AishaOpenAiClient.kt`
  - `app/src/main/java/ai/aishaai/data/agent/aisha/AishaToolLoop.kt`
  - `app/src/main/java/ai/aishaai/data/agent/aisha/AishaMcpHttpClient.kt`
  - `app/src/main/java/ai/aishaai/data/agent/aisha/AishaProviderRegistry.kt`
  - `app/src/main/java/ai/aishaai/data/agent/aisha/AishaChatStore.kt`
  - `app/src/main/java/ai/aishaai/data/agent/aisha/AishaEnginePreferences.kt`
- **Modify:**
  - `app/src/main/java/ai/aishaai/domain/model/Models.kt` (add `AgentKind.AISHA` or engine-routing flag)
  - `app/src/main/java/ai/aishaai/ui/chat/ChatViewModel.kt` (wire `aishaEngineBackend`, `backendOf()`, model picker routing for OpenRouter/free models without AGY hub or OpenCode)
  - `app/src/main/java/ai/aishaai/ui/routing/SmartRoutingSettingsPage.kt` & `SettingsDialog.kt` (provider API key & custom base URL settings)

---

## 4. Comparison with Side Project `ai.aisha.code` (`AgentClient`)

Inspected `/data/user/0/ai.antigem/files/home/projects/aisha-code/app/src/main/java/ai/aisha/code/core/agent/AgentClient.kt` (184 lines) and `core/mcp/{McpHttpServer,McpProtocol,McpService}.kt`:
- **Reusable:**
  - OpenAI `/chat/completions` JSON request structure (`model`, `messages`, `tool_choice: "auto"`, `tools` array). `[READ-FROM-CODE]`
  - `<server>__<tool>` function naming and `split("__", limit = 2)` dispatch. `[READ-FROM-CODE]`
  - History mutation pattern keeping assistant `tool_calls` + `role: "tool"` + `tool_call_id` messages in order. `[READ-FROM-CODE]`
  - `AgentEvent` (`ToolStarted` / `ToolFinished`) and `MAX_ROUNDS` loop guard (`8` in `AgentClient`). `[READ-FROM-CODE]`
- **Gaps Requiring New Code in `AishaEngineBackend`:**
  - `AgentClient` is **non-streaming** (`response.body?.string()`), has **no SSE delta parser**, **no cancellation**, **no `X-Device-Id` auth** on MCP calls, **no `429`/timeout fallback rotation**, **no per-model capability flags**, and **no approval/checkpoint/memory integration**. `[READ-FROM-CODE]`

---

## 5. Risks & Smallest MVP

### Key Risks
1. **Free-Model Tool-Calling Quality:** Free/small models frequently emit invalid JSON arguments, omit required parameters, or loop on tool calls. *Mitigation:* JSON repair/validation + strict `MAX_ROUNDS` + `supportsTools` capability flag. `[GUESS]`
2. **Rate Limits (`429`) & Latency:** Free tiers (OpenRouter `:free`, Google AI Studio free tier) enforce strict RPM/RPD caps. *Mitigation:* `SmartRoutingPreferences.rotationChain` fallback with short backoff. `[GUESS]`
3. **Secrets Sent to Third-Party Providers:** Tool outputs (terminal env, `.env` files, git remotes) or `AgentMemory` blocks may contain tokens sent to external APIs. *Mitigation:* Warn clearly in UI, redact obvious secrets/keys before sending `[GUESS]`, and require approval for sensitive/write tools.
4. **Android Process & Network Limits:** Long multi-round tool loops can be throttled when the app is backgrounded on Android 14+. *Mitigation:* `OkHttp` timeouts + foreground/wake-lock awareness during active turns. `[GUESS]`

### Smallest MVP (1 Model, 5 Tools)
- **1 Model:** `deepseek/deepseek-v4.1-flash-1017` (or `nvidia/nemotron-3-ultra-550b-a55b:free`) via OpenRouter (`https://openrouter.ai/api/v1`) with SSE streaming and `supportsTools = true`. `[GUESS]`
- **5 Tools (via `127.0.0.1:8767` + `X-Device-Id`):**
  1. `terminal_list_sessions`
  2. `terminal_send_command` (approval-gated)
  3. `terminal_read_output`
  4. `notes_list`
  5. `notes_create` (or `notes_get`) `[READ-FROM-CODE]`

---

## 6. Gemini Helium / Hydrogen Model Names & Account Rotation

### Where Gemini Helium & Hydrogen Are Defined
- **Gemini Hydrogen:**
  - `app/src/main/java/ai/aishaai/domain/model/Models.kt:242` — doc comment referencing `"gemini-4-hydrogen"` family grouping. `[READ-FROM-CODE]`
  - `app/src/main/java/ai/aishaai/data/remote/services/AgyModelService.kt:115, 132, 202` — `"Gemini 4 Hydrogen"` display/family example (`512k` context limit, thinking levels). `[READ-FROM-CODE]`
  - `app/src/main/java/ai/aishaai/ui/chat/AgyChatControls.kt:135` — comment mentioning `Hydrogen: Low … Extra High`. `[READ-FROM-CODE]`
- **Helium (Proto Tier Enum, Not a Model ID):**
  - `app/src/main/proto/LanguageServerService.proto:3936-3937` (and `proto_generator/protos/LanguageServerService.proto:5355-5356`, `proto_generator/complete_local_grpc_definitions.proto:2410-2411`): `GDP_HELIUM = 3;`, `GOOGLE_ONE_HELIUM = 4;` inside the Antigravity tier/subscription proto enum. `[READ-FROM-CODE]`

### Where Account Rotation / Fallback Lives
- **AGY Account Switching (File-Swap, Manual):**
  - `app/src/main/java/ai/aishaai/data/remote/AgyAccounts.kt` — client for `/api/agy/accounts` (`save`, `switch`, `delete`, `clear`). `[READ-FROM-CODE]`
  - `agy_ide_bridge/pkg/handlers/agy_accounts.go` & `agy_accounts_watch_linux.go` (registered in `agy_ide_bridge/main.go:586-587`) — saves and swaps copies of AGY's login file in `~/.gemini/antigem-accounts/<email>.json` (not supported when AGY uses system keychain). `[READ-FROM-CODE]`
- **Model Fallback Rotation (OpenRouter / OpenCode Free Models):**
  - `app/src/main/java/ai/aishaai/data/routing/SmartRoutingPreferences.kt` — `DEFAULT_ROTATION_CHAIN`, `autoSwitchEnabled`, `hybridAutoMode`, `rotationChain`, per-chat overrides. `[READ-FROM-CODE]`
  - `app/src/main/java/ai/aishaai/ui/routing/SmartRoutingSettingsPage.kt` — UI for configuring the fallback rotation list. `[READ-FROM-CODE]`
  - `app/src/main/java/ai/aishaai/data/agent/opencode/OpenCodeChatBackend.kt:168` & `app/src/main/java/ai/aishaai/ui/chat/ChatViewModel.kt:110` — `onTurnErrorForFallback` hook for `429`/credit/model rotation. `[READ-FROM-CODE]`
