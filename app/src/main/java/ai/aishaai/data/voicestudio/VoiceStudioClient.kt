package ai.aishaai.data.voicestudio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

data class VoiceProfile(
    val id: String,
    val name: String,
    val language: String = "",
    val description: String = ""
)

data class ServerStatus(
    val reachable: Boolean,
    val detail: String,
    val profilesCount: Int = 0,
    val voicesCount: Int = 0
)

data class GeneratedAudio(
    val file: File,
    val format: String,
    val audioId: String = "",
    val durationSec: String = "",
    val bytes: Int
)

/**
 * HTTP client and local playback helper for the VoiceStudio FastAPI server.
 * Supports /system/info, /profiles, /v1/audio/voices, /generate (multipart WAV),
 * and /v1/audio/speech (OpenAI-compatible JSON).
 */
object VoiceStudioClient {
    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .callTimeout(150, TimeUnit.SECONDS)
        .build()

    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val playerLock = Any()
    private var mediaPlayer: MediaPlayer? = null

    private data class SynthesizeResponse(
        val bytes: ByteArray,
        val format: String,
        val audioId: String,
        val durationSec: String
    )

    private class HttpException(val code: Int, message: String) : IOException(message)

    fun isBuiltinMode(): Boolean = VoiceStudioPreferences.mode.value != "server"

    fun isConfigured(): Boolean = isBuiltinMode() || VoiceStudioPreferences.serverUrl.value.trim().isNotBlank()

    suspend fun testConnection(context: Context): Result<ServerStatus> = safeIo {
        VoiceStudioPreferences.ensureInit(context)
        if (isBuiltinMode()) {
            val installedCount = VoiceStudioLocalEngine.VOICES.count {
                VoiceStudioLocalEngine.isVoiceInstalled(context, it.id)
            }
            val detail = "Built-in VoiceStudio Ready (Sherpa-ONNX Piper Hindi + English · $installedCount/${VoiceStudioLocalEngine.VOICES.size} voices downloaded)"
            return@safeIo ServerStatus(
                reachable = true,
                detail = detail,
                profilesCount = 0,
                voicesCount = VoiceStudioLocalEngine.VOICES.size
            )
        }
        val base = requireBaseUrl()
        val infoSummary = fetchSystemInfoBestEffort(base)
        val profiles = runCatching { fetchProfilesSync(base) }.getOrDefault(emptyList())
        val voices = runCatching { fetchVoicesSync(base) }
            .getOrElse { fetchOpenAiModelsAsVoicesBestEffort(base) }
        val detail = buildString {
            append("Connected")
            if (infoSummary.isNotBlank()) append(" ($infoSummary)")
            append(" · ${profiles.size} profiles · ${voices.size} voices")
        }
        ServerStatus(
            reachable = true,
            detail = detail,
            profilesCount = profiles.size,
            voicesCount = voices.size
        )
    }

    suspend fun fetchProfiles(context: Context): Result<List<VoiceProfile>> = safeIo {
        VoiceStudioPreferences.ensureInit(context)
        if (isBuiltinMode()) return@safeIo emptyList()
        fetchProfilesSync(requireBaseUrl())
    }

    suspend fun fetchVoices(context: Context): Result<List<String>> = safeIo {
        VoiceStudioPreferences.ensureInit(context)
        if (isBuiltinMode()) {
            return@safeIo listOf("default") + VoiceStudioLocalEngine.VOICES.map { it.id }
        }
        fetchVoicesSync(requireBaseUrl())
    }

    suspend fun synthesizeBytes(
        context: Context,
        text: String,
        voiceOrProfile: String? = null,
        language: String? = null,
        emotion: String? = null,
        speed: Float? = null,
        format: String = "wav"
    ): Result<ByteArray> = safeIo {
        VoiceStudioPreferences.ensureInit(context)
        synthesizeInternal(context, text, voiceOrProfile, language, emotion, speed, format).bytes
    }

    suspend fun generateAndSave(
        context: Context,
        text: String,
        fileName: String? = null,
        targetDir: File? = null,
        voiceOrProfile: String? = null,
        language: String? = null,
        emotion: String? = null,
        speed: Float? = null,
        format: String = VoiceStudioPreferences.outputFormat.value
    ): Result<GeneratedAudio> = safeIo {
        VoiceStudioPreferences.ensureInit(context)
        val res = synthesizeInternal(context, text, voiceOrProfile, language, emotion, speed, format)
        val dir = resolveOutputDir(context, targetDir)
        if (!dir.exists() && !dir.mkdirs()) {
            throw IOException("Could not create output folder: ${dir.absolutePath}")
        }
        val ext = res.format.lowercase().ifBlank { "wav" }
        val safeName = buildSafeFileName(fileName, ext)
        val outFile = File(dir, safeName)
        outFile.writeBytes(res.bytes)
        GeneratedAudio(
            file = outFile,
            format = ext,
            audioId = res.audioId,
            durationSec = res.durationSec,
            bytes = res.bytes.size
        )
    }

    fun playFile(file: File) {
        if (!file.exists() || file.length() <= 0L) {
            stopPlayback()
            return
        }
        synchronized(playerLock) {
            releasePlayerLocked()
            val mp = MediaPlayer()
            mediaPlayer = mp
            try {
                mp.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                mp.setOnPreparedListener { ready ->
                    synchronized(playerLock) {
                        if (mediaPlayer === ready) {
                            ready.start()
                            _isPlaying.value = true
                        }
                    }
                }
                mp.setOnCompletionListener { finished ->
                    synchronized(playerLock) {
                        if (mediaPlayer === finished) releasePlayerLocked()
                    }
                }
                mp.setOnErrorListener { errored, _, _ ->
                    synchronized(playerLock) {
                        if (mediaPlayer === errored) releasePlayerLocked()
                    }
                    true
                }
                mp.setDataSource(file.absolutePath)
                mp.prepareAsync()
            } catch (_: Exception) {
                releasePlayerLocked()
            }
        }
    }

    fun stopPlayback() {
        synchronized(playerLock) {
            releasePlayerLocked()
        }
    }

    private fun releasePlayerLocked() {
        val mp = mediaPlayer
        mediaPlayer = null
        if (mp != null) {
            runCatching { if (mp.isPlaying) mp.stop() }
            runCatching { mp.release() }
        }
        _isPlaying.value = false
    }

    // ------------------------------------------------------------------ HTTP helpers

    private fun requireBaseUrl(): String {
        val raw = VoiceStudioPreferences.serverUrl.value.trim().trimEnd('/')
        if (raw.isBlank()) throw IllegalStateException("VoiceStudio server URL is not configured")
        return if (raw.startsWith("http://", ignoreCase = true) || raw.startsWith("https://", ignoreCase = true)) {
            raw
        } else {
            "http://$raw"
        }
    }

    private fun Request.Builder.withAuth(): Request.Builder {
        val key = VoiceStudioPreferences.apiKey.value.trim()
        if (key.isNotBlank()) header("Authorization", "Bearer $key")
        return this
    }

    private fun fetchSystemInfoBestEffort(base: String): String {
        return runCatching {
            val req = Request.Builder().url("$base/system/info").withAuth().get().build()
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching ""
                val obj = JSONObject(resp.body?.string().orEmpty().ifBlank { "{}" })
                listOfNotNull(
                    obj.optString("version").takeIf { it.isNotBlank() }?.let { "v$it" },
                    obj.optString("device").takeIf { it.isNotBlank() },
                    obj.optString("backend").takeIf { it.isNotBlank() }
                ).joinToString(" · ")
            }
        }.getOrDefault("")
    }

    private fun fetchProfilesSync(base: String): List<VoiceProfile> {
        val req = Request.Builder().url("$base/profiles").withAuth().get().build()
        http.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty().trim()
            if (!resp.isSuccessful) throw HttpException(resp.code, "HTTP ${resp.code}: ${body.take(160)}")
            if (body.isBlank()) return emptyList()
            val arr = if (body.startsWith("[")) {
                JSONArray(body)
            } else {
                JSONObject(body).optJSONArray("profiles") ?: JSONArray()
            }
            val list = ArrayList<VoiceProfile>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").ifBlank { obj.optString("profile_id") }
                val name = obj.optString("name").ifBlank { id }
                if (id.isBlank() && name.isBlank()) continue
                list += VoiceProfile(
                    id = id.ifBlank { name },
                    name = name,
                    language = obj.optString("language"),
                    description = obj.optString("description")
                )
            }
            return list
        }
    }

    private fun fetchVoicesSync(base: String): List<String> {
        val req = Request.Builder().url("$base/v1/audio/voices").withAuth().get().build()
        http.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty().trim()
            if (!resp.isSuccessful) throw HttpException(resp.code, "HTTP ${resp.code}: ${body.take(160)}")
            if (body.isBlank()) return emptyList()
            val arr = if (body.startsWith("[")) {
                JSONArray(body)
            } else {
                val obj = JSONObject(body)
                obj.optJSONArray("voices") ?: obj.optJSONArray("data") ?: JSONArray()
            }
            val out = ArrayList<String>(arr.length())
            for (i in 0 until arr.length()) {
                val item = arr.opt(i)
                val name = when (item) {
                    is String -> item.trim()
                    is JSONObject -> item.optString("name").ifBlank { item.optString("id") }.trim()
                    else -> ""
                }
                if (name.isNotBlank()) out += name
            }
            return out.distinct()
        }
    }

    private fun fetchOpenAiModelsAsVoicesBestEffort(base: String): List<String> {
        return runCatching {
            val req = Request.Builder().url("$base/v1/models").withAuth().get().build()
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching emptyList()
                val arr = JSONObject(resp.body?.string().orEmpty().ifBlank { "{}" }).optJSONArray("data") ?: return@runCatching emptyList()
                (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.optString("id")?.takeIf { id -> id.isNotBlank() } }
            }
        }.getOrDefault(emptyList())
    }

    private suspend fun synthesizeInternal(
        context: Context,
        text: String,
        voiceOrProfile: String?,
        language: String?,
        emotion: String?,
        speed: Float?,
        format: String
    ): SynthesizeResponse {
        val cleanText = text.trim()
        if (cleanText.isEmpty()) throw IllegalArgumentException("Dialogue text cannot be empty")
        val prefs = VoiceStudioPreferences
        val effLang = (language ?: prefs.language.value).trim()
        val effSpeed = (speed ?: prefs.speed.value).coerceIn(0.25f, 4.0f)

        if (isBuiltinMode()) {
            val reqVoice = voiceOrProfile?.trim()?.takeIf { it.isNotBlank() } ?: prefs.presetVoice.value
            val (wavBytes, durSec) = VoiceStudioLocalEngine.synthesizeWav(
                context = context,
                text = cleanText,
                voiceOrProfile = reqVoice,
                language = effLang,
                speed = effSpeed
            )
            return SynthesizeResponse(
                bytes = wavBytes,
                format = "wav",
                audioId = "",
                durationSec = String.format(java.util.Locale.US, "%.2f", durSec)
            )
        }

        val base = requireBaseUrl()
        val effFormat = format.trim().lowercase().ifBlank { "wav" }
        val effEmotion = (emotion ?: prefs.emotion.value).trim()
        val effEngine = prefs.engine.value.trim()

        val (profileId, presetVoice) = resolveVoiceTarget(voiceOrProfile, prefs)
        val preferGenerate = effFormat == "wav" || profileId.isNotBlank() || effEmotion.isNotBlank()

        return if (preferGenerate) {
            try {
                postGenerate(base, cleanText, profileId, presetVoice, effLang, effEmotion, effSpeed, effEngine)
            } catch (e: HttpException) {
                if (e.code in listOf(404, 405, 415, 422, 501)) {
                    postOpenAiSpeech(base, cleanText, profileId.ifBlank { presetVoice }, effSpeed, effEngine, effFormat)
                } else {
                    throw e
                }
            }
        } else {
            try {
                postOpenAiSpeech(base, cleanText, profileId.ifBlank { presetVoice }, effSpeed, effEngine, effFormat)
            } catch (e: HttpException) {
                if (e.code in listOf(404, 405, 415, 422, 501)) {
                    postGenerate(base, cleanText, profileId, presetVoice, effLang, effEmotion, effSpeed, effEngine)
                } else {
                    throw e
                }
            }
        }
    }

    private fun resolveVoiceTarget(voiceOrProfile: String?, prefs: VoiceStudioPreferences): Pair<String, String> {
        val prefProfile = prefs.profileId.value.trim()
        val prefPreset = prefs.presetVoice.value.trim()
        if (voiceOrProfile == null) return prefProfile to prefPreset
        val override = voiceOrProfile.trim()
        if (override.isBlank()) return prefProfile to prefPreset
        if (override.equals("default", ignoreCase = true)) return "" to "default"
        if (override == prefPreset && override != prefProfile) return "" to override
        return override to prefPreset
    }

    private fun postGenerate(
        base: String,
        text: String,
        profileId: String,
        presetVoice: String,
        language: String,
        emotion: String,
        speed: Float,
        engine: String
    ): SynthesizeResponse {
        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("text", text)
            .addFormDataPart("speed", speed.toString())
            .addFormDataPart("wav_bits", "16")
            .apply {
                if (profileId.isNotBlank()) addFormDataPart("profile_id", profileId)
                if (presetVoice.isNotBlank()) addFormDataPart("preset_voice", presetVoice)
                if (language.isNotBlank() && !language.equals("auto", ignoreCase = true)) {
                    addFormDataPart("language", language)
                }
                if (emotion.isNotBlank()) {
                    addFormDataPart("instruct", emotion)
                    addFormDataPart("emotion", emotion)
                }
                if (engine.isNotBlank()) addFormDataPart("engine", engine)
            }
            .build()

        val req = Request.Builder()
            .url("$base/generate")
            .withAuth()
            .post(body)
            .build()

        http.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                val err = resp.body?.string().orEmpty().take(200)
                throw HttpException(resp.code, "HTTP ${resp.code}: $err")
            }
            val bytes = resp.body?.bytes() ?: ByteArray(0)
            if (bytes.isEmpty()) throw IOException("VoiceStudio returned empty audio from /generate")
            val ct = resp.header("Content-Type").orEmpty().lowercase()
            val fmt = when {
                "mpeg" in ct || "mp3" in ct -> "mp3"
                else -> "wav"
            }
            return SynthesizeResponse(
                bytes = bytes,
                format = fmt,
                audioId = resp.header("X-Audio-Id").orEmpty(),
                durationSec = resp.header("X-Audio-Duration").orEmpty()
            )
        }
    }

    private fun postOpenAiSpeech(
        base: String,
        text: String,
        voice: String,
        speed: Float,
        engine: String,
        format: String
    ): SynthesizeResponse {
        val effFormat = if (format == "mp3") "mp3" else "wav"
        val payload = JSONObject().apply {
            put("model", engine.ifBlank { "tts-1" })
            put("input", text)
            put("voice", voice.ifBlank { "default" })
            put("speed", speed.toDouble())
            put("response_format", effFormat)
        }.toString()

        val req = Request.Builder()
            .url("$base/v1/audio/speech")
            .withAuth()
            .post(payload.toRequestBody(JSON_MEDIA))
            .build()

        http.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                val err = resp.body?.string().orEmpty().take(200)
                throw HttpException(resp.code, "HTTP ${resp.code}: $err")
            }
            val bytes = resp.body?.bytes() ?: ByteArray(0)
            if (bytes.isEmpty()) throw IOException("VoiceStudio returned empty audio from /v1/audio/speech")
            val ct = resp.header("Content-Type").orEmpty().lowercase()
            val fmt = when {
                "wav" in ct -> "wav"
                "mpeg" in ct || "mp3" in ct -> "mp3"
                else -> effFormat
            }
            return SynthesizeResponse(
                bytes = bytes,
                format = fmt,
                audioId = resp.header("X-Audio-Id").orEmpty(),
                durationSec = resp.header("X-Audio-Duration").orEmpty()
            )
        }
    }

    private fun resolveOutputDir(context: Context, targetDir: File?): File {
        if (targetDir != null) return targetDir
        val custom = VoiceStudioPreferences.outputFolder.value.trim()
        if (custom.isNotBlank()) return File(custom)
        return File(context.filesDir, "voiceovers")
    }

    private fun buildSafeFileName(raw: String?, ext: String): String {
        val cleaned = raw?.trim()
            ?.substringAfterLast('/')
            ?.substringAfterLast('\\')
            ?.replace(Regex("\\s+"), "_")
            ?.replace(Regex("[^a-zA-Z0-9._-]"), "")
            ?.trim('.')
            .orEmpty()
        if (cleaned.isBlank()) return "vo_${System.currentTimeMillis()}.$ext"
        val lower = cleaned.lowercase()
        return if (lower.endsWith(".$ext")) cleaned else "$cleaned.$ext"
    }

    private suspend inline fun <T> safeIo(crossinline block: suspend () -> T): Result<T> =
        withContext(Dispatchers.IO) {
            try {
                Result.success(block())
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                Result.failure(t)
            }
        }
}
