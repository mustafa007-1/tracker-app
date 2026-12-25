package com.tracker.app.ui.rentees

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tracker.app.data.Rentee
import com.tracker.app.ui.components.BigNumber
import com.tracker.app.ui.components.ConfirmDialog
import com.tracker.app.ui.components.EitherOrRow
import com.tracker.app.ui.components.GroupSurface
import com.tracker.app.ui.components.Hairline
import com.tracker.app.ui.components.ListScreen
import com.tracker.app.ui.components.Note
import com.tracker.app.ui.components.RoundAdd
import com.tracker.app.ui.components.ValueRow
import com.tracker.app.ui.components.money
import com.tracker.app.ui.components.payments

@Composable
fun RenteesScreen(viewModel: RenteeViewModel, onBack: () -> Unit) {
    val rentees by viewModel.rentees.collectAsState()
    val payments by viewModel.payments.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }
    var editingRentee by remember { mutableStateOf<Rentee?>(null) }
    var deletingRentee by remember { mutableStateOf<Rentee?>(null) }
    var clearingRentee by remember { mutableStateOf<Rentee?>(null) }

    val totalPending = rentees.sumOf { it.totalPending }
    val collectedThisMonth by viewModel.collectedThisMonth.collectAsState()

    ListScreen(
        title = "Rentees",
        onBack = onBack,
        dock = { RoundAdd("Add rentee") { showAddDialog = true } }
    ) {
        item(key = "pending") { BigNumber("To collect", money(totalPending), "${money(collectedThisMonth)} collected this month") }
        if (rentees.isEmpty()) {
            item(key = "none") {
                GroupSurface(modifier = Modifier.padding(top = 16.dp)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("No rentees yet", style = MaterialTheme.typography.bodyLarge)
                        Note("Tap + to add someone who pays you rent.", Modifier.padding(top = 2.dp))
                    }
                }
            }
        }
        items(rentees, key = { "rentee-${it.id}" }) { rentee ->
            RenteeGroup(
                rentee = rentee,
                onPaid = { viewModel.setPaid(rentee, it) },
                onClearDues = { clearingRentee = rentee },
                onEdit = { editingRentee = rentee },
                onDelete = { deletingRentee = rentee }
            )
        }
        payments(payments.take(10))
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
                viewModel.updateRentee(rentee.id, name, rent, pending)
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
private fun RenteeGroup(rentee: Rentee, onPaid: (Boolean) -> Unit, onClearDues: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    GroupSurface(modifier = Modifier.padding(top = 16.dp)) {
        Row(modifier = Modifier.padding(start = 16.dp, top = 8.dp, end = 4.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(rentee.name, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Note("${money(rentee.monthlyRent)} a month")
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Outlined.Edit, contentDescription = "Edit ${rentee.name}", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.Delete, contentDescription = "Delete ${rentee.name}", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Hairline(Modifier.padding(start = 16.dp))
        EitherOrRow("This month", yes = "Paid", no = "Not paid", isYes = rentee.currentMonthPaid, onChange = onPaid)
        if (rentee.pendingPrevious > 0) {
            Hairline(Modifier.padding(start = 16.dp))
            ValueRow("Earlier months", money(rentee.pendingPrevious), detail = "Tap when it is received", onClickLabel = "Mark as received", onClick = onClearDues)
        }
        if (rentee.totalPending > 0) {
            Hairline(Modifier.padding(start = 16.dp))
            ValueRow("Still to pay", money(rentee.totalPending))
        }
    }
}
