package ai.aishaai.data.jarvis.live

import android.annotation.SuppressLint
import android.content.Context
import android.os.PowerManager
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Orchestrates Aisha's 24x7 Gemini Live real-time audio session inside Aisha Code,
 * bridging [LiveAudioRecorder], [LiveAudioPlayer], [LiveHeadsetRouter], and [AishaLiveWebSocket]
 * without coupling directly to UI or specific IDE backends.
 */
object AishaLiveController {
    private const val TAG = "AishaLiveController"
    private const val ECHO_DECAY_GUARD_MS = 150L
    private const val HEADSET_BARGE_IN_THRESHOLD = 0.25f
    private const val HEADSET_BARGE_IN_FRAMES = 4
    private const val PRE_CONNECT_MAX_CHUNKS = 60
    private const val SILENCE_TO_THINKING_MS = 750L

    enum class LivePhase { OFF, CONNECTING, LIVE, LISTENING, THINKING, SPEAKING, ERROR }

    data class PromptSnapshot(
        val apiKey: String = AishaLiveConstants.RELEASE_API_KEY,
        val model: String = AishaLiveConstants.DEFAULT_MODEL,
        val voice: String = AishaLiveConstants.DEFAULT_VOICE,
        val language: String = AishaLiveConstants.DEFAULT_LANGUAGE,
        val personality: String = AishaLiveConstants.PERSONALITY_ASSISTANT,
        val userName: String = "",
        val memory: String = "",
        val aboutUser: String = "",
        val agentsSummary: String = "",
        val voiceStudioReady: Boolean = false
    )

    interface HostCallbacks {
        fun onLog(who: String, text: String)
        fun onNotice(text: String, action: String? = null)
        suspend fun onExecuteTool(name: String, args: JSONObject): JSONObject
        fun onPromptData(): PromptSnapshot
    }

    @Volatile
    var hostCallbacks: HostCallbacks? = null

    private val _livePhase = MutableStateFlow(LivePhase.OFF)
    val livePhase: StateFlow<LivePhase> = _livePhase.asStateFlow()

    private val _connectionLabel = MutableStateFlow("OFFLINE")
    val connectionLabel: StateFlow<String> = _connectionLabel.asStateFlow()

    private val _userTranscript = MutableStateFlow("")
    val userTranscript: StateFlow<String> = _userTranscript.asStateFlow()

    private val _assistantTranscript = MutableStateFlow("")
    val assistantTranscript: StateFlow<String> = _assistantTranscript.asStateFlow()

    private val _level = MutableStateFlow(0f)
    val level: StateFlow<Float> = _level.asStateFlow()

    private val _muted = MutableStateFlow(false)
    val muted: StateFlow<Boolean> = _muted.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    private val sessionActive = AtomicBoolean(false)
    val isActive: Boolean get() = sessionActive.get()

    private var activeScope: CoroutineScope? = null
    private var audioRecorder: LiveAudioRecorder? = null
    private var audioPlayer: LiveAudioPlayer? = null
    private var headsetRouter: LiveHeadsetRouter? = null
    private var webSocket: AishaLiveWebSocket? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var silenceMonitorJob: Job? = null

    private val toolMutex = Mutex()
    private val preConnectAudioQueue = ConcurrentLinkedQueue<ByteArray>()
    private val pendingTaskEvents = ConcurrentLinkedQueue<String>()

    private val turnLock = Any()
    private val currentUserTurn = StringBuilder()
    private val currentAssistantTurn = StringBuilder()

    @Volatile private var lastPlaybackEndTime = 0L
    @Volatile private var lastUserSpeechTime = 0L
    @Volatile private var consecutiveVoicedFrames = 0
    @Volatile private var userSpeakingActive = false
    @Volatile private var ambientNoiseFloor = 0.03f

    fun start(context: Context, scope: CoroutineScope, keep24x7: Boolean = false) {
        if (sessionActive.getAndSet(true)) return

        val appContext = context.applicationContext
        activeScope = scope
        _lastError.value = null
        _userTranscript.value = ""
        _assistantTranscript.value = ""
        _muted.value = false
        _level.value = 0f
        _livePhase.value = LivePhase.CONNECTING
        _connectionLabel.value = "CONNECTING..."
        preConnectAudioQueue.clear()
        pendingTaskEvents.clear()
        synchronized(turnLock) {
            currentUserTurn.clear()
            currentAssistantTurn.clear()
        }
        lastPlaybackEndTime = 0L
        lastUserSpeechTime = 0L
        consecutiveVoicedFrames = 0
        userSpeakingActive = false

        if (keep24x7) {
            acquireWakeLock(appContext)
        }

        headsetRouter = LiveHeadsetRouter(appContext).apply { start() }

        audioPlayer = LiveAudioPlayer(
            onPlaybackStateChanged = { isPlaying ->
                if (isPlaying) {
                    _livePhase.value = LivePhase.SPEAKING
                } else {
                    lastPlaybackEndTime = System.currentTimeMillis()
                    flushTurnLogs()
                    _level.value = 0f
                    if (sessionActive.get() && _livePhase.value != LivePhase.ERROR) {
                        _livePhase.value = LivePhase.LIVE
                    }
                }
            },
            onPlaybackAmplitude = { amp ->
                if (_livePhase.value == LivePhase.SPEAKING) {
                    _level.value = amp
                }
            }
        ).apply { start() }

        val recorder = LiveAudioRecorder { chunk, amplitude ->
            handleRecorderChunk(chunk, amplitude)
        }
        audioRecorder = recorder
        val micStarted = recorder.start(scope)
        if (!micStarted) {
            Log.e(TAG, "Microphone failed to initialize")
            _lastError.value = "Microphone unavailable or permission missing."
            _livePhase.value = LivePhase.ERROR
            _connectionLabel.value = "ERROR • MIC"
            hostCallbacks?.onNotice("Microphone could not start. Check audio permission.", "mic")
            stop()
            return
        }

        startSilenceMonitor(scope)

        val snapshot = hostCallbacks?.onPromptData() ?: PromptSnapshot()
        val systemPrompt = buildPrompt(snapshot)
        val socket = AishaLiveWebSocket(
            apiKey = snapshot.apiKey,
            model = snapshot.model,
            voiceName = snapshot.voice,
            systemPrompt = systemPrompt,
            listener = createSocketListener(scope)
        ).apply {
            promptProvider = {
                buildPrompt(hostCallbacks?.onPromptData() ?: snapshot)
            }
        }
        webSocket = socket
        socket.connect(scope)
    }

    fun stop() {
        sessionActive.set(false)
        silenceMonitorJob?.cancel()
        silenceMonitorJob = null

        runCatching { audioRecorder?.stop() }
        audioRecorder = null

        runCatching {
            audioPlayer?.flush()
            audioPlayer?.release()
        }
        audioPlayer = null

        runCatching { webSocket?.disconnect() }
        webSocket = null

        runCatching { headsetRouter?.stop() }
        headsetRouter = null

        releaseWakeLock()
        preConnectAudioQueue.clear()
        pendingTaskEvents.clear()
        flushTurnLogs()

        _muted.value = false
        _level.value = 0f
        _connectionLabel.value = "OFFLINE"
        _livePhase.value = LivePhase.OFF
    }

    fun toggleMute() {
        val next = !_muted.value
        _muted.value = next
        audioRecorder?.setMuted(next)
        if (next) {
            consecutiveVoicedFrames = 0
            userSpeakingActive = false
            if (_livePhase.value == LivePhase.LISTENING) {
                _livePhase.value = LivePhase.LIVE
            }
            _level.value = 0f
        }
    }

    fun interruptPlayback() {
        audioPlayer?.flush()
        synchronized(turnLock) {
            currentAssistantTurn.clear()
        }
        _assistantTranscript.value = ""
        _level.value = 0f
        lastPlaybackEndTime = System.currentTimeMillis()
        if (sessionActive.get() && _livePhase.value != LivePhase.ERROR) {
            _livePhase.value = LivePhase.LIVE
        }
    }

    fun sendText(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || !sessionActive.get()) return
        hostCallbacks?.onLog("You", trimmed)
        _userTranscript.value = trimmed
        if (webSocket?.isSessionReady() == true) {
            _livePhase.value = LivePhase.THINKING
            webSocket?.sendClientContent(trimmed)
        }
    }

    fun notifyTaskEvent(summary: String) {
        val trimmed = summary.trim()
        if (trimmed.isEmpty() || !sessionActive.get()) return
        val payload = "[TASK UPDATE] $trimmed"
        val ws = webSocket
        if (ws != null && ws.isSessionReady()) {
            ws.sendClientContent(payload)
        } else {
            while (pendingTaskEvents.size >= 10) pendingTaskEvents.poll()
            pendingTaskEvents.offer(payload)
        }
    }

    private fun buildPrompt(snapshot: PromptSnapshot): String =
        AishaLivePromptGenerator.generateSystemPrompt(
            personality = snapshot.personality,
            userName = snapshot.userName,
            language = snapshot.language,
            memoryContext = snapshot.memory,
            aboutUser = snapshot.aboutUser,
            activeAgentsSummary = snapshot.agentsSummary,
            voiceStudioReady = snapshot.voiceStudioReady
        )

    private fun handleRecorderChunk(chunk: ByteArray, amplitude: Float) {
        if (!sessionActive.get() || _muted.value || chunk.isEmpty()) return
        val now = System.currentTimeMillis()

        // 150ms acoustic echo decay guard after speaker playback ends
        if (now - lastPlaybackEndTime < ECHO_DECAY_GUARD_MS) {
            consecutiveVoicedFrames = 0
            return
        }

        val isSpeakerActive = (audioPlayer?.isPlaying() == true) || (_livePhase.value == LivePhase.SPEAKING)
        if (isSpeakerActive) {
            val hasHeadset = headsetRouter?.isHeadsetConnected() == true
            if (hasHeadset && amplitude > HEADSET_BARGE_IN_THRESHOLD) {
                consecutiveVoicedFrames++
                if (consecutiveVoicedFrames >= HEADSET_BARGE_IN_FRAMES) {
                    Log.i(TAG, "Headset voice barge-in triggered (amp=$amplitude)")
                    consecutiveVoicedFrames = 0
                    interruptPlayback()
                    _livePhase.value = LivePhase.LISTENING
                    lastUserSpeechTime = now
                    userSpeakingActive = true
                    streamOrBufferChunk(chunk)
                }
            } else {
                consecutiveVoicedFrames = 0
            }
            return
        }

        streamOrBufferChunk(chunk)

        if (amplitude < 0.10f) {
            ambientNoiseFloor = (ambientNoiseFloor * 0.97f + amplitude * 0.03f).coerceIn(0.015f, 0.10f)
        }
        val speechThreshold = maxOf(0.06f, ambientNoiseFloor * 2.2f)
        if (amplitude >= speechThreshold) {
            lastUserSpeechTime = now
            userSpeakingActive = true
            if (_livePhase.value == LivePhase.LIVE || _livePhase.value == LivePhase.CONNECTING) {
                _livePhase.value = LivePhase.LISTENING
            }
        }
        _level.value = amplitude
    }

    private fun streamOrBufferChunk(chunk: ByteArray) {
        val ws = webSocket
        if (ws != null && ws.isSessionReady()) {
            flushPreConnectAudio(ws)
            ws.sendAudioChunk(chunk)
        } else {
            while (preConnectAudioQueue.size >= PRE_CONNECT_MAX_CHUNKS) {
                preConnectAudioQueue.poll()
            }
            preConnectAudioQueue.offer(chunk.copyOf())
        }
    }

    private fun flushPreConnectAudio(ws: AishaLiveWebSocket) {
        while (!preConnectAudioQueue.isEmpty()) {
            val buffered = preConnectAudioQueue.poll() ?: break
            ws.sendAudioChunk(buffered)
        }
    }

    private fun flushPendingTaskEvents(ws: AishaLiveWebSocket) {
        while (!pendingTaskEvents.isEmpty()) {
            val event = pendingTaskEvents.poll() ?: break
            ws.sendClientContent(event)
        }
    }

    private fun startSilenceMonitor(scope: CoroutineScope) {
        silenceMonitorJob?.cancel()
        silenceMonitorJob = scope.launch(Dispatchers.Default) {
            while (isActive && sessionActive.get()) {
                delay(200)
                if (userSpeakingActive &&
                    _livePhase.value == LivePhase.LISTENING &&
                    System.currentTimeMillis() - lastUserSpeechTime >= SILENCE_TO_THINKING_MS
                ) {
                    userSpeakingActive = false
                    _livePhase.value = LivePhase.THINKING
                }
            }
        }
    }

    private fun createSocketListener(scope: CoroutineScope): AishaLiveWebSocket.Listener =
        object : AishaLiveWebSocket.Listener {
            override fun onConnectionStateChanged(status: String) {
                _connectionLabel.value = status
                if (!sessionActive.get()) return
                when {
                    status == "LIVE" -> {
                        _lastError.value = null
                        if (_livePhase.value != LivePhase.SPEAKING) {
                            _livePhase.value = LivePhase.LIVE
                        }
                        scope.launch(Dispatchers.IO) {
                            webSocket?.let { ws ->
                                flushPreConnectAudio(ws)
                                flushPendingTaskEvents(ws)
                            }
                        }
                    }
                    status.startsWith("ERROR") -> _livePhase.value = LivePhase.ERROR
                    status == "OFFLINE" -> if (!sessionActive.get()) _livePhase.value = LivePhase.OFF
                    else -> if (_livePhase.value == LivePhase.OFF) _livePhase.value = LivePhase.CONNECTING
                }
            }

            override fun onAudioDataReceived(pcmData: ByteArray) {
                if (!sessionActive.get()) return
                userSpeakingActive = false
                if (_livePhase.value != LivePhase.SPEAKING) {
                    _livePhase.value = LivePhase.SPEAKING
                }
                audioPlayer?.enqueueAudio(pcmData)
            }

            override fun onAssistantTextReceived(textChunk: String) {
                if (!sessionActive.get()) return
                val updated = synchronized(turnLock) {
                    currentAssistantTurn.append(textChunk)
                    currentAssistantTurn.toString().trim()
                }
                _assistantTranscript.value = updated
            }

            override fun onUserTextReceived(textChunk: String) {
                if (!sessionActive.get()) return
                val updated = synchronized(turnLock) {
                    if (currentUserTurn.isNotEmpty() && !currentUserTurn.endsWith(" ") && !textChunk.startsWith(" ")) {
                        currentUserTurn.append(' ')
                    }
                    currentUserTurn.append(textChunk)
                    currentUserTurn.toString().trim()
                }
                _userTranscript.value = updated
            }

            override fun onInterrupted() {
                if (!sessionActive.get()) return
                audioPlayer?.flush()
                synchronized(turnLock) {
                    currentAssistantTurn.clear()
                }
                _level.value = 0f
                lastPlaybackEndTime = System.currentTimeMillis()
                _livePhase.value = LivePhase.LISTENING
            }

            override fun onTurnCompleted() {
                if (!sessionActive.get()) return
                audioPlayer?.notifyTurnComplete()
                if (audioPlayer?.isPlaying() != true) {
                    flushTurnLogs()
                    if (_livePhase.value != LivePhase.ERROR) {
                        _livePhase.value = LivePhase.LIVE
                    }
                }
            }

            override fun onError(message: String, isFatal: Boolean, errorCode: String?) {
                Log.w(TAG, "WebSocket error (fatal=$isFatal, code=$errorCode): $message")
                _lastError.value = message
                if (isFatal) {
                    _livePhase.value = LivePhase.ERROR
                    val action = if (errorCode == "API_KEY_MISSING" || errorCode == "API_KEY_INVALID") "setup" else null
                    hostCallbacks?.onNotice(message, action)
                }
            }

            override fun onToolCall(callId: String, name: String, args: JSONObject) {
                if (!sessionActive.get()) return
                scope.launch(Dispatchers.IO) {
                    val result = toolMutex.withLock {
                        _livePhase.value = LivePhase.THINKING
                        val cb = hostCallbacks
                        if (cb == null) {
                            JSONObject()
                                .put("success", false)
                                .put("error", "HostCallbacks not attached.")
                        } else {
                            runCatching { cb.onExecuteTool(name, args) }
                                .getOrElse { err ->
                                    Log.e(TAG, "Tool '$name' failed: ${err.message}", err)
                                    JSONObject()
                                        .put("success", false)
                                        .put("error", err.message ?: "Tool execution failed")
                                }
                        }
                    }
                    webSocket?.sendToolResponse(callId, name, result)
                }
            }
        }

    private fun flushTurnLogs() {
        val (userText, assistantText) = synchronized(turnLock) {
            val u = currentUserTurn.toString().trim().also { currentUserTurn.clear() }
            val a = currentAssistantTurn.toString().trim().also { currentAssistantTurn.clear() }
            u to a
        }
        if (userText.isNotEmpty()) {
            hostCallbacks?.onLog("You", userText)
        }
        if (assistantText.isNotEmpty()) {
            hostCallbacks?.onLog("Aisha", assistantText)
        }
    }

    @SuppressLint("WakelockTimeout")
    private fun acquireWakeLock(context: Context) {
        runCatching {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
            if (wakeLock?.isHeld == true) return
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "AishaCode:LiveVoice24x7").apply {
                setReferenceCounted(false)
                acquire()
            }
        }.onFailure { Log.w(TAG, "Could not acquire WakeLock: ${it.message}") }
    }

    private fun releaseWakeLock() {
        runCatching {
            wakeLock?.let { if (it.isHeld) it.release() }
        }
        wakeLock = null
    }
}
