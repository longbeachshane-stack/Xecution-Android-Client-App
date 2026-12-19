package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import com.example.model.Workflow
import com.example.model.WorkflowStatus
import com.example.ui.components.NeonCard
import com.example.ui.components.SearchField
import com.example.ui.components.StatusPill
import com.example.ui.components.XecutionEmptyState
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.SurfaceBorderBright
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary

@Composable
fun WorkflowsScreen(
    workflows: List<Workflow>,
    onBack: () -> Unit,
    onSaveWorkflow: (
        workflowId: String?,
        name: String,
        description: String,
        trigger: String,
        schedule: String,
        status: WorkflowStatus,
        steps: List<String>
    ) -> Unit,
    onToggleStatus: (Workflow) -> Unit,
    onRunWorkflow: (Workflow) -> Unit,
    onDeleteWorkflow: (Workflow) -> Unit
) {
    BackHandler(onBack = onBack)
    var query by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<Workflow?>(null) }
    var showCreate by remember { mutableStateOf(false) }

    val filtered = remember(workflows, query) {
        workflows.filter {
            query.isBlank() || it.name.contains(query, true) || it.trigger.contains(query, true)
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
                placeholder = "Search workflows & triggers..."
            )
            Spacer(Modifier.height(10.dp))

            if (filtered.isEmpty()) {
                XecutionEmptyState(
                    icon = Icons.Rounded.AccountTree,
                    title = "No workflows configured",
                    subtitle = "Build multi-step automations with schedules and trigger hooks.",
                    actionLabel = "Create Workflow",
                    onAction = { showCreate = true }
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(filtered, key = { it.id }) { wf ->
                        val st = WorkflowStatus.safeParse(wf.status)
                        NeonCard(borderColor = NeonViolet.copy(alpha = 0.35f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = wf.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                StatusPill(
                                    label = st.label,
                                    color = if (st == WorkflowStatus.ACTIVE) NeonEmerald else NeonAmber,
                                    showDot = st == WorkflowStatus.ACTIVE
                                )
                            }
                            if (wf.description.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(wf.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Schedule, contentDescription = null, tint = NeonViolet, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "${wf.trigger} · ${wf.schedule} · ${wf.runCount} runs · ${wf.lastRunLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }

                            // Visual connected step builder nodes
                            Spacer(Modifier.height(12.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                                wf.steps.forEachIndexed { idx, step ->
                                    Row(verticalAlignment = Alignment.Top) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(CircleShape)
                                                    .background(NeonViolet.copy(alpha = 0.22f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "${idx + 1}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = NeonViolet
                                                )
                                            }
                                            if (idx < wf.steps.lastIndex) {
                                                Box(
                                                    modifier = Modifier
                                                        .width(2.dp)
                                                        .height(16.dp)
                                                        .background(SurfaceBorderBright)
                                                )
                                            }
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = step,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(top = 1.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { onRunWorkflow(wf) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("run_workflow_${wf.id}")
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Run Now")
                                }
                                OutlinedButton(
                                    onClick = { onToggleStatus(wf) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        if (st == WorkflowStatus.ACTIVE) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (st == WorkflowStatus.ACTIVE) "Pause" else "Resume")
                                }
                                Spacer(Modifier.weight(1f))
                                IconButton(onClick = { editing = wf }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit workflow", tint = TextSecondary, modifier = Modifier.size(20.dp))
                                }
                                IconButton(onClick = { onDeleteWorkflow(wf) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Delete workflow", tint = NeonCrimson, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showCreate = true },
            containerColor = NeonViolet,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_workflow_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Create workflow")
        }
    }

    if (showCreate || editing != null) {
        WorkflowEditorDialog(
            existing = editing,
            onDismiss = {
                showCreate = false
                editing = null
            },
            onSave = { name, desc, trigger, schedule, status, steps ->
                onSaveWorkflow(editing?.id, name, desc, trigger, schedule, status, steps)
                showCreate = false
                editing = null
            }
        )
    }
}

@Composable
private fun WorkflowEditorDialog(
    existing: Workflow?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, WorkflowStatus, List<String>) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var description by remember { mutableStateOf(existing?.description.orEmpty()) }
    var trigger by remember { mutableStateOf(existing?.trigger ?: "Manual") }
    var schedule by remember { mutableStateOf(existing?.schedule ?: "On demand") }
    var newStep by remember { mutableStateOf("") }
    val steps = remember {
        mutableStateListOf<String>().apply {
            addAll(existing?.steps ?: listOf("Inspect system state", "Execute automation step", "Publish summary"))
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Visual Workflow Builder" else "Edit Workflow") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = trigger, onValueChange = { trigger = it }, label = { Text("Trigger (Manual / Schedule / Event)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = schedule, onValueChange = { schedule = it }, label = { Text("Schedule") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(4.dp))
                Text("Steps (${steps.size})", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                steps.forEachIndexed { i, step ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("${i + 1}. $step", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        IconButton(onClick = { steps.removeAt(i) }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Remove step", tint = NeonCrimson, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = newStep,
                        onValueChange = { newStep = it },
                        label = { Text("Add step") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            if (newStep.isNotBlank()) {
                                steps.add(newStep.trim())
                                newStep = ""
                            }
                        }
                    ) { Text("Add") }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name.ifBlank { "New Workflow" },
                        description,
                        trigger.ifBlank { "Manual" },
                        schedule.ifBlank { "On demand" },
                        WorkflowStatus.safeParse(existing?.status ?: WorkflowStatus.ACTIVE.name),
                        steps.toList()
                    )
                }
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
