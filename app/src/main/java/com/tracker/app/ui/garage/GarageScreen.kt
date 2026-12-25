package com.tracker.app.ui.garage

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tracker.app.ui.components.BigNumber
import com.tracker.app.ui.components.ConfirmDialog
import com.tracker.app.ui.components.EitherOrRow
import com.tracker.app.ui.components.GroupSurface
import com.tracker.app.ui.components.Hairline
import com.tracker.app.ui.components.ListScreen
import com.tracker.app.ui.components.NumberInputDialog
import com.tracker.app.ui.components.ValueRow
import com.tracker.app.ui.components.money
import com.tracker.app.ui.components.payments

@Composable
fun GarageScreen(viewModel: GarageViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsState()
    val garage = state.garage
    var showRentEdit by remember { mutableStateOf(false) }
    var showPendingEdit by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }

    ListScreen(title = "Garage rent", onBack = onBack) {
        item(key = "pending") { BigNumber("To pay", money(garage.totalPending)) }
        item(key = "rent") {
            GroupSurface(modifier = Modifier.padding(top = 16.dp)) {
                ValueRow("Monthly rent", money(garage.rent), onClickLabel = "Change", onClick = { showRentEdit = true })
                Hairline(Modifier.padding(start = 16.dp))
                EitherOrRow("This month", yes = "Paid", no = "Not paid", isYes = garage.paid, onChange = viewModel::setPaid)
                Hairline(Modifier.padding(start = 16.dp))
                ValueRow("Earlier months", money(garage.pendingPrevious), onClickLabel = "Change", onClick = { showPendingEdit = true })
                if (garage.pendingPrevious > 0) {
                    TextButton(onClick = { showClearConfirm = true }, modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)) { Text("Mark earlier months as paid") }
                }
            }
        }
        payments(state.payments.take(12))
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
