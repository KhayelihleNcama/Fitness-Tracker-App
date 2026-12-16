package com.khayelihle.fitnesstracker.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.khayelihle.fitnesstracker.data.ActivityItem
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
fun HistoryScreen(
    modifier: Modifier = Modifier,
    viewModel: HistoryViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()
    var pendingDelete by remember { mutableStateOf<ActivityItem?>(null) }

    // Reload every time the History tab appears
    LaunchedEffect(Unit) { viewModel.refresh() }

    // The confirmation dialog
    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete activity?") },
            text = { Text("${item.type} on ${dayHeader(item.date)} will be removed permanently.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.delete(item.id)
                    pendingDelete = null
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            }
        )
    }

    // Group the list by day. The server already sorts newest first.
    val groups = remember(state.items) { state.items.groupBy { it.date } }

    Column(modifier = modifier.fillMaxSize()) {
        if (state.isLoading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        state.error?.let { message ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { viewModel.refresh() }) { Text("Retry") }
            }
        }

        if (state.loadedOnce && state.items.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No activities yet.\nTap Add to log your first one.",
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                groups.forEach { (date, activities) ->
                    item(key = "header-$date") {
                        Text(
                            text = dayHeader(date),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    items(activities, key = { it.id }) { activity ->
                        ActivityRow(activity, onDelete = { pendingDelete = activity })
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivityRow(item: ActivityItem, onDelete: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(item.type, style = MaterialTheme.typography.titleMedium)
                Text(summaryLine(item), style = MaterialTheme.typography.bodyMedium)
                item.notes?.takeIf { it.isNotBlank() }?.let { notes ->
                    Text(
                        text = notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete ${item.type}")
            }
        }
    }
}

// "30 min · 300 kcal · 4,000 steps", leaving out anything that is zero
private fun summaryLine(item: ActivityItem): String = buildList {
    if (item.minutes > 0) add("${item.minutes} min")
    if (item.calories > 0) add("${fmt(item.calories)} kcal")
    if (item.steps > 0) add("${fmt(item.steps)} steps")
}.joinToString("  ·  ")

private fun fmt(number: Int): String = NumberFormat.getIntegerInstance().format(number)

private val utc: TimeZone = TimeZone.getTimeZone("UTC")

private fun isoFormat() = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = utc }

// "2026-12-15" -> "Today", "Yesterday" or "Mon, 14 Dec"
private fun dayHeader(iso: String): String {
    val today = todayIso()
    if (iso == today) return "Today"
    if (iso == shiftDays(today, -1)) return "Yesterday"
    val parsed = isoFormat().parse(iso) ?: return iso
    return SimpleDateFormat("EEE, d MMM", Locale.getDefault())
        .apply { timeZone = utc }
        .format(parsed)
}

private fun shiftDays(iso: String, days: Int): String {
    val start: Date = isoFormat().parse(iso) ?: return iso
    val calendar = Calendar.getInstance(utc).apply {
        time = start
        add(Calendar.DAY_OF_MONTH, days)
    }
    return isoFormat().format(calendar.time)
}