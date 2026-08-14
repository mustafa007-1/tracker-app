package com.tracker.app.data

import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.YearMonth

class TrackerRepository(context: Context) {

    private val db = AppDatabase.getInstance(context)
    private val skippedDayDao = db.skippedDayDao()
    private val renteeDao = db.renteeDao()
    val prefs = PreferencesManager(context)

    // ---------- Skipped days ----------

    val skippedDays: Flow<List<LocalDate>> = skippedDayDao.observeAll()
        .map { list -> list.map { LocalDate.ofEpochDay(it.epochDay) } }

    suspend fun markSkipped(day: LocalDate, note: String? = null) {
        skippedDayDao.insert(SkippedDay(day.toEpochDay(), note))
    }

    suspend fun unmarkSkipped(day: LocalDate) {
        skippedDayDao.deleteByDay(day.toEpochDay())
    }

    suspend fun isSkipped(day: LocalDate): Boolean {
        return skippedDayDao.getByDay(day.toEpochDay()) != null
    }

    // ---------- Milk summary ----------

    suspend fun getMilkSummary(): MilkSummary {
        val anchor = LocalDate.ofEpochDay(prefs.anchorEpochDay.first())
        val paidThrough = LocalDate.ofEpochDay(prefs.paidThroughEpochDay.first())
        val price = prefs.milkPricePerLiter.first()
        val liters = prefs.litersPerVisit.first()
        val skipped = skippedDays.first().toSet()
        return MilkCalculator.summarize(
            today = LocalDate.now(),
            anchorDay = anchor,
            paidThroughDay = paidThrough,
            skippedDays = skipped,
            pricePerLiter = price,
            litersPerVisit = liters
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

    suspend fun markMilkAsPaid() {
        prefs.setPaidThroughEpochDay(LocalDate.now().toEpochDay())
    }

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
        renteeDao.update(rentee.copy(currentMonthPaid = !rentee.currentMonthPaid))
    }

    /** Roll any rentee whose month is stale into "pending previous". Call once at app start. */
    suspend fun rolloverRenteesIfNeeded() {
        val nowMonth = currentYearMonthString()
        val all = renteeDao.getAllOnce()
        all.forEach { r ->
            if (r.lastResetMonth != nowMonth) {
                val newPending = r.pendingPrevious + if (r.currentMonthPaid) 0.0 else r.monthlyRent
                renteeDao.update(
                    r.copy(
                        pendingPrevious = newPending,
                        currentMonthPaid = false,
                        lastResetMonth = nowMonth
                    )
                )
            }
        }
    }

    // ---------- Garage ----------

    suspend fun rolloverGarageIfNeeded() {
        prefs.rolloverGarageIfNeeded(currentYearMonthString())
    }

    // ---------- App startup housekeeping ----------

    suspend fun runStartupMaintenance() {
        prefs.ensureAnchorSet()
        rolloverRenteesIfNeeded()
        rolloverGarageIfNeeded()
    }

    companion object {
        fun currentYearMonthString(): String = YearMonth.now().toString() // "2026-08"
    }
}
