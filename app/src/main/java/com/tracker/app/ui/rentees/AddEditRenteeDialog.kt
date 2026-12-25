package com.tracker.app.ui.rentees

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.tracker.app.data.parseAmount
import com.tracker.app.data.plainNumber
import com.tracker.app.ui.components.LocalCurrency
import com.tracker.app.ui.components.QuietField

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

    val rentValue = parseAmount(rent)
    val pendingValue = if (pending.isBlank()) 0.0 else parseAmount(pending)
    val rentValid = rentValue != null
    val pendingValid = pendingValue != null
    val canSave = name.isNotBlank() && rentValid && pendingValid

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Rentee" else "Edit Rentee") },
        text = {
            Column {
                QuietField(
                    value = name,
                    onValueChange = { name = it },
                    label = "Name",
                    keyboardOptions = KeyboardOptions(autoCorrect = false, capitalization = KeyboardCapitalization.Words)
                )
                Spacer(modifier = Modifier.height(8.dp))
                QuietField(
                    value = rent,
                    onValueChange = { rent = it },
                    label = "Monthly rent ($currency)",
                    isError = rent.isNotEmpty() && !rentValid,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                Spacer(modifier = Modifier.height(8.dp))
                QuietField(
                    value = pending,
                    onValueChange = { pending = it },
                    label = "Pending previous months ($currency)",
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
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
