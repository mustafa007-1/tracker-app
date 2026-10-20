package com.tracker.app.data

import android.content.Context
import androidx.room.withTransaction
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.YearMonth

class TrackerRepository(context: Context) {

    private val db = AppDatabase.getInstance(context)
    private val skippedDayDao = db.skippedDayDao()
    private val renteeDao = db.renteeDao()
    private val paymentDao = db.paymentDao()
    val prefs = PreferencesManager(context)

    /** Today's date, re-checked every minute so open screens roll over at midnight. */
    val today: Flow<LocalDate> = flow {
        while (true) {
            emit(LocalDate.now())
            delay(60_000)
        }
    }.distinctUntilChanged()

    // ---------- Skipped days ----------

    val skippedDays: Flow<List<LocalDate>> = skippedDayDao.observeAll()
        .map { list -> list.map { LocalDate.ofEpochDay(it.epochDay) } }

    suspend fun markSkipped(day: LocalDate, note: String? = null) {
        skippedDayDao.insert(SkippedDay(day.toEpochDay(), note))
    }

    suspend fun unmarkSkipped(day: LocalDate) {
        skippedDayDao.deleteByDay(day.toEpochDay())
    }

    // ---------- Milk summary ----------

    val milkSummary: Flow<MilkSummary> =
        combine(prefs.milkSettings, skippedDays, today) { settings, skipped, today ->
            MilkCalculator.summarize(
                today = today,
                anchorDay = settings.anchorDay,
                paidThroughDay = settings.paidThroughDay,
                skippedDays = skipped.toSet(),
                pricePerLiter = settings.pricePerLiter,
                litersPerVisit = settings.litersPerVisit
            )
        }

    /** Home screen "Yes" button: today was taken. Removes any skip record for today. */
    suspend fun markTodayTaken() {
        unmarkSkipped(LocalDate.now())
    }

    /** Home screen "No" button: today was skipped. */
    suspend fun markTodaySkipped() {
        markSkipped(LocalDate.now())
    }

    /** Settles the milk bill up to today and records it in the payment history. */
    suspend fun markMilkAsPaid() {
        val settings = prefs.milkSettings.first()
        val summary = milkSummary.first()
        val today = LocalDate.now()
        if (summary.totalUnpaidAmount > 0) {
            paymentDao.insert(
                Payment(
                    category = Payment.CATEGORY_MILK,
                    label = "Milk (${formatLitersPlain(summary.unpaidLiters)} L)",
                    amount = summary.totalUnpaidAmount,
                    paidOnEpochDay = today.toEpochDay(),
                    periodStartEpochDay = settings.paidThroughDay.plusDays(1).toEpochDay(),
                    periodEndEpochDay = today.toEpochDay()
                )
            )
        }
        prefs.setPaidThroughEpochDay(today.toEpochDay())
    }

    /** Reverts the most recent "Mark as Paid" for milk. Returns false if there is nothing to undo. */
    suspend fun undoLastMilkPayment(): Boolean {
        val last = paymentDao.latest(Payment.CATEGORY_MILK) ?: return false
        val start = last.periodStartEpochDay ?: return false
        prefs.setPaidThroughEpochDay(start - 1)
        paymentDao.delete(last)
        return true
    }

    /**
     * Moves the start of the every-other-day schedule. If no milk payment has ever been
     * recorded, the unpaid period also starts from this date, so earlier milk gets billed.
     */
    suspend fun setMilkStartDate(day: LocalDate) {
        prefs.setAnchorEpochDay(day.toEpochDay())
        if (paymentDao.count(Payment.CATEGORY_MILK) == 0) {
            prefs.setPaidThroughEpochDay(day.toEpochDay() - 1)
        }
    }

    // ---------- Payments ----------

    val payments: Flow<List<Payment>> = paymentDao.observeAll()

    // ---------- Rentees ----------

    val rentees: Flow<List<Rentee>> = renteeDao.observeAll()

    suspend fun addRentee(name: String, monthlyRent: Double, pendingPrevious: Double = 0.0) {
        renteeDao.upsert(
            Rentee(
                name = name,
                monthlyRent = monthlyRent,
                currentMonthPaid = false,
                pendingPrevious = pendingPrevious,
                lastResetMonth = currentYearMonthString()
            )
        )
    }

    suspend fun updateRentee(rentee: Rentee) {
        renteeDao.update(rentee)
    }

    suspend fun deleteRentee(rentee: Rentee) {
        renteeDao.delete(rentee)
    }

    suspend fun toggleRenteePaid(rentee: Rentee) {
        val nowPaid = !rentee.currentMonthPaid
        val month = currentYearMonthString()
        db.withTransaction {
            renteeDao.update(rentee.copy(currentMonthPaid = nowPaid))
            if (nowPaid) {
                paymentDao.insert(
                    Payment(
                        category = Payment.CATEGORY_RENT,
                        refId = rentee.id,
                        label = "${rentee.name} – $month rent",
                        amount = rentee.monthlyRent,
                        paidOnEpochDay = LocalDate.now().toEpochDay(),
                        month = month
                    )
                )
            } else {
                paymentDao.deleteLatestForMonth(Payment.CATEGORY_RENT, rentee.id, month)
            }
        }
    }

    /** Rentee paid off all previous months' dues. */
    suspend fun clearRenteeDues(rentee: Rentee) {
        if (rentee.pendingPrevious <= 0) return
        db.withTransaction {
            renteeDao.update(rentee.copy(pendingPrevious = 0.0))
            paymentDao.insert(
                Payment(
                    category = Payment.CATEGORY_RENT,
                    refId = rentee.id,
                    label = "${rentee.name} – previous dues",
                    amount = rentee.pendingPrevious,
                    paidOnEpochDay = LocalDate.now().toEpochDay()
                )
            )
        }
    }

    /** Roll any rentee whose month is stale into "pending previous". */
    suspend fun rolloverRenteesIfNeeded() {
        val nowMonth = YearMonth.now()
        renteeDao.getAllOnce().forEach { r ->
            val last = RentMath.parseYearMonth(r.lastResetMonth)
            if (last == null || nowMonth.isAfter(last)) {
                val newPending = if (last == null) r.pendingPrevious else RentMath.rolloverPending(
                    lastMonth = last,
                    nowMonth = nowMonth,
                    monthlyRent = r.monthlyRent,
                    lastMonthPaid = r.currentMonthPaid,
                    pendingPrevious = r.pendingPrevious
                )
                renteeDao.update(
                    r.copy(
                        pendingPrevious = newPending,
                        currentMonthPaid = false,
                        lastResetMonth = nowMonth.toString()
                    )
                )
            }
        }
    }

    // ---------- Garage ----------

    val garageState: Flow<GarageState> = prefs.garageState

    suspend fun toggleGaragePaid() {
        val state = garageState.first()
        val nowPaid = !state.paid
        val month = currentYearMonthString()
        prefs.setGaragePaid(nowPaid)
        if (nowPaid) {
            paymentDao.insert(
                Payment(
                    category = Payment.CATEGORY_GARAGE,
                    label = "Garage – $month rent",
                    amount = state.rent,
                    paidOnEpochDay = LocalDate.now().toEpochDay(),
                    month = month
                )
            )
        } else {
            paymentDao.deleteLatestForMonth(Payment.CATEGORY_GARAGE, 0, month)
        }
    }

    suspend fun clearGarageDues() {
        val state = garageState.first()
        if (state.pendingPrevious <= 0) return
        prefs.setGaragePendingPrevious(0.0)
        paymentDao.insert(
            Payment(
                category = Payment.CATEGORY_GARAGE,
                label = "Garage – previous dues",
                amount = state.pendingPrevious,
                paidOnEpochDay = LocalDate.now().toEpochDay()
            )
        )
    }

    // ---------- App startup housekeeping ----------

    /** Safe to call often (every time the app comes to the foreground). */
    suspend fun runStartupMaintenance() {
        prefs.ensureAnchorSet()
        rolloverRenteesIfNeeded()
        prefs.rolloverGarageIfNeeded(YearMonth.now())
    }

    // ---------- Backup / restore ----------

    suspend fun exportBackup(): String {
        val json = JSONObject()
        json.put("format", "tracker-backup")
        json.put("version", BACKUP_VERSION)
        json.put("exportedOn", LocalDate.now().toString())
        json.put("prefs", prefs.toJson())
        json.put("skippedDays", JSONArray().apply {
            skippedDayDao.getAll().forEach { d ->
                put(JSONObject().put("epochDay", d.epochDay).put("note", d.note ?: JSONObject.NULL))
            }
        })
        json.put("rentees", JSONArray().apply {
            renteeDao.getAllOnce().forEach { r ->
                put(
                    JSONObject()
                        .put("id", r.id)
                        .put("name", r.name)
                        .put("monthlyRent", r.monthlyRent)
                        .put("currentMonthPaid", r.currentMonthPaid)
                        .put("pendingPrevious", r.pendingPrevious)
                        .put("lastResetMonth", r.lastResetMonth)
                )
            }
        })
        json.put("payments", JSONArray().apply {
            paymentDao.getAll().forEach { p ->
                put(
                    JSONObject()
                        .put("category", p.category)
                        .put("refId", p.refId)
                        .put("label", p.label)
                        .put("amount", p.amount)
                        .put("paidOnEpochDay", p.paidOnEpochDay)
                        .put("month", p.month ?: JSONObject.NULL)
                        .put("periodStartEpochDay", p.periodStartEpochDay ?: JSONObject.NULL)
                        .put("periodEndEpochDay", p.periodEndEpochDay ?: JSONObject.NULL)
                )
            }
        })
        return json.toString(2)
    }

    /**
     * Replaces ALL app data with the backup's contents.
     * Throws [IllegalArgumentException] if the text isn't a Tracker backup.
     */
    suspend fun importBackup(text: String) {
        val json = try {
            JSONObject(text)
        } catch (e: Exception) {
            throw IllegalArgumentException("Not a valid backup file")
        }
        require(json.optString("format") == "tracker-backup") { "Not a Tracker backup file" }

        val skipped = json.optJSONArray("skippedDays").objects().map {
            SkippedDay(it.getLong("epochDay"), it.optStringOrNull("note"))
        }
        val rentees = json.optJSONArray("rentees").objects().map {
            Rentee(
                id = it.getLong("id"),
                name = it.getString("name"),
                monthlyRent = it.getDouble("monthlyRent"),
                currentMonthPaid = it.getBoolean("currentMonthPaid"),
                pendingPrevious = it.getDouble("pendingPrevious"),
                lastResetMonth = it.getString("lastResetMonth")
            )
        }
        val payments = json.optJSONArray("payments").objects().map {
            Payment(
                category = it.getString("category"),
                refId = it.optLong("refId", 0),
                label = it.getString("label"),
                amount = it.getDouble("amount"),
                paidOnEpochDay = it.getLong("paidOnEpochDay"),
                month = it.optStringOrNull("month"),
                periodStartEpochDay = it.optLongOrNull("periodStartEpochDay"),
                periodEndEpochDay = it.optLongOrNull("periodEndEpochDay")
            )
        }

        db.withTransaction {
            skippedDayDao.deleteAll()
            renteeDao.deleteAll()
            paymentDao.deleteAll()
            skippedDayDao.insertAll(skipped)
            renteeDao.insertAll(rentees)
            paymentDao.insertAll(payments)
        }
        prefs.restoreFromJson(json.optJSONObject("prefs") ?: JSONObject())
        runStartupMaintenance()
    }

    companion object {
        private const val BACKUP_VERSION = 1

        fun currentYearMonthString(): String = YearMonth.now().toString() // "2026-08"

        private fun formatLitersPlain(liters: Double): String =
            if (liters == liters.toLong().toDouble()) liters.toLong().toString() else "%.1f".format(liters)

        private fun JSONArray?.objects(): List<JSONObject> =
            if (this == null) emptyList() else (0 until length()).map { getJSONObject(it) }

        private fun JSONObject.optStringOrNull(key: String): String? =
            if (isNull(key)) null else optString(key)

        private fun JSONObject.optLongOrNull(key: String): Long? =
            if (isNull(key)) null else optLong(key)
    }
}
