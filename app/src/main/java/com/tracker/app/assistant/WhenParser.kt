package com.tracker.app.assistant

import com.tracker.app.data.Repeat
import romanurdu.DateTimeParser
import java.time.LocalDate
import java.time.LocalDateTime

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
 * Finds dates, times and repeats in English and Roman Urdu, with the Roman Urdu Parser library:
 * https://github.com/mustafa007-1/roman-urdu-parser. A wrongly read sentence is fixed there.
 *
 * "Kal" means both yesterday and tomorrow, so the caller says with `past` which one fits:
 * money was spent yesterday, a reminder is for tomorrow.
 */
object WhenParser {

    fun parse(sentence: String, now: LocalDateTime, past: Boolean = false): When {
        val found = DateTimeParser.parse(sentence, now, past)
        return When(
            date = found.date,
            minuteOfDay = found.time?.let { it.hour * 60 + it.minute },
            durationMinutes = found.duration.toMinutes().toInt(),
            repeat = Repeat.valueOf(found.repeat.name),
            rest = found.rest
        )
    }

    fun tidy(text: String): String =
        text.replace(Regex("""\s+"""), " ").replace(Regex(""" ([,.?!])"""), "$1").trim(' ', ',', '.', '-')
}
