package com.tracker.app.assistant

import com.tracker.app.data.Agenda
import com.tracker.app.data.AgendaItem
import com.tracker.app.data.ExpenseCategory
import com.tracker.app.data.MilkCalculator
import com.tracker.app.data.MilkPlan
import com.tracker.app.data.MilkSummary
import com.tracker.app.data.MoneyMath
import com.tracker.app.data.Reminder
import com.tracker.app.data.Rentee
import com.tracker.app.data.ReminderMath
import com.tracker.app.data.Spending
import com.tracker.app.data.formatMoney
import com.tracker.app.data.plainNumber
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** Everything the assistant may look at. A plain copy, so answers can be tested without a phone. */
data class Snapshot(
    val now: LocalDateTime,
    val currency: String = "Rs ",
    val reminders: List<Reminder> = emptyList(),
    val spending: List<Spending> = emptyList(),
    val budget: Double = 0.0,
    val milk: MilkSummary? = null,
    val milkPlans: List<MilkPlan> = emptyList(),
    val skippedDays: Set<LocalDate> = emptySet(),
    val rentees: List<Rentee> = emptyList()
) {
    val today: LocalDate
        get() = now.toLocalDate()

    fun agenda(day: LocalDate): List<AgendaItem> = Agenda.forDay(day, reminders, milkPlans, skippedDays)

    fun money(amount: Double): String = formatMoney(amount, currency)
}

private val dayFormat = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH)
private val clockFormat = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)

fun dayName(day: LocalDate, today: LocalDate): String = when (ChronoUnit.DAYS.between(today, day)) {
    0L -> "today"
    1L -> "tomorrow"
    -1L -> "yesterday"
    else -> day.format(if (day.year == today.year) dayFormat else DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.ENGLISH))
}

fun clockText(minuteOfDay: Int): String =
    LocalTime.MIDNIGHT.plusMinutes(minuteOfDay.toLong()).format(clockFormat)

fun timeText(item: AgendaItem): String = when {
    item.minuteOfDay == null -> "All day"
    item.durationMinutes > 0 -> "${clockText(item.minuteOfDay)} – ${clockText(item.minuteOfDay + item.durationMinutes)}"
    else -> clockText(item.minuteOfDay)
}

/** The assistant's replies. Pure: the same [Snapshot] always gives the same text. */
object Answers {

    const val HELP = "Type or say it in your own words. For example:\n" +
        "• Remind me to call Ali tomorrow at 5pm\n" +
        "• Kal subah 9 baje dawai yaad dilana\n" +
        "• Petrol 1200\n" +
        "• What's on this week?\n" +
        "• How much did I spend this month?\n" +
        "• Am I free tomorrow?"

    const val UNKNOWN = "I did not understand that. Try a short sentence, such as “meeting on Friday at 3pm” or “lunch 450”."

    fun answer(command: Command, s: Snapshot): String = when (command) {
        is Command.Propose -> proposal(command.proposal, s)
        is Command.ShowAgenda -> agenda(command.period, s)
        is Command.ShowSpending -> spending(command.period, command.category, s)
        is Command.ShowFreeTime -> freeTime(command.day, s)
        Command.ShowMilkBill -> milkBill(s)
        Command.ShowNextMilkDay -> MilkCalculator.nextMilkDayAfter(s.today, s.milkPlans)
            ?.let { "The next milk day is ${dayName(it, s.today)}." } ?: "There is no milk plan yet."
        Command.ShowRent -> rent(s)
        Command.ChangeExisting -> "To change or delete something, tap it in the calendar or in the money list."
        Command.Help -> HELP
        Command.Unknown -> UNKNOWN
    }

    /** Said with the Save button, with a warning if something looks wrong. */
    fun proposal(p: Proposal, s: Snapshot): String = when (p) {
        is ReminderProposal -> listOfNotNull("Shall I save this?", clash(p, s), past(p, s)).joinToString("\n")
        is ExpenseProposal -> "Shall I save this?"
        is SkipMilkProposal ->
            if (MilkCalculator.isMilkDay(p.date, s.milkPlans)) "Skip the milk ${dayName(p.date, s.today)}?"
            else "${dayName(p.date, s.today).replaceFirstChar(Char::uppercase)} is not a milk day, so there is nothing to skip."
    }

    private fun clash(p: ReminderProposal, s: Snapshot): String? {
        if (p.minuteOfDay == null) return null
        val new = AgendaItem(p.date, p.title, p.minuteOfDay, p.durationMinutes)
        val others = Agenda.conflicts(s.agenda(p.date) + new).filter { it.first === new || it.second === new }
            .map { if (it.first === new) it.second else it.first }
        return others.firstOrNull()?.let { "Careful: at that time you already have “${it.title}” (${timeText(it)})." }
    }

    private fun past(p: ReminderProposal, s: Snapshot): String? {
        val ring = p.date.atStartOfDay().plusMinutes((p.minuteOfDay ?: (24 * 60)).toLong())
        return if (ring.isBefore(s.now)) "Note: that time is already over." else null
    }

    private fun agenda(period: Period, s: Snapshot): String {
        val days = generateSequence(period.from) { it.plusDays(1) }.takeWhile { !it.isAfter(period.to) }.take(62)
            .map { it to s.agenda(it) }.filter { it.second.isNotEmpty() }.toList()
        val overdue = if (period.from == s.today) s.reminders.filter { ReminderMath.isOverdue(it, s.today) } else emptyList()
        val late = if (overdue.isEmpty()) "" else "\n\nStill open from before:\n" + overdue.joinToString("\n") { "• ${it.title}" }
        if (days.isEmpty()) return "Nothing planned for ${period.name}.$late"
        val single = period.from == period.to
        return "Here is ${if (single) "your plan for ${period.name}" else period.name}:\n" +
            days.joinToString("\n") { (day, items) ->
                val lines = items.joinToString("\n") { "• ${if (it.minuteOfDay == null) "" else timeText(it) + ": "}${it.title}${if (it.done) " ✓" else ""}" }
                if (single) lines else "${dayName(day, s.today).replaceFirstChar(Char::uppercase)}\n$lines"
            } + late
    }

    private fun spending(period: Period, category: ExpenseCategory?, s: Snapshot): String {
        val items = MoneyMath.between(s.spending, period.from, period.to).filter { category == null || it.category == category.label }
        val about = if (category == null) "" else " on ${category.label.lowercase()}"
        if (items.isEmpty()) return "No spending$about recorded for ${period.name}."
        val total = items.sumOf { it.amount }
        val head = "You spent ${s.money(total)}$about ${if (period.from == period.to && period.name[0].isUpperCase()) "on " else ""}${period.name}."
        val parts = MoneyMath.byCategory(items)
        val list = if (category != null || parts.size < 2) "" else "\n" + parts.take(5).joinToString("\n") { "• ${it.category}: ${s.money(it.amount)}" }
        val isThisMonth = category == null && period.from == s.today.withDayOfMonth(1) && period.to == s.today
        return head + list + (if (isThisMonth) budgetNote(total, s)?.let { "\n$it" }.orEmpty() else "")
    }

    /** One sentence about the budget, or the forecast if there is no budget. */
    fun budgetNote(spent: Double, s: Snapshot): String? {
        val forecast = MoneyMath.forecast(spent, s.today)
        return when {
            s.budget <= 0 -> forecast?.let { "At this pace the month ends at about ${s.money(Math.round(it).toDouble())}." }
            spent > s.budget -> "You are ${s.money(spent - s.budget)} over your budget of ${s.money(s.budget)}."
            forecast != null && forecast > s.budget ->
                "At this pace you will pass your budget of ${s.money(s.budget)}: about ${s.money(Math.round(forecast).toDouble())} by the end of the month."
            else -> {
                val days = s.today.lengthOfMonth() - s.today.dayOfMonth + 1
                "${s.money(s.budget - spent)} of your budget is left, about ${s.money(Math.floor((s.budget - spent) / days))} a day."
            }
        }
    }

    private fun freeTime(day: LocalDate, s: Snapshot): String {
        val items = s.agenda(day)
        val now = if (day == s.today) s.now.hour * 60 + s.now.minute else 0
        val slots = Agenda.freeSlots(items, notBefore = now)
        val name = dayName(day, s.today)
        val events = items.count { it.minuteOfDay != null && it.durationMinutes > 0 && !it.done }
        // No length is known for these, so they do not close a slot, but the user should hear about them.
        val points = items.filter { (it.minuteOfDay ?: -1) >= now && it.durationMinutes == 0 && !it.done }
        val also = if (points.isEmpty()) "" else points.joinToString(", ", "\nAlso planned: ", ".") { "${clockText(it.minuteOfDay!!)} ${it.title}" }
        val free = when {
            slots.isEmpty() -> "No free hour left $name between 9 AM and 9 PM."
            events == 0 -> "Yes, nothing with a fixed length is planned $name."
            else -> "Free $name:\n" + slots.joinToString("\n") { "• ${clockText(it.from)} – ${clockText(it.to)}" }
        }
        return free + also
    }

    private fun milkBill(s: Snapshot): String {
        val milk = s.milk ?: return "There is no milk plan yet."
        if (milk.totalUnpaidAmount <= 0) return "The milk bill is settled."
        return "The milk bill is ${s.money(milk.totalUnpaidAmount)} for ${plainNumber(milk.unpaidLiters)} L since ${milk.unpaidSince.format(dayFormat)}."
    }

    private fun rent(s: Snapshot): String {
        val open = s.rentees.filter { it.totalPending > 0 }
        return when {
            s.rentees.isEmpty() -> "You have not added any rentees."
            open.isEmpty() -> "Everyone has paid this month."
            else -> "${s.money(open.sumOf { it.totalPending })} rent is pending:\n" +
                open.joinToString("\n") { "• ${it.name}: ${s.money(it.totalPending)}" }
        }
    }
}
