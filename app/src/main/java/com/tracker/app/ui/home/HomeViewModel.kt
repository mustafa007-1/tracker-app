package com.tracker.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tracker.app.data.GarageState
import com.tracker.app.data.MilkSummary
import com.tracker.app.data.Rentee
import com.tracker.app.data.TrackerRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val milkSummary: MilkSummary? = null,
    val garage: GarageState = GarageState(),
    val rentees: List<Rentee> = emptyList(),
    val loading: Boolean = true
) {
    val totalRentPending: Double
        get() = rentees.sumOf { it.totalPending }
}

class HomeViewModel(private val repository: TrackerRepository) : ViewModel() {

    // Built from live data streams, so changes made on any other tab show up immediately.
    val uiState: StateFlow<HomeUiState> = combine(
        repository.milkSummary,
        repository.garageState,
        repository.rentees
    ) { milk, garage, rentees ->
        HomeUiState(milkSummary = milk, garage = garage, rentees = rentees, loading = false)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    fun markTodayTaken() {
        viewModelScope.launch { repository.markTodayTaken() }
    }

    fun markTodaySkipped() {
        viewModelScope.launch { repository.markTodaySkipped() }
    }
}
