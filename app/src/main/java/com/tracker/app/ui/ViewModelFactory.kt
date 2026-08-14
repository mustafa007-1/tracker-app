package com.tracker.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.tracker.app.data.TrackerRepository
import com.tracker.app.ui.garage.GarageViewModel
import com.tracker.app.ui.home.HomeViewModel
import com.tracker.app.ui.milk.MilkViewModel
import com.tracker.app.ui.rentees.RenteeViewModel
import com.tracker.app.ui.settings.SettingsViewModel

class TrackerViewModelFactory(private val repository: TrackerRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(HomeViewModel::class.java) -> HomeViewModel(repository) as T
            modelClass.isAssignableFrom(MilkViewModel::class.java) -> MilkViewModel(repository) as T
            modelClass.isAssignableFrom(RenteeViewModel::class.java) -> RenteeViewModel(repository) as T
            modelClass.isAssignableFrom(GarageViewModel::class.java) -> GarageViewModel(repository) as T
            modelClass.isAssignableFrom(SettingsViewModel::class.java) -> SettingsViewModel(repository) as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
