package com.tracker.app.ui.settings

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.tracker.app.BuildConfig
import com.tracker.app.data.DEFAULT_CURRENCY
import com.tracker.app.ui.components.ConfirmDialog
import com.tracker.app.ui.components.GroupSurface
import com.tracker.app.ui.components.GroupTitle
import com.tracker.app.ui.components.Hairline
import com.tracker.app.ui.components.ListScreen
import com.tracker.app.ui.components.Note
import com.tracker.app.ui.components.NumberInputDialog
import com.tracker.app.ui.components.QuietField
import com.tracker.app.ui.components.SwitchLine
import com.tracker.app.ui.components.ValueRow
import com.tracker.app.ui.components.formatDay
import com.tracker.app.ui.components.formatLiters
import com.tracker.app.ui.components.formatShortDay
import com.tracker.app.ui.components.money
import com.tracker.app.ui.milk.alsoUnpaidOption
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class EditDialog { PRICE, LITERS, GARAGE, TIME, START_DATE, CURRENCY, RESTORE, AI }

private val timeFormatter = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: SettingsViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsState()
    val message by viewModel.message.collectAsState()
    val ai by viewModel.ai.collectAsState()
    val startDayQuestion by viewModel.startDayQuestion.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var dialog by remember { mutableStateOf<EditDialog?>(null) }
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> uri?.let { viewModel.exportBackup(context.contentResolver, it) } }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingRestoreUri = uri
            dialog = EditDialog.RESTORE
        }
    }

    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.messageShown()
        }
    }

    val milk = state.milk
    val reminder = state.reminder

    ListScreen(title = "Settings", onBack = onBack, snackbar = snackbarHostState) {
        item(key = "milk") {
            Column {
                GroupTitle("Milk")
                GroupSurface {
                    ValueRow("Price per liter", money(milk?.plan?.pricePerLiter ?: 0.0), onClickLabel = "Change", onClick = { dialog = EditDialog.PRICE })
                    Line()
                    ValueRow("Liters each time", formatLiters(milk?.plan?.litersPerVisit ?: 0.0), onClickLabel = "Change", onClick = { dialog = EditDialog.LITERS })
                    Line()
                    ValueRow(
                        "First milk day",
                        milk?.anchorDay?.let(::formatShortDay) ?: "",
                        detail = "Then every second day",
                        onClickLabel = "Change",
                        onClick = { dialog = EditDialog.START_DATE }
                    )
                }
            }
        }
        item(key = "reminder") {
            Column {
                GroupTitle("Milk reminder")
                GroupSurface {
                    SwitchLine("Daily reminder", "A notification with Haan and Nahi", reminder.enabled) { viewModel.setNotifEnabled(context, it) }
                    Line()
                    ValueRow("Time", LocalTime.of(reminder.hour, reminder.minute).format(timeFormatter), onClickLabel = "Change", onClick = { dialog = EditDialog.TIME })
                    Line()
                    SwitchLine("Only on milk days", "No reminder on the days between", reminder.milkDaysOnly, viewModel::setNotifMilkDaysOnly)
                }
            }
        }
        item(key = "assistant") {
            Column {
                GroupTitle("Assistant")
                GroupSurface {
                    SwitchLine(
                        "Online AI",
                        if (ai.ready) "On: ${ai.provider.label}, ${ai.model}. Turn off to delete the key."
                        else "Off: the assistant works offline. Needs your own API key.",
                        ai.ready
                    ) { if (it) dialog = EditDialog.AI else viewModel.turnAiOff() }
                }
            }
        }
        item(key = "general") {
            Column {
                GroupTitle("General")
                GroupSurface {
                    ValueRow("Currency symbol", state.currency.trim(), onClickLabel = "Change", onClick = { dialog = EditDialog.CURRENCY })
                    Line()
                    ValueRow("Garage monthly rent", money(state.garage.rent), onClickLabel = "Change", onClick = { dialog = EditDialog.GARAGE })
                    Line()
                    ValueRow(
                        "Phone settings",
                        detail = "Notifications and battery, if reminders come late",
                        onClick = {
                            context.startActivity(
                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                                    .setData(Uri.fromParts("package", context.packageName, null))
                            )
                        }
                    )
                }
            }
        }
        item(key = "backup") {
            Column {
                GroupTitle("Backup")
                GroupSurface {
                    ValueRow("Export backup", onClick = { exportLauncher.launch("tracker-backup-${LocalDate.now()}.json") })
                    Line()
                    ValueRow("Restore", onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) })
                }
                Note(
                    "Your data is only on this phone. Save a backup before you change phones.",
                    Modifier.padding(start = 16.dp, top = 8.dp, end = 16.dp)
                )
            }
        }
        item(key = "version") {
            Note("Tracker v${BuildConfig.VERSION_NAME} · © 2026 Mustafa", Modifier.padding(start = 16.dp, top = 24.dp))
        }
    }

    when (dialog) {
        EditDialog.PRICE -> NumberInputDialog(
            title = "Milk price per liter",
            label = "Price (${state.currency})",
            initial = milk?.plan?.pricePerLiter ?: 0.0,
            option = alsoUnpaidOption(state.milkSummary),
            onDismiss = { dialog = null },
            onConfirm = { value, alsoUnpaid ->
                viewModel.setMilkPrice(value, alsoUnpaid)
                dialog = null
            }
        )

        EditDialog.LITERS -> NumberInputDialog(
            title = "Liters per visit",
            label = "Liters",
            initial = milk?.plan?.litersPerVisit ?: 0.0,
            option = alsoUnpaidOption(state.milkSummary),
            onDismiss = { dialog = null },
            onConfirm = { value, alsoUnpaid ->
                viewModel.setLitersPerVisit(value, alsoUnpaid)
                dialog = null
            }
        )

        EditDialog.GARAGE -> NumberInputDialog(
            title = "Garage monthly rent",
            label = "Rent (${state.currency})",
            initial = state.garage.rent,
            onDismiss = { dialog = null },
            onConfirm = { value, _ ->
                viewModel.setGarageRent(value)
                dialog = null
            }
        )

        EditDialog.TIME -> {
            val timeState = rememberTimePickerState(
                initialHour = reminder.hour,
                initialMinute = reminder.minute,
                is24Hour = false
            )
            AlertDialog(
                onDismissRequest = { dialog = null },
                title = { Text("Reminder time") },
                text = { TimePicker(state = timeState) },
                confirmButton = {
                    Button(onClick = {
                        viewModel.setNotifTime(context, timeState.hour, timeState.minute)
                        dialog = null
                    }) { Text("Save") }
                },
                dismissButton = {
                    TextButton(onClick = { dialog = null }) { Text("Cancel") }
                }
            )
        }

        EditDialog.START_DATE -> {
            val initialMillis = milk?.anchorDay?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli()
            val dateState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
            DatePickerDialog(
                onDismissRequest = { dialog = null },
                confirmButton = {
                    Button(
                        onClick = {
                            dateState.selectedDateMillis?.let { millis ->
                                // DatePicker reports the selected day as UTC midnight.
                                viewModel.changeMilkStartDate(
                                    Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                                )
                            }
                            dialog = null
                        },
                        enabled = dateState.selectedDateMillis != null
                    ) { Text("Save") }
                },
                dismissButton = {
                    TextButton(onClick = { dialog = null }) { Text("Cancel") }
                }
            ) {
                // As the title of the calendar, it leaves room for the buttons.
                DatePicker(
                    state = dateState,
                    title = {
                        Text(
                            "Pick a day with milk. Milk days repeat every 2 days from it.",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(start = 24.dp, top = 16.dp, end = 24.dp)
                        )
                    }
                )
            }
        }

        EditDialog.CURRENCY -> CurrencyDialog(
            current = state.currency,
            onDismiss = { dialog = null },
            onConfirm = {
                viewModel.setCurrency(it)
                dialog = null
            }
        )

        EditDialog.RESTORE -> ConfirmDialog(
            title = "Restore backup?",
            message = "All current data on this phone will be replaced with the backup's data.",
            confirmLabel = "Restore",
            onDismiss = {
                pendingRestoreUri = null
                dialog = null
            },
            onConfirm = {
                pendingRestoreUri?.let { viewModel.importBackup(context, it) }
                pendingRestoreUri = null
                dialog = null
            }
        )

        EditDialog.AI -> AiDialog(
            current = ai,
            onDismiss = { dialog = null },
            onSave = { settings, key ->
                viewModel.setAi(settings, key)
                dialog = null
            }
        )

        null -> Unit
    }

    startDayQuestion?.let { question ->
        AlertDialog(
            onDismissRequest = { viewModel.answerStartDayQuestion(null) },
            title = { Text("Keep the earlier milk?") },
            text = {
                Text(
                    "Before ${formatDay(question.day)} there is unpaid milk: " +
                        "${formatLiters(question.earlier.liters)}, ${money(question.earlier.amount)}. " +
                        "Keep it on the bill, or mark those days as skipped?"
                )
            },
            confirmButton = {
                Button(onClick = { viewModel.answerStartDayQuestion(true) }) { Text("Keep on bill") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.answerStartDayQuestion(false) }) { Text("Mark as skipped") }
            }
        )
    }
}

@Composable
private fun Line() = Hairline(Modifier.padding(start = 16.dp))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CurrencyDialog(current: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var input by remember { mutableStateOf(current) }
    val presets = listOf(DEFAULT_CURRENCY, "PKR ", "₹", "$")
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Currency symbol") },
        text = {
            Column {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = input == preset,
                            onClick = { input = preset },
                            label = { Text(preset.trim()) }
                        )
                    }
                }
                QuietField(
                    value = input,
                    onValueChange = { if (it.length <= 6) input = it },
                    label = "Symbol",
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(input) }, enabled = input.isNotBlank()) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
