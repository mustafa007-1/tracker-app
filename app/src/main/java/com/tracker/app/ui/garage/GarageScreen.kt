package com.tracker.app.ui.garage

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.tracker.app.ui.components.ConfirmDialog
import com.tracker.app.ui.components.NumberInputDialog
import com.tracker.app.ui.components.PaidGreen
import com.tracker.app.ui.components.PaymentRow
import com.tracker.app.ui.components.SectionHeader
import com.tracker.app.ui.components.SummaryStatCard
import com.tracker.app.ui.components.UnpaidRed
import com.tracker.app.ui.components.money

@Composable
fun GarageScreen(viewModel: GarageViewModel) {
    val state by viewModel.uiState.collectAsState()
    val garage = state.garage
    var showRentEdit by remember { mutableStateOf(false) }
    var showPendingEdit by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Text("Garage Rent", style = MaterialTheme.typography.headlineMedium) }

        item {
            SummaryStatCard(
                title = "Garage monthly rent",
                value = money(garage.rent)
            )
        }

        item {
            OutlinedButton(onClick = { showRentEdit = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Edit Monthly Rent")
            }
        }

        item {
            // Big status toggle
            val statusColor = if (garage.paid) PaidGreen else UnpaidRed
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = statusColor)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (garage.paid) "PAID" else "NOT PAID",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    Text(
                        text = "Current month status",
                        color = Color.White,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    Button(
                        onClick = { viewModel.setPaid(!garage.paid) },
                        modifier = Modifier.height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White)
                    ) {
                        Text(
                            if (garage.paid) "Mark as Not Paid" else "Mark as Paid",
                            color = statusColor
                        )
                    }
                }
            }
        }

        item {
            SummaryStatCard(
                title = "Pending previous months",
                value = money(garage.pendingPrevious)
            )
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(onClick = { showPendingEdit = true }, modifier = Modifier.weight(1f)) {
                    Text("Edit")
                }
                Button(
                    onClick = { showClearConfirm = true },
                    enabled = garage.pendingPrevious > 0,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Dues paid")
                }
            }
        }

        item {
            SummaryStatCard(
                title = "Total pending for garage",
                value = money(garage.totalPending),
                valueColor = if (garage.totalPending > 0) UnpaidRed else PaidGreen
            )
        }

        if (state.payments.isNotEmpty()) {
            item { SectionHeader("Payment history") }
            items(state.payments.take(12), key = { "payment-${it.id}" }) { payment ->
                PaymentRow(payment)
            }
        }
    }

    if (showRentEdit) {
        NumberInputDialog(
            title = "Garage monthly rent",
            label = "Rent per month",
            initial = garage.rent,
            onDismiss = { showRentEdit = false },
            onConfirm = { value, _ ->
                viewModel.setRent(value)
                showRentEdit = false
            }
        )
    }

    if (showPendingEdit) {
        NumberInputDialog(
            title = "Pending previous months",
            label = "Amount",
            initial = garage.pendingPrevious,
            onDismiss = { showPendingEdit = false },
            onConfirm = { value, _ ->
                viewModel.setPendingPrevious(value)
                showPendingEdit = false
            }
        )
    }

    if (showClearConfirm) {
        ConfirmDialog(
            title = "Previous dues paid?",
            message = "${money(garage.pendingPrevious)} of previous months' garage rent will be recorded " +
                "as paid and pending previous set to zero.",
            confirmLabel = "Yes, paid",
            onDismiss = { showClearConfirm = false },
            onConfirm = {
                viewModel.clearDues()
                showClearConfirm = false
            }
        )
    }
}
