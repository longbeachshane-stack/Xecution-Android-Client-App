package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.Agent
import com.example.model.AgentStatus
import com.example.model.ChatMessage
import com.example.model.GeminiModelOption
import com.example.model.PendingCommandPlan
import com.example.model.UserProfile
import com.example.ui.components.EmergencyStopBanner
import com.example.ui.components.NeonCard
import com.example.ui.components.RiskBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.XecutionMark
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceBorder
import com.example.ui.theme.SurfaceLayer1
import com.example.ui.theme.SurfaceLayer2
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.CommandMode

private data class CommandTemplate(val tag: String, val prompt: String)

private val PLAYBOOK_TEMPLATES = listOf(
    CommandTemplate("OPS", "Audit edge API latency and summarize anomalies"),
    CommandTemplate("SEC", "Rotate staging keys and update ingress policy"),
    CommandTemplate("BUILD", "Generate a 4-step deployment checklist for release v2.0"),
    CommandTemplate("DATA", "Generate weekly agent performance scorecard"),
    CommandTemplate("TRUST", "Verify zero-trust compliance across active workflows")
)

@Composable
fun CommandScreen(
    messages: List<ChatMessage>,
    agents: List<Agent>,
    profile: UserProfile,
    commandMode: CommandMode,
    selectedAgentId: String?,
    pendingPlan: PendingCommandPlan?,
    isAiBusy: Boolean,
    streamingReply: String?,
    aiError: String?,
    onModeChange: (CommandMode) -> Unit,
    onSelectAgent: (String?) -> Unit,
    onSendCommand: (String) -> Unit,
    onUpdatePendingPlan: (PendingCommandPlan) -> Unit,
    onExecutePendingPlan: () -> Unit,
    onSavePendingPlanAsWorkflow: () -> Unit,
    onDismissPendingPlan: () -> Unit,
    onClearChat: () -> Unit,
    onDismissError: () -> Unit,
    onOpenTask: (String) -> Unit,
    onToggleEmergencyStop: (Boolean) -> Unit
) {
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val modelOption = GeminiModelOption.fromModelId(profile.selectedModel)
    val activeAgents = remember(agents) {
        agents.filter { AgentStatus.safeParse(it.status) == AgentStatus.ACTIVE }
    }

    // Zero-permission Android Speech Recognition Intent
    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                inputText = spoken
            }
        }
    }

    LaunchedEffect(messages.size, streamingReply, pendingPlan != null) {
        val extra = (if (streamingReply != null) 1 else 0) + (if (pendingPlan != null) 1 else 0)
        val target = (messages.size + extra).coerceAtLeast(1) - 1
        listState.animateScrollToItem(target)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(8.dp))
        EmergencyStopBanner(
            isStopped = profile.emergencyStop,
            onToggle = onToggleEmergencyStop
        )
        if (profile.emergencyStop) Spacer(Modifier.height(8.dp))

        // Mediakit Branded Command Header + 3-Stage Mode Switcher + Agent Routing
        NeonCard(
            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
            contentPadding = PaddingValues(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianBg,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        XecutionMark(
                            modifier = Modifier.size(width = 26.dp, height = 22.dp),
                            slashColor = MaterialTheme.colorScheme.primary,
                            wingColor = PureWhite
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "XECUTION Core",
                            style = MaterialTheme.typography.titleMedium,
                            color = PureWhite
                        )
                        StatusPill(label = "ONLINE", color = NeonEmerald, showDot = true)
                    }
                    Text(
                        text = "${modelOption.displayName} · Safety: ${profile.safetyLevel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onClearChat,
                    modifier = Modifier.testTag("clear_chat_button")
                ) {
                    Icon(
                        Icons.Outlined.DeleteSweep,
                        contentDescription = "Clear conversation",
                        tint = TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // 3-Stage Mediakit Mode Selector: Dream · Plan · Execute
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CommandMode.entries.forEach { mode ->
                    val selected = commandMode == mode
                    val icon = when (mode) {
                        CommandMode.DREAM -> Icons.Rounded.AutoAwesome
                        CommandMode.PLAN -> Icons.Rounded.EditNote
                        CommandMode.EXECUTE -> Icons.Rounded.Bolt
                    }
                    FilterChip(
                        selected = selected,
                        onClick = { onModeChange(mode) },
                        label = { Text(mode.label, style = MaterialTheme.typography.labelLarge, maxLines = 1) },
                        leadingIcon = {
                            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                            selectedLabelColor = PureWhite,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.primary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            selectedBorderColor = MaterialTheme.colorScheme.primary,
                            borderColor = SurfaceBorder
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("mode_chip_${mode.name.lowercase()}")
                    )
                }
            }

            // Target Agent Routing Strip (Auto-Route or Pin Specific Fleet Agent)
            if (activeAgents.isNotEmpty() && commandMode != CommandMode.DREAM) {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ROUTE:",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    AgentRouteChip(
                        label = "Auto",
                        selected = selectedAgentId == null,
                        onClick = { onSelectAgent(null) }
                    )
                    activeAgents.forEach { agent ->
                        AgentRouteChip(
                            label = agent.name,
                            selected = selectedAgentId == agent.id,
                            onClick = { onSelectAgent(if (selectedAgentId == agent.id) null else agent.id) }
                        )
                    }
                }
            }
        }

        if (aiError != null) {
            Spacer(Modifier.height(8.dp))
            Surface(
                color = NeonCrimson.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, NeonCrimson.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.ErrorOutline,
                        contentDescription = "AI error",
                        tint = NeonCrimson,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = aiError,
                        style = MaterialTheme.typography.bodySmall,
                        color = NeonCrimson,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismissError) {
                        Icon(Icons.Rounded.Close, contentDescription = "Dismiss error", tint = NeonCrimson, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Scrollable multi-turn thread + Interactive Pre-Flight Plan Card
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 6.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                ChatBubble(message = msg, onOpenTask = onOpenTask)
            }
            if (pendingPlan != null) {
                item(key = "preflight_plan_card") {
                    PreFlightPlanEditorCard(
                        plan = pendingPlan,
                        onUpdate = onUpdatePendingPlan,
                        onExecute = onExecutePendingPlan,
                        onSaveWorkflow = onSavePendingPlanAsWorkflow,
                        onDismiss = onDismissPendingPlan
                    )
                }
            }
            if (streamingReply != null) {
                item(key = "streaming_bubble") {
                    StreamingBubble(text = streamingReply)
                }
            }
        }

        // Categorized Playbook Quick-Command Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PLAYBOOK_TEMPLATES.forEachIndexed { idx, tpl ->
                AssistChip(
                    onClick = { inputText = tpl.prompt },
                    leadingIcon = {
                        Text(
                            text = tpl.tag,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    },
                    label = {
                        Text(
                            text = tpl.prompt,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.widthIn(max = 200.dp)
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = SurfaceLayer1,
                        labelColor = PureWhite
                    ),
                    border = BorderStroke(1.dp, SurfaceBorder),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("quick_chip_$idx")
                )
            }
        }

        // Command composer bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp, top = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = {
                    Text(
                        when (commandMode) {
                            CommandMode.DREAM -> "Brainstorm strategy with XECUTION Core..."
                            CommandMode.PLAN -> "Generate an editable pre-flight plan..."
                            CommandMode.EXECUTE -> "Issue command to plan & execute..."
                        },
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                maxLines = 3,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = SurfaceLayer2,
                    unfocusedContainerColor = SurfaceLayer1,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = SurfaceBorder
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (inputText.isNotBlank() && !isAiBusy) {
                            val toSend = inputText
                            inputText = ""
                            onSendCommand(toSend)
                        }
                    }
                ),
                trailingIcon = {
                    IconButton(
                        onClick = {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(
                                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                                )
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your XECUTION command")
                            }
                            runCatching { voiceLauncher.launch(intent) }
                        },
                        modifier = Modifier.testTag("voice_input_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = "Voice command input",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("command_input_field")
            )

            Surface(
                onClick = {
                    if (inputText.isNotBlank() && !isAiBusy) {
                        val toSend = inputText
                        inputText = ""
                        onSendCommand(toSend)
                    }
                },
                enabled = inputText.isNotBlank() && !isAiBusy,
                shape = RoundedCornerShape(14.dp),
                color = if (inputText.isNotBlank() && !isAiBusy) {
                    MaterialTheme.colorScheme.primary
                } else {
                    SurfaceLayer2
                },
                modifier = Modifier
                    .size(52.dp)
                    .testTag("send_command_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isAiBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send command",
                            tint = if (inputText.isNotBlank()) PureWhite else TextMuted,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AgentRouteChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else SurfaceLayer2,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else SurfaceBorder
        ),
        modifier = Modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                Icons.Rounded.SmartToy,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else TextSecondary,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) PureWhite else TextSecondary
            )
        }
    }
}

@Composable
private fun PreFlightPlanEditorCard(
    plan: PendingCommandPlan,
    onUpdate: (PendingCommandPlan) -> Unit,
    onExecute: () -> Unit,
    onSaveWorkflow: () -> Unit,
    onDismiss: () -> Unit
) {
    var newStepText by remember(plan.title) { mutableStateOf("") }

    NeonCard(
        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
        backgroundColor = SurfaceLayer2,
        modifier = Modifier.testTag("preflight_plan_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusPill(label = "PRE-FLIGHT PLAN", color = MaterialTheme.colorScheme.primary, showDot = true)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                RiskBadge(risk = plan.riskLevel)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Dismiss plan", tint = TextSecondary, modifier = Modifier.size(18.dp))
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(plan.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = PureWhite)
        Text(
            text = "Agent: ${plan.agentName} · Scope: ${plan.scopeRequested}",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
        Spacer(Modifier.height(10.dp))

        plan.planSteps.forEachIndexed { idx, step ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "${idx + 1}.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = step,
                    style = MaterialTheme.typography.bodySmall,
                    color = PureWhite,
                    modifier = Modifier.weight(1f)
                )
                if (plan.planSteps.size > 1) {
                    IconButton(
                        onClick = {
                            val next = plan.planSteps.toMutableList().apply { removeAt(idx) }
                            onUpdate(plan.copy(planSteps = next))
                        }
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Remove step", tint = TextMuted, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = newStepText,
                onValueChange = { newStepText = it },
                placeholder = { Text("Add custom step...", color = TextMuted) },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = {
                    val trimmed = newStepText.trim()
                    if (trimmed.isNotBlank()) {
                        onUpdate(plan.copy(planSteps = plan.planSteps + trimmed))
                        newStepText = ""
                    }
                }
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add step", tint = MaterialTheme.colorScheme.primary)
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onExecute,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = PureWhite
                ),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("execute_preflight_plan_button")
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (plan.requiresApproval) "Submit for Approval" else "Execute Plan")
            }
            OutlinedButton(
                onClick = onSaveWorkflow,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("save_plan_as_workflow_button")
            ) {
                Icon(Icons.Rounded.AccountTree, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Save Flow")
            }
        }
    }
}

@Composable
private fun ChatBubble(
    message: ChatMessage,
    onOpenTask: (String) -> Unit
) {
    val isUser = message.senderRole == "user"
    val alignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
    val bubbleColor = if (isUser) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
    } else {
        SurfaceLayer1
    }
    val borderColor = if (isUser) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
    } else {
        SurfaceBorder
    }

    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = alignment) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isUser) 16.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 16.dp
            ),
            color = bubbleColor,
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (isUser) "OPERATOR" else "XECUTION.ORG CORE",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isUser) MaterialTheme.colorScheme.primary else PureWhite
                    )
                    if (!isUser && message.modelUsed.isNotBlank()) {
                        Text(
                            text = "· ${message.modelUsed}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = PureWhite
                )
                if (message.taskId.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    TextButton(
                        onClick = { onOpenTask(message.taskId) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("open_linked_task_button")
                    ) {
                        Icon(
                            Icons.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Inspect Task & Live Logs",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StreamingBubble(text: String) {
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = SurfaceLayer2,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 2.dp
                )
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = PureWhite
                )
            }
        }
    }
}
