package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Architecture
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AccentTheme
import com.example.model.GeminiModelOption
import com.example.model.SafetyLevel
import com.example.model.UserProfile
import com.example.ui.components.NeonCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.SurfaceBorder
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary

@Composable
fun SettingsScreen(
    profile: UserProfile,
    onBack: () -> Unit,
    onUpdateSettings: (
        displayName: String?,
        selectedModel: String?,
        safetyLevel: SafetyLevel?,
        rateLimitPerMin: Long?,
        accentTheme: AccentTheme?,
        notificationsEnabled: Boolean?
    ) -> Unit,
    onToggleEmergencyStop: (Boolean) -> Unit,
    onOpenBlueprint: () -> Unit,
    onSignOut: () -> Unit
) {
    BackHandler(onBack = onBack)
    var nameInput by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var rateSlider by remember(profile.rateLimitPerMin) { mutableFloatStateOf(profile.rateLimitPerMin.toFloat()) }
    val selectedAccent = AccentTheme.safeParse(profile.darkAccent)
    val selectedSafety = SafetyLevel.safeParse(profile.safetyLevel)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Profile card
        item {
            NeonCard(borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)) {
                Text("Operator Profile", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = profile.email.ifBlank { "Google Account Connected" },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(Modifier.height(4.dp))
                StatusPill(label = "Role: ${profile.role}", color = NeonEmerald)
                Spacer(Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Display Name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { onUpdateSettings(nameInput.trim(), null, null, null, null, null) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) { Text("Save") }
                }
            }
        }

        // Global Emergency Stop
        item {
            NeonCard(
                borderColor = if (profile.emergencyStop) NeonCrimson else SurfaceBorder
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Global Emergency Stop",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (profile.emergencyStop) NeonCrimson else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Immediately pauses all queued and running agent executions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onToggleEmergencyStop(!profile.emergencyStop) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (profile.emergencyStop) NeonEmerald else NeonCrimson,
                            contentColor = if (profile.emergencyStop) Color(0xFF060910) else Color.White
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("settings_emergency_stop_button")
                    ) {
                        Icon(
                            if (profile.emergencyStop) Icons.Rounded.PlayCircle else Icons.Rounded.PauseCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (profile.emergencyStop) "Resume" else "Stop")
                    }
                }
            }
        }

        // Gemini Model Selection
        item {
            NeonCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Gemini AI Engine", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Powered by Firebase AI Logic with App Check attestation — no client-side API key required.",
                    style = MaterialTheme.typography.bodySmall,
                    color = NeonEmerald
                )
                Spacer(Modifier.height(10.dp))
                GeminiModelOption.entries.forEach { opt ->
                    val selected = profile.selectedModel == opt.modelId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selected,
                            onClick = { onUpdateSettings(null, opt.modelId, null, null, null, null) }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(opt.displayName, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                            Text(opt.subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                }
            }
        }

        // Safety Level & Rate Limits
        item {
            NeonCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Safety Guardrails & Rate Limit", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(8.dp))
                SafetyLevel.entries.forEach { tier ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedSafety == tier,
                            onClick = { onUpdateSettings(null, null, tier, null, null, null) }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tier.label, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                            Text(tier.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Command Rate Limit", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Text("${rateSlider.toInt()} cmds / min", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
                Slider(
                    value = rateSlider,
                    onValueChange = { rateSlider = it },
                    onValueChangeFinished = { onUpdateSettings(null, null, null, rateSlider.toLong(), null, null) },
                    valueRange = 5f..60f
                )
            }
        }

        // Theme Accent & Notifications
        item {
            NeonCard {
                Text("Command Accent Theme", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    AccentTheme.entries.forEach { accent ->
                        val active = selectedAccent == accent
                        Surface(
                            onClick = { onUpdateSettings(null, null, null, null, accent, null) },
                            shape = RoundedCornerShape(12.dp),
                            color = Color(accent.hex).copy(alpha = if (active) 0.25f else 0.08f),
                            border = BorderStroke(
                                if (active) 2.dp else 1.dp,
                                if (active) Color(accent.hex) else SurfaceBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(Color(accent.hex))
                                )
                                Text(accent.label, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("In-App Telemetry Alerts", style = MaterialTheme.typography.bodyMedium)
                        Text("Notify on completion, approvals, and security events", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    Switch(
                        checked = profile.notificationsEnabled,
                        onCheckedChange = { onUpdateSettings(null, null, null, null, null, it) }
                    )
                }
            }
        }

        // Security & Blueprint
        item {
            NeonCard(onClick = onOpenBlueprint, borderColor = NeonEmerald.copy(alpha = 0.35f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Rounded.Architecture, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(26.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Project Blueprint", style = MaterialTheme.typography.titleMedium)
                        Text("Architecture, Firestore schema, endpoints, roadmap & checklist", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = NeonEmerald)
                }
            }
        }

        // Sign Out
        item {
            OutlinedButton(
                onClick = onSignOut,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCrimson),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Sign out of Google Account")
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "XECUTION.ORG · PLAN · BUILD · EXECUTE · Firebase Enterprise & Gemini AI",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }
    }
}
