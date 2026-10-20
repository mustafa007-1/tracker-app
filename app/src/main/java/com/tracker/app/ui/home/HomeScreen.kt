package com.tracker.app.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.tracker.app.data.MilkSummary
import com.tracker.app.ui.components.PaidGreen
import com.tracker.app.ui.components.SectionHeader
import com.tracker.app.ui.components.SummaryStatCard
import com.tracker.app.ui.components.UnpaidRed
import com.tracker.app.ui.components.formatDay
import com.tracker.app.ui.components.formatLiters
import com.tracker.app.ui.components.formatShortDay
import com.tracker.app.ui.components.money

@Composable
fun HomeScreen(viewModel: HomeViewModel) {
    val state by viewModel.uiState.collectAsState()

    val summary = state.milkSummary
    if (state.loading || summary == null) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Tracker",
                style = MaterialTheme.typography.headlineMedium
            )
        }

        item {
            MilkTodayCard(
                summary = summary,
                onTaken = viewModel::markTodayTaken,
                onSkipped = viewModel::markTodaySkipped
            )
        }

        // ---- Quick summary ----
        item { SectionHeader("Quick Summary") }

        item {
            SummaryStatCard(
                title = "Milk bill pending (carry-forward included)",
                value = money(summary.totalUnpaidAmount),
                valueColor = if (summary.totalUnpaidAmount > 0) UnpaidRed else PaidGreen,
                subtitle = "${formatLiters(summary.unpaidLiters)} since ${formatShortDay(summary.unpaidSince)}"
            )
        }
        item {
            val unpaidCount = state.rentees.count { it.totalPending > 0 }
            SummaryStatCard(
                title = "Total rent pending (all rentees)",
                value = money(state.totalRentPending),
                valueColor = if (state.totalRentPending > 0) UnpaidRed else PaidGreen,
                subtitle = if (state.rentees.isEmpty()) "No rentees added yet"
                else "$unpaidCount of ${state.rentees.size} rentees have dues"
            )
        }
        item {
            val garageClear = state.garage.totalPending <= 0.0
            SummaryStatCard(
                title = "Garage status",
                value = if (garageClear) "Paid ✓" else "Pending: ${money(state.garage.totalPending)}",
                valueColor = if (garageClear) PaidGreen else UnpaidRed
            )
        }
        item {
            val grandTotal = summary.totalUnpaidAmount + state.totalRentPending + state.garage.totalPending
            SummaryStatCard(
                title = "Everything pending",
                value = money(grandTotal),
                valueColor = if (grandTotal > 0) UnpaidRed else PaidGreen
            )
        }
    }
}

@Composable
private fun MilkTodayCard(summary: MilkSummary, onTaken: () -> Unit, onSkipped: () -> Unit) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Aaj doodh laya?",
                style = MaterialTheme.typography.titleLarge
            )

            if (!summary.todayIsMilkDay) {
                Text(
                    text = "Aaj milk day nahi hai.",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(top = 8.dp)
                )
                Text(
                    text = "Agla milk day: ${formatDay(summary.nextMilkDay)}",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 4.dp)
                )
                return@Column
            }

            Text(
                text = if (summary.todayIsSkipped) "Aaj: Skip kiya gaya ✗" else "Aaj: Doodh liya ✓",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ChoiceButton(
                    label = "Haan",
                    icon = Icons.Filled.Check,
                    color = PaidGreen,
                    selected = !summary.todayIsSkipped,
                    onClick = onTaken,
                    modifier = Modifier.weight(1f)
                )
                ChoiceButton(
                    label = "Nahi",
                    icon = Icons.Filled.Close,
                    color = UnpaidRed,
                    selected = summary.todayIsSkipped,
                    onClick = onSkipped,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/** Filled when selected, outlined otherwise, so today's answer is visible at a glance. */
@Composable
private fun ChoiceButton(
    label: String,
    icon: ImageVector,
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val content: @Composable () -> Unit = {
        Icon(icon, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
    if (selected) {
        Button(
            onClick = onClick,
            modifier = modifier.height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = color)
        ) { content() }
    } else {
        OutlinedButton(
            onClick = onClick,
            modifier = modifier.height(56.dp),
            border = BorderStroke(1.dp, color),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = color)
        ) { content() }
    }
}
