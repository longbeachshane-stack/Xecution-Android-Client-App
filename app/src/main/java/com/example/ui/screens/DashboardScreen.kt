package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Architecture
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.model.Agent
import com.example.model.AgentStatus
import com.example.model.ApprovalItem
import com.example.model.ApprovalStatus
import com.example.model.AuditLog
import com.example.model.ExecutionTask
import com.example.model.OpsBriefing
import com.example.model.TaskStatus
import com.example.model.UserProfile
import com.example.model.Workflow
import com.example.model.XECUTION_ECOSYSTEM
import com.example.ui.components.DiagonalBrandBanner
import com.example.ui.components.DonutRingChart
import com.example.ui.components.EmergencyStopBanner
import com.example.ui.components.MetricTile
import com.example.ui.components.NeonCard
import com.example.ui.components.PulseDot
import com.example.ui.components.StatusPill
import com.example.ui.components.TelemetryLineChart
import com.example.ui.components.XecutionBrandLockup
import com.example.ui.components.XecutionMark
import com.example.ui.components.parseAccentColor
import com.example.ui.theme.ExecutionBlue
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceBorder
import com.example.ui.theme.SurfaceLayer2
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary

@Composable
fun DashboardScreen(
    profile: UserProfile,
    agents: List<Agent>,
    tasks: List<ExecutionTask>,
    workflows: List<Workflow>,
    approvals: List<ApprovalItem>,
    auditLogs: List<AuditLog>,
    opsBriefing: OpsBriefing?,
    isBriefingLoading: Boolean,
    onGenerateBriefing: () -> Unit,
    onRunRecommendedCommand: (String) -> Unit,
    onToggleEmergencyStop: (Boolean) -> Unit,
    onNavigateAgents: () -> Unit,
    onNavigateQueue: () -> Unit,
    onNavigateApprovals: () -> Unit,
    onNavigateWorkflows: () -> Unit,
    onNavigateFiles: () -> Unit,
    onNavigateBlueprint: () -> Unit
) {
    val context = LocalContext.current
    val activeAgents = remember(agents) {
        agents.count { AgentStatus.safeParse(it.status) == AgentStatus.ACTIVE }
    }
    val completedTasks = remember(tasks) {
        tasks.count { TaskStatus.safeParse(it.status) == TaskStatus.COMPLETED }
    }
    val runningTasks = remember(tasks) {
        tasks.count { TaskStatus.safeParse(it.status) == TaskStatus.RUNNING }
    }
    val failedTasks = remember(tasks) {
        tasks.count { TaskStatus.safeParse(it.status) == TaskStatus.FAILED }
    }
    val pendingApprovals = remember(approvals) {
        approvals.count { ApprovalStatus.safeParse(it.status) == ApprovalStatus.PENDING }
    }
    val successRate = remember(completedTasks, failedTasks) {
        val denom = completedTasks + failedTasks
        if (denom == 0) 100 else ((completedTasks * 100f) / denom).toInt()
    }
    val telemetryPoints = remember(tasks) {
        listOf(
            0.42f,
            0.56f,
            0.49f,
            0.72f,
            0.68f,
            (0.55f + (runningTasks * 0.08f)).coerceAtMost(0.95f),
            (successRate / 100f).coerceIn(0.35f, 1f)
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            EmergencyStopBanner(
                isStopped = profile.emergencyStop,
                onToggle = onToggleEmergencyStop
            )
        }

        // Official Mediakit Diagonal Brand Hero Banner (0ms crisp vector draw)
        item {
            DiagonalBrandBanner(accentColor = MaterialTheme.colorScheme.primary) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        label = if (profile.emergencyStop) "HALTED" else "SYSTEM NOMINAL",
                        color = if (profile.emergencyStop) NeonCrimson else NeonEmerald,
                        showDot = true
                    )
                    Text(
                        text = "SAFETY · ${profile.safetyLevel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }

                Spacer(Modifier.height(14.dp))
                XecutionBrandLockup(
                    markSize = 30.dp,
                    showTagline = true,
                    accentColor = MaterialTheme.colorScheme.primary
                )

                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Operator: ${profile.displayName.substringBefore(" ")}",
                            style = MaterialTheme.typography.titleMedium,
                            color = PureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$runningTasks running · $pendingApprovals approvals · ${workflows.size} flows",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Button(
                        onClick = { onToggleEmergencyStop(!profile.emergencyStop) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (profile.emergencyStop) NeonEmerald else NeonCrimson,
                            contentColor = if (profile.emergencyStop) Color(0xFF050505) else PureWhite
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("dashboard_emergency_stop_button")
                    ) {
                        Icon(
                            imageVector = if (profile.emergencyStop) Icons.Rounded.PlayCircle else Icons.Rounded.PauseCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (profile.emergencyStop) "Resume" else "Stop All",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        // Gemini Executive Ops Briefing Card
        item {
            NeonCard(borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text("AI Executive Briefing", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                            Text("Live Gemini telemetry analysis", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                    OutlinedButton(
                        onClick = onGenerateBriefing,
                        enabled = !isBriefingLoading,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("generate_ops_briefing_button")
                    ) {
                        if (isBriefingLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(6.dp))
                            Text("Analyzing...")
                        } else {
                            Text(if (opsBriefing == null) "Generate" else "Refresh")
                        }
                    }
                }

                if (opsBriefing != null) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = opsBriefing.headline,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = PureWhite,
                            modifier = Modifier.weight(1f)
                        )
                        StatusPill(
                            label = opsBriefing.statusTag,
                            color = when (opsBriefing.statusTag) {
                                "ACTION NEEDED" -> NeonCrimson
                                "ATTENTION" -> NeonAmber
                                else -> NeonEmerald
                            }
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    opsBriefing.bullets.forEach { bullet ->
                        Row(
                            modifier = Modifier.padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 6.dp)
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                            Text(bullet, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                    if (opsBriefing.recommendedCommand.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { onRunRecommendedCommand(opsBriefing.recommendedCommand) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = PureWhite
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("run_recommended_command_button")
                        ) {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Run: ${opsBriefing.recommendedCommand}",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }

        // KPI Grid 2x2
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                MetricTile(
                    label = "Active Agents",
                    value = "$activeAgents/${agents.size}",
                    sublabel = "Fleet online",
                    icon = Icons.Rounded.SmartToy,
                    accent = MaterialTheme.colorScheme.primary,
                    onClick = onNavigateAgents,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Completed",
                    value = "$completedTasks",
                    sublabel = "$runningTasks running now",
                    icon = Icons.Rounded.CheckCircle,
                    accent = NeonEmerald,
                    onClick = onNavigateQueue,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                MetricTile(
                    label = "Success Rate",
                    value = "$successRate%",
                    sublabel = "Reliability SLA",
                    icon = Icons.Rounded.TrendingUp,
                    accent = NeonViolet,
                    onClick = onNavigateQueue,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Approvals",
                    value = "$pendingApprovals",
                    sublabel = if (pendingApprovals > 0) "Action needed" else "Queue clear",
                    icon = Icons.Rounded.Shield,
                    accent = if (pendingApprovals > 0) NeonAmber else NeonEmerald,
                    onClick = onNavigateApprovals,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Telemetry chart
        item {
            NeonCard(borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Execution Throughput", style = MaterialTheme.typography.titleMedium)
                        Text("Live command completion index", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    StatusPill(label = "REALTIME", color = MaterialTheme.colorScheme.primary, showDot = true)
                }
                Spacer(Modifier.height(12.dp))
                TelemetryLineChart(points = telemetryPoints, accent = MaterialTheme.colorScheme.primary)
            }
        }

        // Task distribution donut
        item {
            val pausedOrAppr = tasks.count {
                val s = TaskStatus.safeParse(it.status)
                s == TaskStatus.AWAITING_APPROVAL || s == TaskStatus.PAUSED
            }
            NeonCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    DonutRingChart(
                        segments = listOf(
                            "Done" to completedTasks.toFloat(),
                            "Running" to runningTasks.toFloat(),
                            "Gated" to pausedOrAppr.toFloat(),
                            "Failed" to failedTasks.toFloat()
                        ),
                        colors = listOf(NeonEmerald, ExecutionBlue, NeonAmber, NeonCrimson),
                        centerLabel = "Tasks",
                        centerValue = "${tasks.size}"
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Queue Breakdown", style = MaterialTheme.typography.titleMedium)
                        LegendRow("Completed", completedTasks, NeonEmerald)
                        LegendRow("Running", runningTasks, ExecutionBlue)
                        LegendRow("Paused / Approval", pausedOrAppr, NeonAmber)
                        LegendRow("Failed", failedTasks, NeonCrimson)
                    }
                }
            }
        }

        // Quick Module Shortcuts
        item {
            Text("Command Modules", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ModuleShortcutCard(
                    icon = Icons.Rounded.AccountTree,
                    title = "Workflows",
                    subtitle = "${workflows.size} flows",
                    accent = NeonViolet,
                    onClick = onNavigateWorkflows,
                    modifier = Modifier.weight(1f).testTag("shortcut_workflows")
                )
                ModuleShortcutCard(
                    icon = Icons.Rounded.FolderOpen,
                    title = "Files",
                    subtitle = "Data hub",
                    accent = ExecutionBlue,
                    onClick = onNavigateFiles,
                    modifier = Modifier.weight(1f).testTag("shortcut_files")
                )
                ModuleShortcutCard(
                    icon = Icons.Rounded.Architecture,
                    title = "Blueprint",
                    subtitle = "Specs",
                    accent = NeonEmerald,
                    onClick = onNavigateBlueprint,
                    modifier = Modifier.weight(1f).testTag("shortcut_blueprint")
                )
            }
        }

        // Active Agents Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Agent Fleet", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "${agents.size} configured",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                agents.forEach { agent ->
                    val accent = parseAccentColor(agent.accentHex, MaterialTheme.colorScheme.primary)
                    NeonCard(
                        borderColor = accent.copy(alpha = 0.35f),
                        onClick = onNavigateAgents,
                        contentPadding = PaddingValues(12.dp),
                        modifier = Modifier.width(156.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PulseDot(
                                color = if (AgentStatus.safeParse(agent.status) == AgentStatus.ACTIVE) NeonEmerald else NeonAmber,
                                isActive = AgentStatus.safeParse(agent.status) == AgentStatus.ACTIVE
                            )
                            Text(
                                text = "${agent.successRate}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = agent.name,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
                        Text(
                            text = agent.role,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "${agent.tasksHandled} tasks",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }
            }
        }

        // Official Mediakit Brand Ecosystem Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("XECUTION.ORG Ecosystem", style = MaterialTheme.typography.titleMedium)
                Text("BUILD THE FUTURE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                XECUTION_ECOSYSTEM.forEach { eco ->
                    Surface(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(eco.url)))
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = SurfaceLayer2,
                        border = BorderStroke(1.dp, SurfaceBorder),
                        modifier = Modifier
                            .width(210.dp)
                            .minimumInteractiveComponentSize()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                XecutionMark(
                                    modifier = Modifier.size(width = 20.dp, height = 16.dp),
                                    slashColor = MaterialTheme.colorScheme.primary,
                                    wingColor = PureWhite
                                )
                                Icon(
                                    Icons.Rounded.OpenInNew,
                                    contentDescription = "Open ${eco.prefix}${eco.suffix}",
                                    tint = TextMuted,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(color = PureWhite, fontWeight = FontWeight.Bold)) {
                                        append(eco.prefix)
                                    }
                                    withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)) {
                                        append(eco.suffix)
                                    }
                                },
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = eco.tagline,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Recent Audit Events
        item {
            Text("Recent Audit Trail", style = MaterialTheme.typography.titleMedium)
        }
        items(auditLogs.take(5), key = { it.id }) { log ->
            NeonCard(borderColor = SurfaceBorder, contentPadding = PaddingValues(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = log.action,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = log.actor,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${log.target} · ${log.detail}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun LegendRow(label: String, count: Int, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        Text(
            text = "$count",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun ModuleShortcutCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    NeonCard(
        modifier = modifier,
        borderColor = accent.copy(alpha = 0.35f),
        onClick = onClick,
        contentPadding = PaddingValues(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1)
    }
}
