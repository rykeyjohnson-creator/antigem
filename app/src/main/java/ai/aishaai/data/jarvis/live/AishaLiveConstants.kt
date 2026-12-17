package ai.aishaai.data.jarvis.live

/**
 * Constants and configuration defaults for Aisha's 24x7 Gemini Live real-time audio engine,
 * ported from Aisha Round 15 (`GeminiLiveModels.kt`).
 */
object AishaLiveConstants {
    const val MODEL_3_1_FLASH = "models/gemini-3.1-flash-live-preview"
    const val MODEL_3_8_LIVE = "models/gemini-3.8-live"
    const val MODEL_3_1_FLASH_AGENT = "models/gemini-3.1-flash-agent"
    const val MODEL_2_0_FLASH = MODEL_3_1_FLASH
    const val MODEL_2_0_FLASH_REALTIME = MODEL_3_1_FLASH

    const val RELEASE_API_KEY = ""

    const val DEFAULT_MODEL = MODEL_3_1_FLASH

    val SUPPORTED_MODELS = listOf(
        MODEL_3_1_FLASH,
        MODEL_3_8_LIVE,
        MODEL_3_1_FLASH_AGENT
    )

    const val DEFAULT_VOICE = "Kore"

    val SUPPORTED_VOICES = listOf(
        "Aoede",
        "Charon",
        "Kore",
        "Fenrir",
        "Puck",
        "Leda",
        "Orus",
        "Zephyr"
    )

    const val DEFAULT_LANGUAGE = "Hinglish"

    val SUPPORTED_LANGUAGES = listOf(
        "Auto",
        "English",
        "Hindi",
        "Hinglish",
        "Telugu",
        "Tamil",
        "Kannada",
        "Malayalam",
        "Bengali",
        "Marathi",
        "Gujarati",
        "Bhojpuri",
        "Punjabi",
        "Odia",
        "Urdu"
    )

    const val PERSONALITY_ASSISTANT = "Aisha Pro"
    const val PERSONALITY_TECHGPT_X = "Aisha Mode"
    const val PERSONALITY_GIRLFRIEND = "Girlfriend Mode"
    const val PERSONALITY_BOYFRIEND = "Boyfriend Mode"
    const val PERSONALITY_COMPANION = "Companion Mode"
    const val PERSONALITY_FOCUS = "Focus Mode"
    const val PERSONALITY_PROFESSIONAL = "Professional Mode"

    val SUPPORTED_PERSONALITIES = listOf(
        PERSONALITY_ASSISTANT,
        PERSONALITY_TECHGPT_X,
        PERSONALITY_GIRLFRIEND,
        PERSONALITY_BOYFRIEND,
        PERSONALITY_COMPANION,
        PERSONALITY_FOCUS,
        PERSONALITY_PROFESSIONAL
    )

    const val WS_BASE_URL =
        "wss://generativelanguage.googleapis.com/ws/google.ai.generativelanguage.v1beta.GenerativeService.BidiGenerateContent"

    const val SESSION_RENEWAL_MS = 9 * 60 * 1000L
}
