package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.ui.components.NeonCard
import com.example.ui.components.StatusPill
import com.example.ui.components.XecutionBrandLockup
import com.example.ui.theme.ExecutionBlue
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextSecondary

@Composable
fun BlueprintScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)

    val checklist = remember {
        mutableStateListOf(
            "Firebase Auth (Google Sign-In via Credential Manager)" to true,
            "Cloud Firestore Enterprise database + owner-isolated rules" to true,
            "Firebase AI Logic (Gemini 4 Hydrogen + 3.5 Flash-Lite failover)" to true,
            "App Check debug secret commit() & release reCAPTCHA wired" to true,
            "Adaptive phone NavigationBar & tablet NavigationRail" to true,
            "Zero-permission voice input & Storage Access Framework picker" to true,
            "Play Creator Program compliance & custom adaptive icon" to true,
            "Production release signing & Play Console internal track upload" to false
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            NeonCard(borderColor = ExecutionBlue.copy(alpha = 0.45f)) {
                StatusPill(label = "DELIVERABLE · MEDIAKIT ALIGNED", color = ExecutionBlue, showDot = true)
                Spacer(Modifier.height(10.dp))
                XecutionBrandLockup(markSize = 26.dp, showTagline = true, accentColor = ExecutionBlue)
                Spacer(Modifier.height(10.dp))
                Text(
                    "Full-stack architecture & brand blueprint: Obsidian Black (#0B0B0B), Execution Blue (#007BFF), Titanium Gray (#9CA3AF), Pure White (#FFFFFF), Montserrat typography, backed by Firebase Enterprise Firestore & Gemini AI Logic.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        item {
            BlueprintSection(
                title = "1. System Architecture",
                badge = "MVVM + FLOW",
                accent = NeonCyan,
                code = """
                    UI (Jetpack Compose M3)
                      └─ XecutionViewModel (keyed by auth UID)
                           ├─ XecutionAiService (Firebase AI Logic + App Check)
                           │    ├─ Primary: gemini-4-hydrogen (LOW thinking)
                           │    └─ Failover: gemini-3.5-flash-lite (MINIMAL)
                           └─ XecutionRepository (Named Firestore DB)
                                └─ Zero-Trust Rules + Immutable Audit Log
                """.trimIndent()
            )
        }

        item {
            BlueprintSection(
                title = "2. Frontend Screens (10 Views)",
                badge = "COMPOSE",
                accent = NeonViolet,
                body = "• AuthScreen — Google Sign-In via Credential Manager\n" +
                    "• CommandScreen — Multi-turn Gemini chat, voice intent, quick chips\n" +
                    "• DashboardScreen — Live hero, Emergency Stop, KPI tiles, Canvas charts\n" +
                    "• AgentsScreen — CRUD agents with roles, tools, permission scopes\n" +
                    "• WorkflowsScreen — Visual step builder, schedules, Run Now\n" +
                    "• QueueScreen — Live progress bars, streaming logs, Detail drawer\n" +
                    "• ApprovalsScreen — Human-in-the-loop approve/reject gates\n" +
                    "• FilesScreen — Zero-permission document picker & preview\n" +
                    "• NotificationsScreen — Alerts feed & immutable audit log\n" +
                    "• SettingsScreen — Model, safety tier, rate limit, theme, Blueprint"
            )
        }

        item {
            BlueprintSection(
                title = "3. Firestore Collections & Security Rules",
                badge = "ZERO-TRUST",
                accent = NeonEmerald,
                code = """
                    /users/{uid}                  (role locked to operator)
                    /users/{uid}/agents/{id}      (tools & permission scopes)
                    /users/{uid}/tasks/{id}       (plans, progress, logs)
                    /users/{uid}/workflows/{id}   (step lists, schedules)
                    /users/{uid}/approvals/{id}   (terminal state locked)
                    /users/{uid}/messages/{id}    (multi-turn chat history)
                    /users/{uid}/files/{id}       (indexed artifact metadata)
                    /users/{uid}/notifications/{id}
                    /users/{uid}/auditLogs/{id}   (append-only; no updates)
                """.trimIndent()
            )
        }

        item {
            BlueprintSection(
                title = "4. Android Native & Portability Roadmap",
                badge = "KOTLIN",
                accent = NeonCyan,
                body = "Already built as 100% native Kotlin + Jetpack Compose targeting edge-to-edge Android 16+. " +
                    "To mirror on web/PWA: keep Firestore rules & JSON schemas identical, swap Credential Manager " +
                    "for Firebase Web Auth, and wrap via Capacitor or Compose Multiplatform (Android + Desktop + Wasm)."
            )
        }

        item {
            BlueprintSection(
                title = "5. Secrets & Environment Variables",
                badge = "NO CLIENT KEY",
                accent = NeonEmerald,
                body = "• GEMINI_API_KEY: NOT needed — Gemini runs via Firebase AI Logic with App Check attestation.\n" +
                    "• google-services.json: Generated automatically during Firebase provisioning.\n" +
                    "• firestore_database_id & recaptcha_site_key: Stored in firebase_applet_config.xml."
            )
        }

        item {
            NeonCard(borderColor = NeonEmerald.copy(alpha = 0.35f)) {
                Text("6. Deployment Checklist", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                checklist.forEachIndexed { idx, (label, checked) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { checklist[idx] = label to it }
                        )
                        Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun BlueprintSection(
    title: String,
    badge: String,
    accent: androidx.compose.ui.graphics.Color,
    body: String? = null,
    code: String? = null
) {
    NeonCard(borderColor = accent.copy(alpha = 0.3f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            StatusPill(label = badge, color = accent)
        }
        if (body != null) {
            Spacer(Modifier.height(8.dp))
            Text(body, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        if (code != null) {
            Spacer(Modifier.height(8.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(ObsidianVoid)
                    .padding(12.dp)
            ) {
                Text(
                    text = code,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = accent.copy(alpha = 0.92f)
                )
            }
        }
    }
}
