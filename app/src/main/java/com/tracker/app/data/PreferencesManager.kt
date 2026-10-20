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
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject
import java.time.LocalDate
import java.time.YearMonth

private val Context.dataStore by preferencesDataStore(name = "tracker_prefs")

data class MilkSettings(
    val anchorDay: LocalDate,
    val paidThroughDay: LocalDate,
    val pricePerLiter: Double,
    val litersPerVisit: Double
)

data class GarageState(
    val rent: Double = 0.0,
    val paid: Boolean = false,
    val pendingPrevious: Double = 0.0
) {
    val totalPending: Double
        get() = pendingPrevious + if (paid) 0.0 else rent
}

data class ReminderSettings(
    val enabled: Boolean = true,
    val hour: Int = 8,
    val minute: Int = 0,
    val milkDaysOnly: Boolean = false
)

class PreferencesManager(private val context: Context) {

    private object Keys {
        val MILK_PRICE = doublePreferencesKey("milk_price_per_liter")
        val NOTIF_HOUR = intPreferencesKey("notif_hour")
        val NOTIF_MINUTE = intPreferencesKey("notif_minute")
        val NOTIF_ENABLED = booleanPreferencesKey("notif_enabled")
        val NOTIF_MILK_DAYS_ONLY = booleanPreferencesKey("notif_milk_days_only")
        val ANCHOR_EPOCH_DAY = longPreferencesKey("anchor_epoch_day")
        val PAID_THROUGH_EPOCH_DAY = longPreferencesKey("paid_through_epoch_day")
        val LITERS_PER_VISIT = doublePreferencesKey("liters_per_visit")
        val CURRENCY = stringPreferencesKey("currency_symbol")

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

    suspend fun setLitersPerVisit(value: Double) {
        context.dataStore.edit { it[Keys.LITERS_PER_VISIT] = value }
    }

    /** Everything the milk calculation needs, as one stream. */
    val milkSettings: Flow<MilkSettings> = context.dataStore.data.map { p ->
        // Anchor/paid-through fall back to "today" until ensureAnchorSet() has run at app start.
        val today = LocalDate.now().toEpochDay()
        MilkSettings(
            anchorDay = LocalDate.ofEpochDay(p[Keys.ANCHOR_EPOCH_DAY] ?: today),
            paidThroughDay = LocalDate.ofEpochDay(p[Keys.PAID_THROUGH_EPOCH_DAY] ?: (today - 1)),
            pricePerLiter = p[Keys.MILK_PRICE] ?: 60.0,
            litersPerVisit = p[Keys.LITERS_PER_VISIT] ?: 2.0
        )
    }.distinctUntilChanged()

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
    suspend fun setPaidThroughEpochDay(epochDay: Long) {
        context.dataStore.edit { it[Keys.PAID_THROUGH_EPOCH_DAY] = epochDay }
    }

    // ---------- Reminder ----------

    val reminderSettings: Flow<ReminderSettings> = context.dataStore.data.map { p ->
        ReminderSettings(
            enabled = p[Keys.NOTIF_ENABLED] ?: true,
            hour = p[Keys.NOTIF_HOUR] ?: 8,
            minute = p[Keys.NOTIF_MINUTE] ?: 0,
            milkDaysOnly = p[Keys.NOTIF_MILK_DAYS_ONLY] ?: false
        )
    }.distinctUntilChanged()

    suspend fun setNotifTime(hour: Int, minute: Int) {
        context.dataStore.edit {
            it[Keys.NOTIF_HOUR] = hour
            it[Keys.NOTIF_MINUTE] = minute
        }
    }

    suspend fun setNotifEnabled(value: Boolean) {
        context.dataStore.edit { it[Keys.NOTIF_ENABLED] = value }
    }

    suspend fun setNotifMilkDaysOnly(value: Boolean) {
        context.dataStore.edit { it[Keys.NOTIF_MILK_DAYS_ONLY] = value }
    }

    // ---------- Display ----------

    val currencySymbol: Flow<String> =
        context.dataStore.data.map { it[Keys.CURRENCY] ?: "₹" }.distinctUntilChanged()

    suspend fun setCurrencySymbol(value: String) {
        context.dataStore.edit { it[Keys.CURRENCY] = value }
    }

    // ---------- Garage ----------

    val garageState: Flow<GarageState> = context.dataStore.data.map { p ->
        GarageState(
            rent = p[Keys.GARAGE_RENT] ?: 0.0,
            paid = p[Keys.GARAGE_PAID] ?: false,
            pendingPrevious = p[Keys.GARAGE_PENDING_PREVIOUS] ?: 0.0
        )
    }.distinctUntilChanged()

    suspend fun setGarageRent(value: Double) {
        context.dataStore.edit { it[Keys.GARAGE_RENT] = value }
    }

    suspend fun setGaragePaid(value: Boolean) {
        context.dataStore.edit { it[Keys.GARAGE_PAID] = value }
    }

    suspend fun setGaragePendingPrevious(value: Double) {
        context.dataStore.edit { it[Keys.GARAGE_PENDING_PREVIOUS] = value }
    }

    /**
     * If we've crossed into a new calendar month since the garage status was last touched,
     * roll any unpaid rent (including months the app wasn't opened) into "pending previous"
     * and reset the current-month flag.
     */
    suspend fun rolloverGarageIfNeeded(currentMonth: YearMonth) {
        context.dataStore.edit { p ->
            val lastMonth = RentMath.parseYearMonth(p[Keys.GARAGE_LAST_RESET_MONTH] ?: "")
            if (lastMonth == null) {
                p[Keys.GARAGE_LAST_RESET_MONTH] = currentMonth.toString()
            } else if (currentMonth.isAfter(lastMonth)) {
                p[Keys.GARAGE_PENDING_PREVIOUS] = RentMath.rolloverPending(
                    lastMonth = lastMonth,
                    nowMonth = currentMonth,
                    monthlyRent = p[Keys.GARAGE_RENT] ?: 0.0,
                    lastMonthPaid = p[Keys.GARAGE_PAID] ?: false,
                    pendingPrevious = p[Keys.GARAGE_PENDING_PREVIOUS] ?: 0.0
                )
                p[Keys.GARAGE_PAID] = false
                p[Keys.GARAGE_LAST_RESET_MONTH] = currentMonth.toString()
            }
        }
    }

    // ---------- Backup ----------

    suspend fun toJson(): JSONObject {
        val p = context.dataStore.data.first()
        return JSONObject().apply {
            p.asMap().forEach { (key, value) -> put(key.name, value) }
        }
    }

    /** Replaces all preferences with the ones in [json] (keys we don't know are ignored). */
    suspend fun restoreFromJson(json: JSONObject) {
        val doubles = listOf(Keys.MILK_PRICE, Keys.LITERS_PER_VISIT, Keys.GARAGE_RENT, Keys.GARAGE_PENDING_PREVIOUS)
        val ints = listOf(Keys.NOTIF_HOUR, Keys.NOTIF_MINUTE)
        val longs = listOf(Keys.ANCHOR_EPOCH_DAY, Keys.PAID_THROUGH_EPOCH_DAY)
        val booleans = listOf(Keys.NOTIF_ENABLED, Keys.NOTIF_MILK_DAYS_ONLY, Keys.GARAGE_PAID)
        val strings = listOf(Keys.CURRENCY, Keys.GARAGE_LAST_RESET_MONTH)

        context.dataStore.edit { p ->
            p.clear()
            doubles.forEach { k -> if (json.has(k.name)) p[k] = json.getDouble(k.name) }
            ints.forEach { k -> if (json.has(k.name)) p[k] = json.getInt(k.name) }
            longs.forEach { k -> if (json.has(k.name)) p[k] = json.getLong(k.name) }
            booleans.forEach { k -> if (json.has(k.name)) p[k] = json.getBoolean(k.name) }
            strings.forEach { k -> if (json.has(k.name)) p[k] = json.getString(k.name) }
        }
    }
}
