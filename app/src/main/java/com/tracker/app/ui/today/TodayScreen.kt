package com.tracker.app.ui.today

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.tracker.app.assistant.dayName
import com.tracker.app.data.Agenda
import com.tracker.app.data.AgendaItem
import com.tracker.app.data.Reminder
import com.tracker.app.data.ReminderMath
import com.tracker.app.data.Repeat
import com.tracker.app.ui.PlanState
import com.tracker.app.ui.PlanViewModel
import com.tracker.app.ui.components.ClashNote
import com.tracker.app.ui.components.EitherOrRow
import com.tracker.app.ui.components.GroupSurface
import com.tracker.app.ui.components.GroupTitle
import com.tracker.app.ui.components.ListScreen
import com.tracker.app.ui.components.PlanRow
import com.tracker.app.ui.components.ReminderDialog
import com.tracker.app.ui.components.RowPosition
import com.tracker.app.ui.components.planDetail
import com.tracker.app.ui.components.rememberUndo
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val longDay = DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.ENGLISH)

@Composable
fun TodayScreen(viewModel: PlanViewModel, onAsk: () -> Unit, onMoney: () -> Unit, onBills: () -> Unit) {
    val state by viewModel.state.collectAsState()
    TodayContent(
        state = state,
        actions = TodayActions(
            ask = onAsk,
            money = onMoney,
            bills = onBills,
            save = viewModel::saveReminder,
            delete = viewModel::deleteReminder,
            setDone = viewModel::setDone,
            setMilkTaken = viewModel::setMilkTaken
        )
    )
}

/** Everything a tap on this screen can do. Without a view model, the screen can be tested by itself. */
class TodayActions(
    val ask: () -> Unit = {},
    val money: () -> Unit = {},
    val bills: () -> Unit = {},
    val save: (Reminder) -> Unit = {},
    val delete: (id: Long) -> Unit = {},
    val setDone: (id: Long, day: LocalDate, done: Boolean) -> Unit = { _, _, _ -> },
    val setMilkTaken: (day: LocalDate, taken: Boolean) -> Unit = { _, _ -> }
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TodayContent(state: PlanState, actions: TodayActions) {
    var editing by remember { mutableStateOf<Reminder?>(null) }
    val undo = rememberUndo()

    val today = state.today
    val plan = remember(state) { Agenda.forDay(today, state.reminders) } // the milk has its own row
    val overdue = remember(state) { state.reminders.filter { ReminderMath.isOverdue(it, today) } }
    val clash = remember(plan) { Agenda.conflicts(plan).firstOrNull() }
    val upcoming = remember(state) { Agenda.upcoming(today, state.reminders) }

    // What was just done leaves the list, so it can be taken back for a few seconds.
    fun finish(reminder: Reminder, day: LocalDate) {
        actions.setDone(reminder.id, day, true)
        undo.offer("“${reminder.title}” is done") { actions.setDone(reminder.id, day, false) }
    }

    fun delete(reminder: Reminder) {
        actions.delete(reminder.id)
        undo.offer("“${reminder.title}” was deleted") { actions.save(reminder) }
    }

    val open = overdue.size + plan.count { !it.done }
    val progress = progressText(open, plan.size).takeUnless { state.loading }

    ListScreen(
        title = "Today",
        subtitle = listOfNotNull(today.format(longDay), progress).joinToString(" · "),
        dock = { QuickAdd(onAsk = actions.ask, onAdd = { editing = Reminder(title = "", startEpochDay = today.toEpochDay()) }) },
        snackbar = undo.snackbar
    ) {
        if (state.loading) return@ListScreen // the phone's own data is there in a moment, no spinner needed

        state.milk?.takeIf { it.todayIsMilkDay }?.let { milk ->
            item(key = "milk") { GroupSurface { EitherOrRow("Aaj doodh laya?", "Haan", "Nahi", !milk.todayIsSkipped, { actions.setMilkTaken(milk.today, it) }, Icons.Outlined.WaterDrop) } }
        }

        if (overdue.isNotEmpty()) {
            item(key = "overdue") { GroupTitle("Overdue", Modifier.animateItemPlacement()) }
            itemsIndexed(overdue, key = { _, r -> "late-${r.id}" }) { i, r ->
                PlanRow(
                    item = AgendaItem(r.startDay, r.title, r.minuteOfDay, r.durationMinutes, reminder = r),
                    reminder = r,
                    detail = "Was due ${dayName(r.startDay, today)}",
                    late = true,
                    position = RowPosition(i, overdue.size),
                    onDone = { finish(r, r.startDay) },
                    onOpen = { editing = r },
                    onDelete = { delete(r) },
                    modifier = Modifier.animateItemPlacement()
                )
            }
        }

        item(key = "plan") { GroupTitle("Plan", Modifier.animateItemPlacement()) }
        if (plan.isEmpty()) item(key = "nothing") { NothingPlanned(Modifier.animateItemPlacement()) }
        itemsIndexed(plan, key = { _, it -> "today-${it.reminder?.id}" }) { i, item ->
            val reminder = item.reminder ?: return@itemsIndexed
            PlanRow(
                item = item,
                reminder = reminder,
                detail = planDetail(item),
                position = RowPosition(i, plan.size + if (clash != null) 1 else 0),
                onDone = { actions.setDone(reminder.id, today, it) },
                onOpen = { editing = reminder },
                onDelete = { delete(reminder) },
                modifier = Modifier.animateItemPlacement()
            )
        }
        clash?.let { (a, b) ->
            item(key = "clash") {
                ClashNote(a, b, Modifier.animateItemPlacement())
            }
        }

        if (upcoming.isNotEmpty()) {
            item(key = "upcoming") { GroupTitle("Next days", Modifier.animateItemPlacement()) }
            itemsIndexed(upcoming, key = { _, it -> "next-${it.day}-${it.reminder?.id}" }) { i, item ->
                val reminder = item.reminder ?: return@itemsIndexed
                PlanRow(
                    item = item,
                    reminder = reminder,
                    detail = planDetail(item),
                    position = RowPosition(i, upcoming.size),
                    showDay = true,
                    // Finishing a later day of a repeating reminder would also finish today's.
                    onDone = if (reminder.repeat == Repeat.NONE) ({ finish(reminder, item.day) }) else null,
                    onOpen = { editing = reminder },
                    onDelete = { delete(reminder) },
                    modifier = Modifier.animateItemPlacement()
                )
            }
        }

        item(key = "money") { GroupTitle("Money", Modifier.animateItemPlacement()) }
        item(key = "spent") { MoneyGroup(state, onMoney = actions.money, onBills = actions.bills, modifier = Modifier.animateItemPlacement()) }
    }

    editing?.let { reminder ->
        ReminderDialog(
            initial = reminder,
            onDismiss = { editing = null },
            onSave = {
                actions.save(it)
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

/** "3 to do", or null when there is nothing to say. The spaces keep it on one line. */
fun progressText(open: Int, planned: Int): String? = when {
    open > 0 -> "$open\u00A0to\u00A0do"
    planned > 0 -> "All\u00A0done"
    else -> null
}
