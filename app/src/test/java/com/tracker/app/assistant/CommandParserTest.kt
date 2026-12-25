package com.tracker.app.assistant

import com.tracker.app.data.ExpenseCategory
import com.tracker.app.data.Repeat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

/** Now is Thursday, 17 December 2026, 10:00. */
class CommandParserTest {

    private val now = LocalDateTime.of(2026, 12, 17, 10, 0)
    private val today = now.toLocalDate()
    private val tomorrow = today.plusDays(1)

    private fun parse(text: String) = CommandParser.parse(text, now)

    private fun reminder(text: String, title: String, date: LocalDate, hour: Int? = null, repeat: Repeat = Repeat.NONE, minutes: Int = 0) =
        assertEquals(text, Command.Propose(ReminderProposal(title, date, hour?.times(60), minutes, repeat)), parse(text))

    private fun expense(text: String, amount: Double, category: ExpenseCategory, note: String, date: LocalDate = today) =
        assertEquals(text, Command.Propose(ExpenseProposal(amount, category, note, date)), parse(text))

    @Test
    fun remindersInEnglish() {
        reminder("Remind me to call Ali tomorrow at 5pm", "Call Ali", tomorrow, 17)
        reminder("remind me tomorrow at 5pm to call Ali", "Call Ali", tomorrow, 17)
        reminder("Set a reminder for the dentist on Friday at 3 pm", "The dentist", tomorrow, 15)
        reminder("Meeting with Sara on Monday from 2 to 4pm", "Meeting with Sara", LocalDate.of(2026, 12, 21), 14, minutes = 120)
        reminder("Schedule a project meeting tomorrow at 11am for 1 hour", "Project meeting", tomorrow, 11, minutes = 60)
        reminder("gym every day at 6pm", "Gym", today, 18, Repeat.DAILY)
        reminder("Submit assignment on 20 dec", "Submit assignment", LocalDate.of(2026, 12, 20))
        reminder("remind me to buy eggs", "Buy eggs", today)
    }

    @Test
    fun remindersInRomanUrdu() {
        reminder("kal shaam 5 baje dawai yaad dilana", "Dawai", tomorrow, 17)
        reminder("mujhe kal 5 baje dawai lene ka yaad dilana", "Dawai lene", tomorrow, 17)
        reminder("parson subah 10 baje bank jana hai", "Bank jana", today.plusDays(2), 10)
        reminder("har mahine ki 5 ko bijli ka bill yaad dilana", "Bijli ka bill", LocalDate.of(2027, 1, 5), repeat = Repeat.MONTHLY)
    }

    @Test
    fun aReminderMayContainAnAmount() {
        reminder("remind me to pay Ahmed 5000 tomorrow", "Pay Ahmed 5000", tomorrow)
        reminder("meeting in room 204 tomorrow at 3pm", "Meeting in room 204", tomorrow, 15)
    }

    @Test
    fun expenses() {
        expense("petrol 1200", 1200.0, ExpenseCategory.TRANSPORT, "Petrol")
        expense("1200 petrol", 1200.0, ExpenseCategory.TRANSPORT, "Petrol")
        expense("spent 450 on lunch", 450.0, ExpenseCategory.FOOD, "Lunch")
        expense("Lunch Rs 450", 450.0, ExpenseCategory.FOOD, "Lunch")
        expense("I paid 2,500 rs for the electricity bill yesterday", 2500.0, ExpenseCategory.BILLS, "Electricity bill", today.minusDays(1))
        expense("bought shoes for 3.5k", 3500.0, ExpenseCategory.SHOPPING, "Shoes")
        expense("sabzi 350 rupay", 350.0, ExpenseCategory.GROCERIES, "Sabzi")
        expense("chai 62.50", 62.5, ExpenseCategory.FOOD, "Chai")
        expense("Rs 100", 100.0, ExpenseCategory.OTHER, "")
    }

    @Test
    fun expensesInRomanUrdu() {
        expense("kal 1500 ka petrol dalwaya", 1500.0, ExpenseCategory.TRANSPORT, "Petrol", today.minusDays(1))
        expense("2 hazar kharch hue dawai par", 2000.0, ExpenseCategory.HEALTH, "Dawai")
        expense("uber ko 400 diye", 400.0, ExpenseCategory.TRANSPORT, "Uber")
    }

    @Test
    fun anExpenseIsNeverInTheFuture() {
        val p = (parse("paid 500 for lunch on 2027-05-05") as Command.Propose).proposal as ExpenseProposal
        assertEquals(today, p.date)
    }

    @Test
    fun questionsAboutThePlan() {
        assertEquals(Command.ShowAgenda(Period(today, today, "today")), parse("What's on today?"))
        assertEquals(Command.ShowAgenda(Period(tomorrow, tomorrow, "tomorrow")), parse("what is my schedule tomorrow"))
        assertEquals(Command.ShowAgenda(Period(today, today.plusDays(6), "the next 7 days")), parse("What's on this week?"))
        assertEquals(Command.ShowAgenda(Period(tomorrow, tomorrow, "tomorrow")), parse("kal kya hai"))
        assertEquals(Command.ShowFreeTime(tomorrow), parse("Am I free tomorrow?"))
        assertEquals(Command.ShowFreeTime(today), parse("aaj main free hun?"))
    }

    @Test
    fun questionsAboutMoney() {
        val month = Period(LocalDate.of(2026, 12, 1), today, "this month")
        assertEquals(Command.ShowSpending(month, null), parse("How much did I spend this month?"))
        assertEquals(Command.ShowSpending(month, ExpenseCategory.TRANSPORT), parse("how much did I spend on petrol"))
        assertEquals(Command.ShowSpending(month, null), parse("is mahine kitna kharcha hua"))
        assertEquals(Command.ShowSpending(Period(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30), "last month"), null), parse("what did I spend last month"))
        assertEquals(Command.ShowSpending(Period(today.minusDays(1), today.minusDays(1), "yesterday"), null), parse("kal kitna kharch hua"))
    }

    @Test
    fun amountsInWords() {
        expense("petrol dhai hazar", 2500.0, ExpenseCategory.TRANSPORT, "Petrol")
        expense("chai paanch sau rupay", 500.0, ExpenseCategory.FOOD, "Chai")
        expense("5 kg aata 1200", 1200.0, ExpenseCategory.GROCERIES, "5 kg aata")
    }

    @Test
    fun anEveningClassStaysInTheEvening() {
        val p = (parse("kal shaam 5 se 7 baje class") as Command.Propose).proposal as ReminderProposal
        assertEquals(tomorrow, p.date)
        assertEquals(17 * 60, p.minuteOfDay)
        assertEquals(120, p.durationMinutes)
        assertEquals("Class", p.title)
    }

    @Test
    fun milkAndRent() {
        assertEquals(Command.ShowMilkBill, parse("how much is the milk bill"))
        assertEquals(Command.ShowMilkBill, parse("doodh ka hisab"))
        assertEquals(Command.ShowRent, parse("who has not paid rent?"))
        assertEquals(Command.Propose(SkipMilkProposal(tomorrow)), parse("skip milk tomorrow"))
        assertEquals(Command.Propose(SkipMilkProposal(tomorrow)), parse("kal doodh nahi chahiye"))
        expense("doodh 480", 480.0, ExpenseCategory.GROCERIES, "Doodh")
    }

    @Test
    fun somethingStillToPayIsAReminder() {
        reminder("fees 45000 jama karwani hai 10 january tak", "Fees 45000 jama karwani", LocalDate.of(2027, 1, 10))
        reminder("pay Ahmed 5000 on friday", "Pay Ahmed 5000", tomorrow)
        reminder("pay the gas bill before friday", "Pay the gas bill", tomorrow)
    }

    @Test
    fun receivedMoneyIsNotAnExpense() = assertEquals(Command.Unknown, parse("rent 25000 received from Ahmed"))

    @Test
    fun aQuestionNeverBecomesAReminder() {
        val monday = LocalDate.of(2026, 12, 21)
        assertEquals(Command.ShowAgenda(Period(tomorrow, tomorrow, "tomorrow")), parse("do I have anything on friday"))
        assertEquals(Command.ShowAgenda(Period(monday, monday, "Mon 21 Dec")), parse("am I busy on monday"))
        assertEquals(Command.ShowSpending(Period(today.minusDays(1), today.minusDays(1), "yesterday"), null), parse("what did I buy yesterday"))
        assertEquals(Command.ShowNextMilkDay, parse("when is the next milk day"))
        assertEquals(Command.Unknown, parse("is it going to rain tomorrow"))
    }

    @Test
    fun deletingIsLeftToTheCalendar() {
        for (text in listOf("delete the dentist reminder", "cancel my meeting tomorrow", "move the meeting to friday")) {
            assertEquals(text, Command.ChangeExisting, parse(text))
        }
    }

    @Test
    fun otherTextIsNotGuessed() {
        for (text in listOf("", "banana", "I like my new phone", "tomorrow", "what is the capital of France")) {
            assertEquals(text, Command.Unknown, parse(text))
        }
        assertEquals(Command.Help, parse("help"))
        assertEquals(Command.Help, parse("salam"))
    }

    @Test
    fun noSentenceCrashesTheParser() {
        val words = listOf("remind", "kal", "5", "baje", "12:60", "99/99", "every", "rs", "1,2,3", "for", "31", "feb", "0", "am", "paune", "har", "month",
            "spent", "999999999999999999999", "in", "to", "-", "😀", "اردو", "13 pm", "the", "0th", "doodh", "nahi", "next", "?", "half an", "00:00")
        val random = java.util.Random(1)
        val sentences = if (System.getProperty("java.vm.name") == "Dalvik") 500 else 10_000 // a phone is much slower
        repeat(sentences) {
            val text = (0..random.nextInt(7)).joinToString(" ") { words[random.nextInt(words.size)] }
            val command = try {
                parse(text)
            } catch (e: Exception) {
                throw AssertionError("Crash for: $text", e)
            }
            val p = (command as? Command.Propose)?.proposal
            if (p is ReminderProposal) assertTrue(text, p.minuteOfDay in listOf(null) + (0 until 1440) && p.durationMinutes >= 0 && p.title.isNotBlank())
            if (p is ExpenseProposal) assertTrue(text, p.amount > 0 && !p.date.isAfter(today))
        }
    }
}
