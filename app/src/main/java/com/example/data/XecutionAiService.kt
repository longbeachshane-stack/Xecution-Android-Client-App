package com.example.data

import android.util.Log
import com.example.model.Agent
import com.example.model.ChatMessage
import com.example.model.GeminiModelOption
import com.example.model.GeneratedCommandPlan
import com.example.model.OpsBriefing
import com.example.model.RiskLevel
import com.example.model.SafetyLevel
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "XecutionAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

private val SYSTEM_INSTRUCTION = content("system") {
    text(
        "You are XECUTION Core, a crisp, authoritative futuristic AI command-center orchestrator. " +
            "You convert operator natural-language commands into actionable, safe, structured execution plans " +
            "across specialized AI agents. Always respect safety guardrails, explicitly flag destructive, " +
            "credential, financial, or production-mutating actions as HIGH risk requiring human approval, " +
            "and keep responses concise, technical, and clear."
    )
}

class XecutionAiService {

    private val commandPlanSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short 3-6 word execution task title"),
            "reply" to Schema.string(description = "Concise conversational confirmation for the command chat"),
            "agentRole" to Schema.string(description = "Suggested agent name such as SENTINEL, APEX, CIPHER, or NOVA"),
            "riskLevel" to Schema.enumeration(
                values = listOf("LOW", "MEDIUM", "HIGH"),
                description = "Operational risk level of the command"
            ),
            "requiresApproval" to Schema.boolean(description = "True if human-in-the-loop approval is required before executing"),
            "scopeRequested" to Schema.string(description = "Least-privilege scope string, e.g. read:telemetry or deploy:edge"),
            "planSteps" to Schema.array(
                items = Schema.string(),
                description = "3 to 6 concrete ordered execution steps"
            ),
            "expectedOutcome" to Schema.string(description = "Short expected result summary upon completion")
        )
    )

    private val opsBriefingSchema = Schema.obj(
        properties = mapOf(
            "headline" to Schema.string(description = "Sharp 4-8 word operational executive headline"),
            "statusTag" to Schema.enumeration(
                values = listOf("OPTIMAL", "ATTENTION", "ACTION NEEDED"),
                description = "Overall operational health tag"
            ),
            "bullets" to Schema.array(
                items = Schema.string(),
                description = "Exactly 3 concise executive operational insights based on live metrics"
            ),
            "recommendedCommand" to Schema.string(description = "One concrete natural-language command the operator can run next")
        )
    )

    private fun thinkingLevelFor(modelId: String): ThinkingLevel =
        when (modelId) {
            GeminiModelOption.FLASH_LITE.modelId -> ThinkingLevel.MINIMAL
            else -> ThinkingLevel.LOW
        }

    private fun createPlanModel(modelId: String): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelId,
            systemInstruction = SYSTEM_INSTRUCTION,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = commandPlanSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = thinkingLevelFor(modelId)
                }
            }
        )

    private fun createChatModel(modelId: String): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelId,
            systemInstruction = SYSTEM_INSTRUCTION,
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = thinkingLevelFor(modelId)
                }
            }
        )

    private val fallbackPlanModel by lazy {
        createPlanModel(GeminiModelOption.FLASH_LITE.modelId)
    }

    private val fallbackChatModel by lazy {
        createChatModel(GeminiModelOption.FLASH_LITE.modelId)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        primaryModelId: String,
        block: suspend (GenerativeModel, String) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary, primaryModelId) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model $primaryModelId timed out; failing over to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (primaryModelId == GeminiModelOption.FLASH_LITE.modelId || !isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model $primaryModelId transient failure; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) {
            block(fallback, GeminiModelOption.FLASH_LITE.modelId)
        }
    }

    suspend fun planCommand(
        command: String,
        preferredModelId: String,
        safetyLevel: SafetyLevel,
        agents: List<Agent>,
        recentHistory: List<ChatMessage>,
        targetAgent: Agent? = null,
        onStreamingText: (String) -> Unit
    ): GeneratedCommandPlan {
        val primary = createPlanModel(preferredModelId)
        val agentSummary = agents.joinToString("\n") {
            "- ${it.name} (${it.role}) [status=${it.status}, permissions=${it.permissions.joinToString()}]"
        }
        val historyContext = recentHistory.takeLast(6).joinToString("\n") { msg ->
            "${msg.senderRole.uppercase()}: ${msg.text.take(280)}"
        }
        val routingHint = if (targetAgent != null) {
            "Preferred Target Agent: ${targetAgent.name} (${targetAgent.role}). Assign agentRole to '${targetAgent.name}' and tailor steps to its tools (${targetAgent.tools.joinToString()})."
        } else {
            "Select the best matching agentRole from Available Agents."
        }
        val prompt = """
            Safety Tier: ${safetyLevel.name} (${safetyLevel.description})
            $routingHint
            Available Agents:
            $agentSummary

            Recent Thread:
            $historyContext

            Operator Command:
            $command

            Produce the JSON execution plan matching the schema. Keep steps realistic, concise, and verifiable.
            Mark requiresApproval=true if Safety Tier is STRICT and risk is MEDIUM or HIGH, or if action involves deletion, deployment, production changes, secrets, or credential rotation.
        """.trimIndent()

        val (jsonString, usedModel) = runWithFallback(primary, fallbackPlanModel, preferredModelId) { model, modelId ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onStreamingText("Planning execution graph with $modelId...")
                }
            }
            buffer.toString() to modelId
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Gemini returned an empty command plan.")
        }

        val json = JSONObject(jsonString)
        val stepsArray = json.optJSONArray("planSteps")
        val steps = if (stepsArray != null) {
            (0 until stepsArray.length()).map { stepsArray.getString(it) }.filter { it.isNotBlank() }
        } else {
            listOf("Validate operator command", "Run target action", "Verify telemetry outcome")
        }

        val risk = RiskLevel.safeParse(json.optString("riskLevel", RiskLevel.LOW.name))
        val modelRequiresApproval = json.optBoolean("requiresApproval", false)
        val enforcedApproval = when (safetyLevel) {
            SafetyLevel.STRICT -> modelRequiresApproval || risk != RiskLevel.LOW
            SafetyLevel.BALANCED -> modelRequiresApproval || risk == RiskLevel.HIGH
            SafetyLevel.AUTONOMOUS -> modelRequiresApproval && risk == RiskLevel.HIGH
        }

        return GeneratedCommandPlan(
            title = json.optString("title", "Command Execution").take(120),
            reply = json.optString("reply", "Plan generated and queued for execution.").take(4000),
            agentRole = json.optString("agentRole", agents.firstOrNull()?.name ?: "APEX"),
            riskLevel = risk,
            requiresApproval = enforcedApproval,
            scopeRequested = json.optString("scopeRequested", "exec:command").take(120),
            planSteps = steps.take(10),
            expectedOutcome = json.optString("expectedOutcome", "Execution completed cleanly.").take(800),
            modelUsed = usedModel
        )
    }

    suspend fun chatReplyStream(
        userMessage: String,
        preferredModelId: String,
        history: List<ChatMessage>,
        onChunk: (String) -> Unit
    ): Pair<String, String> {
        val primary = createChatModel(preferredModelId)
        val formattedHistory: List<Content> = history
            .filter { it.senderRole == "user" || it.senderRole == "model" }
            .takeLast(12)
            .map { msg -> content(msg.senderRole) { text(msg.text) } }

        return runWithFallback(primary, fallbackChatModel, preferredModelId) { model, modelId ->
            val chat = model.startChat(history = formattedHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString() to modelId
        }
    }

    suspend fun generateResultSummary(
        command: String,
        logs: List<String>,
        expectedOutcome: String,
        preferredModelId: String
    ): String {
        val primary = createChatModel(preferredModelId)
        val prompt = """
            Write a crisp 2-sentence operational result summary for this completed command.
            Command: $command
            Expected Outcome: $expectedOutcome
            Execution Logs:
            ${logs.takeLast(8).joinToString("\n")}
        """.trimIndent()
        return runWithFallback(primary, fallbackChatModel, preferredModelId) { model, _ ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) buffer.append(delta)
            }
            buffer.toString().trim().ifBlank { expectedOutcome }
        }
    }

    suspend fun generateOpsBriefing(
        preferredModelId: String,
        activeAgents: Int,
        totalAgents: Int,
        runningTasks: Int,
        completedTasks: Int,
        failedTasks: Int,
        pendingApprovals: Int,
        emergencyStop: Boolean,
        recentAuditSummary: String
    ): OpsBriefing {
        val primary = Firebase.ai.generativeModel(
            modelName = preferredModelId,
            systemInstruction = SYSTEM_INSTRUCTION,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = opsBriefingSchema
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig {
                    thinkingLevel = thinkingLevelFor(preferredModelId)
                }
            }
        )
        val fallback = Firebase.ai.generativeModel(
            modelName = GeminiModelOption.FLASH_LITE.modelId,
            systemInstruction = SYSTEM_INSTRUCTION,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = opsBriefingSchema
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )
        val prompt = """
            Generate a crisp XECUTION.ORG executive operations briefing from live telemetry:
            - Emergency Stop: $emergencyStop
            - Agents: $activeAgents active of $totalAgents total
            - Tasks: $runningTasks running, $completedTasks completed, $failedTasks failed
            - Pending Human Approvals: $pendingApprovals
            - Recent Audit Activity:
            $recentAuditSummary
        """.trimIndent()

        val (jsonString, usedModel) = runWithFallback(primary, fallback, preferredModelId) { model, modelId ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) buffer.append(delta)
            }
            buffer.toString() to modelId
        }
        val json = JSONObject(jsonString)
        val arr = json.optJSONArray("bullets")
        val bullets = if (arr != null) {
            (0 until arr.length()).map { arr.getString(it) }.filter { it.isNotBlank() }
        } else {
            listOf("Fleet operating cleanly with live telemetry active.")
        }
        return OpsBriefing(
            headline = json.optString("headline", "Operations Nominal").take(100),
            statusTag = json.optString("statusTag", "OPTIMAL"),
            bullets = bullets.take(4),
            recommendedCommand = json.optString("recommendedCommand", "Audit active workflows and verify security posture"),
            modelUsed = usedModel
        )
    }
}
