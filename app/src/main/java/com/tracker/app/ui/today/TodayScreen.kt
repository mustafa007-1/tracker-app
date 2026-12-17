package com.tracker.app.ui.today

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.tracker.app.assistant.dayName
import com.tracker.app.assistant.timeText
import com.tracker.app.data.Agenda
import com.tracker.app.data.AgendaItem
import com.tracker.app.data.MilkSummary
import com.tracker.app.data.Reminder
import com.tracker.app.data.ReminderMath
import com.tracker.app.ui.PlanState
import com.tracker.app.ui.PlanViewModel
import com.tracker.app.ui.components.AgendaRow
import com.tracker.app.ui.components.PaidGreen
import com.tracker.app.ui.components.ReminderDialog
import com.tracker.app.ui.components.SectionHeader
import com.tracker.app.ui.components.SummaryStatCard
import com.tracker.app.ui.components.UnpaidRed
import com.tracker.app.ui.components.formatDay
import com.tracker.app.ui.components.money
import com.tracker.app.ui.components.readable

@Composable
fun TodayScreen(viewModel: PlanViewModel, onAsk: () -> Unit, onMoney: () -> Unit, onBills: () -> Unit) {
    val state by viewModel.state.collectAsState()
    var editing by remember { mutableStateOf<Reminder?>(null) }

    if (state.loading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }

    val today = state.today
    val items = Agenda.forDay(today, state.reminders) // the milk has its own card
    val overdue = state.reminders.filter { ReminderMath.isOverdue(it, today) }
    val clashes = Agenda.conflicts(items)
    val next = (1L..7L).map(today::plusDays).flatMap { state.snapshot.agenda(it) }.filter { it.reminder != null && !it.done }.take(3)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Today", style = MaterialTheme.typography.headlineMedium)
            Text(formatDay(today), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item { AskCard(onAsk) }

        state.milk?.takeIf { it.todayIsMilkDay }?.let { milk ->
            item { MilkTodayCard(milk) { viewModel.setMilkTaken(milk.today, it) } }
        }

        if (overdue.isNotEmpty()) {
            item { SectionHeader("Still open") }
            items(overdue, key = { "late-${it.id}" }) { r ->
                AgendaRow(
                    AgendaItem(r.startDay, r.title, r.minuteOfDay, reminder = r),
                    detail = "Was due ${dayName(r.startDay, today)}",
                    late = true,
                    onDone = { viewModel.setDone(r.id, r.startDay, it) },
                    onOpen = { editing = r }
                )
            }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionHeader("Plan", modifier = Modifier.weight(1f))
                TextButton(onClick = { editing = Reminder(title = "", startEpochDay = today.toEpochDay()) }) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Text("Add")
                }
            }
        }
        if (items.isEmpty()) item { Text("Nothing planned. Enjoy your day!", style = MaterialTheme.typography.bodyMedium) }
        items(items, key = { "today-${it.reminder?.id}" }) { item ->
            AgendaRow(item, onDone = { done -> item.reminder?.let { viewModel.setDone(it.id, today, done) } }, onOpen = { editing = item.reminder })
        }
        clashes.firstOrNull()?.let { (a, b) ->
            item {
                Text(
                    "“${a.title}” and “${b.title}” are at the same time.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = readable(UnpaidRed)
                )
            }
        }

        if (next.isNotEmpty()) {
            item { SectionHeader("Next days") }
            items(next, key = { "next-${it.day}-${it.reminder?.id}" }) { item ->
                AgendaRow(
                    item,
                    detail = "${dayName(item.day, today).replaceFirstChar(Char::uppercase)}, ${timeText(item)}",
                    onDone = { done -> item.reminder?.let { viewModel.setDone(it.id, item.day, done) } },
                    onOpen = { editing = item.reminder }
                )
            }
        }

        item { SectionHeader("Money") }
        item { SpentCard(state, onMoney) }
        if (state.billsPending > 0 || state.rentees.any { it.totalPending > 0 }) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SummaryStatCard(
                        title = "Bills to pay",
                        value = money(state.billsPending),
                        valueColor = if (state.billsPending > 0) UnpaidRed else PaidGreen,
                        subtitle = "Milk and garage",
                        modifier = Modifier.weight(1f),
                        onClick = onBills
                    )
                    SummaryStatCard(
                        title = "Rent to collect",
                        value = money(state.rentees.sumOf { it.totalPending }),
                        subtitle = "${state.rentees.count { it.totalPending > 0 }} of ${state.rentees.size} rentees",
                        modifier = Modifier.weight(1f),
                        onClick = onBills
                    )
                }
            }
        }
    }

    editing?.let { reminder ->
        ReminderDialog(
            initial = reminder,
            onDismiss = { editing = null },
            onSave = {
                viewModel.saveReminder(it)
                editing = null
            },
            onDelete = if (reminder.id == 0L) null else {
                {
                    viewModel.deleteReminder(reminder.id)
                    editing = null
                }
            }
        )
    }
}

@Composable
private fun AskCard(onAsk: () -> Unit) {
    Card(
        onClick = onAsk,
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(Icons.Filled.AutoAwesome, contentDescription = null)
            Text("“Kal 5 baje dawai yaad dilana”", style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun SpentCard(state: PlanState, onClick: () -> Unit) {
    Card(onClick = onClick, shape = RoundedCornerShape(16.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Spent this month", style = MaterialTheme.typography.bodyMedium)
            Text(money(state.spentThisMonth), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            if (state.budget > 0) BudgetBar(state.spentThisMonth, state.budget)
            state.budgetNote?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun BudgetBar(spent: Double, budget: Double) {
    LinearProgressIndicator(
        progress = { (spent / budget).coerceIn(0.0, 1.0).toFloat() },
        color = if (spent > budget) readable(UnpaidRed) else MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
    )
}

@Composable
private fun MilkTodayCard(summary: MilkSummary, onAnswer: (taken: Boolean) -> Unit) {
    Card(shape = RoundedCornerShape(20.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Aaj doodh laya?", style = MaterialTheme.typography.titleLarge)
            Text(
                text = if (summary.todayIsSkipped) "Aaj: Skip kiya gaya ✗" else "Aaj: Doodh liya ✓",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ChoiceButton("Haan", Icons.Filled.Check, PaidGreen, !summary.todayIsSkipped, { onAnswer(true) }, Modifier.weight(1f))
                ChoiceButton("Nahi", Icons.Filled.Close, UnpaidRed, summary.todayIsSkipped, { onAnswer(false) }, Modifier.weight(1f))
            }
        }
    }
}

/** Filled when selected, outlined otherwise, so today's answer is visible at a glance. */
@Composable
private fun ChoiceButton(label: String, icon: ImageVector, color: Color, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val content: @Composable () -> Unit = {
        Icon(icon, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
    if (selected) {
        Button(
            onClick = onClick,
            modifier = modifier.height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Color.White)
        ) { content() }
    } else {
        OutlinedButton(
            onClick = onClick,
            modifier = modifier.height(52.dp),
            border = BorderStroke(1.dp, readable(color)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = readable(color))
        ) { content() }
    }
}
