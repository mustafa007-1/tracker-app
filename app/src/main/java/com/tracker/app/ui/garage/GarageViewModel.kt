package com.tracker.app.ui.garage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tracker.app.data.GarageState
import com.tracker.app.data.Payment
import com.tracker.app.data.TrackerRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class GarageUiState(
    val garage: GarageState = GarageState(),
    val payments: List<Payment> = emptyList(),
    val loading: Boolean = true
)

class GarageViewModel(private val repository: TrackerRepository) : ViewModel() {

    val uiState: StateFlow<GarageUiState> = combine(
        repository.garageState,
        repository.payments
    ) { garage, payments ->
        GarageUiState(
            garage = garage,
            payments = payments.filter { it.category == Payment.CATEGORY_GARAGE },
            loading = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GarageUiState())

    fun setRent(value: Double) {
        viewModelScope.launch { repository.prefs.setGarageRent(value) }
    }

    fun setPendingPrevious(value: Double) {
        viewModelScope.launch { repository.prefs.setGaragePendingPrevious(value) }
    }

    fun setPaid(paid: Boolean) {
        viewModelScope.launch { repository.setGaragePaid(paid) }
    }

    fun clearDues() {
        viewModelScope.launch { repository.clearGarageDues() }
    }
}
