package com.tracker.app.ui.milk

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tracker.app.data.MilkCalculator
import com.tracker.app.data.MilkSummary
import com.tracker.app.ui.components.ConfirmDialog
import com.tracker.app.ui.components.NumberInputDialog
import com.tracker.app.ui.components.PaidGreen
import com.tracker.app.ui.components.PaymentRow
import com.tracker.app.ui.components.SectionHeader
import com.tracker.app.ui.components.SummaryStatCard
import com.tracker.app.ui.components.UnpaidRed
import com.tracker.app.ui.components.formatDay
import com.tracker.app.ui.components.formatLiters
import com.tracker.app.ui.components.formatShortDay
import com.tracker.app.ui.components.money
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MilkScreen(viewModel: MilkViewModel) {
    val state by viewModel.uiState.collectAsState()
    var showDatePicker by remember { mutableStateOf(false) }
    var showPriceEdit by remember { mutableStateOf(false) }
    var showPayConfirm by remember { mutableStateOf(false) }
    var showUndoConfirm by remember { mutableStateOf(false) }

    val summary = state.summary
    val settings = state.settings
    val unpaid = summary?.totalUnpaidAmount ?: 0.0

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showDatePicker = true },
                icon = { Icon(Icons.Filled.EventBusy, contentDescription = "Add skipped day") }, // the text is not read out
                text = { Text("Add skipped day") }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Text("Milk Tracker", style = MaterialTheme.typography.headlineMedium) }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SummaryStatCard(
                        title = "This month",
                        value = formatLiters(summary?.thisMonthLiters ?: 0.0),
                        modifier = Modifier.weight(1f)
                    )
                    SummaryStatCard(
                        title = "This month's bill",
                        value = money(summary?.thisMonthAmount ?: 0.0),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            item {
                SummaryStatCard(
                    title = "Total unpaid (carry-forward included)",
                    value = money(unpaid),
                    valueColor = if (unpaid > 0) UnpaidRed else PaidGreen,
                    subtitle = summary?.let {
                        "${formatLiters(it.unpaidLiters)} since ${formatShortDay(it.unpaidSince)}"
                    }
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = { showPayConfirm = true },
                        enabled = unpaid > 0,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Mark as Paid")
                    }
                    OutlinedButton(
                        onClick = { showPriceEdit = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Price: ${money(settings?.plan?.pricePerLiter ?: 0.0)}/L")
                    }
                }
            }

            if (summary != null) {
                item {
                    Text(
                        "Agla milk day: ${summary.nextMilkDay?.let(::formatDay) ?: "-"} · " +
                            "${formatLiters(settings?.plan?.litersPerVisit ?: 0.0)} har visit",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item { SectionHeader("Skipped days (unpaid period)") }

            val skipped = summary?.unpaidSkippedDays ?: emptyList()
            if (skipped.isEmpty()) {
                item {
                    Text(
                        "Koi skipped day nahi hai.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                items(skipped, key = { "skipped-${it.toEpochDay()}" }) { day ->
                    SkippedDayRow(day = day, onRemove = { viewModel.removeSkippedDay(day) })
                }
            }

            if (state.upcomingSkips.isNotEmpty()) {
                item { SectionHeader("Upcoming skips") }
                items(state.upcomingSkips, key = { "upcoming-${it.toEpochDay()}" }) { day ->
                    SkippedDayRow(day = day, onRemove = { viewModel.removeSkippedDay(day) })
                }
            }

            if (state.payments.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeader("Payment history")
                        TextButton(onClick = { showUndoConfirm = true }) { Text("Undo last") }
                    }
                }
                items(state.payments.take(12), key = { "payment-${it.id}" }) { payment ->
                    PaymentRow(payment)
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            selectableDates = object : SelectableDates {
                // Only unpaid milk days can be skipped; future days are fine (planned skips).
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    if (settings == null) return false
                    val day = Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate()
                    return day.isAfter(settings.paidThroughDay) && MilkCalculator.isMilkDay(day, settings.plans)
                }
            }
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                Button(
                    onClick = {
                        val millis = datePickerState.selectedDateMillis
                        if (millis != null) {
                            // DatePicker reports the selected day as UTC midnight.
                            val day = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                            viewModel.addSkippedDay(day)
                        }
                        showDatePicker = false
                    },
                    enabled = datePickerState.selectedDateMillis != null
                ) { Text("Add as Skipped") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showPriceEdit) {
        NumberInputDialog(
            title = "Price per liter",
            label = "Price per liter",
            initial = settings?.plan?.pricePerLiter ?: 0.0,
            option = alsoUnpaidOption(summary),
            onDismiss = { showPriceEdit = false },
            onConfirm = { value, alsoUnpaid ->
                viewModel.setPricePerLiter(value, alsoUnpaid)
                showPriceEdit = false
            }
        )
    }

    if (showPayConfirm) {
        ConfirmDialog(
            title = "Mark milk as paid?",
            message = "${money(unpaid)} for ${formatLiters(summary?.unpaidLiters ?: 0.0)} " +
                "will be recorded as paid up to today.",
            confirmLabel = "Mark as Paid",
            onDismiss = { showPayConfirm = false },
            onConfirm = {
                viewModel.markAsPaid()
                showPayConfirm = false
            }
        )
    }

    if (showUndoConfirm) {
        ConfirmDialog(
            title = "Undo last payment?",
            message = "The most recent milk payment will be removed and its amount becomes unpaid again.",
            confirmLabel = "Undo",
            onDismiss = { showUndoConfirm = false },
            onConfirm = {
                viewModel.undoLastPayment()
                showUndoConfirm = false
            }
        )
    }
}

/** Question in the price and liters dialogs. Null when there is no unpaid milk to change. */
fun alsoUnpaidOption(summary: MilkSummary?): String? = summary?.takeIf { it.unpaidLiters > 0 }?.let {
    "Also change the unpaid ${formatLiters(it.unpaidLiters)} since ${formatShortDay(it.unpaidSince)}"
}

@Composable
private fun SkippedDayRow(day: LocalDate, onRemove: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = formatDay(day), fontWeight = FontWeight.Medium)
            IconButton(onClick = onRemove) {
                Icon(Icons.Filled.Delete, contentDescription = "Remove")
            }
        }
    }
}
