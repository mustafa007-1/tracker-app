package com.tracker.app.ui.money

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tracker.app.assistant.dayName
import com.tracker.app.data.Expense
import com.tracker.app.data.ExpenseCategory
import com.tracker.app.data.MoneyMath
import com.tracker.app.ui.PlanViewModel
import com.tracker.app.ui.components.ExpenseDialog
import com.tracker.app.ui.components.GroupSurface
import com.tracker.app.ui.components.GroupTitle
import com.tracker.app.ui.components.Hairline
import com.tracker.app.ui.components.ListScreen
import com.tracker.app.ui.components.MonthArrows
import com.tracker.app.ui.components.Note
import com.tracker.app.ui.components.NumberInputDialog
import com.tracker.app.ui.components.RoundAdd
import com.tracker.app.ui.components.RowPosition
import com.tracker.app.ui.components.ThinBar
import com.tracker.app.ui.components.ValueRow
import com.tracker.app.ui.components.money
import com.tracker.app.ui.theme.tabular
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val monthFormat = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)

@Composable
fun MoneyScreen(viewModel: PlanViewModel) {
    val state by viewModel.state.collectAsState()
    var monthText by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }
    var editing by remember { mutableStateOf<Expense?>(null) }
    var editBudget by remember { mutableStateOf(false) }

    val month = YearMonth.parse(monthText)
    val isNow = month == YearMonth.from(state.today)
    val items = MoneyMath.between(state.spending, month.atDay(1), month.atEndOfMonth())
    val total = items.sumOf { it.amount }
    val categories = MoneyMath.byCategory(items)

    ListScreen(
        title = month.format(monthFormat),
        trailing = { MonthArrows({ monthText = month.minusMonths(1).toString() }, { monthText = month.plusMonths(1).toString() }, nextEnabled = !isNow) },
        dock = {
            RoundAdd("Add expense") {
                val day = if (isNow) state.today else month.atEndOfMonth().coerceAtMost(state.today)
                editing = Expense(amount = 0.0, category = ExpenseCategory.OTHER, note = "", epochDay = day.toEpochDay())
            }
        }
    ) {
        item(key = "spent") {
            GroupSurface {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column {
                        Text("Spent", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(money(total), style = MaterialTheme.typography.headlineLarge.tabular(), modifier = Modifier.padding(top = 2.dp))
                    }
                    if (state.budget > 0) ThinBar(total / state.budget, over = total > state.budget)
                    if (isNow) state.budgetNote?.let { Note(it) }
                }
                Hairline(Modifier.padding(start = 16.dp))
                ValueRow(
                    if (state.budget > 0) "Monthly budget" else "Set a monthly budget",
                    if (state.budget > 0) money(state.budget) else null,
                    onClick = { editBudget = true }
                )
            }
        }
        if (categories.isNotEmpty()) {
            item(key = "categories") { GroupTitle("By category") }
            item(key = "bars") {
                GroupSurface {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        categories.forEach { c ->
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row {
                                    Text(c.category, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                    Text(money(c.amount), style = MaterialTheme.typography.titleSmall.tabular())
                                }
                                // Compared with the largest category, so the bars are easy to rank.
                                ThinBar(c.amount / categories.first().amount)
                            }
                        }
                    }
                }
            }
        }
        item(key = "entries") { GroupTitle("Entries") }
        if (items.isEmpty()) {
            item(key = "nothing") {
                GroupSurface { Text("No spending in this month", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(16.dp)) }
            }
        }
        itemsIndexed(items) { i, s ->
            GroupSurface(position = RowPosition(i, items.size), lineStart = 16.dp) {
                ValueRow(
                    s.label,
                    money(s.amount),
                    detail = "${dayName(s.day, state.today).replaceFirstChar(Char::uppercase)} · ${s.category}" +
                        if (s.expense == null) " (added by the bill)" else "",
                    onClickLabel = "Edit",
                    onClick = s.expense?.let { { editing = it } }
                )
            }
        }
    }

    editing?.let { expense ->
        ExpenseDialog(
            initial = expense,
            onDismiss = { editing = null },
            onSave = {
                viewModel.saveExpense(it)
                editing = null
            },
            onDelete = if (expense.id == 0L) null else {
                {
                    viewModel.deleteExpense(expense.id)
                    editing = null
                }
            }
        )
    }
    if (editBudget) {
        NumberInputDialog(
            title = "Monthly budget",
            label = "Amount (0 for none)",
            initial = state.budget,
            onDismiss = { editBudget = false },
            onConfirm = { value, _ ->
                viewModel.setBudget(value)
                editBudget = false
            }
        )
    }
}
