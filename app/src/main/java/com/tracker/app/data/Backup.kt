package com.tracker.app.data

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.time.LocalDate

/** Everything in a backup file. */
data class Backup(
    val prefs: JSONObject,
    val skippedDays: List<SkippedDay>,
    val milkPlans: List<MilkPlan>, // empty in files from app version 1.1
    val rentees: List<Rentee>,
    val payments: List<Payment>,
    val reminders: List<Reminder>,
    val expenses: List<Expense>
)

/** Reads and writes the backup file. A file is checked completely before any data is replaced. */
object BackupFile {

    private const val FORMAT = "tracker-backup"
    private const val VERSION = 2 // 2: milk plans, reminders and expenses

    fun write(backup: Backup, today: LocalDate): String = JSONObject()
        .put("format", FORMAT)
        .put("version", VERSION)
        .put("exportedOn", today.toString())
        .put("prefs", backup.prefs)
        .put("skippedDays", backup.skippedDays.toJson {
            put("epochDay", it.epochDay).put("note", it.note ?: JSONObject.NULL)
        })
        .put("milkPlans", backup.milkPlans.toJson {
            put("fromEpochDay", it.fromEpochDay).put("anchorEpochDay", it.anchorEpochDay)
                .put("pricePerLiter", it.pricePerLiter).put("litersPerVisit", it.litersPerVisit)
        })
        .put("rentees", backup.rentees.toJson {
            put("id", it.id).put("name", it.name).put("monthlyRent", it.monthlyRent)
                .put("currentMonthPaid", it.currentMonthPaid).put("pendingPrevious", it.pendingPrevious)
                .put("lastResetMonth", it.lastResetMonth)
        })
        .put("payments", backup.payments.toJson {
            put("category", it.category).put("refId", it.refId).put("label", it.label).put("amount", it.amount)
                .put("paidOnEpochDay", it.paidOnEpochDay).put("month", it.month ?: JSONObject.NULL)
                .put("periodStartEpochDay", it.periodStartEpochDay ?: JSONObject.NULL)
                .put("periodEndEpochDay", it.periodEndEpochDay ?: JSONObject.NULL)
        })
        .put("reminders", backup.reminders.toJson {
            put("id", it.id).put("title", it.title).put("startEpochDay", it.startEpochDay)
                .put("minuteOfDay", it.minuteOfDay ?: JSONObject.NULL).put("durationMinutes", it.durationMinutes)
                .put("repeat", it.repeat.name).put("doneThroughEpochDay", it.doneThroughEpochDay ?: JSONObject.NULL)
        })
        .put("expenses", backup.expenses.toJson {
            put("id", it.id).put("amount", it.amount).put("category", it.category.name)
                .put("note", it.note).put("epochDay", it.epochDay)
        })
        .toString(2)

    /** Throws [IllegalArgumentException] with a readable message if the file can't be used. */
    fun read(text: String): Backup {
        val json = try {
            JSONObject(text)
        } catch (e: JSONException) {
            throw IllegalArgumentException("Not a valid backup file", e)
        }
        require(json.optString("format") == FORMAT) { "Not a Tracker backup file" }
        require(json.optInt("version", 1) <= VERSION) { "This backup is from a newer version of Tracker" }
        return try {
            Backup(
                prefs = checkPrefs(json.optJSONObject("prefs") ?: JSONObject()),
                skippedDays = json.list("skippedDays") { SkippedDay(it.day("epochDay"), it.text("note")) },
                milkPlans = json.list("milkPlans") {
                    MilkPlan(
                        fromEpochDay = it.day("fromEpochDay"),
                        anchorEpochDay = it.day("anchorEpochDay"),
                        pricePerLiter = it.amount("pricePerLiter"),
                        litersPerVisit = it.amount("litersPerVisit")
                    ).also { plan -> require(plan.anchorEpochDay <= plan.fromEpochDay) }
                },
                rentees = json.list("rentees") {
                    Rentee(
                        id = it.getLong("id"),
                        name = it.getString("name"),
                        monthlyRent = it.amount("monthlyRent"),
                        currentMonthPaid = it.getBoolean("currentMonthPaid"),
                        pendingPrevious = it.amount("pendingPrevious"),
                        lastResetMonth = it.getString("lastResetMonth")
                    )
                },
                payments = json.list("payments") {
                    Payment(
                        category = it.getString("category"),
                        refId = it.optLong("refId", 0),
                        label = it.getString("label"),
                        amount = it.amount("amount"),
                        paidOnEpochDay = it.day("paidOnEpochDay"),
                        month = it.text("month"),
                        periodStartEpochDay = it.dayOrNull("periodStartEpochDay"),
                        periodEndEpochDay = it.dayOrNull("periodEndEpochDay")
                    )
                },
                reminders = json.list("reminders") {
                    Reminder(
                        id = it.getLong("id"),
                        title = it.getString("title"),
                        startEpochDay = it.day("startEpochDay"),
                        minuteOfDay = if (it.isNull("minuteOfDay")) null else it.number("minuteOfDay", 0..1439),
                        durationMinutes = it.number("durationMinutes", 0..1440),
                        repeat = Repeat.valueOf(it.getString("repeat")),
                        doneThroughEpochDay = it.dayOrNull("doneThroughEpochDay")
                    )
                },
                expenses = json.list("expenses") {
                    Expense(
                        id = it.getLong("id"),
                        amount = it.amount("amount"),
                        category = ExpenseCategory.valueOf(it.getString("category")),
                        note = it.getString("note"),
                        epochDay = it.day("epochDay")
                    )
                }
            )
        } catch (e: JSONException) {
            throw IllegalArgumentException("The backup file is damaged", e)
        } catch (e: IllegalArgumentException) {
            throw IllegalArgumentException("The backup file is damaged", e)
        }
    }

    /** A wrong type or an impossible value here would crash the app on every start. */
    private fun checkPrefs(p: JSONObject): JSONObject = p.apply {
        listOf("milk_price_per_liter", "liters_per_visit", "garage_rent", "garage_pending_previous", "monthly_budget")
            .forEach { if (has(it)) amount(it) }
        listOf("anchor_epoch_day", "paid_through_epoch_day").forEach { if (has(it)) day(it) }
        listOf("notif_enabled", "notif_milk_days_only", "garage_paid").forEach { if (has(it)) getBoolean(it) }
        if (has("notif_hour")) number("notif_hour", 0..23)
        if (has("notif_minute")) number("notif_minute", 0..59)
    }

    private fun <T> List<T>.toJson(fill: JSONObject.(T) -> Unit): JSONArray =
        JSONArray().also { array -> forEach { item -> array.put(JSONObject().apply { fill(item) }) } }

    private fun <T> JSONObject.list(key: String, read: (JSONObject) -> T): List<T> {
        if (!has(key)) return emptyList()
        val array = getJSONArray(key)
        return (0 until array.length()).map { read(array.getJSONObject(it)) }
    }

    private fun JSONObject.amount(key: String): Double =
        getDouble(key).also { require(it.isFinite() && it >= 0) }

    private fun JSONObject.day(key: String): Long =
        getLong(key).also { require(it in LocalDate.of(2000, 1, 1).toEpochDay()..LocalDate.of(2200, 1, 1).toEpochDay()) }

    private fun JSONObject.number(key: String, allowed: IntRange): Int = getInt(key).also { require(it in allowed) }

    private fun JSONObject.dayOrNull(key: String): Long? = if (isNull(key)) null else day(key)

    private fun JSONObject.text(key: String): String? = if (isNull(key)) null else getString(key)
}
