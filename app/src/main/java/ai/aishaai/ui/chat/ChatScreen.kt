package ai.aishaai.ui.chat

import ai.aishaai.theme.themeWallpaper
import ai.aishaai.ui.components.ChatToast
import ai.aishaai.ui.components.ChatToastType
import ai.aishaai.ui.components.AppToastHelper
import ai.aishaai.ui.components.rememberFilePickerLauncher
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.util.Log
import android.view.WindowManager
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import ai.aishaai.ui.components.label
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.*
import androidx.compose.runtime.*
import ai.aishaai.data.preferences.AuthPreferences
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.collectAsState
import ai.aishaai.data.daemon.FileNode
import ai.aishaai.data.daemon.IdeApiClient
import ai.aishaai.data.daemon.ProjectItem
import ai.aishaai.data.daemon.IdeDaemonManager
import ai.aishaai.data.agent.claude.ClaudeChatBackend
import ai.aishaai.data.agent.claude.ClaudeStatus
import ai.aishaai.data.agent.codex.CodexState
import ai.aishaai.data.agent.codex.codexProviderOf
import ai.aishaai.domain.model.AiModel
import ai.aishaai.domain.model.ChatMessage
import ai.aishaai.domain.model.MessageRole
import ai.aishaai.domain.model.ToolType
import ai.aishaai.theme.*
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import ai.aishaai.ui.components.ActiveContextSummaryCard
import ai.aishaai.ui.components.AttachmentSelectorBottomSheet
import ai.aishaai.ui.components.ChatInputBar
import ai.aishaai.ui.components.ChatTelemetryDialog
import ai.aishaai.ui.components.LiveSummarizingCard
import ai.aishaai.ui.components.MessageBubble
import ai.aishaai.ui.components.RawPayloadDialog
import ai.aishaai.ui.components.TerminalInspectorDialog
import ai.aishaai.ui.components.LocalTerminalDialog
import ai.aishaai.ui.components.LocalTerminalContent
import ai.aishaai.ui.settings.LocalToolsInstallDialog
import ai.aishaai.data.local.LocalEnvironmentManager
import ai.aishaai.ui.onboarding.FirstSetup
import ai.aishaai.ui.drawer.ChatHistoryDrawer
import ai.aishaai.ui.models.ModelSelectorBottomSheet
import ai.aishaai.ui.models.ThinkingSelectorBottomSheet
import ai.aishaai.ui.settings.SettingsDialog
import ai.aishaai.ui.components.MarkdownBlock
import ai.aishaai.ui.components.MarkdownBlockView
import ai.aishaai.ui.components.isSelectableText
import ai.aishaai.ui.components.isFeedText
import ai.aishaai.ui.components.feedPlainText
import ai.aishaai.ui.components.feedselect.FeedSelectionLayer
import ai.aishaai.ui.components.feedselect.LocalFeedIsland
import ai.aishaai.ui.components.feedselect.LocalFeedItem
import ai.aishaai.ui.components.feedselect.rememberFeedSelectionState
import ai.aishaai.ui.components.parseMarkdownBlocks
import ai.aishaai.ui.components.UserMessageBubble
import ai.aishaai.ui.components.AssistantMessageFooter
import ai.aishaai.ui.components.ThinkingAccordion
import ai.aishaai.ui.components.ConnectionStatusBadge
import ai.aishaai.ui.components.FileLinkHandler
import ai.aishaai.ui.components.LocalFileLinkHandler
import ai.aishaai.ui.components.FileDetailsDialog
import ai.aishaai.ui.components.MarkdownDocViewerModal
import ai.aishaai.ui.components.SharedChatViewerModal
import ai.aishaai.ui.components.SharedChatLoadingDialog
import ai.aishaai.ui.components.ProjectPickerDialog
import ai.aishaai.ui.components.ToolCallExpansionCache
import ai.aishaai.ui.components.CodeBlockExpansionCache
import ai.aishaai.ui.bubble.FloatingChatActivity
import android.app.Activity
import ai.aishaai.ui.drawer.ArtifactsDrawerContent
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.interaction.MutableInteractionSource
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ai.aishaai.ui.cloud.cloudProjectsSection
import ai.aishaai.ui.components.hiddenWhileOffscreen
import ai.aishaai.i18n.L
import ai.aishaai.ui.components.LocalTalkBackOn
import ai.aishaai.ui.components.a11yMinTouchTarget

enum class ScrollDirection { UP, DOWN }

/**
 * Keeps the end of the chat on screen while the agent works ([working]): the scroll is requested in the same
 * composition as the new rows, so it applies in the same layout pass and the end never drops below the screen while a
 * reply grows. It reads the auto-scroll and dragging flags itself: when they flip (every scroll starts and ends with
 * them) only this recomposes, not the chat screen.
 */
@Composable
private fun FollowTail(
    listState: LazyListState,
    // the rows themselves, not their count: a reply growing inside its last row makes a new list of the same size,
    // and the end must be pinned again for it
    rows: List<ChatFeedItem>,
    working: Boolean,
    shouldAutoScroll: () -> Boolean,
    isUserDragging: () -> Boolean
) {
    // a jump to a prompt (prompt list / arrows) pauses following until the list is back at its end
    if (rows.isNotEmpty() && working && shouldAutoScroll() && !isUserDragging() && !PromptJumpHold.holds(listState)) {
        SideEffect { listState.requestScrollToItem(rows.size) }
    }
}

/** How often the chat screen takes message updates while the newest message is off screen (see [pacedMessages]). */
private const val MESSAGE_PACE_MS = 250L

/**
 * The messages for the chat screen. While [slow] (no row of the newest message is on screen: the user reads older
 * messages while a reply may be streaming), updates are passed on at most every [MESSAGE_PACE_MS], always the newest
 * one: the screen and its list rebuild a few times a second instead of on every streamed word. Passed on at once:
 * every update when not [slow], the first list, another chat's list, a list that got shorter or emptied (edit,
 * rewind, reload), and the newest list the moment [slow] ends. Nothing is ever dropped: the last update always
 * arrives, at most [MESSAGE_PACE_MS] late.
 */
private fun pacedMessages(
    source: kotlinx.coroutines.flow.StateFlow<ChatViewModel.ScreenFeed>,
    slow: () -> Boolean
): kotlinx.coroutines.flow.Flow<ChatViewModel.ScreenFeed> = kotlinx.coroutines.flow.channelFlow {
    var sent: ChatViewModel.ScreenFeed? = null
    var sentAt = 0L
    var timer: kotlinx.coroutines.Job? = null
    suspend fun pass(list: ChatViewModel.ScreenFeed) {
        sent = list
        sentAt = android.os.SystemClock.uptimeMillis()
        send(list)
    }
    launch {
        // the newest message came on screen: what was held back follows at once
        snapshotFlow { slow() }.collect { isSlow ->
            if (!isSlow) {
                timer?.cancel()
                timer = null
                val newest = source.value
                if (newest !== sent) pass(newest)
            }
        }
    }
    source.collect { feed ->
        val last = sent
        val list = feed.messages
        val lastList = last?.messages
        // (the loading flag changing passes at once too: it goes with its messages)
        val urgent = last == null || lastList == null || !slow() || feed.loading != last.loading || list.isEmpty() ||
            lastList.isEmpty() || list.size < lastList.size || list.first().conversationId != lastList.first().conversationId
        val wait = MESSAGE_PACE_MS - (android.os.SystemClock.uptimeMillis() - sentAt)
        if (urgent || wait <= 0) {
            timer?.cancel()
            timer = null
            pass(feed)
        } else if (timer == null) {
            timer = launch {
                delay(wait)
                timer = null
                pass(source.value)
            }
        }
    }
}

/**
 * The "+" image picker. Android 10 and newer: unchanged (the phone's gallery or any app that offers images). Android 9
 * and below: Android's own file picker, because many galleries on those phones ignore "pick several" and return one
 * image; the file picker always allows several (long-press the first, then tap more).
 */
private class PickImagesContract : ActivityResultContracts.GetMultipleContents() {
    override fun createIntent(context: android.content.Context, input: String): Intent =
        if (android.os.Build.VERSION.SDK_INT <= android.os.Build.VERSION_CODES.P) {
            Intent(Intent.ACTION_OPEN_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE)
                .setType(input)
                .putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
        } else {
            super.createIntent(context, input)
        }
}

/**
 * Images or files put into the chat box from the keyboard or by Paste become attachments, like ones picked with "+".
 * Top level (passed as `::attachPastedUris`) so ChatScreen's content lambda captures nothing new.
 */
internal fun attachPastedUris(uris: List<Uri>) {
    val vm = ChatViewModelHolder.peek() ?: return
    vm.addAttachmentsFromUris(uris, vm.getApplication())
}

/** The index of the first row of the newest message in [rows] (rows.size when no row belongs to a message). */
private fun firstRowOfNewestMessage(rows: List<ChatFeedItem>): Int {
    var newest: String? = null
    var first = rows.size
    for (i in rows.indices.reversed()) {
        val id = rows[i].messageIdOrNull() ?: continue
        if (newest == null) newest = id else if (id != newest) break
        first = i
    }
    return first
}

/** The message a row belongs to (null for dividers and voice-call markers). */
private fun ChatFeedItem.messageIdOrNull(): String? = when (this) {
    is ChatFeedItem.AssistantBlock -> messageId
    is ChatFeedItem.AssistantThinking -> messageId
    is ChatFeedItem.AssistantTyping -> messageId
    is ChatFeedItem.AssistantFooter -> message.id
    is ChatFeedItem.StreamingMessage -> message.id
    is ChatFeedItem.User -> message.id
    is ChatFeedItem.Summary -> message.id
    is ChatFeedItem.JarvisEvent -> message.id
    is ChatFeedItem.StepGroup -> steps.firstOrNull()?.messageId
    else -> null
}

/** A jump to the newest message that stays within reach while the reader is away from the end. */
@Composable
private fun BoxScope.ChatJumpButton(
    listState: LazyListState,
    isAtBottom: () -> Boolean,
    rowCount: Int,
    onJump: () -> Unit
) {
    val config by ai.aishaai.data.preferences.JumpButtonSetting.config.collectAsState()
    val visible = !isAtBottom() && rowCount > 2
    val enterOffset = with(LocalDensity.current) { 8.dp.roundToPx() }
    val bottomGap = config.bottomOffsetDp.dp
    val sideGap = config.sideOffsetDp.dp
    val placementModifier = when (config.position) {
        ai.aishaai.data.preferences.JumpButtonPosition.LEFT ->
            Modifier.align(Alignment.BottomStart).padding(start = sideGap, bottom = bottomGap)
        ai.aishaai.data.preferences.JumpButtonPosition.CENTER ->
            Modifier.align(Alignment.BottomCenter).padding(bottom = bottomGap)
        ai.aishaai.data.preferences.JumpButtonPosition.RIGHT ->
            Modifier.align(Alignment.BottomEnd).padding(end = sideGap, bottom = bottomGap)
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(460)) +
            slideInVertically(tween(480, easing = FastOutSlowInEasing), initialOffsetY = { enterOffset }) +
            scaleIn(tween(480, easing = FastOutSlowInEasing), initialScale = 0.88f),
        exit = fadeOut(tween(340)),
        modifier = placementModifier
    ) {
        val isScrolling = listState.isScrollInProgress
        val talkBackOn = LocalTalkBackOn.current
        val shouldDimOnIdle = config.idleDelayMs > 0L && config.idleOpacity < 1f
        var dimmed by remember { mutableStateOf(false) }
        LaunchedEffect(listState, visible, isScrolling, talkBackOn, config.idleDelayMs, shouldDimOnIdle) {
            if (!visible) return@LaunchedEffect
            dimmed = false
            if (shouldDimOnIdle && !isScrolling && !talkBackOn) {
                delay(config.idleDelayMs)
                dimmed = true
            }
        }
        val buttonAlpha by animateFloatAsState(
            targetValue = if (dimmed) config.idleOpacity else 1f,
            animationSpec = tween(if (dimmed) 420 else 180),
            label = "Jump button opacity"
        )
        Surface(
            modifier = Modifier
                .a11yMinTouchTarget(talkBackOn)
                .size(38.dp)
                .graphicsLayer { alpha = buttonAlpha }
                .clip(CircleShape)
                .clickable(role = Role.Button) { onJump() },
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceColorAtElevation(6.dp).copy(alpha = config.defaultOpacity),
            shadowElevation = 10.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Icon(
                    imageVector = Icons.Default.ArrowDownward,
                    contentDescription = L.chat.screen.jumpToBottom,
                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}



@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ChatScreen(
    viewModel: ChatViewModel = viewModel(),
    isInFloatingWindow: Boolean = false,
    onOpenFullScreen: () -> Unit = {},
    onMinimizeWindow: () -> Unit = {},
    onNavigateToIde: () -> Unit = {},
    onNavigateToTerminal: () -> Unit = {},
    onNavigateToBrowser: () -> Unit = {},
    // null where that screen doesn't exist (the floating chat window): its header icon is then hidden
    onNavigateToNotes: (() -> Unit)? = null,
    onNavigateToFiles: (() -> Unit)? = null,
    // Y (root px) where the bottom input area starts, including the jump-to-top/bottom button that floats just above
    // it; the floating app switcher keeps above it while the keyboard is open. null while the text box is expanded over
    // the screen: the switcher then stays where the user put it, like on screens without an input box
    onBottomAreaTopChanged: (Float?) -> Unit = {}
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    // The sidebar is 82% of the screen width, so turning the phone (e.g. a landscape full-screen video)
    // changes its width; the drawer then moves to whichever position is nearest and can open by itself.
    // Remember where it was before the width changed and put it back once the new layout is in.
    val drawerScreenWidthDp = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp
    val drawerValueBeforeResize = remember(drawerScreenWidthDp) { drawerState.targetValue }
    LaunchedEffect(drawerScreenWidthDp) {
        withFrameNanos { }
        withFrameNanos { }
        if (drawerState.currentValue != drawerValueBeforeResize && !drawerState.isAnimationRunning) {
            drawerState.snapTo(drawerValueBeforeResize)
        }
    }
    var showArtifactsDrawer by rememberSaveable { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onAppForegrounded()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val conversations by viewModel.conversations.collectAsState()
    val jarvisConversations by viewModel.jarvisConversations.collectAsState()
    val jarvisEnabled by ai.aishaai.data.jarvis.JarvisPreferences.enabled.state.collectAsState()
    val currentConv by viewModel.currentConversation.collectAsState()
    // a Claude Code subagent's transcript: it can only be read
    val isReadOnlyChat = currentConv?.readOnly == true
    // subagents of the chat on screen (and theirs), newest first: the agents chip of the Claude strip
    val chatSubagents = remember(conversations, currentConv?.id) {
        val root = currentConv?.id
        if (root == null) emptyList() else {
            val byParent = conversations.filter { it.parentConversationId != null }.groupBy { it.parentConversationId }
            val seen = HashSet<String>()
            val out = ArrayList<ai.aishaai.domain.model.Conversation>()
            fun collect(id: String) {
                byParent[id].orEmpty().forEach { c -> if (seen.add(c.id)) { out.add(c); collect(c.id) } }
            }
            collect(root)
            out.sortedByDescending { it.createdAt }
        }
    }
    val newChatAgent by viewModel.newChatAgent.collectAsState()
    val isClaudeChat = currentConv?.agent == ai.aishaai.domain.model.AgentKind.CLAUDE
    val isOpenCodeChat = currentConv?.agent == ai.aishaai.domain.model.AgentKind.OPENCODE
    val isCodexChat = currentConv?.agent == ai.aishaai.domain.model.AgentKind.CODEX
    /** An on-device chat (the app runs the model itself: no server, tools or app context). */
    val isLocalChat = currentConv?.agent == ai.aishaai.domain.model.AgentKind.LOCAL
    /** A DeepSeek Harness chat (inside the content lambdas use ai.aishaai.ui.dsh.isDshChatOnScreen(): capture limit). */
    val isDshChat = currentConv?.agent == ai.aishaai.domain.model.AgentKind.DSH
    /** The chat on screen is Antigravity's (its hub, bridge banners and sign-in apply). */
    val isAgyChat = !isClaudeChat && !isOpenCodeChat && !isCodexChat && !isLocalChat && !isDshChat
    val openCodeBackend = viewModel.openCodeBackend
    val openCodePending by openCodeBackend.pendingPermissions.collectAsState()
    val openCodeState by openCodeBackend.state.collectAsState()
    val openCodeStatus by openCodeBackend.status.collectAsState()
    val openCodeModelsError by openCodeBackend.modelsError.collectAsState()
    var openOpenCodeSettings by remember { mutableStateOf(false) }
    // the OpenCode page Settings opens on (OpenCode CLI for the Install button, Providers from the model picker)
    var openCodeSettingsPage by remember { mutableStateOf<ai.aishaai.ui.opencode.OpenCodeSettingsPage?>(null) }
    LaunchedEffect(Unit) {
        openCodeBackend.toasts.collect {
            ai.aishaai.ui.components.AppToastHelper.showToast(it, ai.aishaai.ui.components.ChatToastType.INFO)
        }
    }
    val codexBackend = viewModel.codexBackend
    val codexPending by codexBackend.pendingApprovals.collectAsState()
    val codexState by codexBackend.chatState.collectAsState()
    val codexAccountState by codexBackend.state.collectAsState()
    val codexStatus by codexBackend.status.collectAsState()
    val codexAccount by codexBackend.account.collectAsState()
    val codexProviders by codexBackend.providers.collectAsState()
    val codexHasCustomModels = codexProviders.any { it.models.isNotEmpty() }
    val codexModelsError by codexBackend.modelsError.collectAsState()
    var openCodexSettings by remember { mutableStateOf(false) }
    // the Codex page Settings opens on (Account & CLI for the Install button and Sign in, MCP for /mcp)
    var codexSettingsPage by remember { mutableStateOf<ai.aishaai.ui.codex.CodexSettingsPage?>(null) }
    LaunchedEffect(Unit) {
        codexBackend.toasts.collect {
            ai.aishaai.ui.components.AppToastHelper.showToast(it, ai.aishaai.ui.components.ChatToastType.INFO)
        }
    }
    LaunchedEffect(Unit) {
        viewModel.dshBackend.toasts.collect {
            ai.aishaai.ui.components.AppToastHelper.showToast(it, ai.aishaai.ui.components.ChatToastType.INFO)
        }
    }
    val dshPending by viewModel.dshBackend.pendingApprovals.collectAsState()
    val dshState by viewModel.dshBackend.state.collectAsState()
    val dshStatus by viewModel.dshBackend.status.collectAsState()
    val dshModelsError by viewModel.dshBackend.modelsError.collectAsState()
    // a fresh Jarvis text chat has the agent picker too; switching starts it again with that agent, still a Jarvis chat
    val jarvisManagers by ai.aishaai.data.jarvis.JarvisManagers.managers.collectAsState()
    val isJarvisTextChat = currentConv?.id?.let { it in jarvisManagers.keys } == true
    val isFreshNewChat = currentConv == null || currentConv?.title == "New Chat"
    // switching the agent of a new chat starts it again under a new id: the text typed so far goes along to it (read
    // when the chat changes, see the draft effect below)
    val carryDraftToNewChat = remember { booleanArrayOf(false) }
    val pickAgent: (ai.aishaai.domain.model.AgentKind) -> Unit = { agent ->
        val id = currentConv?.id
        if (isJarvisTextChat && id != null) {
            if (currentConv?.agent != agent) carryDraftToNewChat[0] = true
            ai.aishaai.data.jarvis.JarvisController.switchTextChatAgent(id, agent)
        } else if (viewModel.setNewChatAgent(agent)) {
            carryDraftToNewChat[0] = true
        }
    }
    val claudeBackend = viewModel.claudeBackend
    val claudePending by claudeBackend.pendingPermissions.collectAsState()
    val claudeStatus by viewModel.claudeAccount.status.collectAsState()
    val claudeSlashCommands by claudeBackend.slashCommands.collectAsState()
    var showClaudeLogin by remember { mutableStateOf(false) }
    var claudeSettingsPage by remember { mutableStateOf<ai.aishaai.ui.claude.ClaudeSettingsPage?>(null) }
    val claudeSettingsDeps = remember(viewModel) {
        ai.aishaai.ui.claude.ClaudeSettingsDeps(viewModel.claudeAccount, viewModel.claudeConfig, viewModel.claudeBackend, viewModel.claudePrefs)
    }
    LaunchedEffect(Unit) {
        viewModel.claudeAccount.messages.collect {
            ai.aishaai.ui.components.AppToastHelper.showToast(it, ai.aishaai.ui.components.ChatToastType.INFO)
        }
    }
    // True while none of the newest message's rows is on screen (the user reads older messages while a reply may be
    // streaming): the screen then takes message updates a few times a second instead of on every streamed word, so
    // scrolling through older messages stays smooth (see pacedMessages). Set further down, from the list's layout.
    val readingOlder = remember { mutableStateOf(false) }
    // the messages and the loading flag come as one value (see ChatViewModel.screenFeed): never one without the other
    val feedSource = viewModel.screenFeed
    val screenFeedState = remember(feedSource) { pacedMessages(feedSource) { readingOlder.value } }
        .collectAsState(initial = feedSource.value)
    // The conversation and paced feed are collected separately. A late frame must never be
    // cached by the background row builder under the id of the chat we just switched to.
    val handoff by viewModel.dmHandoff.collectAsState()
    val teamDm = handoff?.takeIf { it.owns(currentConv) }
    val messages by remember(screenFeedState) { derivedStateOf(referentialEqualityPolicy()) {
        val chat = currentConv
        val rows = screenFeedState.value.messages.forConversation(chat?.id)
        val pending = handoff
        if (chat != null && pending != null && pending.owns(chat)) pending.display(chat.id, rows) else rows
    } }
    val artifacts by viewModel.artifacts.collectAsState()
    val selectedModelId by viewModel.selectedModelId.collectAsState()
    val availableModels by viewModel.availableModels.collectAsState()
    val enabledModels by viewModel.enabledModels.collectAsState()
    val enabledModelIds by viewModel.enabledModelIds.collectAsState()
    val isRefreshingModels by viewModel.isRefreshingModels.collectAsState()
    val quotas by viewModel.quotas.collectAsState()
    val sharedConversationPreview by viewModel.sharedConversationPreview.collectAsState()
    val isSharedConversationLoading by viewModel.isSharedConversationLoading.collectAsState()
    val incomingMarkdownPreview by viewModel.incomingMarkdownPreview.collectAsState()
    val claudeCompacting by claudeBackend.isCompacting.collectAsState()
    // Antigravity: a /compact the user sent is running; the chat's context window reading (/context, its chip)
    val agyCompacting by viewModel.agyBackend.isCompacting.collectAsState()
    val agyContextUsage by viewModel.agyBackend.contextUsage.collectAsState()
    var showAgyContext by remember { mutableStateOf(false) }
    val conversationError by viewModel.conversationError.collectAsState()
    val activeInstances by viewModel.activeInstances.collectAsState()
    val isActivelyRunning by viewModel.isCurrentChatActivelyRunning.collectAsState()
    // TalkBack on: the chat speaks "Reply finished", approvals and questions (ChatTalkBackAnnouncer); off: nothing runs
    val talkBackOn = ai.aishaai.ui.components.rememberTalkBackOn()
    val isBackgroundActive by viewModel.isCurrentChatBackgroundActive.collectAsState()
    val quotaSummary by viewModel.quotaSummary.collectAsState()
    val preferredModelName by viewModel.preferredModelName.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState(initial = viewModel.authPreferences.getThemeModeSync())
    // the floating theme picker opened from the sidebar's palette button
    var showThemePanel by remember { mutableStateOf(false) }
    // Connect to PC: the side bar's PC button and its sheet
    val pcContext = LocalContext.current
    LaunchedEffect(Unit) { ai.aishaai.data.pc.PcConnect.init(pcContext) }
    val pcConnectEnabled by ai.aishaai.data.pc.PcConnect.enabled.collectAsState()
    var showPcSheet by remember { mutableStateOf(false) }
    val agyHubUrl by viewModel.agyHubUrl.collectAsState(initial = AuthPreferences.currentHubUrl)
    val groupChatsByWorkspace by viewModel.groupChatsByWorkspace.collectAsState()
    val groupAgentSteps by viewModel.groupAgentSteps.collectAsState()
    val groupStepsMin by viewModel.groupStepsMin.collectAsState()
    val showArchivedChats by viewModel.showArchivedChats.collectAsState()
    // a chat's actions (rename, archive, export…): the sidebar's long-press sheet and the header's ⋮ menu share them
    val chatDrawerActions = remember(viewModel) {
        ai.aishaai.ui.drawer.ClaudeDrawerActions(
            loadMessages = { id ->
                if (viewModel.openCodeBackend.conversations.value.any { it.id == id }) viewModel.loadOpenCodeMessages(id)
                else if (viewModel.codexBackend.conversations.value.any { it.id == id }) viewModel.loadCodexMessages(id)
                else if (viewModel.localBackend.conversations.value.any { it.id == id }) viewModel.loadLocalMessages(id)
                else if (viewModel.dshBackend.conversations.value.any { it.id == id }) viewModel.loadDshMessages(id)
                else viewModel.loadClaudeMessages(id)
            },
            rename = { id, title -> viewModel.renameConversation(id, title) },
            archive = { id, archived -> viewModel.setConversationArchived(id, archived) },
            restart = { id, onDone -> viewModel.claudeBackend.restartChat(id, onDone) }
        )
    }
    var showNetworkInspectorDialog by remember { mutableStateOf(false) }
    val pendingLoginUrl by viewModel.pendingLoginUrl.collectAsState()
    val agyLoginIssue by viewModel.agyLoginIssue.collectAsState()
    val systemConnectionState by viewModel.systemConnectionState.collectAsState()
    val isNetworkConnected by viewModel.isNetworkConnectedState.collectAsState()
    val isAnyGenerationOrTaskActive by viewModel.isAnyGenerationOrTaskActive.collectAsState()

    DisposableEffect(isAnyGenerationOrTaskActive) {
        val window = (context as? Activity)?.window
        if (isAnyGenerationOrTaskActive) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    LaunchedEffect(drawerState.isOpen) {
        if (drawerState.isOpen) {
            viewModel.onDrawerOpened()
        }
    }

    var showModelSelector by remember { mutableStateOf(false) }
    val openChatModelSelector: () -> Unit = {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        showModelSelector = true
    }
    var showThinkingSelector by remember { mutableStateOf(false) }
    var showTerminalInspector by remember { mutableStateOf(false) }
    var showLocalTerminalDialog by rememberSaveable { mutableStateOf(false) }
    var showLocalToolsInstallDialog by remember { mutableStateOf(false) }
    var showLocalServerOutputDialog by remember { mutableStateOf(false) }
    val serverStatus by ai.aishaai.data.local.LocalServerManager.status.collectAsState()
    var showRawPayloadDialog by remember { mutableStateOf<String?>(null) }
    var showChatTelemetryDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    // an error card's "Reconnect in Settings" (an OpenCode account the provider rejected)
    LaunchedEffect(Unit) {
        ai.aishaai.ui.opencode.OpenCodeUiEvents.openProviders.collect {
            openCodeSettingsPage = ai.aishaai.ui.opencode.OpenCodeSettingsPage.PROVIDERS
            showSettingsDialog = true
        }
    }
    var showAttachmentSelector by remember { mutableStateOf(false) }
    var showAttachFromFiles by remember { mutableStateOf(false) }
    var showProjectPickerDialog by remember { mutableStateOf(false) }
    var showGitCloneDialog by remember { mutableStateOf(false) }
    var showWorkspaceFolderBrowserDialog by remember { mutableStateOf(false) }
    var showStopConfirmDialog by remember { mutableStateOf(false) }
    var isInitialGracePeriod by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(3500)
        isInitialGracePeriod = false
    }

    LaunchedEffect(showSettingsDialog) {
        if (showSettingsDialog) {
            viewModel.loadSecurityAndProjectSettings()
        }
    }

    // Jarvis (voice or its panel) asked to show a settings page
    var requestedSettingsSection by remember { mutableStateOf<ai.aishaai.ui.settings.SettingsSection?>(null) }
    val jarvisSettingsRequest by ai.aishaai.data.jarvis.JarvisController.settingsRequest.collectAsState()
    LaunchedEffect(jarvisSettingsRequest) {
        val name = jarvisSettingsRequest ?: return@LaunchedEffect
        requestedSettingsSection = runCatching { ai.aishaai.ui.settings.SettingsSection.valueOf(name) }.getOrNull()
        showSettingsDialog = true
        ai.aishaai.data.jarvis.JarvisController.consumeSettingsRequest()
    }
    // another screen asked to show a settings page (the terminal drawer's gear: Settings → Terminal)
    val screenSettingsRequest by viewModel.requestedSettingsSection.collectAsState()
    LaunchedEffect(screenSettingsRequest) {
        val name = screenSettingsRequest ?: return@LaunchedEffect
        requestedSettingsSection = runCatching { ai.aishaai.ui.settings.SettingsSection.valueOf(name) }.getOrNull()
        showSettingsDialog = true
        viewModel.consumeRequestedSettingsSection()
    }
    // the screen restarted for a new app text size from Settings → Appearance: back on that page
    LaunchedEffect(Unit) {
        if (ai.aishaai.theme.AppFontScale.consumeReopenSettings(context)) {
            requestedSettingsSection = ai.aishaai.ui.settings.SettingsSection.APPEARANCE
            showSettingsDialog = true
        }
    }

    // Antigravity cloud agents (Remote Agents): cloud projects, through the hub
    LaunchedEffect(Unit) { ai.aishaai.data.agent.agy.AgyCloud.init(context) }
    val cloudProjects by ai.aishaai.data.agent.agy.AgyCloud.projects.collectAsState()
    // off by default (Settings → Antigravity → Cloud agents): then nothing cloud is asked for or shown
    val cloudEnabled by ai.aishaai.data.agent.agy.AgyCloud.enabled.collectAsState()
    LaunchedEffect(systemConnectionState.canSend, cloudEnabled) {
        if (systemConnectionState.canSend && cloudEnabled) ai.aishaai.data.agent.agy.AgyCloud.refreshProjects()
    }
    var showCloudProjects by remember { mutableStateOf(false) }
    var showCloudCreate by remember { mutableStateOf(false) }
    var showCloudPreview by remember { mutableStateOf(false) }
    /** The in-app preview on screen: (cloud chat, port). */
    var cloudPreviewInApp by remember { mutableStateOf<Pair<String, Int>?>(null) }
    var showCloudRunCommand by remember { mutableStateOf(false) }

    // Antigravity voice call (a live spoken call with the agent about the chat on screen)
    val voiceCall by ai.aishaai.data.voice.AgyVoiceCall.state.collectAsState()
    val agyPickedModel by viewModel.agyBackend.selectedModelId.collectAsState()
    val beginVoiceCall: () -> Unit = {
        val title = currentConv?.title?.takeIf { it.isNotBlank() && it != "New Chat" } ?: L.chat.screen.voiceChat
        ai.aishaai.data.voice.AgyVoiceCall.start(context, title) { viewModel.agyBackend.prepareVoiceCall() }
    }
    val voiceCallPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) beginVoiceCall()
        else ai.aishaai.ui.components.AppToastHelper.showToast(
            L.chat.screen.voiceCallsNeedMicrophoneAccess, ai.aishaai.ui.components.ChatToastType.ERROR
        )
    }
    val callWithMicPermission: () -> Unit = {
        if (androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.RECORD_AUDIO) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) beginVoiceCall()
        else voiceCallPermission.launch(android.Manifest.permission.RECORD_AUDIO)
    }
    // before the first call: pick a voice (swipe through them and hear each one)
    var showVoicePicker by remember { mutableStateOf(false) }
    val onStartVoiceCall: () -> Unit = {
        ai.aishaai.data.voice.AgyVoicePreferences.init(context)
        when {
            voiceCall.active -> ai.aishaai.data.voice.AgyVoiceCall.setMinimized(false)
            !systemConnectionState.canSend -> ai.aishaai.ui.components.AppToastHelper.showToast(
                L.chat.screen.startTheServerToCallAntigravity, ai.aishaai.ui.components.ChatToastType.ERROR
            )
            // agy refuses voice calls for cloud chats (its /voice/ws answers 404 for them)
            currentConv?.cloudProjectId != null -> ai.aishaai.ui.components.AppToastHelper.showToast(
                ai.aishaai.data.voice.AgyVoiceCall.CLOUD_CHAT_NO_VOICE, ai.aishaai.ui.components.ChatToastType.INFO
            )
            !ai.aishaai.data.voice.AgyVoicePreferences.picked.value -> showVoicePicker = true
            else -> callWithMicPermission()
        }
    }
    if (showVoicePicker) {
        ai.aishaai.ui.voice.AgyVoicePickerDialog(
            initialVoice = ai.aishaai.data.voice.AgyVoicePreferences.voice.value,
            actionLabel = { L.chat.screen.callWithValue(it) },
            onChoose = { name ->
                ai.aishaai.data.voice.AgyVoicePreferences.setVoice(name)
                ai.aishaai.data.voice.AgyVoicePreferences.setPicked()
                showVoicePicker = false
                callWithMicPermission()
            },
            onDismiss = { showVoicePicker = false }
        )
    }
    // the voice agent moved the call to another chat (it started a new one): show that chat
    LaunchedEffect(Unit) {
        ai.aishaai.data.voice.AgyVoiceCall.conversationMoved.collect { id -> viewModel.selectConversation(id) }
    }
    // the Voice call tile or shortcut opened the app (it was not running, or not ready to call out of sight): once the
    // server is up, open the last chat that had a call and call as the call button does (voice picker, mic permission)
    val startVoiceCallNow by rememberUpdatedState(onStartVoiceCall)
    LaunchedEffect(Unit) {
        ai.aishaai.data.voice.VoiceCallLauncher.pending.collect { at ->
            if (at == 0L) return@collect
            val serverUp = kotlinx.coroutines.withTimeoutOrNull(90_000) {
                viewModel.systemConnectionState.firstOrNull { it.canSend }
            } != null
            if (!ai.aishaai.data.voice.VoiceCallLauncher.consumePending()) return@collect
            when {
                ai.aishaai.data.voice.AgyVoiceCall.state.value.active -> ai.aishaai.data.voice.AgyVoiceCall.setMinimized(false)
                !serverUp -> ai.aishaai.ui.components.AppToastHelper.showToast(
                    L.chat.screen.startTheServerToCallAntigravity, ai.aishaai.ui.components.ChatToastType.ERROR
                )
                else -> {
                    viewModel.openLastCallChat()
                    startVoiceCallNow()
                }
            }
        }
    }
    // the model picked for the chat changed during the call: the agent plans with it from now on
    LaunchedEffect(agyPickedModel, voiceCall.inCall) {
        if (voiceCall.inCall) ai.aishaai.data.voice.AgyVoiceCall.setPlanModel(viewModel.agyBackend.planModelNumber())
    }

    val pendingApprovals by viewModel.pendingApprovals.collectAsState()

    var currentToast by remember { mutableStateOf<ChatToast?>(null) }

    fun showToast(message: String, type: ChatToastType? = null) {
        val trimmed = message.trim()
        if (trimmed.isBlank()) return
        val resolvedType = type ?: run {
            val lower = trimmed.lowercase()
            when {
                lower.contains("success") || lower.contains("signed in") || lower.contains("logged in") ||
                lower.contains("saved") || lower.contains("switched") || lower.contains("copied") ||
                lower.contains("connected") || lower.contains("ready") -> ChatToastType.SUCCESS

                lower.contains("error") || lower.contains("fail") || lower.contains("cannot") ||
                lower.contains("can't") || lower.contains("invalid") || lower.contains("refused") ||
                lower.contains("timeout") || lower.contains("exception") || lower.contains("denied") -> ChatToastType.ERROR

                else -> ChatToastType.INFO
            }
        }
        currentToast = ChatToast(message = trimmed, type = resolvedType)
    }

    LaunchedEffect(currentToast) {
        if (currentToast != null) {
            delay(3500)
            currentToast = null
        }
    }

    val agyAuthInfo by viewModel.agyAuthInfo.collectAsState()
    val isAuthBusy by viewModel.isAuthBusy.collectAsState()

    // Per-agent health for the status dot, accounts, new-chat picker and empty chat (only enabled agents)
    val enabledAgents by viewModel.enabledAgents.collectAsState()
    val isApplyingAgents by viewModel.isApplyingAgents.collectAsState()
    val claudeStartup by claudeBackend.startupStatus.collectAsState()
    val claudeModelList by claudeBackend.availableModels.collectAsState()
    val claudeModelsError by claudeBackend.modelsError.collectAsState()
    val claudeModelsRefreshing by claudeBackend.isRefreshingModels.collectAsState()
    val freeUi = rememberChatFreeEngineUi(
        viewModel = viewModel,
        currentConv = currentConv,
        selectedModelId = selectedModelId,
        enabledModels = enabledModels,
        quotas = quotas,
        preferredModelName = preferredModelName,
        isRefreshingModels = isRefreshingModels,
        claudeModelList = claudeModelList,
        claudeModelsRefreshing = claudeModelsRefreshing,
        claudeModelsError = claudeModelsError,
        openCodeModelsError = openCodeModelsError,
        codexModelsError = codexModelsError,
        dshModelsError = dshModelsError
    )
    var showClaudeUsage by remember { mutableStateOf(false) }
    var showClaudeContext by remember { mutableStateOf(false) }
    val claudeState by viewModel.claudeAccount.state.collectAsState()
    val claudeProviders by claudeBackend.providers.collectAsState()
    val claudeHasCustomModels = claudeProviders.any { it.models.isNotEmpty() }
    // a chat on a custom provider's model needs no Claude login: it can send (and shows no sign-in prompt) signed out
    val claudeProviderId = ClaudeChatBackend.providerOf(selectedModelId)
    val claudeChatState = claudeState.withCustomModels(claudeProviderId.isNotEmpty())
    val apiModelsOnly = isFreshNewChat && messages.isEmpty() && when {
        isCodexChat -> codexAccountState == CodexState.SIGNED_OUT && codexHasCustomModels
        isClaudeChat -> claudeState.needsSignIn && claudeHasCustomModels
        else -> false
    }
    val needsApiModel = apiModelsOnly && if (isCodexChat) {
        val providerId = codexProviderOf(selectedModelId)
        codexProviders.none { it.id == providerId }
    } else {
        claudeProviders.none { it.id == claudeProviderId }
    }
    val claudeStatusError by viewModel.claudeAccount.statusError.collectAsState()
    // a reply failed because the Claude sign-in expired while the app stayed open: once the re-check confirms the
    // sign-out, show the sign-in (as after a fresh start) instead of only the error; custom-provider chats need no login
    val claudeNeedsLogin by claudeBackend.needsLogin.collectAsState()
    LaunchedEffect(claudeNeedsLogin, claudeChatState) {
        if (claudeNeedsLogin && isClaudeChat && claudeChatState == ai.aishaai.data.agent.claude.ClaudeStatus.SIGNED_OUT) showClaudeLogin = true
    }
    val openClaudeSetup = {
        claudeSettingsPage = ai.aishaai.ui.claude.ClaudeSettingsPage.ACCOUNT
        showSettingsDialog = true
    }
    val serverRestarting = serverStatus is ai.aishaai.data.local.LocalServerStatus.Starting ||
        serverStatus is ai.aishaai.data.local.LocalServerStatus.Stopping
    val restartLocalServer = {
        ai.aishaai.ui.components.AppToastHelper.showToast(if (AuthPreferences.currentRemoteMode) L.chat.screen.restartingTheServerOverSsh else L.chat.screen.restartingTheLocalServer, ai.aishaai.ui.components.ChatToastType.INFO)
        ai.aishaai.data.local.LocalServerManager.restartServer(context)
    }
    val recheckClaude = {
        ai.aishaai.ui.components.AppToastHelper.showToast(L.chat.screen.checkingClaudeCode, ai.aishaai.ui.components.ChatToastType.INFO)
        viewModel.claudeAccount.refreshStatus()
    }
    val agyCliInfo by ai.aishaai.data.remote.BridgeInfo.agyCli.collectAsState()
    val agyNotInstalled = ai.aishaai.domain.model.AgentKind.AGY in enabledAgents &&
        ai.aishaai.ui.agents.agyNotInstalled(systemConnectionState, agyCliInfo)
    // installs right away; Settings → Antigravity → Account & CLI shows the progress (the hub starts when it is done)
    val installAgy = {
        ai.aishaai.data.remote.BridgeInfo.installAgy()
        requestedSettingsSection = ai.aishaai.ui.settings.SettingsSection.AGY_CLI
        showSettingsDialog = true
    }
    val agyEntry = if (ai.aishaai.domain.model.AgentKind.AGY in enabledAgents) {
        ai.aishaai.ui.agents.agyStatusEntry(
            state = systemConnectionState,
            authInfo = agyAuthInfo,
            isAuthBusy = isAuthBusy,
            inStartupGrace = isInitialGracePeriod,
            serverRestarting = serverRestarting,
            onSignIn = { viewModel.loginToAgyHub(force = true) },
            onCheckAuth = { viewModel.checkAgyAuthStatus(userInitiated = true) },
            onRetry = {
                ai.aishaai.ui.components.AppToastHelper.showToast(L.chat.screen.reconnectingToAntigravity, ai.aishaai.ui.components.ChatToastType.INFO)
                viewModel.retryConnections()
            },
            onRestartServer = restartLocalServer,
            notInstalled = agyNotInstalled,
            onInstall = installAgy
        )
    } else null
    val claudeEntry = if (ai.aishaai.domain.model.AgentKind.CLAUDE in enabledAgents) {
        ai.aishaai.ui.agents.claudeStatusEntry(
            state = claudeState,
            status = claudeStatus,
            hasCustomModels = claudeHasCustomModels,
            error = claudeStatusError,
            serverRestarting = serverRestarting,
            onSignIn = { showClaudeLogin = true },
            onSetup = openClaudeSetup,
            onRestartServer = restartLocalServer,
            onRetry = recheckClaude
        )
    } else null
    val openCodeEntry = if (ai.aishaai.domain.model.AgentKind.OPENCODE in enabledAgents || freeUi.isUsingFreeEngineInAgy) {
        ai.aishaai.ui.agents.openCodeStatusEntry(
            state = openCodeState,
            status = openCodeStatus,
            serverRestarting = serverRestarting,
            // installs right away; Settings → OpenCode shows the progress
            onSetup = {
                viewModel.openCodeBackend.startCliJob("install")
                openCodeSettingsPage = ai.aishaai.ui.opencode.OpenCodeSettingsPage.SERVER
                showSettingsDialog = true
            },
            onRestartServer = restartLocalServer,
            onRetry = { viewModel.openCodeBackend.retryConnections() }
        )
    } else null
    val codexEntry = if (ai.aishaai.domain.model.AgentKind.CODEX in enabledAgents) {
        ai.aishaai.ui.agents.codexStatusEntry(
            state = codexState,
            status = codexStatus,
            account = codexAccount,
            hasCustomModels = codexHasCustomModels,
            serverRestarting = serverRestarting,
            // installs right away; Settings → Codex shows the progress
            onSetup = {
                codexBackend.startCliJob("install")
                codexSettingsPage = ai.aishaai.ui.codex.CodexSettingsPage.ACCOUNT
                showSettingsDialog = true
            },
            // starts the sign-in; Settings → Codex shows the code or the browser link
            onSignIn = {
                codexBackend.startLogin(deviceCode = ai.aishaai.data.preferences.AuthPreferences.currentRemoteMode)
                codexSettingsPage = ai.aishaai.ui.codex.CodexSettingsPage.ACCOUNT
                showSettingsDialog = true
            },
            onRestartServer = restartLocalServer,
            onRetry = { codexBackend.retryConnections() }
        )
    } else null
    val dshEntry = if (ai.aishaai.domain.model.AgentKind.DSH in enabledAgents) {
        ai.aishaai.ui.agents.dshStatusEntry(
            state = dshState,
            status = dshStatus,
            serverRestarting = serverRestarting,
            // asks first (6 minutes, 1.1 GB) on Settings → DeepSeek Harness → Install & server
            onSetup = { ai.aishaai.ui.dsh.openDshSettings(ai.aishaai.ui.dsh.DshSettingsPage.SERVER) },
            onRestartServer = restartLocalServer,
            onRetry = { viewModel.dshBackend.retryConnections() }
        )
    } else null
    val agentEntries = listOfNotNull(agyEntry, claudeEntry, openCodeEntry, codexEntry, dshEntry)

    // Codex's "/" commands that open a screen of the app instead of going to Codex
    val handleCodexCommand: (ai.aishaai.data.agent.codex.CodexChatBackend.AppCommand) -> Unit = { cmd ->
        when (cmd) {
            ai.aishaai.data.agent.codex.CodexChatBackend.AppCommand.MODEL_PICKER -> openChatModelSelector()
            ai.aishaai.data.agent.codex.CodexChatBackend.AppCommand.SETTINGS -> { openCodexSettings = true; showSettingsDialog = true }
            ai.aishaai.data.agent.codex.CodexChatBackend.AppCommand.MCP -> {
                codexSettingsPage = ai.aishaai.ui.codex.CodexSettingsPage.MCP
                showSettingsDialog = true
            }
            ai.aishaai.data.agent.codex.CodexChatBackend.AppCommand.NEW_CHAT -> viewModel.startNewChat(ai.aishaai.domain.model.AgentKind.CODEX)
        }
    }

    // Slash commands Claude's CLI only shows in a terminal: the app opens its own screen instead
    val handleClaudeCommand: (ai.aishaai.data.agent.claude.ClaudeAppCommand) -> Unit = { cmd ->
        when (cmd) {
            ai.aishaai.data.agent.claude.ClaudeAppCommand.Usage -> showClaudeUsage = true
            ai.aishaai.data.agent.claude.ClaudeAppCommand.Context -> showClaudeContext = true
            ai.aishaai.data.agent.claude.ClaudeAppCommand.ModelPicker -> openChatModelSelector()
            ai.aishaai.data.agent.claude.ClaudeAppCommand.Mcp -> {
                claudeSettingsPage = ai.aishaai.ui.claude.ClaudeSettingsPage.MCP
                showSettingsDialog = true
            }
            ai.aishaai.data.agent.claude.ClaudeAppCommand.Settings -> {
                claudeSettingsPage = ai.aishaai.ui.claude.ClaudeSettingsPage.DEFAULTS
                showSettingsDialog = true
            }
            ai.aishaai.data.agent.claude.ClaudeAppCommand.NewChat -> viewModel.startNewChat(ai.aishaai.domain.model.AgentKind.CLAUDE)
            is ai.aishaai.data.agent.claude.ClaudeAppCommand.Done ->
                ai.aishaai.ui.components.AppToastHelper.showToast(cmd.message, ai.aishaai.ui.components.ChatToastType.SUCCESS)
        }
    }
    var showAccountsDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.authFeedbackMessage.collect { msg ->
            showToast(msg)
        }
    }

    LaunchedEffect(Unit) {
        ai.aishaai.ui.components.AppToastHelper.toastFlow.collect { toast ->
            currentToast = toast
        }
    }

    val attachments by viewModel.attachments.collectAsState()

    val photoPickerLauncher = rememberFilePickerLauncher(
        contract = PickImagesContract()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            viewModel.addAttachmentsFromUris(uris, context)
        }
    }

    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }
    val cameraPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            tempCameraUri?.let { uri ->
                viewModel.addAttachmentsFromUris(listOf(uri), context)
            }
        }
    }

    val launchCamera: () -> Unit = {
        try {
            val photoFile = File.createTempFile("camera_", ".jpg", context.cacheDir)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                photoFile
            )
            tempCameraUri = uri
            cameraPhotoLauncher.launch(uri)
        } catch (e: Exception) {
            Log.e("ChatScreen", "Failed to launch camera", e)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCamera()
        } else {
            launchCamera()
        }
    }

    val onTakePhotoClick: () -> Unit = {
        if (ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            launchCamera()
        } else {
            cameraPermissionLauncher.launch(android.Manifest.permission.CAMERA)
        }
    }

    val filePickerLauncher = rememberFilePickerLauncher(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            viewModel.addAttachmentsFromUris(uris, context)
        }
    }
    val conversationKey = currentConv?.id ?: "new"
    val newChatDraftId by viewModel.newChatDraftId.collectAsState()
    val draftKey = if (conversationKey == newChatDraftId) "new" else conversationKey
    var activeConversationKey by remember { mutableStateOf(conversationKey) }
    var activeDraftKey by remember { mutableStateOf(draftKey) }
    // The keyboard edits this buffer directly (like a native EditText). Holding the text as a TextFieldValue here made
    // every key press round-trip through this screen; with long text that lagged and some keyboards (e.g. Samsung)
    // lost track of the word being typed, merging words ("I a" -> "Ia").
    val inputState = remember {
        viewModel.getDraft(draftKey).let { TextFieldState(it.text, it.selection) }
    }
    // the text box expanded over the whole screen (its button shows from the third line); the same inputState, so the
    // text, cursor and keyboard stay as they are
    var inputExpanded by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(conversationKey, draftKey) {
        val chatChanged = conversationKey != activeConversationKey
        if (draftKey != activeDraftKey) {
            // The first send can keep the conversation ID. Any text already typed for the next turn stays in the box.
            val carry = if (chatChanged) {
                (carryDraftToNewChat[0] && currentConv?.title == "New Chat") ||
                    (teamDm?.nativeId == conversationKey && teamDm.fromComposer && teamDm.originId == activeConversationKey)
            } else {
                activeDraftKey == "new"
            }
            if (carry) {
                viewModel.clearDraft(activeDraftKey)
            } else {
                viewModel.setDraft(activeDraftKey, TextFieldValue(inputState.text.toString(), inputState.selection))
                val draft = viewModel.getDraft(draftKey)
                inputState.edit {
                    replace(0, length, draft.text)
                    selection = draft.selection
                }
            }
            activeDraftKey = draftKey
        }
        if (chatChanged) {
            carryDraftToNewChat[0] = false
            activeConversationKey = conversationKey
            inputExpanded = false
            ToolCallExpansionCache.setChat(conversationKey)
            CodeBlockExpansionCache.setChat(conversationKey)
            ai.aishaai.data.audio.ChatReadAloud.stop()
        }
    }
    // A setup failure didn't reach the agent. Return the unsent text without overwriting new typing.
    if (teamDm != null && teamDm.finished &&
        (teamDm.nativeId == null || teamDm.confirmed(conversationKey, screenFeedState.value.messages))) {
        LaunchedEffect(teamDm) {
            viewModel.consumeTeamDm(teamDm)?.let { unsent ->
                val draft = inputState.text.toString()
                inputState.setTextAndPlaceCursorAtEnd(listOf(unsent, draft).filter { it.isNotBlank() }.joinToString("\n"))
            }
        }
    }
    // Keep the open chat's draft in step with the input, after each frame rather than inside the key press
    LaunchedEffect(inputState) {
        snapshotFlow { activeDraftKey to TextFieldValue(inputState.text.toString(), inputState.selection) }
            .collect { (key, value) ->
                viewModel.setDraft(key, value)
                if (value.text.isNotEmpty()) viewModel.onUserStartedTyping()
            }
    }
    // Run panel → "Send to chat": a run's command and output land in the message box (added after any draft), not sent
    if (!isInFloatingWindow) {
        val runHandoff by ai.aishaai.data.run.RunPanel.chatHandoff.collectAsState()
        LaunchedEffect(runHandoff) {
            val text = runHandoff ?: return@LaunchedEffect
            val current = inputState.text.toString()
            inputState.setTextAndPlaceCursorAtEnd(if (current.isBlank()) text else current.trimEnd() + "\n\n" + text)
            ai.aishaai.data.run.RunPanel.chatHandoff.value = null
        }
    }
    var pendingMessageAction by remember { mutableStateOf<PendingMessageAction?>(null) }
    // Project checkpoints: the open chat's restore points, the "go back" sheet, and the one-time "track this project?"
    val messageCheckpoints by viewModel.messageCheckpoints.collectAsState()
    val checkpointSettings by ai.aishaai.data.checkpoint.ProjectCheckpoints.settings.collectAsState()
    var restoreSheetFor by remember { mutableStateOf<Pair<ChatMessage, ai.aishaai.data.checkpoint.CheckpointSummary>?>(null) }
    var trackProjectAsk by remember { mutableStateOf<ai.aishaai.data.checkpoint.CheckpointProjectState?>(null) }
    val askedTrackProjects = remember { mutableSetOf<String>() }
    val newChatProjectPath = ai.aishaai.data.checkpoint.ProjectCheckpoints.pathOf(currentConv?.workspaceUri)
    val newChatEmpty = messages.isEmpty()
    LaunchedEffect(newChatProjectPath, newChatEmpty, checkpointSettings?.mode, currentConv?.isCloud) {
        val path = newChatProjectPath ?: return@LaunchedEffect
        if (!newChatEmpty || currentConv?.isCloud == true) return@LaunchedEffect
        if (checkpointSettings?.mode != ai.aishaai.data.checkpoint.CheckpointSettings.MODE_SELECTED) return@LaunchedEffect
        if (path in askedTrackProjects) return@LaunchedEffect
        delay(400) // the project picker closes first
        val st = ai.aishaai.data.checkpoint.ProjectCheckpoints.projectState(path).getOrNull() ?: return@LaunchedEffect
        if (st.shouldAsk) {
            askedTrackProjects.add(path)
            trackProjectAsk = st
        }
    }
    val terminatedToolDialogState by viewModel.terminatedToolDialog.collectAsState()
    val isConversationsLoading by viewModel.isConversationsLoading.collectAsState()
    val hasReceivedInitialSync by viewModel.hasReceivedInitialSync.collectAsState()
    val isLoadingConversation by remember(screenFeedState) { derivedStateOf { screenFeedState.value.loading } }

    val allSlashCommands by ai.aishaai.data.remote.SlashCommandsCache.commands.collectAsState()
    val codexSlashCommands by codexBackend.slashCommands.collectAsState()
    val openCodeSlashCommands by openCodeBackend.slashCommands.collectAsState()
    // each agent's own list (what it really loads: the user's, the plugins' and the project's skills, its commands)
    val dshSlashCommands by viewModel.dshBackend.slashCommands.collectAsState()
    val effectiveSlashCommands = if (isClaudeChat) claudeSlashCommands else if (isCodexChat) codexSlashCommands else if (isOpenCodeChat) openCodeSlashCommands else if (isLocalChat) emptyList() else if (isDshChat) dshSlashCommands else allSlashCommands

    // the "/" menu follows the open chat's project
    LaunchedEffect(currentConv?.id, currentConv?.workspaceUri, currentConv?.agent) {
        when {
            isClaudeChat -> claudeBackend.refreshInfoForChat()
            isCodexChat -> codexBackend.refreshSkills(force = false)
            isOpenCodeChat -> openCodeBackend.refreshSlashCommands()
            isLocalChat || isDshChat -> {}
            // Antigravity's list is the chat's own (read again only when the chat, its folder or model changed)
            systemConnectionState.isHubOnline -> ai.aishaai.data.remote.SlashCommandsCache.getCommands(agyHubUrl)
        }
    }

    LaunchedEffect(agyHubUrl, systemConnectionState) {
        if (systemConnectionState.isHubOnline) {
            ai.aishaai.data.remote.SlashCommandsCache.getCommands(agyHubUrl)
            val curId = currentConv?.id
            val isExisting = currentConv != null && currentConv?.title != "New Chat" && conversations.any { it.id == currentConv?.id }
            if (!curId.isNullOrBlank() && curId != "new" && isExisting && messages.isEmpty()) {
                viewModel.startPersistentStream(curId)
            }
        }
    }

    // Granular block-level feed item expansion from pre-warmed background cache (0ms UI thread work)
    // model ids → display names for the "Switched to …" dividers (Claude: resolved ids; Antigravity: enum names)
    val claudeModelInfos by claudeBackend.modelInfos.collectAsState()
    val modelNameOf: (String) -> String = remember(isClaudeChat, claudeModelInfos, availableModels) {
        { id ->
            if (isClaudeChat) {
                (claudeModelInfos.firstOrNull { it.resolvedModel == id && it.value != "default" } ?: claudeModelInfos.firstOrNull { it.value == id })
                    ?.displayName?.takeIf { it.isNotBlank() } ?: id.removePrefix("claude-")
            } else {
                availableModels.firstOrNull { it.id == id || it.key == id }?.displayName ?: id
            }
        }
    }
    // Antigravity voice calls of this chat (saved by the hub) and the one going on now, as markers in the chat
    val agyVoiceChats by ai.aishaai.data.voice.AgyVoiceChats.chats.collectAsState()
    LaunchedEffect(currentConv?.id, isAgyChat) {
        if (isAgyChat) currentConv?.id?.let { ai.aishaai.data.voice.AgyVoiceChats.refresh(it) }
    }
    val voiceCallItems = remember(agyVoiceChats, currentConv?.id, isAgyChat, voiceCall.active, voiceCall.conversationId, voiceCall.startedAtWall) {
        val id = currentConv?.id
        if (!isAgyChat || id == null) emptyList() else {
            val live = voiceCall.active && voiceCall.conversationId == id && voiceCall.startedAtWall > 0
            buildList {
                agyVoiceChats[id].orEmpty().forEach { r ->
                    val start = r.startedAtMs ?: return@forEach
                    // the call going on now is shown live, not from an unfinished saved copy
                    if (live && r.stoppedAtMs == null) return@forEach
                    add(ChatFeedItem.VoiceCall("${id}_$start", start, r.durationMs, live = false, record = r))
                }
                if (live) add(ChatFeedItem.VoiceCall("${id}_live", voiceCall.startedAtWall, null, live = true, record = null))
            }.sortedBy { it.startedAt }
        }
    }
    var openVoiceTranscript by remember { mutableStateOf<ai.aishaai.data.voice.VoiceChatRecord?>(null) }
    openVoiceTranscript?.let { rec ->
        ai.aishaai.ui.voice.AgyVoiceTranscriptSheet(rec) { openVoiceTranscript = null }
    }
    // the step pills the user opened (Settings → Appearance → Group Agent Steps): only for this visit of this chat,
    // so another chat (or coming back) starts with every pill closed
    // (back from a chat opened from this one, the pills that were open are open again: see ChatViewStash)
    val openStepGroups = remember(currentConv?.id) {
        mutableStateMapOf<String, Boolean>().apply {
            ai.aishaai.ui.components.ChatViewStash.takeGroups(currentConv?.id)?.forEach { put(it, true) }
        }
    }
    val linkOpenGroups by rememberUpdatedState(openStepGroups)
    val expandedStepGroups = openStepGroups.keys.toSet()
    val convKey = currentConv?.id ?: "empty"

    // The chat's rows are built off the main thread: parsing replies (a long one again on every update while it
    // streams, or every message when a big chat opens) never holds up drawing. Updates that come while one is being
    // built are merged: only the newest is built. The rows arrive with the messages they were made from (FeedSnapshot),
    // and everything below that compares messages with rows reads that snapshot, so the two never disagree.
    // rows are made only for the newest part of a chat; older ones as the list comes near its top (FeedWindow)
    val feedWindow = remember(convKey) { FeedWindow.stateFor(convKey) }
    SideEffect { FeedWindow.current = feedWindow }
    val rowTopId = feedWindow.topFor(messages)
    // the agent loaded only the newest part of a long chat (its older messages come as the list nears the top)
    val olderOnServer = messages.isNotEmpty() && viewModel.hasOlderToLoad(convKey)
    val feedInput = remember(convKey, messages, selectedModelId, modelNameOf, voiceCallItems, rowTopId, olderOnServer) {
        FeedInput(convKey, messages, selectedModelId, modelNameOf, voiceCallItems, rowTopId, olderOnServer)
    }
    val latestFeedInput by rememberUpdatedState(feedInput)
    var builtFeed by remember { mutableStateOf<FeedSnapshot?>(null) }
    LaunchedEffect(Unit) {
        snapshotFlow { latestFeedInput }
            .conflate()
            .collect { input ->
                val built = withContext(Dispatchers.Default) {
                    try {
                        FeedSnapshot.build(input)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.e("ChatScreen", "Could not build the chat's rows", e)
                        null
                    }
                }
                if (built != null) builtFeed = built
            }
    }
    // rows built while this chat had no messages yet (the moment it opened) don't count once its messages are here:
    // the loading view stays until the real rows exist, never an empty list in between
    val builtForThisChat = builtFeed?.takeIf { it.convKey == convKey && (it.messages.isNotEmpty() || messages.isEmpty()) }
    // no rows for this chat yet (it was just opened): when every message is parsed already (coming back to it) they
    // are built right here, so there is never a frame without them; otherwise the loading view shows until they come
    val instantFeed = remember(feedInput, builtForThisChat == null) {
        // (only from this chat's own messages: right after a switch the list can still be the chat left, whose rows
        // would show for a moment under this chat's header)
        if (builtForThisChat == null && (messages.isEmpty() || messages.last().conversationId == convKey) &&
            ChatFeedCache.allParsed(messages, rowTopId)) FeedSnapshot.build(feedInput) else null
    }
    // the rows this chat showed last: kept on screen while newer ones are built (the chat opened with its rows built here,
    // then its agent's messages came as new objects before the first rows built in the background: with nothing to show
    // the chat went blank for a few frames and every row came back, its footers fading in again). Only while it has
    // messages: a chat emptied (rewound, cleared) shows no old rows.
    val lastFeed = remember(convKey) { arrayOfNulls<FeedSnapshot>(1) }
    val freshFeed = builtForThisChat ?: instantFeed
    // (never an empty set: rows made while the list was briefly empty would be "kept" as a blank chat)
    if (messages.isEmpty()) lastFeed[0] = null
    else if (freshFeed != null && freshFeed.messages.isNotEmpty()) lastFeed[0] = freshFeed
    val feedSnapshot = freshFeed ?: lastFeed[0]?.takeIf { messages.isNotEmpty() }
    /** The messages the rows on screen were made from (the live [messages] may be a frame ahead). */
    val rowMessages = feedSnapshot?.messages ?: emptyList()
    val feedNotReady = feedSnapshot == null && messages.isNotEmpty()
    // folding steps into pills parses nothing: done here, so opening or closing a pill is instant
    val feedItems = remember(feedSnapshot, groupAgentSteps, groupStepsMin, expandedStepGroups) {
        StepGroups.apply(feedSnapshot?.rows ?: emptyList(), groupAgentSteps, groupStepsMin, expandedStepGroups, rowMessages)
    }
    // debug timing (CHAT_PERF): the first frame with rows of a chat just opened
    if (ChatPerf.on && feedItems.isNotEmpty()) SideEffect { ChatPerf.frame(convKey, feedItems.size) }

    // Fresh LazyListState per conversation, always at the end of the chat (no scroll position is remembered: a chat
    // opened again holds only its newest part, so the newest message is the one place that is always there)
    val hasFeedItems = feedItems.isNotEmpty()
    val listState = remember(convKey, hasFeedItems) {
        LazyListState(firstVisibleItemIndex = if (feedItems.isNotEmpty()) feedItems.size else 0)
    }

    // rows came above while the loader row was on screen (a fling to the top): the row under it goes back where it was,
    // in the same layout pass as the new rows
    feedWindow.anchorFor(feedItems)?.let { (index, offset) -> SideEffect { listState.requestScrollToItem(index, offset) } }
    // older rows are built before the user reaches them: when the list is within PREFETCH_ROWS of its top
    val windowMessages by rememberUpdatedState(messages)
    LaunchedEffect(listState, feedWindow) {
        val chatId = convKey
        // older rows were asked for at this row count: none more is asked for until they came (the count changed), the
        // list left the top part, or [FeedWindow.ASK_AGAIN_MS] passed. A fling to the top scrolls through many positions
        // while one page loads; each asking again stacked page on page (Antigravity restarted its stream each time)
        var askedAtTotal = -1
        var askedAt = 0L
        snapshotFlow { listState.firstVisibleItemIndex to listState.layoutInfo.totalItemsCount }.collect { (first, total) ->
            if (total == 0 || first > FeedWindow.PREFETCH_ROWS) {
                askedAtTotal = -1
                // (left the top part before the older rows came: nothing to put back later)
                if (first > FeedWindow.PREFETCH_ROWS * 3) feedWindow.dropAnchor()
                return@collect
            }
            val now = android.os.SystemClock.uptimeMillis()
            if (total == askedAtTotal && now - askedAt < FeedWindow.ASK_AGAIN_MS) {
                // still waiting: if the list reached its top meanwhile, the row under the loader goes back in place
                feedWindow.keepInPlace(listState)
                return@collect
            }
            askedAtTotal = total
            askedAt = now
            if (feedWindow.hasAbove) {
                feedWindow.olderStopped = false
                feedWindow.loadEarlier(windowMessages, listState)
            } else if (viewModel.hasOlderToLoad(chatId)) {
                // every loaded message has rows: the agent loads the next older part, unless the chat holds too much
                // already (its loader row then says so)
                feedWindow.olderStopped = FeedWindow.tooMuchLoaded(windowMessages)
                if (!feedWindow.olderStopped) {
                    feedWindow.keepInPlace(listState)
                    viewModel.loadOlderMessages(chatId)
                }
            }
        }
    }

    // Determine whether user is scrolled near the bottom (within the last item)
    val isAtBottomState = remember(listState) {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            if (totalItems <= 1) true
            else {
                val lastVisibleItem = layoutInfo.visibleItemsInfo.lastOrNull()
                if (lastVisibleItem == null) false
                else {
                    lastVisibleItem.index >= totalItems - 2
                }
            }
        }
    }
    val isAtBottom by isAtBottomState

    // The rows' messages as they are right now, for an action that runs on a tap (editing a prompt): read when tapped,
    // so that action is made once and doesn't change on every update
    val latestRowMessages by rememberUpdatedState(rowMessages)

    // C: is any row of the newest message on screen? While none is, message updates are paced (see readingOlder)
    val newestMessageFirstRow = remember(feedItems) { firstRowOfNewestMessage(feedItems) }
    LaunchedEffect(listState, newestMessageFirstRow) {
        snapshotFlow {
            // nothing laid out yet counts as on screen: updates are never held back while a chat opens
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: Int.MAX_VALUE
            lastVisible < newestMessageFirstRow
        }.collect { readingOlder.value = it }
    }

    var shouldAutoScroll by remember(convKey) { mutableStateOf(true) }
    var isUserDragging by remember { mutableStateOf(false) }

    val density = LocalDensity.current
    val imeInsets = WindowInsets.imeAnimationTarget
    var isKeyboardAnimating by remember { mutableStateOf(false) }

    val focusCoordinator = ai.aishaai.ui.components.LocalAppFocusCoordinator.current
    val chatInputFocusRequester = remember { androidx.compose.ui.focus.FocusRequester() }

    DisposableEffect(focusCoordinator) {
        focusCoordinator.registerScreen(
            mode = ai.aishaai.AppViewMode.CHAT,
            onRequestFocus = {
                try {
                    chatInputFocusRequester.requestFocus()
                } catch (_: Exception) {}
            },
            onClearFocus = {
                focusManager.clearFocus(force = true)
            }
        )
        onDispose {
            focusCoordinator.unregisterScreen(ai.aishaai.AppViewMode.CHAT)
        }
    }

    val emptyScrollState = rememberScrollState()

    // Track user drag interactions so programmatic scrolling never turns off shouldAutoScroll
    LaunchedEffect(listState) {
        listState.interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is DragInteraction.Start -> {
                    isUserDragging = true
                }
                is DragInteraction.Stop, is DragInteraction.Cancel -> {
                    isUserDragging = false
                }
            }
        }
    }

    // Synchronized Chat & Keyboard movement:
    // When keyboard rises, scroll list / empty state up in lockstep with the rising input bar so messages and recent workspaces stay visible.
    // When keyboard hides, Compose & Android handle layout expansion natively.
    LaunchedEffect(imeInsets, density, listState, emptyScrollState) {
        var previousIme = imeInsets.getBottom(density)

        snapshotFlow { imeInsets.getBottom(density) }
            .collect { currentIme ->
                val delta = currentIme - previousIme
                if (delta > 0) {
                    isKeyboardAnimating = true
                    if (feedItems.isNotEmpty()) {
                        // Messages list: scroll up
                        listState.scrollBy(delta.toFloat())
                    } else {
                        // Empty state in new chat: scroll up so recent workspaces remain visible
                        emptyScrollState.scrollBy(delta.toFloat())
                    }
                }
                if (currentIme == 0) {
                    isKeyboardAnimating = false
                    if (feedItems.isEmpty()) {
                        emptyScrollState.scrollTo(0)
                    }
                }
                previousIme = currentIme
            }
    }

    // TalkBack scrolls the list without a drag; read live by the observer below (TalkBack can be turned on or off while it runs)
    val talkBackScrolls by rememberUpdatedState(talkBackOn)

    // Decoupled asynchronous scroll observer - only user drags can change autoscroll state
    LaunchedEffect(listState) {
        var prevIdx = listState.firstVisibleItemIndex
        var prevOff = listState.firstVisibleItemScrollOffset

        snapshotFlow {
            Triple(listState.isScrollInProgress, listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset)
        }.collect { (isScrolling, currentIndex, currentOffset) ->
            if (isScrolling && !isKeyboardAnimating) {
                val newDir = if (currentIndex < prevIdx || (currentIndex == prevIdx && currentOffset < prevOff)) {
                    ScrollDirection.UP
                } else if (currentIndex > prevIdx || (currentIndex == prevIdx && currentOffset > prevOff)) {
                    ScrollDirection.DOWN
                } else null

                // ONLY disable auto-scroll if the USER is actively dragging/swiping upwards; with TalkBack on, any upward
                // scroll is the user's (TalkBack moves the list without a drag; following the tail only scrolls down)
                if ((isUserDragging || talkBackScrolls) && newDir == ScrollDirection.UP) {
                    shouldAutoScroll = false
                }
                prevIdx = currentIndex
                prevOff = currentOffset
            }
        }
    }

    // Re-enable auto-scroll whenever the user scrolls back to the bottom. Watched as a flow, not read by the screen:
    // a flag read here would rebuild the whole screen each time it flips while scrolling
    LaunchedEffect(listState) {
        snapshotFlow { isAtBottomState.value }.collect { atBottom ->
            if (atBottom) {
                shouldAutoScroll = true
            }
        }
    }



    var userSentMessageTrigger by remember { mutableStateOf(0) }
    // Antigravity: "Compact now" (context dialog) sends /compact, when the hub has it and the chat is free
    val agyCompact: (() -> Unit)? = if (isAgyChat && !isActivelyRunning && attachments.isEmpty() &&
        allSlashCommands.any { it.type == "command" && it.name.equals(ai.aishaai.data.remote.SlashCommandsCache.COMPACT, ignoreCase = true) }
    ) ({
        viewModel.sendMessage("/${ai.aishaai.data.remote.SlashCommandsCache.COMPACT}")
        userSentMessageTrigger++
    }) else null

    val isDarkTheme = ai.aishaai.theme.isAppInDarkTheme()

    // Background prewarm to ensure zero UI-thread lag during scroll (recent window of 12 messages)
    LaunchedEffect(messages.size, isDarkTheme) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            ChatFeedCache.prewarm(messages, windowSize = 12, isDark = isDarkTheme)
        }
    }


    // Scroll to bottom when user explicitly sends a message (instant), and once more when the rows hold the prompt
    // just sent (they are built off the main thread, so it may come a frame later); given up after a few seconds
    var promptsAtSend by remember(convKey) { mutableStateOf(-1) }
    LaunchedEffect(userSentMessageTrigger) {
        if (userSentMessageTrigger > 0) {
            shouldAutoScroll = true
            promptsAtSend = rowMessages.count { it.role == ai.aishaai.domain.model.MessageRole.USER }
            if (feedItems.isNotEmpty()) listState.scrollToItem(feedItems.size)
            delay(3_000)
            promptsAtSend = -1
        }
    }
    LaunchedEffect(feedSnapshot) {
        val before = promptsAtSend
        if (before >= 0 && feedItems.isNotEmpty() &&
            rowMessages.count { it.role == ai.aishaai.domain.model.MessageRole.USER } > before) {
            promptsAtSend = -1
            listState.scrollToItem(feedItems.size)
        }
    }

    // Smart auto-scroll during streaming & tool execution: follows live stream and tool calls smoothly without getting stuck
    val lastMsg = rowMessages.lastOrNull()
    val lastToolCalls = lastMsg?.toolCalls.orEmpty()
    val isRunningOrStreaming = isActivelyRunning || (lastMsg?.isStreaming == true) ||
        (teamDm?.finished == false && (teamDm.nativeId == null || lastMsg?.role == MessageRole.USER))

    // memory stays bounded: a while after the end of an idle chat is on screen, the rows and the agent's messages go
    // back to the chat's newest part (what was dropped is far above the screen; it loads again when scrolled to)
    val trimIdle by rememberUpdatedState(!isRunningOrStreaming)
    LaunchedEffect(listState, feedWindow) {
        val chatId = convKey
        snapshotFlow { isAtBottomState.value && trimIdle }.collectLatest { idleAtEnd ->
            if (!idleAtEnd) return@collectLatest
            delay(FeedWindow.TRIM_AFTER_MS)
            feedWindow.shrink(windowMessages)
            viewModel.trimOpenChat(chatId)
        }
    }

    // The end of a turn is one step: the working row stays until the reply's footer (tokens, actions) exists, then
    // the two cross-fade in place while the end of the chat stays pinned (no animated scroll afterwards)
    val lastIsAssistantWithText = lastMsg?.role == ai.aishaai.domain.model.MessageRole.ASSISTANT && lastMsg.content.isNotEmpty()
    val footerShown = feedItems.lastOrNull() is ChatFeedItem.AssistantFooter
    var tailFinishing by remember(convKey) { mutableStateOf(false) }
    var wasRunning by remember(convKey) { mutableStateOf(isRunningOrStreaming) }
    LaunchedEffect(convKey, isRunningOrStreaming) {
        val finished = wasRunning && !isRunningOrStreaming
        wasRunning = isRunningOrStreaming
        if (!finished) {
            tailFinishing = false
            return@LaunchedEffect
        }
        tailFinishing = true
        delay(1_000) // safety: never hold the end longer than this
        tailFinishing = false
    }
    LaunchedEffect(tailFinishing, footerShown, lastIsAssistantWithText) {
        if (tailFinishing && (footerShown || !lastIsAssistantWithText)) {
            // keep pinning for the frames in which the footer is laid out and fades in
            delay(300)
            tailFinishing = false
        }
    }
    val holdingTail = tailFinishing && lastIsAssistantWithText && !footerShown
    // a chat shown from its kept newest part (ChatTails) until its agent's messages came: when it was at its end, the
    // end stays in view while their rows come in (replies that came since it was open show under it)
    var tailCatchUp by remember(convKey) { mutableStateOf(false) }
    LaunchedEffect(convKey) {
        snapshotFlow { ChatTails.handOvers.intValue }.drop(1).collectLatest {
            tailCatchUp = true
            delay(2_000) // the new rows are built by then (off the main thread)
            tailCatchUp = false
        }
    }

    // Applied in the same layout pass as the new content (not a frame later), so the end of the chat (the working
    // row) never drops below the screen while the reply grows: the output grows above it
    FollowTail(
        listState = listState,
        rows = feedItems,
        working = isRunningOrStreaming || tailFinishing || tailCatchUp,
        shouldAutoScroll = { shouldAutoScroll },
        isUserDragging = { isUserDragging }
    )

    // The Claude Code-style working row: under the reply for as long as the agent works, but not while it waits for
    // the user (an approval or a question)
    val waitingForUser = (isClaudeChat && claudePending.isNotEmpty()) || (isOpenCodeChat && openCodePending.isNotEmpty()) || (isCodexChat && codexPending.isNotEmpty()) ||
        (isDshChat && dshPending.isNotEmpty()) ||
        lastToolCalls.any { it.status == "PENDING_APPROVAL" || it.status == "AWAITING_CHOICE" }
    val showWorkingRow = (isRunningOrStreaming || holdingTail) && !waitingForUser && !footerShown

    val activeChatProject by IdeDaemonManager.activeProject.collectAsState()
    val usedProjects by IdeDaemonManager.projects.collectAsState()
    var showProjectDropdown by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        IdeDaemonManager.loadProjects(conversations)
    }

    LaunchedEffect(Unit) {
        IdeDaemonManager.serverReconnectedEvent.collect {
            IdeDaemonManager.loadProjects(conversations)
        }
    }

    var activeMarkdownDoc by remember { mutableStateOf<Pair<String, String>?>(null) }
    var activeFileDetailsPath by remember { mutableStateOf<String?>(null) }

    val conversationBackStack = rememberSaveable(
        saver = androidx.compose.runtime.saveable.listSaver(
            save = { it.toList() },
            restore = { mutableStateListOf<String>().apply { addAll(it) } }
        )
    ) {
        mutableStateListOf<String>()
    }

    val startJarvisChat: (ai.aishaai.domain.model.AgentKind?) -> Unit = { agent ->
        ai.aishaai.ui.teams.TeamsNav.closeMainChat()
        conversationBackStack.clear()
        val problem = ai.aishaai.data.jarvis.JarvisController.startTextChat(agent)
        if (problem != null) android.widget.Toast.makeText(context, problem, android.widget.Toast.LENGTH_LONG).show()
        else scope.launch { drawerState.close() }
    }
    val showJarvisShortcut = jarvisEnabled && !isJarvisTextChat
    var showJarvisModeConfirmation by rememberSaveable { mutableStateOf(false) }
    val newChatAgentPicker: @Composable () -> Unit = {
        val teamMembers by ai.aishaai.data.teams.TeamCore.members.collectAsState()
        val teamVersion by ai.aishaai.data.teams.TeamCore.version.collectAsState()
        val teamPending by ai.aishaai.data.teams.TeamCore.pending.collectAsState()
        val teamChats = remember(teamVersion) { if (ai.aishaai.data.teams.TeamCore.attached) ai.aishaai.data.teams.TeamCore.chats() else emptyList() }
        val teamsAvailable = !isInFloatingWindow && ai.aishaai.data.teams.TeamCore.attached && (teamMembers.isNotEmpty() || teamChats.isNotEmpty())
        val linkedTeamMember = remember(currentConv?.id, teamPending, teamVersion) {
            if (ai.aishaai.data.teams.TeamCore.attached) ai.aishaai.data.teams.TeamCore.memberOfChat(currentConv?.id) else null
        }
        ai.aishaai.ui.components.AgentPicker(
            selected = currentConv?.agent ?: newChatAgent,
            onSelect = pickAgent,
            modifier = Modifier.padding(top = 16.dp),
            agents = enabledAgents,
            statusColors = agentEntries.associate { it.agent to it.color },
            statusLabels = agentEntries.associate { it.agent to it.label },
            onNewJarvisChat = if (showJarvisShortcut) { { showJarvisModeConfirmation = true } } else null,
            teamsSelected = linkedTeamMember != null,
            onOpenTeams = if (teamsAvailable) { { ai.aishaai.ui.teams.TeamsOverlayState.showNewChatPicker.value = true } } else null
        )
    }

    /** Opens a chat Jarvis points at (a task of its team) and keeps the way back to the Jarvis chat. */
    // made once (it goes to the Jarvis cards in the list): reads the chat, rows and scroll position when tapped
    val openJarvisLinkedChat: (String) -> Unit = remember(viewModel, conversationBackStack) {
        { targetId ->
            val currentId = currentConv?.id
            if (!currentId.isNullOrBlank() && !currentId.equals(targetId, ignoreCase = true)) {
                ai.aishaai.ui.components.ChatViewStash.save(currentId, linkOpenGroups.keys.toSet())
                conversationBackStack.add(currentId)
            }
            viewModel.selectConversation(targetId)
        }
    }
    val navigateBackConversation: () -> Unit = {
        while (conversationBackStack.isNotEmpty()) {
            val prevId = conversationBackStack.removeAt(conversationBackStack.lastIndex)
            // Jarvis chats are not in `conversations` (listed apart, under Jarvis) but are valid places to go back to
            if (conversations.isEmpty() || conversations.any { it.id.equals(prevId, ignoreCase = true) } ||
                jarvisConversations.any { it.id.equals(prevId, ignoreCase = true) } || prevId in jarvisManagers.keys) {
                viewModel.selectConversation(prevId)
                break
            }
        }
    }

    BackHandler(enabled = showArtifactsDrawer) {
        showArtifactsDrawer = false
    }

    BackHandler(enabled = conversationBackStack.isNotEmpty() && !drawerState.isOpen && drawerState.targetValue != DrawerValue.Open && !showArtifactsDrawer) {
        navigateBackConversation()
    }

    // Back shrinks the expanded text box first (registered last, so it comes before the handlers above)
    BackHandler(enabled = inputExpanded && !drawerState.isOpen && !showArtifactsDrawer) {
        inputExpanded = false
    }

    val currentUriHandler = androidx.compose.ui.platform.LocalUriHandler.current

    // tapped paths that are not Markdown: text opens in the IDE, anything else (video, PDF, archive…) asks which app
    val fileLinkOpener = ai.aishaai.ui.files.rememberFileLinkOpener(
        onOpenedInIde = onNavigateToIde,
        onPreviewMarkdown = { mdPath ->
            scope.launch {
                val content = try {
                    val f = File(mdPath)
                    if (f.exists()) f.readText() else (IdeApiClient.readFile(mdPath) ?: "")
                } catch (e: Exception) {
                    IdeApiClient.readFile(mdPath) ?: ""
                }
                activeMarkdownDoc = mdPath to content
            }
        },
        onShowFolder = onNavigateToFiles?.let { showFiles ->
            { folder: String ->
                ai.aishaai.data.files.ExplorerNav.open("screen", folder)
                showFiles()
            }
        }
    )

    // What the link handler needs, as it is when a link is tapped. The handler itself is made once: it goes to every
    // row through a static composition local, so a new one rebuilt the whole screen (it was made again whenever
    // "at bottom" flipped, a row was added or the chat list refreshed, which made scrolling and streaming stutter)
    val linkFileOpener by rememberUpdatedState(fileLinkOpener)
    val fileLinkHandler = remember(scope) {
        FileLinkHandler(
            onOpenFile = { rawUrl ->
                try {
                    val decoded = try { java.net.URLDecoder.decode(rawUrl, "UTF-8") } catch (_: Exception) { rawUrl }
                    val cleanPath = resolveChatFileLink(decoded.removePrefix("file://").substringBefore("#"), currentConv?.workspaceUri)
                    val isMd = cleanPath.endsWith(".md", ignoreCase = true) || cleanPath.endsWith(".markdown", ignoreCase = true)
                    if (isMd) {
                        scope.launch {
                            val content = try {
                                val f = File(cleanPath)
                                if (f.exists()) f.readText() else (IdeApiClient.readFile(cleanPath) ?: "")
                            } catch (e: Exception) {
                                IdeApiClient.readFile(cleanPath) ?: ""
                            }
                            activeMarkdownDoc = cleanPath to content
                        }
                    } else {
                        linkFileOpener.open(cleanPath)
                    }
                } catch (e: Exception) {
                    Log.e("ChatScreen", "Error opening file link $rawUrl", e)
                }
            },
            onShowDetails = { rawUrl ->
                val decoded = try { java.net.URLDecoder.decode(rawUrl, "UTF-8") } catch (_: Exception) { rawUrl }
                val cleanPath = resolveChatFileLink(decoded.removePrefix("file://").substringBefore("#"), currentConv?.workspaceUri)
                activeFileDetailsPath = cleanPath
            },
            onOpenConversation = { convId ->
                val cleanId = convId.trim()
                val target = conversations.find { it.id.equals(cleanId, ignoreCase = true) }
                if (target != null) {
                    val currentId = currentConv?.id
                    if (!currentId.isNullOrBlank() && !currentId.equals(target.id, ignoreCase = true)) {
                        ai.aishaai.ui.components.ChatViewStash.save(currentId, linkOpenGroups.keys.toSet())
                        conversationBackStack.add(currentId)
                    }
                    viewModel.selectConversation(target.id)
                    if (drawerState.isOpen) {
                        scope.launch { drawerState.close() }
                    }
                } else {
                    // not in the chat list (yet): a subagent's chat, opened from its tool card. Its agent follows from the
                    // id (Claude "agent-<id>", OpenCode "ses_…") or, for Antigravity, from the chat it was opened in.
                    val kind = when {
                        cleanId.startsWith("agent-") -> ai.aishaai.domain.model.AgentKind.CLAUDE
                        cleanId.startsWith("ses_") -> ai.aishaai.domain.model.AgentKind.OPENCODE
                        // a dsh subagent's chat (its id is a bare uuid): opened from a card in a dsh chat
                        currentConv?.agent == ai.aishaai.domain.model.AgentKind.DSH -> ai.aishaai.domain.model.AgentKind.DSH
                        currentConv?.agent == ai.aishaai.domain.model.AgentKind.AGY && cleanId.matches(Regex("[0-9a-fA-F-]{16,}")) ->
                            ai.aishaai.domain.model.AgentKind.AGY
                        else -> null
                    }
                    if (kind != null) {
                        currentConv?.id?.takeIf { it.isNotBlank() }?.let { currentId ->
                            ai.aishaai.ui.components.ChatViewStash.save(currentId, linkOpenGroups.keys.toSet())
                            conversationBackStack.add(currentId)
                        }
                        viewModel.selectConversation(cleanId, kind)
                        if (drawerState.isOpen) scope.launch { drawerState.close() }
                    } else {
                        android.widget.Toast.makeText(context, L.chat.screen.thisConversationDoesntExist, android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
            }
        )
    }

    LaunchedEffect(fileLinkHandler) {
        ai.aishaai.ui.components.ActiveFileLinkHandlerHolder.current = fileLinkHandler
    }

    var pendingChatLinkUrl by remember { mutableStateOf<String?>(null) }
    val currentOnNavigateToBrowser by rememberUpdatedState(onNavigateToBrowser)
    val safeUriHandler = remember(currentUriHandler, fileLinkHandler) {
        object : androidx.compose.ui.platform.UriHandler {
            override fun openUri(uri: String) {
                if (uri.startsWith("file://", ignoreCase = true) || uri.startsWith("/")) {
                    fileLinkHandler.onOpenFile(uri)
                } else if (uri.startsWith("conversation://", ignoreCase = true)) {
                    val convId = uri.removePrefix("conversation://").substringBefore("#").substringBefore("/").trim()
                    fileLinkHandler.onOpenConversation(convId)
                } else if (uri.startsWith("http://", ignoreCase = true) || uri.startsWith("https://", ignoreCase = true)) {
                    when (viewModel.authPreferences.getChatLinkOpenModeSync().uppercase()) {
                        "IN_APP" -> ai.aishaai.ui.components.openUrlInBuiltInBrowser(context, uri, currentOnNavigateToBrowser)
                        "EXTERNAL" -> runCatching { currentUriHandler.openUri(uri) }.onFailure { e ->
                            Log.e("ChatScreen", "Failed to open external URI: $uri", e)
                            AppToastHelper.showToast(L.chat.linkOpener.couldNotOpenExternal, ChatToastType.ERROR)
                        }
                        else -> pendingChatLinkUrl = uri
                    }
                } else {
                    try {
                        currentUriHandler.openUri(uri)
                    } catch (e: Exception) {
                        Log.e("ChatScreen", "Failed to open external URI: $uri", e)
                    }
                }
            }
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }

    // Keep the drawer's captures out of the chat content lambda so its DEX constructor fits in an invoke instruction.
    val drawerContent: @Composable () -> Unit = {
        val teamMembers by ai.aishaai.data.teams.TeamCore.members.collectAsState()
        val teamVersion by ai.aishaai.data.teams.TeamCore.version.collectAsState()
        val teamSpeaking by ai.aishaai.data.teams.chats.ChatEngine.speaking.collectAsState()
        val selectedTeamChat by ai.aishaai.ui.teams.TeamsNav.mainChatId.collectAsState()
        val teamChats = remember(teamVersion) { if (ai.aishaai.data.teams.TeamCore.attached) ai.aishaai.data.teams.TeamCore.chats() else emptyList() }
        val teamUnread = remember(teamChats, teamVersion) {
            teamChats.filter { it.kind != ai.aishaai.data.teams.ChatKind.SIDE }
                .associate { it.id to ai.aishaai.data.teams.TeamCore.unread(it) }
        }
        val teamsAvailable = !isInFloatingWindow && ai.aishaai.data.teams.TeamCore.attached && (teamMembers.isNotEmpty() || teamChats.isNotEmpty())
        ChatHistoryDrawer(
            conversations = conversations,
            jarvisEnabled = jarvisEnabled,
            jarvisConversations = jarvisConversations,
            onNewJarvisChat = startJarvisChat,
            enabledAgents = enabledAgents,
            teamsEnabled = teamsAvailable,
            teamChats = teamChats,
            selectedTeamChatId = selectedTeamChat,
            teamChatSpeaking = teamSpeaking,
            teamChatUnread = teamUnread,
            onSelectTeamChat = { chatId ->
                ai.aishaai.ui.teams.TeamsNav.openChatInMain(chatId)
                scope.launch { drawerState.close() }
            },
            onNewGroupChat = if (teamMembers.isNotEmpty()) {
                {
                    scope.launch { drawerState.close() }
                    ai.aishaai.ui.teams.TeamsOverlayState.showNewGroup.value = true
                }
            } else null,
            onNewMemberChat = if (teamMembers.isNotEmpty()) {
                {
                    scope.launch { drawerState.close() }
                    ai.aishaai.ui.teams.TeamsOverlayState.showMemberPick.value = true
                }
            } else null,
            onOpenTeamsHub = {
                scope.launch { drawerState.close() }
                ai.aishaai.ui.teams.TeamsNav.open()
            },
            onDeleteTeamChat = { chatId ->
                if (ai.aishaai.ui.teams.TeamsNav.mainChatId.value == chatId) ai.aishaai.ui.teams.TeamsNav.closeMainChat()
                ai.aishaai.data.teams.TeamCore.deleteChat(chatId)
            },
            onMuteTeamChat = { chatId, until ->
                ai.aishaai.data.teams.TeamCore.muteChat(chatId, until)
            },
            currentConversationId = currentConv?.id,
            activeInstances = activeInstances,
            isLoading = isConversationsLoading,
            hasReceivedInitialSync = hasReceivedInitialSync,
            systemConnectionState = systemConnectionState,
            errorMessage = conversationError,
            isStreaming = isActivelyRunning,
            groupByWorkspace = groupChatsByWorkspace,
            showArchived = showArchivedChats,
            onToggleShowArchived = { viewModel.setShowArchivedChats(it) },
            onToggleGroupByWorkspace = { viewModel.setGroupChatsByWorkspace(it) },
            onRetry = { viewModel.retryConnections() },
            isOpen = drawerState.isOpen || drawerState.targetValue == DrawerValue.Open,
            onSelectConversation = { id ->
                Log.d("CHAT_OPEN_DEBUG", "🎯 [ChatScreen] User selected conversation: id=$id")
                ai.aishaai.ui.teams.TeamsNav.closeMainChat()
                conversationBackStack.clear()
                viewModel.selectConversation(id)
                scope.launch { drawerState.close() }
            },
            onNewChat = {
                ai.aishaai.ui.teams.TeamsNav.closeMainChat()
                conversationBackStack.clear()
                viewModel.startNewChat()
                scope.launch { drawerState.close() }
            },
            onDeleteConversation = { id ->
                FeedWindow.forget(id)
                conversationBackStack.removeAll { it.equals(id, ignoreCase = true) }
                viewModel.deleteConversation(id)
            },
            onForkConversation = { id ->
                ai.aishaai.ui.teams.TeamsNav.closeMainChat()
                conversationBackStack.clear()
                viewModel.forkConversation(id)
                scope.launch { drawerState.close() }
            },
            onTerminateInstance = { id ->
                viewModel.terminateInstance(id)
            },
            onSearchQueryChange = { query ->
                viewModel.searchConversations(query)
            },
            authInfo = agyAuthInfo,
            isAuthBusy = isAuthBusy,
            onLogin = {
                viewModel.loginToAgyHub(force = true)
            },
            onLogout = {
                viewModel.logoutFromAgyHub()
            },
            onCheckAuth = {
                viewModel.checkAgyAuthStatus(userInitiated = true)
            },
            onCancelLogin = {
                viewModel.cancelAgyLogin()
            },
            onOpenSettings = {
                showSettingsDialog = true
                scope.launch { drawerState.close() }
            },
            // the sidebar stays open: the picker floats over it so the new look shows on the sidebar and the chat
            onOpenThemes = { showThemePanel = !showThemePanel },
            pcButton = if (pcConnectEnabled) ({ ai.aishaai.ui.pc.PcDrawerButton(onClick = { showPcSheet = true }) }) else null,
            agyEnabled =ai.aishaai.domain.model.AgentKind.AGY in enabledAgents,
            accountsButton = {
                ai.aishaai.ui.agents.AccountsButton(
                    agy = agyEntry,
                    claude = claudeEntry,
                    agyAuth = agyAuthInfo,
                    claudeStatus = claudeStatus,
                    onClick = { showAccountsDialog = true },
                    openCode = openCodeEntry,
                    codex = codexEntry,
                    codexEmail = codexAccount?.email,
                    dsh = agentEntries.firstOrNull { it.agent == ai.aishaai.domain.model.AgentKind.DSH }
                )
            },
            claudeActions = chatDrawerActions
        )
    }

    CompositionLocalProvider(
        LocalFileLinkHandler provides fileLinkHandler,
        ai.aishaai.ui.components.LocalChatWorkspace provides currentConv?.workspaceUri?.takeIf { it.isNotBlank() }?.let { ai.aishaai.data.remote.HostFileUri.toPath(it) },
        androidx.compose.ui.platform.LocalUriHandler provides safeUriHandler,
        ai.aishaai.ui.components.LocalSnackbarHostState provides snackbarHostState
    ) {
        // the theme's wallpaper behind the whole chat screen (TEST: only a few themes have one, see ThemeExtras)
        Box(modifier = Modifier.fillMaxSize().themeWallpaper()) {
            ModalNavigationDrawer(
                drawerState = drawerState,
                // While the artifacts panel or floating terminal is open, keep TalkBack and D-pad focus out of the chat behind it.
                modifier = Modifier.hiddenWhileOffscreen(!showArtifactsDrawer && !(showLocalTerminalDialog && isInFloatingWindow)),
                drawerContent = drawerContent
            ) {
        ai.aishaai.ui.agents.BridgeVersionDialog()
        if (pendingLoginUrl != null) {
            val targetUrl = pendingLoginUrl!!
            val remoteSignIn = AuthPreferences.currentRemoteMode
            var pastedCallback by remember(targetUrl) { mutableStateOf("") }
            var callbackStatus by remember(targetUrl) { mutableStateOf<String?>(null) }
            var callbackBusy by remember(targetUrl) { mutableStateOf(false) }
            AlertDialog(
                onDismissRequest = viewModel::cancelAgyLogin,
                title = {
                    Text(
                        text = L.chat.screen.signInWithBrowser,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                },
                text = {
                    Column {
                        Text(
                            text = L.chat.screen.antigravityRequiresGoogleAuthentication,
                            fontSize = 13.5.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        if (!remoteSignIn) {
                            Text(
                                text = L.chat.screen.doYouWantToOpenYour,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        } else {
                            Text(
                                text = L.chat.screen.n1OpenTheBrowserAndSign,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = pastedCallback,
                                onValueChange = { pastedCallback = it; callbackStatus = null },
                                label = { Text("Address starting with http://localhost") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            callbackStatus?.let {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = it,
                                    fontSize = 12.sp,
                                    color = if (it.startsWith("✓")) ai.aishaai.theme.AppColors.success else Color.Red
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (remoteSignIn) {
                            Button(
                                onClick = {
                                    callbackBusy = true
                                    callbackStatus = L.chat.screen.sendingToTheServer
                                    viewModel.forwardLoginCallback(targetUrl, pastedCallback) { result ->
                                        callbackBusy = false
                                        result.fold(
                                            {
                                                callbackStatus = L.chat.screen.sentFinishingSignIn
                                                viewModel.clearPendingLoginUrl()
                                            },
                                            { callbackStatus = "✗ ${it.message}" }
                                        )
                                    }
                                },
                                enabled = pastedCallback.isNotBlank() && !callbackBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = ClaudeTerracotta)
                            ) {
                                Text(L.chat.screen.finish, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Button(
                            onClick = {
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    context.startActivity(intent)
                                } catch (e: Exception) {
                                    android.util.Log.e("ChatScreen", "Failed to open browser: ${e.message}")
                                }
                                // a remote sign-in stays open for the paste step
                                if (!remoteSignIn) viewModel.clearPendingLoginUrl()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ClaudeTerracotta)
                        ) {
                            Text(L.chat.screen.openBrowser, fontWeight = FontWeight.SemiBold)
                        }
                    }
                },
                dismissButton = {
                    TextButton(onClick = viewModel::cancelAgyLogin) {
                        Text(L.common.cancel)
                    }
                }
            )
        }
        agyLoginIssue?.let { issue ->
            val verifyUrl = issue.verificationUrl
            AlertDialog(
                onDismissRequest = { viewModel.clearAgyLoginIssue() },
                title = {
                    Text(
                        text = if (verifyUrl != null) L.chat.screen.accountVerificationRequired else L.chat.screen.cantSignInToAntigravity,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                },
                text = {
                    Text(
                        text = issue.message,
                        fontSize = 13.5.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                confirmButton = {
                    if (verifyUrl != null) {
                        Button(
                            onClick = {
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(verifyUrl)).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    context.startActivity(intent)
                                } catch (e: Exception) {
                                    android.util.Log.e("ChatScreen", "Failed to open browser: ${e.message}")
                                }
                                viewModel.clearAgyLoginIssue()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ClaudeTerracotta)
                        ) {
                            Text(L.chat.screen.verifyAccount, fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        Button(
                            onClick = { viewModel.clearAgyLoginIssue() },
                            colors = ButtonDefaults.buttonColors(containerColor = ClaudeTerracotta)
                        ) {
                            Text(L.common.ok, fontWeight = FontWeight.SemiBold)
                        }
                    }
                },
                dismissButton = if (verifyUrl != null) {
                    {
                        TextButton(onClick = { viewModel.clearAgyLoginIssue() }) {
                            Text(L.common.cancel)
                        }
                    }
                } else null
            )
        }
        val activeTeamChatId by ai.aishaai.ui.teams.TeamsNav.mainChatId.collectAsState()
        BackHandler(enabled = !isInFloatingWindow && activeTeamChatId != null && !drawerState.isOpen && drawerState.targetValue != DrawerValue.Open) {
            ai.aishaai.ui.teams.TeamsNav.closeMainChat()
        }
        if (!isInFloatingWindow && activeTeamChatId != null) {
            ai.aishaai.ui.teams.TeamChatMainScaffold(
                vm = viewModel,
                chatId = activeTeamChatId!!,
                isVisible = !drawerState.isOpen,
                onOpenDrawer = { scope.launch { drawerState.open() } },
                onNewChat = {
                    ai.aishaai.ui.teams.TeamsNav.closeMainChat()
                    conversationBackStack.clear()
                    viewModel.startNewChat()
                },
                onChatDeleted = { ai.aishaai.ui.teams.TeamsNav.closeMainChat() }
            )
        } else Scaffold(
            snackbarHost = {},
            topBar = topBar@{
                // no bar while the text box is expanded: the box reaches the top of the screen
                if (inputExpanded) return@topBar
                ChatTopBarSection(
                    viewModel = viewModel,
                    freeUi = freeUi,
                    currentConv = currentConv,
                    conversations = conversations,
                    jarvisConversations = jarvisConversations,
                    messages = messages,
                    listState = listState,
                    drawerState = drawerState,
                    scope = scope,
                    systemConnectionState = systemConnectionState,
                    agentEntries = agentEntries,
                    cloudProjects = cloudProjects,
                    isInFloatingWindow = isInFloatingWindow,
                    showSettingsDialog = showSettingsDialog,
                    conversationBackStack = conversationBackStack,
                    navigateBackConversation = navigateBackConversation,
                    chatDrawerActions = chatDrawerActions,
                    onShowProjectPicker = { showProjectPickerDialog = true },
                    onShowLocalServerOutput = { showLocalServerOutputDialog = true },
                    onShowLocalToolsInstall = { showLocalToolsInstallDialog = true },
                    onShowChatTelemetry = { showChatTelemetryDialog = true },
                    onMinimizeWindow = onMinimizeWindow,
                    onOpenFullScreen = onOpenFullScreen,
                    onNavigateToIde = onNavigateToIde,
                    onNavigateToTerminal = onNavigateToTerminal,
                    onNavigateToBrowser = onNavigateToBrowser,
                    onNavigateToNotes = onNavigateToNotes,
                    onNavigateToFiles = onNavigateToFiles
                )
            },
            containerColor = ai.aishaai.theme.chatPartBackground(),
            contentWindowInsets = WindowInsets.statusBars
        ) { paddingValues ->
            // Synchronized container that moves seamlessly with the IME keyboard
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .navigationBarsPadding()
                    .windowInsetsPadding(WindowInsets.imeAnimationTarget)
            ) {
                Box(
                    modifier = Modifier
                        // the expanded text box takes the screen: the chat folds to nothing but stays loaded, so its
                        // scroll position is still there when the box shrinks back
                        .then(if (inputExpanded) Modifier.height(0.dp) else Modifier.weight(1f))
                        .fillMaxWidth()
                        .onGloballyPositioned { coords ->
                            // This box ends where the input area starts; the jump button sits 12dp + 38dp above that.
                            // Y only: the chat is hidden by moving it sideways, which doesn't change it.
                            val bottomY = coords.localToRoot(Offset(0f, coords.size.height.toFloat())).y
                            onBottomAreaTopChanged(if (inputExpanded) null else bottomY - with(density) { (12 + 38).dp.toPx() })
                        }
                ) {
                    val sysStatus = systemConnectionState.status
                    val isServerInitializing = sysStatus == ai.aishaai.data.remote.SystemStatus.STARTING || sysStatus == ai.aishaai.data.remote.SystemStatus.ACQUIRING_CSRF || (sysStatus == ai.aishaai.data.remote.SystemStatus.OFFLINE && isInitialGracePeriod)
                    val isServerStopped = sysStatus == ai.aishaai.data.remote.SystemStatus.OFFLINE && !isInitialGracePeriod
                    // Jarvis' chats are not in `conversations` (they are hidden and listed apart, under Jarvis), but they are
                    // existing chats too: while one loads, show the loading skeleton like for any other chat
                    val isExistingConversation = currentConv != null && currentConv?.title != "New Chat" &&
                        (conversations.any { it.id == currentConv?.id } || jarvisConversations.any { it.id == currentConv?.id })
                    // agy missing: the hub's "agy is not installed" error is also this chat's error, and an existing chat
                    // never finishes loading. Both step aside for the empty view's "not installed" card with Install.
                    val agyMissingHere = isAgyChat && agyNotInstalled
                    val isExistingChat = (messages.isEmpty() && isExistingConversation && isLoadingConversation && !agyMissingHere) ||
                        // the messages are here but their rows are still being built (a big chat just opened)
                        feedNotReady
                    Log.d("CHAT_OPEN_DEBUG", "🖥️ [ChatScreen Render] convId=${currentConv?.id}, title='${currentConv?.title}', isLoading=$isLoadingConversation, isExisting=$isExistingChat, msgCount=${messages.size}, error=$conversationError, isServerStopped=$isServerStopped")

                    if ((isAgyChat && (isServerStopped || isServerInitializing || (sysStatus == ai.aishaai.data.remote.SystemStatus.OFFLINE && ai.aishaai.ui.onboarding.FirstSetup.linux == ai.aishaai.ui.onboarding.FirstSetup.Linux.SKIPPED)) && messages.isEmpty()) ||
                        (!conversationError.isNullOrBlank() && messages.isEmpty() && (isExistingConversation || currentConv != null) && !agyMissingHere)
                    ) {
                        ChatEmptyServerStateSection(
                            viewModel = viewModel,
                            currentConv = currentConv,
                            isAgyChat = isAgyChat,
                            isFreshNewChat = isFreshNewChat,
                            isServerStopped = isServerStopped,
                            isServerInitializing = isServerInitializing,
                            isExistingConversation = isExistingConversation,
                            agyMissingHere = agyMissingHere,
                            conversationError = conversationError,
                            enabledAgents = enabledAgents,
                            showJarvisShortcut = showJarvisShortcut,
                            newChatAgentPicker = newChatAgentPicker,
                            emptyScrollState = emptyScrollState,
                            isInFloatingWindow = isInFloatingWindow,
                            showLocalToolsInstallDialog = showLocalToolsInstallDialog,
                            onShowLocalToolsInstall = { showLocalToolsInstallDialog = true },
                            onOpenConnectPcSettings = {
                                requestedSettingsSection = ai.aishaai.ui.settings.SettingsSection.CONNECT_PC
                                showSettingsDialog = true
                            }
                        )
                    } else if (isExistingChat) {
                        // an empty area first: rows that come within 150 ms (most opens) never flash the skeleton
                        ai.aishaai.ui.components.ConversationLoadingSkeleton(appearAfterMs = 150)
                    } else if (messages.isEmpty() && voiceCallItems.isEmpty()) {
                        BoxWithConstraints(
                            modifier = Modifier.fillMaxSize()
                        ) {
                            val minHeight = maxHeight
                            // the cards / greeting centered, the new chat's agent picker pinned at the bottom (the last
                            // slot, always there): it doesn't move when switching agents changes the card above
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(emptyScrollState)
                                    .heightIn(min = minHeight)
                                    .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = ai.aishaai.ui.components.CenteredAbovePinnedLast
                            ) {
                                if (!isNetworkConnected) {
                                    ai.aishaai.ui.components.NewChatOfflinePromptCard(
                                        modifier = Modifier.padding(bottom = 20.dp)
                                    )
                                }

                                ChatAgentEmptySetupSection(
                                    viewModel = viewModel,
                                    freeUi = freeUi,
                                    currentConv = currentConv,
                                    isNetworkConnected = isNetworkConnected,
                                    serverRestarting = serverRestarting,
                                    claudeChatState = claudeChatState,
                                    claudeStatusError = claudeStatusError,
                                    onShowClaudeLogin = { showClaudeLogin = true },
                                    openClaudeSetup = openClaudeSetup,
                                    openCodeState = openCodeState,
                                    openCodeEntry = openCodeEntry,
                                    codexState = codexState,
                                    codexEntry = codexEntry,
                                    agyNotInstalled = agyNotInstalled,
                                    agyEntry = agyEntry,
                                    agentEntries = agentEntries,
                                    systemConnectionState = systemConnectionState,
                                    isJarvisTextChat = isJarvisTextChat,
                                    inputState = inputState,
                                    needsApiModel = needsApiModel,
                                    onOpenChatModelSelector = openChatModelSelector,
                                    onOpenCodexAccountSettings = {
                                        codexSettingsPage = ai.aishaai.ui.codex.CodexSettingsPage.ACCOUNT
                                        showSettingsDialog = true
                                    },
                                    onShowServerLogs = { showLocalServerOutputDialog = true }
                                )

                                // the last slot (CenteredAbovePinnedLast puts it at the bottom): the new chat's agent picker
                                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    if (isFreshNewChat) {
                                        newChatAgentPicker()
                                    }
                                }
                            }
                        }
                    } else {
                        ChatFeedListSection(
                            viewModel = viewModel,
                            freeUi = freeUi,
                            currentConv = currentConv,
                            feedItems = feedItems,
                            listState = listState,
                            feedWindow = feedWindow,
                            latestRowMessages = latestRowMessages,
                            openStepGroups = openStepGroups,
                            messageCheckpoints = messageCheckpoints,
                            selectedModelId = selectedModelId,
                            isAgyChat = isAgyChat,
                            isClaudeChat = isClaudeChat,
                            isCodexChat = isCodexChat,
                            isReadOnlyChat = isReadOnlyChat,
                            showWorkingRow = showWorkingRow,
                            claudeCompacting = claudeCompacting,
                            agyCompacting = agyCompacting,
                            artifactsCount = artifacts.size,
                            inputState = inputState,
                            openJarvisLinkedChat = openJarvisLinkedChat,
                            onOpenVoiceTranscript = { openVoiceTranscript = it },
                            onPendingMessageAction = { pendingMessageAction = it },
                            onOpenRestoreSheet = { restoreSheetFor = it },
                            onShowRawPayload = { showRawPayloadDialog = it },
                            onShowArtifactsDrawer = { showArtifactsDrawer = true },
                            onUserSentMessage = { userSentMessageTrigger++ }
                        )
                    }

                    ChatJumpButton(
                        listState = listState,
                        isAtBottom = { isAtBottom },
                        rowCount = feedItems.size,
                        onJump = {
                            scope.launch { listState.scrollToItem(feedItems.size) }
                        }
                    )

                    // a long DeepSeek Harness chat: its earlier turns, read on a tap at the top (capture-free helper)

                    // The user's prompts: the list and the previous / next arrows, opened by the Prompts chip in the
                    // agent's chip row. Only listState and feedItems, already used here (this lambda is at its capture limit)
                    PromptNavigator(
                        listState = listState,
                        rows = feedItems,
                        arrowsModifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 12.dp)
                    )

                    ChatSlashAndMentionOverlays(
                        viewModel = viewModel,
                        currentConv = currentConv,
                        inputState = inputState,
                        activeConversationKey = activeConversationKey,
                        activeDraftKey = activeDraftKey,
                        needsApiModel = needsApiModel,
                        activeChatProject = activeChatProject,
                        effectiveSlashCommands = effectiveSlashCommands,
                        agyHubUrl = agyHubUrl,
                        isActivelyRunning = isActivelyRunning,
                        systemConnectionState = systemConnectionState,
                        focusManager = focusManager,
                        keyboardController = keyboardController,
                        handleCodexCommand = handleCodexCommand,
                        handleClaudeCommand = handleClaudeCommand,
                        onShowModelSelector = openChatModelSelector,
                        onShowAgyContext = { showAgyContext = true },
                        onUserSentMessage = { userSentMessageTrigger++ }
                    )
                }

                // Active Read Aloud Mini-Bar (Pause / Stop / Speed for both full replies and selected text)
                ai.aishaai.ui.components.ChatReadAloudBar(visible = !inputExpanded)

                ChatBridgeStatusBanners(
                    viewModel = viewModel,
                    isAgyChat = isAgyChat,
                    hasMessages = messages.isNotEmpty(),
                    inputExpanded = inputExpanded
                )

                ChatApprovalAndQuestionSection(
                    viewModel = viewModel,
                    currentConv = currentConv,
                    messages = messages,
                    isActivelyRunning = isActivelyRunning,
                    conversationError = conversationError,
                    claudeCompacting = claudeCompacting,
                    agyCompacting = agyCompacting,
                    talkBackOn = talkBackOn
                )

                // the agents' strips make room while the text box is expanded
                if (!inputExpanded) {
                    ChatAgentControlsSection(
                        viewModel = viewModel,
                        freeUi = freeUi,
                        currentConv = currentConv,
                        messages = messages,
                        chatSubagents = chatSubagents,
                        isReadOnlyChat = isReadOnlyChat,
                        isInFloatingWindow = isInFloatingWindow,
                        isActivelyRunning = isActivelyRunning,
                        systemConnectionState = systemConnectionState,
                        serverRestarting = serverRestarting,
                        claudeChatState = claudeChatState,
                        onShowClaudeLogin = { showClaudeLogin = true },
                        openClaudeSetup = openClaudeSetup,
                        jarvisEnabled = jarvisEnabled,
                        isJarvisTextChat = isJarvisTextChat,
                        jarvisConversations = jarvisConversations,
                        openJarvisLinkedChat = openJarvisLinkedChat,
                        onOpenConversation = { id -> fileLinkHandler.onOpenConversation(id) },
                        onOpenPermissionSettings = {
                            requestedSettingsSection = ai.aishaai.ui.settings.SettingsSection.COMMANDS
                            showSettingsDialog = true
                        },
                        agyCompact = agyCompact,
                        cloudProjects = cloudProjects,
                        onShowCloudProjects = { showCloudProjects = true },
                        onShowCloudPreview = { showCloudPreview = true },
                        onShowCloudRunCommand = { showCloudRunCommand = true }
                    )
                }

                // a subagent's chat can only be read: a note instead of the input
                if (isReadOnlyChat) {
                    ai.aishaai.ui.claude.ReadOnlySubagentNote(currentConv?.subagentTypeName)
                }

                freeUi.fallbackWaitingNotice?.let { notice ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = GeminiBlue.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, GeminiBlue.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = notice,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                // Chat Input Bar with Bottom Model & Thinking Selector Pills (Claude Android Style)
                ChatComposerInputSection(
                    viewModel = viewModel,
                    freeUi = freeUi,
                    currentConv = currentConv,
                    enabledModels = enabledModels,
                    isReadOnlyChat = isReadOnlyChat,
                    systemConnectionState = systemConnectionState,
                    agyNotInstalled = agyNotInstalled,
                    claudeChatState = claudeChatState,
                    openCodeState = openCodeState,
                    codexState = codexState,
                    inputState = inputState,
                    activeConversationKey = activeConversationKey,
                    activeDraftKey = activeDraftKey,
                    needsApiModel = needsApiModel,
                    inputExpanded = inputExpanded,
                    onExpandedChange = { inputExpanded = it },
                    focusManager = focusManager,
                    keyboardController = keyboardController,
                    chatInputFocusRequester = chatInputFocusRequester,
                    isActivelyRunning = isActivelyRunning,
                    isBackgroundActive = isBackgroundActive,
                    openChatModelSelector = openChatModelSelector,
                    onOpenThinkingSelector = { showThinkingSelector = true },
                    onShowStopConfirmDialog = { showStopConfirmDialog = true },
                    onShowAttachmentSelector = { showAttachmentSelector = true },
                    onShowAgyContext = { showAgyContext = true },
                    onStartVoiceCall = onStartVoiceCall,
                    handleCodexCommand = handleCodexCommand,
                    handleClaudeCommand = handleClaudeCommand,
                    onUserSentMessage = { userSentMessageTrigger++ },
                    modifier = if (inputExpanded) Modifier.weight(1f) else Modifier
                )
            }
        }
    }

    // Teams overlays (New Chat Teams picker, New Group dialog, Member DM picker)
    if (!isInFloatingWindow) {
        ai.aishaai.ui.teams.TeamsMainOverlays(
            vm = viewModel,
            currentChatId = currentConv?.id
        )
    }

    // Antigravity cloud agents: projects and connections, preview, run a command
    if (showCloudProjects || showCloudCreate) {
        ai.aishaai.ui.cloud.CloudProjectsDialog(
            startWithCreate = showCloudCreate,
            onStartChatIn = { projectId ->
                showCloudProjects = false
                showCloudCreate = false
                ai.aishaai.data.agent.agy.AgyCloud.select(projectId)
                viewModel.startNewChat(ai.aishaai.domain.model.AgentKind.AGY, useSharedDraft = true)
                viewModel.agyBackend.setNewChatCloudProject(projectId)
            },
            onDismiss = { showCloudProjects = false; showCloudCreate = false }
        )
    }
    if (showCloudPreview && currentConv?.isCloud == true) {
        val previewConvId = currentConv!!.id
        val previewPorts = remember(messages) { ai.aishaai.ui.cloud.cloudPreviewPorts(messages) }
        // first: which port, and in the app or in the system browser
        ai.aishaai.ui.cloud.CloudPreviewChooser(
            suggestedPorts = previewPorts,
            onOpenInApp = { port -> showCloudPreview = false; cloudPreviewInApp = previewConvId to port },
            onOpenInBrowser = { port ->
                showCloudPreview = false
                runCatching {
                    // served on this phone through the hub, so the system browser can show the VM's page
                    val url = ai.aishaai.data.agent.agy.CloudPreviewServer.urlFor(previewConvId, port)
                    context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
                }.onFailure {
                    ai.aishaai.ui.components.AppToastHelper.showToast(L.chat.screen.couldntOpenTheBrowserMessage(it.message), ai.aishaai.ui.components.ChatToastType.ERROR)
                }
            },
            onDismiss = { showCloudPreview = false }
        )
    }
    cloudPreviewInApp?.let { (convId, port) ->
        val previewPorts = remember(messages) { ai.aishaai.ui.cloud.cloudPreviewPorts(messages) }
        ai.aishaai.ui.cloud.CloudPreviewDialog(
            conversationId = convId,
            suggestedPorts = previewPorts,
            initialPort = port,
            onDismiss = { cloudPreviewInApp = null }
        )
    }
    if (showCloudRunCommand) {
        ai.aishaai.ui.cloud.CloudRunCommandDialog(
            onRun = { cmd ->
                viewModel.sendMessage(ai.aishaai.ui.cloud.cloudRunCommandPrompt(cmd))
                userSentMessageTrigger++
            },
            onDismiss = { showCloudRunCommand = false }
        )
    }

    // the Antigravity voice call screen (Back minimizes it to the pill above the message box)
    ai.aishaai.ui.voice.AgyVoiceCallScreen(
        agentWorking = isActivelyRunning && currentConv?.id == voiceCall.conversationId,
        onOpenAgySettings = {
            requestedSettingsSection = ai.aishaai.ui.settings.SettingsSection.AGY_CLI
            showSettingsDialog = true
        }
    )

    // Model Selector & Thinking Selector Bottom Sheets
    ChatModelAndThinkingSheets(
        viewModel = viewModel,
        freeUi = freeUi,
        currentConv = currentConv,
        selectedModelId = selectedModelId,
        enabledModels = enabledModels,
        quotas = quotas,
        quotaSummary = quotaSummary,
        isRefreshingModels = isRefreshingModels,
        openCodeState = openCodeState,
        apiModelsOnly = apiModelsOnly,
        isActivelyRunning = isActivelyRunning,
        showModelSelector = showModelSelector,
        onDismissModelSelector = { showModelSelector = false },
        showThinkingSelector = showThinkingSelector,
        onDismissThinkingSelector = { showThinkingSelector = false },
        onOpenCodexSettings = { openCodexSettings = true; showSettingsDialog = true },
        onOpenOpenCodeProviders = {
            openCodeSettingsPage = ai.aishaai.ui.opencode.OpenCodeSettingsPage.PROVIDERS
            showSettingsDialog = true
        },
        onInstallOpenCode = {
            viewModel.openCodeBackend.startCliJob("install")
            openCodeSettingsPage = ai.aishaai.ui.opencode.OpenCodeSettingsPage.SERVER
            showSettingsDialog = true
        },
        onOpenSmartRoutingSettings = {
            requestedSettingsSection = ai.aishaai.ui.settings.SettingsSection.SMART_ROUTING
            showSettingsDialog = true
        },
        onRestartServer = { restartLocalServer() }
    )

    // Settings Full-Screen Animated Overlay
    ChatSettingsOverlay(
        viewModel = viewModel,
        scope = scope,
        visible = showSettingsDialog,
        availableModels = availableModels,
        enabledModelIds = enabledModelIds,
        quotas = quotas,
        agyEntry = agyEntry,
        agyAuthInfo = agyAuthInfo,
        enabledAgents = enabledAgents,
        isApplyingAgents = isApplyingAgents,
        claudeSettingsDeps = claudeSettingsDeps,
        claudeSettingsPage = claudeSettingsPage,
        openOpenCodeSettings = openOpenCodeSettings,
        openCodeSettingsPage = openCodeSettingsPage,
        openCodexSettings = openCodexSettings,
        codexSettingsPage = codexSettingsPage,
        requestedSettingsSection = requestedSettingsSection,
        onOpenLocalToolsInstall = { showLocalToolsInstallDialog = true },
        onNavigateToTerminal = onNavigateToTerminal,
        onOpenNetworkInspector = { showNetworkInspectorDialog = true },
        onDismiss = {
            showSettingsDialog = false
            claudeSettingsPage = null
            requestedSettingsSection = null
            openOpenCodeSettings = false
            openCodeSettingsPage = null
            openCodexSettings = false
            codexSettingsPage = null
            ai.aishaai.ui.dsh.DshScreen.settingsPage = null
        }
    )

    if (showClaudeLogin) {
        ai.aishaai.ui.claude.ClaudeLoginDialog(viewModel.claudeAccount) { showClaudeLogin = false }
    }

    // (the first-launch agent choice, Terminal icon and Gemmy questions are steps of the setup now, see OnboardingHost)
    if (isApplyingAgents) {
        ai.aishaai.ui.agents.AgentsApplyingDialog()
    }
    if (showClaudeUsage) {
        ai.aishaai.ui.claude.ClaudeUsageDialog(viewModel.claudeAccount, viewModel.claudeBackend) { showClaudeUsage = false }
    }
    if (showAgyContext) {
        AgyContextDialog(agyContextUsage?.usage, freeUi.currentModel.contextLimit, agyCompact) { showAgyContext = false }
    }
    if (showClaudeContext) {
        ai.aishaai.ui.claude.ClaudeContextDialog(viewModel.claudeBackend) { showClaudeContext = false }
    }

    if (showAccountsDialog) {
        ai.aishaai.ui.agents.AccountsDialog(
            agy = agyEntry,
            claude = claudeEntry,
            agyAuth = agyAuthInfo,
            claudeStatus = claudeStatus,
            onAgySignOut = { viewModel.logoutFromAgyHub() },
            onAgyCancelSignIn = { viewModel.cancelAgyLogin() },
            onAgySettings = {
                scope.launch { drawerState.close() }
                requestedSettingsSection = ai.aishaai.ui.settings.SettingsSection.ANTIGRAVITY
                showSettingsDialog = true
            },
            onClaudeSignOut = { viewModel.claudeAccount.logout() },
            onClaudeSettings = {
                scope.launch { drawerState.close() }
                requestedSettingsSection = ai.aishaai.ui.settings.SettingsSection.CLAUDE
                showSettingsDialog = true
            },
            onDismiss = { showAccountsDialog = false },
            openCode = openCodeEntry,
            openCodeFacts = listOfNotNull(
                openCodeStatus?.version?.let { "CLI $it" }
            ),
            onOpenCodeSettings = {
                scope.launch { drawerState.close() }
                openOpenCodeSettings = true
                showSettingsDialog = true
            },
            codex = codexEntry,
            codexAccount = codexAccount,
            codexFacts = listOfNotNull(
                codexAccount?.plan?.replaceFirstChar { it.uppercase() }?.let { "$it plan" },
                codexStatus?.version?.let { "CLI $it" }
            ),
            onCodexSignOut = { viewModel.codexBackend.logout() },
            onCodexSettings = {
                scope.launch { drawerState.close() }
                openCodexSettings = true
                showSettingsDialog = true
            },
            dsh = agentEntries.firstOrNull { it.agent == ai.aishaai.domain.model.AgentKind.DSH },
            dshFacts = listOfNotNull(
                viewModel.dshBackend.status.value?.version?.takeIf { it.isNotBlank() }?.let { "dsh $it" },
                viewModel.dshBackend.status.value?.route?.takeIf { it.isNotBlank() }
            ),
            onDshSettings = {
                scope.launch { drawerState.close() }
                ai.aishaai.ui.dsh.openDshSettings()
            }
        )
    }



    // Project checkpoints: go back to before a message (files, chat, or both), with a preview
    restoreSheetFor?.let { (msg, cp) ->
        val path = ai.aishaai.data.checkpoint.ProjectCheckpoints.pathOf(currentConv?.workspaceUri)
        if (path == null) {
            restoreSheetFor = null
        } else {
            ai.aishaai.ui.checkpoint.CheckpointRestoreSheet(
                projectPath = path,
                checkpoint = cp,
                onDismiss = { restoreSheetFor = null },
                onRestoreChat = if (isReadOnlyChat) null else {
                    {
                        viewModel.revertAndEditLastUserMessage(msg) { restoredText ->
                            inputState.setTextAndPlaceCursorAtEnd(restoredText)
                        }
                    }
                },
                agentBusy = isActivelyRunning,
                otherRunningChats = remember(path) { viewModel.runningChatsInProject(path) }
            )
        }
    }
    trackProjectAsk?.let { st ->
        ai.aishaai.ui.checkpoint.TrackProjectDialog(st) { answer ->
            trackProjectAsk = null
            if (answer != null) scope.launch { ai.aishaai.data.checkpoint.ProjectCheckpoints.setDecision(st.path, answer) }
        }
    }

    ChatMessageActionDialogs(
        viewModel = viewModel,
        freeUi = freeUi,
        currentConv = currentConv,
        pendingMessageAction = pendingMessageAction,
        onDismissPendingAction = { pendingMessageAction = null },
        messageCheckpoints = messageCheckpoints,
        onOpenRestoreSheet = { restoreSheetFor = it },
        inputState = inputState,
        onUserSentMessage = { userSentMessageTrigger++ },
        showStopConfirmDialog = showStopConfirmDialog,
        onDismissStopConfirm = { showStopConfirmDialog = false },
        terminatedToolDialogState = terminatedToolDialogState,
        showJarvisModeConfirmation = showJarvisModeConfirmation,
        onDismissJarvisModeConfirmation = { showJarvisModeConfirmation = false },
        onConfirmJarvisChat = { startJarvisChat(null) },
        pendingChatLinkUrl = pendingChatLinkUrl,
        onDismissChatLinkUrl = { pendingChatLinkUrl = null },
        scope = scope,
        onNavigateToBrowser = onNavigateToBrowser
    )

    ChatWorkspaceAndPreviewDialogs(
        viewModel = viewModel,
        scope = scope,
        currentConv = currentConv,
        conversations = conversations,
        messages = messages,
        usedProjects = usedProjects,
        cloudProjects = cloudProjects,
        cloudEnabled = cloudEnabled,
        isAgyChat = isAgyChat,
        isInFloatingWindow = isInFloatingWindow,
        showTerminalInspector = showTerminalInspector,
        onDismissTerminalInspector = { showTerminalInspector = false },
        showLocalTerminalDialog = showLocalTerminalDialog,
        onDismissLocalTerminal = { showLocalTerminalDialog = false },
        onOpenTerminalSettings = {
            showLocalTerminalDialog = false
            requestedSettingsSection = ai.aishaai.ui.settings.SettingsSection.TERMINAL
            showSettingsDialog = true
        },
        showLocalServerOutputDialog = showLocalServerOutputDialog,
        onDismissLocalServerOutput = { showLocalServerOutputDialog = false },
        showLocalToolsInstallDialog = showLocalToolsInstallDialog,
        onDismissLocalToolsInstall = { showLocalToolsInstallDialog = false },
        onNavigateToTerminal = onNavigateToTerminal,
        onNavigateToIde = onNavigateToIde,
        showRawPayloadDialog = showRawPayloadDialog,
        onDismissRawPayload = { showRawPayloadDialog = null },
        showAttachmentSelector = showAttachmentSelector,
        onDismissAttachmentSelector = { showAttachmentSelector = false },
        onPickImage = { photoPickerLauncher.launch("image/*") },
        onTakePhoto = onTakePhotoClick,
        onPickFile = { filePickerLauncher.launch("*/*") },
        showAttachFromFiles = showAttachFromFiles,
        onShowAttachFromFiles = { showAttachFromFiles = it },
        showChatTelemetryDialog = showChatTelemetryDialog,
        onDismissChatTelemetry = { showChatTelemetryDialog = false },
        activeMarkdownDoc = activeMarkdownDoc,
        onSetActiveMarkdownDoc = { activeMarkdownDoc = it },
        incomingMarkdownPreview = incomingMarkdownPreview,
        sharedConversationPreview = sharedConversationPreview,
        isSharedConversationLoading = isSharedConversationLoading,
        fileLinkOpener = fileLinkOpener,
        activeFileDetailsPath = activeFileDetailsPath,
        onSetActiveFileDetailsPath = { activeFileDetailsPath = it },
        showProjectPickerDialog = showProjectPickerDialog,
        onDismissProjectPicker = { showProjectPickerDialog = false },
        onShowCloudCreate = { showCloudCreate = true },
        onShowCloudProjects = { showCloudProjects = true },
        showGitCloneDialog = showGitCloneDialog,
        onShowGitClone = { showGitCloneDialog = it },
        showWorkspaceFolderBrowserDialog = showWorkspaceFolderBrowserDialog,
        onShowWorkspaceBrowser = { showWorkspaceFolderBrowserDialog = it }
    )

    ChatFloatingOverlays(
        showArtifactsDrawer = showArtifactsDrawer,
        onCloseArtifactsDrawer = { showArtifactsDrawer = false },
        artifacts = artifacts,
        currentToast = currentToast,
        onDismissToast = { currentToast = null },
        snackbarHostState = snackbarHostState,
        showNetworkInspectorDialog = showNetworkInspectorDialog,
        onDismissNetworkInspector = { showNetworkInspectorDialog = false },
        pcConnectEnabled = pcConnectEnabled,
        showPcSheet = showPcSheet,
        onDismissPcSheet = { showPcSheet = false },
        onManagePc = {
            showPcSheet = false
            requestedSettingsSection = ai.aishaai.ui.settings.SettingsSection.CONNECT_PC
            showSettingsDialog = true
            scope.launch { drawerState.close() }
        },
        showThemePanel = showThemePanel,
        themeMode = themeMode,
        onSetThemeMode = { viewModel.setThemeMode(it) },
        onCloseThemePanel = { showThemePanel = false }
    )
    } // End of Box
    } // End of CompositionLocalProvider
} // End of fun ChatScreen

@Composable
fun ChatToastBanner(
    toast: ChatToast,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = when (toast.type) {
        ChatToastType.SUCCESS -> ai.aishaai.theme.AppColors.successContainer
        ChatToastType.ERROR -> ai.aishaai.theme.AppColors.dangerContainer
        ChatToastType.INFO -> ai.aishaai.theme.AppColors.card
    }
    val borderColor = when (toast.type) {
        ChatToastType.SUCCESS -> ai.aishaai.theme.AppColors.success.copy(alpha = 0.7f)
        ChatToastType.ERROR -> ai.aishaai.theme.AppColors.danger.copy(alpha = 0.7f)
        ChatToastType.INFO -> ClaudeTerracotta.copy(alpha = 0.7f)
    }
    val iconColor = when (toast.type) {
        ChatToastType.SUCCESS -> ai.aishaai.theme.AppColors.success
        ChatToastType.ERROR -> ai.aishaai.theme.AppColors.danger
        ChatToastType.INFO -> ClaudeTerracotta
    }
    val icon = when (toast.type) {
        ChatToastType.SUCCESS -> Icons.Outlined.CheckCircle
        ChatToastType.ERROR -> Icons.Outlined.ErrorOutline
        ChatToastType.INFO -> Icons.Outlined.Info
    }
    val textColor = ai.aishaai.theme.AppColors.onBackground

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(elevation = 12.dp, shape = RoundedCornerShape(14.dp)),
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = toast.message,
                color = textColor,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 18.sp,
                modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.a11yMinTouchTarget(LocalTalkBackOn.current).size(24.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = L.common.dismiss,
                    tint = textColor.copy(alpha = 0.6f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

enum class MessageActionType { EDIT, RETRY }
data class PendingMessageAction(val type: MessageActionType, val message: ChatMessage)

/**
 * A file link from a chat as a full path: a relative one ([Foo.kt](src/Foo.kt), as VS Code chats write them) is a file
 * in the chat's project folder (on the phone, or on the PC / server the bridge runs on). A Windows one (`/c:/x` once
 * `file://` is cut off, or `c:\x`) becomes `c:/x`, which the bridge on Windows reads (`/c:/x` it takes as relative).
 */
internal fun resolveChatFileLink(path: String, workspaceUri: String?): String {
    if (ai.aishaai.data.remote.HostFileUri.isWindowsPath(path)) return ai.aishaai.data.remote.HostFileUri.toPath(path)
    if (path.startsWith("/") || path.isBlank()) return path
    val base = workspaceUri?.let { ai.aishaai.data.remote.HostFileUri.toPath(it) }?.trimEnd('/')?.takeIf { it.isNotBlank() } ?: return path
    // a Windows project: its drive (`c:`) stays in front, and a `\` in the link is a separator too
    val drive = base.takeIf { ai.aishaai.data.remote.HostFileUri.isWindowsPath(it) }?.substringBefore('/')
    val parts = ArrayDeque((if (drive != null) base.removePrefix(drive) else base).split('/').filter { it.isNotEmpty() })
    for (seg in if (drive != null) path.split('/', '\\') else path.split('/')) {
        when (seg) {
            "", "." -> {}
            ".." -> if (parts.isNotEmpty()) parts.removeLast()
            else -> parts.addLast(seg)
        }
    }
    return (drive ?: "") + "/" + parts.joinToString("/")
}


