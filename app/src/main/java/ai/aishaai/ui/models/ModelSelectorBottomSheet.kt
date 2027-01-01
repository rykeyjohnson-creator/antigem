package ai.aishaai.ui.models

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.ImageNotSupported
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.aishaai.domain.model.AgentKind
import ai.aishaai.domain.model.AgyQuotaGroups
import ai.aishaai.domain.model.AiModel
import ai.aishaai.domain.model.ModelFamily
import ai.aishaai.domain.model.ModelGroupPrefs
import ai.aishaai.domain.model.ModelQuota
import ai.aishaai.domain.model.QuotaAgent
import ai.aishaai.domain.model.QuotaGroup
import ai.aishaai.domain.model.QuotaSummaryResponse
import ai.aishaai.theme.QuotaAmber
import ai.aishaai.theme.QuotaGreen
import ai.aishaai.theme.QuotaRed
import ai.aishaai.ui.agents.AgentSheetHeader
import ai.aishaai.ui.components.AgyAccent
import ai.aishaai.ui.components.ClaudeAccent
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import ai.aishaai.i18n.L

/**
 * Antigravity's model picker, laid out like Claude Code's and OpenCode's: one section per quota group with its
 * 5h / 7d share left on top, then its models, each with a Low / Medium / High selector. The pencil turns on group
 * editing, where any model can be moved to another group (kept on this device, wins over the automatic match).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ModelSelectorBottomSheet(
    selectedModelId: String,
    availableModels: List<AiModel>,
    @Suppress("UNUSED_PARAMETER") quotas: List<ModelQuota>,
    quotaSummary: QuotaSummaryResponse? = null,
    isRefreshing: Boolean = false,
    isRunning: Boolean = false,
    onRefresh: () -> Unit = {},
    onSelectModel: (String) -> Unit,
    isAutoActive: Boolean = false,
    onSelectAuto: (() -> Unit)? = null,
    freeFallbackModels: List<AiModel> = emptyList(),
    openCodeState: ai.aishaai.data.agent.opencode.OpenCodeState = ai.aishaai.data.agent.opencode.OpenCodeState.READY,
    onInstallFreeEngine: (() -> Unit)? = null,
    onRestartServer: (() -> Unit)? = null,
    onOpenProvidersSettings: (() -> Unit)? = null,
    onOpenSmartRoutingSettings: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    remember { ModelGroupPrefs.init(context) }
    val overrides by ModelGroupPrefs.overrides(QuotaAgent.AGY).collectAsState()
    val pillWindow by ModelGroupPrefs.pillWindow(QuotaAgent.AGY).collectAsState()
    var editing by remember { mutableStateOf(false) }
    var fallbackQuery by remember { mutableStateOf("") }

    val groups = remember(quotaSummary) { AgyQuotaGroups.groups(quotaSummary) }
    val families = remember(availableModels) { groupModelsByBaseName(availableModels) }
    val filteredFallbacks = remember(freeFallbackModels, fallbackQuery) {
        freeFallbackModels.filter { m ->
            ai.aishaai.data.routing.SmartRoutingPreferences.isModelChatAndToolCapable(m) &&
                (fallbackQuery.isBlank() || m.displayName.contains(fallbackQuery, true) || m.id.contains(fallbackQuery, true) || m.baseName.contains(fallbackQuery, true))
        }.sortedWith(
            compareBy<AiModel>(
                { it.isFree != true },
                { !ai.aishaai.data.routing.SmartRoutingPreferences.isOpenRouterModel(it) },
                { it.displayName.lowercase() }
            )
        )
    }
    // the open chat's thinking level ("high"): picking another model keeps it when that model has it
    val currentLevel = remember(availableModels, selectedModelId) {
        availableModels.firstOrNull { it.id == selectedModelId }?.let { m -> m.levelKey.ifBlank { m.tier.orEmpty() } }.orEmpty()
    }
    val sections = remember(groups, families, overrides) {
        if (groups.isEmpty()) {
            listOf(AgySection(null, families))
        } else {
            val byGroup = families.groupBy { AgyQuotaGroups.groupOf(it.variants.first().model, groups, overrides)?.id }
            groups.mapNotNull { g -> byGroup[g.id]?.let { AgySection(g, it) } } +
                listOfNotNull(byGroup[null]?.let { AgySection(null, it) })
        }
    }
    // the status bar's height, read once: it does not change while the sheet moves
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    // opens at half height like the Claude Code picker; swipe up (or scroll the list) for the full list.
    // Full height while TalkBack is on (a half-open sheet needs a two-finger drag there).
    val sheetState = ai.aishaai.ui.components.rememberSheetStateFullUnderTalkBack()
    val scope = rememberCoroutineScope()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        tonalElevation = 0.dp,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        // The default top inset grows as the sheet's edge enters the status bar, which makes the sheet taller and so
        // moves its resting point: a fast fling then bounced it up and down without end. Instead the sheet's height
        // never depends on its position: no top inset, and at most the height that ends right below the status bar.
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
    ) {
      // Back closes the picker in one press. Pulled up to full height, Material3 would first drop it to half height,
      // so it took two presses; at half height its own handler already closes it (with the back-gesture animation).
      BackHandler(enabled = sheetState.currentValue == SheetValue.Expanded) {
          scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
      }
      BoxWithConstraints(Modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth()
                .heightIn(max = (maxHeight - statusBarTop).coerceAtLeast(0.dp))
                .padding(horizontal = 18.dp)
                .padding(bottom = 16.dp)
                .navigationBarsPadding()
        ) {
            AgentSheetHeader(
                AgentKind.AGY,
                title = L.common.selectModel,
                detail = if (availableModels.isNotEmpty()) "${availableModels.size} models" else L.models.modelSelectorBottom.noModelsLoaded,
                refreshing = isRefreshing,
                onRefresh = onRefresh,
                actions = if (groups.size > 1) ({ EditGroupsAction(editing, AgyAccent) { editing = !editing } }) else null
            )
            when {
                editing -> EditGroupsBanner(AgyAccent) { editing = false }
                groups.any { it.fiveHour != null } ->
                    PillWindowRow(pillWindow, AgyAccent) { ModelGroupPrefs.setPillWindow(QuotaAgent.AGY, it) }
            }

            if (availableModels.isEmpty() && filteredFallbacks.isEmpty()) {
                NoModelsCard()
            } else {
                // the list takes the room left under the header, so the sheet only grows to its cap and then scrolls
                LazyColumn(
                    Modifier.fillMaxWidth().weight(1f, fill = false),
                    contentPadding = PaddingValues(bottom = 8.dp)
                ) {
                    if (onSelectAuto != null && !editing) {
                        item(key = "smart_auto_card") {
                            SmartAutoModeCard(
                                active = isAutoActive,
                                onClick = {
                                    onSelectAuto()
                                    onDismiss()
                                }
                            )
                        }
                    }
                    if (availableModels.isEmpty()) {
                        item(key = "no_agy_models") { NoModelsCard() }
                    }
                    sections.forEach { section ->
                        val accent = section.group?.let(::agyGroupColor) ?: AgyAccent
                        item(key = "h_${section.group?.id ?: "_none"}") {
                            QuotaGroupHeader(
                                title = section.group?.title ?: L.common.models,
                                accent = accent,
                                count = section.families.size,
                                windows = section.group?.headerWindows.orEmpty(),
                                modifier = Modifier.animateItem()
                            )
                        }
                        items(section.families, key = { "m_${it.baseId}" }) { family ->
                            val key = AgyQuotaGroups.modelKey(family.variants.first().model)
                            AgyModelCard(
                                family = family,
                                selectedModelId = if (isAutoActive) "" else selectedModelId,
                                currentLevel = currentLevel,
                                accent = accent,
                                editing = editing,
                                groupControl = if (editing) {
                                    {
                                        GroupMoveButton(
                                            current = section.group,
                                            automatic = AgyQuotaGroups.autoGroup(family.variants.first().model, groups),
                                            isMoved = overrides[key] != null && groups.any { it.id == overrides[key] },
                                            groups = groups,
                                            accent = accent,
                                            onPick = { ModelGroupPrefs.setGroup(QuotaAgent.AGY, key, it) }
                                        )
                                    }
                                } else null,
                                onSelect = { id ->
                                    if (isRunning) {
                                        android.widget.Toast.makeText(
                                            context,
                                            "Wait for the reply to finish or stop it to switch models",
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                    } else {
                                        onSelectModel(id)
                                        onDismiss()
                                    }
                                },
                                modifier = Modifier.padding(vertical = 3.dp).animateItem()
                            )
                        }
                    }

                    val directFreeModels = ai.aishaai.data.routing.AishaProviderSync.directModels().map { d ->
                        AiModel(id = d.modelId, displayName = d.displayName, family = ModelFamily.OTHER, isFree = d.isFree)
                    }
                    if (!editing && (directFreeModels.isNotEmpty() || freeFallbackModels.isNotEmpty() || openCodeState != ai.aishaai.data.agent.opencode.OpenCodeState.READY || onOpenProvidersSettings != null)) {
                        item(key = "h_free_openrouter") {
                            Spacer(Modifier.height(10.dp))
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "ANTIGRAVITY DIRECT FREE & API MODELS",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                                    modifier = Modifier.weight(1f)
                                )
                                val totalCount = directFreeModels.size + filteredFallbacks.size
                                if (totalCount > 0) {
                                    Text(
                                        "$totalCount models",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                    )
                                }
                            }
                        }

                        items(directFreeModels, key = { "direct_${it.id}" }) { m ->
                            val selected = m.id == currentModel.id
                            ModelOptionCard(
                                model = m,
                                quota = null,
                                isSelected = selected,
                                isDefault = false,
                                isEnabled = true,
                                isEditing = false,
                                canToggleDefault = false,
                                onToggleEnabled = {},
                                onSetDefault = {},
                                onClick = {
                                    if (isGenerating) {
                                        android.widget.Toast.makeText(
                                            context,
                                            "Wait for the reply to finish or stop it to switch models",
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                    } else {
                                        onSelectModel(m.id)
                                        onDismiss()
                                    }
                                },
                                modifier = Modifier.padding(vertical = 3.dp).animateItem()
                            )
                        }

                        if (openCodeState == ai.aishaai.data.agent.opencode.OpenCodeState.NOT_INSTALLED && onInstallFreeEngine != null) {
                            item(key = "install_free_engine_card") {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = ai.aishaai.theme.AppColors.card,
                                    border = BorderStroke(1.dp, AgyAccent.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                ) {
                                    Column(Modifier.padding(14.dp)) {
                                        Text(
                                            "Antigravity Free Coding Engine Install Karein",
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.5.sp
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            "Free coding models aur OpenRouter models ko seedhe Antigravity chats me chalane ke liye runtime install karein.",
                                            fontSize = 12.sp,
                                            lineHeight = 16.sp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                                        )
                                        Spacer(Modifier.height(10.dp))
                                        Button(
                                            onClick = { onDismiss(); onInstallFreeEngine() },
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = AgyAccent, contentColor = Color.White),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("Install Free Coding Engine")
                                        }
                                    }
                                }
                            }
                        } else if ((openCodeState == ai.aishaai.data.agent.opencode.OpenCodeState.DISABLED || openCodeState == ai.aishaai.data.agent.opencode.OpenCodeState.OUTDATED) && onRestartServer != null) {
                            item(key = "restart_free_engine_card") {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = ai.aishaai.theme.AppColors.card,
                                    border = BorderStroke(1.dp, AgyAccent.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                ) {
                                    Column(Modifier.padding(14.dp)) {
                                        Text(
                                            "Free Models Load Karne Ke Liye Server Restart Karein",
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.5.sp
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            "Ek baar local server restart karne par Antigravity chats me sabhi free coding models ready ho jayenge.",
                                            fontSize = 12.sp,
                                            lineHeight = 16.sp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                                        )
                                        Spacer(Modifier.height(10.dp))
                                        Button(
                                            onClick = { onDismiss(); onRestartServer() },
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = AgyAccent, contentColor = Color.White),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("Restart Local Server")
                                        }
                                    }
                                }
                            }
                        } else {
                            if (freeFallbackModels.size > 6) {
                                item(key = "fallback_search") {
                                    OutlinedTextField(
                                        value = fallbackQuery,
                                        onValueChange = { fallbackQuery = it },
                                        singleLine = true,
                                        leadingIcon = { Icon(Icons.Outlined.Search, null, Modifier.size(18.dp)) },
                                        placeholder = { Text("Search OpenRouter / free coding models", fontSize = 13.sp) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                    )
                                }
                            }
                            if (filteredFallbacks.isEmpty()) {
                                item(key = "no_fallback_models") {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = ai.aishaai.theme.AppColors.card,
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                    ) {
                                        Column(Modifier.padding(14.dp)) {
                                            Text(
                                                if (openCodeState == ai.aishaai.data.agent.opencode.OpenCodeState.CHECKING)
                                                    "Free coding models load ho rahe hain..."
                                                else
                                                    "Koi chat+tool coding model load nahi hua",
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 13.sp
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                "OpenRouter API key ya providers jodne ke liye neeche OpenRouter Key button dabayein.",
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                            )
                                        }
                                    }
                                }
                            } else {
                                items(filteredFallbacks, key = { "fb_${it.id}" }) { m ->
                                    val active = !isAutoActive && m.id == selectedModelId
                                    FallbackCodingModelCard(
                                        model = m,
                                        active = active,
                                        onClick = {
                                            onSelectModel(m.id)
                                            onDismiss()
                                        },
                                        modifier = Modifier.padding(vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (!editing && (onOpenProvidersSettings != null || onOpenSmartRoutingSettings != null)) {
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    onOpenProvidersSettings?.let { openProv ->
                        OutlinedButton(
                            onClick = { onDismiss(); openProv() },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Settings, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("OpenRouter Key", maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp)
                        }
                    }
                    onOpenSmartRoutingSettings?.let { openSmart ->
                        OutlinedButton(
                            onClick = { onDismiss(); openSmart() },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Tune, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Rotation & Auto", maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
      }
    }
}

private data class AgySection(val group: QuotaGroup?, val families: List<SubGroupedModel>)

private fun agyGroupColor(g: QuotaGroup): Color = when {
    g.id == "argon" || g.title.contains("argon", ignoreCase = true) -> Color(0xFF9B6BDF)
    g.id == "claude_gpt" || g.title.contains("claude", ignoreCase = true) || g.title.contains("gpt", ignoreCase = true) -> ClaudeAccent
    g.id == "gemini" || g.title.contains("gemini", ignoreCase = true) -> AgyAccent
    else -> Color(0xFF14B8A6)
}

@Composable
private fun SmartAutoModeCard(active: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (active) AgyAccent.copy(alpha = 0.12f) else ai.aishaai.theme.AppColors.card,
        border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) AgyAccent else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)),
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 6.dp)
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.AutoAwesome, null, tint = AgyAccent, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("Auto (Smart Credit Saver)", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Light → Free · Heavy → Antigravity · Quota khatam hone par auto-fallback",
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                )
            }
            if (active) {
                Spacer(Modifier.width(8.dp))
                ActiveModelBadge(AgyAccent)
            }
        }
    }
}

@Composable
private fun FallbackCodingModelCard(
    model: AiModel,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = ai.aishaai.theme.AppColors.card,
        border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) AgyAccent.copy(alpha = 0.75f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 11.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        model.displayName,
                        fontSize = 14.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        model.description.ifBlank { model.id },
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (active) {
                    Spacer(Modifier.width(8.dp))
                    ActiveModelBadge(AgyAccent)
                }
            }
            Spacer(Modifier.height(6.dp))
            ModelCapabilityBadges(model)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ModelCapabilityBadges(model: AiModel) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        val isFree = model.isFree == true
        val priceLabel = if (isFree) "Free" else if (model.isFree == false) "Paid" else "Standard"
        val priceColor = if (isFree) QuotaGreen else QuotaAmber
        Surface(shape = RoundedCornerShape(6.dp), color = priceColor.copy(alpha = 0.14f)) {
            Text(
                text = priceLabel,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = priceColor,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
            )
        }
        val imgSupported = model.supportsImages == true
        val imgLabel = if (imgSupported) "Images: Yes" else "Images: No"
        val imgColor = if (imgSupported) AgyAccent else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
        Surface(shape = RoundedCornerShape(6.dp), color = imgColor.copy(alpha = if (imgSupported) 0.14f else 0.08f)) {
            Row(Modifier.padding(horizontal = 7.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (imgSupported) Icons.Outlined.Image else Icons.Outlined.ImageNotSupported,
                    contentDescription = null,
                    tint = imgColor,
                    modifier = Modifier.size(11.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(text = imgLabel, fontSize = 10.5.sp, fontWeight = FontWeight.Medium, color = imgColor)
            }
        }
    }
}

@Composable
private fun NoModelsCard() {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ai.aishaai.theme.AppColors.card,
        modifier = Modifier.fillMaxWidth().padding(top = 14.dp)
    ) {
        Column(Modifier.padding(18.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(L.models.modelSelectorBottom.noModelsLoaded2, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Spacer(Modifier.height(2.dp))
            Text(
                L.models.modelSelectorBottom.connectYourGoogleAccountInSettings,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        }
    }
}

/**
 * One model as a card, styled like the Claude Code picker's rows. Its thinking levels are listed; the level itself is
 * picked with the chat's Thinking chip.
 */
@Composable
private fun AgyModelCard(
    family: SubGroupedModel,
    selectedModelId: String,
    currentLevel: String,
    accent: Color,
    editing: Boolean,
    groupControl: (@Composable () -> Unit)?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val variants = remember(family) { family.variants.sortedBy { tierRank(it.tierLabel) } }
    val active = variants.firstOrNull { it.model.id == selectedModelId }
    val isActive = active != null
    val borderColor by animateColorAsState(
        if (isActive) accent.copy(alpha = 0.75f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f),
        label = "model_card_border"
    )
    Surface(
        onClick = { onSelect((active ?: variantWithLevel(variants, currentLevel) ?: defaultVariant(variants)).model.id) },
        enabled = !editing,
        shape = RoundedCornerShape(14.dp),
        color = ai.aishaai.theme.AppColors.card,
        border = BorderStroke(if (isActive) 1.5.dp else 1.dp, borderColor),
        // TalkBack: "Selected" / "Not selected"
        modifier = modifier.fillMaxWidth().semantics { this.selected = isActive }
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        family.baseName,
                        fontSize = 14.sp,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (family.description.isNotBlank()) {
                        Text(
                            family.description,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (isActive && !editing) {
                    Spacer(Modifier.width(8.dp))
                    ActiveModelBadge(accent)
                }
            }
            if (variants.size > 1) {
                Spacer(Modifier.height(6.dp))
                Text(
                    L.models.modelSelectorBottom.thinkingLevelsLevels(variants.joinToString(" · ") { levelName(it) }),
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (groupControl != null) {
                Spacer(Modifier.height(10.dp))
                groupControl()
            }
        }
    }
}

private fun tierRank(label: String): Int = when (label.lowercase()) {
    "low" -> 1
    "medium", "med" -> 2
    "high" -> 3
    else -> 4
}

/** A level's name as shown: the hub's own ("Extra High"), else the translated Low / Medium / High. */
private fun levelName(v: ModelVariant): String = when {
    v.model.levelKey.isNotBlank() -> v.tierLabel.ifBlank { v.model.levelKey }
    tierRank(v.tierLabel) == 1 -> L.models.modelSelectorBottom.low
    tierRank(v.tierLabel) == 2 -> L.models.modelSelectorBottom.medium
    tierRank(v.tierLabel) == 3 -> L.models.modelSelectorBottom.high
    else -> v.tierLabel.ifBlank { v.model.displayName }
}

/** The variant with the chat's current thinking [level] (its id, "high", or its name), if the model has it. */
private fun variantWithLevel(variants: List<ModelVariant>, level: String): ModelVariant? =
    level.takeIf { it.isNotBlank() }?.let { l ->
        variants.firstOrNull { it.model.levelKey.equals(l, ignoreCase = true) } ?: variants.firstOrNull { it.tierLabel.equals(l, ignoreCase = true) }
    }

/** Tapping a card (not a tier) picks the server's default tier, else Medium, else the first. */
private fun defaultVariant(variants: List<ModelVariant>): ModelVariant =
    variants.firstOrNull { it.model.isDefault } ?: variants.firstOrNull { tierRank(it.tierLabel) == 2 } ?: variants.first()

/** One model's tier (High, Medium, Low) as a selectable variant. */
data class ModelVariant(
    val model: AiModel,
    val tierLabel: String
)

/** A model with all its thinking tiers. */
data class SubGroupedModel(
    val baseId: String,
    val baseName: String,
    val description: String,
    val family: ModelFamily,
    val variants: List<ModelVariant>
)

private fun groupModelsByBaseName(models: List<AiModel>): List<SubGroupedModel> {
    val map = LinkedHashMap<String, MutableList<AiModel>>()
    for (model in models) map.getOrPut(AgyQuotaGroups.modelKey(model)) { mutableListOf() }.add(model)

    return map.map { (baseId, modelList) ->
        val first = modelList.first()
        val cleanBaseName = first.baseName.ifBlank {
            first.displayName.replace(Regex("\\s*\\((High|Medium|Low|Med|Thinking)\\)", RegexOption.IGNORE_CASE), "").trim()
        }
        val variants = modelList.map { m ->
            val label = m.tier?.ifBlank { null } ?: when {
                m.key.endsWith("-high", ignoreCase = true) || m.id.endsWith("-high", ignoreCase = true) || m.displayName.contains("High", ignoreCase = true) -> "High"
                m.key.endsWith("-medium", ignoreCase = true) || m.key.endsWith("-med", ignoreCase = true) || m.id.endsWith("-medium", ignoreCase = true) || m.displayName.contains("Medium", ignoreCase = true) -> "Medium"
                m.key.endsWith("-low", ignoreCase = true) || m.id.endsWith("-low", ignoreCase = true) || m.displayName.contains("Low", ignoreCase = true) -> "Low"
                else -> ""
            }
            ModelVariant(m, if (label.equals("Med", ignoreCase = true)) "Medium" else label)
        }
        SubGroupedModel(
            baseId = baseId,
            baseName = cleanBaseName,
            description = first.description,
            family = first.family,
            variants = variants
        )
    }
}

/**
 * Helpers to format clean, modern quota lines like "5h · 15% · 2h 4m" and "Weekly · 85% · 3d 21h".
 */
fun formatCleanCountdown(isoString: String?, rawCountdown: String? = null): String {
    if (!isoString.isNullOrBlank()) {
        try {
            val clean = isoString.substringBefore('.').substringBefore('Z')
            val sdf = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", java.util.Locale.US).apply {
                timeZone = java.util.TimeZone.getTimeZone("UTC")
            }
            val target = sdf.parse(clean)?.time
            if (target != null) {
                val diffMs = target - System.currentTimeMillis()
                if (diffMs <= 0) return L.common.ready
                val totalMins = diffMs / (1000 * 60)
                val days = totalMins / (60 * 24)
                val hours = (totalMins % (60 * 24)) / 60
                val mins = totalMins % 60
                return when {
                    days > 0 && hours > 0 -> L.models.modelSelectorBottom.daysDHoursH(days, hours)
                    days > 0 -> L.models.modelSelectorBottom.daysD(days)
                    hours > 0 && mins > 0 -> L.models.modelSelectorBottom.hoursHMinsM(hours, mins)
                    hours > 0 -> L.models.modelSelectorBottom.hoursH(hours)
                    else -> L.models.modelSelectorBottom.minsM(mins)
                }
            }
        } catch (_: Exception) {}
    }
    if (!rawCountdown.isNullOrBlank()) {
        return rawCountdown.removePrefix("Resets in ").removePrefix("Reset in ").removePrefix("• ").trim()
    }
    return ""
}

fun buildQuotaSummaryLine(
    windowLabel: String,
    fraction: Float?,
    resetTime: String?,
    rawCountdown: String?
): String? {
    if (fraction == null) return null
    val pct = (fraction * 100f).roundToInt().coerceIn(0, 100)
    val time = formatCleanCountdown(resetTime, rawCountdown)
    return if (time.isNotBlank()) {
        "$windowLabel · $pct% · $time"
    } else {
        "$windowLabel · $pct%"
    }
}

@Composable
fun QuotaBadgeChip(
    text: String,
    fraction: Float?,
    modifier: Modifier = Modifier
) {
    val pct = fraction?.let { (it * 100f).roundToInt().coerceIn(0, 100) } ?: 100
    val dotColor = when {
        pct > 50 -> QuotaGreen
        pct > 20 -> QuotaAmber
        else -> QuotaRed
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.background
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = text,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                letterSpacing = 0.1.sp
            )
        }
    }
}
