package com.tracker.app.ui.milk

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tracker.app.ui.components.SectionHeader
import com.tracker.app.ui.components.SummaryStatCard
import com.tracker.app.ui.components.formatLiters
import com.tracker.app.ui.components.formatRupees
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MilkScreen(viewModel: MilkViewModel) {
    val state by viewModel.uiState.collectAsState()
    var showDatePicker by remember { mutableStateOf(false) }
    var showPriceEdit by remember { mutableStateOf(false) }
    var priceInput by remember { mutableStateOf("") }

    LaunchedEffect(state.pricePerLiter) {
        priceInput = state.pricePerLiter.toString()
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { showDatePicker = true }) {
                Text("+")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Text("Milk Tracker", style = MaterialTheme.typography.headlineMedium) }

            item {
                SummaryStatCard(
                    title = "This month: liters consumed",
                    value = formatLiters(state.summary?.thisMonthLiters ?: 0.0)
                )
            }
            item {
                SummaryStatCard(
                    title = "This month: amount payable",
                    value = formatRupees(state.summary?.thisMonthAmount ?: 0.0)
                )
            }
            item {
                SummaryStatCard(
                    title = "Total unpaid (carry-forward included)",
                    value = formatRupees(state.summary?.totalUnpaidAmount ?: 0.0),
                    valueColor = Color(0xFFC62828)
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = { viewModel.markAsPaid() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Mark as Paid")
                    }
                    OutlinedButton(
                        onClick = { showPriceEdit = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Price: ${formatRupees(state.pricePerLiter)}/L")
                    }
                }
            }

            item { SectionHeader("Skipped Days (this month)") }

            val skipped = state.summary?.thisMonthSkippedDays ?: emptyList()
            if (skipped.isEmpty()) {
                item {
                    Text(
                        "Koi skipped day nahi hai is mahine.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                items(skipped) { day ->
                    SkippedDayRow(day = day, onRemove = { viewModel.removeSkippedDay(day) })
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                Button(onClick = {
                    val millis = datePickerState.selectedDateMillis
                    if (millis != null) {
                        val day = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        viewModel.addSkippedDay(day)
                    }
                    showDatePicker = false
                }) { Text("Add as Skipped") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showPriceEdit) {
        AlertDialog(
            onDismissRequest = { showPriceEdit = false },
            title = { Text("Price per liter") },
            text = {
                OutlinedTextField(
                    value = priceInput,
                    onValueChange = { priceInput = it },
                    label = { Text("₹ per liter") }
                )
            },
            confirmButton = {
                Button(onClick = {
                    val value = priceInput.toDoubleOrNull()
                    if (value != null && value >= 0) {
                        viewModel.setPricePerLiter(value)
                    }
                    showPriceEdit = false
                }) { Text("Save") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showPriceEdit = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SkippedDayRow(day: LocalDate, onRemove: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = day.format(DateTimeFormatter.ofPattern("dd MMM yyyy, EEE")),
                fontWeight = FontWeight.Medium
            )
            IconButton(onClick = onRemove) {
                Icon(Icons.Filled.Delete, contentDescription = "Remove")
            }
        }
    }
}
