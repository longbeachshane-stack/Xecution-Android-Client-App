package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.Agent
import com.example.model.AgentStatus
import com.example.model.GeminiModelOption
import com.example.ui.components.NeonCard
import com.example.ui.components.SearchField
import com.example.ui.components.StatusPill
import com.example.ui.components.XecutionEmptyState
import com.example.ui.components.parseAccentColor
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.SurfaceBorder
import com.example.ui.theme.SurfaceLayer2
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary

private val AVAILABLE_TOOLS = listOf(
    "Plan Engine", "Policy Scanner", "Audit Stream", "Metrics Query", "Report Builder", "Rollback Guard", "Alert Router"
)
private val AVAILABLE_PERMS = listOf(
    "read:logs", "read:datasets", "write:reports", "write:notifications", "create:tasks", "run:workflows", "flag:approvals", "pause:tasks"
)
private val ACCENT_SWATCHES = listOf("#007BFF", "#10B981", "#8B5CF6", "#F59E0B")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AgentsScreen(
    agents: List<Agent>,
    onSaveAgent: (
        agentId: String?,
        name: String,
        role: String,
        systemPrompt: String,
        status: AgentStatus,
        tools: List<String>,
        permissions: List<String>,
        accentHex: String,
        modelOverride: String
    ) -> Unit,
    onToggleStatus: (Agent) -> Unit,
    onDeleteAgent: (Agent) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf<AgentStatus?>(null) }
    var editingAgent by remember { mutableStateOf<Agent?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    val filtered = remember(agents, query, statusFilter) {
        agents.filter { a ->
            val matchesQuery = query.isBlank() ||
                a.name.contains(query, true) ||
                a.role.contains(query, true) ||
                a.tools.any { it.contains(query, true) }
            val matchesStatus = statusFilter == null || AgentStatus.safeParse(a.status) == statusFilter
            matchesQuery && matchesStatus
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(10.dp))
            SearchField(
                query = query,
                onQueryChange = { query = it },
                placeholder = "Search agents, roles, tools...",
                testTag = "agents_search_input"
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = statusFilter == null,
                    onClick = { statusFilter = null },
                    label = { Text("All (${agents.size})") },
                    modifier = Modifier.minimumInteractiveComponentSize()
                )
                AgentStatus.entries.forEach { st ->
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = if (statusFilter == st) null else st },
                        label = { Text(st.label) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            if (filtered.isEmpty()) {
                XecutionEmptyState(
                    icon = Icons.Rounded.SmartToy,
                    title = "No matching agents",
                    subtitle = "Create a specialized AI agent with custom tools and permission scopes.",
                    actionLabel = "New Agent",
                    onAction = { showCreateDialog = true }
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 88.dp)
                ) {
                    items(filtered, key = { it.id }) { agent ->
                        val accent = parseAccentColor(agent.accentHex, MaterialTheme.colorScheme.primary)
                        val st = AgentStatus.safeParse(agent.status)
                        NeonCard(borderColor = accent.copy(alpha = 0.35f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(accent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.SmartToy,
                                        contentDescription = agent.name,
                                        tint = accent,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = agent.name,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                        StatusPill(
                                            label = st.label,
                                            color = when (st) {
                                                AgentStatus.ACTIVE -> NeonEmerald
                                                AgentStatus.PAUSED -> NeonAmber
                                                AgentStatus.IDLE -> MaterialTheme.colorScheme.primary
                                            },
                                            showDot = st == AgentStatus.ACTIVE
                                        )
                                    }
                                    Text(
                                        text = agent.role,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "${agent.successRate}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = accent
                                )
                            }

                            if (agent.systemPrompt.isNotBlank()) {
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = agent.systemPrompt,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(Modifier.height(10.dp))
                            Text("TOOLS & PERMISSIONS", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Spacer(Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                agent.tools.forEach { tool ->
                                    TagPill(tool, accent)
                                }
                                agent.permissions.forEach { perm ->
                                    TagPill(perm, Color(0xFF9FB0CC))
                                }
                            }

                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${agent.tasksHandled} tasks · ${agent.modelOverride.ifBlank { "default model" }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedButton(
                                        onClick = { onToggleStatus(agent) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("toggle_agent_${agent.id}")
                                    ) {
                                        Icon(
                                            if (st == AgentStatus.ACTIVE) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (st == AgentStatus.ACTIVE) "Pause" else "Activate")
                                    }
                                    IconButton(onClick = { editingAgent = agent }) {
                                        Icon(Icons.Outlined.Edit, contentDescription = "Edit agent", tint = TextSecondary, modifier = Modifier.size(20.dp))
                                    }
                                    IconButton(onClick = { onDeleteAgent(agent) }) {
                                        Icon(Icons.Outlined.Delete, contentDescription = "Delete agent", tint = NeonCrimson, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showCreateDialog = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_agent_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Create agent")
        }
    }

    if (showCreateDialog || editingAgent != null) {
        AgentEditorDialog(
            existing = editingAgent,
            onDismiss = {
                showCreateDialog = false
                editingAgent = null
            },
            onSave = { name, role, prompt, status, tools, perms, accent, model ->
                onSaveAgent(editingAgent?.id, name, role, prompt, status, tools, perms, accent, model)
                showCreateDialog = false
                editingAgent = null
            }
        )
    }
}

@Composable
private fun TagPill(label: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = SurfaceLayer2,
        border = BorderStroke(1.dp, color.copy(alpha = 0.3f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AgentEditorDialog(
    existing: Agent?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, AgentStatus, List<String>, List<String>, String, String) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var role by remember { mutableStateOf(existing?.role.orEmpty()) }
    var systemPrompt by remember { mutableStateOf(existing?.systemPrompt.orEmpty()) }
    var status by remember { mutableStateOf(AgentStatus.safeParse(existing?.status ?: AgentStatus.ACTIVE.name)) }
    var accentHex by remember { mutableStateOf(existing?.accentHex ?: ACCENT_SWATCHES.first()) }
    var modelOverride by remember { mutableStateOf(existing?.modelOverride ?: GeminiModelOption.HYDROGEN.modelId) }
    val selectedTools = remember { mutableStateListOf<String>().apply { addAll(existing?.tools ?: listOf("Plan Engine")) } }
    val selectedPerms = remember { mutableStateListOf<String>().apply { addAll(existing?.permissions ?: listOf("read:logs")) } }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Create AI Agent" else "Configure ${existing.name}") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Agent Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("agent_name_input")
                )
                OutlinedTextField(
                    value = role,
                    onValueChange = { role = it },
                    label = { Text("Role / Specialty") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("agent_role_input")
                )
                OutlinedTextField(
                    value = systemPrompt,
                    onValueChange = { systemPrompt = it },
                    label = { Text("System Instruction") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Accent Color", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ACCENT_SWATCHES.forEach { hex ->
                        val c = parseAccentColor(hex, MaterialTheme.colorScheme.primary)
                        Surface(
                            onClick = { accentHex = hex },
                            shape = CircleShape,
                            color = c,
                            border = BorderStroke(
                                if (accentHex == hex) 3.dp else 1.dp,
                                if (accentHex == hex) Color.White else SurfaceBorder
                            ),
                            modifier = Modifier.minimumInteractiveComponentSize().size(36.dp)
                        ) {}
                    }
                }
                Text("Tools", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AVAILABLE_TOOLS.forEach { tool ->
                        val active = tool in selectedTools
                        FilterChip(
                            selected = active,
                            onClick = { if (active) selectedTools.remove(tool) else selectedTools.add(tool) },
                            label = { Text(tool, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }
                Text("Permission Scopes", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AVAILABLE_PERMS.forEach { perm ->
                        val active = perm in selectedPerms
                        FilterChip(
                            selected = active,
                            onClick = { if (active) selectedPerms.remove(perm) else selectedPerms.add(perm) },
                            label = { Text(perm, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }
                Text("Model Override", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GeminiModelOption.entries.forEach { opt ->
                        FilterChip(
                            selected = modelOverride == opt.modelId,
                            onClick = { modelOverride = opt.modelId },
                            label = { Text(opt.displayName.substringAfter("Gemini "), style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name.ifBlank { "AGENT" },
                        role.ifBlank { "Autonomous Operator" },
                        systemPrompt,
                        status,
                        selectedTools.toList(),
                        selectedPerms.toList(),
                        accentHex,
                        modelOverride
                    )
                },
                modifier = Modifier.testTag("save_agent_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
