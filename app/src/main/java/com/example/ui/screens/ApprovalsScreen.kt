package com.example.ui.screens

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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.ApprovalItem
import com.example.model.ApprovalStatus
import com.example.model.RiskLevel
import com.example.ui.components.NeonCard
import com.example.ui.components.RiskBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.XecutionEmptyState
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary

@Composable
fun ApprovalsScreen(
    approvals: List<ApprovalItem>,
    onApprove: (ApprovalItem, String) -> Unit,
    onReject: (ApprovalItem, String) -> Unit,
    onApproveAllLowRisk: () -> Unit = {}
) {
    val pending = remember(approvals) {
        approvals.filter { ApprovalStatus.safeParse(it.status) == ApprovalStatus.PENDING }
    }
    val lowRiskPendingCount = remember(pending) {
        pending.count { RiskLevel.safeParse(it.riskLevel) == RiskLevel.LOW }
    }
    val resolved = remember(approvals) {
        approvals.filter { ApprovalStatus.safeParse(it.status) != ApprovalStatus.PENDING }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Human-in-the-Loop Gates", style = MaterialTheme.typography.titleLarge)
                    Text("Review sensitive actions before execution resumes.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
                StatusPill(
                    label = "${pending.size} PENDING",
                    color = if (pending.isNotEmpty()) NeonAmber else NeonEmerald,
                    showDot = pending.isNotEmpty()
                )
            }
        }

        if (lowRiskPendingCount > 0) {
            item {
                OutlinedButton(
                    onClick = onApproveAllLowRisk,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("approve_all_low_risk_button")
                ) {
                    Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Approve All Low-Risk ($lowRiskPendingCount)")
                }
            }
        }

        if (pending.isEmpty()) {
            item {
                XecutionEmptyState(
                    icon = Icons.Rounded.Shield,
                    title = "All approval gates clear",
                    subtitle = "No high-risk or policy-gated commands are waiting for review."
                )
            }
        } else {
            items(pending, key = { it.id }) { item ->
                PendingApprovalCard(
                    item = item,
                    onApprove = { note -> onApprove(item, note) },
                    onReject = { note -> onReject(item, note) }
                )
            }
        }

        if (resolved.isNotEmpty()) {
            item {
                Spacer(Modifier.height(6.dp))
                Text("Decision History", style = MaterialTheme.typography.titleMedium)
            }
            items(resolved, key = { it.id }) { item ->
                val st = ApprovalStatus.safeParse(item.status)
                val color = if (st == ApprovalStatus.APPROVED) NeonEmerald else NeonCrimson
                NeonCard(borderColor = color.copy(alpha = 0.25f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(item.taskTitle, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        StatusPill(label = st.label, color = color)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("${item.agentName} · ${item.scopeRequested}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = TextMuted)
                    if (item.decisionNote.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text("Note: ${item.decisionNote}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun PendingApprovalCard(
    item: ApprovalItem,
    onApprove: (String) -> Unit,
    onReject: (String) -> Unit
) {
    var note by remember(item.id) { mutableStateOf("") }
    val risk = RiskLevel.safeParse(item.riskLevel)

    NeonCard(borderColor = NeonAmber.copy(alpha = 0.5f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusPill(label = "APPROVAL REQUIRED", color = NeonAmber, showDot = true)
            RiskBadge(risk = risk)
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = item.taskTitle,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
        )
        Spacer(Modifier.height(4.dp))
        Text(item.actionDescription, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Agent: ${item.agentName}  ·  Scope: ${item.scopeRequested}",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("Decision note (optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("approval_note_${item.id}")
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("Verified scope", "Approved for staging", "Policy rejected").forEach { preset ->
                AssistChip(
                    onClick = { note = preset },
                    label = { Text(preset, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.minimumInteractiveComponentSize()
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = { onApprove(note) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonEmerald,
                    contentColor = Color(0xFF060910)
                ),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("approve_button_${item.id}")
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Approve")
            }
            OutlinedButton(
                onClick = { onReject(note) },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCrimson),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("reject_button_${item.id}")
            ) {
                Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Reject")
            }
        }
    }
}
