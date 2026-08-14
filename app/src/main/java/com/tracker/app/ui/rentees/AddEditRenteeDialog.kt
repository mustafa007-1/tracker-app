package com.tracker.app.ui.rentees

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.unit.dp
import com.tracker.app.data.Rentee

@Composable
fun AddEditRenteeDialog(
    existing: Rentee?,
    onDismiss: () -> Unit,
    onSave: (name: String, monthlyRent: Double, pendingPrevious: Double) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var rent by remember { mutableStateOf(existing?.monthlyRent?.toString() ?: "") }
    var pending by remember { mutableStateOf(existing?.pendingPrevious?.toString() ?: "0") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Rentee" else "Edit Rentee") },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") }
                )
                Spacer(modifier = androidx.compose.ui.Modifier.height(8.dp))
                OutlinedTextField(
                    value = rent,
                    onValueChange = { rent = it },
                    label = { Text("Monthly rent (₹)") }
                )
                Spacer(modifier = androidx.compose.ui.Modifier.height(8.dp))
                OutlinedTextField(
                    value = pending,
                    onValueChange = { pending = it },
                    label = { Text("Pending previous months (₹)") }
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val rentValue = rent.toDoubleOrNull() ?: 0.0
                val pendingValue = pending.toDoubleOrNull() ?: 0.0
                if (name.isNotBlank()) {
                    onSave(name.trim(), rentValue, pendingValue)
                }
            }) { Text("Save") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
