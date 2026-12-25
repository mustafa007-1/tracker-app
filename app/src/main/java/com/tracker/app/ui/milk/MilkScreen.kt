package com.tracker.app.ui.milk

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import com.tracker.app.data.MilkCalculator
import com.tracker.app.data.MilkSummary
import com.tracker.app.ui.components.BigNumber
import com.tracker.app.ui.components.ConfirmDialog
import com.tracker.app.ui.components.GroupSurface
import com.tracker.app.ui.components.GroupTitle
import com.tracker.app.ui.components.Hairline
import com.tracker.app.ui.components.ListScreen
import com.tracker.app.ui.components.NumberInputDialog
import com.tracker.app.ui.components.RowPosition
import com.tracker.app.ui.components.ValueRow
import com.tracker.app.ui.components.formatDay
import com.tracker.app.ui.components.formatLiters
import com.tracker.app.ui.components.formatShortDay
import com.tracker.app.ui.components.money
import com.tracker.app.ui.components.payments
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MilkScreen(viewModel: MilkViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsState()
    var showDatePicker by remember { mutableStateOf(false) }
    var showPriceEdit by remember { mutableStateOf(false) }
    var showPayConfirm by remember { mutableStateOf(false) }
    var showUndoConfirm by remember { mutableStateOf(false) }

    val summary = state.summary
    val settings = state.settings
    val unpaid = summary?.totalUnpaidAmount ?: 0.0

    ListScreen(
        title = "Milk",
        onBack = onBack,
        dock = { Button(onClick = { showDatePicker = true }, modifier = Modifier.heightIn(min = 52.dp)) { Text("Add skipped day") } }
    ) {
        item(key = "bill") {
            BigNumber("Unpaid", money(unpaid), summary?.let { if (unpaid > 0) "${formatLiters(it.unpaidLiters)} since ${formatShortDay(it.unpaidSince)}" else "All paid" }) {
                Button(
                    onClick = { showPayConfirm = true },
                    enabled = unpaid > 0,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .heightIn(min = 48.dp)
                ) { Text("Mark as Paid") }
            }
        }
        item(key = "plan") {
            GroupSurface(modifier = Modifier.padding(top = 16.dp)) {
                ValueRow("This month", money(summary?.thisMonthAmount ?: 0.0), detail = formatLiters(summary?.thisMonthLiters ?: 0.0))
                Hairline(Modifier.padding(start = 16.dp))
                ValueRow("Price per liter", money(settings?.plan?.pricePerLiter ?: 0.0), onClickLabel = "Change", onClick = { showPriceEdit = true })
                Hairline(Modifier.padding(start = 16.dp))
                ValueRow(
                    "Next milk day",
                    summary?.nextMilkDay?.format(nextDay) ?: "–",
                    detail = "${formatLiters(settings?.plan?.litersPerVisit ?: 0.0)} each time"
                )
            }
        }

        val skipped = summary?.unpaidSkippedDays ?: emptyList()
        item(key = "skipped") { GroupTitle("Skipped days") }
        if (skipped.isEmpty()) {
            item(key = "none") {
                GroupSurface { Text("None since the last payment", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(16.dp)) }
            }
        }
        itemsIndexed(skipped, key = { _, it -> "skipped-${it.toEpochDay()}" }) { i, day ->
            SkippedDayRow(day, RowPosition(i, skipped.size)) { viewModel.removeSkippedDay(day) }
        }

        val upcoming = state.upcomingSkips
        if (upcoming.isNotEmpty()) {
            item(key = "upcoming") { GroupTitle("Planned skips") }
            itemsIndexed(upcoming, key = { _, it -> "upcoming-${it.toEpochDay()}" }) { i, day ->
                SkippedDayRow(day, RowPosition(i, upcoming.size)) { viewModel.removeSkippedDay(day) }
            }
        }

        payments(state.payments.take(12)) { TextButton(onClick = { showUndoConfirm = true }) { Text("Undo last") } }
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
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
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

private val nextDay = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH)

@Composable
private fun SkippedDayRow(day: LocalDate, position: RowPosition, onRemove: () -> Unit) {
    GroupSurface(position = position, lineStart = 16.dp) {
        Row(modifier = Modifier.padding(start = 16.dp, top = 4.dp, end = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(formatDay(day), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            IconButton(onClick = onRemove) {
                Icon(Icons.Rounded.Close, contentDescription = "Remove ${formatDay(day)}", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
