package com.tracker.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ReminderAndMoneyTest {

    private fun day(text: String) = LocalDate.parse(text)
    private fun r(start: String, repeat: Repeat = Repeat.NONE, minute: Int? = null, done: String? = null) =
        Reminder(title = "x", startEpochDay = day(start).toEpochDay(), minuteOfDay = minute, repeat = repeat, doneThroughEpochDay = done?.let { day(it).toEpochDay() })

    @Test
    fun theThirtyFirstStaysTheThirtyFirst() {
        val rent = r("2027-01-31", Repeat.MONTHLY)
        assertEquals(day("2027-02-28"), ReminderMath.nextOn(rent, day("2027-02-01")))
        assertEquals(day("2027-03-31"), ReminderMath.nextOn(rent, day("2027-03-01")))
        assertEquals(day("2027-05-31"), ReminderMath.nextOn(rent, day("2027-05-31")))
    }

    @Test
    fun otherRepeats() {
        assertEquals(day("2026-12-24"), ReminderMath.nextOn(r("2026-12-17", Repeat.WEEKLY), day("2026-12-18")))
        assertEquals(day("2027-02-28"), ReminderMath.nextOn(r("2024-02-29", Repeat.YEARLY), day("2027-01-01")))
        assertEquals(day("2028-02-29"), ReminderMath.nextOn(r("2024-02-29", Repeat.YEARLY), day("2028-01-01")))
        assertTrue(ReminderMath.occursOn(r("2026-12-17", Repeat.DAILY), day("2030-01-01")))
        assertFalse(ReminderMath.occursOn(r("2026-12-17", Repeat.DAILY), day("2026-12-16")))
        assertNull(ReminderMath.nextOn(r("2026-12-17"), day("2026-12-18")))
    }

    @Test
    fun ringingSkipsWhatIsDoneOrOver() {
        val now = day("2026-12-17").atTime(10, 0)
        assertEquals(day("2026-12-18").atTime(9, 30), ReminderMath.nextRing(r("2026-12-01", Repeat.DAILY, 570), now)?.second)
        assertEquals(day("2026-12-19").atTime(9, 30), ReminderMath.nextRing(r("2026-12-01", Repeat.DAILY, 570, done = "2026-12-18"), now)?.second)
        assertEquals(day("2026-12-18").atTime(9, 0), ReminderMath.nextRing(r("2026-12-18"), now)?.second) // all day: 9:00
        assertNull(ReminderMath.nextRing(r("2026-12-17", minute = 540), now))
        assertNull(ReminderMath.nextRing(r("2026-12-20", done = "2026-12-20"), now))
    }

    @Test
    fun onlyOpenOneTimeRemindersAreOverdue() {
        val today = day("2026-12-17")
        assertTrue(ReminderMath.isOverdue(r("2026-12-16"), today))
        assertFalse(ReminderMath.isOverdue(r("2026-12-16", done = "2026-12-16"), today))
        assertFalse(ReminderMath.isOverdue(r("2026-12-17"), today))
        assertFalse(ReminderMath.isOverdue(r("2026-12-16", Repeat.DAILY), today))
    }

    @Test
    fun milkAndGarageCountAsSpendingButReceivedRentDoesNot() {
        val paid = day("2026-12-10").toEpochDay()
        val list = MoneyMath.spending(
            listOf(Expense(1, 500.0, ExpenseCategory.FOOD, "", day("2026-12-12").toEpochDay())),
            listOf(
                Payment(1, Payment.CATEGORY_MILK, label = "Milk (10 L)", amount = 2000.0, paidOnEpochDay = paid),
                Payment(2, Payment.CATEGORY_GARAGE, label = "Garage", amount = 5000.0, paidOnEpochDay = paid),
                Payment(3, Payment.CATEGORY_RENT, label = "Ahmed", amount = 20000.0, paidOnEpochDay = paid)
            )
        )
        assertEquals(listOf("Food", "Milk", "Garage"), list.map { it.category })
        assertEquals(listOf(CategoryTotal("Garage", 5000.0), CategoryTotal("Milk", 2000.0), CategoryTotal("Food", 500.0)), MoneyMath.byCategory(list))
    }

    @Test
    fun forecastNeedsAWeekOfData() {
        assertNull(MoneyMath.forecast(1000.0, day("2026-12-07")))
        assertEquals(3100.0, MoneyMath.forecast(1000.0, day("2026-12-10"))!!, 0.001)
    }

    @Test
    fun overlappingEventsAndFreeTime() {
        fun at(hour: Int, minutes: Int) = AgendaItem(day("2026-12-17"), "e$hour", hour * 60, minutes)
        assertEquals(1, Agenda.conflicts(listOf(at(10, 90), at(11, 60), at(12, 60))).size)
        assertEquals(listOf(FreeSlot(540, 600), FreeSlot(720, 1260)), Agenda.freeSlots(listOf(at(10, 90), at(11, 60))))
        assertEquals(emptyList<FreeSlot>(), Agenda.freeSlots(listOf(at(8, 800))))
    }

    @Test
    fun amountsThatPeopleType() {
        assertEquals(62.5, parseAmount(" 62.5 ")!!, 0.0)
        for (bad in listOf("", "abc", "NaN", "Infinity", "1e9", "-5", "5d", "1,500", "99999999999999")) assertNull(bad, parseAmount(bad))
        assertEquals("1.25", plainNumber(1.25))
        assertEquals("100", plainNumber(100.0))
    }
}
