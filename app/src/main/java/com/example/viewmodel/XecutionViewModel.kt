package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.XecutionAiService
import com.example.data.XecutionRepository
import com.example.model.AccentTheme
import com.example.model.Agent
import com.example.model.AgentStatus
import com.example.model.ApprovalItem
import com.example.model.ApprovalStatus
import com.example.model.AuditLog
import com.example.model.ChatMessage
import com.example.model.DataFileItem
import com.example.model.ExecutionTask
import com.example.model.FileCategory
import com.example.model.GeminiModelOption
import com.example.model.NotificationCategory
import com.example.model.NotificationItem
import com.example.model.NotificationSeverity
import com.example.model.OpsBriefing
import com.example.model.PendingCommandPlan
import com.example.model.RiskLevel
import com.example.model.SafetyLevel
import com.example.model.TaskStatus
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.Workflow
import com.example.model.WorkflowStatus
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "XecutionVM"
private const val STOP_TIMEOUT_MS = 5_000L

enum class CommandMode(val label: String) {
    DREAM("Dream"),
    PLAN("Plan"),
    EXECUTE("Execute")
}

class XecutionViewModel(
    private val repository: XecutionRepository,
    private val aiService: XecutionAiService,
    val currentUserId: String,
    private val initialDisplayName: String,
    private val initialEmail: String
) : ViewModel() {

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    private val _isAiBusy = MutableStateFlow(false)
    val isAiBusy: StateFlow<Boolean> = _isAiBusy.asStateFlow()

    private val _streamingReply = MutableStateFlow<String?>(null)
    val streamingReply: StateFlow<String?> = _streamingReply.asStateFlow()

    private val _aiError = MutableStateFlow<String?>(null)
    val aiError: StateFlow<String?> = _aiError.asStateFlow()

    private val _commandMode = MutableStateFlow(CommandMode.EXECUTE)
    val commandMode: StateFlow<CommandMode> = _commandMode.asStateFlow()

    private val _selectedAgentId = MutableStateFlow<String?>(null)
    val selectedAgentId: StateFlow<String?> = _selectedAgentId.asStateFlow()

    private val _pendingPlan = MutableStateFlow<PendingCommandPlan?>(null)
    val pendingPlan: StateFlow<PendingCommandPlan?> = _pendingPlan.asStateFlow()

    private val _opsBriefing = MutableStateFlow<OpsBriefing?>(null)
    val opsBriefing: StateFlow<OpsBriefing?> = _opsBriefing.asStateFlow()

    private val _isBriefingLoading = MutableStateFlow(false)
    val isBriefingLoading: StateFlow<Boolean> = _isBriefingLoading.asStateFlow()

    private val _selectedTaskIdForDetail = MutableStateFlow<String?>(null)
    val selectedTaskIdForDetail: StateFlow<String?> = _selectedTaskIdForDetail.asStateFlow()

    private val activeJobs = mutableMapOf<String, Job>()
    private val commandTimestamps = mutableListOf<Long>()

    private fun <T> Flow<T>.toUiStateFlow(initial: UiState<T> = UiState.Loading): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val rootError = fsError ?: error
                Log.w(TAG, "Stream error", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to sync data."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = initial
            )

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeProfile(currentUserId).toUiStateFlow()

    val agentsState: StateFlow<UiState<List<Agent>>> =
        repository.observeAgents(currentUserId).toUiStateFlow()

    val tasksState: StateFlow<UiState<List<ExecutionTask>>> =
        repository.observeTasks(currentUserId).toUiStateFlow()

    val workflowsState: StateFlow<UiState<List<Workflow>>> =
        repository.observeWorkflows(currentUserId).toUiStateFlow()

    val approvalsState: StateFlow<UiState<List<ApprovalItem>>> =
        repository.observeApprovals(currentUserId).toUiStateFlow()

    val messagesState: StateFlow<UiState<List<ChatMessage>>> =
        repository.observeMessages(currentUserId).toUiStateFlow()

    val filesState: StateFlow<UiState<List<DataFileItem>>> =
        repository.observeFiles(currentUserId).toUiStateFlow()

    val notificationsState: StateFlow<UiState<List<NotificationItem>>> =
        repository.observeNotifications(currentUserId).toUiStateFlow()

    val auditLogsState: StateFlow<UiState<List<AuditLog>>> =
        repository.observeAuditLogs(currentUserId).toUiStateFlow()

    val currentProfile: UserProfile
        get() = (profileState.value as? UiState.Success)?.data ?: UserProfile(
            userId = currentUserId,
            displayName = initialDisplayName.ifBlank { "Operator" },
            email = initialEmail
        )

    private val currentAgents: List<Agent>
        get() = (agentsState.value as? UiState.Success)?.data.orEmpty()

    private val currentTasks: List<ExecutionTask>
        get() = (tasksState.value as? UiState.Success)?.data.orEmpty()

    private val currentMessages: List<ChatMessage>
        get() = (messagesState.value as? UiState.Success)?.data.orEmpty()

    private val currentNotifications: List<NotificationItem>
        get() = (notificationsState.value as? UiState.Success)?.data.orEmpty()

    init {
        viewModelScope.launch {
            repository.ensureInitializedAndSeeded(
                uid = currentUserId,
                displayName = initialDisplayName,
                email = initialEmail
            ).onFailure { err ->
                emitToast("Sync warning: ${err.localizedMessage ?: "initialization failed"}")
            }
        }
    }

    fun setCommandMode(mode: CommandMode) {
        _commandMode.value = mode
    }

    fun selectTargetAgent(agentId: String?) {
        _selectedAgentId.value = agentId
    }

    fun updatePendingPlan(updated: PendingCommandPlan) {
        _pendingPlan.value = updated
    }

    fun dismissPendingPlan() {
        _pendingPlan.value = null
    }

    fun dismissAiError() {
        _aiError.value = null
    }

    fun openTaskDetail(taskId: String?) {
        _selectedTaskIdForDetail.value = taskId
    }

    private fun emitToast(message: String) {
        _toastEvents.tryEmit(message)
    }

    private fun timeStampTag(): String =
        SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())

    private fun enforceRateLimit(): Boolean {
        val now = System.currentTimeMillis()
        commandTimestamps.removeAll { now - it > 60_000L }
        val limit = currentProfile.rateLimitPerMin.toInt().coerceAtLeast(1)
        if (commandTimestamps.size >= limit) {
            emitToast("Rate limit reached ($limit/min). Wait a moment or adjust in Settings.")
            return false
        }
        commandTimestamps.add(now)
        return true
    }

    fun submitCommand(rawInput: String) {
        val input = rawInput.trim()
        if (input.isBlank() || _isAiBusy.value) return
        val mode = _commandMode.value
        if (currentProfile.emergencyStop && mode == CommandMode.EXECUTE) {
            emitToast("Emergency Stop is active. Resume system before executing commands.")
            return
        }
        if (!enforceRateLimit()) return

        _aiError.value = null
        _isAiBusy.value = true
        _streamingReply.value = "Connecting to ${GeminiModelOption.fromModelId(currentProfile.selectedModel).displayName}..."

        viewModelScope.launch {
            val preferredModel = currentProfile.selectedModel
            val safetyLevel = SafetyLevel.safeParse(currentProfile.safetyLevel)
            val pinnedAgent = _selectedAgentId.value?.let { id -> currentAgents.firstOrNull { it.id == id } }
            try {
                repository.addChatMessage(currentUserId, "user", input, preferredModel)

                if (mode == CommandMode.DREAM) {
                    val (reply, usedModel) = aiService.chatReplyStream(
                        userMessage = input,
                        preferredModelId = preferredModel,
                        history = currentMessages,
                        onChunk = { partial -> _streamingReply.value = partial }
                    )
                    val safeReply = reply.trim().ifBlank { "No response text returned." }
                    repository.addChatMessage(currentUserId, "model", safeReply, usedModel)
                    repository.appendAuditLog(
                        uid = currentUserId,
                        actor = currentProfile.displayName,
                        action = "DREAM_SESSION",
                        target = usedModel,
                        detail = input.take(120)
                    )
                } else {
                    val plan = aiService.planCommand(
                        command = input,
                        preferredModelId = preferredModel,
                        safetyLevel = safetyLevel,
                        agents = currentAgents,
                        recentHistory = currentMessages,
                        targetAgent = pinnedAgent,
                        onStreamingText = { status -> _streamingReply.value = status }
                    )

                    val assignedAgent = pinnedAgent
                        ?: currentAgents.firstOrNull { it.name.equals(plan.agentRole, ignoreCase = true) }
                        ?: currentAgents.firstOrNull { it.status == AgentStatus.ACTIVE.name }
                        ?: currentAgents.firstOrNull()

                    val agentName = assignedAgent?.name ?: plan.agentRole.uppercase().ifBlank { "APEX" }
                    val agentId = assignedAgent?.id.orEmpty()

                    val draftPlan = PendingCommandPlan(
                        command = input,
                        title = plan.title,
                        reply = plan.reply,
                        agentId = agentId,
                        agentName = agentName,
                        riskLevel = plan.riskLevel,
                        requiresApproval = plan.requiresApproval,
                        scopeRequested = plan.scopeRequested,
                        planSteps = plan.planSteps,
                        expectedOutcome = plan.expectedOutcome,
                        modelUsed = plan.modelUsed
                    )

                    if (mode == CommandMode.PLAN) {
                        _pendingPlan.value = draftPlan
                        repository.addChatMessage(
                            uid = currentUserId,
                            senderRole = "model",
                            text = "${plan.reply}\n\nPre-flight plan staged (${plan.planSteps.size} steps · $agentName). Review, edit steps, or launch below.",
                            modelUsed = plan.modelUsed
                        )
                        emitToast("Pre-flight plan ready to review & edit")
                    } else {
                        dispatchPlannedExecution(draftPlan)
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini command timed out", e)
                val msg = "Gemini request timed out. Please try again."
                _aiError.value = msg
                emitToast(msg)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini command failed", e)
                val msg = e.localizedMessage ?: "AI service unavailable. Verify App Check and network."
                _aiError.value = msg
                emitToast("AI error: $msg")
            } finally {
                _isAiBusy.value = false
                _streamingReply.value = null
            }
        }
    }

    fun confirmAndExecutePendingPlan() {
        val draft = _pendingPlan.value ?: return
        if (currentProfile.emergencyStop) {
            emitToast("Emergency Stop is active. Release it before executing.")
            return
        }
        _pendingPlan.value = null
        viewModelScope.launch {
            dispatchPlannedExecution(draft)
        }
    }

    fun savePendingPlanAsWorkflow() {
        val draft = _pendingPlan.value ?: return
        saveWorkflow(
            workflowId = null,
            name = draft.title,
            description = draft.command.take(400),
            trigger = "Manual",
            schedule = "On demand",
            status = WorkflowStatus.ACTIVE,
            steps = draft.planSteps.ifEmpty { listOf("Execute planned task") }
        )
        _pendingPlan.value = null
    }

    fun saveTaskAsWorkflow(task: ExecutionTask) {
        saveWorkflow(
            workflowId = null,
            name = task.title,
            description = task.command.take(400),
            trigger = "Manual",
            schedule = "On demand",
            status = WorkflowStatus.ACTIVE,
            steps = task.planSteps.ifEmpty { listOf("Execute task steps", "Verify outcome") }
        )
    }

    private suspend fun dispatchPlannedExecution(draft: PendingCommandPlan) {
        val initialStatus = if (draft.requiresApproval) {
            TaskStatus.AWAITING_APPROVAL
        } else {
            TaskStatus.PENDING
        }

        val initLogs = listOf(
            "[${timeStampTag()}] Command parsed by ${draft.modelUsed}",
            "[${timeStampTag()}] Assigned agent: ${draft.agentName} · Risk: ${draft.riskLevel.name}",
            if (draft.requiresApproval) {
                "[${timeStampTag()}] PAUSED at safety gate · Scope: ${draft.scopeRequested}"
            } else {
                "[${timeStampTag()}] Queued for execution (${draft.planSteps.size} steps)"
            }
        )

        val taskResult = repository.createTask(
            uid = currentUserId,
            command = draft.command,
            title = draft.title,
            agentName = draft.agentName,
            agentId = draft.agentId,
            status = initialStatus,
            riskLevel = draft.riskLevel,
            planSteps = draft.planSteps,
            initialLogs = initLogs,
            resultSummary = if (draft.requiresApproval) {
                "Awaiting human approval (${draft.scopeRequested})."
            } else {
                ""
            },
            modelUsed = draft.modelUsed
        )

        val taskId = taskResult.getOrNull().orEmpty()
        val formattedReply = buildString {
            append(draft.reply)
            append("\n\n")
            append("Assigned: ${draft.agentName} · Risk: ${draft.riskLevel.label}")
            if (draft.requiresApproval) {
                append(" · Approval Required")
            }
            append("\n")
            draft.planSteps.forEachIndexed { i, step ->
                append("${i + 1}. $step\n")
            }
        }.trim()

        repository.addChatMessage(
            uid = currentUserId,
            senderRole = "model",
            text = formattedReply,
            modelUsed = draft.modelUsed,
            taskId = taskId
        )

        if (taskId.isNotBlank() && draft.requiresApproval) {
            repository.createApproval(
                uid = currentUserId,
                taskId = taskId,
                taskTitle = draft.title,
                actionDescription = draft.command.take(400),
                agentName = draft.agentName,
                riskLevel = draft.riskLevel,
                scopeRequested = draft.scopeRequested
            )
            repository.addNotification(
                uid = currentUserId,
                title = "Approval Required · ${draft.title}",
                message = "${draft.agentName} requested scope '${draft.scopeRequested}'. Review in Approvals.",
                severity = NotificationSeverity.WARNING,
                category = NotificationCategory.APPROVAL
            )
            repository.appendAuditLog(
                uid = currentUserId,
                actor = draft.agentName,
                action = "APPROVAL_REQUESTED",
                target = draft.title,
                detail = "Risk=${draft.riskLevel.name} Scope=${draft.scopeRequested}"
            )
            emitToast("Action paused for approval in Approvals tab.")
        } else if (taskId.isNotBlank()) {
            repository.appendAuditLog(
                uid = currentUserId,
                actor = currentProfile.displayName,
                action = "TASK_QUEUED",
                target = draft.title,
                detail = "Agent=${draft.agentName} Steps=${draft.planSteps.size}"
            )
            emitToast("Queued: ${draft.title}")
            launchExecutionEngine(
                taskId = taskId,
                title = draft.title,
                command = draft.command,
                agentId = draft.agentId,
                agentName = draft.agentName,
                steps = draft.planSteps,
                existingLogs = initLogs,
                expectedOutcome = draft.expectedOutcome,
                modelUsed = draft.modelUsed
            )
        }
    }

    fun generateOpsBriefing() {
        if (_isBriefingLoading.value) return
        _isBriefingLoading.value = true
        viewModelScope.launch {
            try {
                val agents = currentAgents
                val tasks = currentTasks
                val approvals = (approvalsState.value as? UiState.Success)?.data.orEmpty()
                val auditLogs = (auditLogsState.value as? UiState.Success)?.data.orEmpty()
                val auditText = auditLogs.take(6).joinToString("\n") {
                    "- [${it.action}] ${it.actor} -> ${it.target}: ${it.detail}"
                }.ifBlank { "No recent audit entries." }

                val briefing = aiService.generateOpsBriefing(
                    preferredModelId = currentProfile.selectedModel,
                    activeAgents = agents.count { AgentStatus.safeParse(it.status) == AgentStatus.ACTIVE },
                    totalAgents = agents.size,
                    runningTasks = tasks.count { TaskStatus.safeParse(it.status) == TaskStatus.RUNNING },
                    completedTasks = tasks.count { TaskStatus.safeParse(it.status) == TaskStatus.COMPLETED },
                    failedTasks = tasks.count { TaskStatus.safeParse(it.status) == TaskStatus.FAILED },
                    pendingApprovals = approvals.count { ApprovalStatus.safeParse(it.status) == ApprovalStatus.PENDING },
                    emergencyStop = currentProfile.emergencyStop,
                    recentAuditSummary = auditText
                )
                _opsBriefing.value = briefing
                emitToast("AI Ops Briefing updated")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Ops briefing failed", e)
                emitToast("Briefing failed: ${e.localizedMessage ?: "AI unavailable"}")
            } finally {
                _isBriefingLoading.value = false
            }
        }
    }

    fun approveAllLowRisk() {
        val approvals = (approvalsState.value as? UiState.Success)?.data.orEmpty()
        val lowRiskPending = approvals.filter {
            ApprovalStatus.safeParse(it.status) == ApprovalStatus.PENDING &&
                RiskLevel.safeParse(it.riskLevel) == RiskLevel.LOW
        }
        if (lowRiskPending.isEmpty()) {
            emitToast("No pending low-risk approvals")
            return
        }
        lowRiskPending.forEach { item ->
            approveAction(item, "Batch approved (Low Risk)")
        }
    }

    private fun launchExecutionEngine(
        taskId: String,
        title: String,
        command: String,
        agentId: String,
        agentName: String,
        steps: List<String>,
        existingLogs: List<String>,
        expectedOutcome: String,
        modelUsed: String,
        startFromPercent: Long = 0L
    ) {
        activeJobs[taskId]?.cancel()
        val job = viewModelScope.launch {
            val safeSteps = steps.ifEmpty { listOf("Execute command", "Verify result") }
            val logs = existingLogs.toMutableList()
            val startIndex = ((startFromPercent / 100f) * safeSteps.size).toInt().coerceIn(0, safeSteps.lastIndex)

            try {
                for (index in startIndex until safeSteps.size) {
                    if (currentProfile.emergencyStop) {
                        logs.add("[${timeStampTag()}] HALTED · Global Emergency Stop active")
                        repository.updateTaskExecution(currentUserId, taskId, TaskStatus.PAUSED, ((index * 100L) / safeSteps.size), logs)
                        return@launch
                    }
                    val step = safeSteps[index]
                    val progress = (((index + 1).toFloat() / safeSteps.size) * 95f).toLong().coerceIn(10L, 95L)
                    logs.add("[${timeStampTag()}] [${index + 1}/${safeSteps.size}] $step")
                    repository.updateTaskExecution(
                        uid = currentUserId,
                        taskId = taskId,
                        status = TaskStatus.RUNNING,
                        progress = progress,
                        logs = logs
                    )
                    delay(1100L)
                }

                val summary = try {
                    aiService.generateResultSummary(command, logs, expectedOutcome, modelUsed)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    expectedOutcome.ifBlank { "Completed ${safeSteps.size} execution steps cleanly." }
                }

                logs.add("[${timeStampTag()}] COMPLETED · $summary".take(280))
                repository.updateTaskExecution(
                    uid = currentUserId,
                    taskId = taskId,
                    status = TaskStatus.COMPLETED,
                    progress = 100L,
                    logs = logs,
                    resultSummary = summary
                )
                repository.incrementAgentTasks(currentUserId, agentId)
                repository.addNotification(
                    uid = currentUserId,
                    title = "Completed · $title",
                    message = summary.take(240),
                    severity = NotificationSeverity.SUCCESS,
                    category = NotificationCategory.EXECUTION
                )
                repository.appendAuditLog(
                    uid = currentUserId,
                    actor = agentName,
                    action = "TASK_COMPLETED",
                    target = title,
                    detail = summary.take(220)
                )
                emitToast("Completed: $title")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logs.add("[${timeStampTag()}] FAILED · ${e.localizedMessage ?: "Execution error"}")
                repository.updateTaskExecution(
                    uid = currentUserId,
                    taskId = taskId,
                    status = TaskStatus.FAILED,
                    progress = 0L,
                    logs = logs,
                    resultSummary = e.localizedMessage ?: "Execution failed."
                )
                emitToast("Task failed: $title")
            } finally {
                activeJobs.remove(taskId)
            }
        }
        activeJobs[taskId] = job
    }

    fun pauseTask(task: ExecutionTask) {
        activeJobs[task.id]?.cancel()
        activeJobs.remove(task.id)
        viewModelScope.launch {
            val logs = task.logs + "[${timeStampTag()}] PAUSED by operator"
            repository.updateTaskExecution(currentUserId, task.id, TaskStatus.PAUSED, task.progress, logs)
            repository.appendAuditLog(currentUserId, currentProfile.displayName, "TASK_PAUSED", task.title, "Paused at ${task.progress}%")
            emitToast("Paused: ${task.title}")
        }
    }

    fun resumeOrRetryTask(task: ExecutionTask) {
        if (currentProfile.emergencyStop) {
            emitToast("Emergency Stop is active. Release it first.")
            return
        }
        val restartProgress = if (TaskStatus.safeParse(task.status) == TaskStatus.FAILED) 0L else task.progress
        val updatedLogs = task.logs + "[${timeStampTag()}] RESUMED by operator"
        launchExecutionEngine(
            taskId = task.id,
            title = task.title,
            command = task.command,
            agentId = task.agentId,
            agentName = task.agentName,
            steps = task.planSteps,
            existingLogs = updatedLogs,
            expectedOutcome = "All steps finished cleanly after operator resume.",
            modelUsed = task.modelUsed.ifBlank { currentProfile.selectedModel },
            startFromPercent = restartProgress
        )
        emitToast("Running: ${task.title}")
    }

    fun cancelTask(task: ExecutionTask) {
        activeJobs[task.id]?.cancel()
        activeJobs.remove(task.id)
        viewModelScope.launch {
            val logs = task.logs + "[${timeStampTag()}] CANCELLED by operator"
            repository.updateTaskExecution(
                currentUserId,
                task.id,
                TaskStatus.CANCELLED,
                task.progress,
                logs,
                resultSummary = "Cancelled by operator."
            )
            repository.appendAuditLog(currentUserId, currentProfile.displayName, "TASK_CANCELLED", task.title, "Cancelled from queue")
            emitToast("Cancelled: ${task.title}")
        }
    }

    fun deleteTask(task: ExecutionTask) {
        activeJobs[task.id]?.cancel()
        activeJobs.remove(task.id)
        viewModelScope.launch {
            repository.deleteTask(currentUserId, task.id)
            if (_selectedTaskIdForDetail.value == task.id) _selectedTaskIdForDetail.value = null
            emitToast("Removed task")
        }
    }

    fun approveAction(item: ApprovalItem, note: String) {
        viewModelScope.launch {
            val res = repository.resolveApproval(currentUserId, item.id, ApprovalStatus.APPROVED, note)
            if (res.isFailure) {
                emitToast("Could not approve: ${res.exceptionOrNull()?.localizedMessage}")
                return@launch
            }
            repository.appendAuditLog(
                currentUserId,
                currentProfile.displayName,
                "APPROVAL_GRANTED",
                item.taskTitle,
                note.ifBlank { "Scope ${item.scopeRequested} approved" }
            )
            val linkedTask = currentTasks.firstOrNull { it.id == item.taskId }
            if (linkedTask != null) {
                if (currentProfile.emergencyStop) {
                    emitToast("Approved! Release Emergency Stop to resume task.")
                } else {
                    launchExecutionEngine(
                        taskId = linkedTask.id,
                        title = linkedTask.title,
                        command = linkedTask.command,
                        agentId = linkedTask.agentId,
                        agentName = linkedTask.agentName,
                        steps = linkedTask.planSteps,
                        existingLogs = linkedTask.logs + "[${timeStampTag()}] APPROVED by ${currentProfile.displayName}",
                        expectedOutcome = "Approved sensitive operation executed and verified.",
                        modelUsed = linkedTask.modelUsed.ifBlank { currentProfile.selectedModel }
                    )
                    emitToast("Approved & executing: ${item.taskTitle}")
                }
            } else {
                emitToast("Approved: ${item.taskTitle}")
            }
        }
    }

    fun rejectAction(item: ApprovalItem, note: String) {
        viewModelScope.launch {
            val res = repository.resolveApproval(currentUserId, item.id, ApprovalStatus.REJECTED, note)
            if (res.isFailure) {
                emitToast("Could not reject: ${res.exceptionOrNull()?.localizedMessage}")
                return@launch
            }
            val linkedTask = currentTasks.firstOrNull { it.id == item.taskId }
            if (linkedTask != null) {
                repository.updateTaskExecution(
                    currentUserId,
                    linkedTask.id,
                    TaskStatus.CANCELLED,
                    linkedTask.progress,
                    linkedTask.logs + "[${timeStampTag()}] REJECTED by operator: ${note.ifBlank { "Policy declined" }}",
                    resultSummary = "Blocked at approval gate."
                )
            }
            repository.addNotification(
                currentUserId,
                "Action Rejected · ${item.taskTitle}",
                note.ifBlank { "Operator denied scope ${item.scopeRequested}." },
                NotificationSeverity.INFO,
                NotificationCategory.SECURITY
            )
            repository.appendAuditLog(
                currentUserId,
                currentProfile.displayName,
                "APPROVAL_REJECTED",
                item.taskTitle,
                note.ifBlank { "Scope ${item.scopeRequested} denied" }
            )
            emitToast("Rejected: ${item.taskTitle}")
        }
    }

    fun saveAgent(
        agentId: String?,
        name: String,
        role: String,
        systemPrompt: String,
        status: AgentStatus,
        tools: List<String>,
        permissions: List<String>,
        accentHex: String,
        modelOverride: String
    ) {
        viewModelScope.launch {
            repository.saveAgent(
                uid = currentUserId,
                agentId = agentId,
                name = name,
                role = role,
                systemPrompt = systemPrompt,
                status = status,
                tools = tools,
                permissions = permissions,
                accentHex = accentHex,
                modelOverride = modelOverride
            ).onSuccess {
                repository.appendAuditLog(
                    currentUserId,
                    currentProfile.displayName,
                    if (agentId == null) "AGENT_CREATED" else "AGENT_UPDATED",
                    name,
                    "Role=$role Permissions=${permissions.size}"
                )
                emitToast(if (agentId == null) "Created agent $name" else "Updated agent $name")
            }.onFailure {
                emitToast("Failed to save agent: ${it.localizedMessage}")
            }
        }
    }

    fun toggleAgentStatus(agent: Agent) {
        val next = if (AgentStatus.safeParse(agent.status) == AgentStatus.ACTIVE) {
            AgentStatus.PAUSED
        } else {
            AgentStatus.ACTIVE
        }
        viewModelScope.launch {
            repository.toggleAgentStatus(currentUserId, agent, next)
                .onSuccess { emitToast("${agent.name} → ${next.label}") }
        }
    }

    fun deleteAgent(agent: Agent) {
        viewModelScope.launch {
            repository.deleteAgent(currentUserId, agent.id)
                .onSuccess {
                    repository.appendAuditLog(currentUserId, currentProfile.displayName, "AGENT_DELETED", agent.name, "Removed from fleet")
                    emitToast("Deleted agent ${agent.name}")
                }
        }
    }

    fun saveWorkflow(
        workflowId: String?,
        name: String,
        description: String,
        trigger: String,
        schedule: String,
        status: WorkflowStatus,
        steps: List<String>
    ) {
        viewModelScope.launch {
            repository.saveWorkflow(currentUserId, workflowId, name, description, trigger, schedule, status, steps)
                .onSuccess {
                    repository.appendAuditLog(
                        currentUserId,
                        currentProfile.displayName,
                        if (workflowId == null) "WORKFLOW_CREATED" else "WORKFLOW_UPDATED",
                        name,
                        "Steps=${steps.size} Trigger=$trigger"
                    )
                    emitToast(if (workflowId == null) "Created workflow" else "Updated workflow")
                }
        }
    }

    fun toggleWorkflowStatus(workflow: Workflow) {
        val next = if (WorkflowStatus.safeParse(workflow.status) == WorkflowStatus.ACTIVE) {
            WorkflowStatus.PAUSED
        } else {
            WorkflowStatus.ACTIVE
        }
        viewModelScope.launch {
            repository.markWorkflowTriggered(currentUserId, workflow.id, status = next)
                .onSuccess { emitToast("${workflow.name} → ${next.label}") }
        }
    }

    fun runWorkflow(workflow: Workflow) {
        if (currentProfile.emergencyStop) {
            emitToast("Emergency Stop is active. Release it before running workflows.")
            return
        }
        viewModelScope.launch {
            repository.markWorkflowTriggered(currentUserId, workflow.id)
            val initLogs = listOf(
                "[${timeStampTag()}] Workflow triggered: ${workflow.name}",
                "[${timeStampTag()}] Trigger source: ${workflow.trigger}"
            )
            val agent = currentAgents.firstOrNull { it.status == AgentStatus.ACTIVE.name }
            val agentName = agent?.name ?: "APEX"
            val agentId = agent?.id.orEmpty()
            val taskId = repository.createTask(
                uid = currentUserId,
                command = "Run workflow: ${workflow.name} — ${workflow.description}",
                title = workflow.name,
                agentName = agentName,
                agentId = agentId,
                status = TaskStatus.RUNNING,
                riskLevel = RiskLevel.LOW,
                planSteps = workflow.steps.ifEmpty { listOf("Execute workflow steps", "Verify output") },
                initialLogs = initLogs,
                resultSummary = "",
                modelUsed = currentProfile.selectedModel
            ).getOrNull().orEmpty()
            if (taskId.isNotBlank()) {
                repository.appendAuditLog(currentUserId, currentProfile.displayName, "WORKFLOW_RUN", workflow.name, "Dispatched to queue")
                emitToast("Running workflow: ${workflow.name}")
                launchExecutionEngine(
                    taskId = taskId,
                    title = workflow.name,
                    command = "Execute workflow ${workflow.name}",
                    agentId = agentId,
                    agentName = agentName,
                    steps = workflow.steps,
                    existingLogs = initLogs,
                    expectedOutcome = "Workflow '${workflow.name}' completed all ${workflow.steps.size} steps.",
                    modelUsed = currentProfile.selectedModel
                )
            }
        }
    }

    fun deleteWorkflow(workflow: Workflow) {
        viewModelScope.launch {
            repository.deleteWorkflow(currentUserId, workflow.id)
                .onSuccess { emitToast("Deleted workflow") }
        }
    }

    fun toggleEmergencyStop(activate: Boolean) {
        viewModelScope.launch {
            if (activate) {
                activeJobs.values.forEach { it.cancel() }
                activeJobs.clear()
                currentTasks.filter { TaskStatus.safeParse(it.status) == TaskStatus.RUNNING }.forEach { task ->
                    repository.updateTaskExecution(
                        currentUserId,
                        task.id,
                        TaskStatus.PAUSED,
                        task.progress,
                        task.logs + "[${timeStampTag()}] EMERGENCY STOP triggered"
                    )
                }
            }
            repository.updateProfileSettings(currentUserId, emergencyStop = activate)
                .onSuccess {
                    repository.addNotification(
                        currentUserId,
                        if (activate) "EMERGENCY STOP ENGAGED" else "System Resumed",
                        if (activate) "All running executions have been paused immediately." else "Queue execution and command dispatch restored.",
                        if (activate) NotificationSeverity.CRITICAL else NotificationSeverity.SUCCESS,
                        NotificationCategory.SECURITY
                    )
                    repository.appendAuditLog(
                        currentUserId,
                        currentProfile.displayName,
                        if (activate) "EMERGENCY_STOP_ON" else "EMERGENCY_STOP_OFF",
                        "global",
                        if (activate) "Halted active execution engine" else "Resumed normal operations"
                    )
                    emitToast(if (activate) "Emergency Stop Engaged — All tasks paused" else "System Resumed")
                }
        }
    }

    fun updateSettings(
        displayName: String? = null,
        selectedModel: String? = null,
        safetyLevel: SafetyLevel? = null,
        rateLimitPerMin: Long? = null,
        accentTheme: AccentTheme? = null,
        notificationsEnabled: Boolean? = null
    ) {
        viewModelScope.launch {
            repository.updateProfileSettings(
                uid = currentUserId,
                displayName = displayName,
                selectedModel = selectedModel,
                safetyLevel = safetyLevel?.name,
                rateLimitPerMin = rateLimitPerMin,
                darkAccent = accentTheme?.name,
                notificationsEnabled = notificationsEnabled
            ).onSuccess {
                emitToast("Settings saved")
            }
        }
    }

    fun addImportedFile(
        name: String,
        mimeType: String,
        sizeLabel: String,
        category: FileCategory,
        previewSnippet: String
    ) {
        viewModelScope.launch {
            repository.addFileItem(
                uid = currentUserId,
                name = name,
                mimeType = mimeType,
                sizeLabel = sizeLabel,
                category = category,
                sourceAgent = currentProfile.displayName,
                previewSnippet = previewSnippet
            ).onSuccess {
                repository.appendAuditLog(currentUserId, currentProfile.displayName, "FILE_IMPORTED", name, "$sizeLabel · $mimeType")
                emitToast("Added $name")
            }
        }
    }

    fun deleteFile(file: DataFileItem) {
        viewModelScope.launch {
            repository.deleteFile(currentUserId, file.id)
                .onSuccess { emitToast("Removed ${file.name}") }
        }
    }

    fun markNotificationRead(item: NotificationItem) {
        if (item.readFlag) return
        viewModelScope.launch {
            repository.markNotificationRead(currentUserId, item.id)
        }
    }

    fun markAllNotificationsRead() {
        val unreadIds = currentNotifications.filter { !it.readFlag }.map { it.id }
        if (unreadIds.isEmpty()) return
        viewModelScope.launch {
            repository.markAllNotificationsRead(currentUserId, unreadIds)
                .onSuccess { emitToast("All alerts marked read") }
        }
    }

    fun deleteNotification(item: NotificationItem) {
        viewModelScope.launch {
            repository.deleteNotification(currentUserId, item.id)
        }
    }

    fun clearChat() {
        viewModelScope.launch {
            repository.clearChatHistory(currentUserId)
                .onSuccess {
                    repository.addChatMessage(
                        currentUserId,
                        "model",
                        "Session cleared. Ready for your next command.",
                        currentProfile.selectedModel
                    )
                    emitToast("Chat history cleared")
                }
        }
    }

    override fun onCleared() {
        super.onCleared()
        activeJobs.values.forEach { it.cancel() }
        activeJobs.clear()
    }
}
