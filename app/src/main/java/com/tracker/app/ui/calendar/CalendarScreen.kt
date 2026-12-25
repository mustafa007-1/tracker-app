package com.tracker.app.ui.calendar

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.MaterialTheme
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
import com.tracker.app.data.Agenda
import com.tracker.app.data.MoneyMath
import com.tracker.app.data.Reminder
import com.tracker.app.data.Repeat
import com.tracker.app.ui.PlanState
import com.tracker.app.ui.PlanViewModel
import com.tracker.app.ui.components.CappedText
import com.tracker.app.ui.components.ClashNote
import com.tracker.app.ui.components.GroupSurface
import com.tracker.app.ui.components.GroupTitle
import com.tracker.app.ui.components.ListScreen
import com.tracker.app.ui.components.MonthArrows
import com.tracker.app.ui.components.Note
import com.tracker.app.ui.components.PaidGreen
import com.tracker.app.ui.components.PlanRow
import com.tracker.app.ui.components.ReminderDialog
import com.tracker.app.ui.components.RoundAdd
import com.tracker.app.ui.components.RowPosition
import com.tracker.app.ui.components.ValueRow
import com.tracker.app.ui.components.formatDay
import com.tracker.app.ui.components.money
import com.tracker.app.ui.components.planDetail
import com.tracker.app.ui.components.readable
import com.tracker.app.ui.components.rememberUndo
import com.tracker.app.ui.theme.tabular
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val monthFormat = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)

private val dayTitle = DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.ENGLISH)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CalendarScreen(viewModel: PlanViewModel) {
    val state by viewModel.state.collectAsState()
    var selectedEpoch by rememberSaveable { mutableStateOf(LocalDate.now().toEpochDay()) }
    var monthText by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }
    var editing by remember { mutableStateOf<Reminder?>(null) }
    val undo = rememberUndo()

    val selected = LocalDate.ofEpochDay(selectedEpoch)
    val month = YearMonth.parse(monthText)
    val items = state.snapshot.agenda(selected)
    val clash = Agenda.conflicts(items).firstOrNull()
    val spent = MoneyMath.between(state.spending, selected, selected).sumOf { it.amount }

    fun delete(reminder: Reminder) {
        viewModel.deleteReminder(reminder.id)
        undo.offer("“${reminder.title}” was deleted") { viewModel.saveReminder(reminder) }
    }

    ListScreen(
        title = month.format(monthFormat),
        trailing = { MonthArrows({ monthText = month.minusMonths(1).toString() }, { monthText = month.plusMonths(1).toString() }) },
        dock = { RoundAdd("Add reminder") { editing = Reminder(title = "", startEpochDay = selectedEpoch) } },
        snackbar = undo.snackbar
    ) {
        item(key = "month") {
            GroupSurface {
                Column(modifier = Modifier.padding(horizontal = 4.dp, vertical = 12.dp)) {
                    MonthGrid(month, selected, state) { selectedEpoch = it.toEpochDay() }
                    Row(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Dot(MaterialTheme.colorScheme.primary)
                        Note("Reminder")
                        Dot(readable(PaidGreen), Modifier.padding(start = 12.dp))
                        Note("Milk day")
                        Box(Modifier.weight(1f))
                        if (selected != state.today || month != YearMonth.from(state.today)) {
                            TextButton(onClick = {
                                selectedEpoch = state.today.toEpochDay()
                                monthText = YearMonth.from(state.today).toString()
                            }) { Text("Today") }
                        }
                    }
                }
            }
        }
        item(key = "day") { GroupTitle(selected.format(dayTitle)) }
        if (items.isEmpty()) {
            item(key = "nothing") {
                GroupSurface { Text("Nothing planned", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(16.dp)) }
            }
        }
        itemsIndexed(items, key = { _, it -> "item-${it.reminder?.id}" }) { i, item ->
            val position = RowPosition(i, items.size + if (clash != null) 1 else 0)
            val reminder = item.reminder
            if (reminder == null) {
                GroupSurface(position = position) { ValueRow(item.title, icon = Icons.Outlined.WaterDrop) }
            } else {
                PlanRow(
                    item = item,
                    reminder = reminder,
                    detail = planDetail(item),
                    position = position,
                    // Finishing a later day of a repeating reminder would also finish every day before it.
                    onDone = if (reminder.repeat != Repeat.NONE && selected.isAfter(state.today)) null
                    else ({ done -> viewModel.setDone(reminder.id, selected, done) }),
                    onOpen = { editing = reminder },
                    onDelete = { delete(reminder) }
                )
            }
        }
        clash?.let { (a, b) -> item(key = "clash") { ClashNote(a, b) } }
        if (spent > 0) {
            item(key = "spent") { GroupSurface(modifier = Modifier.padding(top = 16.dp)) { ValueRow("Spent on this day", money(spent)) } }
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
                    delete(reminder)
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
            CappedText(1.3f) {
                Text(
                    "${day.dayOfMonth}",
                    maxLines = 1,
                    softWrap = false,
                    style = MaterialTheme.typography.bodyLarge.tabular(),
                    fontWeight = if (isToday) FontWeight.Bold else null,
                    color = when {
                        isSelected -> MaterialTheme.colorScheme.onPrimary
                        isToday -> MaterialTheme.colorScheme.onPrimaryContainer
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                )
            }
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
