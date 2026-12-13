package ai.aishaai.ui.routing

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.aishaai.data.agent.opencode.OpenCodeChatBackend
import ai.aishaai.data.routing.SmartRoutingPreferences
import ai.aishaai.ui.components.AgyAccent
import ai.aishaai.theme.AppColors
import ai.aishaai.theme.QuotaGreen
import ai.aishaai.ui.components.bouncyVerticalScroll
import ai.aishaai.ui.models.ModelCapabilityBadges

/**
 * Settings screen for Hybrid Smart Auto, Auto-Switch Fallback, OpenRouter connection shortcut,
 * and configurable fallback rotation order.
 */
@Composable
fun SmartRoutingSettingsPage(
    openCode: OpenCodeChatBackend?,
    cardBg: Color,
    cardBorder: BorderStroke,
    onOpenOpenRouterProviders: () -> Unit
) {
    val autoSwitch by SmartRoutingPreferences.autoSwitchEnabled.collectAsState()
    val hybridAuto by SmartRoutingPreferences.hybridAutoMode.collectAsState()
    val rotationChain by SmartRoutingPreferences.rotationChain.collectAsState()
    val availableModels by (openCode?.availableModels ?: remember {
        kotlinx.coroutines.flow.MutableStateFlow(emptyList())
    }).collectAsState()

    val chatToolModels = remember(availableModels) {
        availableModels.filter { SmartRoutingPreferences.isModelChatAndToolCapable(it) }
    }
    val hasOpenRouter = remember(chatToolModels) {
        SmartRoutingPreferences.hasOpenRouterModels(chatToolModels)
    }

    var showAddDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .bouncyVerticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Auto-Switch + Hybrid Smart Auto toggles
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = cardBg,
            border = cardBorder,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.SwapHoriz, null, tint = AgyAccent, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Auto-Switch Fallback", fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Antigravity quota khatam hone ya 402/429 aane par compact handoff summary ke saath naye model par continue kare.",
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Switch(
                        checked = autoSwitch,
                        onCheckedChange = { SmartRoutingPreferences.setAutoSwitchEnabled(it) }
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.AutoAwesome, null, tint = AgyAccent, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Hybrid Smart Auto", fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Single-file chhota edit / Q&A / summary -> Free model. Multi-file, build error, terminal, package ya uncertain kaam -> Antigravity.",
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Switch(
                        checked = hybridAuto,
                        onCheckedChange = { SmartRoutingPreferences.setHybridAutoMode(it) }
                    )
                }
            }
        }

        // 2. OpenRouter & Free Coding Provider connection shortcut
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = cardBg,
            border = cardBorder,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Key, null, tint = if (hasOpenRouter) QuotaGreen else AgyAccent, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("OpenRouter & Free Providers", fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            if (hasOpenRouter) {
                                "OpenRouter chat+tool models loaded hain. OpenCode ke bina-key free models bhi rotation me upyog ho sakte hain."
                            } else {
                                "OpenRouter API key add karne ya OpenCode free models refresh karne ke liye Providers kholein."
                            },
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                        )
                    }
                }
                if (openCode != null) {
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = onOpenOpenRouterProviders,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AgyAccent, contentColor = Color.White),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("OpenRouter Key / Providers", fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = { openCode.refreshModels() },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Outlined.Refresh, null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // 3. Configurable Fallback Rotation List
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = cardBg,
            border = cardBorder,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text("Fallback Rotation List", fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Antigravity ke baad models isi kram me try honge (sirf chat + tool models; :batch/:tee hidden):",
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                        )
                    }
                }

                // Fixed primary step: Antigravity
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, AgyAccent.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("1.", fontWeight = FontWeight.Bold, color = AgyAccent, fontSize = 13.sp)
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Antigravity (Primary Heavy)", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text("Heavy coding, multi-file edits, builds & terminal", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                        }
                    }
                }

                rotationChain.forEachIndexed { index, entry ->
                    val matchedModel = chatToolModels.firstOrNull {
                        it.id.equals(entry.modelId, ignoreCase = true) ||
                            it.id.substringAfter('/').equals(entry.modelId, ignoreCase = true)
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.background,
                        border = BorderStroke(
                            1.dp,
                            if (entry.enabled) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("${index + 2}.", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (entry.enabled) 0.9f else 0.4f))
                                Spacer(Modifier.width(8.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        entry.label.ifBlank { entry.modelId },
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (entry.enabled) 1f else 0.45f)
                                    )
                                    Text(
                                        entry.modelId + if (chatToolModels.isNotEmpty() && matchedModel == null) " · (auto-skip if offline)" else "",
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                                    )
                                }
                                Switch(
                                    checked = entry.enabled,
                                    onCheckedChange = { SmartRoutingPreferences.toggleRotationEntry(entry.modelId, it) }
                                )
                            }
                            if (matchedModel != null) {
                                Spacer(Modifier.height(4.dp))
                                ModelCapabilityBadges(matchedModel)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { SmartRoutingPreferences.moveRotationEntry(index, index - 1) },
                                    enabled = index > 0,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Outlined.ArrowUpward, "Move up", modifier = Modifier.size(17.dp))
                                }
                                IconButton(
                                    onClick = { SmartRoutingPreferences.moveRotationEntry(index, index + 1) },
                                    enabled = index < rotationChain.lastIndex,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Outlined.ArrowDownward, "Move down", modifier = Modifier.size(17.dp))
                                }
                                IconButton(
                                    onClick = { SmartRoutingPreferences.removeRotationEntry(entry.modelId) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Outlined.DeleteOutline, "Remove", tint = AppColors.danger, modifier = Modifier.size(17.dp))
                                }
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { showAddDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add Model", fontSize = 12.5.sp)
                    }
                    TextButton(onClick = { SmartRoutingPreferences.resetRotationChain() }) {
                        Text("Reset Default", fontSize = 12.5.sp)
                    }
                }
            }
        }

        // 4. Rules & Privacy summary
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = cardBg,
            border = cardBorder,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                Icon(Icons.Outlined.Security, null, tint = QuotaGreen, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Privacy & Error Rules Active", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        "• API keys, tokens aur .env secrets free models ya handoff summary me kabhi nahi bheje jaate.\n" +
                            "• 401 (galat key): fallback band, key check karne ki suchna.\n" +
                            "• 402 (credit kam): paid model chhodkar seedha free model par shift.\n" +
                            "• 429 (zyada requests): ~75s intezaar + retry, phir agle free model par rotation.",
                        fontSize = 11.5.sp,
                        lineHeight = 17.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        var customId by remember { mutableStateOf("") }
        var search by remember { mutableStateOf("") }
        val filtered = remember(chatToolModels, search) {
            chatToolModels.filter {
                search.isBlank() ||
                    it.displayName.contains(search, ignoreCase = true) ||
                    it.id.contains(search, ignoreCase = true)
            }
        }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add Rotation Model", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = customId,
                        onValueChange = { customId = it },
                        label = { Text("Custom model ID (optional)") },
                        placeholder = { Text("openrouter/deepseek/deepseek-v4.1-flash-1017") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (chatToolModels.isNotEmpty()) {
                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            placeholder = { Text("Filter loaded chat+tool models") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 240.dp)) {
                            items(filtered, key = { it.id }) { m ->
                                Surface(
                                    onClick = {
                                        SmartRoutingPreferences.addRotationEntry(m.id, m.displayName)
                                        showAddDialog = false
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.background,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                                ) {
                                    Column(Modifier.padding(10.dp)) {
                                        Text(m.displayName, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(m.id, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Spacer(Modifier.height(4.dp))
                                        ModelCapabilityBadges(m)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        SmartRoutingPreferences.addRotationEntry(customId.trim())
                        showAddDialog = false
                    },
                    enabled = customId.isNotBlank()
                ) {
                    Text("Add ID")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
