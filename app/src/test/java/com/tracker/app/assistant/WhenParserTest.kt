package com.tracker.app.assistant

import com.tracker.app.data.Repeat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

/** Now is Thursday, 17 December 2026, 10:00. */
class WhenParserTest {

    private val now = LocalDateTime.of(2026, 12, 17, 10, 0)

    private fun check(text: String, date: String?, time: String? = null, past: Boolean = false, repeat: Repeat = Repeat.NONE, minutes: Int = 0) {
        val w = WhenParser.parse(text, now, past)
        assertEquals("date of: $text", date, w.date?.toString())
        assertEquals("time of: $text", time, w.minuteOfDay?.let { "%02d:%02d".format(it / 60, it % 60) })
        assertEquals("repeat of: $text", repeat, w.repeat)
        assertEquals("duration of: $text", minutes, w.durationMinutes)
    }

    @Test
    fun englishDates() {
        check("call Ali today", "2026-12-17")
        check("call Ali tomorrow", "2026-12-18")
        check("call the day after tomorrow", "2026-12-19")
        check("trip in 3 days", "2026-12-20")
        check("trip in 2 weeks", "2026-12-31")
        check("exam on 20 dec", "2026-12-20")
        check("exam on December 20th", "2026-12-20")
        check("exam on the 5th", "2027-01-05")
        check("trip 5/1", "2027-01-05")
        check("trip 2027-02-03", "2027-02-03")
        check("pay on 1 jan", "2027-01-01")
        check("meeting friday", "2026-12-18")
        check("meeting on mon", "2026-12-21")
        check("meeting thursday", "2026-12-24") // today is Thursday, so the next one
    }

    @Test
    fun romanUrduDates() {
        check("kal bank jana hai", "2026-12-18")
        check("parson bank jana hai", "2026-12-19")
        check("juma ko bank", "2026-12-18")
        check("itwar ko safai", "2026-12-20")
        check("3 din baad bank", "2026-12-20")
        check("25 tareekh ko fees", "2026-12-25")
    }

    @Test
    fun kalIsYesterdayForMoney() {
        check("kal petrol", "2026-12-16", past = true)
        check("parson petrol", "2026-12-15", past = true)
        check("friday petrol", "2026-12-11", past = true)
        check("on 20 dec", "2025-12-20", past = true)
    }

    @Test
    fun englishTimes() {
        check("call at 5pm", "2026-12-17", "17:00")
        check("call at 5:30 pm", "2026-12-17", "17:30")
        check("call at 9am", "2026-12-18", "09:00") // 9:00 is over today
        check("call tomorrow at 14:15", "2026-12-18", "14:15")
        check("call tomorrow at noon", "2026-12-18", "12:00")
        check("call at 4", "2026-12-17", "16:00")
        check("call at 8", "2026-12-17", "20:00") // 8:00 is over, so tonight
        check("call tomorrow at 8", "2026-12-18", "08:00")
        check("call tomorrow morning", "2026-12-18", "09:00")
        check("call tomorrow at 8 in the evening", "2026-12-18", "20:00")
        check("dinner tonight", "2026-12-17", "20:00")
        check("dinner tonight at 9", "2026-12-17", "21:00")
        check("pay 12 am", "2026-12-18", "00:00")
        check("pay 12 pm", "2026-12-17", "12:00")
    }

    @Test
    fun romanUrduTimes() {
        check("kal shaam 5 baje", "2026-12-18", "17:00")
        check("kal subah 9 baje", "2026-12-18", "09:00")
        check("aaj raat 9 baje", "2026-12-17", "21:00")
        check("kal raat ko 10 baje", "2026-12-18", "22:00")
        check("kal 5 baje", "2026-12-18", "17:00")
        check("kal dopahar 2 baje", "2026-12-18", "14:00")
        check("kal sadhe 4 baje", "2026-12-18", "16:30")
        check("kal sawa 4 baje", "2026-12-18", "16:15")
        check("kal subah paune 9 baje", "2026-12-18", "08:45")
        check("kal 7:30 baje shaam", "2026-12-18", "19:30")
    }

    @Test
    fun shortDelays() {
        check("check the oven in 20 minutes", "2026-12-17", "10:20")
        check("check in half an hour", "2026-12-17", "10:30")
        check("2 ghante baad", "2026-12-17", "12:00")
        check("in 15 hours", "2026-12-18", "01:00")
    }

    @Test
    fun repeats() {
        check("gym every day at 6am", "2026-12-18", "06:00", repeat = Repeat.DAILY)
        check("class every monday at 10am", "2026-12-21", "10:00", repeat = Repeat.WEEKLY)
        check("har juma ko", "2026-12-18", repeat = Repeat.WEEKLY)
        check("har mahine ki 5 ko", "2027-01-05", repeat = Repeat.MONTHLY)
        check("on the 1st of every month", "2027-01-01", repeat = Repeat.MONTHLY)
        check("roz raat 9 baje", "2026-12-17", "21:00", repeat = Repeat.DAILY)
        check("every year on 5 may", "2027-05-05", repeat = Repeat.YEARLY)
    }

    @Test
    fun durations() {
        check("meeting tomorrow at 3pm for 2 hours", "2026-12-18", "15:00", minutes = 120)
        check("meeting tomorrow from 3 to 5pm", "2026-12-18", "15:00", minutes = 120)
        check("meeting tomorrow 11am to 1pm", "2026-12-18", "11:00", minutes = 120)
        check("meeting tomorrow 11 to 1pm", "2026-12-18", "11:00", minutes = 120)
        check("meeting kal 3 baje 1 ghante ke liye", "2026-12-18", "15:00", minutes = 60)
    }

    @Test
    fun impossibleValuesAreIgnored() {
        assertNull(WhenParser.parse("meeting 2026-02-31", now).date)
        assertNull(WhenParser.parse("room 25:99", now).minuteOfDay)
        assertTrue(WhenParser.parse("buy a new charger", now).isEmpty)
        assertEquals("buy a new charger", WhenParser.parse("buy a new charger", now).rest)
    }

    @Test
    fun leapDay() {
        assertEquals(LocalDate.of(2028, 2, 29), WhenParser.parse("party on 29 feb", now).date)
    }

    @Test
    fun sentencesThatWereReadWrongly() {
        check("kal shaam 5 se 7 baje class", "2026-12-18", "17:00", minutes = 120)
        check("kal shaam paanch se saat baje class", "2026-12-18", "17:00", minutes = 120)
        check("last monday", "2026-12-14")
        check("pichle jumme ko", "2026-12-11")
        check("kal paanch baje", "2026-12-18", "17:00")
        check("kal dhai baje", "2026-12-18", "14:30")
        check("kal subah ke 5 baje", "2026-12-18", "05:00")
        check("do ghante baad", "2026-12-17", "12:00")
        check("agle mahine ki 5 ko", "2027-01-05")
        check("har subah 7 baje", "2026-12-18", "07:00", repeat = Repeat.DAILY)
    }
}
