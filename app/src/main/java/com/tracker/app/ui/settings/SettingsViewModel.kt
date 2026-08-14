package com.tracker.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tracker.app.data.TrackerRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class SettingsUiState(
    val milkPrice: Double = 60.0,
    val litersPerVisit: Double = 2.0,
    val notifHour: Int = 8,
    val notifMinute: Int = 0,
    val garageRent: Double = 0.0,
    val loading: Boolean = true
)

class SettingsViewModel(private val repository: TrackerRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.value = SettingsUiState(
                milkPrice = repository.prefs.milkPricePerLiter.first(),
                litersPerVisit = repository.prefs.litersPerVisit.first(),
                notifHour = repository.prefs.notifHour.first(),
                notifMinute = repository.prefs.notifMinute.first(),
                garageRent = repository.prefs.garageRent.first(),
                loading = false
            )
        }
    }

    fun setMilkPrice(value: Double) {
        viewModelScope.launch {
            repository.prefs.setMilkPricePerLiter(value)
            refresh()
        }
    }

    fun setLitersPerVisit(value: Double) {
        viewModelScope.launch {
            repository.prefs.setLitersPerVisit(value)
            refresh()
        }
    }

    fun setGarageRent(value: Double) {
        viewModelScope.launch {
            repository.prefs.setGarageRent(value)
            refresh()
        }
    }

    /** Persists the new time; caller (UI) is responsible for rescheduling the OS alarm. */
    fun setNotifTime(hour: Int, minute: Int, onSaved: () -> Unit) {
        viewModelScope.launch {
            repository.prefs.setNotifTime(hour, minute)
            refresh()
            onSaved()
        }
    }
}
