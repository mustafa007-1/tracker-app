package com.tracker.app.assistant

import com.tracker.app.data.Repeat
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Month
import java.time.temporal.TemporalAdjusters

/** What a sentence says about time. [rest] is the sentence without those words. */
data class When(
    val date: LocalDate?,
    val minuteOfDay: Int?,
    val durationMinutes: Int,
    val repeat: Repeat,
    val rest: String
) {
    val isEmpty: Boolean
        get() = date == null && minuteOfDay == null && repeat == Repeat.NONE
}

/**
 * Finds dates, times and repeats in English and Roman Urdu: "tomorrow at 5pm", "kal shaam 5 baje",
 * "every monday", "har mahine", "in 20 minutes", "20 dec", "sadhe 4 baje".
 *
 * "Kal" means both yesterday and tomorrow, so the caller says with `past` which one fits:
 * money was spent yesterday, a reminder is for tomorrow.
 */
object WhenParser {

    private val weekdays: Map<String, DayOfWeek> = mapOf(
        "monday" to DayOfWeek.MONDAY, "peer" to DayOfWeek.MONDAY, "somwar" to DayOfWeek.MONDAY,
        "tuesday" to DayOfWeek.TUESDAY, "mangal" to DayOfWeek.TUESDAY,
        "wednesday" to DayOfWeek.WEDNESDAY, "budh" to DayOfWeek.WEDNESDAY,
        "thursday" to DayOfWeek.THURSDAY, "jumerat" to DayOfWeek.THURSDAY, "jumeraat" to DayOfWeek.THURSDAY,
        "friday" to DayOfWeek.FRIDAY, "juma" to DayOfWeek.FRIDAY, "jumma" to DayOfWeek.FRIDAY,
        "saturday" to DayOfWeek.SATURDAY, "sanichar" to DayOfWeek.SATURDAY,
        "sunday" to DayOfWeek.SUNDAY, "itwar" to DayOfWeek.SUNDAY, "itwaar" to DayOfWeek.SUNDAY
    )
    private val weekdayWords = weekdays.keys.sortedByDescending { it.length }.joinToString("|")

    private val months = Month.entries.associateBy { it.name.lowercase().take(3) }
    private const val MONTH_WORDS =
        "jan(?:uary)?|feb(?:ruary)?|mar(?:ch)?|apr(?:il)?|may|june?|july?|aug(?:ust)?|sep(?:t(?:ember)?)?|oct(?:ober)?|nov(?:ember)?|dec(?:ember)?"

    private const val MORNING = "subah|subha|morning"
    private const val NOON = "dopahar|dopeher|afternoon"
    private const val EVENING = "shaam|sham|evening"
    private const val NIGHT = "raat|night"
    private const val PART = "$MORNING|$NOON|$EVENING|$NIGHT"
    private const val BAJE = "baje|bajay|bajey|bje|bjy"
    // Not "[:.]": Android's regex engine reads "[:" as the start of a character class and crashes.
    private const val CLOCK = """(\d{1,2})(?:[.:]([0-5]\d))?"""

    private class Text(var value: String) {
        /** If [pattern] is found, removes it and returns its groups. */
        fun take(pattern: String): List<String>? {
            val m = Regex("""(?<![\w/:.-])(?:$pattern)(?![\w/:]|[.-]\d)""", RegexOption.IGNORE_CASE).find(value) ?: return null
            value = value.removeRange(m.range).let { it.substring(0, m.range.first) + " " + it.substring(m.range.first) }
            return m.groupValues.map { it.lowercase() }
        }
    }

    fun parse(sentence: String, now: LocalDateTime, past: Boolean = false): When {
        val text = Text(sentence)
        val today = now.toLocalDate()
        var date: LocalDate? = null
        var minute: Int? = null
        var duration = 0
        var repeat = Repeat.NONE

        // "in 20 minutes": date and time at once
        val soon = text.take("""(?:in|after) (\d{1,3}|an?|half an) (minutes?|mins?|hours?|hrs?)""")
            ?: text.take("""(\d{1,3}|aik|ek|adhe|aadhe) (minutes?|mint|min|ghante|ghanta|ghantay) (?:baad|mein|me)""")
        if (soon != null) {
            val unit = if (soon[2].startsWith("m")) 1L else 60L
            val minutes = when (soon[1]) {
                "a", "an", "aik", "ek" -> unit
                "half an", "adhe", "aadhe" -> unit / 2
                else -> soon[1].toLong() * unit
            }
            val at = now.plusMinutes(minutes)
            return When(at.toLocalDate(), at.hour * 60 + at.minute, 0, Repeat.NONE, tidy(text.value))
        }

        // Length of an event
        val length = text.take("""for (\d{1,3}(?:\.5)?|an?|half an) (hours?|hrs?|minutes?|mins?)""")
            ?: text.take("""(\d{1,3}(?:\.5)?|aik|ek|adhe|aadhe) (ghante|ghanta|ghantay|minute|mint) (?:ke|k) (?:liye|lye)""")
        if (length != null) {
            val unit = if (length[2].startsWith("m")) 1.0 else 60.0
            duration = when (length[1]) {
                "a", "an", "aik", "ek" -> unit
                "half an", "adhe", "aadhe" -> unit / 2
                else -> length[1].toDouble() * unit
            }.toInt()
        }

        // Repeats
        text.take("""(?:every|har) ($weekdayWords)(?: ko)?""")?.let {
            repeat = Repeat.WEEKLY
            date = today.with(TemporalAdjusters.nextOrSame(weekdays.getValue(it[1])))
        }
        if (repeat == Repeat.NONE) {
            (text.take("""(?:on )?(?:the )?(\d{1,2})(?:st|nd|rd|th)? (?:of )?(?:every|each) month""")
                ?: text.take("""har (?:mahine|maheene|mahinay|month) (?:ki |ko )?(\d{1,2})(?: (?:tareekh|tarikh))?(?: ko)?(?! (?:$BAJE))"""))
                ?.let { groups ->
                    groups[1].toInt().takeIf { it in 1..31 }?.let {
                        repeat = Repeat.MONTHLY
                        date = nextDayOfMonth(today, it)
                    }
                }
        }
        if (repeat == Repeat.NONE) {
            repeat = when {
                text.take("every ?day|daily|har roz|rozana|roz|har din") != null -> Repeat.DAILY
                text.take("every week|weekly|har hafte|har hafta") != null -> Repeat.WEEKLY
                text.take("every month|monthly|har mahine|har maheene|har mahinay") != null -> Repeat.MONTHLY
                text.take("every year|yearly|har saal") != null -> Repeat.YEARLY
                else -> Repeat.NONE
            }
        }

        val tonight = text.take("tonight|aaj raat(?: ko)?") != null
        if (tonight) date = today
        if (date == null) date = takeDate(text, today, past)

        // Times
        val range = text.take("""(?:from )?$CLOCK ?(am|pm)? ?(?:to|-|se) ?$CLOCK ?(am|pm|$BAJE)(?: tak)?""")
        if (range != null) {
            val half = range[6].takeIf { it == "am" || it == "pm" }
            val end = clock(range[4], range[5], half, null)
            val start = clock(range[1], range[2], range[3].ifEmpty { half }, null)
            if (start != null && end != null) {
                minute = if (start > end && start >= 12 * 60) start - 12 * 60 else start // "11 to 1pm"
                duration = (end - minute).coerceAtLeast(0)
            }
        }
        if (minute == null) {
            val t = takeTime(text, tonight)
            if (t != null) {
                minute = t.minute
                if (t.guessed && minute < 12 * 60 && (date == null || date == today) && repeat == Repeat.NONE &&
                    minute <= now.hour * 60 + now.minute
                ) minute = minute + 12 * 60 // "at 8" said at 10 in the morning means tonight
                if (t.nextDay) date = (date ?: today).plusDays(1)
            } else if (tonight) minute = 20 * 60
        }

        if (minute != null && date == null && !past) {
            val later = minute > now.hour * 60 + now.minute
            date = if (later) today else today.plusDays(1)
        }
        if (date == null && repeat != Repeat.NONE) date = today
        return When(date, minute, duration, repeat, tidy(text.value))
    }

    private fun takeDate(text: Text, today: LocalDate, past: Boolean): LocalDate? {
        val direction = if (past) -1L else 1L
        if (text.take("day after tomorrow") != null) return today.plusDays(2)
        if (text.take("day before yesterday") != null) return today.minusDays(2)
        if (text.take("parson|parso|parsoon") != null) return today.plusDays(2 * direction)
        if (text.take("tomorrow|tmrw|tmr") != null) return today.plusDays(1)
        if (text.take("yesterday") != null) return today.minusDays(1)
        if (text.take("kal") != null) return today.plusDays(direction)
        if (text.take("today|aaj|aj") != null) return today

        (text.take("""(?:in|after) (\d{1,3}|a) (days?|weeks?|months?)""")
            ?: text.take("""(\d{1,3}|aik|ek) (din|hafte|hafta|mahine|mahina) baad"""))?.let {
            val n = it[1].toLongOrNull() ?: 1
            return when (it[2].first()) {
                'd' -> today.plusDays(n)
                'w', 'h' -> today.plusWeeks(n)
                else -> today.plusMonths(n)
            }
        }
        (text.take("""(\d{1,3}) days? ago""") ?: text.take("""(\d{1,3}) din pehle"""))?.let { return today.minusDays(it[1].toLong()) }
        text.take("next week|agle hafte|aglay hafte")?.let { return today.plusWeeks(1) }

        text.take("""(\d{4})-(\d{1,2})-(\d{1,2})""")?.let { return date(it[1].toInt(), it[2].toInt(), it[3].toInt()) }
        text.take("""(\d{1,2})[/-](\d{1,2})(?:[/-](\d{4}))?""")?.let {
            return nearest(it[3].toIntOrNull(), it[2].toInt(), it[1].toInt(), today, past)
        }
        val named = text.take("""(?:on )?(?:the )?(\d{1,2})(?:st|nd|rd|th)?(?: of)? ($MONTH_WORDS)(?:,? (\d{4}))?(?: ko)?""")
            ?: text.take("""(?:on )?($MONTH_WORDS) (\d{1,2})(?:st|nd|rd|th)?(?:,? (\d{4}))?""")?.let { listOf(it[0], it[2], it[1], it[3]) }
        if (named != null) {
            return nearest(named[3].toIntOrNull(), months.getValue(named[2].take(3)).value, named[1].toInt(), today, past)
        }
        (text.take("""(?:on )?the (\d{1,2})(?:st|nd|rd|th)""") ?: text.take("""(\d{1,2}) (?:tareekh|tarikh)(?: ko)?"""))?.let {
            val day = it[1].toInt()
            if (day !in 1..31) return null
            if (!past) return nextDayOfMonth(today, day)
            return generateSequence(0L) { m -> m + 1 }.map { m -> today.minusMonths(m) }
                .first { m -> day <= m.lengthOfMonth() && !m.withDayOfMonth(day).isAfter(today) }.withDayOfMonth(day)
        }

        val weekday = text.take("""(?:on |this |next |last |coming |agle |aglay )?($weekdayWords)(?: ko| ke din)?""")?.get(1)?.let(weekdays::getValue)
            ?: text.take("""(?:on|this|next|last|every) (mon|tue|tues|wed|thu|thurs|fri|sat|sun)""")?.get(1)
                ?.let { short -> DayOfWeek.entries.first { it.name.lowercase().startsWith(short.take(3)) } }
        return weekday?.let {
            today.with(if (past) TemporalAdjusters.previousOrSame(it) else TemporalAdjusters.next(it))
        }
    }

    private class Time(val minute: Int, val guessed: Boolean = false, val nextDay: Boolean = false)

    private fun takeTime(text: Text, tonight: Boolean): Time? {
        // "sadhe 4 baje" = 4:30, "sawa 4" = 4:15, "paune 4" = 3:45
        val fraction = text.take("""(?:($PART)(?: ko| mein| me)? )?(sadhe|saadhe|sawa|paune|pone) (\d{1,2})(?: (?:$BAJE))?(?: ($PART)(?: ko)?)?""")
        if (fraction != null) {
            val part = fraction[1].ifEmpty { fraction[4] }.ifEmpty { if (tonight) "raat" else "" }
            val add = when (fraction[2]) {
                "sawa" -> 15
                "paune", "pone" -> -15
                else -> 30
            }
            return clock(fraction[3], "", null, part)?.let { Time(Math.floorMod(it + add, 24 * 60), part.isEmpty()) }
        }
        (text.take("""(?:at |by |around )?$CLOCK ?(am|pm|a\.m\.|p\.m\.)""") ?: text.take("""(?:at |by |around )?$CLOCK ?(am|pm)"""))?.let { g ->
            return clock(g[1], g[2], g[3].replace(".", ""), null)?.let { Time(it) }
        }
        val withPart = text.take("""(?:at |in the )?($PART)(?: ko| mein| me)?(?: at)? $CLOCK(?: (?:$BAJE))?""")
            ?: text.take("""(?:at )?$CLOCK(?: (?:$BAJE))?(?: (?:in the|at))? ($PART)(?: ko)?""")?.let { listOf(it[0], it[3], it[1], it[2]) }
        if (withPart != null) {
            val midnight = withPart[2] == "12" && Regex(NIGHT).matches(withPart[1])
            return clock(withPart[2], withPart[3], null, withPart[1])?.let { Time(it, nextDay = midnight) }
        }
        val plain = text.take("""(?:at |by |around )?$CLOCK (?:$BAJE|o'?clock)""")
            ?: text.take("""(?:at|by|around) $CLOCK""")
            ?: text.take("""(\d{1,2}):([0-5]\d)""")
        if (plain != null) {
            val part = if (tonight) "raat" else null
            return clock(plain[1], plain[2], null, part)?.let { Time(it, guessed = part == null && plain[1].toInt() <= 12) }
        }
        if (text.take("(?:at )?noon") != null) return Time(12 * 60)
        if (text.take("(?:at )?midnight") != null) return Time(0, nextDay = true)
        val part = text.take("(?:in the |at )?($PART)(?: ko)?")?.get(1) ?: return null
        return Time(
            when {
                Regex(MORNING).matches(part) -> 9 * 60
                Regex(NOON).matches(part) -> 14 * 60
                Regex(EVENING).matches(part) -> 18 * 60
                else -> 21 * 60
            }
        )
    }

    /** Minutes after midnight. Without am, pm or a part of the day, 1 to 6 means the afternoon. */
    private fun clock(hourText: String, minuteText: String, half: String?, part: String?): Int? {
        val hour = hourText.toInt()
        val minute = minuteText.toIntOrNull() ?: 0
        if (hour > 23 || (half != null && half.isNotEmpty() && hour !in 1..12)) return null
        val h = when {
            half == "am" -> hour % 12
            half == "pm" -> hour % 12 + 12
            hour > 12 || hour == 0 -> hour
            part.isNullOrEmpty() -> if (hour in 1..6) hour + 12 else hour
            Regex(MORNING).matches(part) -> hour % 12
            Regex(NOON).matches(part) -> if (hour in 10..12) hour else hour + 12
            Regex(EVENING).matches(part) -> hour % 12 + 12
            else -> if (hour == 12) 0 else if (hour >= 6) hour + 12 else hour // night: 1 to 5 is after midnight
        }
        return h * 60 + minute
    }

    private fun date(year: Int, month: Int, day: Int): LocalDate? =
        if (month in 1..12 && day in 1..java.time.YearMonth.of(year, month).lengthOfMonth()) LocalDate.of(year, month, day) else null

    /** Without a year: the next such day, or the last one for `past`. */
    private fun nearest(year: Int?, month: Int, day: Int, today: LocalDate, past: Boolean): LocalDate? {
        if (year != null) return date(year, month, day)
        val years = if (past) (today.year downTo today.year - 8) else (today.year..today.year + 8)
        return years.asSequence().mapNotNull { date(it, month, day) }
            .firstOrNull { if (past) !it.isAfter(today) else !it.isBefore(today) }
    }

    private fun nextDayOfMonth(today: LocalDate, day: Int): LocalDate =
        generateSequence(today.withDayOfMonth(1)) { it.plusMonths(1) }
            .first { day <= it.lengthOfMonth() && !it.withDayOfMonth(day).isBefore(today) }
            .withDayOfMonth(day)

    fun tidy(text: String): String = text.replace(Regex("""\s+"""), " ").replace(Regex(""" ([,.?!])"""), "$1").trim(' ', ',', '.', '-')
}
