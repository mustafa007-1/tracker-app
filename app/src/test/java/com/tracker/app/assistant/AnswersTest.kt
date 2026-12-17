package com.tracker.app.assistant

import com.tracker.app.data.MilkPlan
import com.tracker.app.data.Reminder
import com.tracker.app.data.Rentee
import com.tracker.app.data.Spending
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

/** Now is Thursday, 17 December 2026, 10:00. */
class AnswersTest {

    private val now = LocalDateTime.of(2026, 12, 17, 10, 0)
    private val today = now.toLocalDate()

    private fun event(title: String, day: LocalDate, hour: Int, minutes: Int = 60) =
        Reminder(title = title, startEpochDay = day.toEpochDay(), minuteOfDay = hour * 60, durationMinutes = minutes)

    private val snapshot = Snapshot(
        now = now,
        reminders = listOf(
            event("Lab", today, 14, 120),
            event("Call Ali", today, 17, 0),
            Reminder(title = "Pay fees", startEpochDay = today.minusDays(2).toEpochDay())
        ),
        spending = listOf(
            Spending("Lunch", "Food", 450.0, today),
            Spending("Petrol", "Transport", 3000.0, today.minusDays(5)),
            Spending("Shoes", "Shopping", 4000.0, LocalDate.of(2026, 11, 20))
        ),
        milkPlans = listOf(MilkPlan(today.toEpochDay(), today.toEpochDay(), 200.0, 2.0)),
        rentees = listOf(Rentee(1, "Ahmed", 20000.0, lastResetMonth = "2026-12"), Rentee(2, "Bilal", 15000.0, true, lastResetMonth = "2026-12"))
    )

    private fun ask(text: String, s: Snapshot = snapshot) = Answers.answer(CommandParser.parse(text, now), s)

    @Test
    fun todaysPlanInOrderWithWhatIsOverdue() = assertEquals(
        "Here is your plan for today:\n• Milk day\n• 2:00 PM – 4:00 PM: Lab\n• 5:00 PM: Call Ali\n\nStill open from before:\n• Pay fees",
        ask("What's on today?")
    )

    @Test
    fun spendingWithCategoriesAndForecast() = assertEquals(
        "You spent Rs 3,450 this month.\n• Transport: Rs 3,000\n• Food: Rs 450\nAt this pace the month ends at about Rs 6,291.",
        ask("how much did I spend this month")
    )

    @Test
    fun budget() {
        assertTrue(ask("how much did I spend this month", snapshot.copy(budget = 3000.0)).endsWith("You are Rs 450 over your budget of Rs 3,000."))
        assertTrue(ask("how much did I spend this month", snapshot.copy(budget = 5000.0)).contains("you will pass your budget"))
        assertTrue(ask("how much did I spend this month", snapshot.copy(budget = 10000.0)).endsWith("Rs 6,550 of your budget is left, about Rs 436 a day."))
    }

    @Test
    fun freeTimeSkipsThePastAndTheEvents() =
        assertEquals("Free today:\n• 10:00 AM – 2:00 PM\n• 4:00 PM – 9:00 PM\nAlso planned: 5:00 PM Call Ali.", ask("am I free today?"))

    @Test
    fun aClashIsMentionedBeforeSaving() {
        assertTrue(ask("meeting today at 3pm").contains("you already have “Lab”"))
        assertFalse(ask("meeting today at 4pm").contains("already have"))
        assertTrue(ask("meeting today at 1pm for 2 hours").contains("“Lab”"))
    }

    @Test
    fun aTimeInThePastIsMentioned() = assertTrue(ask("meeting today at 9am").contains("already over"))

    @Test
    fun rentAndMilk() {
        assertEquals("Rs 20,000 rent is pending:\n• Ahmed: Rs 20,000", ask("who has not paid rent?"))
        assertEquals("The next milk day is Sat 19 Dec.", ask("when is the next milk day"))
        assertEquals("Tomorrow is not a milk day, so there is nothing to skip.", ask("skip milk tomorrow"))
    }
}
