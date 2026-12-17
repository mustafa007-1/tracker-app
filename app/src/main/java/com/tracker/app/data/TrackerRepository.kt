package com.tracker.app.data

import android.content.Context
import androidx.room.withTransaction
import com.tracker.app.assistant.Snapshot
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth

/**
 * All changes to the data go through here, one at a time ([oneAtATime]) and always starting from
 * what is stored now, not from what a screen showed. So a double tap can't record a payment twice.
 */
class TrackerRepository(
    private val db: AppDatabase,
    val prefs: PreferencesManager,
    private val now: () -> LocalDate = LocalDate::now
) {

    constructor(context: Context) : this(AppDatabase.getInstance(context), PreferencesManager(context))

    private val skippedDayDao = db.skippedDayDao()
    private val milkPlanDao = db.milkPlanDao()
    private val renteeDao = db.renteeDao()
    private val paymentDao = db.paymentDao()
    private val reminderDao = db.reminderDao()
    private val expenseDao = db.expenseDao()

    private val oneAtATime = Mutex()

    /** Today's date, re-checked every minute so open screens roll over at midnight. */
    val today: Flow<LocalDate> = flow {
        while (true) {
            emit(now())
            delay(60_000)
        }
    }.distinctUntilChanged()

    val payments: Flow<List<Payment>> = paymentDao.observeAll()

    // ---------- Milk: reading ----------

    val skippedDays: Flow<List<LocalDate>> = skippedDayDao.observeAll()
        .map { list -> list.map { LocalDate.ofEpochDay(it.epochDay) } }

    private val milkPlans: Flow<List<MilkPlan>> =
        combine(milkPlanDao.observeAll(), prefs.firstMilkPlan) { plans, first -> plans.ifEmpty { listOf(first) } }

    val milkSettings: Flow<MilkSettings> = combine(milkPlans, prefs.paidThroughDay, today) { plans, paidThrough, today ->
        MilkSettings(plans, MilkPlans.currentPlan(today, plans) ?: plans.first(), paidThrough)
    }.distinctUntilChanged()

    val milkSummary: Flow<MilkSummary> =
        combine(milkSettings, skippedDays, today) { settings, skipped, today ->
            MilkCalculator.summarize(today, settings.plans, settings.paidThroughDay, skipped.toSet())
        }

    // ---------- Milk: changing ----------

    suspend fun markSkipped(day: LocalDate) {
        skippedDayDao.insert(SkippedDay(day.toEpochDay()))
    }

    /** Milk was taken on [day], or will be. */
    suspend fun unmarkSkipped(day: LocalDate) {
        skippedDayDao.deleteByDay(day.toEpochDay())
    }

    /** Settles the milk bill up to today and records it in the payment history. */
    suspend fun markMilkAsPaid() = oneAtATime.withLock {
        val today = now()
        val settings = milkSettings.first()
        val skipped = skippedDayDao.getAll().map { LocalDate.ofEpochDay(it.epochDay) }.toSet()
        val summary = MilkCalculator.summarize(today, settings.plans, settings.paidThroughDay, skipped)
        if (summary.totalUnpaidAmount > 0) {
            paymentDao.insert(
                Payment(
                    category = Payment.CATEGORY_MILK,
                    label = "Milk (${plainNumber(summary.unpaidLiters)} L)",
                    amount = summary.totalUnpaidAmount,
                    paidOnEpochDay = today.toEpochDay(),
                    periodStartEpochDay = summary.unpaidSince.toEpochDay(),
                    periodEndEpochDay = today.toEpochDay()
                )
            )
            prefs.setPaidThroughEpochDay(today.toEpochDay())
        }
    }

    /** Reverts the most recent "Mark as Paid" for milk. Returns false if there is nothing to undo. */
    suspend fun undoLastMilkPayment(): Boolean = oneAtATime.withLock {
        val last = paymentDao.latest(Payment.CATEGORY_MILK) ?: return@withLock false
        val start = last.periodStartEpochDay ?: return@withLock false
        prefs.setPaidThroughEpochDay(start - 1)
        paymentDao.delete(last)
        true
    }

    /**
     * Changes the price and/or the liters. Milk that was already taken keeps its old rate,
     * unless [alsoUnpaid] is true: then the whole unpaid bill uses the new one.
     */
    suspend fun setMilkRate(pricePerLiter: Double? = null, litersPerVisit: Double? = null, alsoUnpaid: Boolean = false) =
        oneAtATime.withLock {
            val settings = milkSettings.first()
            val firstUnpaid = settings.paidThroughDay.plusDays(1)
            val from = if (alsoUnpaid) firstUnpaid else maxOf(now(), firstUnpaid)
            milkPlanDao.replaceAll(MilkPlans.withRate(settings.plans, from, pricePerLiter, litersPerVisit))
        }

    /** Milk taken before [day] that isn't paid yet. A new start day must not make it disappear unnoticed. */
    suspend fun unpaidMilkBefore(day: LocalDate): MilkTotal {
        val settings = milkSettings.first()
        return MilkCalculator.total(unpaidMilkDaysBefore(day, settings), settings.plans)
    }

    /**
     * Milk days are [day], day+2, ... from now on; earlier days stay as they were.
     * With [keepEarlier] = false, unpaid milk days before [day] are marked as skipped.
     * If milk was never paid, the bill also goes back to [day] when that is earlier.
     */
    suspend fun setMilkStartDate(day: LocalDate, keepEarlier: Boolean = true) = oneAtATime.withLock {
        val settings = milkSettings.first()
        if (!keepEarlier) {
            skippedDayDao.insertAll(unpaidMilkDaysBefore(day, settings).map { SkippedDay(it.toEpochDay()) })
        }
        milkPlanDao.replaceAll(MilkPlans.withSchedule(settings.plans, day))
        if (!day.isAfter(settings.paidThroughDay) && paymentDao.count(Payment.CATEGORY_MILK) == 0) {
            prefs.setPaidThroughEpochDay(day.toEpochDay() - 1)
        }
    }

    private suspend fun unpaidMilkDaysBefore(day: LocalDate, settings: MilkSettings): List<LocalDate> {
        val skipped = skippedDayDao.getAll().map { it.epochDay }.toSet()
        val last = minOf(day.minusDays(1), now())
        return MilkCalculator.milkDaysBetween(settings.paidThroughDay.plusDays(1), last, settings.plans)
            .filter { it.toEpochDay() !in skipped }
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
                lastResetMonth = YearMonth.from(now()).toString()
            )
        )
    }

    suspend fun updateRentee(id: Long, name: String, monthlyRent: Double, pendingPrevious: Double) =
        oneAtATime.withLock { renteeDao.updateDetails(id, name, monthlyRent, pendingPrevious) }

    suspend fun deleteRentee(rentee: Rentee) = oneAtATime.withLock { renteeDao.delete(rentee) }

    /** Does nothing if this month already has that status. */
    suspend fun setRenteePaid(id: Long, paid: Boolean) = oneAtATime.withLock {
        rolloverRentees()
        db.withTransaction {
            val rentee = renteeDao.get(id) ?: return@withTransaction
            if (rentee.currentMonthPaid == paid) return@withTransaction
            val month = YearMonth.from(now()).toString()
            renteeDao.update(rentee.copy(currentMonthPaid = paid))
            if (!paid) {
                paymentDao.deleteLatestForMonth(Payment.CATEGORY_RENT, id, month)
            } else {
                record(Payment.CATEGORY_RENT, "${rentee.name} – $month rent", rentee.monthlyRent, id, month)
            }
        }
    }

    /** Rentee paid off all previous months' dues. */
    suspend fun clearRenteeDues(id: Long) = oneAtATime.withLock {
        db.withTransaction {
            val rentee = renteeDao.get(id) ?: return@withTransaction
            renteeDao.update(rentee.copy(pendingPrevious = 0.0))
            record(Payment.CATEGORY_RENT, "${rentee.name} – previous dues", rentee.pendingPrevious, id)
        }
    }

    /** Roll any rentee whose month is stale into "pending previous". */
    private suspend fun rolloverRentees() {
        val nowMonth = YearMonth.from(now())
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

    /** Does nothing if this month already has that status. */
    suspend fun setGaragePaid(paid: Boolean) = oneAtATime.withLock {
        prefs.rolloverGarageIfNeeded(YearMonth.from(now()))
        val state = garageState.first()
        if (state.paid != paid) {
            val month = YearMonth.from(now()).toString()
            prefs.setGaragePaid(paid)
            if (!paid) {
                paymentDao.deleteLatestForMonth(Payment.CATEGORY_GARAGE, 0, month)
            } else {
                record(Payment.CATEGORY_GARAGE, "Garage – $month rent", state.rent, month = month)
            }
        }
    }

    suspend fun clearGarageDues() = oneAtATime.withLock {
        val dues = garageState.first().pendingPrevious
        prefs.setGaragePendingPrevious(0.0)
        record(Payment.CATEGORY_GARAGE, "Garage – previous dues", dues)
    }

    private suspend fun record(category: String, label: String, amount: Double, refId: Long = 0, month: String? = null) {
        if (amount <= 0) return
        paymentDao.insert(
            Payment(
                category = category,
                refId = refId,
                label = label,
                amount = amount,
                paidOnEpochDay = now().toEpochDay(),
                month = month
            )
        )
    }

    // ---------- Reminders ----------

    val reminders: Flow<List<Reminder>> = reminderDao.observeAll()

    suspend fun allReminders(): List<Reminder> = reminderDao.getAll()

    suspend fun saveReminder(reminder: Reminder) {
        reminderDao.save(reminder)
    }

    suspend fun deleteReminder(id: Long) = reminderDao.delete(id)

    /** Marks every occurrence up to [day] as done, or opens [day] again. */
    suspend fun setReminderDone(id: Long, day: LocalDate, done: Boolean) = oneAtATime.withLock {
        val reminder = reminderDao.get(id) ?: return@withLock
        if (ReminderMath.isDone(reminder, day) != done) {
            reminderDao.setDoneThrough(id, if (done) day.toEpochDay() else day.toEpochDay() - 1)
        }
    }

    suspend fun snoozeReminder(id: Long, untilMillis: Long?) = reminderDao.setSnooze(id, untilMillis)

    // ---------- Expenses ----------

    /** Typed expenses plus milk and garage payments, newest first. */
    val spending: Flow<List<Spending>> = combine(expenseDao.observeAll(), payments, MoneyMath::spending)

    suspend fun saveExpense(expense: Expense) {
        expenseDao.save(expense)
    }

    suspend fun deleteExpense(id: Long) = expenseDao.delete(id)

    // ---------- Assistant ----------

    /** A copy of everything the assistant may look at. */
    suspend fun snapshot(): Snapshot {
        val milk = milkSettings.first()
        return Snapshot(
            now = LocalDateTime.of(now(), LocalTime.now()),
            currency = prefs.currencySymbol.first(),
            reminders = reminderDao.getAll(),
            spending = spending.first(),
            budget = prefs.monthlyBudget.first(),
            milk = milkSummary.first(),
            milkPlans = milk.plans,
            skippedDays = skippedDays.first().toSet(),
            rentees = renteeDao.getAllOnce()
        )
    }

    // ---------- App startup housekeeping ----------

    /** Safe to call often (every time the app comes to the foreground). */
    suspend fun runStartupMaintenance() = oneAtATime.withLock { maintain() }

    private suspend fun maintain() {
        prefs.ensureAnchorSet(now())
        if (milkPlanDao.getAll().isEmpty()) milkPlanDao.insertAll(listOf(prefs.firstMilkPlan.first()))
        rolloverRentees()
        prefs.rolloverGarageIfNeeded(YearMonth.from(now()))
    }

    // ---------- Backup / restore ----------

    suspend fun exportBackup(): String = oneAtATime.withLock {
        BackupFile.write(
            Backup(
                prefs = prefs.toJson(),
                skippedDays = skippedDayDao.getAll(),
                milkPlans = milkPlanDao.getAll(),
                rentees = renteeDao.getAllOnce(),
                payments = paymentDao.getAll(),
                reminders = reminderDao.getAll(),
                expenses = expenseDao.getAll()
            ),
            now()
        )
    }

    /**
     * Replaces ALL app data with the backup's contents. If the file can't be used, it throws
     * [IllegalArgumentException] and the current data stays as it is.
     */
    suspend fun importBackup(text: String) {
        val backup = BackupFile.read(text)
        oneAtATime.withLock {
            db.withTransaction {
                skippedDayDao.deleteAll()
                renteeDao.deleteAll()
                paymentDao.deleteAll()
                reminderDao.deleteAll()
                expenseDao.deleteAll()
                skippedDayDao.insertAll(backup.skippedDays)
                milkPlanDao.replaceAll(backup.milkPlans)
                renteeDao.insertAll(backup.rentees)
                paymentDao.insertAll(backup.payments)
                reminderDao.insertAll(backup.reminders)
                expenseDao.insertAll(backup.expenses)
            }
            prefs.restoreFromJson(backup.prefs)
            maintain()
        }
    }
}
