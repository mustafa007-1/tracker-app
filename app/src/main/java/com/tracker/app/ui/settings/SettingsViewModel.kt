package com.tracker.app.ui.settings

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tracker.app.assistant.AiSettings
import com.tracker.app.data.DEFAULT_CURRENCY
import com.tracker.app.data.GarageState
import com.tracker.app.data.MilkSettings
import com.tracker.app.data.MilkSummary
import com.tracker.app.data.MilkTotal
import com.tracker.app.data.ReminderSettings
import com.tracker.app.data.TrackerRepository
import com.tracker.app.notification.AlarmScheduler
import com.tracker.app.notification.ReminderAlarms
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.security.GeneralSecurityException
import java.time.LocalDate

data class SettingsUiState(
    val milk: MilkSettings? = null,
    val milkSummary: MilkSummary? = null,
    val reminder: ReminderSettings = ReminderSettings(),
    val garage: GarageState = GarageState(),
    val currency: String = DEFAULT_CURRENCY,
    val loading: Boolean = true
)

data class StartDayQuestion(val day: LocalDate, val earlier: MilkTotal)

class SettingsViewModel(private val repository: TrackerRepository, private val alarms: ReminderAlarms) : ViewModel() {

    val ai: StateFlow<AiSettings> = repository.prefs.aiSettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AiSettings())

    fun setAi(settings: AiSettings, newKey: String?) {
        viewModelScope.launch {
            try {
                repository.prefs.setAi(settings, newKey)
            } catch (e: GeneralSecurityException) {
                _message.value = "This phone could not store the key safely"
            }
        }
    }

    /** Also forgets the key. */
    fun turnAiOff() = setAi(ai.value.copy(enabled = false), "")

    val uiState: StateFlow<SettingsUiState> = combine(
        repository.milkSettings,
        repository.milkSummary,
        repository.prefs.reminderSettings,
        repository.garageState,
        repository.prefs.currencySymbol
    ) { milk, summary, reminder, garage, currency ->
        SettingsUiState(milk, summary, reminder, garage, currency, loading = false)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    /** One-shot message for the snackbar (backup results etc.). */
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun messageShown() {
        _message.value = null
    }

    fun setMilkPrice(value: Double, alsoUnpaid: Boolean) {
        viewModelScope.launch { repository.setMilkRate(pricePerLiter = value, alsoUnpaid = alsoUnpaid) }
    }

    fun setLitersPerVisit(value: Double, alsoUnpaid: Boolean) {
        viewModelScope.launch { repository.setMilkRate(litersPerVisit = value, alsoUnpaid = alsoUnpaid) }
    }

    /** Set while the user has to decide about unpaid milk from before the new start day. */
    private val _startDayQuestion = MutableStateFlow<StartDayQuestion?>(null)
    val startDayQuestion: StateFlow<StartDayQuestion?> = _startDayQuestion.asStateFlow()

    fun changeMilkStartDate(day: LocalDate) {
        viewModelScope.launch {
            val earlier = repository.unpaidMilkBefore(day)
            if (earlier.visits == 0) repository.setMilkStartDate(day)
            else _startDayQuestion.value = StartDayQuestion(day, earlier)
        }
    }

    /** [keepEarlier] = null cancels the change. */
    fun answerStartDayQuestion(keepEarlier: Boolean?) {
        val question = _startDayQuestion.value ?: return
        _startDayQuestion.value = null
        if (keepEarlier != null) viewModelScope.launch { repository.setMilkStartDate(question.day, keepEarlier) }
    }

    fun setGarageRent(value: Double) {
        viewModelScope.launch { repository.prefs.setGarageRent(value) }
    }

    fun setCurrency(value: String) {
        viewModelScope.launch { repository.prefs.setCurrencySymbol(value) }
    }

    fun setNotifTime(context: Context, hour: Int, minute: Int) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            repository.prefs.setNotifTime(hour, minute)
            AlarmScheduler.reschedule(appContext, repository.prefs)
        }
    }

    fun setNotifEnabled(context: Context, enabled: Boolean) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            repository.prefs.setNotifEnabled(enabled)
            AlarmScheduler.reschedule(appContext, repository.prefs)
        }
    }

    fun setNotifMilkDaysOnly(value: Boolean) {
        viewModelScope.launch { repository.prefs.setNotifMilkDaysOnly(value) }
    }

    fun exportBackup(resolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            _message.value = try {
                val json = repository.exportBackup()
                withContext(Dispatchers.IO) {
                    resolver.openOutputStream(uri, "wt")?.use { it.write(json.toByteArray()) }
                        ?: error("Could not open file")
                }
                "Backup saved"
            } catch (e: Exception) {
                "Backup failed: ${e.message}"
            }
        }
    }

    fun importBackup(context: Context, uri: Uri) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            _message.value = try {
                val text = withContext(Dispatchers.IO) {
                    appContext.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() }
                        ?: error("Could not open file")
                }
                repository.importBackup(text)
                AlarmScheduler.reschedule(appContext, repository.prefs) // the backup may have another time
                alarms.update()
                "Backup restored"
            } catch (e: Exception) {
                "Restore failed: ${e.message}"
            }
        }
    }
}
