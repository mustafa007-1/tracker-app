package com.tracker.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tracker.app.assistant.Answers
import com.tracker.app.assistant.Snapshot
import com.tracker.app.data.DEFAULT_CURRENCY
import com.tracker.app.data.Expense
import com.tracker.app.data.GarageState
import com.tracker.app.data.MilkPlan
import com.tracker.app.data.MilkSummary
import com.tracker.app.data.MoneyMath
import com.tracker.app.data.Reminder
import com.tracker.app.data.Rentee
import com.tracker.app.data.Spending
import com.tracker.app.data.TrackerRepository
import com.tracker.app.notification.ReminderAlarms
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

/** Everything the Today, Calendar and Money screens show. */
data class PlanState(
    val today: LocalDate = LocalDate.now(),
    val reminders: List<Reminder> = emptyList(),
    val milkPlans: List<MilkPlan> = emptyList(),
    val skippedDays: Set<LocalDate> = emptySet(),
    val milk: MilkSummary? = null,
    val rentees: List<Rentee> = emptyList(),
    val garage: GarageState = GarageState(),
    val spending: List<Spending> = emptyList(),
    val budget: Double = 0.0,
    val currency: String = DEFAULT_CURRENCY,
    val loading: Boolean = true
) {
    val snapshot: Snapshot
        get() = Snapshot(today.atTime(LocalTime.now()), currency, reminders, spending, budget, milk, milkPlans, skippedDays, rentees)

    val spentThisMonth: Double
        get() = MoneyMath.between(spending, today.withDayOfMonth(1), today).sumOf { it.amount }

    val budgetNote: String?
        get() = Answers.budgetNote(spentThisMonth, snapshot)

    val billsPending: Double
        get() = (milk?.totalUnpaidAmount ?: 0.0) + garage.totalPending
}

/** Shared by the Today, Calendar and Money screens. */
class PlanViewModel(private val repository: TrackerRepository, private val alarms: ReminderAlarms) : ViewModel() {

    private val milk = combine(repository.milkSettings, repository.skippedDays, repository.milkSummary) { settings, skipped, summary ->
        Triple(settings.plans, skipped.toSet(), summary)
    }
    private val bills = combine(milk, repository.rentees, repository.garageState, ::Triple)
    private val money = combine(repository.spending, repository.prefs.monthlyBudget, repository.prefs.currencySymbol, ::Triple)

    val state: StateFlow<PlanState> =
        combine(repository.today, repository.reminders, bills, money) { today, reminders, (milk, rentees, garage), (spending, budget, currency) ->
            PlanState(
                today, reminders, milk.first, milk.second, milk.third, rentees, garage, spending, budget, currency, loading = false
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlanState())

    fun saveReminder(reminder: Reminder) = run { alarms.change { repository.saveReminder(reminder) } }

    fun deleteReminder(id: Long) = run { alarms.change { repository.deleteReminder(id) } }

    fun setDone(id: Long, day: LocalDate, done: Boolean) = run { alarms.change { repository.setReminderDone(id, day, done) } }

    fun saveExpense(expense: Expense) = run { repository.saveExpense(expense) }

    fun deleteExpense(id: Long) = run { repository.deleteExpense(id) }

    fun setBudget(value: Double) = run { repository.prefs.setMonthlyBudget(value) }

    fun setMilkTaken(day: LocalDate, taken: Boolean) = run {
        if (taken) repository.unmarkSkipped(day) else repository.markSkipped(day)
    }

    private fun run(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }
}
