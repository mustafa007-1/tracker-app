package com.tracker.app.ui.garage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tracker.app.data.TrackerRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class GarageUiState(
    val rent: Double = 0.0,
    val paid: Boolean = false,
    val pendingPrevious: Double = 0.0,
    val loading: Boolean = true
) {
    val totalPending: Double
        get() = pendingPrevious + if (paid) 0.0 else rent
}

class GarageViewModel(private val repository: TrackerRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(GarageUiState())
    val uiState: StateFlow<GarageUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.value = GarageUiState(
                rent = repository.prefs.garageRent.first(),
                paid = repository.prefs.garagePaid.first(),
                pendingPrevious = repository.prefs.garagePendingPrevious.first(),
                loading = false
            )
        }
    }

    fun setRent(value: Double) {
        viewModelScope.launch {
            repository.prefs.setGarageRent(value)
            refresh()
        }
    }

    fun setPendingPrevious(value: Double) {
        viewModelScope.launch {
            repository.prefs.setGaragePendingPrevious(value)
            refresh()
        }
    }

    fun togglePaid() {
        viewModelScope.launch {
            repository.prefs.setGaragePaid(!_uiState.value.paid)
            refresh()
        }
    }
}
