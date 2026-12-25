package com.tracker.app.ui.today

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tracker.app.ui.PlanState
import com.tracker.app.ui.components.GroupSurface
import com.tracker.app.ui.components.Hairline
import com.tracker.app.ui.components.Note
import com.tracker.app.ui.components.RoundAdd
import com.tracker.app.ui.components.ThinBar
import com.tracker.app.ui.components.ValueRow
import com.tracker.app.ui.components.money

@Composable
internal fun NothingPlanned(modifier: Modifier = Modifier) {
    GroupSurface(modifier) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Nothing planned", style = MaterialTheme.typography.bodyLarge)
            Note("Tap + to add a reminder, or type it in your own words.", Modifier.padding(top = 2.dp))
        }
    }
}

/** Spending first. Bills and rent only show up while something is open. */
@Composable
internal fun MoneyGroup(state: PlanState, onMoney: () -> Unit, onBills: () -> Unit, modifier: Modifier = Modifier) {
    val rent = state.rentees.sumOf { it.totalPending }
    GroupSurface(modifier) {
        Column(modifier = Modifier.clickable(onClickLabel = "Open Money", onClick = onMoney)) {
            ValueRow("Spent this month", money(state.spentThisMonth))
            if (state.budget > 0 || state.budgetNote != null) {
                Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state.budget > 0) ThinBar(state.spentThisMonth / state.budget, over = state.spentThisMonth > state.budget)
                    state.budgetNote?.let { Note(it) }
                }
            }
        }
        if (state.billsPending > 0) {
            Hairline(Modifier.padding(start = 16.dp))
            ValueRow("Bills to pay", money(state.billsPending), detail = "Milk and garage", onClickLabel = "Open bills", onClick = onBills)
        }
        if (rent > 0) {
            Hairline(Modifier.padding(start = 16.dp))
            ValueRow(
                "Rent to collect",
                money(rent),
                detail = "${state.rentees.count { it.totalPending > 0 }} of ${state.rentees.size} rentees",
                onClickLabel = "Open rentees",
                onClick = onBills
            )
        }
    }
}

/** Always within reach of the thumb: say it in your own words, or fill in a reminder. */
@Composable
internal fun RowScope.QuickAdd(onAsk: () -> Unit, onAdd: () -> Unit) {
    Surface(
        onClick = onAsk,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .weight(1f)
            .padding(end = 12.dp)
            .semantics { contentDescription = "Ask the assistant" }
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 52.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Text(
                "“Kal 5 baje dawai yaad dilana”",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
    RoundAdd("Add reminder", onAdd)
}
