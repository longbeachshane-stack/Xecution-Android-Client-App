package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueuePlayNext
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.ExecutionTask
import com.example.model.RiskLevel
import com.example.model.TaskStatus
import com.example.ui.components.NeonCard
import com.example.ui.components.RiskBadge
import com.example.ui.components.SearchField
import com.example.ui.components.StatusPill
import com.example.ui.components.XecutionEmptyState
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SurfaceBorder
import com.example.ui.theme.SurfaceLayer2
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueScreen(
    tasks: List<ExecutionTask>,
    selectedTaskIdForDetail: String?,
    onSelectTaskForDetail: (String?) -> Unit,
    onPauseTask: (ExecutionTask) -> Unit,
    onResumeOrRetryTask: (ExecutionTask) -> Unit,
    onCancelTask: (ExecutionTask) -> Unit,
    onSaveAsWorkflow: (ExecutionTask) -> Unit,
    onDeleteTask: (ExecutionTask) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var filterStatus by remember { mutableStateOf<TaskStatus?>(null) }

    val filtered = remember(tasks, query, filterStatus) {
        tasks.filter { t ->
            val qMatch = query.isBlank() ||
                t.title.contains(query, true) ||
                t.command.contains(query, true) ||
                t.agentName.contains(query, true)
            val sMatch = filterStatus == null || TaskStatus.safeParse(t.status) == filterStatus
            qMatch && sMatch
        }
    }

    val detailTask = remember(tasks, selectedTaskIdForDetail) {
        selectedTaskIdForDetail?.let { id -> tasks.firstOrNull { it.id == id } }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(10.dp))
        SearchField(
            query = query,
            onQueryChange = { query = it },
            placeholder = "Search queued tasks, agents, logs...",
            testTag = "queue_search_input"
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = filterStatus == null,
                onClick = { filterStatus = null },
                label = { Text("All (${tasks.size})") },
                modifier = Modifier.minimumInteractiveComponentSize()
            )
            listOf(
                TaskStatus.RUNNING,
                TaskStatus.AWAITING_APPROVAL,
                TaskStatus.PENDING,
                TaskStatus.PAUSED,
                TaskStatus.COMPLETED,
                TaskStatus.FAILED
            ).forEach { status ->
                FilterChip(
                    selected = filterStatus == status,
                    onClick = { filterStatus = if (filterStatus == status) null else status },
                    label = { Text(status.label) },
                    modifier = Modifier.minimumInteractiveComponentSize()
                )
            }
        }
        Spacer(Modifier.height(6.dp))

        if (filtered.isEmpty()) {
            XecutionEmptyState(
                icon = Icons.Rounded.QueuePlayNext,
                title = "Execution queue clear",
                subtitle = "Issue a natural-language command in the Command tab to plan and execute tasks."
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp)
            ) {
                items(filtered, key = { it.id }) { task ->
                    TaskQueueCard(
                        task = task,
                        onOpen = { onSelectTaskForDetail(task.id) },
                        onPause = { onPauseTask(task) },
                        onResume = { onResumeOrRetryTask(task) },
                        onCancel = { onCancelTask(task) }
                    )
                }
            }
        }
    }

    if (detailTask != null) {
        ModalBottomSheet(
            onDismissRequest = { onSelectTaskForDetail(null) },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            TaskDetailDrawerContent(
                task = detailTask,
                onPause = { onPauseTask(detailTask) },
                onResume = { onResumeOrRetryTask(detailTask) },
                onCancel = { onCancelTask(detailTask) },
                onSaveAsWorkflow = { onSaveAsWorkflow(detailTask) },
                onDelete = { onDeleteTask(detailTask) },
                onClose = { onSelectTaskForDetail(null) }
            )
        }
    }
}

@Composable
private fun TaskQueueCard(
    task: ExecutionTask,
    onOpen: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit
) {
    val status = TaskStatus.safeParse(task.status)
    val risk = RiskLevel.safeParse(task.riskLevel)
    val statusColor = statusColorFor(status)
    val progressAnim by animateFloatAsState(
        targetValue = (task.progress / 100f).coerceIn(0f, 1f),
        label = "taskProgress"
    )

    NeonCard(
        borderColor = statusColor.copy(alpha = 0.35f),
        onClick = onOpen,
        modifier = Modifier.testTag("task_card_${task.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusPill(
                label = status.label,
                color = statusColor,
                showDot = status == TaskStatus.RUNNING || status == TaskStatus.AWAITING_APPROVAL
            )
            RiskBadge(risk = risk)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = task.title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "${task.agentName} · ${task.modelUsed}",
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted
        )
        Spacer(Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { progressAnim },
            color = statusColor,
            trackColor = SurfaceLayer2,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(99.dp))
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = task.logs.lastOrNull() ?: "Waiting for dispatch...",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "${task.progress}%",
                style = MaterialTheme.typography.labelSmall,
                color = statusColor
            )
        }
        if (status == TaskStatus.RUNNING || status == TaskStatus.PAUSED || status == TaskStatus.FAILED) {
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (status == TaskStatus.RUNNING) {
                    OutlinedButton(
                        onClick = onPause,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.Pause, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Pause")
                    }
                } else {
                    Button(
                        onClick = onResume,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            if (status == TaskStatus.FAILED) Icons.Rounded.Refresh else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(if (status == TaskStatus.FAILED) "Retry" else "Resume")
                    }
                }
                OutlinedButton(
                    onClick = onCancel,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Cancel")
                }
            }
        }
    }
}

@Composable
private fun TaskDetailDrawerContent(
    task: ExecutionTask,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    onSaveAsWorkflow: () -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val status = TaskStatus.safeParse(task.status)
    val risk = RiskLevel.safeParse(task.riskLevel)
    val statusColor = statusColorFor(status)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusPill(label = status.label, color = statusColor, showDot = status == TaskStatus.RUNNING)
            RiskBadge(risk = risk)
        }
        Text(task.title, style = MaterialTheme.typography.headlineSmall)
        Text(task.command, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)

        if (task.resultSummary.isNotBlank()) {
            Surface(
                color = NeonEmerald.copy(alpha = 0.1f),
                border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("RESULT SUMMARY", style = MaterialTheme.typography.labelSmall, color = NeonEmerald)
                    Spacer(Modifier.height(4.dp))
                    Text(task.resultSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }

        Text("EXECUTION PLAN (${task.planSteps.size} STEPS)", style = MaterialTheme.typography.labelSmall, color = TextMuted)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            task.planSteps.forEachIndexed { idx, step ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${idx + 1}.", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text(step, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        Text("LIVE TELEMETRY LOGS", style = MaterialTheme.typography.labelSmall, color = TextMuted)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(ObsidianVoid)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            task.logs.forEach { line ->
                Text(
                    text = line,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = if ("FAILED" in line || "EMERGENCY" in line) NeonCrimson else NeonCyan.copy(alpha = 0.9f)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onSaveAsWorkflow,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("save_task_as_workflow_button")
            ) {
                Icon(Icons.Rounded.AccountTree, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Save as Workflow", maxLines = 1)
            }
            OutlinedButton(
                onClick = {
                    val report = buildString {
                        appendLine("# XECUTION.ORG Execution Report")
                        appendLine("**Task:** ${task.title}")
                        appendLine("**Agent:** ${task.agentName} | **Status:** ${status.label} | **Risk:** ${risk.label}")
                        appendLine("**Command:** ${task.command}")
                        if (task.resultSummary.isNotBlank()) {
                            appendLine("\n## Summary\n${task.resultSummary}")
                        }
                        appendLine("\n## Execution Plan")
                        task.planSteps.forEachIndexed { idx, s -> appendLine("${idx + 1}. $s") }
                        appendLine("\n## Telemetry Logs")
                        task.logs.forEach { appendLine("- $it") }
                    }
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "XECUTION.ORG Report: ${task.title}")
                        putExtra(Intent.EXTRA_TEXT, report)
                    }
                    runCatching { context.startActivity(Intent.createChooser(sendIntent, "Share Execution Report")) }
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("share_task_report_button")
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Share")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            when (status) {
                TaskStatus.RUNNING -> OutlinedButton(onClick = onPause, modifier = Modifier.weight(1f)) {
                    Text("Pause")
                }
                TaskStatus.PAUSED, TaskStatus.FAILED, TaskStatus.PENDING -> Button(onClick = onResume, modifier = Modifier.weight(1f)) {
                    Text(if (status == TaskStatus.FAILED) "Retry" else "Run / Resume")
                }
                else -> Button(onClick = onClose, modifier = Modifier.weight(1f)) { Text("Done") }
            }
            if (status == TaskStatus.RUNNING || status == TaskStatus.PAUSED || status == TaskStatus.PENDING) {
                OutlinedButton(
                    onClick = onCancel,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonAmber)
                ) { Text("Cancel") }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.Delete, contentDescription = "Delete task", tint = NeonCrimson)
            }
        }
    }
}

private fun statusColorFor(status: TaskStatus): Color = when (status) {
    TaskStatus.RUNNING -> NeonCyan
    TaskStatus.AWAITING_APPROVAL -> NeonAmber
    TaskStatus.COMPLETED -> NeonEmerald
    TaskStatus.FAILED -> NeonCrimson
    TaskStatus.PAUSED -> NeonViolet
    TaskStatus.PENDING -> Color(0xFF60A5FA)
    TaskStatus.CANCELLED -> TextMuted
}
