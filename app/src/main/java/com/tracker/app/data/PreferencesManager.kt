package com.tracker.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.tracker.app.assistant.AiProvider
import com.tracker.app.assistant.AiSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject
import java.time.LocalDate
import java.time.YearMonth

private val Context.dataStore by preferencesDataStore(name = "tracker_prefs")

/** What the milk calculation needs. [plan] is the one for today. */
data class MilkSettings(
    val plans: List<MilkPlan>,
    val plan: MilkPlan,
    val paidThroughDay: LocalDate
) {
    val anchorDay: LocalDate
        get() = LocalDate.ofEpochDay(plan.anchorEpochDay)
}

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

class PreferencesManager(private val store: DataStore<Preferences>) {

    constructor(context: Context) : this(context.applicationContext.dataStore)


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

        val MONTHLY_BUDGET = doublePreferencesKey("monthly_budget")

        // These belong to this phone and are left out of backups.
        val AI_ENABLED = booleanPreferencesKey("ai_enabled")
        val AI_PROVIDER = stringPreferencesKey("ai_provider")
        val AI_BASE_URL = stringPreferencesKey("ai_base_url")
        val AI_MODEL = stringPreferencesKey("ai_model")
        val AI_KEY = stringPreferencesKey("ai_key")
        val RANG_UNTIL = longPreferencesKey("rang_until_millis")
        val PHONE_ONLY = listOf(AI_ENABLED, AI_PROVIDER, AI_BASE_URL, AI_MODEL, AI_KEY, RANG_UNTIL)

        val GARAGE_RENT = doublePreferencesKey("garage_rent")
        val GARAGE_PAID = booleanPreferencesKey("garage_paid")
        val GARAGE_PENDING_PREVIOUS = doublePreferencesKey("garage_pending_previous")
        val GARAGE_LAST_RESET_MONTH = stringPreferencesKey("garage_last_reset_month")
    }

    // ---------- Milk settings ----------

    /** The single price and schedule that app version 1.1 used. Only read to create the first [MilkPlan]. */
    val firstMilkPlan: Flow<MilkPlan> = store.data.map { p ->
        // Falls back to "today" until ensureAnchorSet() has run at app start.
        val anchor = p[Keys.ANCHOR_EPOCH_DAY] ?: LocalDate.now().toEpochDay()
        MilkPlan(
            fromEpochDay = anchor,
            anchorEpochDay = anchor,
            pricePerLiter = p[Keys.MILK_PRICE] ?: 60.0,
            litersPerVisit = p[Keys.LITERS_PER_VISIT] ?: 2.0
        )
    }.distinctUntilChanged()

    /** Milk is paid up to and including this day. */
    val paidThroughDay: Flow<LocalDate> = store.data.map { p ->
        LocalDate.ofEpochDay(p[Keys.PAID_THROUGH_EPOCH_DAY] ?: (LocalDate.now().toEpochDay() - 1))
    }.distinctUntilChanged()

    suspend fun ensureAnchorSet(today: LocalDate) {
        store.edit {
            if (it[Keys.ANCHOR_EPOCH_DAY] == null) {
                it[Keys.ANCHOR_EPOCH_DAY] = today.toEpochDay()
                it[Keys.PAID_THROUGH_EPOCH_DAY] = today.toEpochDay() - 1
            }
        }
    }

    /** All milk days up to and including this date have been paid for. */
    suspend fun setPaidThroughEpochDay(epochDay: Long) {
        store.edit { it[Keys.PAID_THROUGH_EPOCH_DAY] = epochDay }
    }

    // ---------- Reminder ----------

    val reminderSettings: Flow<ReminderSettings> = store.data.map { p ->
        ReminderSettings(
            enabled = p[Keys.NOTIF_ENABLED] ?: true,
            hour = (p[Keys.NOTIF_HOUR] ?: 8).coerceIn(0, 23),
            minute = (p[Keys.NOTIF_MINUTE] ?: 0).coerceIn(0, 59),
            milkDaysOnly = p[Keys.NOTIF_MILK_DAYS_ONLY] ?: false
        )
    }.distinctUntilChanged()

    suspend fun setNotifTime(hour: Int, minute: Int) {
        store.edit {
            it[Keys.NOTIF_HOUR] = hour
            it[Keys.NOTIF_MINUTE] = minute
        }
    }

    suspend fun setNotifEnabled(value: Boolean) {
        store.edit { it[Keys.NOTIF_ENABLED] = value }
    }

    suspend fun setNotifMilkDaysOnly(value: Boolean) {
        store.edit { it[Keys.NOTIF_MILK_DAYS_ONLY] = value }
    }

    // ---------- Display ----------

    val currencySymbol: Flow<String> =
        store.data.map { it[Keys.CURRENCY] ?: DEFAULT_CURRENCY }.distinctUntilChanged()

    suspend fun setCurrencySymbol(value: String) {
        store.edit { it[Keys.CURRENCY] = value }
    }

    // ---------- Money ----------

    /** 0 means no budget. */
    val monthlyBudget: Flow<Double> = store.data.map { it[Keys.MONTHLY_BUDGET] ?: 0.0 }.distinctUntilChanged()

    suspend fun setMonthlyBudget(value: Double) {
        store.edit { it[Keys.MONTHLY_BUDGET] = value }
    }

    // ---------- Online AI ----------

    val aiSettings: Flow<AiSettings> = store.data.map { p ->
        val provider = AiProvider.entries.firstOrNull { it.name == p[Keys.AI_PROVIDER] } ?: AiProvider.GEMINI
        AiSettings(
            enabled = p[Keys.AI_ENABLED] ?: false,
            provider = provider,
            baseUrl = p[Keys.AI_BASE_URL] ?: provider.baseUrl,
            model = p[Keys.AI_MODEL] ?: provider.model,
            hasKey = !p[Keys.AI_KEY].isNullOrEmpty()
        )
    }.distinctUntilChanged()

    /** [newKey] = null keeps the saved key. A key is only ever used for the address it was saved with. */
    suspend fun setAi(settings: AiSettings, newKey: String?) {
        val locked = newKey?.trim()?.let { if (it.isEmpty()) "" else SecretBox.lock(it) }
        store.edit {
            if (locked == null && it[Keys.AI_BASE_URL] != settings.baseUrl) it.remove(Keys.AI_KEY)
            it[Keys.AI_ENABLED] = settings.enabled
            it[Keys.AI_PROVIDER] = settings.provider.name
            it[Keys.AI_BASE_URL] = settings.baseUrl
            it[Keys.AI_MODEL] = settings.model
            if (locked != null) it[Keys.AI_KEY] = locked
        }
    }

    suspend fun aiKey(): String? = store.data.first()[Keys.AI_KEY]?.takeIf { it.isNotEmpty() }?.let(SecretBox::open)

    // ---------- Reminder alarms ----------

    /** All reminders up to this moment have rung. */
    suspend fun rangUntil(): Long? = store.data.first()[Keys.RANG_UNTIL]

    suspend fun setRangUntil(millis: Long) {
        store.edit { it[Keys.RANG_UNTIL] = millis }
    }

    // ---------- Garage ----------

    val garageState: Flow<GarageState> = store.data.map { p ->
        GarageState(
            rent = p[Keys.GARAGE_RENT] ?: 0.0,
            paid = p[Keys.GARAGE_PAID] ?: false,
            pendingPrevious = p[Keys.GARAGE_PENDING_PREVIOUS] ?: 0.0
        )
    }.distinctUntilChanged()

    suspend fun setGarageRent(value: Double) {
        store.edit { it[Keys.GARAGE_RENT] = value }
    }

    suspend fun setGaragePaid(value: Boolean) {
        store.edit { it[Keys.GARAGE_PAID] = value }
    }

    suspend fun setGaragePendingPrevious(value: Double) {
        store.edit { it[Keys.GARAGE_PENDING_PREVIOUS] = value }
    }

    /**
     * If we've crossed into a new calendar month since the garage status was last touched,
     * roll any unpaid rent (including months the app wasn't opened) into "pending previous"
     * and reset the current-month flag.
     */
    suspend fun rolloverGarageIfNeeded(currentMonth: YearMonth) {
        store.edit { p ->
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
        val p = store.data.first()
        return JSONObject().apply {
            p.asMap().filterKeys { it !in Keys.PHONE_ONLY }.forEach { (key, value) -> put(key.name, value) }
        }
    }

    /** Replaces all preferences with the ones in [json] (keys we don't know are ignored). */
    suspend fun restoreFromJson(json: JSONObject) {
        val doubles = listOf(Keys.MILK_PRICE, Keys.LITERS_PER_VISIT, Keys.GARAGE_RENT, Keys.GARAGE_PENDING_PREVIOUS, Keys.MONTHLY_BUDGET)
        val ints = listOf(Keys.NOTIF_HOUR, Keys.NOTIF_MINUTE)
        val longs = listOf(Keys.ANCHOR_EPOCH_DAY, Keys.PAID_THROUGH_EPOCH_DAY)
        val booleans = listOf(Keys.NOTIF_ENABLED, Keys.NOTIF_MILK_DAYS_ONLY, Keys.GARAGE_PAID)
        val strings = listOf(Keys.CURRENCY, Keys.GARAGE_LAST_RESET_MONTH)

        store.edit { p ->
            p.asMap().keys.filter { it !in Keys.PHONE_ONLY }.forEach { p.remove(it) }
            doubles.forEach { k -> if (json.has(k.name)) p[k] = json.getDouble(k.name) }
            ints.forEach { k -> if (json.has(k.name)) p[k] = json.getInt(k.name) }
            longs.forEach { k -> if (json.has(k.name)) p[k] = json.getLong(k.name) }
            booleans.forEach { k -> if (json.has(k.name)) p[k] = json.getBoolean(k.name) }
            strings.forEach { k -> if (json.has(k.name)) p[k] = json.getString(k.name) }
        }
    }
}
