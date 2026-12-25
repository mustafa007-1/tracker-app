package com.tracker.app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.tracker.app.data.DEFAULT_CURRENCY
import com.tracker.app.data.Payment
import com.tracker.app.data.formatMoney
import com.tracker.app.data.parseAmount
import com.tracker.app.data.plainNumber
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

val PaidGreen = Color(0xFF2E7D32)
val UnpaidRed = Color(0xFFC62828)

/** [PaidGreen] and [UnpaidRed] as text: lighter in the dark theme, so they stay easy to read. */
@Composable
fun readable(color: Color): Color = when {
    MaterialTheme.colorScheme.background.luminance() > 0.5f -> color
    color == PaidGreen -> Color(0xFFA5D6A7)
    color == UnpaidRed -> Color(0xFFEF9A9A)
    else -> color
}

/** Currency symbol chosen in Settings (Rs, PKR, ₹, ...). */
val LocalCurrency = compositionLocalOf { DEFAULT_CURRENCY }

@Composable
fun money(amount: Double): String = formatMoney(amount, LocalCurrency.current)

fun formatLiters(liters: Double): String {
    return "${plainNumber(liters)} L"
}

private val dayFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy, EEE", Locale.ENGLISH)
private val shortDayFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)

fun formatDay(day: LocalDate): String = day.format(dayFormatter)
fun formatShortDay(day: LocalDate): String = day.format(shortDayFormatter)

/** The last payments as one group, newest first. Nothing at all if there are none. */
fun LazyListScope.payments(payments: List<Payment>, trailing: (@Composable () -> Unit)? = null) {
    if (payments.isEmpty()) return
    item(key = "payments") { GroupTitle("Payment history", trailing = trailing) }
    itemsIndexed(payments, key = { _, it -> "payment-${it.id}" }) { i, payment ->
        GroupSurface(position = RowPosition(i, payments.size), lineStart = 16.dp) {
            ValueRow(payment.label, money(payment.amount), detail = formatShortDay(LocalDate.ofEpochDay(payment.paidOnEpochDay)))
        }
    }
}

/**
 * A text field dialog that only accepts a non-negative number. With [option], it also shows a
 * checkbox (off at first), and [onConfirm] gets its state as the second value.
 */
@Composable
fun NumberInputDialog(
    title: String,
    label: String,
    initial: Double,
    onDismiss: () -> Unit,
    option: String? = null,
    onConfirm: (Double, Boolean) -> Unit
) {
    var input by remember { mutableStateOf(plainNumber(initial)) }
    var optionChecked by remember { mutableStateOf(false) }
    val parsed = parseAmount(input)
    val valid = parsed != null
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                QuietField(
                    value = input,
                    onValueChange = { input = it },
                    label = label,
                    isError = input.isNotEmpty() && !valid,
                    supporting = if (input.isNotEmpty() && !valid) "Enter a number, for example 62.5" else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                if (option != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .toggleable(optionChecked, role = Role.Checkbox, onValueChange = { optionChecked = it })
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = optionChecked, onCheckedChange = null)
                        Text(
                            option,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(start = 12.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { parsed?.let { onConfirm(it, optionChecked) } }, enabled = valid) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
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
