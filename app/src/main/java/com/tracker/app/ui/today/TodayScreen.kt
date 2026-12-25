package com.tracker.app.ui.today

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.tracker.app.assistant.dayName
import com.tracker.app.assistant.timeText
import com.tracker.app.data.Agenda
import com.tracker.app.data.AgendaItem
import com.tracker.app.data.Reminder
import com.tracker.app.data.ReminderMath
import com.tracker.app.data.Repeat
import com.tracker.app.ui.PlanState
import com.tracker.app.ui.PlanViewModel
import com.tracker.app.ui.components.ReminderDialog
import kotlinx.coroutines.launch
import java.time.LocalDate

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
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val list = rememberLazyListState()

    val today = state.today
    val plan = remember(state) { Agenda.forDay(today, state.reminders) } // the milk has its own row
    val overdue = remember(state) { state.reminders.filter { ReminderMath.isOverdue(it, today) } }
    val clash = remember(plan) { Agenda.conflicts(plan).firstOrNull() }
    val upcoming = remember(state) { Agenda.upcoming(today, state.reminders) }

    /** What was just done leaves the list, so it can be taken back for a few seconds. */
    fun offerUndo(message: String, undo: () -> Unit) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            if (snackbar.showSnackbar(message, "Undo", duration = SnackbarDuration.Long) == SnackbarResult.ActionPerformed) undo()
        }
    }

    fun finish(reminder: Reminder, day: LocalDate) {
        actions.setDone(reminder.id, day, true)
        offerUndo("“${reminder.title}” is done") { actions.setDone(reminder.id, day, false) }
    }

    fun delete(reminder: Reminder) {
        actions.delete(reminder.id)
        offerUndo("“${reminder.title}” was deleted") { actions.save(reminder) }
    }

    // The small title takes over once the large one has scrolled away.
    val titleHeight = with(LocalDensity.current) { 56.dp.toPx() }
    val collapsed by remember(titleHeight) {
        derivedStateOf { list.firstVisibleItemIndex > 0 || list.firstVisibleItemScrollOffset > titleHeight }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            state = list,
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 112.dp)
        ) {
            item(key = "title") {
                val open = overdue.size + plan.count { !it.done }
                LargeTitle(today, if (state.loading) null else progressText(open, plan.size))
            }
            if (state.loading) return@LazyColumn // the phone's own data is there in a moment, no spinner needed

            state.milk?.takeIf { it.todayIsMilkDay }?.let { milk ->
                item(key = "milk") { MilkQuestion(taken = !milk.todayIsSkipped) { actions.setMilkTaken(milk.today, it) } }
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
                    detail = withRepeat(timeText(item), reminder),
                    position = RowPosition(i, plan.size + if (clash != null) 1 else 0),
                    onDone = { actions.setDone(reminder.id, today, it) },
                    onOpen = { editing = reminder },
                    onDelete = { delete(reminder) },
                    modifier = Modifier.animateItemPlacement()
                )
            }
            clash?.let { (a, b) ->
                item(key = "clash") {
                    ClashNote("“${a.title}” and “${b.title}” are at the same time.", Modifier.animateItemPlacement())
                }
            }

            if (upcoming.isNotEmpty()) {
                item(key = "upcoming") { GroupTitle("Next days", Modifier.animateItemPlacement()) }
                itemsIndexed(upcoming, key = { _, it -> "next-${it.day}-${it.reminder?.id}" }) { i, item ->
                    val reminder = item.reminder ?: return@itemsIndexed
                    PlanRow(
                        item = item,
                        reminder = reminder,
                        detail = withRepeat(timeText(item), reminder),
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

        AnimatedVisibility(visible = collapsed, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.fillMaxWidth()) { SmallTitle() }

        QuickAdd(
            onAsk = actions.ask,
            onAdd = { editing = Reminder(title = "", startEpochDay = today.toEpochDay()) },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 640.dp)
                .padding(start = 4.dp, end = 4.dp, bottom = 80.dp)
        ) { Snackbar(it, shape = RoundedCornerShape(14.dp)) }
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

/** "3 to do", or null when there is nothing to say. */
fun progressText(open: Int, planned: Int): String? = when {
    open > 0 -> "$open to do"
    planned > 0 -> "All done"
    else -> null
}

private fun withRepeat(time: String, reminder: Reminder): String =
    if (reminder.repeat == Repeat.NONE) time else "$time · ${reminder.repeat.label}"
