package com.tracker.app.ui.rentees

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tracker.app.data.Payment
import com.tracker.app.data.Rentee
import com.tracker.app.data.TrackerRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class RenteeViewModel(private val repository: TrackerRepository) : ViewModel() {

    val rentees: StateFlow<List<Rentee>> = repository.rentees
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val payments: StateFlow<List<Payment>> = repository.payments
        .map { list -> list.filter { it.category == Payment.CATEGORY_RENT } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun addRentee(name: String, monthlyRent: Double, pendingPrevious: Double) {
        viewModelScope.launch { repository.addRentee(name, monthlyRent, pendingPrevious) }
    }

    fun updateRentee(rentee: Rentee) {
        viewModelScope.launch { repository.updateRentee(rentee) }
    }

    fun deleteRentee(rentee: Rentee) {
        viewModelScope.launch { repository.deleteRentee(rentee) }
    }

    fun togglePaid(rentee: Rentee) {
        viewModelScope.launch { repository.toggleRenteePaid(rentee) }
    }

    fun clearDues(rentee: Rentee) {
        viewModelScope.launch { repository.clearRenteeDues(rentee) }
    }
}
