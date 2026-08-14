package com.tracker.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate

private val Context.dataStore by preferencesDataStore(name = "tracker_prefs")

class PreferencesManager(private val context: Context) {

    private object Keys {
        val MILK_PRICE = doublePreferencesKey("milk_price_per_liter")
        val NOTIF_HOUR = intPreferencesKey("notif_hour")
        val NOTIF_MINUTE = intPreferencesKey("notif_minute")
        val ANCHOR_EPOCH_DAY = longPreferencesKey("anchor_epoch_day")
        val PAID_THROUGH_EPOCH_DAY = longPreferencesKey("paid_through_epoch_day")
        val LITERS_PER_VISIT = doublePreferencesKey("liters_per_visit")

        val GARAGE_RENT = doublePreferencesKey("garage_rent")
        val GARAGE_PAID = booleanPreferencesKey("garage_paid")
        val GARAGE_PENDING_PREVIOUS = doublePreferencesKey("garage_pending_previous")
        val GARAGE_LAST_RESET_MONTH = stringPreferencesKey("garage_last_reset_month")
    }

    // ---------- Milk settings ----------

    val milkPricePerLiter: Flow<Double> =
        context.dataStore.data.map { it[Keys.MILK_PRICE] ?: 60.0 }

    suspend fun setMilkPricePerLiter(value: Double) {
        context.dataStore.edit { it[Keys.MILK_PRICE] = value }
    }

    val litersPerVisit: Flow<Double> =
        context.dataStore.data.map { it[Keys.LITERS_PER_VISIT] ?: 2.0 }

    suspend fun setLitersPerVisit(value: Double) {
        context.dataStore.edit { it[Keys.LITERS_PER_VISIT] = value }
    }

    val notifHour: Flow<Int> = context.dataStore.data.map { it[Keys.NOTIF_HOUR] ?: 8 }
    val notifMinute: Flow<Int> = context.dataStore.data.map { it[Keys.NOTIF_MINUTE] ?: 0 }

    suspend fun setNotifTime(hour: Int, minute: Int) {
        context.dataStore.edit {
            it[Keys.NOTIF_HOUR] = hour
            it[Keys.NOTIF_MINUTE] = minute
        }
    }

    /** The reference date for the "every other day" milk schedule. Milk days are anchor, anchor+2, anchor+4 ... */
    val anchorEpochDay: Flow<Long> = context.dataStore.data.map {
        it[Keys.ANCHOR_EPOCH_DAY] ?: run {
            // Not set yet -> caller should call ensureAnchorSet() at app start.
            LocalDate.now().toEpochDay()
        }
    }

    suspend fun ensureAnchorSet() {
        val current = context.dataStore.data.first()[Keys.ANCHOR_EPOCH_DAY]
        if (current == null) {
            val today = LocalDate.now().toEpochDay()
            context.dataStore.edit {
                it[Keys.ANCHOR_EPOCH_DAY] = today
                it[Keys.PAID_THROUGH_EPOCH_DAY] = today - 1
            }
        }
    }

    suspend fun setAnchorEpochDay(epochDay: Long) {
        context.dataStore.edit { it[Keys.ANCHOR_EPOCH_DAY] = epochDay }
    }

    /** All milk days up to and including this date have been paid for. */
    val paidThroughEpochDay: Flow<Long> = context.dataStore.data.map {
        it[Keys.PAID_THROUGH_EPOCH_DAY] ?: (LocalDate.now().toEpochDay() - 1)
    }

    suspend fun setPaidThroughEpochDay(epochDay: Long) {
        context.dataStore.edit { it[Keys.PAID_THROUGH_EPOCH_DAY] = epochDay }
    }

    // ---------- Garage settings ----------

    val garageRent: Flow<Double> = context.dataStore.data.map { it[Keys.GARAGE_RENT] ?: 0.0 }
    suspend fun setGarageRent(value: Double) {
        context.dataStore.edit { it[Keys.GARAGE_RENT] = value }
    }

    val garagePaid: Flow<Boolean> = context.dataStore.data.map { it[Keys.GARAGE_PAID] ?: false }
    suspend fun setGaragePaid(value: Boolean) {
        context.dataStore.edit { it[Keys.GARAGE_PAID] = value }
    }

    val garagePendingPrevious: Flow<Double> =
        context.dataStore.data.map { it[Keys.GARAGE_PENDING_PREVIOUS] ?: 0.0 }

    suspend fun setGaragePendingPrevious(value: Double) {
        context.dataStore.edit { it[Keys.GARAGE_PENDING_PREVIOUS] = value }
    }

    val garageLastResetMonth: Flow<String> =
        context.dataStore.data.map { it[Keys.GARAGE_LAST_RESET_MONTH] ?: "" }

    suspend fun setGarageLastResetMonth(value: String) {
        context.dataStore.edit { it[Keys.GARAGE_LAST_RESET_MONTH] = value }
    }

    /**
     * Call once at app start. If we've crossed into a new calendar month since the garage
     * status was last touched and it was unpaid, roll it into "pending previous" and reset
     * the current-month flag.
     */
    suspend fun rolloverGarageIfNeeded(currentYearMonth: String) {
        val prefs = context.dataStore.data.first()
        val lastMonth = prefs[Keys.GARAGE_LAST_RESET_MONTH] ?: ""
        if (lastMonth.isEmpty()) {
            context.dataStore.edit { it[Keys.GARAGE_LAST_RESET_MONTH] = currentYearMonth }
            return
        }
        if (lastMonth != currentYearMonth) {
            val wasPaid = prefs[Keys.GARAGE_PAID] ?: false
            val rent = prefs[Keys.GARAGE_RENT] ?: 0.0
            val prevPending = prefs[Keys.GARAGE_PENDING_PREVIOUS] ?: 0.0
            val newPending = if (wasPaid) prevPending else prevPending + rent
            context.dataStore.edit {
                it[Keys.GARAGE_PENDING_PREVIOUS] = newPending
                it[Keys.GARAGE_PAID] = false
                it[Keys.GARAGE_LAST_RESET_MONTH] = currentYearMonth
            }
        }
    }
}
