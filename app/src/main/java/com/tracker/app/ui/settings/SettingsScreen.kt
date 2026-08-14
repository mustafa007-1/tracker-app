package com.tracker.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tracker.app.notification.AlarmScheduler
import androidx.compose.ui.platform.LocalContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: SettingsViewModel) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    var showPriceEdit by remember { mutableStateOf(false) }
    var showLitersEdit by remember { mutableStateOf(false) }
    var showGarageEdit by remember { mutableStateOf(false) }
    var showTimeEdit by remember { mutableStateOf(false) }

    var priceInput by remember { mutableStateOf("") }
    var litersInput by remember { mutableStateOf("") }
    var garageInput by remember { mutableStateOf("") }

    LaunchedEffect(state.milkPrice) { priceInput = state.milkPrice.toString() }
    LaunchedEffect(state.litersPerVisit) { litersInput = state.litersPerVisit.toString() }
    LaunchedEffect(state.garageRent) { garageInput = state.garageRent.toString() }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text("Settings", style = MaterialTheme.typography.headlineMedium) }

        item {
            SettingRow(
                title = "Milk price per liter",
                value = "₹${state.milkPrice}",
                onClick = { showPriceEdit = true }
            )
        }
        item {
            SettingRow(
                title = "Liters per visit",
                value = "${state.litersPerVisit} L",
                onClick = { showLitersEdit = true }
            )
        }
        item {
            SettingRow(
                title = "Notification time",
                value = String.format("%02d:%02d", state.notifHour, state.notifMinute),
                onClick = { showTimeEdit = true }
            )
        }
        item {
            SettingRow(
                title = "Garage monthly rent",
                value = "₹${state.garageRent}",
                onClick = { showGarageEdit = true }
            )
        }
        item {
            Text(
                "Note: milk aur rent ka data sirf is phone par store hota hai (offline).",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }

    if (showPriceEdit) {
        SimpleNumberDialog(
            title = "Milk price per liter",
            label = "₹",
            initial = priceInput,
            onDismiss = { showPriceEdit = false },
            onConfirm = { value ->
                viewModel.setMilkPrice(value)
                showPriceEdit = false
            }
        )
    }

    if (showLitersEdit) {
        SimpleNumberDialog(
            title = "Liters per visit",
            label = "Liters",
            initial = litersInput,
            onDismiss = { showLitersEdit = false },
            onConfirm = { value ->
                viewModel.setLitersPerVisit(value)
                showLitersEdit = false
            }
        )
    }

    if (showGarageEdit) {
        SimpleNumberDialog(
            title = "Garage monthly rent",
            label = "₹",
            initial = garageInput,
            onDismiss = { showGarageEdit = false },
            onConfirm = { value ->
                viewModel.setGarageRent(value)
                showGarageEdit = false
            }
        )
    }

    if (showTimeEdit) {
        val timeState = rememberTimePickerState(
            initialHour = state.notifHour,
            initialMinute = state.notifMinute,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimeEdit = false },
            title = { Text("Notification time") },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                Button(onClick = {
                    viewModel.setNotifTime(timeState.hour, timeState.minute) {
                        AlarmScheduler.schedule(context, timeState.hour, timeState.minute)
                    }
                    showTimeEdit = false
                }) { Text("Save") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showTimeEdit = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SettingRow(title: String, value: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(Modifier),
        onClick = onClick
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(value, style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
private fun SimpleNumberDialog(
    title: String,
    label: String,
    initial: String,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    var input by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                label = { Text(label) }
            )
        },
        confirmButton = {
            Button(onClick = {
                input.toDoubleOrNull()?.let { onConfirm(it) } ?: onDismiss()
            }) { Text("Save") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
