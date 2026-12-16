package ai.aishaai.ui.chat

import ai.aishaai.data.agent.agy.AgyCloud
import ai.aishaai.data.agent.claude.ClaudeAppCommand
import ai.aishaai.data.agent.claude.ClaudeStatus
import ai.aishaai.data.agent.codex.CodexChatBackend
import ai.aishaai.data.agent.codex.CodexState
import ai.aishaai.data.agent.opencode.OpenCodeState
import ai.aishaai.data.checkpoint.CheckpointSummary
import ai.aishaai.data.daemon.IdeDaemonManager
import ai.aishaai.data.daemon.ProjectItem
import ai.aishaai.data.local.LocalEnvironmentManager
import ai.aishaai.data.preferences.AuthPreferences
import ai.aishaai.data.remote.AgyHubClient
import ai.aishaai.data.remote.SystemConnectionState
import ai.aishaai.data.remote.SystemStatus
import ai.aishaai.domain.model.AgentKind
import ai.aishaai.domain.model.AiModel
import ai.aishaai.domain.model.ChatMessage
import ai.aishaai.domain.model.Conversation
import ai.aishaai.domain.model.ModelQuota
import ai.aishaai.domain.model.ToolType
import ai.aishaai.i18n.L
import ai.aishaai.theme.ClaudeTerracotta
import ai.aishaai.ui.agents.AgentStatusEntry
import ai.aishaai.ui.claude.ClaudeSettingsDeps
import ai.aishaai.ui.claude.ClaudeSettingsPage
import ai.aishaai.ui.codex.CodexSettingsPage
import ai.aishaai.ui.components.ActiveContextSummaryCard
import ai.aishaai.ui.components.AssistantMessageFooter
import ai.aishaai.ui.components.LiveSummarizingCard
import ai.aishaai.ui.components.LocalTalkBackOn
import ai.aishaai.ui.components.MarkdownBlock
import ai.aishaai.ui.components.MarkdownBlockView
import ai.aishaai.ui.components.MessageBubble
import ai.aishaai.ui.components.ThinkingAccordion
import ai.aishaai.ui.components.UserMessageBubble
import ai.aishaai.ui.components.a11yMinTouchTarget
import ai.aishaai.ui.components.feedPlainText
import ai.aishaai.ui.components.feedselect.FeedSelectionLayer
import ai.aishaai.ui.components.feedselect.LocalFeedIsland
import ai.aishaai.ui.components.feedselect.LocalFeedItem
import ai.aishaai.ui.components.feedselect.rememberFeedSelectionState
import ai.aishaai.ui.components.isFeedText
import ai.aishaai.ui.components.label
import ai.aishaai.ui.drawer.ClaudeDrawerActions
import ai.aishaai.ui.opencode.OpenCodeSettingsPage
import ai.aishaai.ui.settings.SettingsDialog
import ai.aishaai.ui.settings.SettingsSection
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.AddComment
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.AppShortcut
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChatTopBarSection(
    viewModel: ChatViewModel,
    freeUi: ChatFreeEngineUi,
    currentConv: Conversation?,
    conversations: List<Conversation>,
    jarvisConversations: List<Conversation>,
    messages: List<ChatMessage>,
    listState: LazyListState,
    drawerState: DrawerState,
    scope: CoroutineScope,
    systemConnectionState: SystemConnectionState,
    agentEntries: List<AgentStatusEntry>,
    cloudProjects: List<AgyCloud.CloudProject>,
    isInFloatingWindow: Boolean,
    showSettingsDialog: Boolean,
    conversationBackStack: SnapshotStateList<String>,
    navigateBackConversation: () -> Unit,
    chatDrawerActions: ClaudeDrawerActions,
    onShowProjectPicker: () -> Unit,
    onShowLocalServerOutput: () -> Unit,
    onShowLocalToolsInstall: () -> Unit,
    onShowChatTelemetry: () -> Unit,
    onMinimizeWindow: () -> Unit,
    onOpenFullScreen: () -> Unit,
    onNavigateToIde: () -> Unit,
    onNavigateToTerminal: () -> Unit,
    onNavigateToBrowser: () -> Unit,
    onNavigateToNotes: (() -> Unit)?,
    onNavigateToFiles: (() -> Unit)?
) {
    val context = LocalContext.current
    val chatHeaderItems by viewModel.chatHeaderItems.collectAsState()
    val isAnyGenerationOrTaskActive by viewModel.isAnyGenerationOrTaskActive.collectAsState()
    val screenAwakeReasons by viewModel.screenAwakeReasons.collectAsState()
    val isLocalToolsInstalled by viewModel.isLocalToolsInstalled.collectAsState(initial = false)
    val isLocalToolsEnabled by viewModel.isLocalToolsEnabled.collectAsState(initial = false)
    val useSshTerminal by viewModel.useSshTerminal.collectAsState(initial = false)
    val isDevModeEnabled by viewModel.isDevModeEnabled.collectAsState()
    var screenAwakeInfoOpen by remember { mutableStateOf(false) }

    val scrolledUnder by remember(listState) { derivedStateOf { listState.canScrollBackward } }
    val topBarLineAlpha by animateFloatAsState(
        targetValue = if (scrolledUnder && messages.isNotEmpty()) 1f else 0f,
        animationSpec = tween(180),
        label = "top_bar_line"
    )
    val topBarLineColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    TopAppBar(
        expandedHeight = 52.dp,
        modifier = Modifier.drawWithContent {
            drawContent()
            if (topBarLineAlpha > 0f) {
                drawLine(
                    color = topBarLineColor.copy(alpha = topBarLineColor.alpha * topBarLineAlpha),
                    start = Offset(0f, size.height - 0.5f),
                    end = Offset(size.width, size.height - 0.5f),
                    strokeWidth = 1f
                )
            }
        },
        title = {
            val displayedChatTitle = remember(currentConv?.title, conversations, currentConv?.id, freeUi.activeDisplayAgent) {
                val fromList = conversations.firstOrNull { it.id == currentConv?.id }
                val listTitle = fromList?.title?.takeIf { it.isNotBlank() && it != "New Chat" && it != "Conversation" }
                val activeTitle = currentConv?.title?.takeIf { it.isNotBlank() && it != "New Chat" && it != "Conversation" }
                val baseTitle = listTitle ?: activeTitle ?: currentConv?.title?.takeIf { it.isNotBlank() } ?: L.chat.screen.antigravityChat
                val agentName = freeUi.activeDisplayAgent.label()
                if (baseTitle.endsWith("· $agentName")) baseTitle else "$baseTitle · $agentName"
            }

            val isChatStarted = messages.isNotEmpty()
            val displayedProjectName = remember(currentConv?.workspaceUri, isChatStarted, currentConv?.cloudProjectId, cloudProjects) {
                val convUri = currentConv?.workspaceUri
                if (currentConv?.isCloud == true) {
                    "☁ " + (AgyCloud.projectName(currentConv.cloudProjectId) ?: L.chat.screen.cloud)
                } else if (!convUri.isNullOrBlank()) {
                    ai.aishaai.data.remote.HostFileUri.name(convUri).ifBlank { L.common.workspace }
                } else {
                    if (isChatStarted) L.chat.screen.outside else L.chat.screen.selectProject
                }
            }
            val showStatusDot = isLocalToolsInstalled || AuthPreferences.currentRemoteMode ||
                LocalEnvironmentManager.isInstalled(context) ||
                systemConnectionState.status != SystemStatus.OFFLINE
            var statusMenuOpen by remember { mutableStateOf(false) }

            Row(
                modifier = Modifier.fillMaxWidth().padding(end = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                var titleMenuOpen by remember { mutableStateOf(false) }
                val titleConv = currentConv
                val canPinTitle = titleConv != null && isChatStarted && !titleConv.readOnly && !isInFloatingWindow
                Box(Modifier.weight(1f)) {
                    Crossfade(
                        targetState = displayedChatTitle,
                        animationSpec = tween(250),
                        label = "chat_title",
                        modifier = Modifier.pointerInput(currentConv?.id, isChatStarted) {
                            detectTapGestures(onLongPress = {
                                val conv = currentConv
                                if (conv != null && isChatStarted && !conv.readOnly && !isInFloatingWindow) titleMenuOpen = true
                            })
                        }.semantics(mergeDescendants = true) {
                            heading()
                            if (canPinTitle) onLongClick(label = L.common.addToHomeScreen) { titleMenuOpen = true; true }
                        }
                    ) { chatTitle ->
                        Text(
                            text = chatTitle,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    DropdownMenu(expanded = titleMenuOpen, onDismissRequest = { titleMenuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text(L.common.addToHomeScreen) },
                            leadingIcon = { Icon(Icons.Outlined.AppShortcut, null, modifier = Modifier.size(18.dp)) },
                            onClick = {
                                titleMenuOpen = false
                                currentConv?.let { ai.aishaai.data.homescreen.HomeShortcuts.pinChat(context, it.id, it.agent, displayedChatTitle) }
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Box {
                    Row(
                        modifier = Modifier
                            .a11yMinTouchTarget(LocalTalkBackOn.current && (!isChatStarted || showStatusDot))
                            .widthIn(max = 150.dp)
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                            .then(
                                if (!isChatStarted || showStatusDot) Modifier.clickable(
                                    role = Role.Button,
                                    onClickLabel = if (!isChatStarted) L.chat.screen.chooseProject else L.components.a11y.agentsStatus
                                ) {
                                    if (!isChatStarted) onShowProjectPicker()
                                    else statusMenuOpen = true
                                } else Modifier
                            )
                            .padding(start = if (showStatusDot) 4.dp else 10.dp, end = if (isChatStarted) 10.dp else 4.dp, top = 3.dp, bottom = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (showStatusDot) {
                            Box(
                                modifier = Modifier
                                    .a11yMinTouchTarget(LocalTalkBackOn.current)
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .clickable(role = Role.Button) { statusMenuOpen = true }
                                    .semantics {
                                        contentDescription = L.components.a11y.agentStatusValue(
                                            agentEntries.joinToString { "${it.agent.label()}: ${it.label}" }
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                ai.aishaai.ui.agents.AgentStatusDot(
                                    colors = agentEntries.map { it.color },
                                    size = if (agentEntries.size > 2) 10.dp else 8.dp,
                                    pulsing = agentEntries.any { it.pending }
                                )
                            }
                            Spacer(modifier = Modifier.width(2.dp))
                        }
                        if (isAnyGenerationOrTaskActive) {
                            Box(
                                modifier = Modifier
                                    .a11yMinTouchTarget(LocalTalkBackOn.current)
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .clickable(role = Role.Button) { screenAwakeInfoOpen = true },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LightMode,
                                    contentDescription = L.chat.screen.screenStaysOn,
                                    tint = ai.aishaai.theme.AppColors.warning,
                                    modifier = Modifier.size(13.dp)
                                )
                                DropdownMenu(expanded = screenAwakeInfoOpen, onDismissRequest = { screenAwakeInfoOpen = false }) {
                                    Column(modifier = Modifier.widthIn(min = 220.dp, max = 300.dp).padding(horizontal = 14.dp, vertical = 8.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.LightMode, contentDescription = null, tint = ai.aishaai.theme.AppColors.warning, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(text = L.chat.screen.screenStaysOn, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(text = L.chat.screen.theScreenWontTurnOffBy, fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                                        screenAwakeReasons.forEach { reason ->
                                            Text(text = "• $reason", fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(top = 4.dp))
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(text = L.chat.screen.itTurnsOffNormallyAgainOnce, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f))
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(2.dp))
                        }
                        Text(
                            text = displayedProjectName,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (isChatStarted) 0.65f else 0.8f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (!isChatStarted) {
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }
                    }
                    ai.aishaai.ui.agents.AgentStatusMenu(
                        entries = agentEntries,
                        expanded = statusMenuOpen,
                        onDismiss = { statusMenuOpen = false },
                        onOpenServerLogs = onShowLocalServerOutput,
                        onRestartServer = { ai.aishaai.data.local.LocalServerManager.restartServer(context) }
                    )
                }
                val headerShortcuts = chatHeaderItems.filter { id ->
                    when (id) {
                        "newchat", "ide", "terminal", "browser", "more" -> true
                        "notes" -> onNavigateToNotes != null
                        "files" -> onNavigateToFiles != null
                        "run" -> !isInFloatingWindow
                        else -> false
                    }
                }
                val runsGoing by ai.aishaai.data.run.RunManager.runs.collectAsState()
                val anyRunGoing = runsGoing.any { it.status == ai.aishaai.data.run.RunStatus.RUNNING }
                val headerMenuConv = currentConv
                    ?.takeIf { "more" in headerShortcuts && messages.isNotEmpty() && it.id.isNotBlank() }
                    ?.let { c -> conversations.firstOrNull { it.id == c.id } ?: jarvisConversations.firstOrNull { it.id == c.id } ?: c }
                    ?.takeIf { ai.aishaai.ui.drawer.conversationHasActions(it) }
                var chatMenuOpen by remember(headerMenuConv?.id) { mutableStateOf(false) }
                if (headerShortcuts.isNotEmpty()) Spacer(modifier = Modifier.width(4.dp))
                headerShortcuts.forEach { id ->
                    Box(
                        modifier = Modifier
                            .a11yMinTouchTarget(LocalTalkBackOn.current)
                            .size(34.dp)
                            .clip(CircleShape)
                            .clickable(enabled = id != "more" || headerMenuConv != null, role = Role.Button) {
                                when (id) {
                                    "more" -> chatMenuOpen = true
                                    "newchat" -> {
                                        conversationBackStack.clear()
                                        viewModel.startNewChat()
                                    }
                                    "ide" -> onNavigateToIde()
                                    "browser" -> onNavigateToBrowser()
                                    "notes" -> onNavigateToNotes?.invoke()
                                    "files" -> onNavigateToFiles?.invoke()
                                    "run" -> ai.aishaai.data.run.RunPanel.show()
                                    "terminal" -> {
                                        val ready = useSshTerminal || AuthPreferences.currentRemoteMode ||
                                            (isLocalToolsInstalled && isLocalToolsEnabled)
                                        when {
                                            ready -> onNavigateToTerminal()
                                            isLocalToolsInstalled -> {
                                                viewModel.setLocalToolsEnabled(true)
                                                onNavigateToTerminal()
                                            }
                                            else -> onShowLocalToolsInstall()
                                        }
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (id == "run" && anyRunGoing) {
                            CircularProgressIndicator(modifier = Modifier.size(30.dp).clearAndSetSemantics { }, strokeWidth = 2.dp, color = ClaudeTerracotta)
                        }
                        Icon(
                            imageVector = when (id) {
                                "more" -> Icons.Default.MoreVert
                                "run" -> Icons.Outlined.PlayCircle
                                "ide" -> Icons.Outlined.Code
                                "terminal" -> Icons.Outlined.Terminal
                                "browser" -> Icons.Outlined.Language
                                "notes" -> Icons.Outlined.EditNote
                                "files" -> Icons.Outlined.FolderOpen
                                else -> Icons.Outlined.AddComment
                            },
                            contentDescription = when (id) {
                                "ide" -> L.chat.screen.openIde
                                "terminal" -> L.chat.screen.openTerminal
                                "browser" -> L.chat.screen.openBrowser
                                "notes" -> L.chat.screen.openNotes
                                "files" -> L.chat.screen.openFiles
                                "run" -> if (anyRunGoing) L.chat.screen.runACommandIsRunning else L.chat.screen.openRunPanel
                                "more" -> L.chat.screen.chatMenu
                                else -> L.chat.screen.newChat
                            },
                            tint = if (id == "run" && anyRunGoing) ClaudeTerracotta else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                            modifier = Modifier.size(19.dp)
                        )
                        if (id == "more") ai.aishaai.ui.drawer.ChatHeaderActionsMenu(
                            conv = headerMenuConv,
                            expanded = chatMenuOpen,
                            onDismiss = { chatMenuOpen = false },
                            claudeActions = chatDrawerActions,
                            onForkConversation = { forkId ->
                                conversationBackStack.clear()
                                viewModel.forkConversation(forkId)
                            },
                            onDeleteConversation = { deleteId ->
                                FeedWindow.forget(deleteId)
                                conversationBackStack.removeAll { it.equals(deleteId, ignoreCase = true) }
                                viewModel.deleteConversation(deleteId)
                            }
                        )
                    }
                }
            }
        },
        navigationIcon = {
            if (conversationBackStack.isNotEmpty()) {
                IconButton(onClick = navigateBackConversation) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = L.common.back, tint = MaterialTheme.colorScheme.onSurface)
                }
            } else {
                ai.aishaai.ui.onboarding.MenuTipAnchor(enabled = !isInFloatingWindow && !showSettingsDialog, menuOpen = drawerState.isOpen) {
                    IconButton(onClick = {
                        ai.aishaai.ui.onboarding.FirstSetup.dismissMenuTip()
                        scope.launch { drawerState.open() }
                    }) {
                        Icon(Icons.Default.Menu, contentDescription = L.chat.screen.openDrawer, tint = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        },
        actions = {
            if (isInFloatingWindow) {
                IconButton(onClick = onMinimizeWindow) {
                    Icon(Icons.Default.Remove, contentDescription = L.chat.screen.minimizeToBubble, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f))
                }
                IconButton(onClick = onOpenFullScreen) {
                    Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = L.chat.screen.openFullScreen, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f))
                }
            }
            if (isDevModeEnabled) {
                IconButton(onClick = onShowChatTelemetry) {
                    Icon(Icons.Outlined.Analytics, contentDescription = L.chat.screen.chatTelemetryTokens, tint = ClaudeTerracotta)
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = ai.aishaai.theme.chatPartBackground())
    )
}

@Composable
internal fun ChatEmptyServerStateSection(
    viewModel: ChatViewModel,
    currentConv: Conversation?,
    isAgyChat: Boolean,
    isFreshNewChat: Boolean,
    isServerStopped: Boolean,
    isServerInitializing: Boolean,
    isExistingConversation: Boolean,
    agyMissingHere: Boolean,
    conversationError: String?,
    enabledAgents: Set<AgentKind>,
    showJarvisShortcut: Boolean,
    newChatAgentPicker: @Composable () -> Unit,
    emptyScrollState: ScrollState,
    isInFloatingWindow: Boolean,
    showLocalToolsInstallDialog: Boolean,
    onShowLocalToolsInstall: () -> Unit,
    onOpenConnectPcSettings: () -> Unit
) {
    val context = LocalContext.current
    val isLocalToolsInstalled by viewModel.isLocalToolsInstalled.collectAsState(initial = false)
    val needsSkippedBootstrap = isAgyChat && isServerStopped &&
        ai.aishaai.ui.onboarding.FirstSetup.linux == ai.aishaai.ui.onboarding.FirstSetup.Linux.SKIPPED &&
        !AuthPreferences.isRemoteEndpoint() &&
        remember(context, isLocalToolsInstalled, showLocalToolsInstallDialog) {
            !LocalEnvironmentManager.isInstalled(context)
        }
    if (isAgyChat && (needsSkippedBootstrap || isServerStopped)) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val minHeight = maxHeight
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(emptyScrollState)
                    .heightIn(min = minHeight)
                    .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = ai.aishaai.ui.components.CenteredAbovePinnedLast
            ) {
                if (needsSkippedBootstrap) {
                    val supportsBootstrap = !LocalEnvironmentManager.isUnsupported32BitDevice()
                    ai.aishaai.ui.agents.AgentSetupPrompt(
                        agent = AgentKind.AGY,
                        title = L.chat.screen.linuxSetupWasSkipped,
                        message = if (supportsBootstrap) L.chat.screen.antigravityNeedsBootstrap else L.onboarding.linuxSetup.unsupportedText,
                        actionLabel = if (supportsBootstrap) L.chat.screen.installBootstrap else L.settings.dialog.connectToPc,
                        onAction = {
                            if (supportsBootstrap) onShowLocalToolsInstall() else onOpenConnectPcSettings()
                        }
                    )
                } else {
                    ai.aishaai.ui.components.ServerStoppedPromptCard()
                }
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    if (isFreshNewChat) {
                        newChatAgentPicker()
                    }
                }
            }
        }
    } else if (isAgyChat && isServerInitializing) {
        if (isFreshNewChat && (enabledAgents.size > 1 || showJarvisShortcut || !isInFloatingWindow)) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val minHeight = maxHeight
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(emptyScrollState)
                        .heightIn(min = minHeight)
                        .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = ai.aishaai.ui.components.CenteredAbovePinnedLast
                ) {
                    ai.aishaai.ui.components.EngineWarmingUpView()
                    newChatAgentPicker()
                }
            }
        } else {
            ai.aishaai.ui.components.EngineWarmingUpView()
        }
    } else if (!conversationError.isNullOrBlank() && (isExistingConversation || currentConv != null) && !agyMissingHere) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Default.CloudOff, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(48.dp))
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = L.chat.screen.unableToLoadChat,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() }
            )
            Spacer(modifier = Modifier.height(8.dp))
            SelectionContainer {
                Text(
                    text = conversationError,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.9f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = {
                    val convId = currentConv?.id
                    if (!convId.isNullOrBlank()) viewModel.selectConversation(convId)
                    else viewModel.retryConnections()
                },
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(L.common.retry, fontSize = 13.5.sp)
            }
        }
    }
}

@Composable
internal fun ChatFeedListSection(
    viewModel: ChatViewModel,
    freeUi: ChatFreeEngineUi,
    currentConv: Conversation?,
    feedItems: List<ChatFeedItem>,
    listState: LazyListState,
    feedWindow: FeedWindowState,
    latestRowMessages: List<ChatMessage>,
    openStepGroups: SnapshotStateMap<String, Boolean>,
    messageCheckpoints: Map<String, CheckpointSummary>,
    selectedModelId: String,
    isAgyChat: Boolean,
    isClaudeChat: Boolean,
    isCodexChat: Boolean,
    isReadOnlyChat: Boolean,
    showWorkingRow: Boolean,
    claudeCompacting: Boolean,
    agyCompacting: Boolean,
    artifactsCount: Int,
    inputState: TextFieldState,
    openJarvisLinkedChat: (String) -> Unit,
    onOpenVoiceTranscript: (ai.aishaai.data.voice.VoiceChatRecord?) -> Unit,
    onPendingMessageAction: (PendingMessageAction) -> Unit,
    onOpenRestoreSheet: (Pair<ChatMessage, CheckpointSummary>) -> Unit,
    onShowRawPayload: (String) -> Unit,
    onShowArtifactsDrawer: () -> Unit,
    onUserSentMessage: () -> Unit
) {
    val context = LocalContext.current
    val chatFontScale by viewModel.chatFontScale.collectAsState(initial = 1.0f)
    val isDevModeEnabled by viewModel.isDevModeEnabled.collectAsState()
    val showMessageStats by viewModel.showMessageStats.collectAsState()
    val summarizingModelName by viewModel.summarizingModelName.collectAsState()
    val pendingQueuedUserMessage by viewModel.pendingQueuedUserMessage.collectAsState()

    val currentDensity = LocalDensity.current
    val appFontScale = ai.aishaai.theme.LocalAppFontScale.current
    val customDensity = remember(currentDensity, chatFontScale, appFontScale) {
        Density(
            density = currentDensity.density,
            fontScale = currentDensity.fontScale / appFontScale * chatFontScale
        )
    }

    val chatWebViewCache = remember(currentConv?.id) { ai.aishaai.ui.components.ChatWebViewCache(context) }
    DisposableEffect(chatWebViewCache) { onDispose { chatWebViewCache.close() } }

    val feedIndex = remember { SectionFeedIndex() }
    val feedIsDark = ai.aishaai.theme.isAppInDarkTheme()
    val feedLinkHandler = ai.aishaai.ui.components.LocalFileLinkHandler.current
    val feedSelection = rememberFeedSelectionState(
        indexOf = { key -> feedIndex.indexOf(feedItems, key) },
        keyAt = { i -> feedItems.getOrNull(i)?.key },
        itemText = { key ->
            feedItems.getOrNull(feedIndex.indexOf(feedItems, key))?.let { item ->
                sectionFeedItemPlainText(item) { md ->
                    ai.aishaai.ui.components.MarkdownTextCache
                        .getOrCompute(md, false, feedIsDark, customDensity, feedLinkHandler).annotatedString.text
                }
            }
        },
        replyOf = { key -> sectionFeedReplyBounds(feedItems, feedIndex.indexOf(feedItems, key), key) }
    )
    SideEffect { feedSelection.validate() }
    LaunchedEffect(currentConv?.id) { feedSelection.clear() }

    CompositionLocalProvider(
        LocalDensity provides customDensity,
        ai.aishaai.ui.components.LocalQuestionPanelActive provides true,
        ai.aishaai.ui.components.LocalChatWebViewCache provides chatWebViewCache
    ) {
        val chatBounce = ai.aishaai.ui.components.rememberBouncyLazyScroll(listState)
        FeedSelectionLayer(state = feedSelection, listState = listState, modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().then(chatBounce.modifier),
                contentPadding = PaddingValues(top = 8.dp, bottom = 12.dp),
                userScrollEnabled = chatBounce.userScrollEnabled,
                overscrollEffect = chatBounce.overscrollEffect
            ) {
                items(items = feedItems, key = { it.key }, contentType = { it.contentType }) { feedItem ->
                    when (feedItem) {
                        is ChatFeedItem.Summary -> {
                            Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
                                if (feedItem.message.isStreaming) {
                                    LiveSummarizingCard(
                                        modelName = summarizingModelName.ifBlank { if (ai.aishaai.ui.dsh.isDshChatOnScreen()) L.common.deepseekHarness else "AI" },
                                        pendingQueuedMessage = pendingQueuedUserMessage
                                    )
                                } else {
                                    val agyCheckpoint = isAgyChat && feedItem.message.id.startsWith("checkpoint_")
                                    val appOwned = isAgyChat && !agyCheckpoint
                                    ActiveContextSummaryCard(
                                        summaryText = feedItem.message.content,
                                        onEditSummary = if (!appOwned) null else ({ viewModel.updateSummaryMessage(feedItem.message.id, it) }),
                                        onDeleteSummary = if (!appOwned) null else ({ viewModel.deleteSummaryMessage(feedItem.message.id) }),
                                        caption = if (agyCheckpoint) feedItem.message.rawContent else null,
                                        markdown = !appOwned
                                    )
                                }
                            }
                        }
                        is ChatFeedItem.Divider -> ai.aishaai.ui.components.WaveDivider(label = feedItem.label)
                        is ChatFeedItem.OlderLoader -> FeedOlderLoaderRow(stopped = feedWindow.olderStopped)
                        is ChatFeedItem.VoiceCall -> ai.aishaai.ui.voice.VoiceCallMarker(feedItem) {
                            if (feedItem.live) ai.aishaai.data.voice.AgyVoiceCall.setMinimized(false)
                            else onOpenVoiceTranscript(feedItem.record)
                        }
                        is ChatFeedItem.JarvisEvent -> ai.aishaai.ui.jarvis.JarvisEventCard(
                            raw = feedItem.message.content,
                            onOpenChat = openJarvisLinkedChat
                        )
                        is ChatFeedItem.User -> {
                            CompositionLocalProvider(LocalFeedItem provides feedItem.key) {
                                UserMessageBubble(
                                    message = feedItem.message,
                                    isLastUserMessage = true,
                                    isDevModeEnabled = isDevModeEnabled,
                                    canEdit = !isReadOnlyChat && !ai.aishaai.ui.dsh.dshChatOnScreenNow(),
                                    onEdit = { targetMsg ->
                                        val rows = latestRowMessages
                                        val willDeleteOutput = rows.indexOfFirst { it.id == feedItem.message.id } < rows.lastIndex
                                        if (willDeleteOutput) {
                                            onPendingMessageAction(PendingMessageAction(MessageActionType.EDIT, targetMsg))
                                        } else {
                                            viewModel.revertAndEditLastUserMessage(targetMsg) { restoredText ->
                                                inputState.setTextAndPlaceCursorAtEnd(restoredText)
                                            }
                                        }
                                    },
                                    onViewRawPayload = onShowRawPayload,
                                    checkpoint = messageCheckpoints[feedItem.message.id],
                                    onRestoreCheckpoint = { msg -> messageCheckpoints[msg.id]?.let { onOpenRestoreSheet(msg to it) } }
                                )
                            }
                        }
                        is ChatFeedItem.AssistantThinking -> {
                            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp)) {
                                ThinkingAccordion(
                                    thoughtText = feedItem.thoughtText,
                                    durationMs = feedItem.durationMs,
                                    isStreaming = feedItem.isStreaming
                                )
                            }
                        }
                        is ChatFeedItem.AssistantBlock -> {
                            Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp)) {
                                val isTool = feedItem.block is MarkdownBlock.AgentTool
                                val island = feedItem.block is MarkdownBlock.AgentTool
                                CompositionLocalProvider(
                                    ai.aishaai.ui.components.LocalWebViewSlot provides feedItem.key,
                                    LocalFeedItem provides if (island || feedItem.block.isFeedText) feedItem.key else null,
                                    LocalFeedIsland provides if (island) feedItem.key else null
                                ) {
                                    MarkdownBlockView(
                                        block = feedItem.block,
                                        onApproveTool = if (isTool) { { toolCall -> viewModel.approveAndExecuteTerminalTool(toolCall, feedItem.messageId) } } else null,
                                        onRejectTool = if (isTool) { { toolCall -> if (toolCall.toolType == ToolType.ASK_CHOICE) viewModel.cancelUserChoices(toolCall, feedItem.messageId) else viewModel.rejectTerminalTool(toolCall, feedItem.messageId) } } else null,
                                        onTerminateTool = if (isTool) { { toolCall -> viewModel.terminateRunningTerminalTool(toolCall, feedItem.messageId) } } else null,
                                        onSubmitChoices = if (isTool) { { toolCall, responses, summaryPayload -> viewModel.submitUserChoices(toolCall, feedItem.messageId, responses, summaryPayload) } } else null,
                                        onSkipChoices = if (isTool) { { toolCall, responses -> viewModel.skipUserChoices(toolCall, feedItem.messageId, responses) } } else null
                                    )
                                }
                            }
                        }
                        is ChatFeedItem.AssistantTyping -> Unit
                        is ChatFeedItem.StepGroup -> StepGroupPill(
                            group = feedItem,
                            onToggle = { if (openStepGroups.remove(feedItem.key) == null) openStepGroups[feedItem.key] = true },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        is ChatFeedItem.AssistantFooter -> {
                            AssistantMessageFooter(
                                message = feedItem.message,
                                showStats = showMessageStats,
                                modifier = Modifier.animateItem(fadeInSpec = tween(440, easing = FastOutSlowInEasing), placementSpec = null, fadeOutSpec = null),
                                isDevModeEnabled = isDevModeEnabled,
                                canRetry = !isReadOnlyChat,
                                onRetry = { targetMsg ->
                                    viewModel.retryMessage(targetMsg.id)
                                    onUserSentMessage()
                                },
                                onViewRawPayload = onShowRawPayload,
                                onShowArtifacts = onShowArtifactsDrawer,
                                artifactsCount = artifactsCount
                            )
                        }
                        is ChatFeedItem.StreamingMessage -> {
                            CompositionLocalProvider(LocalFeedItem provides feedItem.key) {
                                MessageBubble(
                                    message = feedItem.message,
                                    modelId = selectedModelId,
                                    showStats = showMessageStats,
                                    isDevModeEnabled = isDevModeEnabled,
                                    onApproveTool = { toolCall, msgId -> viewModel.approveAndExecuteTerminalTool(toolCall, msgId) },
                                    onRejectTool = { toolCall, msgId ->
                                        if (toolCall.toolType == ToolType.ASK_CHOICE) viewModel.cancelUserChoices(toolCall, msgId)
                                        else viewModel.rejectTerminalTool(toolCall, msgId)
                                    },
                                    onTerminateTool = { toolCall, msgId -> viewModel.terminateRunningTerminalTool(toolCall, msgId) },
                                    onSubmitChoices = { toolCall, msgId, responses, summaryPayload -> viewModel.submitUserChoices(toolCall, msgId, responses, summaryPayload) },
                                    onSkipChoices = { toolCall, msgId, responses -> viewModel.skipUserChoices(toolCall, msgId, responses) },
                                    summarizingModelName = summarizingModelName,
                                    pendingQueuedUserMessage = pendingQueuedUserMessage,
                                    onShowArtifacts = onShowArtifactsDrawer,
                                    artifactsCount = artifactsCount
                                )
                            }
                        }
                    }
                }

                if (showWorkingRow) {
                    item(key = "working_spinner", contentType = "working_spinner") {
                        ai.aishaai.ui.components.AgentWorkingSpinner(
                            color = if (isClaudeChat) ai.aishaai.ui.components.ClaudeAccent
                            else if (freeUi.isNativeOpenCodeChat) ai.aishaai.ui.components.OpenCodeAccent
                            else if (isCodexChat) ai.aishaai.ui.components.CodexAccent
                            else if (ai.aishaai.ui.local.isLocalChatOnScreen()) ai.aishaai.ui.components.LocalAccent
                            else if (ai.aishaai.ui.dsh.isDshChatOnScreen()) ai.aishaai.ui.components.DshAccent
                            else ai.aishaai.ui.components.AgyAccent,
                            compacting = (isClaudeChat && claudeCompacting) || (isAgyChat && agyCompacting),
                            claude = isClaudeChat,
                            modifier = Modifier.animateItem(fadeInSpec = tween(380, easing = FastOutSlowInEasing), placementSpec = null, fadeOutSpec = null)
                        )
                    }
                }

                item(key = "bottom_anchor") {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
internal fun BoxScope.ChatSlashAndMentionOverlays(
    viewModel: ChatViewModel,
    currentConv: Conversation?,
    inputState: TextFieldState,
    activeConversationKey: String,
    activeDraftKey: String,
    needsApiModel: Boolean,
    activeChatProject: ProjectItem?,
    effectiveSlashCommands: List<ai.aishaai.data.remote.SlashCommandItem>,
    agyHubUrl: String,
    isActivelyRunning: Boolean,
    systemConnectionState: SystemConnectionState,
    focusManager: FocusManager,
    keyboardController: SoftwareKeyboardController?,
    handleCodexCommand: (CodexChatBackend.AppCommand) -> Unit,
    handleClaudeCommand: (ClaudeAppCommand) -> Unit,
    onShowModelSelector: () -> Unit,
    onShowAgyContext: () -> Unit,
    onUserSentMessage: () -> Unit
) {
    val agent = currentConv?.agent
    val isClaudeChat = agent == AgentKind.CLAUDE
    val isOpenCodeChat = agent == AgentKind.OPENCODE
    val isCodexChat = agent == AgentKind.CODEX
    val isAgyChat = !isClaudeChat && !isOpenCodeChat && !isCodexChat && agent != AgentKind.LOCAL && agent != AgentKind.DSH
    val attachments by viewModel.attachments.collectAsState()

    val slashTrigger by remember {
        derivedStateOf {
            val text = inputState.text
            val index = text.lastIndexOf('/')
            val isCommand = index == 0 || (index > 0 && text[index - 1].isWhitespace())
            if (isCommand && !text.subSequence(index, text.length).contains(' ')) {
                SectionSlashTrigger(index, text.subSequence(index + 1, text.length).toString(), text.subSequence(0, index).isBlank())
            } else null
        }
    }
    val mentionTrigger by remember {
        derivedStateOf {
            val text = inputState.text
            val selection = inputState.selection
            val cursor = selection.end
            val index = if (selection.collapsed) text.subSequence(0, cursor).lastIndexOf('@') else -1
            if (index >= 0 && (index == 0 || text[index - 1].isWhitespace()) &&
                text.subSequence(index + 1, cursor).none { it.isWhitespace() }
            ) {
                SectionMentionTrigger(index, cursor, text.subSequence(index + 1, cursor).toString())
            } else null
        }
    }

    val slash = slashTrigger
    val slashIndex = slash?.index ?: -1
    val isSlashActive = slash != null
    val slashQuery = slash?.query ?: ""

    var lastSlashRefresh by remember { mutableStateOf(0L) }
    LaunchedEffect(isSlashActive) {
        if (!isSlashActive) return@LaunchedEffect
        val now = System.currentTimeMillis()
        if (now - lastSlashRefresh < 10_000) return@LaunchedEffect
        lastSlashRefresh = now
        when {
            isClaudeChat -> viewModel.claudeBackend.refreshInfoForChat()
            isCodexChat -> viewModel.codexBackend.refreshSkills()
            isOpenCodeChat -> viewModel.openCodeBackend.refreshSlashCommands()
            ai.aishaai.ui.dsh.dshChatOnScreenNow() -> viewModel.dshBackend.refreshSkills()
            systemConnectionState.isHubOnline -> ai.aishaai.data.remote.SlashCommandsCache.refresh(agyHubUrl)
        }
    }

    val customCommands = ai.aishaai.data.remote.CustomSlashCommands.commands.toList()
    val installedPlugins = ai.aishaai.ui.browser.BrowserExtensionManager.instance.extensions.toList()
    val slashSuggestions = remember(slashQuery, effectiveSlashCommands, isSlashActive, customCommands, installedPlugins) {
        if (!isSlashActive) emptyList()
        else if (slashQuery.startsWith("plu:", ignoreCase = true)) ai.aishaai.data.remote.PromptExpansion.pluginSuggestions(slashQuery.substring(4))
        else {
            (ai.aishaai.data.remote.PromptExpansion.baseSlashItems() + effectiveSlashCommands).filter { item ->
                slashQuery.isBlank() ||
                    item.name.contains(slashQuery, ignoreCase = true) ||
                    item.command.removePrefix("/").contains(slashQuery, ignoreCase = true) ||
                    item.description.contains(slashQuery, ignoreCase = true)
            }
        }
    }

    val slashRunsOnTap: (ai.aishaai.data.remote.SlashCommandItem) -> Boolean = { item ->
        (isClaudeChat || ((isCodexChat || ai.aishaai.ui.dsh.dshChatOnScreenNow()) && item.type == "command") ||
            (isAgyChat && item.type == "command" && item.name.equals(ai.aishaai.data.remote.SlashCommandsCache.COMPACT, ignoreCase = true))) &&
            item.type != "app" && item.type != "plugin" && item.type != "custom" && item.argumentHint.isBlank() &&
            (slash == null || slash.nothingBefore) && !isActivelyRunning && attachments.isEmpty() && !needsApiModel
    }
    AnimatedVisibility(
        visible = slashSuggestions.isNotEmpty(),
        enter = fadeIn() + expandVertically(expandFrom = Alignment.Bottom),
        exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Bottom),
        modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        SlashCommandOverlay(
            items = slashSuggestions,
            query = slashQuery,
            runsOnTap = slashRunsOnTap,
            onPick = { item ->
                val before = inputState.text.substring(0, slashIndex)
                val appCmd = if (isClaudeChat && item.type == "app") viewModel.claudeBackend.appCommand(item.command) else null
                val codexCmd = if (isCodexChat && item.type == "app") viewModel.codexBackend.appCommand(item.command) else null
                val agyContext = isAgyChat && item.type == "app" && item.name == ai.aishaai.data.remote.SlashCommandsCache.APP_CONTEXT
                when {
                    item.type == "app" && ai.aishaai.ui.dsh.dshChatOnScreenNow() -> {
                        inputState.setTextAndPlaceCursorAtEnd(before)
                        focusManager.clearFocus(force = true)
                        keyboardController?.hide()
                        ai.aishaai.ui.dsh.runDshAppCommand(item.command, onShowModelSelector)
                    }
                    agyContext -> {
                        inputState.setTextAndPlaceCursorAtEnd(before)
                        focusManager.clearFocus(force = true)
                        keyboardController?.hide()
                        onShowAgyContext()
                    }
                    codexCmd != null -> {
                        inputState.setTextAndPlaceCursorAtEnd(before)
                        focusManager.clearFocus(force = true)
                        keyboardController?.hide()
                        handleCodexCommand(codexCmd)
                    }
                    appCmd != null -> {
                        inputState.setTextAndPlaceCursorAtEnd(before)
                        focusManager.clearFocus(force = true)
                        keyboardController?.hide()
                        handleClaudeCommand(appCmd)
                    }
                    slashRunsOnTap(item) -> {
                        viewModel.sendMessage(item.command)
                        onUserSentMessage()
                        viewModel.clearDraft(activeDraftKey)
                        inputState.clearText()
                        focusManager.clearFocus(force = true)
                        keyboardController?.hide()
                    }
                    else -> {
                        val newText = if (item.command.endsWith(":")) "$before${item.command}" else "$before${item.command} "
                        inputState.setTextAndPlaceCursorAtEnd(newText)
                    }
                }
            }
        )
    }

    val mention = mentionTrigger
    val atIndex = mention?.index ?: -1
    val atEnd = mention?.end ?: -1
    val isAtMentioning = mention != null
    val atQuery = mention?.query ?: ""

    val mentionProjectPath = activeChatProject?.path
    var fileSuggestions by remember { mutableStateOf<List<ai.aishaai.data.files.ExplorerEntry>>(emptyList()) }
    LaunchedEffect(isAtMentioning, atQuery, mentionProjectPath) {
        if (!isAtMentioning || atQuery.isBlank() || mentionProjectPath.isNullOrBlank()) {
            fileSuggestions = emptyList()
            return@LaunchedEffect
        }
        delay(250)
        fileSuggestions = ai.aishaai.data.files.FileExplorerApi.searchFileNames(mentionProjectPath, atQuery, filesOnly = false).distinctBy { it.path }
    }

    AnimatedVisibility(
        visible = fileSuggestions.isNotEmpty(),
        enter = fadeIn() + expandVertically(expandFrom = Alignment.Bottom),
        exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Bottom),
        modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().semantics { paneTitle = "${L.common.files}, ${fileSuggestions.size}" },
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            shadowElevation = 8.dp,
            tonalElevation = 6.dp
        ) {
            LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp).padding(vertical = 4.dp)) {
                items(fileSuggestions, key = { file -> file.path }) { file ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable(role = Role.Button) {
                                val root = mentionProjectPath?.trimEnd('/').orEmpty()
                                val shown = if (root.isNotEmpty() && file.path.startsWith("$root/")) file.path.removePrefix("$root/") else file.path
                                val inserted = "@$shown "
                                inputState.edit {
                                    if (atIndex in 0..atEnd && atEnd <= length) {
                                        replace(atIndex, atEnd, inserted)
                                        placeCursorBeforeCharAt(atIndex + inserted.length)
                                    }
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (file.isDir) Icons.Default.Folder else Icons.Default.Description,
                            contentDescription = if (file.isDir) L.files.fileKinds.folder else null,
                            tint = ClaudeTerracotta,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = file.name, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = file.path, fontSize = 11.sp, color = Color.Gray, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
internal fun ChatBridgeStatusBanners(
    viewModel: ChatViewModel,
    isAgyChat: Boolean,
    hasMessages: Boolean,
    inputExpanded: Boolean
) {
    val bridgeStatusMessage by viewModel.bridgeStatusMessage.collectAsState()
    val isServerOnline by viewModel.isServerOnline.collectAsState()
    val isReconnecting by viewModel.isReconnecting.collectAsState()

    AnimatedVisibility(
        visible = isAgyChat && !bridgeStatusMessage.isNullOrBlank() && !inputExpanded,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically()
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 3.dp),
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, ClaudeTerracotta.copy(alpha = 0.35f))
        ) {
            Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(13.dp), strokeWidth = 2.dp, color = ClaudeTerracotta)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = bridgeStatusMessage ?: "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                )
            }
        }
    }

    AnimatedVisibility(
        visible = isAgyChat && (isServerOnline == false || isReconnecting) && hasMessages && !inputExpanded,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut()
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 3.dp),
            shape = RoundedCornerShape(10.dp),
            color = if (isReconnecting) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.95f) else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.88f),
            border = BorderStroke(1.dp, if (isReconnecting) MaterialTheme.colorScheme.outline.copy(alpha = 0.2f) else MaterialTheme.colorScheme.error.copy(alpha = 0.25f))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f, fill = false)) {
                    if (isReconnecting) {
                        CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.primary)
                    } else {
                        Box(modifier = Modifier.size(7.dp).background(MaterialTheme.colorScheme.error, CircleShape))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isReconnecting) L.chat.screen.connectingToAntigravity else L.chat.screen.antigravityDisconnected,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = if (isReconnecting) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onErrorContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                }
                if (!isReconnecting) {
                    TextButton(onClick = { viewModel.retryConnections() }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = L.common.reconnect, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
internal fun ChatSettingsOverlay(
    viewModel: ChatViewModel,
    scope: CoroutineScope,
    visible: Boolean,
    availableModels: List<AiModel>,
    enabledModelIds: Set<String>?,
    quotas: List<ModelQuota>,
    agyEntry: AgentStatusEntry?,
    agyAuthInfo: AgyHubClient.AgyAuthInfo,
    enabledAgents: Set<AgentKind>,
    isApplyingAgents: Boolean,
    claudeSettingsDeps: ClaudeSettingsDeps,
    claudeSettingsPage: ClaudeSettingsPage?,
    openOpenCodeSettings: Boolean,
    openCodeSettingsPage: OpenCodeSettingsPage?,
    openCodexSettings: Boolean,
    codexSettingsPage: CodexSettingsPage?,
    requestedSettingsSection: SettingsSection?,
    onOpenLocalToolsInstall: () -> Unit,
    onNavigateToTerminal: () -> Unit,
    onOpenNetworkInspector: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val userEmail by viewModel.userEmail.collectAsState()
    val projectId by viewModel.projectId.collectAsState()
    val tier by viewModel.tier.collectAsState()
    val contextWindowLimit by viewModel.contextWindowLimit.collectAsState()
    val summaryModelIdPref by viewModel.summaryModelIdPref.collectAsState()
    val isDevModeEnabled by viewModel.isDevModeEnabled.collectAsState()
    val chatFontScale by viewModel.chatFontScale.collectAsState(initial = 1.0f)
    val themeMode by viewModel.themeMode.collectAsState(initial = viewModel.authPreferences.getThemeModeSync())
    val agyHubUrl by viewModel.agyHubUrl.collectAsState(initial = AuthPreferences.currentHubUrl)
    val agyBridgeHttpUrl by viewModel.agyBridgeHttpUrl.collectAsState(initial = AuthPreferences.currentBridgeHttpUrl)
    val isServerOnline by viewModel.isServerOnline.collectAsState()
    val isBridgeOnline by viewModel.isBridgeOnline.collectAsState()
    val useSshTerminal by viewModel.useSshTerminal.collectAsState(initial = false)
    val sshHost by viewModel.termuxSshHost.collectAsState(initial = "127.0.0.1")
    val sshPort by viewModel.termuxSshPort.collectAsState(initial = 8022)
    val sshUser by viewModel.termuxSshUser.collectAsState(initial = "root")
    val sshPass by viewModel.termuxSshPass.collectAsState(initial = "root")
    val terminalFontSize by viewModel.terminalFontSize.collectAsState(initial = 14)
    val terminalCursorStyle by viewModel.terminalCursorStyle.collectAsState(initial = "BAR")
    val terminalBufferSize by viewModel.terminalBufferSize.collectAsState(initial = 20000)
    val terminalTheme by viewModel.terminalTheme.collectAsState(initial = "DEFAULT")
    val isLocalToolsEnabled by viewModel.isLocalToolsEnabled.collectAsState(initial = false)
    val isLocalToolsInstalled by viewModel.isLocalToolsInstalled.collectAsState(initial = false)
    val mcpServers by viewModel.mcpServers.collectAsState()
    val isMcpLoading by viewModel.isMcpLoading.collectAsState()
    val isMcpRefreshing by viewModel.isMcpRefreshing.collectAsState()
    val refreshingMcpServer by viewModel.refreshingMcpServer.collectAsState()
    val mcpErrorMessage by viewModel.mcpErrorMessage.collectAsState()
    val mcpStatusMessage by viewModel.mcpStatusMessage.collectAsState()
    val availableCascadePlugins by viewModel.availableCascadePlugins.collectAsState()
    val isCascadePluginsLoading by viewModel.isCascadePluginsLoading.collectAsState()
    val installingCascadePluginId by viewModel.installingCascadePluginId.collectAsState()
    val allSkills by viewModel.allSkills.collectAsState()
    val isSkillsLoading by viewModel.isSkillsLoading.collectAsState()
    val skillsFilterScope by viewModel.skillsFilterScope.collectAsState()
    val installedPlugins by viewModel.installedPlugins.collectAsState()
    val isInstalledPluginsLoading by viewModel.isInstalledPluginsLoading.collectAsState()
    val googlePluginsCatalog by viewModel.googlePluginsCatalog.collectAsState()
    val isGooglePluginsLoading by viewModel.isGooglePluginsLoading.collectAsState()
    val installingGooglePluginId by viewModel.installingGooglePluginId.collectAsState()
    val deletingPluginId by viewModel.deletingPluginId.collectAsState()
    val pluginActionStatusMessage by viewModel.pluginActionStatusMessage.collectAsState()
    val pluginActionErrorMessage by viewModel.pluginActionErrorMessage.collectAsState()
    val floatingSwitcherOrientation by viewModel.floatingSwitcherOrientation.collectAsState()
    val floatingSwitcherItems by viewModel.floatingSwitcherItems.collectAsState()
    val floatingSwitcherAutoCollapseSec by viewModel.floatingSwitcherAutoCollapseSec.collectAsState()
    val floatingSwitcherHandleIcon by viewModel.floatingSwitcherHandleIcon.collectAsState()
    val chatHeaderItems by viewModel.chatHeaderItems.collectAsState()
    val commandAutoExecutionPolicy by viewModel.commandAutoExecutionPolicy.collectAsState(initial = "CASCADE_COMMANDS_AUTO_EXECUTION_EAGER")
    val commandSandboxEnabled by viewModel.commandSandboxEnabled.collectAsState(initial = false)
    val requireApprovalForFileEdits by viewModel.requireApprovalForFileEdits.collectAsState(initial = false)
    val defaultApprovalScope by viewModel.defaultApprovalScope.collectAsState(initial = "PERMISSION_SCOPE_ONCE")
    val globalSecuritySettings by viewModel.globalSecuritySettings.collectAsState()
    val globalSettingsError by viewModel.globalSettingsError.collectAsState()
    val isGlobalSettingsLoading by viewModel.isGlobalSettingsLoading.collectAsState()
    val projectsList by viewModel.projectsList.collectAsState()
    val isProjectsLoading by viewModel.isProjectsLoading.collectAsState()
    val groupAgentSteps by viewModel.groupAgentSteps.collectAsState()
    val groupStepsMin by viewModel.groupStepsMin.collectAsState()
    val showMessageStats by viewModel.showMessageStats.collectAsState()
    val isFloatingDiagnosticsEnabled by viewModel.isFloatingDiagnosticsEnabled.collectAsState()
    val isNetworkInspectorEnabled by viewModel.isNetworkInspectorEnabled.collectAsState()
    val isFloatingNetworkInspectorEnabled by viewModel.isFloatingNetworkInspectorEnabled.collectAsState()

    AnimatedVisibility(
        visible = visible,
        enter = slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(540, easing = FastOutSlowInEasing)) + fadeIn(animationSpec = tween(420)),
        exit = slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(420, easing = FastOutLinearInEasing)) + fadeOut(animationSpec = tween(320)),
        modifier = Modifier.fillMaxSize()
    ) {
        SettingsDialog(
            userEmail = userEmail,
            projectId = projectId,
            tier = tier,
            availableModels = availableModels,
            enabledModelIds = enabledModelIds,
            quotas = quotas,
            contextWindowLimit = contextWindowLimit,
            summaryModelId = summaryModelIdPref,
            isDevModeEnabled = isDevModeEnabled,
            chatFontScale = chatFontScale,
            themeMode = themeMode,
            agyHubUrl = agyHubUrl,
            agyBridgeHttpUrl = agyBridgeHttpUrl,
            isServerOnline = isServerOnline == true,
            isBridgeOnline = isBridgeOnline == true,
            useSshTerminal = useSshTerminal,
            sshHost = sshHost,
            sshPort = sshPort,
            sshUser = sshUser,
            sshPass = sshPass,
            terminalFontSize = terminalFontSize,
            terminalCursorStyle = terminalCursorStyle,
            terminalBufferSize = terminalBufferSize,
            terminalTheme = terminalTheme,
            isLocalToolsEnabled = isLocalToolsEnabled,
            isLocalToolsInstalled = isLocalToolsInstalled,
            onLogout = { viewModel.logout() },
            agyStatus = agyEntry,
            agyAuth = agyAuthInfo,
            onAgySignOut = { viewModel.logoutFromAgyHub() },
            onAgyCancelSignIn = { viewModel.cancelAgyLogin() },
            onToggleModelEnabled = { modelId, isEnabled -> viewModel.setModelEnabled(modelId, isEnabled) },
            onEnableAllModels = { viewModel.enableAllModels() },
            onRefreshQuotas = { viewModel.refreshQuotas(force = true, showToastFeedback = true) },
            onSetContextWindowLimit = { viewModel.setContextWindowLimit(it) },
            onSetSummaryModelId = { viewModel.setSummaryModelId(it) },
            onSetChatFontScale = { viewModel.setChatFontScale(it) },
            onApplyAppFontScale = { scale ->
                viewModel.setAppFontScale(scale)
                ai.aishaai.theme.AppFontScale.restart(context)
            },
            onSetThemeMode = { viewModel.setThemeMode(it) },
            onSaveServerUrls = { hub, bridge -> viewModel.saveServerUrls(hub, bridge) },
            onSaveTerminalPreferences = { size, cursor, buf, thm -> viewModel.saveTerminalPreferences(size, cursor, buf, thm) },
            onToggleDevMode = { viewModel.setDevModeEnabled(it) },
            onToggleUseSshTerminal = { viewModel.setUseSshTerminal(it) },
            onSaveSshSettings = { h, p, u, pass -> viewModel.saveSshSettings(h, p, u, pass) },
            onToggleLocalTools = { viewModel.setLocalToolsEnabled(it) },
            onInstallLocalTools = onOpenLocalToolsInstall,
            onOpenLocalTerminal = onNavigateToTerminal,
            onResetLocalTools = {
                LocalEnvironmentManager.launchReset(context) {
                    viewModel.setLocalToolsEnabled(false)
                    scope.launch { viewModel.authPreferences.setLocalToolsInstalled(false) }
                }
            },
            mcpServers = mcpServers,
            isMcpLoading = isMcpLoading,
            isMcpRefreshing = isMcpRefreshing,
            refreshingMcpServer = refreshingMcpServer,
            mcpErrorMessage = mcpErrorMessage,
            mcpStatusMessage = mcpStatusMessage,
            onClearMcpStatus = { viewModel.clearMcpStatus() },
            onRefreshMcpServers = { viewModel.refreshMcpServers() },
            onRefreshMcpServer = { name -> viewModel.refreshMcpServers(name) },
            onToggleMcpServer = { name, enabled -> viewModel.toggleMcpServer(name, enabled) },
            onSaveMcpServer = { spec, rawJson -> viewModel.saveMcpServer(spec, rawJson) },
            onDeleteMcpServer = { name -> viewModel.deleteMcpServer(name) },
            availableCascadePlugins = availableCascadePlugins,
            isCascadePluginsLoading = isCascadePluginsLoading,
            installingCascadePluginId = installingCascadePluginId,
            onSearchCascadePlugins = { q -> viewModel.loadAvailableCascadePlugins(q) },
            onInstallCascadePlugin = { p -> viewModel.installCascadeMcpPlugin(p) },
            allSkills = allSkills,
            isSkillsLoading = isSkillsLoading,
            skillsFilterScope = skillsFilterScope,
            onSetSkillsFilterScope = { s -> viewModel.setSkillsFilterScope(s) },
            onRefreshSkills = { viewModel.loadAllSkills() },
            installedPlugins = installedPlugins,
            isInstalledPluginsLoading = isInstalledPluginsLoading,
            onRefreshInstalledPlugins = { viewModel.loadAllInstalledPlugins() },
            googlePluginsCatalog = googlePluginsCatalog,
            isGooglePluginsLoading = isGooglePluginsLoading,
            installingGooglePluginId = installingGooglePluginId,
            deletingPluginId = deletingPluginId,
            onRefreshGooglePlugins = { viewModel.loadGooglePluginsCatalog() },
            onInstallGooglePlugin = { id, name -> viewModel.installGooglePlugin(id, name) },
            onDeletePlugin = { id, name -> viewModel.deleteInstalledPlugin(id, name) },
            pluginActionStatusMessage = pluginActionStatusMessage,
            pluginActionErrorMessage = pluginActionErrorMessage,
            onClearPluginStatus = { viewModel.clearPluginActionStatus() },
            floatingSwitcherOrientation = floatingSwitcherOrientation,
            floatingSwitcherItems = floatingSwitcherItems,
            floatingSwitcherAutoCollapseSec = floatingSwitcherAutoCollapseSec,
            onSetFloatingSwitcherOrientation = { viewModel.setFloatingSwitcherOrientation(it) },
            floatingSwitcherHandleIcon = floatingSwitcherHandleIcon,
            onSetFloatingSwitcherHandleIcon = { viewModel.setFloatingSwitcherHandleIcon(it) },
            onSetFloatingSwitcherItems = { viewModel.setFloatingSwitcherItems(it) },
            onSetFloatingSwitcherAutoCollapseSec = { viewModel.setFloatingSwitcherAutoCollapseSec(it) },
            onResetFloatingSwitcherPosition = { viewModel.resetFloatingSwitcherPosition() },
            chatHeaderItems = chatHeaderItems,
            onSetChatHeaderItems = { viewModel.setChatHeaderItems(it) },
            commandAutoExecutionPolicy = commandAutoExecutionPolicy,
            commandSandboxEnabled = commandSandboxEnabled,
            requireApprovalForFileEdits = requireApprovalForFileEdits,
            defaultApprovalScope = defaultApprovalScope,
            globalSecuritySettings = globalSecuritySettings,
            globalSettingsError = globalSettingsError,
            isGlobalSettingsLoading = isGlobalSettingsLoading,
            projectsList = projectsList,
            isProjectsLoading = isProjectsLoading,
            onSetGlobalArtifactReviewMode = { viewModel.updateGlobalArtifactReviewMode(it) },
            onSetGlobalSecurityPreset = { autoExec, fileAccess -> viewModel.updateGlobalSecurityPreset(autoExec, fileAccess) },
            onSetGlobalCustomTerminalPolicy = { viewModel.updateGlobalCustomTerminalPolicy(it) },
            onSetGlobalCustomFileAccessPolicy = { viewModel.updateGlobalCustomFileAccessPolicy(it) },
            onSetGlobalTerminalSandbox = { viewModel.updateGlobalTerminalSandbox(it) },
            onSetProjectInheritGlobal = { viewModel.setProjectInheritGlobal(it) },
            onSetProjectPreset = { proj, autoExec, fileAccess -> viewModel.updateProjectPreset(proj, autoExec, fileAccess) },
            onRefreshSecurityAndProjects = { viewModel.loadSecurityAndProjectSettings() },
            onSetCommandAutoExecutionPolicy = { viewModel.setCommandAutoExecutionPolicy(it) },
            onSetCommandSandboxEnabled = { viewModel.setCommandSandboxEnabled(it) },
            onSetRequireApprovalForFileEdits = { viewModel.setRequireApprovalForFileEdits(it) },
            onSetDefaultApprovalScope = { viewModel.setDefaultApprovalScope(it) },
            onAddPermissionRule = { action, pattern, decision -> viewModel.addGlobalPermissionGrant(action, pattern, decision) },
            onRemovePermissionRule = { rawRule -> viewModel.removeGlobalPermissionGrant(rawRule) },
            onChangePermissionRuleDecision = { rawRule, newDecision -> viewModel.changeGlobalPermissionGrantDecision(rawRule, newDecision) },
            groupAgentSteps = groupAgentSteps,
            onToggleGroupAgentSteps = { viewModel.setGroupAgentSteps(it) },
            groupStepsMin = groupStepsMin,
            onSetGroupStepsMin = { viewModel.setGroupStepsMin(it) },
            showMessageStats = showMessageStats,
            onToggleShowMessageStats = { viewModel.setShowMessageStats(it) },
            isFloatingDiagnosticsEnabled = isFloatingDiagnosticsEnabled,
            onToggleFloatingDiagnostics = { viewModel.setFloatingDiagnosticsEnabled(it) },
            isNetworkInspectorEnabled = isNetworkInspectorEnabled,
            onToggleNetworkInspector = { viewModel.setNetworkInspectorEnabled(it) },
            isFloatingNetworkInspectorEnabled = isFloatingNetworkInspectorEnabled,
            onToggleFloatingNetworkInspector = { viewModel.setFloatingNetworkInspectorEnabled(it) },
            onOpenNetworkInspector = onOpenNetworkInspector,
            claude = claudeSettingsDeps,
            initialClaudePage = claudeSettingsPage,
            openCode = viewModel.openCodeBackend,
            initialOpenCodePage = openCodeSettingsPage,
            codex = viewModel.codexBackend,
            initialCodexPage = codexSettingsPage,
            dsh = viewModel.dshBackend,
            initialDshPage = ai.aishaai.ui.dsh.DshScreen.settingsPage,
            initialSection = requestedSettingsSection
                ?: if (openOpenCodeSettings) SettingsSection.OPENCODE
                else if (openCodexSettings) SettingsSection.CODEX else null,
            enabledAgents = enabledAgents,
            isApplyingAgents = isApplyingAgents,
            onApplyAgents = { viewModel.applyAgents(it) },
            onOpenProject = { project ->
                IdeDaemonManager.setActiveProject(project)
                viewModel.onProjectChanged(project.path)
            },
            onDismiss = onDismiss
        )
    }
}

private data class SectionSlashTrigger(val index: Int, val query: String, val nothingBefore: Boolean)
private data class SectionMentionTrigger(val index: Int, val end: Int, val query: String)

private class SectionFeedIndex {
    private var list: List<ChatFeedItem>? = null
    private var map: HashMap<String, Int> = HashMap()

    fun indexOf(items: List<ChatFeedItem>, key: String): Int {
        if (items !== list) {
            map = HashMap<String, Int>(items.size * 2).apply { items.forEachIndexed { i, item -> put(item.key, i) } }
            list = items
        }
        return map[key] ?: -1
    }
}

private fun sectionFeedItemPlainText(item: ChatFeedItem, format: (String) -> String): String? = when (item) {
    is ChatFeedItem.User -> item.message.content.trim().takeIf { it.isNotEmpty() }
    is ChatFeedItem.StreamingMessage -> ai.aishaai.ui.components.MemoryBlocks.strip(item.message.content).takeIf { it.isNotEmpty() }
    is ChatFeedItem.AssistantBlock -> item.block.feedPlainText(format)
    else -> null
}

private fun sectionFeedReplyBounds(feedItems: List<ChatFeedItem>, index: Int, key: String): Pair<String, String>? {
    val item = feedItems.getOrNull(index) ?: return null
    return when (item) {
        is ChatFeedItem.User, is ChatFeedItem.StreamingMessage -> key to key
        is ChatFeedItem.AssistantBlock -> {
            val msgId = item.messageId
            fun sameReply(i: Int) = when (val f = feedItems.getOrNull(i)) {
                is ChatFeedItem.AssistantBlock -> f.messageId == msgId
                is ChatFeedItem.AssistantThinking -> f.messageId == msgId
                is ChatFeedItem.StepGroup -> f.steps.firstOrNull()?.messageId == msgId
                else -> false
            }
            var a = index
            while (sameReply(a - 1)) a--
            var b = index
            while (sameReply(b + 1)) b++
            val texts = (a..b).mapNotNull { i -> (feedItems[i] as? ChatFeedItem.AssistantBlock)?.takeIf { it.block.isFeedText } }
            if (texts.isEmpty()) key to key else texts.first().key to texts.last().key
        }
        else -> null
    }
}
