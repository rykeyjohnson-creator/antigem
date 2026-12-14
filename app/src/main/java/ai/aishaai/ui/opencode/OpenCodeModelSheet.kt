package ai.aishaai.ui.opencode

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.aishaai.data.agent.opencode.OpenCodeChatBackend
import ai.aishaai.data.routing.SmartRoutingPreferences
import ai.aishaai.domain.model.AgentKind
import ai.aishaai.ui.agents.AgentSheetHeader
import ai.aishaai.ui.components.OpenCodeAccent
import ai.aishaai.ui.models.ModelCapabilityBadges
import ai.aishaai.ui.models.ProviderChip
import ai.aishaai.ui.models.ProviderFilterRow
import ai.aishaai.i18n.L

/** OpenCode's model picker: chat + tool-capable models of connected providers, with Free/Paid & Image badges. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OpenCodeModelSheet(
    backend: OpenCodeChatBackend,
    isAutoActive: Boolean = false,
    onSelectAuto: (() -> Unit)? = null,
    onSelectModel: ((String) -> Unit)? = null,
    onOpenRotationSettings: (() -> Unit)? = null,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val rawModels by backend.availableModels.collectAsState()
    val models = remember(rawModels) {
        rawModels.filter { SmartRoutingPreferences.isModelChatAndToolCapable(it) }
    }
    val selected by backend.selectedModelId.collectAsState()
    val isRunning by backend.isCurrentChatActivelyRunning.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current
    val refreshing by backend.isRefreshingModels.collectAsState()
    val error by backend.modelsError.collectAsState()
    var query by remember { mutableStateOf("") }
    // the provider chip last picked (blank = All); a provider that is gone or hidden shows All
    var filter by remember { mutableStateOf(backend.prefs.pickerProvider()) }
    LaunchedEffect(Unit) { backend.refreshModels() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background,
        tonalElevation = 0.dp,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(bottom = 16.dp).navigationBarsPadding()) {
            AgentSheetHeader(
                AgentKind.OPENCODE,
                title = L.common.selectModel,
                detail = if (models.isNotEmpty()) "${models.size} models" else null,
                refreshing = refreshing,
                onRefresh = { backend.refreshModels() }
            )
            Spacer(Modifier.height(10.dp))
            if (models.size > 8) {
                OutlinedTextField(
                    value = query, onValueChange = { query = it }, singleLine = true,
                    leadingIcon = { Icon(Icons.Outlined.Search, null) }, placeholder = { Text(L.opencode.model.searchModelsOrProviders) },
                    shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
            }
            // one chip per provider (in the list's order), shown once there are two; the search looks inside the picked one
            val byProvider = models.groupBy { it.id.substringBefore('/') }
            val chips = if (byProvider.size < 2) emptyList() else {
                listOf(ProviderChip("", L.models.providerFilter.all, models.size)) +
                    byProvider.map { (id, list) -> ProviderChip(id, list.first().baseName.ifBlank { id }, list.size, list.any { it.id == selected }) }
            }
            val shownProvider = filter.takeIf { f -> chips.any { it.key == f } }.orEmpty()
            if (chips.isNotEmpty()) {
                ProviderFilterRow(chips, shownProvider, OpenCodeAccent) {
                    filter = it
                    backend.prefs.setPickerProvider(it)
                }
                Spacer(Modifier.height(8.dp))
            }
            error?.let { Text(it, fontSize = 12.5.sp, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(vertical = 6.dp)) }
            val shown = models.filter {
                (shownProvider.isEmpty() || it.id.substringBefore('/') == shownProvider) &&
                    (query.isBlank() || it.displayName.contains(query, true) || it.id.contains(query, true) || it.description.contains(query, true))
            }
            val groups = shown.groupBy { it.baseName.ifBlank { it.id.substringBefore('/') } }
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 520.dp)) {
                if (onSelectAuto != null) {
                    item(key = "oc_smart_auto") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isAutoActive) OpenCodeAccent.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                if (isAutoActive) 1.5.dp else 1.dp,
                                if (isAutoActive) OpenCodeAccent.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .selectable(selected = isAutoActive, role = Role.RadioButton) {
                                    onSelectAuto()
                                    onDismiss()
                                }
                        ) {
                            Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.AutoAwesome, null, tint = OpenCodeAccent, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("Hybrid Smart Auto", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    Text(
                                        "Light kaam free model par · Heavy kaam Antigravity par · Auto fallback",
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                    )
                                }
                                if (isAutoActive) Icon(Icons.Outlined.Check, null, tint = OpenCodeAccent, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
                groups.forEach { (provider, list) ->
                    item(key = "h_$provider") {
                        Text(
                            provider.uppercase(), fontSize = 10.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                            modifier = Modifier.padding(start = 4.dp, top = 12.dp, bottom = 6.dp)
                        )
                    }
                    items(list, key = { it.id }) { m ->
                        val isOn = !isAutoActive && m.id == selected
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isOn) OpenCodeAccent.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, if (isOn) OpenCodeAccent.copy(alpha = 0.6f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
                            // selectable: TalkBack says "Selected" / "Not selected" (same tap and ripple as clickable)
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(14.dp)).selectable(selected = isOn, role = Role.RadioButton) {
                                if (isRunning) {
                                    android.widget.Toast.makeText(
                                        context,
                                        "Wait for the reply to finish or stop it to switch models",
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                } else {
                                    if (onSelectModel != null) onSelectModel(m.id) else backend.selectModel(m.id)
                                    onDismiss()
                                }
                            }
                        ) {
                            Row(Modifier.padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(m.displayName, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        m.description + if (m.isDefault) " · default" else "",
                                        fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f), maxLines = 1, overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    ModelCapabilityBadges(m)
                                }
                                if (isOn) Icon(Icons.Outlined.Check, null, tint = OpenCodeAccent, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { onDismiss(); onOpenSettings() }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.Settings, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(L.opencode.model.connectProvidersOrAddAnOpenai, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (onOpenRotationSettings != null) {
                    TextButton(onClick = { onDismiss(); onOpenRotationSettings() }) {
                        Icon(Icons.Outlined.Tune, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Rotation")
                    }
                }
            }
        }
    }
}
