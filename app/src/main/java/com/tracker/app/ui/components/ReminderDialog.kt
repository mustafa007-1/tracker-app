package com.tracker.app.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.tracker.app.assistant.clockText
import com.tracker.app.data.Reminder
import com.tracker.app.data.Repeat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** Adds a reminder (id 0) or edits one. [onDelete] is only offered for saved reminders. */
@Composable
fun ReminderDialog(
    initial: Reminder,
    onDismiss: () -> Unit,
    onSave: (Reminder) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var title by remember { mutableStateOf(initial.title) }
    var day by remember { mutableStateOf(initial.startDay) }
    var minute by remember { mutableStateOf(initial.minuteOfDay) }
    var duration by remember { mutableIntStateOf(initial.durationMinutes) }
    var repeat by remember { mutableStateOf(initial.repeat) }
    var picking by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id == 0L) "New reminder" else "Edit reminder") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 120) title = it },
                    label = { Text("What?") },
                    keyboardOptions = KeyboardOptions(autoCorrect = false, capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { picking = "day" }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(8.dp)) { Text(formatShortDay(day)) }
                    OutlinedButton(onClick = { picking = "time" }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(8.dp)) {
                        Text(minute?.let(::clockText) ?: "All day")
                    }
                }
                if (minute != null) {
                    ChipRow("Length", listOf(0, 30, 60, 90, 120, 180), duration, { durationText(it) }) { duration = it }
                }
                ChipRow("Repeat", Repeat.entries, repeat, { it.label }) { repeat = it }
                if (onDelete != null) {
                    TextButton(onClick = onDelete) { Text("Delete this reminder", color = MaterialTheme.colorScheme.error) }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank(),
                onClick = {
                    val changed = initial.copy(
                        title = title.trim(),
                        startEpochDay = day.toEpochDay(),
                        minuteOfDay = minute,
                        durationMinutes = if (minute == null) 0 else duration,
                        repeat = repeat
                    )
                    // A new date or time makes it an open reminder again.
                    val moved = day != initial.startDay || minute != initial.minuteOfDay || repeat != initial.repeat
                    onSave(if (moved) changed.copy(doneThroughEpochDay = null, snoozedUntilMillis = null) else changed)
                }
            ) { Text("Save") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("Cancel") } }
    )

    when (picking) {
        "day" -> DayPickerDialog(day, { picking = null }) {
            day = it
            picking = null
        }
        "time" -> ClockDialog(minute ?: (9 * 60), { picking = null }, "Save", onAllDay = {
            minute = null
            picking = null
        }) {
            minute = it
            picking = null
        }
    }
}

fun durationText(minutes: Int): String = when {
    minutes == 0 -> "No length"
    minutes < 60 -> "$minutes min"
    minutes % 60 == 0 -> "${minutes / 60} h"
    else -> "${minutes / 60} h ${minutes % 60} min"
}

/** A scrollable row of chips with one selected. */
@Composable
fun <T> ChipRow(title: String, options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    Column {
        Text(title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // A value from the assistant, such as 45 minutes, gets its own chip.
            (if (selected in options) options else listOf(selected) + options).forEach {
                FilterChip(selected = it == selected, onClick = { onSelect(it) }, label = { Text(label(it)) })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayPickerDialog(initial: LocalDate, onDismiss: () -> Unit, onPick: (LocalDate) -> Unit) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(
                enabled = state.selectedDateMillis != null,
                onClick = {
                    // DatePicker reports the selected day as UTC midnight.
                    state.selectedDateMillis?.let { onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                }
            ) { Text("Choose") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("Cancel") } }
    ) { DatePicker(state = state) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClockDialog(initialMinute: Int, onDismiss: () -> Unit, confirm: String, onAllDay: (() -> Unit)? = null, onPick: (Int) -> Unit) {
    val state = rememberTimePickerState(initialHour = initialMinute / 60, initialMinute = initialMinute % 60, is24Hour = false)
    AlertDialog(
        onDismissRequest = onDismiss,
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                TimePicker(state = state, modifier = Modifier.padding(top = 8.dp))
                if (onAllDay != null) TextButton(onClick = onAllDay) { Text("All day (rings at 9:00 AM)") }
            }
        },
        confirmButton = { Button(onClick = { onPick(state.hour * 60 + state.minute) }) { Text(confirm) } },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
