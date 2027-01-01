package ai.aishaai.ui.chat

import ai.aishaai.data.agent.agy.AgyCloud
import ai.aishaai.data.agent.claude.ClaudeAppCommand
import ai.aishaai.data.agent.claude.ClaudeStatus
import ai.aishaai.data.agent.codex.CodexChatBackend
import ai.aishaai.data.agent.codex.CodexState
import ai.aishaai.data.agent.opencode.OpenCodeState
import ai.aishaai.data.checkpoint.CheckpointSummary
import ai.aishaai.data.daemon.IdeApiClient
import ai.aishaai.data.daemon.IdeDaemonManager
import ai.aishaai.data.daemon.ProjectItem
import ai.aishaai.data.remote.SystemConnectionState
import ai.aishaai.data.remote.SystemStatus
import ai.aishaai.domain.model.AgentKind
import ai.aishaai.domain.model.AiModel
import ai.aishaai.domain.model.ArtifactSnapshot
import ai.aishaai.domain.model.ChatMessage
import ai.aishaai.domain.model.Conversation
import ai.aishaai.domain.model.ModelFamily
import ai.aishaai.domain.model.ModelQuota
import ai.aishaai.domain.model.QuotaSummaryResponse
import ai.aishaai.domain.model.ToolCall
import ai.aishaai.i18n.L
import ai.aishaai.theme.ClaudeTerracotta
import ai.aishaai.theme.GeminiBlue
import ai.aishaai.ui.agents.AgentStatusEntry
import ai.aishaai.ui.cloud.cloudProjectsSection
import ai.aishaai.ui.components.AttachmentSelectorBottomSheet
import ai.aishaai.ui.components.ChatInputBar
import ai.aishaai.ui.components.ChatTelemetryDialog
import ai.aishaai.ui.components.ChatToast
import ai.aishaai.ui.components.FileDetailsDialog
import ai.aishaai.ui.components.LocalTalkBackOn
import ai.aishaai.ui.components.LocalTerminalContent
import ai.aishaai.ui.components.LocalTerminalDialog
import ai.aishaai.ui.components.MarkdownDocViewerModal
import ai.aishaai.ui.components.ProjectPickerDialog
import ai.aishaai.ui.components.RawPayloadDialog
import ai.aishaai.ui.components.SharedChatLoadingDialog
import ai.aishaai.ui.components.SharedChatViewerModal
import ai.aishaai.ui.components.TerminalInspectorDialog
import ai.aishaai.ui.components.a11yMinTouchTarget
import ai.aishaai.ui.components.label
import ai.aishaai.ui.drawer.ArtifactsDrawerContent
import ai.aishaai.ui.files.FileLinkOpener
import ai.aishaai.ui.models.ModelSelectorBottomSheet
import ai.aishaai.ui.models.ThinkingSelectorBottomSheet
import ai.aishaai.ui.opencode.OpenCodeSettingsPage
import ai.aishaai.ui.settings.LocalToolsInstallDialog
import ai.aishaai.ui.settings.SettingsSection
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imeAnimationTarget
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.io.File

/**
 * Cohesive UI snapshot for Antigravity + Free/OpenRouter model routing inside the active chat.
 * Bundling these flags into one @Stable object prevents ChatScreen's inner lambdas from hitting
 * DEX's 255-parameter capture limit.
 */
@Stable
internal data class ChatFreeEngineUi(
    val activeDisplayAgent: AgentKind,
    val activeManualOverride: String?,
    val activeContinuationModelId: String?,
    val openCodeAvailableModels: List<AiModel>,
    val agyEnabledModels: List<AiModel>,
    val agyQuotas: List<ModelQuota>,
    val isSmartAutoActive: Boolean,
    val fallbackWaitingNotice: String?,
    val isAgyThreadChat: Boolean,
    val isNativeOpenCodeChat: Boolean,
    val isUsingFreeEngineInAgy: Boolean,
    val currentModel: AiModel,
    val currentQuota: ModelQuota?
)

@Composable
internal fun rememberChatFreeEngineUi(
    viewModel: ChatViewModel,
    currentConv: Conversation?,
    selectedModelId: String,
    enabledModels: List<AiModel>,
    quotas: List<ModelQuota>,
    preferredModelName: String,
    isRefreshingModels: Boolean,
    claudeModelList: List<AiModel>,
    claudeModelsRefreshing: Boolean,
    claudeModelsError: String?,
    openCodeModelsError: String?,
    codexModelsError: String?,
    dshModelsError: String?
): ChatFreeEngineUi {
    val activeDisplayAgent by viewModel.activeDisplayAgent.collectAsState()
    val activeManualOverride by viewModel.activeManualOverride.collectAsState()
    val activeContinuationModelId by viewModel.activeContinuationModelId.collectAsState()
    val openCodeAvailableModels by viewModel.openCodeAvailableModels.collectAsState()
    val agyEnabledModels by viewModel.agyBackend.enabledModels.collectAsState()
    val agyQuotas by viewModel.agyBackend.quotas.collectAsState()
    val isSmartAutoActive by viewModel.isSmartAutoActive.collectAsState()
    val fallbackWaitingNotice by viewModel.fallbackWaitingNotice.collectAsState()

    val agent = currentConv?.agent
    val isClaudeChat = agent == AgentKind.CLAUDE
    val isOpenCodeChat = agent == AgentKind.OPENCODE
    val isCodexChat = agent == AgentKind.CODEX
    val isDshChat = agent == AgentKind.DSH

    val isAgyThreadChat = activeDisplayAgent == AgentKind.AGY
    val isNativeOpenCodeChat = isOpenCodeChat && !isAgyThreadChat
    val activeManualOverrideIsFreeEngine = activeManualOverride?.let { oid ->
        openCodeAvailableModels.any { it.id == oid } ||
            ai.aishaai.data.routing.AishaProviderSync.findDirectModel(oid) != null
    } == true
    val isUsingFreeEngineInAgy = isAgyThreadChat && (isOpenCodeChat || activeManualOverrideIsFreeEngine)

    val currentModel = when {
        isClaudeChat -> claudeModelList.find { it.id == selectedModelId } ?: AiModel(
            id = selectedModelId.ifBlank { "default" },
            displayName = when {
                claudeModelsRefreshing -> L.chat.screen.loadingModels
                claudeModelsError != null -> L.chat.screen.modelsUnavailable
                else -> L.chat.screen.chooseModel
            },
            family = ModelFamily.CLAUDE
        )
        isNativeOpenCodeChat -> enabledModels.find { it.id == selectedModelId } ?: AiModel(
            id = selectedModelId.ifBlank { "default" },
            displayName = when {
                isRefreshingModels -> L.chat.screen.loadingModels
                openCodeModelsError != null -> L.chat.screen.noModels
                selectedModelId.isNotBlank() -> selectedModelId.substringAfter('/')
                else -> L.chat.screen.chooseModel
            }
        )
        isCodexChat -> enabledModels.find { it.id == selectedModelId } ?: AiModel(
            id = selectedModelId.ifBlank { "default" },
            displayName = when {
                isRefreshingModels -> L.chat.screen.loadingModels
                codexModelsError != null -> L.chat.screen.noModels
                selectedModelId.isNotBlank() -> selectedModelId
                else -> L.chat.screen.chooseModel
            },
            family = ModelFamily.OTHER
        )
        isDshChat -> enabledModels.find { it.id == selectedModelId } ?: AiModel(
            id = selectedModelId.ifBlank { "default" },
            displayName = when {
                selectedModelId.isNotBlank() -> viewModel.dshBackend.modelLabel(selectedModelId)
                isRefreshingModels -> L.chat.screen.loadingModels
                dshModelsError != null -> L.chat.screen.noModels
                else -> L.chat.screen.chooseModel
            },
            family = ModelFamily.OTHER
        )
        else -> {
            val overrideId = activeManualOverride ?: activeContinuationModelId
            val directEntry = ai.aishaai.data.routing.AishaProviderSync.findDirectModel(overrideId)
            val manualModel = overrideId?.let { oid ->
                directEntry?.let {
                    AiModel(id = it.modelId, displayName = it.displayName, family = ModelFamily.OTHER, isFree = it.isFree)
                }
                    ?: openCodeAvailableModels.find { it.id == oid }
                    ?: enabledModels.find { it.id == oid }
                    ?: viewModel.agyBackend.availableModels.value.find { it.id == oid }
            }
            manualModel ?: AiModel.findInList(enabledModels, selectedModelId, preferredModelName)
        }
    }
    val currentQuota = if (isUsingFreeEngineInAgy || activeManualOverride != null) null else quotas.find { it.modelId == selectedModelId }

    return ChatFreeEngineUi(
        activeDisplayAgent = activeDisplayAgent,
        activeManualOverride = activeManualOverride,
        activeContinuationModelId = activeContinuationModelId,
        openCodeAvailableModels = openCodeAvailableModels,
        agyEnabledModels = agyEnabledModels,
        agyQuotas = agyQuotas,
        isSmartAutoActive = isSmartAutoActive,
        fallbackWaitingNotice = fallbackWaitingNotice,
        isAgyThreadChat = isAgyThreadChat,
        isNativeOpenCodeChat = isNativeOpenCodeChat,
        isUsingFreeEngineInAgy = isUsingFreeEngineInAgy,
        currentModel = currentModel,
        currentQuota = currentQuota
    )
}

@Composable
internal fun ChatAgentEmptySetupSection(
    viewModel: ChatViewModel,
    freeUi: ChatFreeEngineUi,
    currentConv: Conversation?,
    isNetworkConnected: Boolean,
    serverRestarting: Boolean,
    claudeChatState: ClaudeStatus,
    claudeStatusError: String?,
    onShowClaudeLogin: () -> Unit,
    openClaudeSetup: () -> Unit,
    openCodeState: OpenCodeState,
    openCodeEntry: AgentStatusEntry?,
    codexState: CodexState,
    codexEntry: AgentStatusEntry?,
    agyNotInstalled: Boolean,
    agyEntry: AgentStatusEntry?,
    agentEntries: List<AgentStatusEntry>,
    systemConnectionState: SystemConnectionState,
    isJarvisTextChat: Boolean,
    inputState: TextFieldState,
    needsApiModel: Boolean,
    onOpenChatModelSelector: () -> Unit,
    onOpenCodexAccountSettings: () -> Unit,
    onShowServerLogs: () -> Unit
) {
    val agent = currentConv?.agent
    val isClaudeChat = agent == AgentKind.CLAUDE
    val isOpenCodeChat = agent == AgentKind.OPENCODE
    val isCodexChat = agent == AgentKind.CODEX
    val isAgyChat = !isClaudeChat && !isOpenCodeChat && !isCodexChat && agent != AgentKind.LOCAL && agent != AgentKind.DSH

    if (needsApiModel && !serverRestarting) {
        ai.aishaai.ui.agents.AgentSetupPrompt(
            agent = if (isCodexChat) AgentKind.CODEX else AgentKind.CLAUDE,
            title = L.common.apiConfigured,
            message = L.chat.screen.chooseCustomProviderModel,
            statusColor = ai.aishaai.theme.QuotaGreen,
            actionLabel = L.chat.screen.chooseApiModel,
            onAction = onOpenChatModelSelector,
            secondaryLabel = L.common.accountCli,
            onSecondary = {
                if (isCodexChat) onOpenCodexAccountSettings() else openClaudeSetup()
            }
        )
    } else if (isClaudeChat && claudeChatState != ClaudeStatus.READY) {
        ai.aishaai.ui.claude.ClaudeStatusPrompt(
            state = claudeChatState,
            error = claudeStatusError,
            onSignIn = onShowClaudeLogin,
            onSetup = openClaudeSetup,
            onRestartServer = { ai.aishaai.data.local.LocalServerManager.restartServer(viewModel.getApplication()) },
            onRetry = { viewModel.claudeAccount.refreshStatus() },
            onServerLogs = onShowServerLogs,
            serverStarting = serverRestarting
        )
    } else if ((freeUi.isNativeOpenCodeChat || (freeUi.isUsingFreeEngineInAgy && ai.aishaai.data.routing.AishaProviderSync.findDirectModel(freeUi.activeManualOverride) == null)) && openCodeState != OpenCodeState.READY) {
        ai.aishaai.ui.agents.AgentSetupPrompt(
            agent = if (freeUi.isUsingFreeEngineInAgy) AgentKind.AGY else AgentKind.OPENCODE,
            title = when (openCodeState) {
                OpenCodeState.CHECKING -> L.chat.screen.startingOpencode
                OpenCodeState.NOT_INSTALLED -> L.chat.screen.opencodeIsNotInstalled
                else -> L.chat.screen.opencodeIsUnavailable
            },
            message = if (openCodeState == OpenCodeState.CHECKING) L.chat.screen.waitingForTheServerToCome else openCodeEntry?.detail ?: openCodeState.label,
            statusColor = openCodeEntry?.color,
            actionLabel = openCodeEntry?.action?.label,
            onAction = { openCodeEntry?.action?.onClick?.invoke() },
            secondaryLabel = if (openCodeState == OpenCodeState.CHECKING) null else L.common.serverLogs,
            onSecondary = onShowServerLogs
        )
    } else if (isCodexChat && codexState != CodexState.READY) {
        ai.aishaai.ui.agents.AgentSetupPrompt(
            agent = AgentKind.CODEX,
            title = when (codexState) {
                CodexState.CHECKING -> L.chat.screen.startingCodex
                CodexState.NOT_INSTALLED -> L.chat.screen.codexIsNotInstalled
                CodexState.SIGNED_OUT -> L.chat.screen.signInToCodex
                else -> L.chat.screen.codexIsUnavailable
            },
            message = if (codexState == CodexState.CHECKING) L.chat.screen.waitingForTheServerToCome else codexEntry?.detail ?: codexState.label,
            statusColor = codexEntry?.color,
            actionLabel = codexEntry?.action?.label,
            onAction = { codexEntry?.action?.onClick?.invoke() },
            secondaryLabel = if (codexState == CodexState.CHECKING) null else L.common.serverLogs,
            onSecondary = onShowServerLogs
        )
    } else if (ai.aishaai.ui.dsh.isDshChatOnScreen() && ai.aishaai.ui.dsh.dshStateOnScreen() != ai.aishaai.data.agent.dsh.DshState.READY) {
        ai.aishaai.ui.dsh.DshSetupPromptOnScreen(
            entry = agentEntries.firstOrNull { it.agent == AgentKind.DSH },
            onServerLogs = onShowServerLogs
        )
    } else if (ai.aishaai.ui.local.isLocalChatOnScreen() && ai.aishaai.ui.local.localStateOnScreen() != ai.aishaai.data.agent.local.LocalState.READY) {
        val localState = ai.aishaai.ui.local.localStateOnScreen()
        ai.aishaai.ui.agents.AgentSetupPrompt(
            agent = AgentKind.LOCAL,
            title = localState.label,
            message = when (localState) {
                ai.aishaai.data.agent.local.LocalState.UNAVAILABLE -> L.chat.screen.onDeviceModelsRunInsideThis
                ai.aishaai.data.agent.local.LocalState.NO_RUNTIME, ai.aishaai.data.agent.local.LocalState.NO_MODEL -> L.chat.screen.downloadTheRuntimeAndAModel
                ai.aishaai.data.agent.local.LocalState.OFFLINE -> L.chat.screen.theServerDidNotAnswerStart
                else -> L.chat.screen.checkingTheDownloadedModels
            },
            actionLabel = if (localState == ai.aishaai.data.agent.local.LocalState.CHECKING) null else L.chat.screen.openOnDeviceSettings,
            onAction = { ai.aishaai.ui.local.openLocalSettings() }
        )
    } else if (isAgyChat && agyNotInstalled) {
        ai.aishaai.ui.agents.AgentSetupPrompt(
            agent = AgentKind.AGY,
            title = L.chat.screen.antigravityIsNotInstalled,
            message = agyEntry?.detail ?: L.chat.screen.antigravityAgyIsNotInstalledYet,
            statusColor = agyEntry?.color,
            actionLabel = agyEntry?.action?.label,
            onAction = { agyEntry?.action?.onClick?.invoke() },
            secondaryLabel = L.common.serverLogs,
            onSecondary = onShowServerLogs
        )
    } else when (if (isClaudeChat || isOpenCodeChat || freeUi.isUsingFreeEngineInAgy || isCodexChat || ai.aishaai.ui.local.isLocalChatOnScreen() || ai.aishaai.ui.dsh.isDshChatOnScreen()) null else systemConnectionState.status) {
        SystemStatus.CHECKING_AUTH -> ai.aishaai.ui.components.NewChatCheckingAuthPromptCard()
        SystemStatus.UNAUTHENTICATED -> {
            if (isNetworkConnected) {
                ai.aishaai.ui.components.NewChatSignInPromptCard(onSignInClick = { viewModel.loginToAgyHub(force = true) })
            }
        }
        else -> if (isJarvisTextChat) {
            ai.aishaai.ui.jarvis.JarvisChatWelcome { example -> inputState.setTextAndPlaceCursorAtEnd(example) }
        } else {
            Text(
                text = L.chat.screen.howCanIHelpYouToday,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() }
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = L.chat.screen.askAQuestionBrainstormIdeasOr,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
internal fun ChatApprovalAndQuestionSection(
    viewModel: ChatViewModel,
    currentConv: Conversation?,
    messages: List<ChatMessage>,
    isActivelyRunning: Boolean,
    conversationError: String?,
    claudeCompacting: Boolean,
    agyCompacting: Boolean,
    talkBackOn: Boolean
) {
    val agent = currentConv?.agent
    val isClaudeChat = agent == AgentKind.CLAUDE
    val isOpenCodeChat = agent == AgentKind.OPENCODE
    val isCodexChat = agent == AgentKind.CODEX
    val isAgyChat = !isClaudeChat && !isOpenCodeChat && !isCodexChat && agent != AgentKind.LOCAL && agent != AgentKind.DSH

    val pendingApprovals by viewModel.pendingApprovals.collectAsState()
    val claudePending by viewModel.claudeBackend.pendingPermissions.collectAsState()
    val openCodePending by viewModel.openCodeBackend.pendingPermissions.collectAsState()
    val codexPending by viewModel.codexBackend.pendingApprovals.collectAsState()
    val dshPendingNow by viewModel.dshBackend.pendingApprovals.collectAsState()
    val dshOnScreen = ai.aishaai.ui.dsh.isDshChatOnScreen()

    val approvalItems = remember(pendingApprovals, claudePending, openCodePending, codexPending, isClaudeChat, isOpenCodeChat, isCodexChat, dshPendingNow, dshOnScreen) {
        if (dshOnScreen) {
            ai.aishaai.ui.dsh.dshApprovalItems(dshPendingNow, viewModel.dshBackend, messages)
        } else if (isCodexChat) {
            ai.aishaai.ui.codex.codexApprovalItems(codexPending, viewModel.codexBackend, messages)
        } else if (isOpenCodeChat) {
            ai.aishaai.ui.opencode.openCodeApprovalItems(openCodePending, viewModel.openCodeBackend)
        } else if (isClaudeChat) {
            ai.aishaai.ui.claude.claudeApprovalItems(claudePending, viewModel.claudeBackend)
        } else {
            ai.aishaai.ui.agents.agyApprovalItems(
                pendingApprovals,
                onApprove = { toolCall, msgId, scope -> viewModel.approveAndExecuteTerminalTool(toolCall, msgId, scope) },
                onReject = { toolCall, msgId, reason -> viewModel.rejectTerminalTool(toolCall, msgId, reason) }
            )
        }
    }
    val lastApprovalItems = remember { arrayOf(emptyList<ai.aishaai.ui.agents.ApprovalItem>()) }
    SideEffect { if (approvalItems.isNotEmpty()) lastApprovalItems[0] = approvalItems }
    AnimatedVisibility(
        visible = approvalItems.isNotEmpty(),
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut()
    ) {
        ai.aishaai.ui.agents.AgentApprovalPanel(
            items = approvalItems.ifEmpty { lastApprovalItems[0] },
            onAllowAll = if (dshOnScreen) {
                { dshPendingNow.forEach { viewModel.dshBackend.approve(it.key) } }
            } else if (isCodexChat) {
                { codexPending.forEach { viewModel.codexBackend.approve(it.key) } }
            } else if (isOpenCodeChat) {
                { openCodePending.forEach { viewModel.openCodeBackend.replyPermission(it.id, "once") } }
            } else if (isClaudeChat) {
                { claudePending.filter { it.toolName != "ExitPlanMode" }.forEach { viewModel.claudeBackend.approveToolAlways(it.toolUseId, -1) } }
            } else {
                { viewModel.approveAllPendingTools(pendingApprovals) }
            },
            onDenyAll = if (dshOnScreen) {
                { dshPendingNow.forEach { viewModel.dshBackend.deny(it.key) } }
            } else if (isCodexChat) {
                { codexPending.forEach { viewModel.codexBackend.deny(it.key) } }
            } else if (isOpenCodeChat) {
                { openCodePending.forEach { viewModel.openCodeBackend.replyPermission(it.id, "reject") } }
            } else if (isClaudeChat) {
                { claudePending.forEach { viewModel.claudeBackend.rejectToolById(it.toolUseId, null) } }
            } else {
                { viewModel.rejectAllPendingTools(pendingApprovals) }
            }
        )
    }

    val pendingQuestion = remember(messages, isClaudeChat, isOpenCodeChat, isCodexChat) {
        ai.aishaai.ui.agents.findPendingQuestion(agent ?: AgentKind.AGY, messages)
    }
    if (talkBackOn) {
        ChatTalkBackAnnouncer(
            chatKey = currentConv?.id,
            running = isActivelyRunning,
            compacting = (isClaudeChat && claudeCompacting) || (isAgyChat && agyCompacting),
            needsApproval = approvalItems.isNotEmpty(),
            hasQuestion = pendingQuestion != null,
            error = conversationError
        )
    }
    AnimatedVisibility(
        visible = pendingQuestion != null && approvalItems.isEmpty(),
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut()
    ) {
        pendingQuestion?.let { q ->
            ai.aishaai.ui.agents.AgentQuestionPanel(
                question = q,
                onSubmit = { responses, summary -> viewModel.submitUserChoices(q.toolCall, q.messageId, responses, summary) },
                onSkip = { responses -> viewModel.skipUserChoices(q.toolCall, q.messageId, responses) },
                onCancel = { viewModel.cancelUserChoices(q.toolCall, q.messageId) }
            )
        }
    }
}

@Composable
internal fun ChatAgentControlsSection(
    viewModel: ChatViewModel,
    freeUi: ChatFreeEngineUi,
    currentConv: Conversation?,
    messages: List<ChatMessage>,
    chatSubagents: List<Conversation>,
    isReadOnlyChat: Boolean,
    isInFloatingWindow: Boolean,
    isActivelyRunning: Boolean,
    systemConnectionState: SystemConnectionState,
    serverRestarting: Boolean,
    claudeChatState: ClaudeStatus,
    onShowClaudeLogin: () -> Unit,
    openClaudeSetup: () -> Unit,
    jarvisEnabled: Boolean,
    isJarvisTextChat: Boolean,
    jarvisConversations: List<Conversation>,
    openJarvisLinkedChat: (String) -> Unit,
    onOpenConversation: (String) -> Unit,
    onOpenPermissionSettings: () -> Unit,
    agyCompact: (() -> Unit)?,
    cloudProjects: List<AgyCloud.CloudProject>,
    onShowCloudProjects: () -> Unit,
    onShowCloudPreview: () -> Unit,
    onShowCloudRunCommand: () -> Unit
) {
    val agent = currentConv?.agent
    val isClaudeChat = agent == AgentKind.CLAUDE
    val isCodexChat = agent == AgentKind.CODEX
    val isAgyChat = !isClaudeChat && agent != AgentKind.OPENCODE && !isCodexChat && agent != AgentKind.LOCAL && agent != AgentKind.DSH
    val claudeStartup by viewModel.claudeBackend.startupStatus.collectAsState()
    val voiceCall by ai.aishaai.data.voice.AgyVoiceCall.state.collectAsState()

    if (isClaudeChat) {
        AnimatedVisibility(
            visible = claudeStartup != null,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            ai.aishaai.ui.claude.ClaudeStartupNotice(claudeStartup ?: "")
        }
        if (messages.isNotEmpty() && !serverRestarting) {
            ai.aishaai.ui.claude.ClaudeStatusBanner(
                state = claudeChatState,
                onSignIn = onShowClaudeLogin,
                onSetup = openClaudeSetup,
                onRestartServer = { ai.aishaai.data.local.LocalServerManager.restartServer(viewModel.getApplication()) },
                onRetry = { viewModel.claudeAccount.refreshStatus() }
            )
        }
        if (!isReadOnlyChat) ai.aishaai.ui.claude.ClaudeControlsStrip(
            viewModel.claudeBackend, viewModel.claudePrefs,
            subagents = chatSubagents,
            onOpenSubagent = onOpenConversation
        )
    }
    if (freeUi.isNativeOpenCodeChat) {
        ai.aishaai.ui.opencode.OpenCodeControlsStrip(viewModel.openCodeBackend)
    }
    if (freeUi.isUsingFreeEngineInAgy && !isReadOnlyChat) {
        ai.aishaai.ui.opencode.OpenCodeControlsStrip(
            viewModel.openCodeBackend,
            accent = ai.aishaai.ui.components.AgyAccent,
            pickerAgent = AgentKind.AGY
        )
    }
    if (isCodexChat) {
        ai.aishaai.ui.codex.CodexControlsStrip(viewModel.codexBackend)
    }
    if (ai.aishaai.ui.local.isLocalChatOnScreen()) {
        ai.aishaai.ui.local.LocalControlsStripOnScreen()
    }
    if (ai.aishaai.ui.dsh.isDshChatOnScreen()) {
        ai.aishaai.ui.dsh.DshControlsStripOnScreen()
    }
    if (isAgyChat && !freeUi.isUsingFreeEngineInAgy && !isReadOnlyChat) {
        AgyControlsStrip(
            viewModel = viewModel,
            isCloud = currentConv?.isCloud == true,
            hubOnline = systemConnectionState.isHubOnline,
            onOpenPermissionSettings = onOpenPermissionSettings,
            onCompact = agyCompact
        )
    }
    if (!isInFloatingWindow) {
        ai.aishaai.ui.teams.TeamMemberStrip(vm = viewModel, chatId = currentConv?.id)
        ai.aishaai.ui.teams.TeamChatMenuDialogs(viewModel)
    }
    if (jarvisEnabled && currentConv != null && (isJarvisTextChat || jarvisConversations.any { it.id == currentConv.id })) {
        val jarvisToolsMissing = remember(messages) {
            messages.lastOrNull { it.role == ai.aishaai.domain.model.MessageRole.ASSISTANT }?.content
                ?.contains(ai.aishaai.data.jarvis.JarvisSkill.MCP_MISSING) == true
        }
        ai.aishaai.ui.jarvis.JarvisCommandStrip(chatId = currentConv.id, onOpenChat = openJarvisLinkedChat, toolsMissing = jarvisToolsMissing)
    }
    ai.aishaai.ui.voice.AgyVoiceCallPill(
        agentWorking = isActivelyRunning && currentConv?.id == voiceCall.conversationId
    )
    if (isAgyChat && currentConv?.isCloud == true) {
        ai.aishaai.ui.cloud.CloudChatStrip(
            projectName = cloudProjects.firstOrNull { it.id == currentConv.cloudProjectId }?.name,
            onProject = onShowCloudProjects,
            onPreview = {
                if (messages.isEmpty()) ai.aishaai.ui.components.AppToastHelper.showToast(
                    L.chat.screen.sendTheCloudAgentAMessage, ai.aishaai.ui.components.ChatToastType.INFO
                ) else onShowCloudPreview()
            },
            onRunCommand = onShowCloudRunCommand
        )
    }
}

@Composable
internal fun ChatComposerInputSection(
    viewModel: ChatViewModel,
    freeUi: ChatFreeEngineUi,
    currentConv: Conversation?,
    enabledModels: List<AiModel>,
    isReadOnlyChat: Boolean,
    systemConnectionState: SystemConnectionState,
    agyNotInstalled: Boolean,
    claudeChatState: ClaudeStatus,
    openCodeState: OpenCodeState,
    codexState: CodexState,
    inputState: TextFieldState,
    activeConversationKey: String,
    activeDraftKey: String,
    needsApiModel: Boolean,
    inputExpanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    focusManager: FocusManager,
    keyboardController: SoftwareKeyboardController?,
    chatInputFocusRequester: FocusRequester,
    isActivelyRunning: Boolean,
    isBackgroundActive: Boolean,
    openChatModelSelector: () -> Unit,
    onOpenThinkingSelector: () -> Unit,
    onShowStopConfirmDialog: () -> Unit,
    onShowAttachmentSelector: () -> Unit,
    onShowAgyContext: () -> Unit,
    onStartVoiceCall: () -> Unit,
    handleCodexCommand: (CodexChatBackend.AppCommand) -> Unit,
    handleClaudeCommand: (ClaudeAppCommand) -> Unit,
    onUserSentMessage: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (isReadOnlyChat) return

    val agent = currentConv?.agent
    val isClaudeChat = agent == AgentKind.CLAUDE
    val isOpenCodeChat = agent == AgentKind.OPENCODE
    val isCodexChat = agent == AgentKind.CODEX
    val isAgyChat = !isClaudeChat && !isOpenCodeChat && !isCodexChat && agent != AgentKind.LOCAL && agent != AgentKind.DSH

    val claudeState by viewModel.claudeAccount.state.collectAsState()
    val thinkingPref by viewModel.thinkingPreference.collectAsState()
    val attachments by viewModel.attachments.collectAsState()
    val isUploadingAttachment by viewModel.isUploadingAttachment.collectAsState()
    val attachmentProgress by viewModel.attachmentProgress.collectAsState()
    val isTranscribingAudio by viewModel.isTranscribingAudio.collectAsState()
    val queuedMessages by viewModel.queuedMessages.collectAsState()
    val voiceCall by ai.aishaai.data.voice.AgyVoiceCall.state.collectAsState()

    ChatInputBar(
        isOnline = if (ai.aishaai.ui.local.isLocalChatOnScreen()) ai.aishaai.ui.local.localStateOnScreen() == ai.aishaai.data.agent.local.LocalState.READY
        else if (ai.aishaai.ui.dsh.isDshChatOnScreen()) !ai.aishaai.ui.dsh.dshStateOnScreen().isBlocking
        else if (isCodexChat) codexState != CodexState.OFFLINE && codexState != CodexState.NOT_INSTALLED && codexState != CodexState.DISABLED && codexState != CodexState.OUTDATED
        else if (isOpenCodeChat || (freeUi.isUsingFreeEngineInAgy && ai.aishaai.data.routing.AishaProviderSync.findDirectModel(freeUi.activeManualOverride) == null)) !openCodeState.isBlocking
        else if (isClaudeChat) !claudeState.isBlocking
        else systemConnectionState.canSend,
        isAuth = if (needsApiModel || ai.aishaai.ui.local.isLocalChatOnScreen() || ai.aishaai.ui.dsh.isDshChatOnScreen()) true
        else if (isCodexChat) codexState != CodexState.SIGNED_OUT
        else if (isOpenCodeChat || freeUi.isUsingFreeEngineInAgy) true
        else if (isClaudeChat) !claudeChatState.needsSignIn
        else systemConnectionState.isAuth,
        needsApiModel = needsApiModel,
        offlineMessage = if (ai.aishaai.ui.local.isLocalChatOnScreen()) L.chat.screen.downloadTheRuntimeAndAModel2
        else if (ai.aishaai.ui.dsh.isDshChatOnScreen()) when (ai.aishaai.ui.dsh.dshStateOnScreen()) {
            ai.aishaai.data.agent.dsh.DshState.NOT_INSTALLED -> L.chat.screen.dshIsNotInstalledOnThe
            ai.aishaai.data.agent.dsh.DshState.DISABLED, ai.aishaai.data.agent.dsh.DshState.OUTDATED -> L.chat.screen.restartTheServerToUseDsh
            else -> L.chat.screen.theServerIsOfflineStartIt
        }
        else if (isCodexChat) when (codexState) {
            CodexState.NOT_INSTALLED -> L.chat.screen.codexIsNotInstalledOnThe
            CodexState.DISABLED, CodexState.OUTDATED -> L.chat.screen.restartTheServerToUseCodex
            else -> L.chat.screen.theServerIsOfflineStartIt
        } else if (isOpenCodeChat || (freeUi.isUsingFreeEngineInAgy && ai.aishaai.data.routing.AishaProviderSync.findDirectModel(freeUi.activeManualOverride) == null)) when (openCodeState) {
            OpenCodeState.NOT_INSTALLED -> L.chat.screen.opencodeIsNotInstalledOnThe
            OpenCodeState.DISABLED, OpenCodeState.OUTDATED -> L.chat.screen.restartTheServerToUseOpencode
            else -> L.chat.screen.theServerIsOfflineStartIt
        } else if (isClaudeChat) when (claudeState) {
            ai.aishaai.data.agent.claude.ClaudeStatus.NOT_INSTALLED -> L.chat.screen.claudeCodeIsNotInstalledSet
            ai.aishaai.data.agent.claude.ClaudeStatus.BRIDGE_OUTDATED -> L.chat.screen.restartTheLocalServerToUse
            else -> L.chat.screen.theLocalServerIsOfflineStart
        } else if (agyNotInstalled) L.chat.screen.antigravityAgyIsNotInstalledInstall
        else L.chat.screen.serverIsOfflineStartTheServer,
        selectedModel = if (isAgyChat && !freeUi.isUsingFreeEngineInAgy && freeUi.activeManualOverride == null &&
            freeUi.currentModel.groupKey.isNotBlank() && freeUi.currentModel.baseName.isNotBlank() &&
            enabledModels.count { it.groupKey == freeUi.currentModel.groupKey } > 1
        ) freeUi.currentModel.copy(displayName = freeUi.currentModel.baseName) else freeUi.currentModel,
        isAutoMode = (isAgyChat || isOpenCodeChat) && freeUi.isSmartAutoActive,
        quota = freeUi.currentQuota,
        thinkingPreference = thinkingPref,
        textFieldState = inputState,
        onPasteUris = ::attachPastedUris,
        onOpenModelSelector = openChatModelSelector,
        onOpenThinkingSelector = {
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
            onOpenThinkingSelector()
        },
        isStreaming = isActivelyRunning,
        isBackgroundActive = isBackgroundActive,
        onSendMessage = { text ->
            if (attachments.isEmpty() && ai.aishaai.ui.dsh.runDshAppCommand(text, openChatModelSelector)) {
                viewModel.clearDraft(activeDraftKey)
                inputState.clearText()
                onExpandedChange(false)
                return@ChatInputBar
            }
            val appCmd = if (isClaudeChat && attachments.isEmpty()) viewModel.claudeBackend.appCommand(text) else null
            val codexCmd = if (isCodexChat && attachments.isEmpty()) viewModel.codexBackend.appCommand(text) else null
            if (codexCmd != null) {
                handleCodexCommand(codexCmd)
                viewModel.clearDraft(activeDraftKey)
                inputState.clearText()
                onExpandedChange(false)
                return@ChatInputBar
            }
            if (needsApiModel && appCmd == null) {
                openChatModelSelector()
                return@ChatInputBar
            }
            if (isAgyChat && attachments.isEmpty() && text.trim().equals("/${ai.aishaai.data.remote.SlashCommandsCache.APP_CONTEXT}", ignoreCase = true) &&
                !ai.aishaai.data.remote.SlashCommandsCache.isHubCommand(ai.aishaai.data.remote.SlashCommandsCache.APP_CONTEXT)
            ) {
                onShowAgyContext()
                viewModel.clearDraft(activeDraftKey)
                inputState.clearText()
                onExpandedChange(false)
                return@ChatInputBar
            }
            val unreadable = if (isClaudeChat) attachments.filter { a ->
                a.isAudio || a.mimeType?.startsWith("audio/") == true || a.mimeType?.startsWith("video/") == true
            } else emptyList()
            if (unreadable.isNotEmpty()) {
                ai.aishaai.ui.components.AppToastHelper.showToast(
                    L.chat.screen.claudeCantReadAudioOrVideo,
                    ai.aishaai.ui.components.ChatToastType.ERROR
                )
                inputState.clearText()
                return@ChatInputBar
            }
            if (appCmd != null) {
                handleClaudeCommand(appCmd)
            } else {
                if (!viewModel.sendMessage(text)) return@ChatInputBar
                onUserSentMessage()
            }
            viewModel.clearDraft(activeDraftKey)
            inputState.clearText()
            onExpandedChange(false)
        },
        onStopStreaming = onShowStopConfirmDialog,
        attachments = attachments,
        isUploadingAttachment = isUploadingAttachment,
        attachmentProgress = attachmentProgress,
        onRemoveAttachment = { viewModel.removeAttachment(it) },
        onAddAttachment = { viewModel.addAttachment(it) },
        onAttachClick = onShowAttachmentSelector,
        isTranscribingAudio = isTranscribingAudio,
        speechManager = if (isClaudeChat) viewModel.claudeVoice else if (isCodexChat || isOpenCodeChat || ai.aishaai.ui.local.isLocalChatOnScreen() || ai.aishaai.ui.dsh.isDshChatOnScreen()) viewModel.codexVoice else viewModel.speechManager,
        voiceNotesAsText = !isAgyChat,
        voiceEnabled = true,
        voiceNotesEnabled = true,
        cascadeId = activeConversationKey,
        focusRequester = chatInputFocusRequester,
        messageQueue = viewModel.messageQueue,
        queuedMessages = queuedMessages,
        onSendQueuedNow = { viewModel.sendQueuedNow(it) },
        onDeleteQueued = { viewModel.deleteQueued(it) },
        onStartVoiceCall = onStartVoiceCall,
        voiceCallActive = voiceCall.active,
        expanded = inputExpanded,
        onExpandedChange = onExpandedChange,
        modifier = modifier
    )
}

@Composable
internal fun ChatModelAndThinkingSheets(
    viewModel: ChatViewModel,
    freeUi: ChatFreeEngineUi,
    currentConv: Conversation?,
    selectedModelId: String,
    enabledModels: List<AiModel>,
    quotas: List<ModelQuota>,
    quotaSummary: QuotaSummaryResponse?,
    isRefreshingModels: Boolean,
    openCodeState: OpenCodeState,
    apiModelsOnly: Boolean,
    isActivelyRunning: Boolean,
    showModelSelector: Boolean,
    onDismissModelSelector: () -> Unit,
    showThinkingSelector: Boolean,
    onDismissThinkingSelector: () -> Unit,
    onOpenCodexSettings: () -> Unit,
    onOpenOpenCodeProviders: () -> Unit,
    onInstallOpenCode: () -> Unit,
    onOpenSmartRoutingSettings: () -> Unit,
    onRestartServer: () -> Unit
) {
    val agent = currentConv?.agent
    val isClaudeChat = agent == AgentKind.CLAUDE
    val isCodexChat = agent == AgentKind.CODEX
    val isAgyChat = !isClaudeChat && agent != AgentKind.OPENCODE && !isCodexChat && agent != AgentKind.LOCAL && agent != AgentKind.DSH
    val thinkingPref by viewModel.thinkingPreference.collectAsState()

    if (isClaudeChat) ai.aishaai.ui.claude.ClaudeProviderSwitchDialog(viewModel.claudeBackend)
    if (showModelSelector && isClaudeChat) {
        ai.aishaai.ui.claude.ClaudeModelSheet(viewModel.claudeBackend, viewModel.claudeAccount, apiModelsOnly = apiModelsOnly) { onDismissModelSelector() }
    } else if (showModelSelector && isCodexChat) {
        ai.aishaai.ui.codex.CodexModelSheet(viewModel.codexBackend, apiModelsOnly = apiModelsOnly, onOpenSettings = onOpenCodexSettings) { onDismissModelSelector() }
    } else if (showModelSelector && ai.aishaai.ui.dsh.isDshChatOnScreen()) {
        ai.aishaai.ui.dsh.DshModelSheetOnScreen { onDismissModelSelector() }
    } else if (showModelSelector && ai.aishaai.ui.local.isLocalChatOnScreen()) {
        ai.aishaai.ui.local.LocalModelSheet(viewModel.localBackend, onOpenSettings = { ai.aishaai.ui.local.openLocalSettings() }) { onDismissModelSelector() }
    } else if (showModelSelector && freeUi.isNativeOpenCodeChat) {
        ai.aishaai.ui.opencode.OpenCodeModelSheet(
            viewModel.openCodeBackend,
            isAutoActive = freeUi.isSmartAutoActive,
            onSelectAuto = { viewModel.setAutoModeForCurrentChat() },
            onSelectModel = { modelId -> viewModel.selectModelFromUnifiedPicker(modelId) },
            onOpenRotationSettings = onOpenSmartRoutingSettings,
            onOpenSettings = onOpenOpenCodeProviders
        ) { onDismissModelSelector() }
    } else if (showModelSelector) {
        ModelSelectorBottomSheet(
            selectedModelId = freeUi.activeManualOverride ?: freeUi.activeContinuationModelId ?: selectedModelId,
            availableModels = if (isAgyChat) enabledModels else freeUi.agyEnabledModels,
            quotas = if (isAgyChat) quotas else freeUi.agyQuotas,
            quotaSummary = quotaSummary,
            isRefreshing = isRefreshingModels,
            isRunning = isActivelyRunning,
            onRefresh = { viewModel.refreshQuotas(force = true, showToastFeedback = true) },
            onSelectModel = { modelId -> viewModel.selectModelFromUnifiedPicker(modelId) },
            isAutoActive = freeUi.isSmartAutoActive,
            onSelectAuto = { viewModel.setAutoModeForCurrentChat() },
            freeFallbackModels = freeUi.openCodeAvailableModels,
            openCodeState = openCodeState,
            onInstallFreeEngine = onInstallOpenCode,
            onRestartServer = onRestartServer,
            onOpenProvidersSettings = onOpenOpenCodeProviders,
            onOpenSmartRoutingSettings = onOpenSmartRoutingSettings,
            onDismiss = onDismissModelSelector
        )
    }

    if (showThinkingSelector) {
        ThinkingSelectorBottomSheet(
            currentPreference = thinkingPref,
            onPreferenceSelected = { pref -> viewModel.setThinkingPreference(pref) },
            onDismiss = onDismissThinkingSelector
        )
    }
}

@Composable
internal fun ChatMessageActionDialogs(
    viewModel: ChatViewModel,
    freeUi: ChatFreeEngineUi,
    currentConv: Conversation?,
    pendingMessageAction: PendingMessageAction?,
    onDismissPendingAction: () -> Unit,
    messageCheckpoints: Map<String, CheckpointSummary>,
    onOpenRestoreSheet: (Pair<ChatMessage, CheckpointSummary>) -> Unit,
    inputState: TextFieldState,
    onUserSentMessage: () -> Unit,
    showStopConfirmDialog: Boolean,
    onDismissStopConfirm: () -> Unit,
    terminatedToolDialogState: Pair<ToolCall, String>?,
    showJarvisModeConfirmation: Boolean,
    onDismissJarvisModeConfirmation: () -> Unit,
    onConfirmJarvisChat: () -> Unit,
    pendingChatLinkUrl: String?,
    onDismissChatLinkUrl: () -> Unit,
    scope: CoroutineScope,
    onNavigateToBrowser: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val currentUriHandler = androidx.compose.ui.platform.LocalUriHandler.current
    val currentOnNavigateToBrowser by rememberUpdatedState(onNavigateToBrowser)
    val agent = currentConv?.agent
    val isClaudeChat = agent == AgentKind.CLAUDE
    val isOpenCodeChat = agent == AgentKind.OPENCODE
    val isCodexChat = agent == AgentKind.CODEX

    if (showJarvisModeConfirmation) {
        AlertDialog(
            onDismissRequest = onDismissJarvisModeConfirmation,
            properties = androidx.compose.ui.window.DialogProperties(dismissOnClickOutside = false),
            title = { Text(L.chat.screen.startJarvisModeTitle) },
            text = { Text(L.chat.screen.startJarvisModeMessage(L.chat.screen.newChat)) },
            confirmButton = {
                TextButton(onClick = {
                    onDismissJarvisModeConfirmation()
                    onConfirmJarvisChat()
                }) { Text(L.common.start) }
            },
            dismissButton = {
                TextButton(onClick = onDismissJarvisModeConfirmation) { Text(L.common.cancel) }
            }
        )
    }

    pendingChatLinkUrl?.let { tappedUrl ->
        ai.aishaai.ui.components.ChatLinkOpenSheet(
            url = tappedUrl,
            onChooseBuiltIn = { rememberChoice ->
                onDismissChatLinkUrl()
                if (rememberChoice) {
                    scope.launch { viewModel.authPreferences.saveChatLinkOpenMode("IN_APP") }
                    ai.aishaai.ui.components.AppToastHelper.showToast(L.chat.linkOpener.savedBuiltIn, ai.aishaai.ui.components.ChatToastType.INFO)
                }
                ai.aishaai.ui.components.openUrlInBuiltInBrowser(context, tappedUrl, currentOnNavigateToBrowser)
            },
            onChooseExternal = { rememberChoice ->
                onDismissChatLinkUrl()
                if (rememberChoice) {
                    scope.launch { viewModel.authPreferences.saveChatLinkOpenMode("EXTERNAL") }
                    ai.aishaai.ui.components.AppToastHelper.showToast(L.chat.linkOpener.savedExternal, ai.aishaai.ui.components.ChatToastType.INFO)
                }
                runCatching { currentUriHandler.openUri(tappedUrl) }.onFailure { e ->
                    android.util.Log.e("ChatScreen", "Failed to open external URI: $tappedUrl", e)
                    ai.aishaai.ui.components.AppToastHelper.showToast(L.chat.linkOpener.couldNotOpenExternal, ai.aishaai.ui.components.ChatToastType.ERROR)
                }
            },
            onDismiss = onDismissChatLinkUrl
        )
    }

    pendingMessageAction?.let { action ->
        AlertDialog(
            onDismissRequest = onDismissPendingAction,
            shape = RoundedCornerShape(16.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = if (action.type == MessageActionType.EDIT) L.chat.screen.editMessage else L.chat.screen.regenerateResponse,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            },
            text = {
                Column {
                    Text(
                        text = when {
                            ai.aishaai.ui.dsh.dshChatOnScreenNow() && action.type != MessageActionType.EDIT ->
                                L.chat.screen.theSameQuestionIsSentAgain
                            (isClaudeChat || isOpenCodeChat || isCodexChat) && action.type == MessageActionType.EDIT ->
                                L.chat.screen.thisChatGoesBackToRight
                            isClaudeChat || isOpenCodeChat || isCodexChat ->
                                L.chat.screen.thisChatGoesBackToRight2(
                                    if (freeUi.isNativeOpenCodeChat) "OpenCode"
                                    else if (freeUi.isAgyThreadChat) "Antigravity"
                                    else if (isCodexChat) L.chat.screen.codex
                                    else L.chat.screen.claude
                                )
                            action.type == MessageActionType.EDIT -> L.chat.screen.editingThisMessageWillDeleteThe
                            else -> L.chat.screen.retryingWillDeleteTheCurrentResponse
                        },
                        fontSize = 14.5.sp,
                        lineHeight = 21.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                    )
                    val cp = messageCheckpoints[action.message.id]
                    if (action.type == MessageActionType.EDIT && cp != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .padding(top = 12.dp)
                                .a11yMinTouchTarget(LocalTalkBackOn.current)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(role = Role.Button) {
                                    onOpenRestoreSheet(action.message to cp)
                                    onDismissPendingAction()
                                }
                                .padding(horizontal = 6.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Outlined.History, null, tint = ai.aishaai.theme.AppColors.info, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(L.chat.screen.putFilesBackTooUseThis, fontSize = 13.5.sp, color = ai.aishaai.theme.AppColors.info)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val target = action.message
                        if ((isClaudeChat || isOpenCodeChat || isCodexChat) && action.type == MessageActionType.EDIT) {
                            viewModel.editClaudeMessage(target, restoreCode = false) { restoredText ->
                                inputState.setTextAndPlaceCursorAtEnd(restoredText)
                            }
                        } else if (action.type == MessageActionType.EDIT) {
                            viewModel.revertAndEditLastUserMessage(target) { restoredText ->
                                inputState.setTextAndPlaceCursorAtEnd(restoredText)
                            }
                        } else {
                            viewModel.retryMessage(target.id)
                            onUserSentMessage()
                        }
                        onDismissPendingAction()
                    }
                ) {
                    Text(
                        text = when {
                            (isClaudeChat || isOpenCodeChat || isCodexChat) && action.type == MessageActionType.EDIT -> L.common.edit
                            action.type == MessageActionType.EDIT -> L.chat.screen.editDelete
                            else -> L.chat.screen.regenerate
                        },
                        color = ClaudeTerracotta,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissPendingAction) {
                    Text(text = L.common.cancel, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                }
            }
        )
    }

    if (showStopConfirmDialog) {
        AlertDialog(
            onDismissRequest = onDismissStopConfirm,
            shape = RoundedCornerShape(16.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Cancel, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = L.chat.screen.stopGeneration, fontWeight = FontWeight.Bold, fontSize = 17.5.sp)
                }
            },
            text = {
                Text(text = L.chat.screen.doYouWantToStopThe, fontSize = 14.sp, lineHeight = 20.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f))
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDismissStopConfirm()
                        viewModel.stopStreaming()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(text = L.chat.screen.stopOutput, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onError)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissStopConfirm) {
                    Text(text = L.common.cancel, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                }
            }
        )
    }

    terminatedToolDialogState?.let { (toolCall, msgId) ->
        var userFeedback by remember(toolCall.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { viewModel.dismissTerminatedToolDialog() },
            shape = RoundedCornerShape(16.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Cancel, contentDescription = null, tint = ai.aishaai.theme.AppColors.danger, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = L.chat.screen.commandTerminated, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                }
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(text = L.chat.screen.youStoppedTheRunningCommand, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(shape = RoundedCornerShape(8.dp), color = ai.aishaai.theme.AppColors.terminalBg, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "$ ${toolCall.command}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ClaudeTerracotta,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(text = L.chat.screen.explainWhyOrGiveNewInstructions, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = userFeedback,
                        onValueChange = { userFeedback = it },
                        placeholder = { Text(L.chat.screen.eGItWasTakingToo, fontSize = 12.5.sp) },
                        textStyle = TextStyle(fontSize = 13.sp),
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3,
                        shape = RoundedCornerShape(8.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.proceedAfterTermination(toolCall, msgId, userFeedback) },
                    colors = ButtonDefaults.buttonColors(containerColor = ClaudeTerracotta),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(text = L.chat.screen.sendToAiProceed, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissTerminatedToolDialog() }) {
                    Text(text = L.chat.screen.stopTurnHere, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f), fontSize = 12.5.sp)
                }
            }
        )
    }
}

@Composable
internal fun ChatWorkspaceAndPreviewDialogs(
    viewModel: ChatViewModel,
    scope: CoroutineScope,
    currentConv: Conversation?,
    conversations: List<Conversation>,
    messages: List<ChatMessage>,
    usedProjects: List<ProjectItem>,
    cloudProjects: List<AgyCloud.CloudProject>,
    cloudEnabled: Boolean,
    isAgyChat: Boolean,
    isInFloatingWindow: Boolean,
    showTerminalInspector: Boolean,
    onDismissTerminalInspector: () -> Unit,
    showLocalTerminalDialog: Boolean,
    onDismissLocalTerminal: () -> Unit,
    onOpenTerminalSettings: () -> Unit,
    showLocalServerOutputDialog: Boolean,
    onDismissLocalServerOutput: () -> Unit,
    showLocalToolsInstallDialog: Boolean,
    onDismissLocalToolsInstall: () -> Unit,
    onNavigateToTerminal: () -> Unit,
    onNavigateToIde: () -> Unit,
    showRawPayloadDialog: String?,
    onDismissRawPayload: () -> Unit,
    showAttachmentSelector: Boolean,
    onDismissAttachmentSelector: () -> Unit,
    onPickImage: () -> Unit,
    onTakePhoto: () -> Unit,
    onPickFile: () -> Unit,
    showAttachFromFiles: Boolean,
    onShowAttachFromFiles: (Boolean) -> Unit,
    showChatTelemetryDialog: Boolean,
    onDismissChatTelemetry: () -> Unit,
    activeMarkdownDoc: Pair<String, String>?,
    onSetActiveMarkdownDoc: (Pair<String, String>?) -> Unit,
    incomingMarkdownPreview: Pair<String, String>?,
    sharedConversationPreview: ai.aishaai.ui.components.SharedConversationData?,
    isSharedConversationLoading: Boolean,
    fileLinkOpener: FileLinkOpener,
    activeFileDetailsPath: String?,
    onSetActiveFileDetailsPath: (String?) -> Unit,
    showProjectPickerDialog: Boolean,
    onDismissProjectPicker: () -> Unit,
    onShowCloudCreate: () -> Unit,
    onShowCloudProjects: () -> Unit,
    showGitCloneDialog: Boolean,
    onShowGitClone: (Boolean) -> Unit,
    showWorkspaceFolderBrowserDialog: Boolean,
    onShowWorkspaceBrowser: (Boolean) -> Unit
) {
    if (showTerminalInspector) {
        TerminalInspectorDialog(authPreferences = viewModel.authPreferences, onDismiss = onDismissTerminalInspector)
    }
    if (showLocalTerminalDialog) {
        if (isInFloatingWindow) {
            Surface(modifier = Modifier.fillMaxSize().zIndex(100f), color = MaterialTheme.colorScheme.background) {
                LocalTerminalContent(onClose = onDismissLocalTerminal, onOpenSettings = onOpenTerminalSettings)
            }
        } else {
            LocalTerminalDialog(onDismiss = onDismissLocalTerminal, onOpenSettings = onOpenTerminalSettings)
        }
    }
    if (showLocalServerOutputDialog) {
        ai.aishaai.ui.components.LocalServerOutputDialog(onDismiss = onDismissLocalServerOutput)
    }
    if (showLocalToolsInstallDialog) {
        LocalToolsInstallDialog(authPreferences = viewModel.authPreferences, onOpenTerminal = onNavigateToTerminal, onDismiss = onDismissLocalToolsInstall)
    }
    if (showRawPayloadDialog != null) {
        RawPayloadDialog(payloadJson = showRawPayloadDialog, onDismiss = onDismissRawPayload)
    }
    if (showAttachmentSelector) {
        AttachmentSelectorBottomSheet(
            onPickImage = onPickImage,
            onTakePhoto = onTakePhoto,
            onPickFile = onPickFile,
            onPickFromFiles = { onShowAttachFromFiles(true) },
            onDismiss = onDismissAttachmentSelector
        )
    }
    if (showAttachFromFiles) {
        ai.aishaai.ui.files.FileExplorerDialog(
            stateKey = "chat_attach",
            title = L.chat.screen.attachFiles,
            onPickFiles = { picked ->
                onShowAttachFromFiles(false)
                viewModel.addExplorerFiles(picked)
            },
            pickFilesLabel = L.chat.screen.attach,
            showClipboard = false,
            onDismiss = { onShowAttachFromFiles(false) }
        )
    }
    if (showChatTelemetryDialog) {
        ChatTelemetryDialog(conversation = currentConv, messages = messages, onDismiss = onDismissChatTelemetry)
    }
    activeMarkdownDoc?.let { (docPath, docContent) ->
        MarkdownDocViewerModal(
            filePath = docPath,
            content = docContent,
            onDismiss = { onSetActiveMarkdownDoc(null) },
            onOpenInIde = { path ->
                onSetActiveMarkdownDoc(null)
                scope.launch {
                    val content = try { File(path).readText() } catch (_: Exception) { docContent }
                    IdeDaemonManager.openOrSelectTab(path, File(path).name, content)
                    onNavigateToIde()
                }
            }
        )
    }
    incomingMarkdownPreview?.let { (docPath, docContent) ->
        MarkdownDocViewerModal(
            filePath = docPath,
            content = docContent,
            onDismiss = { viewModel.dismissIncomingMarkdownPreview() },
            onOpenInIde = { path ->
                viewModel.dismissIncomingMarkdownPreview()
                scope.launch {
                    val content = try { File(path).readText() } catch (_: Exception) { docContent }
                    IdeDaemonManager.openOrSelectTab(path, File(path).name, content)
                    onNavigateToIde()
                }
            }
        )
    }
    sharedConversationPreview?.let { previewData ->
        SharedChatViewerModal(data = previewData, onDismiss = { viewModel.dismissSharedConversation() })
    }
    if (isSharedConversationLoading) {
        SharedChatLoadingDialog(onCancel = { viewModel.cancelSharedConversationLoading() })
    }
    ai.aishaai.ui.files.FileLinkOpenerHost(fileLinkOpener)
    activeFileDetailsPath?.let { path ->
        FileDetailsDialog(
            filePath = path,
            onDismiss = { onSetActiveFileDetailsPath(null) },
            onOpenInIde = { filePath ->
                onSetActiveFileDetailsPath(null)
                fileLinkOpener.open(filePath)
            },
            onOpenWith = { filePath ->
                onSetActiveFileDetailsPath(null)
                fileLinkOpener.openWith(filePath)
            },
            onOpenMarkdownViewer = { filePath ->
                onSetActiveFileDetailsPath(null)
                scope.launch {
                    val content = try { File(filePath).readText() } catch (_: Exception) { IdeApiClient.readFile(filePath) ?: "" }
                    onSetActiveMarkdownDoc(filePath to content)
                }
            }
        )
    }
    if (showProjectPickerDialog) {
        val currentConvPath = currentConv?.workspaceUri?.let { ai.aishaai.data.remote.HostFileUri.toPath(it) }?.trimEnd('/') ?: ""
        val activeProj = if (currentConvPath.isNotBlank()) {
            usedProjects.find { ai.aishaai.data.remote.HostFileUri.sameFolder(it.path, currentConvPath) }
                ?: ProjectItem(ai.aishaai.data.remote.HostFileUri.name(currentConvPath), currentConvPath)
        } else null
        val cloudSelectedId by AgyCloud.selectedProjectId.collectAsState()
        val cloudError by AgyCloud.error.collectAsState()
        val chatCloudId = if (isAgyChat) currentConv?.cloudProjectId ?: cloudSelectedId else null
        val cloudPickerSection: (LazyListScope.() -> Unit)? = if (!isAgyChat || !cloudEnabled) null else fun LazyListScope.() {
            cloudProjectsSection(
                projects = cloudProjects,
                selectedId = chatCloudId,
                error = cloudError,
                onSelect = { id ->
                    viewModel.agyBackend.setNewChatCloudProject(id)
                    onDismissProjectPicker()
                },
                onCreate = { onDismissProjectPicker(); onShowCloudCreate() },
                onManage = { onDismissProjectPicker(); onShowCloudProjects() }
            )
        }
        ProjectPickerDialog(
            projects = usedProjects,
            activeProject = if (chatCloudId != null) null else activeProj,
            onSelectProject = { proj ->
                if (isAgyChat) viewModel.agyBackend.setNewChatCloudProject(null)
                IdeDaemonManager.setActiveProject(proj)
                viewModel.onProjectChanged(proj?.path ?: "")
                onDismissProjectPicker()
            },
            cloudSection = cloudPickerSection,
            cloudSelected = chatCloudId != null,
            onBrowseFolder = {
                onDismissProjectPicker()
                onShowWorkspaceBrowser(true)
            },
            onCloneRepo = {
                onDismissProjectPicker()
                onShowGitClone(true)
            },
            onRefresh = { scope.launch { IdeDaemonManager.loadProjects(conversations) } },
            onDismiss = onDismissProjectPicker
        )
    }
    if (showGitCloneDialog) {
        ai.aishaai.ui.components.GitCloneDialog(
            onCloned = { clonedProj ->
                onShowGitClone(false)
                IdeDaemonManager.setActiveProject(clonedProj)
                viewModel.onProjectChanged(clonedProj.path)
            },
            onDismiss = { onShowGitClone(false) }
        )
    }
    if (showWorkspaceFolderBrowserDialog) {
        ai.aishaai.ui.files.FileExplorerDialog(
            stateKey = "chat_workspace",
            title = L.chat.screen.chooseTheChatsProjectFolder,
            confirmLabel = L.chat.screen.useThisFolder,
            onConfirmFolder = { folder ->
                onShowWorkspaceBrowser(false)
                val selectedProj = ProjectItem(File(folder).name.ifBlank { folder }, folder)
                IdeDaemonManager.setActiveProject(selectedProj)
                viewModel.onProjectChanged(selectedProj.path)
            },
            onOpenedInIde = {
                onShowWorkspaceBrowser(false)
                onNavigateToIde()
            },
            onProjectCreated = { created ->
                onShowWorkspaceBrowser(false)
                IdeDaemonManager.setActiveProject(created)
                viewModel.onProjectChanged(created.path)
            },
            onDismiss = { onShowWorkspaceBrowser(false) }
        )
    }
}

@Composable
internal fun BoxScope.ChatFloatingOverlays(
    showArtifactsDrawer: Boolean,
    onCloseArtifactsDrawer: () -> Unit,
    artifacts: List<ArtifactSnapshot>,
    currentToast: ChatToast?,
    onDismissToast: () -> Unit,
    snackbarHostState: SnackbarHostState,
    showNetworkInspectorDialog: Boolean,
    onDismissNetworkInspector: () -> Unit,
    pcConnectEnabled: Boolean,
    showPcSheet: Boolean,
    onDismissPcSheet: () -> Unit,
    onManagePc: () -> Unit,
    showThemePanel: Boolean,
    themeMode: String,
    onSetThemeMode: (String) -> Unit,
    onCloseThemePanel: () -> Unit
) {
    AnimatedVisibility(
        visible = showArtifactsDrawer,
        enter = fadeIn(animationSpec = tween(220)),
        exit = fadeOut(animationSpec = tween(200)),
        modifier = Modifier.fillMaxSize().zIndex(90000f)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f))
                .pointerInput(Unit) { detectTapGestures(onTap = { onCloseArtifactsDrawer() }) }
                .semantics {
                    contentDescription = L.common.close
                    onClick(label = L.common.close) { onCloseArtifactsDrawer(); true }
                }
        ) {
            AnimatedVisibility(
                visible = showArtifactsDrawer,
                enter = slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(260, easing = FastOutSlowInEasing)),
                exit = slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(220, easing = FastOutSlowInEasing)),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .fillMaxWidth(0.85f)
                    .pointerInput(Unit) { detectTapGestures(onTap = {}) }
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface, shadowElevation = 16.dp) {
                    ArtifactsDrawerContent(artifacts = artifacts, onClose = onCloseArtifactsDrawer)
                }
            }
        }
    }

    AnimatedVisibility(
        visible = currentToast != null,
        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
        modifier = Modifier.align(Alignment.BottomCenter).zIndex(99999f)
    ) {
        currentToast?.let { toast ->
            ChatToastBanner(
                toast = toast,
                onDismiss = onDismissToast,
                modifier = Modifier
                    .navigationBarsPadding()
                    .windowInsetsPadding(WindowInsets.imeAnimationTarget)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            )
        }
    }

    SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .navigationBarsPadding()
            .windowInsetsPadding(WindowInsets.imeAnimationTarget)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .zIndex(99999f)
    ) { data ->
        Snackbar(
            snackbarData = data,
            shape = RoundedCornerShape(12.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = MaterialTheme.colorScheme.onSurface,
            actionColor = ClaudeTerracotta,
            actionContentColor = ClaudeTerracotta,
            dismissActionContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    if (showNetworkInspectorDialog) {
        ai.aishaai.ui.components.NetworkInspectorDialog(onDismiss = onDismissNetworkInspector)
    }
    if (pcConnectEnabled) ai.aishaai.ui.pc.PcUnreachablePrompt()
    if (showPcSheet) {
        ai.aishaai.ui.pc.PcQuickSheet(onDismiss = onDismissPcSheet, onManage = onManagePc)
    }
    if (showThemePanel) {
        ai.aishaai.ui.settings.ThemeQuickPanel(
            themeMode = themeMode,
            onSetThemeMode = onSetThemeMode,
            onClose = onCloseThemePanel,
            modifier = Modifier.align(Alignment.BottomCenter).zIndex(9999f)
        )
    }
}
