package com.tracker.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.tracker.app.TrackerApplication
import com.tracker.app.ui.assistant.AssistantViewModel
import com.tracker.app.ui.garage.GarageViewModel
import com.tracker.app.ui.milk.MilkViewModel
import com.tracker.app.ui.rentees.RenteeViewModel
import com.tracker.app.ui.settings.SettingsViewModel

class TrackerViewModelFactory(private val app: TrackerApplication) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val repository = app.repository
        return when (modelClass) {
            PlanViewModel::class.java -> PlanViewModel(repository, app.alarms)
            AssistantViewModel::class.java -> AssistantViewModel(repository, app.alarms)
            MilkViewModel::class.java -> MilkViewModel(repository)
            RenteeViewModel::class.java -> RenteeViewModel(repository)
            GarageViewModel::class.java -> GarageViewModel(repository)
            SettingsViewModel::class.java -> SettingsViewModel(repository, app.alarms)
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        } as T
    }
}
