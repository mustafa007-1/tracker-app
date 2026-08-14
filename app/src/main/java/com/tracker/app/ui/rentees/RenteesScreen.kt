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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tracker.app.data.Rentee
import com.tracker.app.ui.components.SummaryStatCard
import com.tracker.app.ui.components.StatusPill
import com.tracker.app.ui.components.formatRupees

@Composable
fun RenteesScreen(viewModel: RenteeViewModel) {
    val rentees by viewModel.rentees.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }
    var editingRentee by remember { mutableStateOf<Rentee?>(null) }

    val totalPending = rentees.sumOf { it.totalPending }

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
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Text("Rentees", style = MaterialTheme.typography.headlineMedium) }
            item {
                SummaryStatCard(
                    title = "Total rent collection pending this month",
                    value = formatRupees(totalPending),
                    valueColor = Color(0xFFC62828)
                )
            }
            if (rentees.isEmpty()) {
                item { Text("Koi rentee add nahi kiya abhi tak. + button dabayein.") }
            } else {
                items(rentees, key = { it.id }) { rentee ->
                    RenteeCard(
                        rentee = rentee,
                        onTogglePaid = { viewModel.togglePaid(rentee) },
                        onEdit = { editingRentee = rentee },
                        onDelete = { viewModel.deleteRentee(rentee) }
                    )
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
}

@Composable
private fun RenteeCard(
    rentee: Rentee,
    onTogglePaid: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(rentee.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit")
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete")
                    }
                }
            }
            Text("Monthly rent: ${formatRupees(rentee.monthlyRent)}")
            Text("Pending previous: ${formatRupees(rentee.pendingPrevious)}")
            Text(
                "Total pending: ${formatRupees(rentee.totalPending)}",
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("This month:")
                StatusPill(
                    paid = rentee.currentMonthPaid,
                    modifier = Modifier.clickable(onClick = onTogglePaid)
                )
            }
        }
    }
}
