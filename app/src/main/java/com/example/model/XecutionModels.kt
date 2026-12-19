package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class TaskStatus(val label: String) {
    PENDING("Pending"),
    AWAITING_APPROVAL("Approval"),
    RUNNING("Running"),
    PAUSED("Paused"),
    COMPLETED("Completed"),
    FAILED("Failed"),
    CANCELLED("Cancelled");

    companion object {
        fun safeParse(raw: String): TaskStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class RiskLevel(val label: String) {
    LOW("Low Risk"),
    MEDIUM("Medium"),
    HIGH("High Risk");

    companion object {
        fun safeParse(raw: String): RiskLevel =
            entries.firstOrNull { it.name == raw } ?: LOW
    }
}

enum class AgentStatus(val label: String) {
    ACTIVE("Active"),
    PAUSED("Paused"),
    IDLE("Idle");

    companion object {
        fun safeParse(raw: String): AgentStatus =
            entries.firstOrNull { it.name == raw } ?: IDLE
    }
}

enum class WorkflowStatus(val label: String) {
    ACTIVE("Active"),
    PAUSED("Paused"),
    DRAFT("Draft");

    companion object {
        fun safeParse(raw: String): WorkflowStatus =
            entries.firstOrNull { it.name == raw } ?: DRAFT
    }
}

enum class ApprovalStatus(val label: String) {
    PENDING("Pending"),
    APPROVED("Approved"),
    REJECTED("Rejected");

    companion object {
        fun safeParse(raw: String): ApprovalStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class SafetyLevel(val label: String, val description: String) {
    STRICT("Strict", "Requires human approval for medium & high-risk actions"),
    BALANCED("Balanced", "Auto-runs low/medium tasks; gates destructive actions"),
    AUTONOMOUS("Autonomous", "High autonomy; only blocks irreversible critical ops");

    companion object {
        fun safeParse(raw: String): SafetyLevel =
            entries.firstOrNull { it.name == raw } ?: BALANCED
    }
}

enum class AccentTheme(val label: String, val hex: Long) {
    CYAN("Exec Blue", 0xFF007BFF),
    EMERALD("Emerald", 0xFF10B981),
    VIOLET("Violet", 0xFF8B5CF6),
    AMBER("Amber", 0xFFF59E0B);

    companion object {
        fun safeParse(raw: String): AccentTheme =
            entries.firstOrNull { it.name == raw } ?: CYAN
    }
}

enum class GeminiModelOption(
    val modelId: String,
    val displayName: String,
    val subtitle: String
) {
    HYDROGEN(
        modelId = "gemini-4-hydrogen",
        displayName = "Gemini 4 Hydrogen",
        subtitle = "Default · Balanced reasoning & speed"
    ),
    FLASH_LITE(
        modelId = "gemini-3.5-flash-lite",
        displayName = "Gemini 3.5 Flash-Lite",
        subtitle = "Ultra-fast interactive responses"
    ),
    FLASH_38(
        modelId = "gemini-3.8-flash",
        displayName = "Gemini 3.8 Flash",
        subtitle = "High-throughput workflow planning"
    );

    companion object {
        fun fromModelId(id: String): GeminiModelOption =
            entries.firstOrNull { it.modelId == id } ?: HYDROGEN
    }
}

enum class FileCategory(val label: String) {
    REPORT("Report"),
    DATASET("Dataset"),
    CONFIG("Config"),
    LOG("Log"),
    MEDIA("Media");

    companion object {
        fun safeParse(raw: String): FileCategory =
            entries.firstOrNull { it.name == raw } ?: REPORT
    }
}

enum class NotificationSeverity(val label: String) {
    INFO("Info"),
    SUCCESS("Success"),
    WARNING("Warning"),
    CRITICAL("Critical");

    companion object {
        fun safeParse(raw: String): NotificationSeverity =
            entries.firstOrNull { it.name == raw } ?: INFO
    }
}

enum class NotificationCategory(val label: String) {
    EXECUTION("Execution"),
    APPROVAL("Approval"),
    SECURITY("Security"),
    SYSTEM("System"),
    AGENT("Agent");

    companion object {
        fun safeParse(raw: String): NotificationCategory =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Operator",
    val email: String = "",
    val role: String = "operator",
    val selectedModel: String = GeminiModelOption.HYDROGEN.modelId,
    val safetyLevel: String = SafetyLevel.BALANCED.name,
    val emergencyStop: Boolean = false,
    val rateLimitPerMin: Long = 24L,
    val darkAccent: String = AccentTheme.CYAN.name,
    val notificationsEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Agent(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val role: String = "",
    val systemPrompt: String = "",
    val status: String = AgentStatus.ACTIVE.name,
    val tools: List<String> = emptyList(),
    val permissions: List<String> = emptyList(),
    val accentHex: String = "#007BFF",
    val modelOverride: String = "",
    val tasksHandled: Long = 0L,
    val successRate: Long = 100L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExecutionTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val command: String = "",
    val title: String = "",
    val agentName: String = "CORE",
    val agentId: String = "",
    val status: String = TaskStatus.PENDING.name,
    val riskLevel: String = RiskLevel.LOW.name,
    val progress: Long = 0L,
    val planSteps: List<String> = emptyList(),
    val logs: List<String> = emptyList(),
    val resultSummary: String = "",
    val modelUsed: String = GeminiModelOption.HYDROGEN.modelId,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Workflow(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val description: String = "",
    val trigger: String = "Manual",
    val schedule: String = "On demand",
    val status: String = WorkflowStatus.ACTIVE.name,
    val steps: List<String> = emptyList(),
    val runCount: Long = 0L,
    val lastRunLabel: String = "Never",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ApprovalItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val taskId: String = "",
    val taskTitle: String = "",
    val actionDescription: String = "",
    val agentName: String = "",
    val riskLevel: String = RiskLevel.HIGH.name,
    val scopeRequested: String = "",
    val status: String = ApprovalStatus.PENDING.name,
    val decisionNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val senderRole: String = "user",
    val text: String = "",
    val modelUsed: String = "",
    val taskId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DataFileItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val mimeType: String = "text/plain",
    val sizeLabel: String = "0 KB",
    val category: String = FileCategory.REPORT.name,
    val sourceAgent: String = "Operator",
    val previewSnippet: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val severity: String = NotificationSeverity.INFO.name,
    val category: String = NotificationCategory.SYSTEM.name,
    val readFlag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val actor: String = "",
    val action: String = "",
    val target: String = "",
    val detail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class GeneratedCommandPlan(
    val title: String,
    val reply: String,
    val agentRole: String,
    val riskLevel: RiskLevel,
    val requiresApproval: Boolean,
    val scopeRequested: String,
    val planSteps: List<String>,
    val expectedOutcome: String,
    val modelUsed: String
)

data class PendingCommandPlan(
    val command: String,
    val title: String,
    val reply: String,
    val agentId: String,
    val agentName: String,
    val riskLevel: RiskLevel,
    val requiresApproval: Boolean,
    val scopeRequested: String,
    val planSteps: List<String>,
    val expectedOutcome: String,
    val modelUsed: String
)

data class OpsBriefing(
    val headline: String,
    val statusTag: String,
    val bullets: List<String>,
    val recommendedCommand: String,
    val modelUsed: String
)

data class EcosystemApp(
    val prefix: String,
    val suffix: String,
    val url: String,
    val tagline: String
)

val XECUTION_ECOSYSTEM = listOf(
    EcosystemApp("CARBON", ".XECUTION.ORG", "https://carbon.xecution.org", "Carbon & Sustainability Ops"),
    EcosystemApp("NTH", ".XECUTION.ORG", "https://nth.xecution.org", "Next-Gen Compute Node"),
    EcosystemApp("TRUST", ".XECUTION.ORG", "https://trust.xecution.org", "Zero-Trust Compliance & Verification"),
    EcosystemApp("DIVINATIONTAROT", ".APP", "https://divinationtarot.app", "Interactive AI Tarot Experience"),
    EcosystemApp("PATENTFLOW", ".AI", "https://patentflow.ai", "AI Patent Intelligence & Workflows"),
    EcosystemApp("SLABAI", ".IO", "https://slabai.io", "Collectibles Grading & Vision AI"),
    EcosystemApp("GANGSTOCKINGS", ".COM", "https://gangstockings.com", "Digital Commerce Brand")
)

