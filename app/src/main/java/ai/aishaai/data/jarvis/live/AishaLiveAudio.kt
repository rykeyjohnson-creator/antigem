package ai.aishaai.data.jarvis.live

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.AutomaticGainControl
import android.media.audiofx.NoiseSuppressor
import android.os.Build
import android.os.Process
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.sqrt

/**
 * Audio math utilities ported from Aisha Round 15 (`AudioUtils.kt`).
 */
object LiveAudioUtils {
    /**
     * Calculates normalized RMS (0.0 to 1.0) from 16-bit little-endian mono PCM bytes.
     */
    fun calculateRmsNormalized(bytes: ByteArray, length: Int): Float {
        val safeLen = length.coerceAtMost(bytes.size)
        if (safeLen <= 1) return 0f
        val sampleCount = safeLen / 2
        if (sampleCount == 0) return 0f

        var sumSquares = 0.0
        var i = 0
        while (i < safeLen - 1) {
            val low = bytes[i].toInt() and 0xFF
            val high = bytes[i + 1].toInt()
            val sample = (high shl 8) or low
            sumSquares += (sample * sample).toDouble()
            i += 2
        }

        val rms = sqrt(sumSquares / sampleCount)
        return (rms / 3500.0).toFloat().coerceIn(0f, 1f)
    }
}

/**
 * Full-duplex 16kHz mono PCM microphone recorder with hardware AEC/NS/AGC and read-error auto-recovery,
 * ported from Aisha Round 15 (`AudioRecorder.kt`).
 */
class LiveAudioRecorder(
    private val onAudioChunk: (pcm16k: ByteArray, amplitude: Float) -> Unit
) {
    companion object {
        private const val TAG = "LiveAudioRecorder"
        const val SAMPLE_RATE = 16000
        const val CHANNEL_CONFIG = AudioFormat.CHANNEL_IN_MONO
        const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT
        // Batch to 200ms chunks: 16000 samples/sec * 0.2s * 2 bytes/sample = 6400 bytes
        const val CHUNK_SIZE_BYTES = 6400
    }

    private var audioRecord: AudioRecord? = null
    private var echoCanceler: AcousticEchoCanceler? = null
    private var noiseSuppressor: NoiseSuppressor? = null
    private var automaticGainControl: AutomaticGainControl? = null
    private var recordingJob: Job? = null
    private val isRecording = AtomicBoolean(false)
    val isMuted = AtomicBoolean(false)

    @SuppressLint("MissingPermission")
    fun start(scope: CoroutineScope): Boolean {
        if (isRecording.get()) return true

        val minBufferSize = AudioRecord.getMinBufferSize(SAMPLE_RATE, CHANNEL_CONFIG, AUDIO_FORMAT)
        if (minBufferSize == AudioRecord.ERROR || minBufferSize == AudioRecord.ERROR_BAD_VALUE) {
            Log.e(TAG, "Unable to get valid min buffer size")
            return false
        }

        val bufferSize = maxOf(minBufferSize * 4, 32000)

        return try {
            val record = AudioRecord(
                MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                SAMPLE_RATE,
                CHANNEL_CONFIG,
                AUDIO_FORMAT,
                bufferSize
            )

            if (record.state != AudioRecord.STATE_INITIALIZED) {
                Log.e(TAG, "AudioRecord initialization failed")
                record.release()
                return false
            }

            attachAudioEffects(record.audioSessionId)
            record.startRecording()
            audioRecord = record
            isRecording.set(true)

            recordingJob = scope.launch(Dispatchers.IO) {
                runCatching { Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO) }
                val buffer = ByteArray(CHUNK_SIZE_BYTES)
                var currentRecord: AudioRecord? = record

                while (isActive && isRecording.get()) {
                    var consecutiveErrors = 0
                    while (isActive && isRecording.get() && currentRecord != null) {
                        try {
                            val readBytes = currentRecord.read(buffer, 0, buffer.size)
                            if (readBytes > 0) {
                                consecutiveErrors = 0
                                if (!isMuted.get()) {
                                    val chunkCopy = buffer.copyOf(readBytes)
                                    val amplitude = LiveAudioUtils.calculateRmsNormalized(chunkCopy, readBytes)
                                    onAudioChunk(chunkCopy, amplitude)
                                } else {
                                    onAudioChunk(ByteArray(0), 0f)
                                }
                            } else if (readBytes < 0) {
                                consecutiveErrors++
                                Log.w(TAG, "AudioRecord read error code: $readBytes (count=$consecutiveErrors)")
                                delay(40)
                                if (consecutiveErrors > 10 && isRecording.get()) {
                                    Log.e(TAG, "Consecutive AudioRecord read errors exceeded limit; recovering...")
                                    break
                                }
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "Exception during AudioRecord read loop: ${e.message}", e)
                            delay(50)
                        }
                    }

                    if (isActive && isRecording.get()) {
                        delay(400)
                        releaseAudioEffects()
                        runCatching { currentRecord?.release() }
                        currentRecord = null
                        try {
                            val newRecord = AudioRecord(
                                MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                                SAMPLE_RATE,
                                CHANNEL_CONFIG,
                                AUDIO_FORMAT,
                                bufferSize
                            )
                            if (newRecord.state == AudioRecord.STATE_INITIALIZED) {
                                attachAudioEffects(newRecord.audioSessionId)
                                newRecord.startRecording()
                                currentRecord = newRecord
                                audioRecord = newRecord
                                Log.i(TAG, "AudioRecord auto-recovered and restarted")
                            } else {
                                newRecord.release()
                                delay(1000)
                            }
                        } catch (reInitEx: Exception) {
                            Log.e(TAG, "AudioRecord auto-recovery failed: ${reInitEx.message}")
                            delay(1000)
                        }
                    }
                }
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error starting AudioRecord: ${e.message}", e)
            false
        }
    }

    fun stop() {
        isRecording.set(false)
        recordingJob?.cancel()
        recordingJob = null
        releaseAudioEffects()

        try {
            audioRecord?.let {
                if (it.state == AudioRecord.STATE_INITIALIZED) {
                    runCatching { it.stop() }
                }
                it.release()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping AudioRecord: ${e.message}")
        } finally {
            audioRecord = null
        }
    }

    fun setMuted(muted: Boolean) {
        isMuted.set(muted)
    }

    private fun attachAudioEffects(sessionId: Int) {
        if (AcousticEchoCanceler.isAvailable()) {
            runCatching {
                echoCanceler = AcousticEchoCanceler.create(sessionId)?.apply { enabled = true }
            }.onFailure { Log.w(TAG, "Failed to enable AcousticEchoCanceler: ${it.message}") }
        }
        if (NoiseSuppressor.isAvailable()) {
            runCatching {
                noiseSuppressor = NoiseSuppressor.create(sessionId)?.apply { enabled = true }
            }.onFailure { Log.w(TAG, "Failed to enable NoiseSuppressor: ${it.message}") }
        }
        if (AutomaticGainControl.isAvailable()) {
            runCatching {
                automaticGainControl = AutomaticGainControl.create(sessionId)?.apply { enabled = true }
            }.onFailure { Log.w(TAG, "Failed to enable AutomaticGainControl: ${it.message}") }
        }
    }

    private fun releaseAudioEffects() {
        runCatching { echoCanceler?.release() }
        runCatching { noiseSuppressor?.release() }
        runCatching { automaticGainControl?.release() }
        echoCanceler = null
        noiseSuppressor = null
        automaticGainControl = null
    }
}

/**
 * Streaming 24kHz mono PCM AudioTrack player routed via USAGE_MEDIA (loudspeaker or connected headset),
 * ported from Aisha Round 15 (`AudioPlayer.kt`).
 */
class LiveAudioPlayer(
    private val onPlaybackStateChanged: (isPlaying: Boolean) -> Unit,
    private val onPlaybackAmplitude: (amplitude: Float) -> Unit
) {
    companion object {
        private const val TAG = "LiveAudioPlayer"
        const val SAMPLE_RATE = 24000
        const val CHANNEL_CONFIG = AudioFormat.CHANNEL_OUT_MONO
        const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT
    }

    private var audioTrack: AudioTrack? = null
    private val trackLock = Any()
    private val audioQueue = LinkedBlockingQueue<ByteArray>()
    private val isRunning = AtomicBoolean(false)
    private val isPlayingState = AtomicBoolean(false)
    private val isTurnComplete = AtomicBoolean(false)
    private var playbackThread: Thread? = null

    init {
        initAudioTrack()
    }

    private fun initAudioTrack() {
        runCatching {
            val minBufferSize = AudioTrack.getMinBufferSize(SAMPLE_RATE, CHANNEL_CONFIG, AUDIO_FORMAT)
                .coerceAtLeast(4096)
            // 96,000 bytes = 2 full seconds of 24kHz 16-bit mono PCM headroom
            val bufferSize = maxOf(minBufferSize * 8, 96000)

            val attributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()

            val format = AudioFormat.Builder()
                .setSampleRate(SAMPLE_RATE)
                .setChannelMask(CHANNEL_CONFIG)
                .setEncoding(AUDIO_FORMAT)
                .build()

            audioTrack = AudioTrack.Builder()
                .setAudioAttributes(attributes)
                .setAudioFormat(format)
                .setBufferSizeInBytes(bufferSize)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        }.onFailure {
            Log.e(TAG, "Failed to initialize AudioTrack: ${it.message}", it)
            audioTrack = null
        }
    }

    fun start() {
        if (isRunning.get()) return
        isRunning.set(true)

        playbackThread = Thread {
            runCatching { Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO) }
            var silenceCounter = 0
            while (isRunning.get()) {
                try {
                    if (!isPlayingState.get()) {
                        val firstChunk = audioQueue.poll(30, TimeUnit.MILLISECONDS)
                        if (firstChunk != null && firstChunk.isNotEmpty()) {
                            isTurnComplete.set(false)
                            isPlayingState.set(true)
                            silenceCounter = 0
                            onPlaybackStateChanged(true)

                            synchronized(trackLock) {
                                audioTrack?.let { track ->
                                    if (track.state == AudioTrack.STATE_INITIALIZED &&
                                        track.playState != AudioTrack.PLAYSTATE_PLAYING
                                    ) {
                                        runCatching { track.play() }
                                    }
                                }
                            }

                            writeToTrack(firstChunk)
                            onPlaybackAmplitude(LiveAudioUtils.calculateRmsNormalized(firstChunk, firstChunk.size))
                        }
                        continue
                    }

                    val chunk = audioQueue.poll(20, TimeUnit.MILLISECONDS)
                    if (chunk != null && chunk.isNotEmpty()) {
                        silenceCounter = 0
                        onPlaybackAmplitude(LiveAudioUtils.calculateRmsNormalized(chunk, chunk.size))
                        writeToTrack(chunk)
                    } else {
                        silenceCounter++
                        val shouldFinish = (isTurnComplete.get() && silenceCounter >= 8) || (silenceCounter >= 40)
                        if (shouldFinish && isPlayingState.get()) {
                            isPlayingState.set(false)
                            onPlaybackStateChanged(false)
                            onPlaybackAmplitude(0f)
                        }
                    }
                } catch (_: InterruptedException) {
                    break
                } catch (e: Exception) {
                    Log.e(TAG, "Error in playback worker: ${e.message}")
                }
            }
        }.apply {
            name = "AishaLiveAudioPlayer"
            priority = Thread.MAX_PRIORITY
            start()
        }
    }

    fun enqueueAudio(pcmData: ByteArray) {
        if (pcmData.size >= 16) {
            val validLen = pcmData.size and 1.inv()
            val aligned = if (validLen == pcmData.size) pcmData else pcmData.copyOf(validLen)
            audioQueue.offer(aligned)
        }
    }

    fun notifyTurnComplete() {
        isTurnComplete.set(true)
    }

    fun flush() {
        audioQueue.clear()
        isTurnComplete.set(true)
        synchronized(trackLock) {
            runCatching {
                audioTrack?.let {
                    if (it.state == AudioTrack.STATE_INITIALIZED) {
                        runCatching { it.pause() }
                        runCatching { it.flush() }
                        runCatching { it.stop() }
                    }
                }
            }.onFailure { Log.e(TAG, "Error flushing AudioTrack: ${it.message}") }
        }
        if (isPlayingState.getAndSet(false)) {
            onPlaybackStateChanged(false)
            onPlaybackAmplitude(0f)
        }
    }

    fun isPlaying(): Boolean = isPlayingState.get() || !audioQueue.isEmpty()

    fun release() {
        isRunning.set(false)
        playbackThread?.interrupt()
        playbackThread = null
        audioQueue.clear()

        synchronized(trackLock) {
            runCatching {
                audioTrack?.let {
                    if (it.playState == AudioTrack.PLAYSTATE_PLAYING) {
                        runCatching { it.stop() }
                    }
                    it.release()
                }
            }.onFailure { Log.e(TAG, "Error releasing AudioTrack: ${it.message}") }
            audioTrack = null
        }
    }

    private fun writeToTrack(chunk: ByteArray) {
        synchronized(trackLock) {
            var track = audioTrack
            if (track == null || track.state != AudioTrack.STATE_INITIALIZED) {
                initAudioTrack()
                track = audioTrack
            }
            track?.let { t ->
                if (t.state == AudioTrack.STATE_INITIALIZED && t.playState != AudioTrack.PLAYSTATE_PLAYING) {
                    runCatching { t.play() }
                }
                val written = runCatching { t.write(chunk, 0, chunk.size) }.getOrDefault(-1)
                if (written < 0) {
                    Log.w(TAG, "AudioTrack write failed ($written); reinitializing...")
                    runCatching { t.release() }
                    initAudioTrack()
                    audioTrack?.let { reloaded ->
                        runCatching {
                            if (reloaded.state == AudioTrack.STATE_INITIALIZED) {
                                reloaded.play()
                                reloaded.write(chunk, 0, chunk.size)
                            }
                        }.onFailure { Log.e(TAG, "Error playing recreated AudioTrack: ${it.message}") }
                    }
                }
            }
        }
    }
}

/**
 * Safe headset detection and audio routing (Bluetooth/wired headset vs main loudspeaker),
 * wrapping all AudioManager communication-device and SCO APIs in `runCatching` with no `BLUETOOTH_CONNECT` requirement.
 */
class LiveHeadsetRouter(private val context: Context) {
    companion object {
        private const val TAG = "LiveHeadsetRouter"
    }

    private val audioManager = context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var isRegistered = false
    private var isScoStarted = false
    @Volatile
    private var cachedIsHeadsetConnected = false

    private val headsetReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            when (action) {
                AudioManager.ACTION_SCO_AUDIO_STATE_UPDATED -> {
                    val state = intent.getIntExtra(
                        AudioManager.EXTRA_SCO_AUDIO_STATE,
                        AudioManager.SCO_AUDIO_STATE_ERROR
                    )
                    if (state == AudioManager.SCO_AUDIO_STATE_DISCONNECTED) {
                        routeToOptimalAudio()
                    }
                }
                else -> routeToOptimalAudio()
            }
        }
    }

    private val audioDeviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            routeToOptimalAudio()
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            routeToOptimalAudio()
        }
    }

    fun start() {
        runCatching {
            if (!isRegistered) {
                val filter = IntentFilter().apply {
                    addAction(AudioManager.ACTION_SCO_AUDIO_STATE_UPDATED)
                    addAction(Intent.ACTION_HEADSET_PLUG)
                    addAction("android.bluetooth.headset.profile.action.CONNECTION_STATE_CHANGED")
                    addAction("android.bluetooth.adapter.action.STATE_CHANGED")
                }
                runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        context.applicationContext.registerReceiver(headsetReceiver, filter, Context.RECEIVER_EXPORTED)
                    } else {
                        @Suppress("DEPRECATION")
                        context.applicationContext.registerReceiver(headsetReceiver, filter)
                    }
                }
                runCatching {
                    audioManager.registerAudioDeviceCallback(audioDeviceCallback, null)
                }
                isRegistered = true
            }
            routeToOptimalAudio()
        }.onFailure { Log.e(TAG, "Error starting LiveHeadsetRouter: ${it.message}", it) }
    }

    fun isHeadsetConnected(): Boolean = cachedIsHeadsetConnected

    private fun findConnectedHeadset(): AudioDeviceInfo? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            audioManager.availableCommunicationDevices.firstOrNull {
                it.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                    it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                    it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                    it.type == AudioDeviceInfo.TYPE_USB_HEADSET
            }
        } else {
            audioManager.getDevices(AudioManager.GET_DEVICES_INPUTS).firstOrNull {
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                    it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                    it.type == AudioDeviceInfo.TYPE_USB_HEADSET
            }
        }
    }.getOrNull()

    fun routeToOptimalAudio() {
        runCatching {
            val targetHeadset = findConnectedHeadset()
            cachedIsHeadsetConnected = (targetHeadset != null)

            if (targetHeadset != null) {
                runCatching { audioManager.mode = AudioManager.MODE_IN_COMMUNICATION }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    runCatching { audioManager.setCommunicationDevice(targetHeadset) }
                } else {
                    runCatching {
                        @Suppress("DEPRECATION")
                        if (audioManager.isBluetoothScoAvailableOffCall && !audioManager.isBluetoothScoOn) {
                            audioManager.startBluetoothSco()
                            audioManager.isBluetoothScoOn = true
                            isScoStarted = true
                        }
                    }
                }
                @Suppress("DEPRECATION")
                runCatching { audioManager.isSpeakerphoneOn = false }
            } else {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    runCatching { audioManager.clearCommunicationDevice() }
                }
                if (isScoStarted) {
                    runCatching {
                        @Suppress("DEPRECATION")
                        audioManager.stopBluetoothSco()
                        @Suppress("DEPRECATION")
                        audioManager.isBluetoothScoOn = false
                    }
                    isScoStarted = false
                }
                runCatching { audioManager.mode = AudioManager.MODE_NORMAL }
                @Suppress("DEPRECATION")
                runCatching { audioManager.isSpeakerphoneOn = true }
            }
        }.onFailure { Log.w(TAG, "routeToOptimalAudio failed: ${it.message}") }
    }

    fun stop() {
        runCatching {
            if (isRegistered) {
                runCatching { context.applicationContext.unregisterReceiver(headsetReceiver) }
                runCatching { audioManager.unregisterAudioDeviceCallback(audioDeviceCallback) }
                isRegistered = false
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                runCatching { audioManager.clearCommunicationDevice() }
            }
            if (isScoStarted) {
                runCatching {
                    @Suppress("DEPRECATION")
                    audioManager.stopBluetoothSco()
                    @Suppress("DEPRECATION")
                    audioManager.isBluetoothScoOn = false
                }
                isScoStarted = false
            }
            runCatching { audioManager.mode = AudioManager.MODE_NORMAL }
            @Suppress("DEPRECATION")
            runCatching { audioManager.isSpeakerphoneOn = true }
            cachedIsHeadsetConnected = false
        }.onFailure { Log.e(TAG, "Error stopping LiveHeadsetRouter: ${it.message}", it) }
    }
}
