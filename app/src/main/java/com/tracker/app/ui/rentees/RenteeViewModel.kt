package com.tracker.app.ui.rentees

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tracker.app.data.Rentee
import com.tracker.app.data.TrackerRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class RenteeViewModel(private val repository: TrackerRepository) : ViewModel() {

    private val _rentees = MutableStateFlow<List<Rentee>>(emptyList())
    val rentees: StateFlow<List<Rentee>> = _rentees.asStateFlow()

    init {
        viewModelScope.launch {
            repository.rentees.collect { list ->
                _rentees.value = list
            }
        }
    }

    fun addRentee(name: String, monthlyRent: Double, pendingPrevious: Double) {
        viewModelScope.launch {
            repository.addRentee(name, monthlyRent, pendingPrevious)
        }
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
}
