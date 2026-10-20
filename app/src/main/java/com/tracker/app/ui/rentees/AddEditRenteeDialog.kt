package com.tracker.app.ui.rentees

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.tracker.app.data.Rentee
import com.tracker.app.ui.components.LocalCurrency
import com.tracker.app.ui.components.plainNumber

@Composable
fun AddEditRenteeDialog(
    existing: Rentee?,
    onDismiss: () -> Unit,
    onSave: (name: String, monthlyRent: Double, pendingPrevious: Double) -> Unit
) {
    val currency = LocalCurrency.current
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var rent by remember { mutableStateOf(existing?.monthlyRent?.let(::plainNumber) ?: "") }
    var pending by remember { mutableStateOf(existing?.pendingPrevious?.let(::plainNumber) ?: "0") }

    val rentValue = rent.trim().toDoubleOrNull()
    val pendingValue = if (pending.isBlank()) 0.0 else pending.trim().toDoubleOrNull()
    val rentValid = rentValue != null && rentValue >= 0
    val pendingValid = pendingValue != null && pendingValue >= 0
    val canSave = name.isNotBlank() && rentValid && pendingValid

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Rentee" else "Edit Rentee") },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = rent,
                    onValueChange = { rent = it },
                    label = { Text("Monthly rent ($currency)") },
                    singleLine = true,
                    isError = rent.isNotEmpty() && !rentValid,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = pending,
                    onValueChange = { pending = it },
                    label = { Text("Pending previous months ($currency)") },
                    singleLine = true,
                    isError = !pendingValid,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name.trim(), rentValue ?: 0.0, pendingValue ?: 0.0) },
                enabled = canSave
            ) { Text("Save") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
