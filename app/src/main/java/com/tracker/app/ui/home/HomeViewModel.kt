package com.tracker.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tracker.app.data.MilkSummary
import com.tracker.app.data.Rentee
import com.tracker.app.data.TrackerRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class HomeUiState(
    val milkSummary: MilkSummary? = null,
    val garageRent: Double = 0.0,
    val garagePaid: Boolean = true,
    val garagePendingPrevious: Double = 0.0,
    val rentees: List<Rentee> = emptyList(),
    val loading: Boolean = true
) {
    val totalRentPending: Double
        get() = rentees.sumOf { it.totalPending }

    val garageTotalPending: Double
        get() = garagePendingPrevious + if (garagePaid) 0.0 else garageRent
}

class HomeViewModel(private val repository: TrackerRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.runStartupMaintenance()
            refresh()
        }
        viewModelScope.launch {
            repository.rentees.collect { list ->
                _uiState.value = _uiState.value.copy(rentees = list)
            }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            val summary = repository.getMilkSummary()
            val garageRent = repository.prefs.garageRent.first()
            val garagePaid = repository.prefs.garagePaid.first()
            val garagePending = repository.prefs.garagePendingPrevious.first()
            _uiState.value = _uiState.value.copy(
                milkSummary = summary,
                garageRent = garageRent,
                garagePaid = garagePaid,
                garagePendingPrevious = garagePending,
                loading = false
            )
        }
    }

    fun markTodayTaken() {
        viewModelScope.launch {
            repository.markTodayTaken()
            refresh()
        }
    }

    fun markTodaySkipped() {
        viewModelScope.launch {
            repository.markTodaySkipped()
            refresh()
        }
    }
}
