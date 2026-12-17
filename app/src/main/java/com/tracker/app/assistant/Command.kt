package com.tracker.app.assistant

import com.tracker.app.data.ExpenseCategory
import com.tracker.app.data.Repeat
import java.time.LocalDate

/** Something the assistant offers to save. Nothing is stored before the user taps Save. */
sealed interface Proposal

data class ReminderProposal(
    val title: String,
    val date: LocalDate,
    val minuteOfDay: Int? = null,
    val durationMinutes: Int = 0,
    val repeat: Repeat = Repeat.NONE
) : Proposal

data class ExpenseProposal(
    val amount: Double,
    val category: ExpenseCategory,
    val note: String,
    val date: LocalDate
) : Proposal

data class SkipMilkProposal(val date: LocalDate) : Proposal

/** A part of the calendar with its name, for example "this week". */
data class Period(val from: LocalDate, val to: LocalDate, val name: String)

/** What the user wants, as far as the app understands it without any AI model. */
sealed interface Command {
    data class Propose(val proposal: Proposal) : Command
    data class ShowAgenda(val period: Period) : Command
    data class ShowSpending(val period: Period, val category: ExpenseCategory?) : Command
    data class ShowFreeTime(val day: LocalDate) : Command
    data object ShowMilkBill : Command
    data object ShowNextMilkDay : Command
    data object ShowRent : Command
    /** Delete, move or edit something. That happens in the calendar, where it can be seen. */
    data object ChangeExisting : Command
    data object Help : Command
    data object Unknown : Command
}
