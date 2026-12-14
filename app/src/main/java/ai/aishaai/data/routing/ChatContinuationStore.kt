package ai.aishaai.data.routing

import android.content.Context
import ai.aishaai.domain.model.AgentKind
import ai.aishaai.domain.model.ChatMessage
import ai.aishaai.domain.model.MessageRole
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

@Serializable
data class ContinuationSegment(
    val agent: AgentKind,
    val sessionId: String,
    val modelId: String,
    val notice: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
data class ContinuationThread(
    val rootChatId: String,
    val rootAgent: AgentKind,
    val segments: List<ContinuationSegment> = emptyList()
)

/**
 * Links a root conversation (such as an Antigravity chat) to one or more OpenCode/OpenRouter fallback sessions
 * so the user stays in the exact same chat timeline without copying raw tool-call history across models.
 */
object ChatContinuationStore {

    private const val PREFS = "aisha_chat_continuations"
    private const val KEY_THREADS = "threads_json"
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Volatile
    private var appContext: Context? = null

    private val _threads = MutableStateFlow<Map<String, ContinuationThread>>(emptyMap())
    val threads: StateFlow<Map<String, ContinuationThread>> = _threads.asStateFlow()

    /** In-memory snapshots of earlier segment messages + inline switch lines, keyed by rootChatId. */
    private val _archivedMessages = MutableStateFlow<Map<String, List<ChatMessage>>>(emptyMap())
    val archivedMessages: StateFlow<Map<String, List<ChatMessage>>> = _archivedMessages.asStateFlow()

    private val _version = MutableStateFlow(0L)
    val version: StateFlow<Long> = _version.asStateFlow()

    fun init(context: Context) {
        if (appContext != null) return
        synchronized(this) {
            if (appContext != null) return
            val ctx = context.applicationContext
            appContext = ctx
            val raw = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_THREADS, null)
            if (!raw.isNullOrBlank()) {
                runCatching {
                    val list = json.decodeFromString<List<ContinuationThread>>(raw)
                    _threads.value = list.associateBy { it.rootChatId }
                }
            }
            loadArchivedSnapshots(ctx)
        }
    }

    private fun archiveFile(ctx: Context, rootChatId: String): java.io.File {
        val safe = rootChatId.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val dir = java.io.File(ctx.filesDir, "aisha_continuation_msgs").apply { mkdirs() }
        return java.io.File(dir, "$safe.json")
    }

    private fun loadArchivedSnapshots(ctx: Context) {
        val dir = java.io.File(ctx.filesDir, "aisha_continuation_msgs")
        if (!dir.isDirectory) return
        val map = HashMap<String, List<ChatMessage>>()
        for (rootId in _threads.value.keys) {
            val f = archiveFile(ctx, rootId)
            if (!f.isFile) continue
            runCatching {
                map[rootId] = json.decodeFromString<List<ChatMessage>>(f.readText())
            }
        }
        if (map.isNotEmpty()) {
            _archivedMessages.value = map
            _version.value = _version.value + 1L
        }
    }

    private fun persistArchive(rootChatId: String, list: List<ChatMessage>) {
        val ctx = appContext ?: return
        runCatching {
            val compact = list.map { msg ->
                if (msg.attachments.none { !it.base64.isNullOrBlank() }) msg
                else msg.copy(attachments = msg.attachments.map { it.copy(base64 = null) })
            }
            archiveFile(ctx, rootChatId).writeText(json.encodeToString(compact))
        }
    }

    private fun persist(map: Map<String, ContinuationThread>) {
        _threads.value = map
        _version.value = _version.value + 1L
        appContext?.getSharedPreferences(PREFS, Context.MODE_PRIVATE)?.edit()
            ?.putString(KEY_THREADS, json.encodeToString(map.values.toList()))
            ?.apply()
    }

    fun threadFor(rootChatId: String?): ContinuationThread? =
        if (rootChatId.isNullOrBlank()) null else _threads.value[rootChatId]

    fun threadForSession(sessionId: String?): ContinuationThread? {
        if (sessionId.isNullOrBlank()) return null
        return _threads.value[sessionId]
            ?: _threads.value.values.firstOrNull { t -> t.segments.any { it.sessionId == sessionId } }
    }

    fun activeSegment(rootChatId: String?): ContinuationSegment? =
        threadFor(rootChatId)?.segments?.lastOrNull()

    fun updateLatestSegmentModel(rootChatId: String, modelId: String, notice: String? = null) {
        val current = _threads.value.toMutableMap()
        val existing = current[rootChatId] ?: return
        val last = existing.segments.lastOrNull() ?: return
        val updatedLast = last.copy(modelId = modelId, notice = notice ?: last.notice)
        current[rootChatId] = existing.copy(segments = existing.segments.dropLast(1) + updatedLast)
        persist(current)
    }

    /** Every continuation child session id (to hide duplicate child rows from the sidebar). */
    fun hiddenChildSessionIds(): Set<String> {
        val hidden = HashSet<String>()
        for (t in _threads.value.values) {
            for (s in t.segments) {
                if (s.sessionId != t.rootChatId) hidden.add(s.sessionId)
            }
        }
        return hidden
    }

    fun appendSegment(
        rootChatId: String,
        rootAgent: AgentKind,
        segment: ContinuationSegment,
        snapshotBeforeSwitch: List<ChatMessage>,
        notices: List<String> = emptyList()
    ) {
        val current = _threads.value.toMutableMap()
        val existing = current[rootChatId] ?: ContinuationThread(rootChatId = rootChatId, rootAgent = rootAgent)
        val updated = existing.copy(segments = existing.segments + segment)
        current[rootChatId] = updated
        persist(current)

        val arch = _archivedMessages.value.toMutableMap()
        val existingMsgs = arch[rootChatId].orEmpty()
        val existingIds = existingMsgs.map { it.id }.toHashSet()
        val newMsgs = snapshotBeforeSwitch
            .filter { it.id !in existingIds && !it.id.startsWith("handoff_") }
            .map { it.copy(conversationId = rootChatId, isStreaming = false) }
        val noticeMsgs = notices.filter { it.isNotBlank() }.mapIndexed { idx, line ->
            ChatMessage(
                id = "sys_switch_${System.currentTimeMillis()}_${idx}_${UUID.randomUUID().toString().take(6)}",
                conversationId = rootChatId,
                role = MessageRole.SYSTEM,
                content = line,
                createdAt = System.currentTimeMillis() + idx
            )
        }
        val updatedArch = existingMsgs + newMsgs + noticeMsgs
        arch[rootChatId] = updatedArch
        _archivedMessages.value = arch
        persistArchive(rootChatId, updatedArch)
        _version.value = _version.value + 1L
    }

    fun appendNotice(
        rootChatId: String,
        line: String,
        snapshotBeforeNotice: List<ChatMessage> = emptyList()
    ) {
        if (rootChatId.isBlank() || line.isBlank()) return
        val arch = _archivedMessages.value.toMutableMap()
        val list = arch[rootChatId].orEmpty()
        val existingIds = list.map { it.id }.toHashSet()
        val newMsgs = snapshotBeforeNotice
            .filter { it.id !in existingIds && !isHiddenHandoffPrompt(it) }
            .map { it.copy(conversationId = rootChatId, isStreaming = false) }
        val notice = ChatMessage(
            id = "sys_note_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}",
            conversationId = rootChatId,
            role = MessageRole.SYSTEM,
            content = line,
            createdAt = System.currentTimeMillis()
        )
        val updatedArch = list + newMsgs + notice
        arch[rootChatId] = updatedArch
        _archivedMessages.value = arch
        persistArchive(rootChatId, updatedArch)
        _version.value = _version.value + 1L
    }

    fun combinedMessages(rootChatId: String, liveMessages: List<ChatMessage>): List<ChatMessage> {
        val archived = _archivedMessages.value[rootChatId].orEmpty()
        if (archived.isEmpty()) return liveMessages
        val archivedIds = archived.map { it.id }.toHashSet()
        val tail = liveMessages.filter {
            it.id !in archivedIds && !isHiddenHandoffPrompt(it)
        }.map { it.copy(conversationId = rootChatId) }
        return archived + tail
    }

    fun isHiddenHandoffPrompt(msg: ChatMessage): Boolean =
        msg.role == MessageRole.USER && msg.content.trimStart().startsWith("[Context Handoff Summary")

    fun deleteThread(chatId: String) {
        val current = _threads.value.toMutableMap()
        if (current.remove(chatId) != null) persist(current)
        val arch = _archivedMessages.value.toMutableMap()
        if (arch.remove(chatId) != null) _archivedMessages.value = arch
        appContext?.let { runCatching { archiveFile(it, chatId).delete() } }
    }
}
