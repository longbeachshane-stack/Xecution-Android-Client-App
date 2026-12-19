package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.model.AuditLog
import com.example.model.NotificationItem
import com.example.model.NotificationSeverity
import com.example.ui.components.NeonCard
import com.example.ui.components.StatusPill
import com.example.ui.components.XecutionEmptyState
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.SurfaceBorder
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary

@Composable
fun NotificationsScreen(
    notifications: List<NotificationItem>,
    auditLogs: List<AuditLog>,
    onBack: () -> Unit,
    onMarkRead: (NotificationItem) -> Unit,
    onMarkAllRead: () -> Unit,
    onDeleteNotification: (NotificationItem) -> Unit
) {
    BackHandler(onBack = onBack)
    var tab by remember { mutableIntStateOf(0) }
    val unreadCount = remember(notifications) { notifications.count { !it.readFlag } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    label = { Text("Alerts ($unreadCount)") },
                    modifier = Modifier.minimumInteractiveComponentSize()
                )
                FilterChip(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    label = { Text("Audit Log (${auditLogs.size})") },
                    modifier = Modifier.minimumInteractiveComponentSize()
                )
            }
            if (tab == 0 && unreadCount > 0) {
                TextButton(onClick = onMarkAllRead) {
                    Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(" Read all")
                }
            }
        }
        Spacer(Modifier.height(8.dp))

        if (tab == 0) {
            if (notifications.isEmpty()) {
                XecutionEmptyState(
                    icon = Icons.Rounded.NotificationsNone,
                    title = "No alerts yet",
                    subtitle = "Task completions, approval requests, and security events will appear here."
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(notifications, key = { it.id }) { item ->
                        val sev = NotificationSeverity.safeParse(item.severity)
                        val color = when (sev) {
                            NotificationSeverity.SUCCESS -> NeonEmerald
                            NotificationSeverity.WARNING -> NeonAmber
                            NotificationSeverity.CRITICAL -> NeonCrimson
                            NotificationSeverity.INFO -> NeonCyan
                        }
                        NeonCard(
                            borderColor = if (!item.readFlag) color.copy(alpha = 0.55f) else SurfaceBorder,
                            onClick = { onMarkRead(item) }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(label = item.category, color = color, showDot = !item.readFlag)
                                IconButton(onClick = { onDeleteNotification(item) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Delete alert", tint = TextMuted, modifier = Modifier.size(18.dp))
                                }
                            }
                            Text(item.title, style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(4.dp))
                            Text(item.message, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                }
            }
        } else {
            if (auditLogs.isEmpty()) {
                XecutionEmptyState(
                    icon = Icons.Rounded.History,
                    title = "Audit trail empty",
                    subtitle = "Immutable security and execution events are logged automatically."
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(auditLogs, key = { it.id }) { log ->
                        NeonCard(borderColor = SurfaceBorder, contentPadding = PaddingValues(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(log.action, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Text(log.actor, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(log.target, style = MaterialTheme.typography.titleSmall)
                            if (log.detail.isNotBlank()) {
                                Text(log.detail, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}
