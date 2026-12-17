package com.tracker.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.tracker.app.data.Expense
import com.tracker.app.data.ExpenseCategory
import com.tracker.app.data.parseAmount
import com.tracker.app.data.plainNumber
import java.time.LocalDate

/** Adds an expense (id 0) or edits one. The category follows the note until it is chosen by hand. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExpenseDialog(
    initial: Expense,
    onDismiss: () -> Unit,
    onSave: (Expense) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var amount by remember { mutableStateOf(if (initial.amount > 0) plainNumber(initial.amount) else "") }
    var note by remember { mutableStateOf(initial.note) }
    var category by remember { mutableStateOf(initial.category) }
    var chosen by remember { mutableStateOf(initial.amount > 0) }
    var day by remember { mutableStateOf(LocalDate.ofEpochDay(initial.epochDay)) }
    var pickDay by remember { mutableStateOf(false) }
    val value = parseAmount(amount)?.takeIf { it > 0 }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id == 0L) "New expense" else "Edit expense") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("Amount (${LocalCurrency.current.trim()})") },
                    singleLine = true,
                    isError = amount.isNotEmpty() && value == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = {
                        if (it.length <= 120) note = it
                        if (!chosen) category = ExpenseCategory.find(note) ?: ExpenseCategory.OTHER
                    },
                    label = { Text("For what?") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(autoCorrect = false, capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(onClick = { pickDay = true }, modifier = Modifier.fillMaxWidth()) { Text(formatDay(day)) }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExpenseCategory.entries.forEach {
                        FilterChip(
                            selected = it == category,
                            onClick = {
                                category = it
                                chosen = true
                            },
                            label = { Text(it.label) }
                        )
                    }
                }
                if (onDelete != null) {
                    TextButton(onClick = onDelete) { Text("Delete this expense", color = MaterialTheme.colorScheme.error) }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = value != null,
                onClick = {
                    onSave(initial.copy(amount = value!!, note = note.trim(), category = category, epochDay = day.toEpochDay()))
                }
            ) { Text("Save") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("Cancel") } }
    )

    if (pickDay) {
        DayPickerDialog(day, { pickDay = false }) {
            day = it
            pickDay = false
        }
    }
}
