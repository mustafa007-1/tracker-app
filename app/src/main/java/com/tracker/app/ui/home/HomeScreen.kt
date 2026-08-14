package com.tracker.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Check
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
import androidx.compose.ui.unit.dp
import com.tracker.app.ui.components.SectionHeader
import com.tracker.app.ui.components.SummaryStatCard
import com.tracker.app.ui.components.formatRupees

@Composable
fun HomeScreen(viewModel: HomeViewModel) {
    val state by viewModel.uiState.collectAsState()

    if (state.loading) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    val summary = state.milkSummary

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

        // ---- Big milk question button ----
        item {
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
                    if (summary != null) {
                        Text(
                            text = when {
                                summary.todayIsSkipped -> "Aaj: Skip kiya gaya"
                                summary.todayIsMilkDay -> "Aaj milk day hai"
                                else -> "Aaj milk day nahi hai"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                        )
                    } else {
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = { viewModel.markTodayTaken() },
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
                        ) {
                            Icon(Icons.Filled.Check, contentDescription = null)
                            Spacer(modifier = Modifier.padding(4.dp))
                            Text("Haan", style = MaterialTheme.typography.labelLarge)
                        }
                        Button(
                            onClick = { viewModel.markTodaySkipped() },
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828))
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = null)
                            Spacer(modifier = Modifier.padding(4.dp))
                            Text("Nahi", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // ---- Quick summary ----
        item { SectionHeader("Quick Summary") }

        item {
            SummaryStatCard(
                title = "Milk bill pending (total, carry-forward included)",
                value = formatRupees(summary?.totalUnpaidAmount ?: 0.0),
                valueColor = Color(0xFFC62828)
            )
        }
        item {
            SummaryStatCard(
                title = "Total rent pending (all rentees)",
                value = formatRupees(state.totalRentPending),
                valueColor = Color(0xFFC62828)
            )
        }
        item {
            SummaryStatCard(
                title = "Garage status",
                value = if (state.garagePaid && state.garagePendingPrevious == 0.0)
                    "Paid ✓"
                else
                    "Pending: ${formatRupees(state.garageTotalPending)}",
                valueColor = if (state.garagePaid && state.garagePendingPrevious == 0.0)
                    Color(0xFF2E7D32) else Color(0xFFC62828)
            )
        }
    }
}
