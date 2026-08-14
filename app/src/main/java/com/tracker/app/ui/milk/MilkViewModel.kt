package com.tracker.app.ui.milk

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tracker.app.data.MilkSummary
import com.tracker.app.data.TrackerRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate

data class MilkUiState(
    val summary: MilkSummary? = null,
    val pricePerLiter: Double = 60.0,
    val allSkippedDays: List<LocalDate> = emptyList(),
    val loading: Boolean = true
)

class MilkViewModel(private val repository: TrackerRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(MilkUiState())
    val uiState: StateFlow<MilkUiState> = _uiState.asStateFlow()

    init {
        refresh()
        viewModelScope.launch {
            repository.skippedDays.collect { list ->
                _uiState.value = _uiState.value.copy(allSkippedDays = list)
                refreshSummaryOnly()
            }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            val price = repository.prefs.milkPricePerLiter.first()
            val summary = repository.getMilkSummary()
            _uiState.value = _uiState.value.copy(
                summary = summary,
                pricePerLiter = price,
                loading = false
            )
        }
    }

    private fun refreshSummaryOnly() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(summary = repository.getMilkSummary())
        }
    }

    fun setPricePerLiter(price: Double) {
        viewModelScope.launch {
            repository.prefs.setMilkPricePerLiter(price)
            refresh()
        }
    }

    fun addSkippedDay(day: LocalDate) {
        viewModelScope.launch {
            repository.markSkipped(day)
            refresh()
        }
    }

    fun removeSkippedDay(day: LocalDate) {
        viewModelScope.launch {
            repository.unmarkSkipped(day)
            refresh()
        }
    }

    fun markAsPaid() {
        viewModelScope.launch {
            repository.markMilkAsPaid()
            refresh()
        }
    }
}
