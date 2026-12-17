package ai.aishaai.data.voicestudio

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Persisted settings for the VoiceStudio TTS & 2D animation voiceover integration.
 * Values are backed by SharedPreferences ("voicestudio_prefs") and exposed as StateFlows.
 */
object VoiceStudioPreferences {
    private const val PREFS_NAME = "voicestudio_prefs"

    @Volatile
    private var sp: SharedPreferences? = null

    /** One persisted setting with a live [StateFlow] and synchronous [value] getter. */
    class Pref<T : Any>(val key: String, val default: T) {
        val flow = MutableStateFlow(default)
        val state: StateFlow<T> get() = flow
        val value: T get() = flow.value

        fun set(v: T) {
            flow.value = v
            val editor = sp?.edit() ?: return
            when (v) {
                is Boolean -> editor.putBoolean(key, v)
                is Int -> editor.putInt(key, v)
                is Long -> editor.putLong(key, v)
                is Float -> editor.putFloat(key, v)
                is String -> editor.putString(key, v)
                else -> {}
            }
            editor.apply()
        }

        @Suppress("UNCHECKED_CAST")
        internal fun load(p: SharedPreferences) {
            val d = default
            flow.value = when (d) {
                is Boolean -> p.getBoolean(key, d)
                is Int -> p.getInt(key, d)
                is Long -> p.getLong(key, d)
                is Float -> p.getFloat(key, d)
                is String -> p.getString(key, d) ?: d
                else -> d
            } as T
        }
    }

    private val all = mutableListOf<Pref<*>>()
    private fun <T : Any> pref(key: String, default: T): Pref<T> = Pref(key, default).also { all += it }

    // ---- server connection
    /** "builtin" (on-device Sherpa-ONNX Piper Hindi/English, zero key/URL) or "server" (custom FastAPI/PC URL). */
    val mode = pref("engine_mode", "builtin")
    /** Base URL of an optional custom VoiceStudio FastAPI server, e.g. http://192.168.1.50:8000. */
    val serverUrl = pref("server_url", "")
    /** Optional bearer token sent only when using a protected custom VoiceStudio server. */
    val apiKey = pref("api_key", "")

    // ---- voice & style
    /** Selected VoiceStudio cloned/custom profile ID; blank uses presetVoice or server default. */
    val profileId = pref("profile_id", "")
    /** Display label of the selected VoiceStudio profile. */
    val profileName = pref("profile_name", "")
    /** OpenAI/preset voice fallback when no cloned profile is selected. */
    val presetVoice = pref("preset_voice", "default")
    /** Target language code (e.g. "auto", "hi", "en"). */
    val language = pref("language", "auto")
    /** Optional backend engine override (e.g. "omnivoice", "voxcpm2", "cosyvoice"); blank = server default. */
    val engine = pref("engine", "")
    /** Playback/synthesis speed multiplier (0.5f..2.0f). */
    val speed = pref("speed", 1.0f)
    /** Optional default emotion or acting instruction for 2D animation dialogue (e.g. "happy, energetic"). */
    val emotion = pref("emotion", "")
    /** Output audio format: "wav" or "mp3". */
    val outputFormat = pref("output_format", "wav")
    /** Custom destination folder for saved voiceovers; blank = app filesDir/voiceovers. */
    val outputFolder = pref("output_folder", "")

    @Synchronized
    fun init(context: Context) {
        if (sp != null) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        sp = prefs
        all.forEach { it.load(prefs) }
    }

    /** Safe initializer for UI/service callers that may run before Application-level init. */
    fun ensureInit(context: Context) {
        if (sp == null) init(context)
    }
}
