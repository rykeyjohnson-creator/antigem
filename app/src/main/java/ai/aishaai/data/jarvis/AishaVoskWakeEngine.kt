package ai.aishaai.data.jarvis

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.RecognitionListener
import org.vosk.android.SpeechService
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream

/**
 * Offline Vosk wake-phrase listener (M2).
 *
 * Used **exclusively** for offline `"Hey Aisha"` wake detection so hands-free standby does not
 * continuously stream audio to Android's cloud SpeechRecognizer. Command STT is handled by Gemini.
 */
object AishaVoskWakeEngine {
    private const val TAG = "AishaVoskWakeEngine"
    private const val SAMPLE_RATE = 16000.0f
    private const val MODEL_DIR_NAME = "vosk-model"
    private const val ASSET_MODEL_DIR = "model-en-us"
    const val MODEL_URL = "https://alphacephei.com/vosk/models/vosk-model-small-en-us-0.15.zip"
    const val MODEL_APPROX_SIZE_MB = 40

    private val WAKE_GRAMMAR_FULL =
        """["hey aisha", "ok aisha", "okay aisha", "hi aisha", "hello aisha", "wake up aisha", "[unk]"]"""
    private val WAKE_GRAMMAR_NAME =
        """["aisha", "hey aisha", "ok aisha", "okay aisha", "hi aisha", "hello aisha", "wake up aisha", "[unk]"]"""

    private val WAKE_PHRASES_FULL = setOf(
        "hey aisha", "ok aisha", "okay aisha", "hi aisha", "hello aisha", "wake up aisha"
    )
    private val WAKE_PHRASES_NAME = WAKE_PHRASES_FULL + "aisha"

    private val _modelReady = MutableStateFlow(false)
    val modelReady: StateFlow<Boolean> = _modelReady.asStateFlow()

    private val _downloading = MutableStateFlow(false)
    val downloading: StateFlow<Boolean> = _downloading.asStateFlow()

    private val _downloadStatus = MutableStateFlow<String?>(null)
    val downloadStatus: StateFlow<String?> = _downloadStatus.asStateFlow()

    @Volatile private var model: Model? = null
    @Volatile private var speechService: SpeechService? = null
    @Volatile private var wakeTriggeredAt = 0L

    private val http = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

    fun modelDir(context: Context): File = File(context.applicationContext.filesDir, MODEL_DIR_NAME)

    fun isModelInstalled(context: Context): Boolean {
        val dir = modelDir(context)
        val marker = File(dir, "am/final.mdl")
        return marker.isFile && marker.length() > 0L
    }

    /** Unpacks bundled `assets/model-en-us` if present, or loads an already-installed model from `filesDir`. */
    suspend fun ensureLoaded(context: Context): Boolean = withContext(Dispatchers.IO) {
        if (model != null) {
            _modelReady.value = true
            return@withContext true
        }
        val app = context.applicationContext
        val dir = modelDir(app)
        if (!isModelInstalled(app)) {
            val hasAsset = runCatching { app.assets.list(ASSET_MODEL_DIR)?.isNotEmpty() == true }.getOrDefault(false)
            if (!hasAsset) {
                _modelReady.value = false
                return@withContext false
            }
            runCatching {
                dir.deleteRecursively()
                dir.mkdirs()
                copyAssetFolder(app, ASSET_MODEL_DIR, dir)
            }.onFailure { e ->
                Log.w(TAG, "Failed to unpack bundled Vosk model: ${e.message}")
                _modelReady.value = false
                return@withContext false
            }
        }
        return@withContext runCatching {
            model = Model(dir.absolutePath)
            _modelReady.value = true
            true
        }.getOrElse { e ->
            Log.w(TAG, "Failed to load Vosk model: ${e.message}")
            _modelReady.value = false
            false
        }
    }

    /** Downloads and unpacks `vosk-model-small-en-us-0.15.zip` (~40 MB) on explicit user request. */
    suspend fun downloadModel(context: Context): Result<Unit> = withContext(Dispatchers.IO) {
        if (!_downloading.compareAndSet(false, true)) {
            return@withContext Result.failure(IllegalStateException("Vosk model download already in progress."))
        }
        val app = context.applicationContext
        val target = modelDir(app)
        val tmpZip = File(app.cacheDir, "vosk-wake-model.zip.part")
        try {
            _downloadStatus.value = "Downloading offline 'Hey Aisha' model (~${MODEL_APPROX_SIZE_MB} MB)..."
            val req = Request.Builder().url(MODEL_URL).build()
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code} downloading Vosk model")
                val body = resp.body ?: error("Empty response body")
                body.byteStream().use { input ->
                    FileOutputStream(tmpZip).use { out -> input.copyTo(out) }
                }
            }
            _downloadStatus.value = "Extracting offline wake model..."
            val staging = File(app.filesDir, "${MODEL_DIR_NAME}.staging").apply {
                deleteRecursively()
                mkdirs()
            }
            ZipInputStream(tmpZip.inputStream().buffered()).use { zis ->
                val canonicalRoot = staging.canonicalPath + File.separator
                while (true) {
                    val entry = zis.nextEntry ?: break
                    // Strip top-level folder (e.g. vosk-model-small-en-us-0.15/)
                    val rel = entry.name.substringAfter('/', "").trimStart('/')
                    if (rel.isEmpty()) continue
                    val outFile = File(staging, rel)
                    if (!outFile.canonicalPath.startsWith(canonicalRoot)) continue
                    if (entry.isDirectory) {
                        outFile.mkdirs()
                    } else {
                        outFile.parentFile?.mkdirs()
                        FileOutputStream(outFile).use { out -> zis.copyTo(out) }
                    }
                }
            }
            target.deleteRecursively()
            if (!staging.renameTo(target)) {
                staging.copyRecursively(target, overwrite = true)
                staging.deleteRecursively()
            }
            val loaded = ensureLoaded(app)
            if (!loaded) error("Downloaded model failed to load")
            _downloadStatus.value = "Offline 'Hey Aisha' wake model ready."
            Result.success(Unit)
        } catch (e: Exception) {
            Log.w(TAG, "Vosk model download failed: ${e.message}")
            _downloadStatus.value = "Download failed: ${e.message}"
            Result.failure(e)
        } finally {
            runCatching { tmpZip.delete() }
            _downloading.value = false
        }
    }

    fun startListening(
        context: Context,
        scope: CoroutineScope,
        matchNameOnly: Boolean,
        onWakeDetected: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (speechService != null) return
        scope.launch {
            if (!ensureLoaded(context)) {
                onError("Offline 'Hey Aisha' wake model (~${MODEL_APPROX_SIZE_MB} MB) is not installed.")
                return@launch
            }
            val loadedModel = model ?: return@launch
            val grammar = if (matchNameOnly) WAKE_GRAMMAR_NAME else WAKE_GRAMMAR_FULL
            val validPhrases = if (matchNameOnly) WAKE_PHRASES_NAME else WAKE_PHRASES_FULL
            withContext(Dispatchers.IO) {
                runCatching {
                    val recognizer = Recognizer(loadedModel, SAMPLE_RATE, grammar)
                    val service = SpeechService(recognizer, SAMPLE_RATE)
                    service.startListening(object : RecognitionListener {
                        override fun onPartialResult(hypothesis: String?) {
                            checkHypothesis(hypothesis, "partial", validPhrases, onWakeDetected)
                        }

                        override fun onResult(hypothesis: String?) {
                            checkHypothesis(hypothesis, "text", validPhrases, onWakeDetected)
                        }

                        override fun onFinalResult(hypothesis: String?) {
                            checkHypothesis(hypothesis, "text", validPhrases, onWakeDetected)
                        }

                        override fun onError(exception: Exception?) {
                            Log.w(TAG, "Vosk wake error: ${exception?.message}")
                            stopListening()
                            onError(exception?.message ?: "Offline wake listener error")
                        }

                        override fun onTimeout() {}
                    })
                    speechService = service
                    Log.i(TAG, "Vosk offline wake listener started (matchNameOnly=$matchNameOnly)")
                }.onFailure { e ->
                    Log.w(TAG, "Failed to start Vosk SpeechService: ${e.message}")
                    onError(e.message ?: "Could not start offline wake listener")
                }
            }
        }
    }

    private fun checkHypothesis(
        jsonStr: String?,
        field: String,
        validPhrases: Set<String>,
        onWakeDetected: () -> Unit
    ) {
        if (jsonStr.isNullOrBlank()) return
        val text = runCatching { JSONObject(jsonStr).optString(field, "").trim().lowercase() }.getOrNull().orEmpty()
        if (text.isBlank() || text == "[unk]") return
        if (validPhrases.any { phrase -> text == phrase || text.contains(phrase) }) {
            val now = System.currentTimeMillis()
            if (now - wakeTriggeredAt < 1800L) return
            wakeTriggeredAt = now
            Log.i(TAG, "Vosk offline wake phrase matched: '$text'")
            stopListening()
            onWakeDetected()
        }
    }

    fun stopListening() {
        val svc = speechService ?: return
        speechService = null
        runCatching { svc.stop() }
        runCatching { svc.shutdown() }
    }

    private fun copyAssetFolder(context: Context, assetPath: String, targetDir: File) {
        val list = context.assets.list(assetPath).orEmpty()
        if (list.isEmpty()) {
            targetDir.parentFile?.mkdirs()
            context.assets.open(assetPath).use { input ->
                FileOutputStream(targetDir).use { out -> input.copyTo(out) }
            }
        } else {
            targetDir.mkdirs()
            for (child in list) {
                copyAssetFolder(context, "$assetPath/$child", File(targetDir, child))
            }
        }
    }
}
