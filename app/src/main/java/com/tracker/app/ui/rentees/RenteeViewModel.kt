package com.tracker.app.ui.rentees

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tracker.app.data.Payment
import com.tracker.app.data.RentMath
import com.tracker.app.data.Rentee
import com.tracker.app.data.TrackerRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.YearMonth

class RenteeViewModel(private val repository: TrackerRepository) : ViewModel() {

    val rentees: StateFlow<List<Rentee>> = repository.rentees
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val payments: StateFlow<List<Payment>> = repository.payments
        .map { list -> list.filter { it.category == Payment.CATEGORY_RENT } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** What was really received this month, including old dues. */
    val collectedThisMonth: StateFlow<Double> = combine(payments, repository.today) { list, today ->
        RentMath.collectedIn(YearMonth.from(today), list)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0.0)

    fun addRentee(name: String, monthlyRent: Double, pendingPrevious: Double) {
        viewModelScope.launch { repository.addRentee(name, monthlyRent, pendingPrevious) }
    }

    fun updateRentee(id: Long, name: String, monthlyRent: Double, pendingPrevious: Double) {
        viewModelScope.launch { repository.updateRentee(id, name, monthlyRent, pendingPrevious) }
    }

    fun deleteRentee(rentee: Rentee) {
        viewModelScope.launch { repository.deleteRentee(rentee) }
    }

    fun setPaid(rentee: Rentee, paid: Boolean) {
        viewModelScope.launch { repository.setRenteePaid(rentee.id, paid) }
    }

    fun clearDues(rentee: Rentee) {
        viewModelScope.launch { repository.clearRenteeDues(rentee.id) }
    }
}
