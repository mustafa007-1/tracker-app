package com.tracker.app.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class BackupFileTest {

    private val day = LocalDate.of(2026, 12, 17).toEpochDay()
    private val backup = Backup(
        prefs = JSONObject().put("garage_rent", 5000.0).put("notif_hour", 8),
        skippedDays = listOf(SkippedDay(day, null), SkippedDay(day + 2, "away")),
        milkPlans = listOf(MilkPlan(day, day - 2, 200.0, 1.5)),
        rentees = listOf(Rentee(3, "Ahmed", 20000.0, true, 500.0, "2026-12")),
        payments = listOf(Payment(1, Payment.CATEGORY_MILK, label = "Milk", amount = 400.0, paidOnEpochDay = day, periodStartEpochDay = day - 5, periodEndEpochDay = day)),
        reminders = listOf(Reminder(1, "Call “Ali”", day, 1020, 30, Repeat.WEEKLY, day), Reminder(2, "All day", day)),
        expenses = listOf(Expense(1, 62.5, ExpenseCategory.FOOD, "Chai", day))
    )

    private fun changed(edit: (JSONObject) -> Unit): String =
        JSONObject(BackupFile.write(backup, LocalDate.ofEpochDay(day))).also(edit).toString()

    @Test
    fun everythingComesBack() {
        val read = BackupFile.read(BackupFile.write(backup, LocalDate.ofEpochDay(day)))
        assertEquals(backup.copy(prefs = read.prefs, payments = backup.payments.map { it.copy(id = 0) }), read)
        assertEquals(5000.0, read.prefs.getDouble("garage_rent"), 0.0)
    }

    @Test
    fun filesFromVersion1StillWork() {
        val old = """{"format":"tracker-backup","version":1,"prefs":{"milk_price_per_liter":60,"anchor_epoch_day":20000},
            "skippedDays":[],"rentees":[],"payments":[]}"""
        val read = BackupFile.read(old)
        assertTrue(read.milkPlans.isEmpty() && read.reminders.isEmpty() && read.expenses.isEmpty())
    }

    @Test
    fun damagedFilesAreRefused() {
        val bad = mapOf(
            "no JSON" to "hello",
            "other file" to "{}",
            "newer version" to changed { it.put("version", 99) },
            "impossible hour" to changed { it.getJSONObject("prefs").put("notif_hour", 99) },
            "negative rent" to changed { it.getJSONArray("rentees").getJSONObject(0).put("monthlyRent", -1) },
            "missing name" to changed { it.getJSONArray("rentees").getJSONObject(0).remove("name") },
            "unknown category" to changed { it.getJSONArray("expenses").getJSONObject(0).put("category", "CARS") },
            "impossible time" to changed { it.getJSONArray("reminders").getJSONObject(0).put("minuteOfDay", 5000) },
            "impossible day" to changed { it.getJSONArray("skippedDays").getJSONObject(0).put("epochDay", Long.MAX_VALUE) },
            "list is text" to changed { it.put("payments", "x") }
        )
        for ((name, text) in bad) assertThrows(name, IllegalArgumentException::class.java) { BackupFile.read(text) }
    }
}
