package dev.smstotelegram.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.smstotelegram.app.data.EventRecord
import dev.smstotelegram.app.data.db.EventKind
import dev.smstotelegram.app.data.db.EventStatus
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventsScreen(events: List<EventRecord>, contentPadding: PaddingValues, onClear: () -> Unit) {
    var filter by remember { mutableStateOf<EventStatus?>(null) }
    var clearConfirmation by remember { mutableStateOf(false) }
    val visible = if (filter == null) events else events.filter { it.status == filter }

    Column(Modifier.fillMaxSize().padding(contentPadding)) {
        TopAppBar(
            title = { Text("Events") },
            actions = {
                IconButton(onClick = { clearConfirmation = true }, enabled = events.isNotEmpty()) {
                    Icon(Icons.Outlined.DeleteSweep, "Clear logs")
                }
            },
        )
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(filter == null, { filter = null }, { Text("All") })
            EventStatus.entries.forEach { status ->
                FilterChip(filter == status, { filter = status }, { Text(status.label()) })
            }
        }
        if (visible.isEmpty()) {
            Text("No matching events", Modifier.padding(24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(visible, key = { it.id }) { EventCard(it) }
            }
        }
    }

    if (clearConfirmation) {
        AlertDialog(
            onDismissRequest = { clearConfirmation = false },
            title = { Text("Clear event history?") },
            text = { Text("Message content and delivery events will be deleted. All-time statistics are kept.") },
            confirmButton = {
                TextButton(onClick = { onClear(); clearConfirmation = false }) { Text("Clear") }
            },
            dismissButton = { TextButton(onClick = { clearConfirmation = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun EventCard(event: EventRecord) {
    var expanded by remember(event.id) { mutableStateOf(false) }
    Card(onClick = { expanded = !expanded }) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(if (event.kind == EventKind.SMS) event.sender ?: "Unknown sender" else "Test message", style = MaterialTheme.typography.titleSmall)
                AssistChip(onClick = { expanded = !expanded }, label = { Text(event.status.label()) })
            }
            Text(formatDate(event.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            SelectionContainer {
                Text(
                    if (expanded) event.body else event.body.lineSequence().firstOrNull().orEmpty().take(120),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = if (expanded) Int.MAX_VALUE else 2,
                )
            }
            if (expanded) {
                event.detail?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = statusColor(event.status)) }
                if (event.truncated) Text("Telegram message was truncated", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun statusColor(status: EventStatus): Color = when (status) {
    EventStatus.SENT -> MaterialTheme.colorScheme.primary
    EventStatus.FAILED -> MaterialTheme.colorScheme.error
    EventStatus.PENDING -> MaterialTheme.colorScheme.onSurfaceVariant
}

private fun EventStatus.label(): String = name.lowercase().replaceFirstChar(Char::uppercase)

private val eventDateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
    .withZone(ZoneId.systemDefault())
private fun formatDate(timestamp: Long): String = eventDateFormatter.format(Instant.ofEpochMilli(timestamp))
