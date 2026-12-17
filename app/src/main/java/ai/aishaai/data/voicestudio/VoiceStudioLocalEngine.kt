package ai.aishaai.data.voicestudio

import android.content.Context
import com.k2fsa.sherpa.onnx.GenerationConfig
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

/**
 * Built-in on-device VoiceStudio speech engine powered by sherpa-onnx (Apache-2.0) + Piper VITS
 * Hindi/English voices + eSpeak NG (GPL-3.0). Runs completely locally inside Aisha Code with
 * zero Server URL or API key required, auto-downloading compact (~21 MB) verified models on first use.
 */
object VoiceStudioLocalEngine {

    data class BuiltinVoice(
        val id: String,
        val label: String,
        val language: String,
        val archiveDir: String,
        val onnxFile: String,
        val url: String,
        val sha256: String,
        val sizeMb: Int
    )

    val VOICES: List<BuiltinVoice> = listOf(
        BuiltinVoice(
            id = "priyamvada",
            label = "Priyamvada · Hindi Female",
            language = "hi",
            archiveDir = "vits-piper-hi_IN-priyamvada-medium-int8",
            onnxFile = "hi_IN-priyamvada-medium.onnx",
            url = "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/vits-piper-hi_IN-priyamvada-medium-int8.tar.bz2",
            sha256 = "2997c7bbc211e524af83dfdffe7712942f10bd76c079a526af2e09d1f36a92f2",
            sizeMb = 21
        ),
        BuiltinVoice(
            id = "rohan",
            label = "Rohan · Hindi Male",
            language = "hi",
            archiveDir = "vits-piper-hi_IN-rohan-medium-int8",
            onnxFile = "hi_IN-rohan-medium.onnx",
            url = "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/vits-piper-hi_IN-rohan-medium-int8.tar.bz2",
            sha256 = "b306822fe16516d3c882e070a7205d781524bd9e8f2d121c3da3e504afe20e05",
            sizeMb = 21
        ),
        BuiltinVoice(
            id = "amy",
            label = "Amy · English Female",
            language = "en",
            archiveDir = "vits-piper-en_US-amy-medium-int8",
            onnxFile = "en_US-amy-medium.onnx",
            url = "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/vits-piper-en_US-amy-medium-int8.tar.bz2",
            sha256 = "bd23c0aa629eb3719448582f45ede49e8fa6a679061fed5eab16a6a6fd8e7e82",
            sizeMb = 21
        )
    )

    private val downloadHttp = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(180, TimeUnit.SECONDS)
        .callTimeout(300, TimeUnit.SECONDS)
        .build()

    private val engineMutex = Mutex()
    private val downloadMutex = Mutex()
    private val loadedEngines = LinkedHashMap<String, OfflineTts>()

    private val _downloadStatus = MutableStateFlow<String?>(null)
    val downloadStatus: StateFlow<String?> = _downloadStatus.asStateFlow()

    fun findVoice(id: String?): BuiltinVoice? {
        val clean = id?.trim()?.lowercase().orEmpty()
        return VOICES.firstOrNull { it.id == clean }
    }

    fun resolveVoice(text: String, requestedVoice: String?, language: String?): BuiltinVoice {
        val hasDevanagari = text.any { it in '\u0900'..'\u097F' }
        val explicit = findVoice(requestedVoice)
        if (hasDevanagari) {
            return if (explicit?.id == "rohan") explicit else VOICES.first { it.id == "priyamvada" }
        }
        if (explicit != null) return explicit
        val lang = language?.trim()?.lowercase().orEmpty()
        return if (lang == "hi" || lang.startsWith("hi-") || lang.startsWith("hi_")) {
            VOICES.first { it.id == "priyamvada" }
        } else {
            VOICES.first { it.id == "amy" }
        }
    }

    fun isVoiceInstalled(context: Context, voiceId: String): Boolean {
        val voice = findVoice(voiceId) ?: return false
        val root = modelRootDir(context, voice)
        val marker = File(root, ".verified")
        return marker.isFile && marker.readText().trim() == voice.sha256 &&
            File(root, voice.onnxFile).isFile &&
            File(root, "tokens.txt").isFile &&
            File(root, "espeak-ng-data").isDirectory
    }

    suspend fun ensureVoiceReady(context: Context, voiceId: String): File = withContext(Dispatchers.IO) {
        val voice = findVoice(voiceId) ?: throw IllegalArgumentException("Unknown built-in voice: $voiceId")
        if (isVoiceInstalled(context, voice.id)) return@withContext modelRootDir(context, voice)
        downloadMutex.withLock {
            if (isVoiceInstalled(context, voice.id)) return@withLock modelRootDir(context, voice)
            downloadAndExtract(context, voice)
            modelRootDir(context, voice)
        }
    }

    suspend fun synthesizeWav(
        context: Context,
        text: String,
        voiceOrProfile: String? = null,
        language: String? = null,
        speed: Float = 1.0f
    ): Pair<ByteArray, Double> = withContext(Dispatchers.Default) {
        val cleanText = text.trim()
        require(cleanText.isNotEmpty()) { "Dialogue text cannot be empty" }
        val voice = resolveVoice(cleanText, voiceOrProfile, language)
        val modelDir = ensureVoiceReady(context, voice.id)
        val clampedSpeed = speed.coerceIn(0.5f, 2.0f)

        val generated = engineMutex.withLock {
            val tts = getOrLoadTtsLocked(voice, modelDir)
            val cfg = GenerationConfig(sid = 0, speed = clampedSpeed)
            tts.generateWithConfig(cleanText.take(8000), cfg)
        }
        val samples = generated.samples
        val rate = generated.sampleRate.takeIf { it > 0 } ?: 22050
        if (samples.isEmpty()) throw IOException("Built-in VoiceStudio returned empty audio")
        val durationSec = samples.size.toDouble() / rate.toDouble()
        encodePcm16Wav(samples, rate) to durationSec
    }

    /** Encodes normalized mono float samples [-1f..1f] to standard 16-bit PCM RIFF/WAV bytes. */
    fun encodePcm16Wav(samples: FloatArray, sampleRate: Int): ByteArray {
        val dataBytes = samples.size * 2
        val totalBytes = 44 + dataBytes
        val out = ByteArrayOutputStream(totalBytes)
        fun writeAscii(s: String) = s.forEach { out.write(it.code) }
        fun writeIntLE(v: Int) {
            out.write(v and 0xFF)
            out.write((v ushr 8) and 0xFF)
            out.write((v ushr 16) and 0xFF)
            out.write((v ushr 24) and 0xFF)
        }
        fun writeShortLE(v: Int) {
            out.write(v and 0xFF)
            out.write((v ushr 8) and 0xFF)
        }

        writeAscii("RIFF")
        writeIntLE(36 + dataBytes)
        writeAscii("WAVE")
        writeAscii("fmt ")
        writeIntLE(16) // PCM fmt chunk size
        writeShortLE(1) // AudioFormat = PCM
        writeShortLE(1) // NumChannels = Mono
        writeIntLE(sampleRate)
        writeIntLE(sampleRate * 2) // ByteRate
        writeShortLE(2) // BlockAlign
        writeShortLE(16) // BitsPerSample
        writeAscii("data")
        writeIntLE(dataBytes)

        for (sample in samples) {
            val scaled = (sample.coerceIn(-1f, 1f) * 32767f).toInt()
            writeShortLE(scaled)
        }
        return out.toByteArray()
    }

    private fun getOrLoadTtsLocked(voice: BuiltinVoice, dir: File): OfflineTts {
        loadedEngines[voice.id]?.let { return it }
        if (loadedEngines.size >= 2) {
            val oldestKey = loadedEngines.keys.firstOrNull()
            if (oldestKey != null) {
                runCatching { loadedEngines.remove(oldestKey)?.release() }
            }
        }
        val vits = OfflineTtsVitsModelConfig(
            model = File(dir, voice.onnxFile).absolutePath,
            tokens = File(dir, "tokens.txt").absolutePath,
            dataDir = File(dir, "espeak-ng-data").absolutePath
        )
        val modelCfg = OfflineTtsModelConfig(
            vits = vits,
            numThreads = 2,
            provider = "cpu"
        )
        val ttsCfg = OfflineTtsConfig(
            model = modelCfg,
            maxNumSentences = 1
        )
        val tts = OfflineTts(config = ttsCfg)
        loadedEngines[voice.id] = tts
        return tts
    }

    private fun downloadAndExtract(context: Context, voice: BuiltinVoice) {
        val baseDir = File(context.noBackupFilesDir, "voicestudio_models").apply { mkdirs() }
        val targetDir = modelRootDir(context, voice)
        val stageDir = File(baseDir, "${voice.id}.staging")
        val tmpArchive = File(baseDir, "${voice.id}.tar.bz2.part")
        stageDir.deleteRecursively()
        tmpArchive.delete()

        try {
            _downloadStatus.value = "Downloading ${voice.label} (~${voice.sizeMb} MB)..."
            val req = Request.Builder().url(voice.url).get().build()
            val digest = MessageDigest.getInstance("SHA-256")
            downloadHttp.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IOException("Voice download failed (HTTP ${resp.code})")
                }
                val body = resp.body ?: throw IOException("Empty download response")
                val total = body.contentLength()
                var readTotal = 0L
                body.byteStream().use { input ->
                    FileOutputStream(tmpArchive).use { output ->
                        val buf = ByteArray(64 * 1024)
                        while (true) {
                            val n = input.read(buf)
                            if (n <= 0) break
                            output.write(buf, 0, n)
                            digest.update(buf, 0, n)
                            readTotal += n
                            if (total > 0) {
                                val pct = ((readTotal * 100) / total).toInt().coerceIn(0, 100)
                                _downloadStatus.value = "Downloading ${voice.label} ($pct%)"
                            }
                        }
                    }
                }
            }

            val actualSha = digest.digest().joinToString("") { "%02x".format(it) }
            if (!actualSha.equals(voice.sha256, ignoreCase = true)) {
                throw IOException("Checksum mismatch for ${voice.id}")
            }

            _downloadStatus.value = "Preparing ${voice.label}..."
            stageDir.mkdirs()
            val stageRootCanonical = stageDir.canonicalPath + File.separator
            val prefix = voice.archiveDir.trimEnd('/') + "/"

            BufferedInputStream(tmpArchive.inputStream()).use { rawIn ->
                BZip2CompressorInputStream(rawIn).use { bzIn ->
                    TarArchiveInputStream(bzIn).use { tarIn ->
                        while (true) {
                            val entry = tarIn.nextEntry ?: break
                            if (entry.isSymbolicLink || entry.isLink) continue
                            val rel = entry.name.removePrefix("./").removePrefix(prefix)
                            if (rel.isBlank()) continue
                            val outFile = File(stageDir, rel)
                            val canon = outFile.canonicalPath
                            if (canon != stageDir.canonicalPath && !canon.startsWith(stageRootCanonical)) {
                                throw IOException("Unsafe archive path: ${entry.name}")
                            }
                            if (entry.isDirectory) {
                                outFile.mkdirs()
                            } else {
                                outFile.parentFile?.mkdirs()
                                FileOutputStream(outFile).use { tarIn.copyTo(it) }
                            }
                        }
                    }
                }
            }

            File(stageDir, ".verified").writeText(voice.sha256)
            targetDir.deleteRecursively()
            if (!stageDir.renameTo(targetDir)) {
                stageDir.copyRecursively(targetDir, overwrite = true)
                stageDir.deleteRecursively()
            }
        } catch (e: CancellationException) {
            throw e
        } finally {
            tmpArchive.delete()
            stageDir.deleteRecursively()
            _downloadStatus.value = null
        }
    }

    private fun modelRootDir(context: Context, voice: BuiltinVoice): File =
        File(File(context.noBackupFilesDir, "voicestudio_models"), voice.id)
}
