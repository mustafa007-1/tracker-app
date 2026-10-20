package com.tracker.app.ui.milk

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tracker.app.data.MilkSettings
import com.tracker.app.data.MilkSummary
import com.tracker.app.data.Payment
import com.tracker.app.data.TrackerRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class MilkUiState(
    val summary: MilkSummary? = null,
    val settings: MilkSettings? = null,
    val payments: List<Payment> = emptyList(),
    val upcomingSkips: List<LocalDate> = emptyList(),
    val loading: Boolean = true
)

class MilkViewModel(private val repository: TrackerRepository) : ViewModel() {

    val uiState: StateFlow<MilkUiState> = combine(
        repository.milkSummary,
        repository.prefs.milkSettings,
        repository.payments,
        repository.skippedDays,
        repository.today
    ) { summary, settings, payments, skipped, today ->
        MilkUiState(
            summary = summary,
            settings = settings,
            payments = payments.filter { it.category == Payment.CATEGORY_MILK },
            upcomingSkips = skipped.filter { it.isAfter(today) }.sorted(),
            loading = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MilkUiState())

    fun setPricePerLiter(price: Double) {
        viewModelScope.launch { repository.prefs.setMilkPricePerLiter(price) }
    }

    fun addSkippedDay(day: LocalDate) {
        viewModelScope.launch { repository.markSkipped(day) }
    }

    fun removeSkippedDay(day: LocalDate) {
        viewModelScope.launch { repository.unmarkSkipped(day) }
    }

    fun markAsPaid() {
        viewModelScope.launch { repository.markMilkAsPaid() }
    }

    fun undoLastPayment() {
        viewModelScope.launch { repository.undoLastMilkPayment() }
    }
}
