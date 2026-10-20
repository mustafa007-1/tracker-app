package com.tracker.app.ui.rentees

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tracker.app.data.Rentee
import com.tracker.app.ui.components.ConfirmDialog
import com.tracker.app.ui.components.PaidGreen
import com.tracker.app.ui.components.PaymentRow
import com.tracker.app.ui.components.SectionHeader
import com.tracker.app.ui.components.StatusPill
import com.tracker.app.ui.components.SummaryStatCard
import com.tracker.app.ui.components.UnpaidRed
import com.tracker.app.ui.components.money

@Composable
fun RenteesScreen(viewModel: RenteeViewModel) {
    val rentees by viewModel.rentees.collectAsState()
    val payments by viewModel.payments.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }
    var editingRentee by remember { mutableStateOf<Rentee?>(null) }
    var deletingRentee by remember { mutableStateOf<Rentee?>(null) }
    var clearingRentee by remember { mutableStateOf<Rentee?>(null) }

    val totalPending = rentees.sumOf { it.totalPending }
    val collectedThisMonth = rentees.filter { it.currentMonthPaid }.sumOf { it.monthlyRent }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Filled.Add, contentDescription = "Add rentee")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Text("Rentees", style = MaterialTheme.typography.headlineMedium) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SummaryStatCard(
                        title = "Total pending",
                        value = money(totalPending),
                        valueColor = if (totalPending > 0) UnpaidRed else PaidGreen,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryStatCard(
                        title = "Collected this month",
                        value = money(collectedThisMonth),
                        valueColor = PaidGreen,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            if (rentees.isEmpty()) {
                item { Text("Koi rentee add nahi kiya abhi tak. + button dabayein.") }
            } else {
                items(rentees, key = { "rentee-${it.id}" }) { rentee ->
                    RenteeCard(
                        rentee = rentee,
                        onTogglePaid = { viewModel.togglePaid(rentee) },
                        onClearDues = { clearingRentee = rentee },
                        onEdit = { editingRentee = rentee },
                        onDelete = { deletingRentee = rentee }
                    )
                }
            }

            if (payments.isNotEmpty()) {
                item { SectionHeader("Recent payments") }
                items(payments.take(10), key = { "payment-${it.id}" }) { payment ->
                    PaymentRow(payment)
                }
            }
        }
    }

    if (showAddDialog) {
        AddEditRenteeDialog(
            existing = null,
            onDismiss = { showAddDialog = false },
            onSave = { name, rent, pending ->
                viewModel.addRentee(name, rent, pending)
                showAddDialog = false
            }
        )
    }

    editingRentee?.let { rentee ->
        AddEditRenteeDialog(
            existing = rentee,
            onDismiss = { editingRentee = null },
            onSave = { name, rent, pending ->
                viewModel.updateRentee(
                    rentee.copy(name = name, monthlyRent = rent, pendingPrevious = pending)
                )
                editingRentee = null
            }
        )
    }

    deletingRentee?.let { rentee ->
        ConfirmDialog(
            title = "Delete ${rentee.name}?",
            message = "This rentee and their pending amounts will be removed. Payment history is kept.",
            confirmLabel = "Delete",
            onDismiss = { deletingRentee = null },
            onConfirm = {
                viewModel.deleteRentee(rentee)
                deletingRentee = null
            }
        )
    }

    clearingRentee?.let { rentee ->
        ConfirmDialog(
            title = "Previous dues received?",
            message = "${rentee.name} paid ${money(rentee.pendingPrevious)} of previous months' rent. " +
                "Pending previous will be set to zero.",
            confirmLabel = "Yes, received",
            onDismiss = { clearingRentee = null },
            onConfirm = {
                viewModel.clearDues(rentee)
                clearingRentee = null
            }
        )
    }
}

@Composable
private fun RenteeCard(
    rentee: Rentee,
    onTogglePaid: () -> Unit,
    onClearDues: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    rentee.name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit")
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete")
                    }
                }
            }
            Text("Monthly rent: ${money(rentee.monthlyRent)}")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Pending previous: ${money(rentee.pendingPrevious)}")
                if (rentee.pendingPrevious > 0) {
                    TextButton(onClick = onClearDues) { Text("Mark received") }
                }
            }
            Text(
                "Total pending: ${money(rentee.totalPending)}",
                fontWeight = FontWeight.Bold,
                color = if (rentee.totalPending > 0) UnpaidRed else PaidGreen
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("This month (tap to change):")
                StatusPill(
                    paid = rentee.currentMonthPaid,
                    modifier = Modifier.clickable(onClick = onTogglePaid)
                )
            }
        }
    }
}
