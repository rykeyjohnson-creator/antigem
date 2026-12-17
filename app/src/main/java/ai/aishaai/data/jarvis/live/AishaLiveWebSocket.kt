package ai.aishaai.data.jarvis.live

import android.os.SystemClock
import android.util.Base64
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * Full-duplex Gemini Live BidiGenerateContent WebSocket client using OkHttp + org.json,
 * ported from Aisha Round 15 (`GeminiLiveWebSocket.kt`) and wired with Aisha Code bridge tools.
 */
class AishaLiveWebSocket(
    private val apiKey: String,
    model: String,
    private val voiceName: String,
    private val systemPrompt: String,
    private val listener: Listener
) {
    interface Listener {
        fun onConnectionStateChanged(status: String)
        fun onAudioDataReceived(pcmData: ByteArray)
        fun onAssistantTextReceived(textChunk: String)
        fun onUserTextReceived(textChunk: String)
        fun onInterrupted()
        fun onTurnCompleted()
        fun onError(message: String, isFatal: Boolean = false, errorCode: String? = null)
        fun onToolCall(callId: String, name: String, args: JSONObject)
    }

    companion object {
        private const val TAG = "AishaLiveWebSocket"
        private const val RECONNECT_DELAY_MS = 500L

        private val sharedClient: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .readTimeout(0, TimeUnit.MILLISECONDS)
                .connectTimeout(5, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .pingInterval(120, TimeUnit.SECONDS)
                .build()
        }
    }

    private var activeModel: String = when {
        model.isBlank() -> AishaLiveConstants.DEFAULT_MODEL
        model == AishaLiveConstants.MODEL_3_1_FLASH_AGENT -> AishaLiveConstants.MODEL_3_1_FLASH
        else -> model
    }

    private var webSocket: WebSocket? = null
    private val isConnected = AtomicBoolean(false)
    private val isSetupComplete = AtomicBoolean(false)
    private val isManuallyStopped = AtomicBoolean(false)
    private var coroutineScope: CoroutineScope? = null

    private var sessionRenewalJob: Job? = null
    private var reconnectJob: Job? = null
    private val lastVideoFrameSentAt = AtomicLong(0L)

    var promptProvider: (() -> String)? = null

    fun isSessionReady(): Boolean = isConnected.get() && isSetupComplete.get()

    fun connect(scope: CoroutineScope) {
        coroutineScope = scope
        isManuallyStopped.set(false)
        initiateConnection()
    }

    private fun initiateConnection() {
        val cleanKey = apiKey.trim()
        if (cleanKey.isBlank()) {
            Log.e(TAG, "Gemini API Key is empty; aborting connection.")
            listener.onError(
                "Gemini API Key is missing. Please configure it in Jarvis settings.",
                isFatal = true,
                errorCode = "API_KEY_MISSING"
            )
            listener.onConnectionStateChanged("OFFLINE")
            return
        }

        listener.onConnectionStateChanged("CONNECTING...")

        try {
            // Keys starting with "AQ." must be passed via x-goog-api-key header; "AIza" keys use ?key=.
            val useHeaderAuth = cleanKey.startsWith("AQ.")
            val url = if (useHeaderAuth) {
                AishaLiveConstants.WS_BASE_URL
            } else {
                "${AishaLiveConstants.WS_BASE_URL}?key=$cleanKey"
            }

            val request = Request.Builder()
                .url(url)
                .apply { if (useHeaderAuth) header("x-goog-api-key", cleanKey) }
                .build()

            webSocket = sharedClient.newWebSocket(request, object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    Log.d(TAG, "WebSocket connected to Gemini Live ($activeModel); sending setup...")
                    isConnected.set(true)
                    isSetupComplete.set(false)
                    listener.onConnectionStateChanged("CONFIGURING...")
                    sendSetupMessage(webSocket)
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    handleIncomingMessage(text)
                }

                override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                    handleIncomingMessage(bytes.utf8())
                }

                override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                    Log.d(TAG, "WebSocket closing: $code / $reason")
                    webSocket.close(1000, null)
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    Log.d(TAG, "WebSocket closed: $code / $reason")
                    isConnected.set(false)
                    isSetupComplete.set(false)
                    stopTimers()

                    if (isApiKeyMessage(reason)) {
                        listener.onError(
                            "Invalid API Key: Google rejected the key. Please verify your Gemini API key in Settings.",
                            isFatal = true,
                            errorCode = "API_KEY_INVALID"
                        )
                        listener.onConnectionStateChanged("ERROR • INVALID KEY")
                        return
                    }

                    if (isQuotaMessage(reason)) {
                        listener.onConnectionStateChanged("COOLDOWN • RETRYING")
                        scheduleReconnect()
                        return
                    }

                    if (code == 1008) {
                        val isModelError = reason.contains("BidiGenerateContent", ignoreCase = true) ||
                            reason.contains("not found", ignoreCase = true) ||
                            reason.contains("not supported", ignoreCase = true) ||
                            activeModel == AishaLiveConstants.MODEL_3_1_FLASH
                        if (isModelError && activeModel != AishaLiveConstants.MODEL_3_8_LIVE) {
                            Log.w(TAG, "Model $activeModel rejected ($reason); falling back to ${AishaLiveConstants.MODEL_3_8_LIVE}")
                            activeModel = AishaLiveConstants.MODEL_3_8_LIVE
                            listener.onConnectionStateChanged("RECONNECTING...")
                            scheduleReconnect()
                            return
                        }
                        listener.onError(
                            "Gemini setup was rejected: $reason",
                            isFatal = true,
                            errorCode = "SETUP_REJECTED"
                        )
                        listener.onConnectionStateChanged("OFFLINE")
                    } else if (!isManuallyStopped.get()) {
                        listener.onConnectionStateChanged("RECONNECTING...")
                        scheduleReconnect()
                    } else {
                        listener.onConnectionStateChanged("OFFLINE")
                    }
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    val code = response?.code ?: 0
                    val responseBody = runCatching { response?.body?.string() }.getOrNull()
                    val errorMsg = t.message ?: "WebSocket connection failure"
                    Log.e(TAG, "WebSocket failure: code=$code, error=$errorMsg", t)
                    isConnected.set(false)
                    isSetupComplete.set(false)
                    stopTimers()

                    val isApiKeyError = code == 400 || code == 401 || code == 403 ||
                        errorMsg.contains("400") || errorMsg.contains("401") || errorMsg.contains("403") ||
                        isApiKeyMessage(errorMsg) || isApiKeyMessage(responseBody.orEmpty())

                    val isQuotaError = code == 429 ||
                        errorMsg.contains("429") ||
                        isQuotaMessage(errorMsg) || isQuotaMessage(responseBody.orEmpty())

                    if (isApiKeyError) {
                        listener.onError(
                            "Invalid API Key: Google rejected the key. Please verify your Gemini API key in Settings.",
                            isFatal = true,
                            errorCode = "API_KEY_INVALID"
                        )
                        listener.onConnectionStateChanged("ERROR • INVALID KEY")
                        return
                    }

                    if (isQuotaError) {
                        listener.onConnectionStateChanged("COOLDOWN • RETRYING")
                        scheduleReconnect()
                        return
                    }

                    if (!isManuallyStopped.get()) {
                        listener.onError(
                            "Connection lost: $errorMsg. Retrying...",
                            isFatal = false,
                            errorCode = "CONNECTION_ERROR"
                        )
                        listener.onConnectionStateChanged("RECONNECTING...")
                        scheduleReconnect()
                    } else {
                        listener.onConnectionStateChanged("OFFLINE")
                    }
                }
            })
        } catch (e: Exception) {
            Log.e(TAG, "Error initiating WebSocket connection: ${e.message}", e)
            listener.onError(
                "Connection failed: ${e.message}",
                isFatal = true,
                errorCode = "CONNECTION_FAILED"
            )
            listener.onConnectionStateChanged("OFFLINE")
        }
    }

    private fun isApiKeyMessage(text: String): Boolean =
        text.contains("API_KEY_INVALID", ignoreCase = true) ||
            text.contains("API key not valid", ignoreCase = true) ||
            text.contains("API key", ignoreCase = true) ||
            text.contains("key invalid", ignoreCase = true)

    private fun isQuotaMessage(text: String): Boolean =
        text.contains("RESOURCE_EXHAUSTED", ignoreCase = true) ||
            text.contains("quota", ignoreCase = true)

    private fun sendSetupMessage(ws: WebSocket) {
        val effectivePrompt = promptProvider?.invoke()?.takeIf { it.isNotBlank() } ?: systemPrompt
        val effectiveVoice = voiceName.ifBlank { AishaLiveConstants.DEFAULT_VOICE }

        val setup = JSONObject().apply {
            put("setup", JSONObject().apply {
                put("model", activeModel)
                put("system_instruction", JSONObject().apply {
                    put("parts", JSONArray().put(JSONObject().put("text", effectivePrompt)))
                })
                put("generation_config", JSONObject().apply {
                    put("response_modalities", JSONArray().put("AUDIO"))
                    put("speech_config", JSONObject().apply {
                        put("voice_config", JSONObject().apply {
                            put("prebuilt_voice_config", JSONObject().apply {
                                put("voice_name", effectiveVoice)
                            })
                        })
                    })
                    put("temperature", 0.6)
                    if (activeModel.contains("2.5")) {
                        put("thinking_config", JSONObject().apply {
                            put("thinking_budget", 0)
                        })
                    }
                })
                put("input_audio_transcription", JSONObject())
                put("output_audio_transcription", JSONObject())
                put("tools", JSONArray().put(JSONObject().apply {
                    put("functionDeclarations", buildAishaCodeFunctionDeclarations())
                }))
            })
        }

        Log.d(TAG, "Sending BidiSetup payload for model=$activeModel")
        ws.send(setup.toString())
    }

    private fun buildAishaCodeFunctionDeclarations(): JSONArray = JSONArray().apply {
        put(
            declareFunction(
                name = "run_coding_task",
                description = "Starts a background coding, debugging, build, test, or repository task in Aisha Code using one of the configured coding agents (Claude, Antigravity, OpenCode, Codex, or DeepSeek Harness).",
                properties = mapOf(
                    "goal" to prop("STRING", "Detailed description of the coding task or change to run."),
                    "agent" to prop("STRING", "Optional agent id: CLAUDE, AGY, OPENCODE, CODEX, or DSH."),
                    "project" to prop("STRING", "Optional project path or workspace name.")
                ),
                required = listOf("goal")
            )
        )
        put(
            declareFunction(
                name = "check_running_tasks",
                description = "Checks all active and recently completed Aisha Code coding tasks, including any tasks waiting for user approval or answers.",
                properties = emptyMap(),
                required = emptyList()
            )
        )
        put(
            declareFunction(
                name = "send_to_active_chat",
                description = "Sends a prompt or follow-up message directly into the currently open IDE chat on screen.",
                properties = mapOf(
                    "message" to prop("STRING", "Message text to send to the active chat.")
                ),
                required = listOf("message")
            )
        )
        put(
            declareFunction(
                name = "generate_voiceover",
                description = "Generates an expressive 2D studio character voiceover or dubbing clip using Aisha Code's Voice Studio engine.",
                properties = mapOf(
                    "text" to prop("STRING", "Spoken script or dialogue line for the voiceover."),
                    "voice_style" to prop("STRING", "Optional voice style or character preset name."),
                    "emotion" to prop("STRING", "Optional emotion tag such as happy, calm, dramatic, excited, or sad."),
                    "target_scene" to prop("STRING", "Optional 2D Studio scene or clip label.")
                ),
                required = listOf("text")
            )
        )
        put(
            declareFunction(
                name = "list_projects",
                description = "Lists available coding workspaces and projects inside Aisha Code.",
                properties = emptyMap(),
                required = emptyList()
            )
        )
        put(
            declareFunction(
                name = "open_app",
                description = "Opens an installed Android app by name (e.g. YouTube, WhatsApp, Chrome, Settings).",
                properties = mapOf(
                    "app_name" to prop("STRING", "Name of the app to launch.")
                ),
                required = listOf("app_name")
            )
        )
        put(
            declareFunction(
                name = "open_website",
                description = "Opens a website URL in the device browser.",
                properties = mapOf(
                    "url" to prop("STRING", "Website URL or domain name to open.")
                ),
                required = listOf("url")
            )
        )
        put(
            declareFunction(
                name = "open_settings_page",
                description = "Opens a specific Aisha Code settings section (e.g. AGY_VOICE, CLAUDE, OPENCODE, ANTIGRAVITY, CODEX, DSH, MCP, COMMANDS, THEMES, MAIN).",
                properties = mapOf(
                    "section" to prop("STRING", "SettingsSection enum name to navigate to.")
                ),
                required = listOf("section")
            )
        )
        put(
            declareFunction(
                name = "save_memory",
                description = "Saves an important user preference, personal detail, project fact, or standing instruction into persistent Jarvis memory.",
                properties = mapOf(
                    "note" to prop("STRING", "Concise memory note to store.")
                ),
                required = listOf("note")
            )
        )
        put(
            declareFunction(
                name = "list_mcp_tools",
                description = "Lists all built-in Aisha Code MCP servers (browser_mcp, terminal_mcp, android_automation_mcp, notes_mcp, theme_mcp, language_mcp, pet_mcp, mini_app_developer_mcp, custom_plugin_developer_mcp, google_flow_mcp, network_mcp) or lists the tools of one server.",
                properties = mapOf(
                    "server" to prop("STRING", "Optional MCP server name; omit to list all servers.")
                ),
                required = emptyList()
            )
        )
        put(
            declareFunction(
                name = "call_mcp_tool",
                description = "Executes a tool on any built-in Aisha Code MCP server (Browser, Terminal, Android Automation, Notes, Themes, Languages, Pet, Mini Apps, Plugins, Network).",
                properties = mapOf(
                    "server" to prop("STRING", "Target MCP server name."),
                    "tool" to prop("STRING", "Tool name on that MCP server."),
                    "arguments" to prop("STRING", "Optional JSON object string with tool arguments.")
                ),
                required = listOf("server", "tool")
            )
        )
        put(
            declareFunction(
                name = "call_jarvis_tool",
                description = "Calls any internal jarvis_mcp app/IDE/GitHub/settings/usage/timer/team tool directly by name.",
                properties = mapOf(
                    "tool" to prop("STRING", "jarvis_* tool name (e.g. jarvis_get_health, jarvis_get_usage, jarvis_set_setting)."),
                    "arguments" to prop("STRING", "Optional JSON object string with tool arguments.")
                ),
                required = listOf("tool")
            )
        )
    }

    private fun declareFunction(
        name: String,
        description: String,
        properties: Map<String, JSONObject>,
        required: List<String>
    ): JSONObject = JSONObject().apply {
        put("name", name)
        put("description", description)
        put("parameters", JSONObject().apply {
            put("type", "OBJECT")
            put("properties", JSONObject().apply {
                properties.forEach { (key, value) -> put(key, value) }
            })
            if (required.isNotEmpty()) {
                put("required", JSONArray().apply { required.forEach { put(it) } })
            }
        })
    }

    private fun prop(type: String, description: String): JSONObject = JSONObject().apply {
        put("type", type)
        put("description", description)
    }

    private fun handleIncomingMessage(jsonText: String) {
        try {
            val json = JSONObject(jsonText)

            if (json.has("error")) {
                val errObj = json.optJSONObject("error")
                val errMsg = errObj?.optString("message", "") ?: json.optString("error", "Unknown error")
                val errCode = errObj?.optInt("code", 0) ?: 0
                Log.e(TAG, "Server returned error: code=$errCode, message=$errMsg")
                val isApiKey = isApiKeyMessage(errMsg) || errCode == 400 || errCode == 403
                val isQuota = isQuotaMessage(errMsg) || errCode == 429
                when {
                    isApiKey -> {
                        listener.onError("Invalid API Key: $errMsg", isFatal = true, errorCode = "API_KEY_INVALID")
                        listener.onConnectionStateChanged("ERROR • INVALID KEY")
                    }
                    isQuota -> {
                        listener.onError("API Quota Exceeded: $errMsg", isFatal = true, errorCode = "QUOTA_EXCEEDED")
                        listener.onConnectionStateChanged("ERROR • QUOTA EXCEEDED")
                    }
                    else -> {
                        listener.onError("Gemini Error ($errCode): $errMsg", isFatal = false)
                    }
                }
                return
            }

            if (json.has("setupComplete")) {
                Log.i(TAG, "Server acknowledged setup: setupComplete received. Session is LIVE.")
                if (!isSetupComplete.getAndSet(true)) {
                    listener.onConnectionStateChanged("LIVE")
                    startSessionRenewal()
                }
                return
            }

            if (!isSetupComplete.get() && (json.has("serverContent") || json.has("toolCall"))) {
                isSetupComplete.set(true)
                listener.onConnectionStateChanged("LIVE")
                startSessionRenewal()
            }

            val topToolCall = json.optJSONObject("toolCall")
            if (topToolCall != null) {
                dispatchFunctionCalls(topToolCall.optJSONArray("functionCalls"))
                return
            }

            val serverContent = json.optJSONObject("serverContent") ?: return

            serverContent.optJSONObject("toolCall")?.let { scToolCall ->
                dispatchFunctionCalls(scToolCall.optJSONArray("functionCalls"))
            }

            extractTranscriptionText(serverContent.optJSONObject("inputTranscription"))?.takeIf { it.isNotBlank() }?.let {
                listener.onUserTextReceived(it.trim())
            }

            var hasOutputTranscriptionText = false
            extractTranscriptionText(serverContent.optJSONObject("outputTranscription"))?.takeIf { it.isNotEmpty() }?.let {
                hasOutputTranscriptionText = true
                listener.onAssistantTextReceived(it)
            }

            if (serverContent.optBoolean("interrupted", false)) {
                Log.d(TAG, "Server signaled turn interrupted")
                listener.onInterrupted()
            }

            val modelTurn = serverContent.optJSONObject("modelTurn")
            if (modelTurn != null) {
                val parts = modelTurn.optJSONArray("parts")
                if (parts != null) {
                    for (i in 0 until parts.length()) {
                        val part = parts.optJSONObject(i) ?: continue
                        if (part.optBoolean("thought", false)) continue

                        val text = part.optString("text", "")
                        if (text.isNotEmpty() && !isThinkingLeak(text) && !hasOutputTranscriptionText) {
                            listener.onAssistantTextReceived(text)
                        }

                        val inlineData = part.optJSONObject("inlineData")
                        if (inlineData != null) {
                            val base64Data = inlineData.optString("data", "")
                            if (base64Data.length > 8) {
                                val pcmBytes = Base64.decode(base64Data, Base64.DEFAULT)
                                if (pcmBytes.size >= 16) {
                                    val validLen = pcmBytes.size and 1.inv()
                                    val aligned = if (validLen == pcmBytes.size) pcmBytes else pcmBytes.copyOf(validLen)
                                    listener.onAudioDataReceived(aligned)
                                }
                            }
                        }
                    }
                }
            }

            val isTurnDone = serverContent.optBoolean("turnComplete", false) ||
                serverContent.optBoolean("generationComplete", false) ||
                serverContent.optBoolean("endOfTurn", false)
            if (isTurnDone) {
                listener.onTurnCompleted()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing incoming server JSON: ${e.message}", e)
        }
    }

    private fun dispatchFunctionCalls(functionCalls: JSONArray?) {
        if (functionCalls == null) return
        for (i in 0 until functionCalls.length()) {
            val call = functionCalls.optJSONObject(i) ?: continue
            val name = call.optString("name", "")
            val id = call.optString("id", "")
            val args = call.optJSONObject("args") ?: JSONObject()
            if (name.isNotEmpty()) {
                Log.i(TAG, "Gemini invoked toolCall: $name (id=$id)")
                listener.onToolCall(id, name, args)
            }
        }
    }

    private fun extractTranscriptionText(obj: JSONObject?): String? {
        if (obj == null) return null
        val direct = obj.optString("text", "")
        if (direct.isNotEmpty()) return direct
        val parts = obj.optJSONArray("parts") ?: return null
        val sb = StringBuilder()
        for (p in 0 until parts.length()) {
            sb.append(parts.optJSONObject(p)?.optString("text", "") ?: "")
        }
        return sb.toString()
    }

    private fun isThinkingLeak(text: String): Boolean {
        if (!text.startsWith("**")) return false
        return text.contains("thinking", ignoreCase = true) ||
            text.contains("crafting", ignoreCase = true) ||
            text.contains("formulating", ignoreCase = true) ||
            text.contains("acknowledge", ignoreCase = true) ||
            text.contains("inquire", ignoreCase = true) ||
            text.contains("greeting", ignoreCase = true)
    }

    fun sendToolResponse(callId: String, functionName: String, result: JSONObject) {
        try {
            val msg = JSONObject().apply {
                put("tool_response", JSONObject().apply {
                    put("function_responses", JSONArray().put(JSONObject().apply {
                        put("id", callId)
                        put("name", functionName)
                        put("response", result)
                    }))
                })
            }
            webSocket?.send(msg.toString())
        } catch (e: Exception) {
            Log.e(TAG, "sendToolResponse failed: ${e.message}", e)
        }
    }

    fun sendAudioChunk(pcm16k: ByteArray) {
        if (!isConnected.get() || !isSetupComplete.get() || pcm16k.isEmpty()) return
        try {
            val base64Audio = Base64.encodeToString(pcm16k, Base64.NO_WRAP)
            val json = "{\"realtimeInput\":{\"audio\":{\"mimeType\":\"audio/pcm;rate=16000\",\"data\":\"$base64Audio\"}}}"
            webSocket?.send(json)
        } catch (e: Exception) {
            Log.e(TAG, "Error sending audio chunk: ${e.message}")
        }
    }

    fun sendMediaChunk(jpegBytes: ByteArray) {
        if (!isConnected.get() || !isSetupComplete.get() || jpegBytes.isEmpty()) return
        val now = SystemClock.elapsedRealtime()
        while (true) {
            val previous = lastVideoFrameSentAt.get()
            if (now - previous < 1000L) return
            if (lastVideoFrameSentAt.compareAndSet(previous, now)) break
        }
        try {
            val base64Image = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
            val json = "{\"realtimeInput\":{\"video\":{\"mimeType\":\"image/jpeg\",\"data\":\"$base64Image\"}}}"
            webSocket?.send(json)
        } catch (e: Exception) {
            Log.e(TAG, "Error sending media chunk: ${e.message}")
        }
    }

    fun sendClientContent(text: String) {
        if (!isConnected.get() || !isSetupComplete.get() || text.isBlank()) return
        try {
            val msg = JSONObject().apply {
                put("client_content", JSONObject().apply {
                    put("turns", JSONArray().put(JSONObject().apply {
                        put("role", "user")
                        put("parts", JSONArray().put(JSONObject().apply {
                            put("text", text)
                        }))
                    }))
                    put("turn_complete", true)
                })
            }
            webSocket?.send(msg.toString())
        } catch (e: Exception) {
            Log.e(TAG, "sendClientContent failed: ${e.message}", e)
        }
    }

    private fun startSessionRenewal() {
        sessionRenewalJob?.cancel()
        sessionRenewalJob = coroutineScope?.launch(Dispatchers.IO) {
            delay(AishaLiveConstants.SESSION_RENEWAL_MS)
            if (isActive && !isManuallyStopped.get()) {
                Log.d(TAG, "9-minute session threshold reached; renewing session...")
                webSocket?.close(1000, "Session renewal")
            }
        }
    }

    private fun scheduleReconnect() {
        reconnectJob?.cancel()
        reconnectJob = coroutineScope?.launch(Dispatchers.IO) {
            delay(RECONNECT_DELAY_MS)
            if (isActive && !isManuallyStopped.get()) {
                Log.d(TAG, "Attempting auto-reconnect...")
                initiateConnection()
            }
        }
    }

    private fun stopTimers() {
        sessionRenewalJob?.cancel()
        sessionRenewalJob = null
    }

    fun disconnect() {
        isManuallyStopped.set(true)
        stopTimers()
        reconnectJob?.cancel()
        reconnectJob = null
        isConnected.set(false)
        isSetupComplete.set(false)

        try {
            webSocket?.close(1000, "Client stopped session")
        } catch (e: Exception) {
            Log.e(TAG, "Error closing webSocket: ${e.message}")
        } finally {
            webSocket = null
        }
        listener.onConnectionStateChanged("OFFLINE")
    }
}
