package com.tracker.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.tracker.app.data.Payment
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

val PaidGreen = Color(0xFF2E7D32)
val UnpaidRed = Color(0xFFC62828)

/** Currency symbol chosen in Settings (₹, Rs, PKR, ...). */
val LocalCurrency = compositionLocalOf { "₹" }

fun formatMoney(amount: Double, symbol: String): String {
    val body = if (amount == Math.round(amount).toDouble()) {
        String.format(Locale.US, "%,d", Math.round(amount))
    } else {
        String.format(Locale.US, "%,.2f", amount)
    }
    return "$symbol$body"
}

@Composable
fun money(amount: Double): String = formatMoney(amount, LocalCurrency.current)

fun formatLiters(liters: Double): String {
    return if (liters == liters.toLong().toDouble()) {
        "${liters.toLong()} L"
    } else {
        String.format(Locale.US, "%.1f L", liters)
    }
}

/** "5000.0" -> "5000", "62.5" -> "62.5" — nicer initial text for edit fields. */
fun plainNumber(value: Double): String =
    if (value == value.toLong().toDouble()) value.toLong().toString() else value.toString()

private val dayFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy, EEE", Locale.ENGLISH)
private val shortDayFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)

fun formatDay(day: LocalDate): String = day.format(dayFormatter)
fun formatShortDay(day: LocalDate): String = day.format(shortDayFormatter)

@Composable
fun SummaryStatCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.primary,
    subtitle: String? = null
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = valueColor,
                modifier = Modifier.padding(top = 4.dp)
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
    }
}

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        modifier = modifier.padding(top = 8.dp, bottom = 4.dp)
    )
}

@Composable
fun StatusPill(paid: Boolean, modifier: Modifier = Modifier) {
    val bg = if (paid) PaidGreen else UnpaidRed
    val label = if (paid) "Paid" else "Not Paid"
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        colors = CardDefaults.cardColors(containerColor = bg)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, color = Color.White, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun PaymentRow(payment: Payment) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(payment.label, style = MaterialTheme.typography.bodyLarge)
                Text(
                    formatShortDay(LocalDate.ofEpochDay(payment.paidOnEpochDay)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(money(payment.amount), style = MaterialTheme.typography.titleMedium, color = PaidGreen)
        }
    }
}

/** A text field dialog that only accepts a non-negative number. */
@Composable
fun NumberInputDialog(
    title: String,
    label: String,
    initial: Double,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    var input by remember { mutableStateOf(plainNumber(initial)) }
    val parsed = input.trim().toDoubleOrNull()
    val valid = parsed != null && parsed >= 0
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                label = { Text(label) },
                singleLine = true,
                isError = input.isNotEmpty() && !valid,
                supportingText = if (input.isNotEmpty() && !valid) {
                    { Text("Enter a valid number") }
                } else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )
        },
        confirmButton = {
            Button(onClick = { parsed?.let(onConfirm) }, enabled = valid) { Text("Save") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            Button(onClick = onConfirm) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
