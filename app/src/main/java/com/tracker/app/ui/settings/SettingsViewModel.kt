package com.tracker.app.ui.settings

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tracker.app.data.GarageState
import com.tracker.app.data.MilkSettings
import com.tracker.app.data.ReminderSettings
import com.tracker.app.data.TrackerRepository
import com.tracker.app.notification.AlarmScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

data class SettingsUiState(
    val milk: MilkSettings? = null,
    val reminder: ReminderSettings = ReminderSettings(),
    val garage: GarageState = GarageState(),
    val currency: String = "₹",
    val loading: Boolean = true
)

class SettingsViewModel(private val repository: TrackerRepository) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = combine(
        repository.prefs.milkSettings,
        repository.prefs.reminderSettings,
        repository.garageState,
        repository.prefs.currencySymbol
    ) { milk, reminder, garage, currency ->
        SettingsUiState(milk, reminder, garage, currency, loading = false)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    /** One-shot message for the snackbar (backup results etc.). */
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun messageShown() {
        _message.value = null
    }

    fun setMilkPrice(value: Double) {
        viewModelScope.launch { repository.prefs.setMilkPricePerLiter(value) }
    }

    fun setLitersPerVisit(value: Double) {
        viewModelScope.launch { repository.prefs.setLitersPerVisit(value) }
    }

    fun setMilkStartDate(day: LocalDate) {
        viewModelScope.launch { repository.setMilkStartDate(day) }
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

    fun importBackup(resolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            _message.value = try {
                val text = withContext(Dispatchers.IO) {
                    resolver.openInputStream(uri)?.use { it.readBytes().decodeToString() }
                        ?: error("Could not open file")
                }
                repository.importBackup(text)
                "Backup restored"
            } catch (e: Exception) {
                "Restore failed: ${e.message}"
            }
        }
    }
}
