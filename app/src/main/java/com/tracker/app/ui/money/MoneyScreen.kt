package com.tracker.app.ui.money

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tracker.app.assistant.dayName
import com.tracker.app.data.Expense
import com.tracker.app.data.ExpenseCategory
import com.tracker.app.data.MoneyMath
import com.tracker.app.ui.PlanViewModel
import com.tracker.app.ui.components.ExpenseDialog
import com.tracker.app.ui.components.NumberInputDialog
import com.tracker.app.ui.components.SectionHeader
import com.tracker.app.ui.components.money
import com.tracker.app.ui.today.BudgetBar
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

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    val day = if (isNow) state.today else month.atEndOfMonth().coerceAtMost(state.today)
                    editing = Expense(amount = 0.0, category = ExpenseCategory.OTHER, note = "", epochDay = day.toEpochDay())
                },
                icon = { Icon(Icons.Filled.Add, contentDescription = "Add expense") }, // the text is not read out
                text = { Text("Add expense") }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(month.format(monthFormat), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                    IconButton(onClick = { monthText = month.minusMonths(1).toString() }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month")
                    }
                    IconButton(onClick = { monthText = month.plusMonths(1).toString() }, enabled = !isNow) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month")
                    }
                }
            }
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Spent", style = MaterialTheme.typography.bodyMedium)
                        Text(money(total), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                        if (state.budget > 0) BudgetBar(total, state.budget)
                        if (isNow) state.budgetNote?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                        TextButton(onClick = { editBudget = true }, contentPadding = PaddingValues(0.dp)) {
                            Text(if (state.budget > 0) "Monthly budget: ${money(state.budget)}" else "Set a monthly budget")
                        }
                    }
                }
            }
            if (categories.isNotEmpty()) {
                item { SectionHeader("By category") }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        categories.forEach { c ->
                            Column {
                                Row {
                                    Text(c.category, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                    Text(money(c.amount), style = MaterialTheme.typography.bodyMedium)
                                }
                                // Compared with the largest category, so the bars are easy to rank.
                                LinearProgressIndicator(
                                    progress = { (c.amount / categories.first().amount).toFloat() },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp)
                                        .height(8.dp)
                                )
                            }
                        }
                    }
                }
            }
            item { SectionHeader("Entries") }
            if (items.isEmpty()) item { Text("No spending in this month.", style = MaterialTheme.typography.bodyMedium) }
            itemsIndexed(items) { _, s ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (s.expense != null) Modifier.clickable { editing = s.expense } else Modifier)
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.label, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "${dayName(s.day, state.today).replaceFirstChar(Char::uppercase)} · ${s.category}" +
                                    if (s.expense == null) " (added by the bill)" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(money(s.amount), style = MaterialTheme.typography.titleMedium)
                    }
                }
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
