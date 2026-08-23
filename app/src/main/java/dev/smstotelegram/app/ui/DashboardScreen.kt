package dev.smstotelegram.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    state: DashboardState,
    batteryExempt: Boolean,
    contentPadding: PaddingValues,
    onTokenChanged: (String) -> Unit,
    onChatIdChanged: (String) -> Unit,
    onSave: () -> Unit,
    onEnabledChanged: (Boolean) -> Unit,
    onGrantPermission: () -> Unit,
    onBatterySettings: () -> Unit,
    onTest: () -> Unit,
) {
    var showToken by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier.fillMaxSize().padding(contentPadding).verticalScroll(rememberScrollState()),
    ) {
        TopAppBar(title = { Text("SMS to Telegram") })
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Row(
                    Modifier.fillMaxWidth().padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Forward incoming SMS", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (state.config.enabled) "Forwarding is active" else "Forwarding is paused",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    Switch(checked = state.config.enabled, onCheckedChange = onEnabledChanged)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Telegram configuration", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = state.botTokenDraft,
                    onValueChange = onTokenChanged,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Bot token") },
                    leadingIcon = { Icon(Icons.Outlined.Key, null) },
                    visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showToken = !showToken }) {
                            Icon(if (showToken) Icons.Outlined.LockOpen else Icons.Outlined.Lock, "Show or hide token")
                        }
                    },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = state.chatIdDraft,
                    onValueChange = onChatIdChanged,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Chat ID or @channel") },
                    leadingIcon = { Icon(Icons.AutoMirrored.Outlined.Send, null) },
                    singleLine = true,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Button(onClick = onSave) { Text("Save configuration") }
                    state.saveMessage?.let {
                        Spacer(Modifier.width(12.dp))
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Text("Device checks", style = MaterialTheme.typography.titleMedium)
            StatusCard(
                title = "SMS permission",
                detail = if (state.permissionGranted) "Allowed" else "Required to receive new messages",
                ok = state.permissionGranted,
                actionLabel = if (state.permissionGranted) null else "Grant",
                onAction = onGrantPermission,
                icon = { Icon(Icons.Outlined.Sms, null) },
            )
            StatusCard(
                title = "Battery optimization",
                detail = if (batteryExempt) "App is unrestricted" else "Android may delay delivery work",
                ok = batteryExempt,
                actionLabel = "Settings",
                onAction = onBatterySettings,
                icon = { Icon(Icons.Outlined.BatteryChargingFull, null) },
            )

            Text("Statistics", style = MaterialTheme.typography.titleMedium)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard("Received", state.statistics.received, Modifier.weight(1f))
                StatCard("Delivered", state.statistics.delivered, Modifier.weight(1f))
                StatCard("Failed", state.statistics.failed, Modifier.weight(1f))
            }
            val latest = listOfNotNull(
                state.statistics.lastSuccessAt?.let { "Last delivered: ${formatDashboardDate(it)}" },
                state.statistics.lastFailureAt?.let { "Last failure: ${formatDashboardDate(it)}" },
            )
            if (latest.isNotEmpty()) {
                Text(latest.joinToString("  •  "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            OutlinedButton(onClick = onTest, enabled = !state.testing && state.config.isComplete, modifier = Modifier.fillMaxWidth()) {
                if (state.testing) {
                    CircularProgressIndicator(Modifier.width(18.dp).height(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                }
                Text("Send test message")
            }
            state.testMessage?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            Spacer(Modifier.height(16.dp))
        }
    }
}

private val dashboardDateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
    .withZone(ZoneId.systemDefault())
private fun formatDashboardDate(timestamp: Long): String = dashboardDateFormatter.format(Instant.ofEpochMilli(timestamp))

@Composable
private fun StatusCard(
    title: String,
    detail: String,
    ok: Boolean,
    actionLabel: String?,
    onAction: () -> Unit,
    icon: @Composable () -> Unit,
) {
    Card {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            icon()
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(detail, style = MaterialTheme.typography.bodySmall)
            }
            Icon(
                if (ok) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
                contentDescription = null,
                tint = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            )
            actionLabel?.let {
                Spacer(Modifier.width(8.dp))
                OutlinedButton(onClick = onAction) { Text(it) }
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: Long, modifier: Modifier = Modifier) {
    Card(modifier) {
        Column(Modifier.fillMaxWidth().padding(vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value.toString(), style = MaterialTheme.typography.headlineSmall)
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}
