package ai.aishaai.data.remote

import ai.aishaai.data.jarvis.JarvisAppGuide
import ai.aishaai.data.jarvis.JarvisMcp
import ai.aishaai.data.jarvis.JarvisPreferences
import ai.aishaai.data.jarvis.JarvisSkill
import ai.aishaai.data.voicestudio.VoiceStudioClient
import ai.aishaai.data.voicestudio.VoiceStudioLocalEngine
import ai.aishaai.data.voicestudio.VoiceStudioPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceStudioAndJarvisIntegrationTest {

    @Test
    fun voiceStudioDefaultsToZeroConfigBuiltinMode() {
        assertEquals("builtin", VoiceStudioPreferences.mode.default)
        assertEquals("", VoiceStudioPreferences.serverUrl.default)
        assertEquals("auto", VoiceStudioPreferences.language.default)
        assertTrue(VoiceStudioClient.isConfigured())
    }

    @Test
    fun wavEncoderProducesValidPcm16RiffHeaderAndClampsSamples() {
        val wav = VoiceStudioLocalEngine.encodePcm16Wav(floatArrayOf(0f, 1.5f, -1.5f), 22050)
        assertEquals(44 + 6, wav.size)
        assertEquals("RIFF", String(wav.copyOfRange(0, 4), Charsets.US_ASCII))
        assertEquals("WAVE", String(wav.copyOfRange(8, 12), Charsets.US_ASCII))
        val sampleRate = (wav[24].toInt() and 0xFF) or
            ((wav[25].toInt() and 0xFF) shl 8) or
            ((wav[26].toInt() and 0xFF) shl 16) or
            ((wav[27].toInt() and 0xFF) shl 24)
        assertEquals(22050, sampleRate)
    }

    @Test
    fun builtinVoiceRoutingRespectsDevanagariAndPreferences() {
        assertEquals("priyamvada", VoiceStudioLocalEngine.resolveVoice("नमस्ते दुनिया", "amy", "en").id)
        assertEquals("rohan", VoiceStudioLocalEngine.resolveVoice("नमस्ते", "rohan", "hi").id)
        assertEquals("priyamvada", VoiceStudioLocalEngine.resolveVoice("Namaste", null, "hi").id)
        assertEquals("amy", VoiceStudioLocalEngine.resolveVoice("Hello Aisha", null, "en").id)
    }

    @Test
    fun jarvisDefaultsLinkCallAgentToVoiceStudio24x7WithoutGeminiKey() {
        assertTrue(JarvisPreferences.enabled.default)
        assertEquals("voicestudio", JarvisPreferences.ttsEngine.default)
        assertFalse(JarvisPreferences.liveEnabled.default)
        assertTrue(JarvisPreferences.live24x7.default)
        assertTrue(JarvisPreferences.autoSend.default)
        assertEquals("always", JarvisPreferences.listenAfter.default)
    }

    @Test
    fun bridgeExposesAllBuiltInMcpServersWithoutJarvisRecursion() {
        val servers = AndroidLocalBridgeServer.instance.mcpServerNames().toSet()
        assertFalse(servers.contains(AndroidLocalBridgeServer.JARVIS_MCP_NAME))
        assertTrue(servers.containsAll(setOf(
            "browser_mcp",
            "terminal_mcp",
            "android_automation_mcp",
            "notes_mcp",
            "theme_mcp",
            "language_mcp",
            "pet_mcp",
            "mini_app_developer_mcp",
            "custom_plugin_developer_mcp",
            "google_flow_mcp",
            "network_mcp"
        )))
    }

    @Test
    fun jarvisMcpExposesMcpBridgeAndVoiceStudioTools() {
        val tools = JarvisMcp.tools()
        val names = (0 until tools.length()).map { tools.getJSONObject(it).getString("name") }.toSet()
        assertTrue("jarvis_mcp_list_tools" in names)
        assertTrue("jarvis_mcp_call" in names)
        assertTrue("voicestudio_list_voices" in names)
        assertTrue("voicestudio_generate_voiceover" in names)
    }

    @Test
    fun systemPromptAndAppGuideCoverFullSystemAndMcpControl() {
        val guide = JarvisSkill.guide()
        assertTrue(guide.contains("jarvis_mcp_call"))
        assertTrue(guide.contains("VoiceStudio"))
        assertTrue(guide.contains("opencode"))
        assertTrue(guide.contains("android_automation_mcp"))
        val vsHits = JarvisAppGuide.lookup("voicestudio")
        assertTrue(vsHits.isNotEmpty())
        assertEquals("voicestudio", vsHits.first().topic)
    }
}
