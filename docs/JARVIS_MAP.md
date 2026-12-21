# Jarvis (Aisha) End-to-End Architecture Map

Every technical claim below is tagged `[READ-FROM-CODE]` (verified directly from source files in `/data/user/0/ai.antigem/files/home/projects/antigem`) or `[GUESS]` (inferred without direct code verification).

---

## 0. Dual-Mode Overview

Jarvis (user-facing name: **Aisha**) operates in two distinct runtime modes orchestrated by `JarvisController` (`app/src/main/java/ai/aishaai/data/jarvis/JarvisController.kt`):

1. **Classic Agent-Backed Mode:** Local STT → `JarvisController` (endpointing, local shortcuts, side-talk filtering) → hidden chat on a coding agent (`ClaudeChatBackend`, `AgyHubClient`, `OpenCodeChatBackend`, `CodexChatBackend`, or `DshChatBackend`) → `jarvis_mcp` HTTP/JSON-RPC tools on `127.0.0.1:8767/jarvis` → `JarvisVoice` TTS. `[READ-FROM-CODE]`
2. **Aisha Live Mode (`liveEnabled` + `liveApiKey`):** `AishaLiveController` (`app/src/main/java/ai/aishaai/data/jarvis/live/AishaLiveController.kt`) → full-duplex 16 kHz PCM audio over Gemini Live `BidiGenerateContent` WebSocket (`AishaLiveWebSocket`) → 12 Gemini `functionDeclarations` → 24 kHz PCM `AudioTrack` playback. `[READ-FROM-CODE]`

---

## 1. Wake Phrase Detection

### Lifecycle & Foreground Service
- `JarvisController.setHandsFree(true)` (`app/src/main/java/ai/aishaai/data/jarvis/JarvisController.kt`) starts `JarvisService` (`app/src/main/java/ai/aishaai/data/jarvis/JarvisService.kt`). `[READ-FROM-CODE]`
- `JarvisService.enterForeground()` starts a `FOREGROUND_SERVICE_TYPE_MICROPHONE` foreground service (API 30+) with notification channel `jarvis_hands_free` (ID `7712`, actions **Talk** / **Send** / **Stop**). `[READ-FROM-CODE]`
- `JarvisService.acquireWakeLock()` acquires a 6-hour `PARTIAL_WAKE_LOCK` (`"antigem:jarvis"`). `[READ-FROM-CODE]`
- `JarvisService.startMediaSession()` registers a `MediaSession` (`"JarvisHeadset"`) to capture headset/Bluetooth media button clicks (`onHeadsetClick()` debounces 380 ms and forwards click count to `JarvisController.onHeadsetClicks(n)`). `[READ-FROM-CODE]`

### Polling, Engine & Phrase Matching
- `JarvisController.pollLoop()` runs continuously and calls `pumpWake(speaking)`. Wake listening starts when `voiceAssistant`, `handsFree`, `hotword == "phrase"`, `!listening`, `!speaking`, and `hasMic()` are all true. `[READ-FROM-CODE]`
- **No dedicated offline neural wake-word model** (e.g., Porcupine/Snowboy) is used in Classic Mode. Instead, `JarvisController.wakeStt` is a separate `AndroidSpeechTranscriber` (`app/src/main/java/ai/aishaai/data/jarvis/AndroidSpeechTranscriber.kt`) wrapping Android's `SpeechRecognizer.createSpeechRecognizer(app)` with `EXTRA_PARTIAL_RESULTS = true`, continuously restarting `listen()` after each utterance or timeout. `[READ-FROM-CODE]`
- `JarvisController.startWake()` compiles `wakeRegex()` from `JarvisPreferences.wakePhrase` (default `"hey aisha"`, comma/pipe-separated) plus `nameAliases` for common mishearings of `"aisha"` and `"jarvis"` (e.g., `"jervis"`, `"jarvas"`), and optionally bare names when `wakeMatch == "name"`. `[READ-FROM-CODE]`
- When `onPartialText` or `onFinalText` matches `wakeRegex()`, `wakeHit = true` and `wakeChangedAt` is stamped. Once 1300 ms elapse after `wakeChangedAt`, `pumpWake()` stops `wakeStt`, extracts `rest` after the wake phrase, and either:
  - delivers `rest` immediately via `deliver(rest, Origin.WAKE)` if `rest.length > 2 && autoSend`, or
  - opens normal capture with `startListening(initial = rest, origin = Origin.WAKE)`. `[READ-FROM-CODE]`

---

## 2. Speech-to-Text (STT)

### Classic Mode (`SpeechTranscriber`)
`JarvisController.transcriber()` (`app/src/main/java/ai/aishaai/data/jarvis/JarvisController.kt`) selects a `SpeechTranscriber` (`app/src/main/java/ai/aishaai/data/audio/SpeechTranscriber.kt`) based on `JarvisPreferences.sttEngine` (`auto`, `claude`, `agy`, `android`):
- `"claude"` → `vm.claudeVoice` (`ClaudeVoiceTranscriber`, `app/src/main/java/ai/aishaai/data/agent/claude/ClaudeVoiceTranscriber.kt`): captures 16 kHz mono 16-bit PCM via `AudioRecord` (`MediaRecorder.AudioSource.MIC`) and streams over WebSocket (`client.openVoice(...)`) to the Claude bridge. `[READ-FROM-CODE]`
- `"agy"` → `vm.speechManager` (`AgyAudioTranscriptionManager`, `app/src/main/java/ai/aishaai/data/audio/AgyAudioTranscriptionManager.kt`): captures 16 kHz mono 16-bit PCM via `AudioRecord` in 3200-byte (100 ms) chunks and streams to AGY Hub (`StreamAudioTranscription`, `SendAudioChunk`, `EndAudioSession`). `[READ-FROM-CODE]`
- `"android"` (or `"auto"` for OpenCode/Codex/DSH, or after `sttFallback = true` on error in `onSttError`) → `androidStt` (`AndroidSpeechTranscriber`), using Android `SpeechRecognizer`. `[READ-FROM-CODE]`

### VAD, Endpointing & Phrase Commands
- `JarvisController.endpointLoop(origin)` polls every 100 ms using `JarvisController.VoiceDetector` (adaptive noise `floor`, `noise` variance, and decaying `peak` on `activeStt?.latestAmplitude?.value`) to update `lastLoudAt`. `[READ-FROM-CODE]`
- Capture ends via `finishListening()` or `cancelByPhrase()` when:
  1. **Send/Cancel Phrase Match:** `JarvisPhrases.match(text, history, expectingReply || origin == Origin.ASK)` (`app/src/main/java/ai/aishaai/data/jarvis/JarvisPhrases.kt`) matches a user-configured trailing send/cancel phrase after 450 ms of text stability (ignoring connectors like `"and send it"` or negations like `"don't send it"`, and requiring a 600 ms pause or punctuation for risky short phrases like `"send"` / `"do it"`). `[READ-FROM-CODE]`
  2. **Auto-Send Silence Timeout:** When `captureAuto && !holding`, `effectivePause()` computes the pause duration (`silenceMs`, extended `1.8x` in `"smart"` mode when ending with continuation words like `"and"`, `"the"`, `"because"`). `[READ-FROM-CODE]`
  3. **Hard Timeouts:** `NO_SPEECH_MS` (10 s), `followUpSeconds` (2–30 s), 90 s for `Origin.ASK`, or `maxListenSeconds` (15–300 s). `[READ-FROM-CODE]`

### Aisha Live Mode Audio & VAD
- `LiveAudioRecorder` (`app/src/main/java/ai/aishaai/data/jarvis/live/AishaLiveAudio.kt`) records 16 kHz mono PCM (`MediaRecorder.AudioSource.VOICE_COMMUNICATION`, 6400-byte / 200 ms chunks) with hardware `AcousticEchoCanceler`, `NoiseSuppressor`, and `AutomaticGainControl`, streaming base64 PCM chunks via `AishaLiveWebSocket.sendAudioChunk()`. `[READ-FROM-CODE]`
- `AishaLiveController` tracks `ambientNoiseFloor` and `SILENCE_TO_THINKING_MS = 750L`, while Gemini Live performs server-side ASR (`inputTranscription`) and turn detection. `[READ-FROM-CODE]`

---

## 3. LLM Call

### Classic Mode (Agent-Backed)
1. **Delivery & Local Filtering:** `JarvisController.deliver(text, origin)` strips any matched send phrase, resolves `pendingAsk` if waiting, applies `sideTalk` filtering (`off`, `smart`, `strict`) for `Origin.FOLLOWUP`, logs `"You"`, checks `handleLocalCommand()` (`JarvisPhrases.isShortcut()` for user-configured stop/bye/repeat/slower/faster/quiet/new_session shortcuts), and enqueues `Outgoing` into `outbox` (`Channel<Outgoing>(Channel.UNLIMITED)`). `[READ-FROM-CODE]`
2. **Queue & Interruption:** `JarvisController.sendLoop()` drains `outbox`. If `computeBusy()` is true, `busyBehavior` (`"interrupt"` or `"smart"` with `interruptPhrases`) either cancels the current turn via `stopChat()` or waits for completion before calling `sendToJarvis()`. `[READ-FROM-CODE]`
3. **Prompt Construction:** `JarvisController.sendToJarvis()` checks `rotationReason()` (`rotateIdleMinutes` / `rotateMaxMessages`), calls `ensureJarvisMcpReady(agent)`, and prepends a hidden block (`PromptExpansion.hidden(note) + m.text`):
   - First turn of a chat (or `JarvisSkill.version` mismatch): `JarvisSkill.bootPack(context)` (`app/src/main/java/ai/aishaai/data/jarvis/JarvisSkill.kt`), containing the full rules, persona/profile, memory note, live context, and complete `jarvis_mcp` tool catalog.
   - Subsequent turns: `JarvisSkill.preamble(context)` (plus updated `profileSection()` if settings changed, or `carryText` on rotation). `[READ-FROM-CODE]`
4. **Agent Dispatch:** `sendToJarvis()` routes to isolated per-agent Jarvis backends:
   - `AgentKind.CLAUDE` → `jarvisClaude` (`ClaudeChatBackend` + `ClaudeBridgeClient`) via `sendClaude()`
   - `AgentKind.AGY` → `hub` (`AgyHubClient.startCascade` / `sendUserPrompt` with `CASCADE_COMMANDS_AUTO_EXECUTION_EAGER`) via `sendAgy()`
   - `AgentKind.OPENCODE` → `jarvisOpenCode` (`OpenCodeChatBackend` + `OpenCodeBridgeClient`) via `sendOpenCode()`
   - `AgentKind.CODEX` → `jarvisCodex` (`CodexChatBackend` + `CodexBridgeClient`) via `sendCodex()`
   - `AgentKind.DSH` → `jarvisDsh` (`DshChatBackend` + `DshBridgeClient`) via `sendDsh()` `[READ-FROM-CODE]`
5. **Turn-End Fallback:** `JarvisController.onJarvisTurnEnded()` runs when `isBusy` transitions `true → false`. If the reply equals `JarvisSkill.MCP_MISSING`, it triggers `onMcpMissing()`. If the model did not call `jarvis_speak` during the turn, it reads `spokenForm(text)` aloud via `speakOut()`. `[READ-FROM-CODE]`

### Aisha Live Mode (Direct Gemini Live)
- `AishaLiveWebSocket` (`app/src/main/java/ai/aishaai/data/jarvis/live/AishaLiveWebSocket.kt`) connects via OkHttp WebSocket to `AishaLiveConstants.WS_BASE_URL` (`BidiGenerateContent`, authenticating with `?key=` or `x-goog-api-key` for `AQ.` keys). `[READ-FROM-CODE]`
- `sendSetupMessage()` sends `system_instruction` generated by `AishaLivePromptGenerator.generateSystemPrompt(...)` (`app/src/main/java/ai/aishaai/data/jarvis/live/AishaLivePromptGenerator.kt`) and `response_modalities: ["AUDIO"]`. Text input can also be sent via `sendClientContent()`. `[READ-FROM-CODE]`

---

## 4. Tool Loop

- **Classic Mode:** The coding agent runtime (Claude Code, AGY, OpenCode, Codex, or DSH) owns its own LLM tool-calling loop, invoking `jarvis_mcp` over HTTP JSON-RPC 2.0 on `http://127.0.0.1:<port>/jarvis`. `JarvisController` does not impose an in-app per-turn iteration limit; session length is bounded by `rotationReason()` (`rotateIdleMinutes`, `rotateMaxMessages`). `[READ-FROM-CODE]`
- **Aisha Live Mode:**
  - `AishaLiveWebSocket.buildAishaCodeFunctionDeclarations()` registers 12 Gemini `functionDeclarations`: `run_coding_task`, `check_running_tasks`, `send_to_active_chat`, `generate_voiceover`, `list_projects`, `open_app`, `open_website`, `open_settings_page`, `save_memory`, `list_mcp_tools`, `call_mcp_tool`, and `call_jarvis_tool`. `[READ-FROM-CODE]`
  - Incoming `toolCall.functionCalls` are parsed in `AishaLiveWebSocket.handleIncomingMessage()` / `dispatchFunctionCalls()`, invoking `Listener.onToolCall(callId, name, args)`. `[READ-FROM-CODE]`
  - `AishaLiveController` serializes tool execution under `toolMutex.withLock`, calls `hostCallbacks.onExecuteTool(name, args)` → `JarvisController.executeLiveTool(name, args)`, and returns the result via `webSocket?.sendToolResponse(callId, name, result)`. No explicit max-iteration counter is enforced in `AishaLiveController` or `AishaLiveWebSocket`. `[READ-FROM-CODE]`

---

## 5. Voice Approvals

- **Aggregation:** `JarvisController.pollLoop()` calls `collectPermissions()`, which calls `allPending()` across `JarvisTasks` backends, the active Jarvis chat backend, `opsClaude`, off-screen `JarvisDriver` text managers, and (only when `handsFree` is on) the on-screen chat. Pending items are wrapped as `JarvisController.Perm` and sent to `permQueue`. `[READ-FROM-CODE]`
- **Risk Classification:** `JarvisController.bashRisk(cmd)` and per-agent mappers (`claudePerms`, `openCodePerms`, `codexPerms`, `dshPerms`, `agyRisk`) classify each request as `Risk.READ`, `Risk.NORMAL`, or `Risk.RISKY` (e.g., `rm `, `sudo`, `git push`, `git reset --hard`, `chmod -R`, `curl|sh`). Jarvis's own tools (`isJarvisTool`) are auto-approved. `[READ-FROM-CODE]`
- **Policy & Lock-Screen Guard:** `JarvisController.permissionLoop()` auto-approves according to `JarvisPreferences.permissionPolicy` (`auto_all`, `auto_except_risky`, `auto_readonly`) unless `(source == "jarvis" || source == "ops") && phoneLocked()`. Non-risky task approvals owned by a text manager or under `taskApprovals == "jarvis" && eventRouting == "model"` are posted as `task_approval` events to `JarvisEvents`. Otherwise, if `!userPresent()` (screen off or locked), `waitForUnlock(p)` defers the prompt until unlock. `[READ-FROM-CODE]`
- **Voice Prompt & Parsing:** `permissionLoop()` pauses media via `JarvisVoice.holdMedia(true)`, speaks the prompt via `ask(question)`, re-checks `userPresent()`, and parses the spoken answer with `JarvisYesNo.parse(answer, risky)` (`app/src/main/java/ai/aishaai/data/jarvis/JarvisYesNo.kt`):
  - Any `noWords` match (`no`, `not`, `never`, `wait`, `stop`, `cancel`, `maybe`, etc.) → `Decision.NO` (`p.reject(...)`).
  - `risky == true` requires the exact normalized core phrase `RISKY_PHRASE = "yes run it"` (a plain `"yes"` yields `UNCLEAR`).
  - `"approve all"` / `"approve everything"` → `Decision.YES_ALL` (approves current + all other non-risky pending items).
  - Short `strong` + `filler` phrases (≤ 6 words) → `Decision.YES` (`p.approve()`). `[READ-FROM-CODE]`

---

## 6. Tasks (Background, Event Bus & Timers)

- **Delegated Tasks (`JarvisTasks`):** `app/src/main/java/ai/aishaai/data/jarvis/JarvisTasks.kt` runs `jarvis_task_start` / `run_coding_task` jobs in dedicated off-screen agent chats with per-task backends (`claudeBackends`, `openCodeBackends`, `codexBackends`, `dshBackends`, or `AgyHubClient` cascade). `JarvisTasks.loop()` polls active tasks every 1500 ms via `check()`, updating `State` (`STARTING`, `RUNNING`, `NEEDS_APPROVAL`, `NEEDS_ANSWER`, `STALLED`, `DONE`, `FAILED`, `STOPPED`), detecting stalls after `stallMinutes`, and persisting up to `KEEP = 30` tasks in `SharedPreferences("jarvis_tasks")`. `[READ-FROM-CODE]`
- **Event Bus & Autopilot (`JarvisEvents`, `JarvisManagers`, `JarvisDriver`):**
  - `JarvisController.onTaskEvent(t, kind, detail)` either announces directly (`eventRouting != "model"`) or posts a `JarvisEvents.Event` to `JarvisEvents` (`app/src/main/java/ai/aishaai/data/jarvis/JarvisEvents.kt`). `[READ-FROM-CODE]`
  - `JarvisEvents.loop()` (1500 ms) batches queued events per manager (`JarvisManagers`, `app/src/main/java/ai/aishaai/data/jarvis/JarvisManagers.kt`) into a `<jarvis_events>` XML message (`JarvisEvents.format()`) once the manager is idle, stops managers that invoke sleep/wait polling loops (`isWaitTool()`), and sends autopilot nudges for unfinished missions. `[READ-FROM-CODE]`
  - `JarvisDriver` (`app/src/main/java/ai/aishaai/data/jarvis/JarvisDriver.kt`) manages off-screen backends for Jarvis text command-center chats. `[READ-FROM-CODE]`
- **Timers:** `JarvisController.addTimer(seconds, label)` launches a coroutine `delay(seconds * 1000L)` that plays `cue(1)`, updates status, and speaks the timer alert via `speakOut()`. `[READ-FROM-CODE]`

---

## 7. Text-to-Speech (TTS)

- **Classic Mode (`JarvisVoice`):** `app/src/main/java/ai/aishaai/data/jarvis/JarvisVoice.kt`:
  - **Queue & Chunking:** `speak(text, wait)` strips markdown/code/URLs (`clean()`) and enqueues `Utterance` items into an unlimited `Channel<Utterance>`, played sequentially by `consumer` in ≤ 2500-char sentence chunks (`chunks()`). `[READ-FROM-CODE]`
  - **Engines (`playOne`):**
    1. `"voicestudio"` → `VoiceStudioClient.synthesizeBytes()` → `MediaPlayer` (`playBytes()`); **never** falls back to Android TTS.
    2. `"google_cloud"` → Google Cloud TTS REST (`https://texttospeech.googleapis.com/v1/text:synthesize`) → `MediaPlayer`; falls back to Android TTS on failure.
    3. `"openai"` → OpenAI-compatible `/audio/speech` (`tts-1`, MP3) → `MediaPlayer`; falls back to Android TTS on failure.
    4. Default / fallback → Android `TextToSpeech` (`speakAndroid()`, `QUEUE_FLUSH`, `UtteranceProgressListener`). `[READ-FROM-CODE]`
  - **Audio Focus & Interruption:** Requests `AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK` (or `AUDIOFOCUS_GAIN_TRANSIENT` via `holdMedia(true)` during voice approvals). `JarvisVoice.stop()` drains the queue, cancels the active coroutine, and stops `tts`/`player`. Classic mode pauses wake listening during TTS (`pumpWake` requires `!speaking`); interruption occurs via mic button, headset click (`onMicPressed` → `silence()`), or `jarvis_stop_all`. `[READ-FROM-CODE]`
- **Aisha Live Mode (`LiveAudioPlayer`):** Streams 24 kHz mono PCM from Gemini Live to an Android `AudioTrack` (`app/src/main/java/ai/aishaai/data/jarvis/live/AishaLiveAudio.kt`). Supports headset voice barge-in (`HEADSET_BARGE_IN_THRESHOLD = 0.25f` for 4 frames → `interruptPlayback()`) and server `interrupted` signals (`AishaLiveController.kt`). `[READ-FROM-CODE]`

---

## 8. `jarvis_mcp` Wiring on Port 8767

- **Embedded HTTP Server:** `AndroidLocalBridgeServer` (`app/src/main/java/ai/aishaai/data/remote/AndroidLocalBridgeServer.kt`) binds a `ServerSocket` on `127.0.0.1` at `DEFAULT_PORT = BuildConfig.BROWSER_MCP_PORT`, which is **`8767`** in release (`ai.aishaai`) and **`8768`** in debug (`ai.aishacd`) (`app/build.gradle.kts`). If busy, it probes up to +5 ports or binds `0`. `[READ-FROM-CODE]`
- **Auth & Transport:** Non-`OPTIONS` requests require `X-Device-Id` matching `LocalServerAuth.matches(ctx, ...)`. Requests to `/jarvis` route to `handleMcpHttp(McpEndpoint.JARVIS, method, body, out, headers["mcp-session-id"])`:
  - **POST-only JSON-RPC 2.0:** Single requests and batch arrays are supported; notifications without `id` return `202 Accepted`. `GET` (SSE) is not offered and returns `405 Method Not Allowed`.
  - **Session Tracking:** `initialize` generates a UUID `Mcp-Session-Id` header. `withJarvisSession()` injects `_mcp_session` into `tools/call` arguments so `JarvisManagers.resolveCaller()` identifies which Jarvis chat is calling. `[READ-FROM-CODE]`
- **Tool Registration & Dispatch:**
  - `getMcpToolsList(McpEndpoint.JARVIS)` returns `JarvisMcp.tools()` (`app/src/main/java/ai/aishaai/data/jarvis/JarvisMcp.kt`). `[READ-FROM-CODE]`
  - `JarvisMcp.tools()` currently registers **71** tools (`put(tool(...))` count = 71): 69 `jarvis_*` tools (including `jarvis_mcp_list_tools` and `jarvis_mcp_call`, which proxy in-process to all other built-in MCP servers via `AndroidLocalBridgeServer.callMcpAsJarvis()`) plus 2 `voicestudio_*` tools (`voicestudio_list_voices`, `voicestudio_generate_voiceover`). `[READ-FROM-CODE]`
  - **Dispatch caveat:** `AndroidLocalBridgeServer.executeMcpToolCall()` only routes `toolName.startsWith("jarvis_")` to `JarvisMcp.call(...)`; `voicestudio_*` tools are listed in `JarvisMcp.tools()` and implemented in `JarvisMcp.call()`, but do not have a `voicestudio_` prefix branch in `executeMcpToolCall()`. `[READ-FROM-CODE]`
- **Auto-Registration:** `JarvisController.ensureJarvisMcpReady(agent)` starts `AndroidLocalBridgeServer` and registers `http://127.0.0.1:<DEFAULT_PORT>/jarvis` (with `X-Device-Id`) as `"jarvis_mcp"` for `AGY`, `OPENCODE`, `CODEX`, `CLAUDE` (plus `allow mcp__jarvis_mcp`), or `DSH` (`transport = "streamable-http"`). `[READ-FROM-CODE]`

---

## 9. How Teams and Jarvis Message Each Other

- **Jarvis → Teams (One-Way Bridge):** `JarvisTeams` (`app/src/main/java/ai/aishaai/data/teams/JarvisTeams.kt`) bridges Jarvis to `TeamCore`, `TaskEngine`, `ChatEngine`, and `TeamNeeds` via three `jarvis_mcp` tools (`JarvisMcp.kt`):
  - `jarvis_teams` → `JarvisTeams.overview()`: reads `TeamCore.members`, `TeamCore.teams`, open `TeamCore.db.tasks()`, and `TeamNeeds.items`. `[READ-FROM-CODE]`
  - `jarvis_teams_send` → `JarvisTeams.send(to, text, asTask, title)`: creates a Teams task (`TaskEngine.create`), posts in a team chat (`ChatEngine.postUser`), or sends a member DM (`TeamCore.dm`). `[READ-FROM-CODE]`
  - `jarvis_teams_answer` → `JarvisTeams.answer(id, action, text)`: resolves a `TeamNeeds` item (`TeamNeeds.answer`). `[READ-FROM-CODE]`
- **Teams → Jarvis:** Teams does **not** push events, callbacks, or messages back to `JarvisController` or `JarvisEvents` (`JarvisTeams.kt` doc comment: *"Only when the user asks Jarvis; nothing runs by itself"*). Teams' own MCP server (`TeamMcp` at `/team`, `/team/s/<token>`, `/team/admin` in `app/src/main/java/ai/aishaai/data/teams/mcp/TeamMcp.kt`) is separate from `/jarvis`. Teams only reuses `JarvisText.reply` for reply formatting (`app/src/main/java/ai/aishaai/data/teams/run/FinalText.kt`) and provides `team_admin_jarvis_teams` / `team_admin_jarvis_send` in `TeamAdminTools.kt` for debug testing. `[READ-FROM-CODE]`

---

## NOT COVERED / UNKNOWN

The following areas were **not** read in full during this audit and remain unverified from source:

- **UI Layer (`app/src/main/java/ai/aishaai/ui/jarvis/*`):** `JarvisAvatarUi.kt`, `JarvisBot.kt`, `JarvisCommandCenter.kt`, `JarvisFloating.kt`, `JarvisOverlay.kt`, `JarvisPanel.kt`, `JarvisQuickSettings.kt`, `JarvisSettingsScreen.kt` (beyond a targeted grep in `JarvisSettingsScreen.kt` and `JarvisCommandCenter.kt`).
- **Remaining Jarvis Data Files:** `JarvisAppGuide.kt`, `JarvisAvatar.kt`, `JarvisLauncher.kt`, `JarvisManagers.kt` (full body), `JarvisPreferences.kt` (full body), `JarvisSkill.kt` (full body), `JarvisTalkActivity.kt`, `JarvisText.kt`, `JarvisTileService.kt`, `AishaLiveConstants.kt`, `AishaLivePromptGenerator.kt` (full body), `LiveHeadsetRouter` / `LiveAudioPlayer` / `LiveAudioRecorder` bodies in `AishaLiveAudio.kt`.
- **External / Bridge Agent Tool-Calling Loops:** The internal tool-calling loop implementations inside `ClaudeChatBackend`, `ClaudeVoiceTranscriber`, `AgyAudioTranscriptionManager`, `OpenCodeChatBackend`, `CodexChatBackend`, `DshChatBackend`, `AgyHubClient`, and the Go `agy_ide_bridge` daemon.
- **Google Cloud / OpenAI / VoiceStudio TTS HTTP Implementations:** Lines 201–505 of `JarvisVoice.kt` (only lines 1–200 were read directly; the engine branches in `playOne` at lines 168–179 were read directly, while `playOnline`, `speakAndroid`, `requestFocus`, and `holdMedia` bodies were summarized by the research subagent).
- **Non-Jarvis `JarvisMcp` Dispatch Cases:** Lines 471–1986 of `JarvisMcp.kt` (individual tool handler implementations beyond `tools()` and the top of `call()`).
- **Unit Tests:** `app/src/test/java/ai/aishaai/data/jarvis/*` and `app/src/test/java/ai/aishaai/data/teams/*`.
