package com.tracker.app.ui.more

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Warehouse
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tracker.app.ui.PlanViewModel
import com.tracker.app.ui.components.GroupSurface
import com.tracker.app.ui.components.Hairline
import com.tracker.app.ui.components.ListScreen
import com.tracker.app.ui.components.TextStart
import com.tracker.app.ui.components.ValueRow
import com.tracker.app.ui.components.money

@Composable
fun MoreScreen(viewModel: PlanViewModel, onOpen: (route: String) -> Unit) {
    val state by viewModel.state.collectAsState()
    ListScreen(title = "More") {
        item(key = "bills") {
            GroupSurface {
                ValueRow("Milk", detail = "${money(state.milk?.totalUnpaidAmount ?: 0.0)} unpaid", icon = Icons.Outlined.WaterDrop) { onOpen("milk") }
                Hairline(Modifier.padding(start = TextStart))
                ValueRow("Rentees", detail = "${money(state.rentees.sumOf { it.totalPending })} to collect", icon = Icons.Outlined.People) { onOpen("rentees") }
                Hairline(Modifier.padding(start = TextStart))
                ValueRow("Garage rent", detail = "${money(state.garage.totalPending)} to pay", icon = Icons.Outlined.Warehouse) { onOpen("garage") }
            }
        }
        item(key = "settings") {
            GroupSurface(modifier = Modifier.padding(top = 16.dp)) {
                ValueRow("Settings", detail = "Reminders, AI, currency, backup", icon = Icons.Outlined.Settings) { onOpen("settings") }
            }
        }
    }
}
