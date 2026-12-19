package com.example.data

import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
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
import com.example.model.RiskLevel
import com.example.model.SafetyLevel
import com.example.model.TaskStatus
import com.example.model.UserProfile
import com.example.model.Workflow
import com.example.model.WorkflowStatus
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class XecutionRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        if (expectedUserId != null && uid != expectedUserId) {
            throw IllegalStateException("Signed-in user changed; refusing cross-user access.")
        }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private inline fun <reified T> observeSubcollection(
        uid: String,
        subcollection: String,
        crossinline sortKey: (T) -> Timestamp?
    ): Flow<List<T>> = flow {
        requireUserId(uid)
        val path = "users/$uid/$subcollection"
        emitAll(
            userDoc(uid).collection(subcollection)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        T::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { sortKey(it) ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeProfile(uid: String): Flow<UserProfile?> = flow {
        requireUserId(uid)
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeAgents(uid: String): Flow<List<Agent>> =
        observeSubcollection(uid, "agents") { it.updatedAt ?: it.createdAt }

    fun observeTasks(uid: String): Flow<List<ExecutionTask>> =
        observeSubcollection(uid, "tasks") { it.createdAt }

    fun observeWorkflows(uid: String): Flow<List<Workflow>> =
        observeSubcollection(uid, "workflows") { it.updatedAt ?: it.createdAt }

    fun observeApprovals(uid: String): Flow<List<ApprovalItem>> =
        observeSubcollection(uid, "approvals") { it.createdAt }

    fun observeMessages(uid: String): Flow<List<ChatMessage>> = flow {
        requireUserId(uid)
        val path = "users/$uid/messages"
        emitAll(
            userDoc(uid).collection("messages")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeFiles(uid: String): Flow<List<DataFileItem>> =
        observeSubcollection(uid, "files") { it.createdAt }

    fun observeNotifications(uid: String): Flow<List<NotificationItem>> =
        observeSubcollection(uid, "notifications") { it.createdAt }

    fun observeAuditLogs(uid: String): Flow<List<AuditLog>> =
        observeSubcollection(uid, "auditLogs") { it.createdAt }

    suspend fun ensureInitializedAndSeeded(
        uid: String,
        displayName: String,
        email: String
    ): Result<Unit> = runWrite(OperationType.WRITE, "users/$uid") {
        requireUserId(uid)
        val profileRef = userDoc(uid)
        val profileSnap = profileRef.get().await()
        if (!profileSnap.exists()) {
            val safeName = displayName.trim().ifBlank { "Operator" }.take(100)
            val profileMap = mutableMapOf<String, Any>(
                "userId" to uid,
                "displayName" to safeName,
                "role" to "operator",
                "selectedModel" to GeminiModelOption.HYDROGEN.modelId,
                "safetyLevel" to SafetyLevel.BALANCED.name,
                "emergencyStop" to false,
                "rateLimitPerMin" to 24L,
                "darkAccent" to AccentTheme.CYAN.name,
                "notificationsEnabled" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (email.isNotBlank()) {
                profileMap["email"] = email.take(200)
            }
            profileRef.set(profileMap).await()
        }

        val existingAgents = profileRef.collection("agents").limit(1).get().await()
        if (existingAgents.isEmpty) {
            seedWorkspaceData(uid)
        }
    }

    private suspend fun seedWorkspaceData(uid: String) {
        val batch = db.batch()
        val uRef = userDoc(uid)

        val agents = listOf(
            "agent_sentinel" to mapOf(
                "userId" to uid,
                "name" to "SENTINEL",
                "role" to "Security & Guardrail Monitor",
                "systemPrompt" to "Inspect commands for risk, enforce least-privilege scopes, and flag destructive changes for approval.",
                "status" to AgentStatus.ACTIVE.name,
                "tools" to listOf("Policy Scanner", "Audit Stream", "Threat Intel"),
                "permissions" to listOf("read:logs", "flag:approvals", "pause:tasks"),
                "accentHex" to "#10B981",
                "modelOverride" to GeminiModelOption.HYDROGEN.modelId,
                "tasksHandled" to 42L,
                "successRate" to 99L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            "agent_apex" to mapOf(
                "userId" to uid,
                "name" to "APEX",
                "role" to "Orchestration & Deployment Lead",
                "systemPrompt" to "Break complex operator commands into verifiable step-by-step execution plans and coordinate agents.",
                "status" to AgentStatus.ACTIVE.name,
                "tools" to listOf("Plan Engine", "Pipeline Runner", "Rollback Guard"),
                "permissions" to listOf("create:tasks", "run:workflows", "request:deploy"),
                "accentHex" to "#007BFF",
                "modelOverride" to GeminiModelOption.HYDROGEN.modelId,
                "tasksHandled" to 67L,
                "successRate" to 96L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            "agent_cipher" to mapOf(
                "userId" to uid,
                "name" to "CIPHER",
                "role" to "Data & Telemetry Analyst",
                "systemPrompt" to "Synthesize metrics, audit latency anomalies, and generate compact structured reports.",
                "status" to AgentStatus.ACTIVE.name,
                "tools" to listOf("Metrics Query", "CSV Parser", "Report Builder"),
                "permissions" to listOf("read:datasets", "write:reports"),
                "accentHex" to "#8B5CF6",
                "modelOverride" to GeminiModelOption.FLASH_LITE.modelId,
                "tasksHandled" to 31L,
                "successRate" to 94L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            "agent_nova" to mapOf(
                "userId" to uid,
                "name" to "NOVA",
                "role" to "Communications & Alerts",
                "systemPrompt" to "Draft concise incident briefs, operator summaries, and prioritized notification digests.",
                "status" to AgentStatus.IDLE.name,
                "tools" to listOf("Digest Synth", "Alert Router"),
                "permissions" to listOf("write:notifications", "read:tasks"),
                "accentHex" to "#F59E0B",
                "modelOverride" to GeminiModelOption.FLASH_LITE.modelId,
                "tasksHandled" to 19L,
                "successRate" to 98L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        agents.forEach { (id, map) ->
            batch.set(uRef.collection("agents").document(id), map)
        }

        val workflows = listOf(
            "wf_morning_brief" to mapOf(
                "userId" to uid,
                "name" to "Daily Command Briefing",
                "description" to "Scans overnight queue results, checks approval backlog, and builds an executive summary.",
                "trigger" to "Schedule",
                "schedule" to "Daily · 08:00 Local",
                "status" to WorkflowStatus.ACTIVE.name,
                "steps" to listOf("Collect completed task metrics", "Check pending approvals", "Detect anomaly spikes", "Publish briefing report"),
                "runCount" to 18L,
                "lastRunLabel" to "2h ago",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            "wf_release_guard" to mapOf(
                "userId" to uid,
                "name" to "Zero-Trust Release Gate",
                "description" to "Validates permissions, snapshots rollback state, and halts for operator sign-off before deployment.",
                "trigger" to "Event · High-Risk Task",
                "schedule" to "On demand",
                "status" to WorkflowStatus.ACTIVE.name,
                "steps" to listOf("Run policy preflight", "Verify backup integrity", "Request human approval", "Execute canary rollout", "Verify health probes"),
                "runCount" to 7L,
                "lastRunLabel" to "Yesterday",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            "wf_log_archive" to mapOf(
                "userId" to uid,
                "name" to "Telemetry Log Compaction",
                "description" to "Aggregates execution logs into structured weekly archives to keep storage clean.",
                "trigger" to "Schedule",
                "schedule" to "Weekly · Sunday 02:00",
                "status" to WorkflowStatus.PAUSED.name,
                "steps" to listOf("Index completed logs", "Redact sensitive headers", "Export JSON digest"),
                "runCount" to 5L,
                "lastRunLabel" to "4d ago",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        workflows.forEach { (id, map) ->
            batch.set(uRef.collection("workflows").document(id), map)
        }

        val tasks = listOf(
            "task_seed_done_1" to mapOf(
                "userId" to uid,
                "command" to "Scan edge telemetry endpoints and summarize latency anomalies.",
                "title" to "Edge Telemetry Latency Audit",
                "agentName" to "CIPHER",
                "agentId" to "agent_cipher",
                "status" to TaskStatus.COMPLETED.name,
                "riskLevel" to RiskLevel.LOW.name,
                "progress" to 100L,
                "planSteps" to listOf("Query edge latency percentiles", "Detect outliers > 180ms", "Generate summary digest"),
                "logs" to listOf(
                    "[14:02:11] CIPHER connected to telemetry feed",
                    "[14:02:14] Inspected 14 regional nodes (p95: 94ms)",
                    "[14:02:17] Flagged minor spike on node us-west-2 (192ms)",
                    "[14:02:20] Summary report saved to Files/Data"
                ),
                "resultSummary" to "13 of 14 nodes operating below 120ms p95. Isolated transient 192ms spike on us-west-2 resolved automatically.",
                "modelUsed" to GeminiModelOption.FLASH_LITE.modelId,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            "task_seed_appr_1" to mapOf(
                "userId" to uid,
                "command" to "Rotate staging service credentials and apply updated firewall policy.",
                "title" to "Staging Credential & Policy Rotation",
                "agentName" to "SENTINEL",
                "agentId" to "agent_sentinel",
                "status" to TaskStatus.AWAITING_APPROVAL.name,
                "riskLevel" to RiskLevel.HIGH.name,
                "progress" to 35L,
                "planSteps" to listOf("Snapshot existing staging rules", "Validate new key expiration window", "Rotate keys & update policy", "Run post-rotation smoke checks"),
                "logs" to listOf(
                    "[14:09:02] Preflight policy snapshot verified",
                    "[14:09:05] Scope requested: security:rotate-credentials",
                    "[14:09:05] PAUSED · Awaiting human-in-the-loop approval"
                ),
                "resultSummary" to "Paused at safety gate. Approve or reject inside Approvals.",
                "modelUsed" to GeminiModelOption.HYDROGEN.modelId,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            "task_seed_done_2" to mapOf(
                "userId" to uid,
                "command" to "Prepare weekly agent performance scorecard and tool utilization report.",
                "title" to "Agent Performance Scorecard",
                "agentName" to "APEX",
                "agentId" to "agent_apex",
                "status" to TaskStatus.COMPLETED.name,
                "riskLevel" to RiskLevel.LOW.name,
                "progress" to 100L,
                "planSteps" to listOf("Aggregate task counts per agent", "Compute success ratios", "Publish scorecard artifact"),
                "logs" to listOf(
                    "[13:40:01] Loaded 159 historical executions",
                    "[13:40:04] Overall fleet success rate: 96.8%",
                    "[13:40:06] Artifact exported to Files/Data"
                ),
                "resultSummary" to "Fleet throughput up 18% week-over-week with 96.8% completion rate across 4 configured agents.",
                "modelUsed" to GeminiModelOption.HYDROGEN.modelId,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        tasks.forEach { (id, map) ->
            batch.set(uRef.collection("tasks").document(id), map)
        }

        batch.set(
            uRef.collection("approvals").document("appr_seed_1"),
            mapOf(
                "userId" to uid,
                "taskId" to "task_seed_appr_1",
                "taskTitle" to "Staging Credential & Policy Rotation",
                "actionDescription" to "Rotate staging tokens and apply updated zero-trust ingress rules across 3 clusters.",
                "agentName" to "SENTINEL",
                "riskLevel" to RiskLevel.HIGH.name,
                "scopeRequested" to "security:rotate-credentials",
                "status" to ApprovalStatus.PENDING.name,
                "decisionNote" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        val files = listOf(
            "file_seed_1" to mapOf(
                "userId" to uid,
                "name" to "edge_latency_audit_q4.json",
                "mimeType" to "application/json",
                "sizeLabel" to "48 KB",
                "category" to FileCategory.REPORT.name,
                "sourceAgent" to "CIPHER",
                "previewSnippet" to "{ \"nodesChecked\": 14, \"p95Ms\": 94, \"alerts\": [\"us-west-2 spike 192ms\"] }",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            "file_seed_2" to mapOf(
                "userId" to uid,
                "name" to "agent_guardrail_policy.yaml",
                "mimeType" to "application/x-yaml",
                "sizeLabel" to "12 KB",
                "category" to FileCategory.CONFIG.name,
                "sourceAgent" to "SENTINEL",
                "previewSnippet" to "safetyTier: BALANCED\nrequireApprovalFor: [HIGH, deploy, rotate]\nmaxRatePerMin: 24",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            "file_seed_3" to mapOf(
                "userId" to uid,
                "name" to "fleet_metrics_snapshot.csv",
                "mimeType" to "text/csv",
                "sizeLabel" to "126 KB",
                "category" to FileCategory.DATASET.name,
                "sourceAgent" to "APEX",
                "previewSnippet" to "agent,tasks,success_rate\nSENTINEL,42,99%\nAPEX,67,96%\nCIPHER,31,94%\nNOVA,19,98%",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        files.forEach { (id, map) ->
            batch.set(uRef.collection("files").document(id), map)
        }

        val notifications = listOf(
            "notif_seed_1" to mapOf(
                "userId" to uid,
                "title" to "Approval Required · High Risk",
                "message" to "SENTINEL paused Staging Credential & Policy Rotation awaiting your sign-off.",
                "severity" to NotificationSeverity.WARNING.name,
                "category" to NotificationCategory.APPROVAL.name,
                "readFlag" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            "notif_seed_2" to mapOf(
                "userId" to uid,
                "title" to "Command Center Online",
                "message" to "4 agents initialized with Firestore sync and Gemini AI Logic.",
                "severity" to NotificationSeverity.SUCCESS.name,
                "category" to NotificationCategory.SYSTEM.name,
                "readFlag" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        notifications.forEach { (id, map) ->
            batch.set(uRef.collection("notifications").document(id), map)
        }

        batch.set(
            uRef.collection("messages").document("msg_seed_welcome"),
            mapOf(
                "userId" to uid,
                "senderRole" to "model",
                "text" to "XECUTION Core online. Give me a natural-language command to analyze, plan, and queue across your agent fleet — or tap a quick-action chip below. Sensitive operations are automatically routed through Approvals.",
                "modelUsed" to GeminiModelOption.HYDROGEN.modelId,
                "taskId" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        batch.set(
            uRef.collection("auditLogs").document("audit_seed_1"),
            mapOf(
                "userId" to uid,
                "actor" to "XECUTION Core",
                "action" to "WORKSPACE_INITIALIZED",
                "target" to "users/$uid",
                "detail" to "Provisioned 4 agents, 3 workflows, baseline safety policy, and approval queue.",
                "createdAt" to FieldValue.serverTimestamp()
            )
        )

        batch.commit().await()
    }

    suspend fun updateProfileSettings(
        uid: String,
        displayName: String? = null,
        selectedModel: String? = null,
        safetyLevel: String? = null,
        emergencyStop: Boolean? = null,
        rateLimitPerMin: Long? = null,
        darkAccent: String? = null,
        notificationsEnabled: Boolean? = null
    ): Result<Unit> = runWrite(OperationType.UPDATE, "users/$uid") {
        requireUserId(uid)
        val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
        displayName?.takeIf { it.isNotBlank() }?.let { updates["displayName"] = it.take(100) }
        selectedModel?.let { updates["selectedModel"] = it }
        safetyLevel?.let { updates["safetyLevel"] = it }
        emergencyStop?.let { updates["emergencyStop"] = it }
        rateLimitPerMin?.let { updates["rateLimitPerMin"] = it.coerceIn(1L, 120L) }
        darkAccent?.let { updates["darkAccent"] = it }
        notificationsEnabled?.let { updates["notificationsEnabled"] = it }
        userDoc(uid).update(updates).await()
    }

    suspend fun addChatMessage(
        uid: String,
        senderRole: String,
        text: String,
        modelUsed: String,
        taskId: String = ""
    ): Result<String> = runWrite(OperationType.CREATE, "users/$uid/messages") {
        requireUserId(uid)
        val docRef = userDoc(uid).collection("messages").document()
        docRef.set(
            mapOf(
                "userId" to uid,
                "senderRole" to senderRole,
                "text" to text.trim().ifBlank { "(empty)" }.take(8000),
                "modelUsed" to modelUsed.take(60),
                "taskId" to taskId.take(128),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        docRef.id
    }

    suspend fun clearChatHistory(uid: String): Result<Unit> = runWrite(OperationType.DELETE, "users/$uid/messages") {
        requireUserId(uid)
        val docs = userDoc(uid).collection("messages").get().await()
        val batch = db.batch()
        docs.documents.forEach { batch.delete(it.reference) }
        batch.commit().await()
    }

    suspend fun createTask(
        uid: String,
        command: String,
        title: String,
        agentName: String,
        agentId: String,
        status: TaskStatus,
        riskLevel: RiskLevel,
        planSteps: List<String>,
        initialLogs: List<String>,
        resultSummary: String,
        modelUsed: String
    ): Result<String> = runWrite(OperationType.CREATE, "users/$uid/tasks") {
        requireUserId(uid)
        val docRef = userDoc(uid).collection("tasks").document()
        docRef.set(
            mapOf(
                "userId" to uid,
                "command" to command.trim().take(1000).ifBlank { "Command" },
                "title" to title.trim().take(120).ifBlank { "Queued Command" },
                "agentName" to agentName.trim().take(60).ifBlank { "APEX" },
                "agentId" to agentId.take(128),
                "status" to status.name,
                "riskLevel" to riskLevel.name,
                "progress" to if (status == TaskStatus.COMPLETED) 100L else 0L,
                "planSteps" to planSteps.take(15).map { it.take(240) },
                "logs" to initialLogs.take(80).map { it.take(300) },
                "resultSummary" to resultSummary.take(2000),
                "modelUsed" to modelUsed.take(60),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        docRef.id
    }

    suspend fun updateTaskExecution(
        uid: String,
        taskId: String,
        status: TaskStatus,
        progress: Long,
        logs: List<String>,
        resultSummary: String? = null
    ): Result<Unit> = runWrite(OperationType.UPDATE, "users/$uid/tasks/$taskId") {
        requireUserId(uid)
        require(taskId.isNotBlank()) { "Task ID required" }
        val updates = mutableMapOf<String, Any>(
            "status" to status.name,
            "progress" to progress.coerceIn(0L, 100L),
            "logs" to logs.takeLast(80).map { it.take(300) },
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (resultSummary != null) {
            updates["resultSummary"] = resultSummary.take(2000)
        }
        userDoc(uid).collection("tasks").document(taskId).update(updates).await()
    }

    suspend fun deleteTask(uid: String, taskId: String): Result<Unit> =
        runWrite(OperationType.DELETE, "users/$uid/tasks/$taskId") {
            requireUserId(uid)
            userDoc(uid).collection("tasks").document(taskId).delete().await()
        }

    suspend fun createApproval(
        uid: String,
        taskId: String,
        taskTitle: String,
        actionDescription: String,
        agentName: String,
        riskLevel: RiskLevel,
        scopeRequested: String
    ): Result<String> = runWrite(OperationType.CREATE, "users/$uid/approvals") {
        requireUserId(uid)
        val docRef = userDoc(uid).collection("approvals").document()
        docRef.set(
            mapOf(
                "userId" to uid,
                "taskId" to taskId.take(128),
                "taskTitle" to taskTitle.take(120),
                "actionDescription" to actionDescription.take(500),
                "agentName" to agentName.take(60),
                "riskLevel" to riskLevel.name,
                "scopeRequested" to scopeRequested.take(120).ifBlank { "exec:sensitive" },
                "status" to ApprovalStatus.PENDING.name,
                "decisionNote" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        docRef.id
    }

    suspend fun resolveApproval(
        uid: String,
        approvalId: String,
        decision: ApprovalStatus,
        decisionNote: String
    ): Result<Unit> = runWrite(OperationType.UPDATE, "users/$uid/approvals/$approvalId") {
        requireUserId(uid)
        require(decision == ApprovalStatus.APPROVED || decision == ApprovalStatus.REJECTED)
        userDoc(uid).collection("approvals").document(approvalId).update(
            mapOf(
                "status" to decision.name,
                "decisionNote" to decisionNote.trim().take(300),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun saveAgent(
        uid: String,
        agentId: String?,
        name: String,
        role: String,
        systemPrompt: String,
        status: AgentStatus,
        tools: List<String>,
        permissions: List<String>,
        accentHex: String,
        modelOverride: String
    ): Result<Unit> = runWrite(
        if (agentId == null) OperationType.CREATE else OperationType.UPDATE,
        "users/$uid/agents/${agentId ?: "new"}"
    ) {
        requireUserId(uid)
        val col = userDoc(uid).collection("agents")
        val cleanName = name.trim().take(60).ifBlank { "AGENT" }
        val cleanRole = role.trim().take(100).ifBlank { "Specialist" }
        if (agentId == null) {
            col.document().set(
                mapOf(
                    "userId" to uid,
                    "name" to cleanName,
                    "role" to cleanRole,
                    "systemPrompt" to systemPrompt.trim().take(1500),
                    "status" to status.name,
                    "tools" to tools.take(12),
                    "permissions" to permissions.take(12),
                    "accentHex" to accentHex.take(9).ifBlank { "#007BFF" },
                    "modelOverride" to modelOverride.take(60),
                    "tasksHandled" to 0L,
                    "successRate" to 100L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            col.document(agentId).update(
                mapOf(
                    "name" to cleanName,
                    "role" to cleanRole,
                    "systemPrompt" to systemPrompt.trim().take(1500),
                    "status" to status.name,
                    "tools" to tools.take(12),
                    "permissions" to permissions.take(12),
                    "accentHex" to accentHex.take(9).ifBlank { "#007BFF" },
                    "modelOverride" to modelOverride.take(60),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun toggleAgentStatus(uid: String, agent: Agent, newStatus: AgentStatus): Result<Unit> =
        runWrite(OperationType.UPDATE, "users/$uid/agents/${agent.id}") {
            requireUserId(uid)
            userDoc(uid).collection("agents").document(agent.id).update(
                mapOf("status" to newStatus.name, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    suspend fun incrementAgentTasks(uid: String, agentId: String): Result<Unit> =
        runWrite(OperationType.UPDATE, "users/$uid/agents/$agentId") {
            requireUserId(uid)
            if (agentId.isNotBlank()) {
                userDoc(uid).collection("agents").document(agentId).update(
                    mapOf(
                        "tasksHandled" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }

    suspend fun deleteAgent(uid: String, agentId: String): Result<Unit> =
        runWrite(OperationType.DELETE, "users/$uid/agents/$agentId") {
            requireUserId(uid)
            userDoc(uid).collection("agents").document(agentId).delete().await()
        }

    suspend fun saveWorkflow(
        uid: String,
        workflowId: String?,
        name: String,
        description: String,
        trigger: String,
        schedule: String,
        status: WorkflowStatus,
        steps: List<String>
    ): Result<Unit> = runWrite(
        if (workflowId == null) OperationType.CREATE else OperationType.UPDATE,
        "users/$uid/workflows/${workflowId ?: "new"}"
    ) {
        requireUserId(uid)
        val col = userDoc(uid).collection("workflows")
        if (workflowId == null) {
            col.document().set(
                mapOf(
                    "userId" to uid,
                    "name" to name.trim().take(100).ifBlank { "Untitled Workflow" },
                    "description" to description.trim().take(500),
                    "trigger" to trigger.trim().take(100).ifBlank { "Manual" },
                    "schedule" to schedule.trim().take(100).ifBlank { "On demand" },
                    "status" to status.name,
                    "steps" to steps.filter { it.isNotBlank() }.take(20),
                    "runCount" to 0L,
                    "lastRunLabel" to "Never",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            col.document(workflowId).update(
                mapOf(
                    "name" to name.trim().take(100).ifBlank { "Untitled Workflow" },
                    "description" to description.trim().take(500),
                    "trigger" to trigger.trim().take(100).ifBlank { "Manual" },
                    "schedule" to schedule.trim().take(100).ifBlank { "On demand" },
                    "status" to status.name,
                    "steps" to steps.filter { it.isNotBlank() }.take(20),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun markWorkflowTriggered(uid: String, workflowId: String, status: WorkflowStatus? = null): Result<Unit> =
        runWrite(OperationType.UPDATE, "users/$uid/workflows/$workflowId") {
            requireUserId(uid)
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (status != null) {
                updates["status"] = status.name
            } else {
                updates["runCount"] = FieldValue.increment(1L)
                updates["lastRunLabel"] = "Just now"
            }
            userDoc(uid).collection("workflows").document(workflowId).update(updates).await()
        }

    suspend fun deleteWorkflow(uid: String, workflowId: String): Result<Unit> =
        runWrite(OperationType.DELETE, "users/$uid/workflows/$workflowId") {
            requireUserId(uid)
            userDoc(uid).collection("workflows").document(workflowId).delete().await()
        }

    suspend fun addFileItem(
        uid: String,
        name: String,
        mimeType: String,
        sizeLabel: String,
        category: FileCategory,
        sourceAgent: String,
        previewSnippet: String
    ): Result<Unit> = runWrite(OperationType.CREATE, "users/$uid/files") {
        requireUserId(uid)
        userDoc(uid).collection("files").document().set(
            mapOf(
                "userId" to uid,
                "name" to name.trim().take(140).ifBlank { "artifact.txt" },
                "mimeType" to mimeType.trim().take(100).ifBlank { "application/octet-stream" },
                "sizeLabel" to sizeLabel.trim().take(40).ifBlank { "1 KB" },
                "category" to category.name,
                "sourceAgent" to sourceAgent.trim().take(60).ifBlank { "Operator" },
                "previewSnippet" to previewSnippet.take(1000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun deleteFile(uid: String, fileId: String): Result<Unit> =
        runWrite(OperationType.DELETE, "users/$uid/files/$fileId") {
            requireUserId(uid)
            userDoc(uid).collection("files").document(fileId).delete().await()
        }

    suspend fun addNotification(
        uid: String,
        title: String,
        message: String,
        severity: NotificationSeverity,
        category: NotificationCategory
    ): Result<Unit> = runWrite(OperationType.CREATE, "users/$uid/notifications") {
        requireUserId(uid)
        userDoc(uid).collection("notifications").document().set(
            mapOf(
                "userId" to uid,
                "title" to title.trim().take(120).ifBlank { "Alert" },
                "message" to message.trim().take(500),
                "severity" to severity.name,
                "category" to category.name,
                "readFlag" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun markNotificationRead(uid: String, notificationId: String): Result<Unit> =
        runWrite(OperationType.UPDATE, "users/$uid/notifications/$notificationId") {
            requireUserId(uid)
            userDoc(uid).collection("notifications").document(notificationId).update(
                mapOf("readFlag" to true, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    suspend fun markAllNotificationsRead(uid: String, ids: List<String>): Result<Unit> =
        runWrite(OperationType.UPDATE, "users/$uid/notifications") {
            requireUserId(uid)
            val batch = db.batch()
            ids.forEach { id ->
                batch.update(
                    userDoc(uid).collection("notifications").document(id),
                    mapOf("readFlag" to true, "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            batch.commit().await()
        }

    suspend fun deleteNotification(uid: String, notificationId: String): Result<Unit> =
        runWrite(OperationType.DELETE, "users/$uid/notifications/$notificationId") {
            requireUserId(uid)
            userDoc(uid).collection("notifications").document(notificationId).delete().await()
        }

    suspend fun appendAuditLog(
        uid: String,
        actor: String,
        action: String,
        target: String,
        detail: String
    ): Result<Unit> = runWrite(OperationType.CREATE, "users/$uid/auditLogs") {
        requireUserId(uid)
        userDoc(uid).collection("auditLogs").document().set(
            mapOf(
                "userId" to uid,
                "actor" to actor.trim().take(80).ifBlank { "Operator" },
                "action" to action.trim().take(120).ifBlank { "EVENT" },
                "target" to target.trim().take(160).ifBlank { "system" },
                "detail" to detail.trim().take(500),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    private suspend fun <T> runWrite(
        op: OperationType,
        path: String,
        block: suspend () -> T
    ): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }
}
