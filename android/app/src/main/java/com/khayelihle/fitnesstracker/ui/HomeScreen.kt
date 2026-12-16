package com.khayelihle.fitnesstracker.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.khayelihle.fitnesstracker.data.Dashboard
import com.khayelihle.fitnesstracker.data.DaySummary
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
fun HomeScreen(
    displayName: String,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()

    // Reload every time the Home tab appears, so new activities show up
    LaunchedEffect(Unit) { viewModel.refresh() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Hi, $displayName", style = MaterialTheme.typography.headlineSmall)
                Text(todayLabel(), style = MaterialTheme.typography.bodyMedium)
            }
            TextButton(onClick = onLogout) { Text("Log out") }
        }

        if (state.isLoading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        state.error?.let { message ->
            Row(
                modifier = Modifier.fillMaxWidth(),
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

        state.dashboard?.let { dashboard ->
            TodayCard(dashboard)
            WeekCard(dashboard.week)
        }
    }
}

@Composable
private fun TodayCard(dashboard: Dashboard) {
    // The last day in the list is today
    val today = dashboard.week.lastOrNull()
    val goals = dashboard.goals

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Today", style = MaterialTheme.typography.titleMedium)
            ProgressRow("Steps", today?.steps ?: 0, goals.stepsGoal, "steps")
            ProgressRow("Calories", today?.calories ?: 0, goals.caloriesGoal, "kcal")
            ProgressRow("Active time", today?.minutes ?: 0, goals.minutesGoal, "min")
        }
    }
}

@Composable
private fun ProgressRow(label: String, value: Int, goal: Int, unit: String) {
    // The bar stops at 100%, but the real number is still shown
    val fraction = if (goal > 0) (value.toFloat() / goal).coerceIn(0f, 1f) else 0f
    val animated by animateFloatAsState(targetValue = fraction, label = "progress")
    val reached = goal > 0 && value >= goal

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.titleSmall)
            Text(
                text = "${fmt(value)} / ${fmt(goal)} $unit" + if (reached) "  ✓" else "",
                style = MaterialTheme.typography.bodyMedium
            )
        }
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { animated },
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WeekCard(week: List<DaySummary>) {
    var metric by rememberSaveable { mutableStateOf(0) }
    val labels = listOf("Steps", "Calories", "Minutes")
    val values = week.map {
        when (metric) {
            0 -> it.steps
            1 -> it.calories
            else -> it.minutes
        }
    }
    val total = values.sum()

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Last 7 days", style = MaterialTheme.typography.titleMedium)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                labels.forEachIndexed { index, label ->
                    FilterChip(
                        selected = metric == index,
                        onClick = { metric = index },
                        label = { Text(label) }
                    )
                }
            }

            if (total == 0) {
                Text(
                    "No activity in the last 7 days. Tap Add to log your first one.",
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                WeekBarChart(days = week, values = values)
                Text(
                    text = "Total: ${fmt(total)} ${labels[metric].lowercase()}  ·  " +
                            "Daily average: ${fmt(total / values.size)}",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@Composable
private fun WeekBarChart(days: List<DaySummary>, values: List<Int>) {
    val primary = MaterialTheme.colorScheme.primary
    val maxValue = (values.maxOrNull() ?: 0).coerceAtLeast(1)

    Column(modifier = Modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .semantics { contentDescription = "Bar chart of the last 7 days" }
        ) {
            val slot = size.width / values.size
            val barWidth = slot * 0.55f

            values.forEachIndexed { index, value ->
                // Zero days still get a small stub so the baseline is visible
                val barHeight = (size.height * value / maxValue).coerceAtLeast(4f)
                drawRoundRect(
                    // Today (the last bar) is drawn in full color
                    color = if (index == values.lastIndex) primary else primary.copy(alpha = 0.45f),
                    topLeft = Offset(index * slot + (slot - barWidth) / 2, size.height - barHeight),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(8f, 8f)
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            days.forEach { day ->
                Text(
                    text = weekdayLabel(day.day),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

private fun fmt(number: Int): String = NumberFormat.getIntegerInstance().format(number)

private fun todayLabel(): String =
    SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date())

// "2026-12-15" -> "Tue". Both formats use UTC so the day can't shift.
private fun weekdayLabel(iso: String): String {
    val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        .apply { timeZone = TimeZone.getTimeZone("UTC") }
        .parse(iso) ?: return iso
    return SimpleDateFormat("EEE", Locale.getDefault())
        .apply { timeZone = TimeZone.getTimeZone("UTC") }
        .format(parsed)
}