package com.tracker.app.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tracker.app.data.MoneyMath
import com.tracker.app.data.Reminder
import com.tracker.app.ui.PlanState
import com.tracker.app.ui.PlanViewModel
import com.tracker.app.ui.components.AgendaRow
import com.tracker.app.ui.components.PaidGreen
import com.tracker.app.ui.components.ReminderDialog
import com.tracker.app.ui.components.SectionHeader
import com.tracker.app.ui.components.formatDay
import com.tracker.app.ui.components.money
import com.tracker.app.ui.components.readable
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val monthFormat = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)

@Composable
fun CalendarScreen(viewModel: PlanViewModel) {
    val state by viewModel.state.collectAsState()
    var selectedEpoch by rememberSaveable { mutableStateOf(LocalDate.now().toEpochDay()) }
    var monthText by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }
    var editing by remember { mutableStateOf<Reminder?>(null) }

    val selected = LocalDate.ofEpochDay(selectedEpoch)
    val month = YearMonth.parse(monthText)
    val items = state.snapshot.agenda(selected)
    val spent = MoneyMath.between(state.spending, selected, selected).sumOf { it.amount }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { editing = Reminder(title = "", startEpochDay = selectedEpoch) },
                icon = { Icon(Icons.Filled.Add, contentDescription = "Add reminder") }, // the text is not read out
                text = { Text("Add") }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(month.format(monthFormat), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                    IconButton(onClick = { monthText = month.minusMonths(1).toString() }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month")
                    }
                    IconButton(onClick = { monthText = month.plusMonths(1).toString() }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month")
                    }
                }
            }
            item { MonthGrid(month, selected, state) { selectedEpoch = it.toEpochDay() } }
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Dot(MaterialTheme.colorScheme.primary)
                    Text("Reminder", style = MaterialTheme.typography.bodySmall)
                    Dot(readable(PaidGreen), Modifier.padding(start = 12.dp))
                    Text("Milk day", style = MaterialTheme.typography.bodySmall)
                    Box(Modifier.weight(1f))
                    if (selected != state.today || month != YearMonth.from(state.today)) {
                        TextButton(onClick = {
                            selectedEpoch = state.today.toEpochDay()
                            monthText = YearMonth.from(state.today).toString()
                        }) { Text("Back to today") }
                    }
                }
            }
            item { SectionHeader(formatDay(selected)) }
            if (items.isEmpty()) item { Text("Nothing planned.", style = MaterialTheme.typography.bodyMedium) }
            items(items, key = { "item-${it.reminder?.id}" }) { item ->
                AgendaRow(
                    item,
                    onDone = { done -> item.reminder?.let { viewModel.setDone(it.id, selected, done) } },
                    onOpen = { editing = item.reminder }
                )
            }
            if (spent > 0) item { Text("Spent on this day: ${money(spent)}", style = MaterialTheme.typography.bodyMedium) }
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
private fun MonthGrid(month: YearMonth, selected: LocalDate, state: PlanState, onSelect: (LocalDate) -> Unit) {
    val first = month.atDay(1)
    val start = first.minusDays((first.dayOfWeek.value - 1).toLong()) // weeks start on Monday
    val weeks = (first.dayOfWeek.value - 1 + month.lengthOfMonth() + 6) / 7
    val snapshot = state.snapshot
    Column {
        Row {
            listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su").forEach {
                Text(
                    it,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        repeat(weeks) { week ->
            Row {
                repeat(7) { column ->
                    val day = start.plusDays((week * 7 + column).toLong())
                    if (YearMonth.from(day) != month) {
                        Box(Modifier.weight(1f))
                    } else {
                        val items = snapshot.agenda(day)
                        DayCell(
                            day = day,
                            isSelected = day == selected,
                            isToday = day == state.today,
                            reminders = items.count { it.reminder != null },
                            milk = items.any { it.reminder == null },
                            onClick = { onSelect(day) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(day: LocalDate, isSelected: Boolean, isToday: Boolean, reminders: Int, milk: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val description = formatDay(day) + (if (reminders > 0) ", $reminders planned" else "") + (if (milk) ", milk day" else "")
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(CircleShape)
            .selectable(selected = isSelected, onClick = onClick)
            .semantics { contentDescription = description }
            .padding(vertical = 3.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .background(
                    when {
                        isSelected -> MaterialTheme.colorScheme.primary
                        isToday -> MaterialTheme.colorScheme.primaryContainer
                        else -> Color.Transparent
                    },
                    CircleShape
                )
        ) {
            Text(
                "${day.dayOfMonth}",
                fontWeight = if (isToday) FontWeight.Bold else null,
                color = when {
                    isSelected -> MaterialTheme.colorScheme.onPrimary
                    isToday -> MaterialTheme.colorScheme.onPrimaryContainer
                    else -> MaterialTheme.colorScheme.onSurface
                }
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(minOf(reminders, 3)) { Dot(MaterialTheme.colorScheme.primary) }
            if (milk) Dot(readable(PaidGreen))
        }
    }
}

@Composable
private fun Dot(color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(6.dp)
            .background(color, CircleShape)
    )
}
