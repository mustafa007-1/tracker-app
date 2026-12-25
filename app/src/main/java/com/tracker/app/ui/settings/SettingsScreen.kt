package com.tracker.app.ui.settings

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.tracker.app.BuildConfig
import com.tracker.app.data.DEFAULT_CURRENCY
import com.tracker.app.ui.components.ConfirmDialog
import com.tracker.app.ui.components.NumberInputDialog
import com.tracker.app.ui.components.SectionHeader
import com.tracker.app.ui.components.formatDay
import com.tracker.app.ui.components.formatLiters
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
fun SettingsScreen(viewModel: SettingsViewModel) {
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

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Text("Settings", style = MaterialTheme.typography.headlineMedium) }

            item { SectionHeader("Milk") }
            item {
                SettingRow(
                    title = "Milk price per liter",
                    value = money(milk?.plan?.pricePerLiter ?: 0.0),
                    onClick = { dialog = EditDialog.PRICE }
                )
            }
            item {
                SettingRow(
                    title = "Liters per visit",
                    value = formatLiters(milk?.plan?.litersPerVisit ?: 0.0),
                    onClick = { dialog = EditDialog.LITERS }
                )
            }
            item {
                SettingRow(
                    title = "Schedule start day (every other day from here)",
                    value = milk?.anchorDay?.let(::formatDay) ?: "",
                    onClick = { dialog = EditDialog.START_DATE }
                )
            }

            item { SectionHeader("Reminder") }
            item {
                SwitchRow(
                    title = "Daily milk reminder",
                    subtitle = "Notification with Haan / Nahi buttons",
                    checked = reminder.enabled,
                    onCheckedChange = { viewModel.setNotifEnabled(context, it) }
                )
            }
            item {
                SettingRow(
                    title = "Reminder time",
                    value = LocalTime.of(reminder.hour, reminder.minute).format(timeFormatter),
                    onClick = { dialog = EditDialog.TIME }
                )
            }
            item {
                SwitchRow(
                    title = "Only on milk days",
                    subtitle = "Skip the reminder on days without milk",
                    checked = reminder.milkDaysOnly,
                    onCheckedChange = viewModel::setNotifMilkDaysOnly
                )
            }
            item {
                OutlinedButton(
                    onClick = {
                        context.startActivity(
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                                .setData(Uri.fromParts("package", context.packageName, null))
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Open app settings (battery / notifications)") }
            }

            item { SectionHeader("Assistant") }
            item {
                SwitchRow(
                    title = "Online AI",
                    subtitle = if (ai.ready) "On: ${ai.provider.label}, ${ai.model}. Turn off to delete the key."
                    else "Off: the assistant works offline. Needs your own API key.",
                    checked = ai.ready,
                    onCheckedChange = { if (it) dialog = EditDialog.AI else viewModel.turnAiOff() }
                )
            }

            item { SectionHeader("Garage & display") }
            item {
                SettingRow(
                    title = "Garage monthly rent",
                    value = money(state.garage.rent),
                    onClick = { dialog = EditDialog.GARAGE }
                )
            }
            item {
                SettingRow(
                    title = "Currency symbol",
                    value = state.currency,
                    onClick = { dialog = EditDialog.CURRENCY }
                )
            }

            item { SectionHeader("Backup") }
            item {
                Text(
                    "Data sirf is phone par store hota hai. Phone badalne se pehle backup file save karein.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = { exportLauncher.launch("tracker-backup-${LocalDate.now()}.json") },
                        modifier = Modifier.weight(1f)
                    ) { Text("Export backup") }
                    OutlinedButton(
                        onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Restore") }
                }
            }

            item {
                Text(
                    "Tracker v${BuildConfig.VERSION_NAME} · © 2026 Mustafa",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 16.dp)
                )
            }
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
                    OutlinedButton(onClick = { dialog = null }) { Text("Cancel") }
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
                    OutlinedButton(onClick = { dialog = null }) { Text("Cancel") }
                }
            ) {
                Column {
                    Text(
                        "Pick any day milk was (or will be) taken. Milk days repeat every 2 days from it.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
                    )
                    DatePicker(state = dateState)
                }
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
                OutlinedButton(onClick = { viewModel.answerStartDayQuestion(false) }) { Text("Mark as skipped") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingRow(title: String, value: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(value, style = MaterialTheme.typography.titleLarge)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwitchRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = { onCheckedChange(!checked) }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp)
            ) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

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
                OutlinedTextField(
                    value = input,
                    onValueChange = { if (it.length <= 6) input = it },
                    label = { Text("Symbol") },
                    singleLine = true,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(input) }, enabled = input.isNotBlank()) { Text("Save") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
