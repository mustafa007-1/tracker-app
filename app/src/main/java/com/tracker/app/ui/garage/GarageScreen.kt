package com.tracker.app.ui.garage

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.tracker.app.ui.components.SummaryStatCard
import com.tracker.app.ui.components.formatRupees

@Composable
fun GarageScreen(viewModel: GarageViewModel) {
    val state by viewModel.uiState.collectAsState()
    var showRentEdit by remember { mutableStateOf(false) }
    var showPendingEdit by remember { mutableStateOf(false) }
    var rentInput by remember { mutableStateOf("") }
    var pendingInput by remember { mutableStateOf("") }

    LaunchedEffect(state.rent) { rentInput = state.rent.toString() }
    LaunchedEffect(state.pendingPrevious) { pendingInput = state.pendingPrevious.toString() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Text("Garage Rent", style = MaterialTheme.typography.headlineMedium) }

        item {
            SummaryStatCard(
                title = "Garage monthly rent",
                value = formatRupees(state.rent)
            )
        }

        item {
            OutlinedButton(onClick = { showRentEdit = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Edit Monthly Rent")
            }
        }

        item {
            // Big status toggle
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (state.paid) Color(0xFF2E7D32) else Color(0xFFC62828)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (state.paid) "PAID" else "NOT PAID",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    Text(
                        text = "Current month status",
                        color = Color.White,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    Button(
                        onClick = { viewModel.togglePaid() },
                        modifier = Modifier.height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White)
                    ) {
                        Text(
                            if (state.paid) "Mark as Not Paid" else "Mark as Paid",
                            color = if (state.paid) Color(0xFF2E7D32) else Color(0xFFC62828)
                        )
                    }
                }
            }
        }

        item {
            SummaryStatCard(
                title = "Pending previous months",
                value = formatRupees(state.pendingPrevious)
            )
        }
        item {
            OutlinedButton(onClick = { showPendingEdit = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Edit Pending Previous")
            }
        }

        item {
            SummaryStatCard(
                title = "Total pending for garage",
                value = formatRupees(state.totalPending),
                valueColor = Color(0xFFC62828)
            )
        }
    }

    if (showRentEdit) {
        AlertDialog(
            onDismissRequest = { showRentEdit = false },
            title = { Text("Garage monthly rent") },
            text = {
                OutlinedTextField(
                    value = rentInput,
                    onValueChange = { rentInput = it },
                    label = { Text("₹ per month") }
                )
            },
            confirmButton = {
                Button(onClick = {
                    rentInput.toDoubleOrNull()?.let { viewModel.setRent(it) }
                    showRentEdit = false
                }) { Text("Save") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showRentEdit = false }) { Text("Cancel") }
            }
        )
    }

    if (showPendingEdit) {
        AlertDialog(
            onDismissRequest = { showPendingEdit = false },
            title = { Text("Pending previous months") },
            text = {
                OutlinedTextField(
                    value = pendingInput,
                    onValueChange = { pendingInput = it },
                    label = { Text("₹ amount") }
                )
            },
            confirmButton = {
                Button(onClick = {
                    pendingInput.toDoubleOrNull()?.let { viewModel.setPendingPrevious(it) }
                    showPendingEdit = false
                }) { Text("Save") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showPendingEdit = false }) { Text("Cancel") }
            }
        )
    }
}
