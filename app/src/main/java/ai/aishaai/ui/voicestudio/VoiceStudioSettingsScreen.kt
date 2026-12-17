package ai.aishaai.ui.voicestudio

import ai.aishaai.data.voicestudio.GeneratedAudio
import ai.aishaai.data.voicestudio.VoiceProfile
import ai.aishaai.data.voicestudio.VoiceStudioClient
import ai.aishaai.data.voicestudio.VoiceStudioLocalEngine
import ai.aishaai.data.voicestudio.VoiceStudioPreferences
import ai.aishaai.i18n.L
import ai.aishaai.ui.components.bouncyVerticalScroll
import ai.aishaai.ui.settings.SettingsSection
import ai.aishaai.ui.settings.search.SearchableSetting
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.util.Locale

private val VoiceStudioAccent = Color(0xFF22D3EE)

/**
 * Settings and 2D animation voiceover generator for the VoiceStudio FastAPI server.
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun VoiceStudioSettingsScreen(
    cardBg: Color,
    cardBorder: BorderStroke,
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    remember(context) { VoiceStudioPreferences.ensureInit(context) }

    var profiles by remember { mutableStateOf<List<VoiceProfile>>(emptyList()) }
    var voices by remember { mutableStateOf<List<String>>(emptyList()) }

    DisposableEffect(Unit) {
        onDispose { VoiceStudioClient.stopPlayback() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .bouncyVerticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ServerConnectionCard(
            cardBg = cardBg,
            cardBorder = cardBorder,
            onSynced = { loadedProfiles, loadedVoices ->
                profiles = loadedProfiles
                voices = loadedVoices
            }
        )
        VoiceStyleCard(
            cardBg = cardBg,
            cardBorder = cardBorder,
            profiles = profiles,
            voices = voices
        )
        VoiceoverGeneratorCard(
            cardBg = cardBg,
            cardBorder = cardBorder
        )
    }
}

@Composable
private fun ServerConnectionCard(
    cardBg: Color,
    cardBorder: BorderStroke,
    onSynced: (List<VoiceProfile>, List<String>) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = VoiceStudioPreferences
    val mode by prefs.mode.state.collectAsState()
    val serverUrl by prefs.serverUrl.state.collectAsState()
    val apiKey by prefs.apiKey.state.collectAsState()
    val presetVoice by prefs.presetVoice.state.collectAsState()
    val downloadStatus by VoiceStudioLocalEngine.downloadStatus.collectAsState()

    var showApiKey by remember { mutableStateOf(false) }
    var testing by remember { mutableStateOf(false) }
    var downloadingId by remember { mutableStateOf<String?>(null) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var statusError by remember { mutableStateOf(false) }

    VCard(cardBg, cardBorder, L.voiceStudio.modeTitle) {
        VChips(
            options = listOf(
                "builtin" to L.voiceStudio.modeBuiltin,
                "server" to L.voiceStudio.modeServer
            ),
            selected = if (mode == "server") "server" else "builtin"
        ) { nextMode ->
            prefs.mode.set(nextMode)
            statusText = null
            statusError = false
        }
        if (mode != "server") {
            VHint(L.voiceStudio.builtinReadyHint)
            downloadStatus?.let { msg ->
                Text(msg, fontSize = 12.sp, color = VoiceStudioAccent)
            }
            VoiceStudioLocalEngine.VOICES.forEach { v ->
                val installed = remember(v.id, downloadStatus, downloadingId) {
                    VoiceStudioLocalEngine.isVoiceInstalled(context, v.id)
                }
                val isSelected = presetVoice.equals(v.id, ignoreCase = true)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = if (isSelected) 0.08f else 0.04f))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(v.label, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Text(
                            if (installed) L.voiceStudio.readyBadge else "${v.sizeMb} MB · Auto-download on first speak",
                            fontSize = 11.sp,
                            color = if (installed) Color(0xFF22C55E) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                        )
                    }
                    OutlinedButton(
                        enabled = downloadingId == null,
                        onClick = {
                            if (installed) {
                                prefs.presetVoice.set(v.id)
                                prefs.language.set(v.language)
                            } else {
                                downloadingId = v.id
                                statusText = null
                                scope.launch {
                                    runCatching { VoiceStudioLocalEngine.ensureVoiceReady(context, v.id) }
                                        .onSuccess {
                                            prefs.presetVoice.set(v.id)
                                            statusError = false
                                            statusText = "${v.label} is ready."
                                        }
                                        .onFailure {
                                            statusError = true
                                            statusText = it.message ?: "Download failed"
                                        }
                                    downloadingId = null
                                }
                            }
                        }
                    ) {
                        Text(
                            when {
                                downloadingId == v.id -> L.voiceStudio.testingConnection
                                installed && isSelected -> "Active"
                                installed -> "Use"
                                else -> L.voiceStudio.downloadVoice
                            },
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }

    if (mode == "server") VCard(cardBg, cardBorder, L.voiceStudio.serverConnectionTitle) {
        SearchableSetting(
            SettingsSection.VOICESTUDIO,
            L.voiceStudio.serverUrl,
            hint = L.voiceStudio.serverUrlHint,
            keywords = "voicestudio server url host port"
        ) {
            VField(
                label = L.voiceStudio.serverUrl,
                value = serverUrl,
                placeholder = "http://192.168.1.50:8000"
            ) { prefs.serverUrl.set(it) }
        }
        VHint(L.voiceStudio.serverUrlHint)

        SearchableSetting(
            SettingsSection.VOICESTUDIO,
            L.voiceStudio.apiKey,
            hint = L.voiceStudio.apiKeyHint,
            keywords = "voicestudio api key token bearer"
        ) {
            OutlinedTextField(
                value = apiKey,
                onValueChange = { prefs.apiKey.set(it) },
                label = { Text(L.voiceStudio.apiKey, fontSize = 12.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showApiKey = !showApiKey }) {
                        Icon(
                            imageVector = if (showApiKey) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = null
                        )
                    }
                }
            )
        }
        VHint(L.voiceStudio.apiKeyHint)

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                enabled = !testing && serverUrl.isNotBlank(),
                onClick = {
                    testing = true
                    statusText = null
                    scope.launch {
                        val connResult = VoiceStudioClient.testConnection(context)
                        if (connResult.isSuccess) {
                            val loadedProfiles = VoiceStudioClient.fetchProfiles(context).getOrDefault(emptyList())
                            val loadedVoices = VoiceStudioClient.fetchVoices(context).getOrDefault(emptyList())
                            onSynced(loadedProfiles, loadedVoices)
                            statusError = false
                            statusText = connResult.getOrThrow().detail
                        } else {
                            statusError = true
                            statusText = connResult.exceptionOrNull()?.message ?: "Connection failed"
                        }
                        testing = false
                    }
                }
            ) {
                if (testing) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(L.voiceStudio.testingConnection, fontSize = 13.sp)
                } else {
                    Text(L.voiceStudio.testAndFetchVoices, fontSize = 13.sp)
                }
            }
        }

        statusText?.let { msg ->
            val bannerColor = if (statusError) MaterialTheme.colorScheme.error else Color(0xFF22C55E)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(bannerColor.copy(alpha = 0.12f))
                    .border(1.dp, bannerColor.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                    .padding(10.dp)
            ) {
                Text(msg, fontSize = 12.sp, color = bannerColor)
            }
        }

        VHint(L.voiceStudio.serverSetupHint)
    } else if (statusText != null) {
        val bannerColor = if (statusError) MaterialTheme.colorScheme.error else Color(0xFF22C55E)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(bannerColor.copy(alpha = 0.12f))
                .border(1.dp, bannerColor.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                .padding(10.dp)
        ) {
            Text(statusText!!, fontSize = 12.sp, color = bannerColor)
        }
    }
}

@Composable
private fun VoiceStyleCard(
    cardBg: Color,
    cardBorder: BorderStroke,
    profiles: List<VoiceProfile>,
    voices: List<String>
) {
    val prefs = VoiceStudioPreferences
    val profileId by prefs.profileId.state.collectAsState()
    val profileName by prefs.profileName.state.collectAsState()
    val presetVoice by prefs.presetVoice.state.collectAsState()
    val language by prefs.language.state.collectAsState()
    val engine by prefs.engine.state.collectAsState()
    val speed by prefs.speed.state.collectAsState()
    val outputFormat by prefs.outputFormat.state.collectAsState()
    val emotion by prefs.emotion.state.collectAsState()
    val outputFolder by prefs.outputFolder.state.collectAsState()

    var profileMenuOpen by remember { mutableStateOf(false) }

    VCard(cardBg, cardBorder, L.voiceStudio.voiceAndStyleTitle) {
        SearchableSetting(
            SettingsSection.VOICESTUDIO,
            L.voiceStudio.voiceProfile,
            hint = L.voiceStudio.voiceProfileHint,
            keywords = "voicestudio profile voice clone character"
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(L.voiceStudio.voiceProfile, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                val profileOptions = buildList {
                    add("" to L.voiceStudio.defaultProfile)
                    profiles.forEach { add(it.id to it.name) }
                    if (profileId.isNotBlank() && profiles.none { it.id == profileId }) {
                        add(profileId to profileName.ifBlank { profileId })
                    }
                }
                VChips(profileOptions, profileId) { id ->
                    val label = profileOptions.firstOrNull { it.first == id }?.second.orEmpty()
                    prefs.profileId.set(id)
                    prefs.profileName.set(if (id.isBlank()) "" else label)
                }
                if (profiles.isNotEmpty()) {
                    Box {
                        val currentLabel = if (profileId.isBlank()) L.voiceStudio.defaultProfile
                        else profileName.ifBlank { profileId }
                        OutlinedButton(onClick = { profileMenuOpen = true }) {
                            Text(currentLabel, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.Outlined.ArrowDropDown, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        DropdownMenu(expanded = profileMenuOpen, onDismissRequest = { profileMenuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text(L.voiceStudio.defaultProfile, fontSize = 13.sp) },
                                onClick = {
                                    prefs.profileId.set("")
                                    prefs.profileName.set("")
                                    profileMenuOpen = false
                                }
                            )
                            profiles.forEach { p ->
                                val sub = listOf(p.language, p.description).filter { it.isNotBlank() }.joinToString(" · ")
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(p.name, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                            if (sub.isNotBlank()) {
                                                Text(sub, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                    },
                                    onClick = {
                                        prefs.profileId.set(p.id)
                                        prefs.profileName.set(p.name)
                                        profileMenuOpen = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
        VHint(L.voiceStudio.voiceProfileHint)

        SearchableSetting(
            SettingsSection.VOICESTUDIO,
            L.voiceStudio.presetVoice,
            hint = L.voiceStudio.presetVoiceHint,
            keywords = "voicestudio preset voice speaker"
        ) {
            VField(L.voiceStudio.presetVoice, presetVoice, placeholder = "default") { prefs.presetVoice.set(it) }
        }
        if (voices.isNotEmpty()) {
            VChips(voices.map { it to it }, presetVoice) { prefs.presetVoice.set(it) }
        }
        VHint(L.voiceStudio.presetVoiceHint)

        SearchableSetting(
            SettingsSection.VOICESTUDIO,
            L.voiceStudio.language,
            keywords = "voicestudio language locale en hi auto"
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(L.voiceStudio.language, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                VChips(
                    listOf(
                        "en" to "en",
                        "hi" to "hi",
                        "ja" to "ja",
                        "es" to "es",
                        "fr" to "fr",
                        "de" to "de",
                        "zh" to "zh",
                        "auto" to L.voiceStudio.languageAuto
                    ),
                    language
                ) { prefs.language.set(it) }
            }
        }

        SearchableSetting(
            SettingsSection.VOICESTUDIO,
            L.voiceStudio.engine,
            hint = L.voiceStudio.engineHint,
            keywords = "voicestudio engine omnivoice voxcpm2 cosyvoice"
        ) {
            VField(L.voiceStudio.engine, engine, placeholder = "omnivoice") { prefs.engine.set(it) }
        }
        VHint(L.voiceStudio.engineHint)

        SearchableSetting(
            SettingsSection.VOICESTUDIO,
            L.voiceStudio.speed,
            keywords = "voicestudio speed rate tempo"
        ) {
            VSlider(
                label = L.voiceStudio.speed,
                value = speed,
                range = 0.5f..2.0f,
                shown = String.format(Locale.US, "%.2fx", speed)
            ) { prefs.speed.set(it) }
        }

        SearchableSetting(
            SettingsSection.VOICESTUDIO,
            L.voiceStudio.outputFormat,
            keywords = "voicestudio format wav mp3"
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(L.voiceStudio.outputFormat, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                VChips(listOf("wav" to "WAV", "mp3" to "MP3"), outputFormat) { prefs.outputFormat.set(it) }
            }
        }

        SearchableSetting(
            SettingsSection.VOICESTUDIO,
            L.voiceStudio.defaultEmotion,
            hint = L.voiceStudio.defaultEmotionHint,
            keywords = "voicestudio emotion instruct style acting"
        ) {
            VField(L.voiceStudio.defaultEmotion, emotion, placeholder = "happy, energetic") { prefs.emotion.set(it) }
        }
        VHint(L.voiceStudio.defaultEmotionHint)

        SearchableSetting(
            SettingsSection.VOICESTUDIO,
            L.voiceStudio.outputFolder,
            hint = L.voiceStudio.outputFolderHint,
            keywords = "voicestudio output folder directory path"
        ) {
            VField(L.voiceStudio.outputFolder, outputFolder, placeholder = "filesDir/voiceovers") { prefs.outputFolder.set(it) }
        }
        VHint(L.voiceStudio.outputFolderHint)
    }
}

@Composable
private fun VoiceoverGeneratorCard(
    cardBg: Color,
    cardBorder: BorderStroke
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val mode by VoiceStudioPreferences.mode.state.collectAsState()
    val serverUrl by VoiceStudioPreferences.serverUrl.state.collectAsState()
    val isReady = mode != "server" || serverUrl.isNotBlank()
    val isPlaying by VoiceStudioClient.isPlaying.collectAsState()

    var dialogue by remember { mutableStateOf("") }
    var fileName by remember { mutableStateOf("") }
    var emotionOverride by remember { mutableStateOf("") }
    var generating by remember { mutableStateOf(false) }
    var lastAudio by remember { mutableStateOf<GeneratedAudio?>(null) }
    var genError by remember { mutableStateOf<String?>(null) }

    VCard(cardBg, cardBorder, L.voiceStudio.generatorTitle) {
        SearchableSetting(
            SettingsSection.VOICESTUDIO,
            L.voiceStudio.dialogueText,
            hint = L.voiceStudio.dialogueTextHint,
            keywords = "voicestudio dialogue script voiceover 2d animation"
        ) {
            OutlinedTextField(
                value = dialogue,
                onValueChange = { dialogue = it },
                label = { Text(L.voiceStudio.dialogueText, fontSize = 12.sp) },
                placeholder = { Text(L.voiceStudio.dialogueTextHint, fontSize = 12.sp) },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth()
            )
        }

        SearchableSetting(
            SettingsSection.VOICESTUDIO,
            L.voiceStudio.fileName,
            hint = L.voiceStudio.fileNameHint,
            keywords = "voicestudio filename output file"
        ) {
            VField(L.voiceStudio.fileName, fileName, placeholder = "scene01_hero_line01") { fileName = it }
        }
        VHint(L.voiceStudio.fileNameHint)

        SearchableSetting(
            SettingsSection.VOICESTUDIO,
            L.voiceStudio.emotionOverride,
            hint = L.voiceStudio.emotionOverrideHint,
            keywords = "voicestudio emotion override acting"
        ) {
            VField(L.voiceStudio.emotionOverride, emotionOverride, placeholder = "excited, shouting") { emotionOverride = it }
        }
        VHint(L.voiceStudio.emotionOverrideHint)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                enabled = !generating && dialogue.isNotBlank() && isReady,
                onClick = {
                    generating = true
                    genError = null
                    scope.launch {
                        val res = VoiceStudioClient.generateAndSave(
                            context = context,
                            text = dialogue,
                            fileName = fileName.takeIf { it.isNotBlank() },
                            emotion = emotionOverride.takeIf { it.isNotBlank() }
                        )
                        if (res.isSuccess) {
                            lastAudio = res.getOrThrow()
                        } else {
                            genError = res.exceptionOrNull()?.message ?: "Generation failed"
                        }
                        generating = false
                    }
                }
            ) {
                if (generating) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(L.voiceStudio.generating, fontSize = 13.sp)
                } else {
                    Icon(Icons.Outlined.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(L.voiceStudio.generateVoiceover, fontSize = 13.sp)
                }
            }

            OutlinedButton(
                enabled = lastAudio != null || isPlaying,
                onClick = {
                    if (isPlaying) {
                        VoiceStudioClient.stopPlayback()
                    } else {
                        lastAudio?.let { VoiceStudioClient.playFile(it.file) }
                    }
                }
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Outlined.Stop else Icons.Outlined.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(if (isPlaying) L.voiceStudio.stop else L.voiceStudio.play, fontSize = 13.sp)
            }
        }

        genError?.let { err ->
            Text(err, fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
        }

        lastAudio?.let { audio ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "${L.voiceStudio.savedFile}: ${audio.file.absolutePath}",
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                )
                val durText = audio.durationSec.takeIf { it.isNotBlank() }?.let { "${it}s" } ?: "${audio.bytes / 1024} KB"
                Text(
                    text = "${L.voiceStudio.duration}: $durText · ${audio.format.uppercase()}",
                    fontSize = 11.5.sp,
                    color = VoiceStudioAccent
                )
            }
        }
    }
}

@Composable
private fun VCard(
    bg: Color,
    border: BorderStroke,
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = bg),
        border = border
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (title.isNotBlank()) {
                Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = VoiceStudioAccent)
            }
            content()
        }
    }
}

@Composable
private fun VField(
    label: String,
    value: String,
    placeholder: String = "",
    onChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label, fontSize = 12.sp) },
        placeholder = if (placeholder.isNotBlank()) ({ Text(placeholder, fontSize = 12.sp) }) else null,
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun VChips(
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit
) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (value, label) ->
            FilterChip(
                selected = selected == value,
                onClick = { onSelect(value) },
                label = { Text(label, fontSize = 12.sp) }
            )
        }
    }
}

@Composable
private fun VSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    shown: String,
    onChange: (Float) -> Unit
) {
    Column {
        Row {
            Text(label, fontSize = 13.sp, modifier = Modifier.weight(1f))
            Text(shown, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        }
        Spacer(Modifier.height(2.dp))
        Slider(value = value.coerceIn(range), onValueChange = onChange, valueRange = range)
    }
}

@Composable
private fun VHint(text: String) {
    Text(
        text = text,
        fontSize = 11.5.sp,
        lineHeight = 16.sp,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
    )
}
