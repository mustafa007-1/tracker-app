package com.tracker.app.assistant

import com.tracker.app.data.ExpenseCategory
import com.tracker.app.data.MAX_AMOUNT
import com.tracker.app.data.Repeat
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

/** Turns a sentence into a [Command], on the phone and without internet. */
object CommandParser {

    private fun String.has(words: String) = Regex("""\b(?:$words)\b""", RegexOption.IGNORE_CASE).containsMatchIn(this)

    private const val REMIND = "remind|reminder|yaad|alarm|don'?t forget|bhoolna|bhulna"
    private const val EVENT = "meeting|appointment|event|class|lecture|exam|paper|quiz|viva|interview|call|party|flight|deadline|schedule|book"
    private const val SPENT = "spent|paid|bought|cost|expense|kharch|kharcha|kharche|kharida|kharidi|kharide|diye|diya|dia|lagay|lage|laga|dalwaya|dalwayi|bharwaya|karwaya|karwayi"
    /** Something still to do, so a number in it is not money already spent. */
    private const val TO_DO = "karna|karni|karne|karwani|karwana|karwane|dena|deni|dene|jana|lena|leni|lene|tak|due|deadline|need to|have to|must|before"
    private const val QUESTION_START = "do i|did i|am i|is|are|was|can i|should i|what|what's|whats|when|where|which|who|how|why|kya|kab|kahan|kaun|kitna|kitne|kitni"
    private const val CHANGE = "delete|remove|cancel|move|reschedule|postpone|change|edit|hatao|hata do|khatam"
    private const val ASK = "how much|how many|kitna|kitne|kitni|total|show|what|what's|whats|which|who|when|list|kya|kaun|kis|kab|batao|bata|dikhao|hisab|hisaab"
    private const val MONEY_WORDS = "spend|spent|spending|expense|expenses|kharch|kharcha|kharche"
    private const val CURRENCY = """rs\.?|pkr|rupees|rupee|rupay|rupaye|rupe|₹|\$|/-"""

    private val amount = Regex(
        """(?<![\w.:/-])(rs\.?|pkr|₹|\$)?\s?(\d{1,3}(?:,\d{2,3})+|\d+)(\.\d{1,2})?\s?(k|hazar|hazaar|lakh|lac)?(?:\s?($CURRENCY))?(?![\w:]|/\d|-\d)""",
        RegexOption.IGNORE_CASE
    )

    fun parse(sentence: String, now: LocalDateTime): Command {
        val text = sentence.trim().replace('’', '\'')
        if (text.isEmpty()) return Command.Unknown
        if (text.length <= 25 && text.has("help|madad|hi|hello|salam|hey") && !text.any(Char::isDigit)) return Command.Help
        question(text, now)?.let { return it }
        skipMilk(text, now)?.let { return it }
        if (Regex("""^(?:please )?(?:$CHANGE)\b""", RegexOption.IGNORE_CASE).containsMatchIn(text)) return Command.ChangeExisting
        // A question that wasn't answered above must not become a reminder called "Am I ..."
        if (text.endsWith("?") || Regex("""^(?:$QUESTION_START)\b""", RegexOption.IGNORE_CASE).containsMatchIn(text)) return Command.Unknown
        expense(text, now)?.let { return it }
        return reminder(text, now)
    }

    // ---------- Questions ----------

    private fun question(text: String, now: LocalDateTime): Command? {
        val today = now.toLocalDate()
        val asks = text.has(ASK) || text.endsWith("?")
        if (text.has(REMIND) && !text.has("what|which|show|list|kya|dikhao|batao")) return null
        if (text.has("free|khali|available|faarigh|farigh") && (asks || text.has("am i|slot|time|hun|hoon"))) {
            return Command.ShowFreeTime(WhenParser.parse(text, now).date ?: today)
        }
        if (text.has("milk|doodh") && text.has("next|agla") && text.has("day|din|kab|when")) return Command.ShowNextMilkDay
        if (text.has("milk|doodh") && text.has("bill|due|hisab|hisaab|kitna|kitne|how much|owe|baqi")) return Command.ShowMilkBill
        if (text.has("rent|kiraya|rentee|rentees|kirayedar") && (text.has("who|kis|kaun|pending|baqi|unpaid|due|status") || text.has("how much|kitna"))) {
            return Command.ShowRent
        }
        if (text.has("$MONEY_WORDS|did i (?:buy|pay)|kharida") && asks || text.has("my expenses|mera kharcha|kharcha batao")) {
            val category = ExpenseCategory.find(text.replace(Regex("bills?", RegexOption.IGNORE_CASE)) { if (text.has("on bills?|bills? par|bills? pe")) "bill" else "" })
            return Command.ShowSpending(period(text, now, past = true) ?: thisMonth(today), category)
        }
        val agendaWords = text.has("agenda|schedule|calendar|calender|plans?|planned|reminders?|tasks?|to ?do|busy|masroof|kaam|milk days?")
        if ((asks && agendaWords && !startsNew(text)) || text.has("what's on|whats on|what is on|what do i have|do i have|am i busy|anything on|kya hai|kya kya")) {
            return Command.ShowAgenda(period(text, now, past = false) ?: Period(today, today, "today"))
        }
        return null
    }

    /** "Schedule a meeting ..." adds something, "show my schedule" asks. */
    private fun startsNew(text: String) =
        Regex("""^(?:please )?(?:schedule|plan|add|set|create|book|new)\b""", RegexOption.IGNORE_CASE).containsMatchIn(text)

    private fun thisMonth(today: LocalDate) = Period(today.withDayOfMonth(1), today, "this month")

    private fun period(text: String, now: LocalDateTime, past: Boolean): Period? {
        val today = now.toLocalDate()
        val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val month = YearMonth.from(today)
        return when {
            text.has("last month|pichle mahine|pichhle mahine|guzishta mahine") ->
                month.minusMonths(1).let { Period(it.atDay(1), it.atEndOfMonth(), "last month") }
            text.has("last week|pichle hafte|pichhle hafte") -> Period(monday.minusWeeks(1), monday.minusDays(1), "last week")
            text.has("next week|agle hafte|aglay hafte") -> Period(monday.plusWeeks(1), monday.plusDays(13), "next week")
            text.has("this week|week|is hafte|hafte|hafta") ->
                if (past) Period(monday, today, "this week") else Period(today, today.plusDays(6), "the next 7 days")
            text.has("this month|month|is mahine|mahine|mahina") ->
                if (past) thisMonth(today) else Period(today, month.atEndOfMonth(), "the rest of this month")
            text.has("this year|year|is saal|saal") -> Period(today.withDayOfYear(1), today, "this year")
            else -> WhenParser.parse(text, now, past).date?.let { Period(it, it, dayName(it, today)) }
        }
    }

    // ---------- Milk ----------

    private fun skipMilk(text: String, now: LocalDateTime): Command? {
        if (!text.has("milk|doodh")) return null
        val negative = text.has("skip|skipped|no milk|nahi|nahin|nai|cancel|mat")
        if (!negative || text.has(REMIND)) return null
        return Command.Propose(SkipMilkProposal(WhenParser.parse(text, now).date ?: now.toLocalDate()))
    }

    // ---------- Expenses ----------

    private fun expense(text: String, now: LocalDateTime): Command? {
        if (text.has("$REMIND|received|every|har|got paid|mila|mili|mile|wasool")) return null
        val spent = text.has(SPENT)
        val whenFound = WhenParser.parse(text, now, past = true)
        val found = amount.findAll(whenFound.rest).maxByOrNull { if (it.groupValues[1].isNotEmpty() || it.groupValues[5].isNotEmpty()) 2 else 1 }
            ?: return null
        val (before, whole, decimals, unit, after) = found.destructured
        val currency = before.isNotEmpty() || after.isNotEmpty()
        val today = now.toLocalDate()
        val future = !spent && !currency && (whenFound.minuteOfDay != null || whenFound.repeat != Repeat.NONE || text.has(EVENT) ||
            text.has("tomorrow|next|$TO_DO") || Regex("^(?:pay|buy|get|submit|send)\\b", RegexOption.IGNORE_CASE).containsMatchIn(text) && whenFound.date != null)
        if (future || whenFound.repeat != Repeat.NONE) return null

        val factor = when (unit.lowercase()) {
            "k", "hazar", "hazaar" -> 1_000.0
            "lakh", "lac" -> 100_000.0
            else -> 1.0
        }
        val value = (whole.replace(",", "") + decimals).toDouble() * factor
        if (value <= 0 || value > MAX_AMOUNT) return null

        val note = WhenParser.tidy(
            whenFound.rest.removeRange(found.range)
                .replace(Regex("""\b(?:$SPENT|i|maine|mene|mein ne|add|an?|the|of|for|on|rs|pkr|rupees|rupay|rupaye|ka|ki|ke|ko|par|pe|mein|hue|hua|hui|please|of)\b""", RegexOption.IGNORE_CASE), " ")
        )
        if (!spent && !currency && note.split(" ").size > 5) return null // a long sentence with a number in it
        val date = whenFound.date?.takeIf { !it.isAfter(today) } ?: today
        val category = ExpenseCategory.find(text) ?: ExpenseCategory.OTHER
        return Command.Propose(ExpenseProposal(value, category, note.replaceFirstChar(Char::uppercase), date))
    }

    // ---------- Reminders and events ----------

    private val lead = Regex(
        """^(?:please |plz |hey |ok )*(?:can you |could you )?(?:remind me(?: to| about| that| of| for)?|set (?:a |an )?(?:reminder|alarm)(?: to| for| about)?|reminder(?: to| for)?:?|add (?:a |an )?(?:reminder|event|task|meeting)?(?: to| for| about| called)?|create (?:a |an )?(?:reminder|event)?(?: to| for| about)?|schedule (?:a |an )?|book (?:a |an )?|don'?t forget(?: to)?|i have (?:a |an |to )?|i need to |mujhe |mujhay |muje )""",
        RegexOption.IGNORE_CASE
    )
    private val trail = Regex(
        """(?: (?:ka|ki|ke|k|ko))?(?: ?\b(?:yaad|yad) (?:dila ?(?:o|na|dena|do|dein|den)|rakhna|karwana|kara ?(?:o|na|dena)|dilaana)| (?:please|plz))$""",
        RegexOption.IGNORE_CASE
    )

    private fun reminder(text: String, now: LocalDateTime): Command {
        val found = WhenParser.parse(text, now)
        if (found.isEmpty && !text.has(REMIND)) return Command.Unknown

        var title = found.rest
        repeat(3) { title = WhenParser.tidy(title.replace(lead, "").replace(trail, "")) }
        title = title
            .replace(Regex("""^(?:to|about|that|ke|k|ko|on|at|for)\s+""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s+(?:on|at|by|for|from|before|until|till|tak|ko|ka|ki|ke|k|hai|he)$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s+(?:hai|he)$""", RegexOption.IGNORE_CASE), "")
            .trim()
        if (title.isEmpty()) {
            if (!text.has(REMIND)) return Command.Unknown // only a date, nothing to do
            title = "Reminder"
        }
        return Command.Propose(
            ReminderProposal(
                title = title.replaceFirstChar(Char::uppercase),
                date = found.date ?: now.toLocalDate(),
                minuteOfDay = found.minuteOfDay,
                durationMinutes = found.durationMinutes,
                repeat = found.repeat
            )
        )
    }
}
