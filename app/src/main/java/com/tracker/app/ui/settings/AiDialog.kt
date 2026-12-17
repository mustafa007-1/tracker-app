package com.tracker.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.tracker.app.assistant.AiProvider
import com.tracker.app.assistant.AiSettings
import com.tracker.app.ui.components.ChipRow

/** Connects the assistant to an AI model with the user's own key. [onSave] gets null if the key stays the same. */
@Composable
fun AiDialog(current: AiSettings, onDismiss: () -> Unit, onSave: (AiSettings, newKey: String?) -> Unit) {
    var provider by remember { mutableStateOf(current.provider) }
    var baseUrl by remember { mutableStateOf(current.baseUrl) }
    var model by remember { mutableStateOf(current.model) }
    var key by remember { mutableStateOf("") }
    val sameService = baseUrl.trim() == current.baseUrl
    val urlValid = baseUrl.trim().startsWith("https://")
    val hasKey = key.isNotBlank() || (current.hasKey && sameService)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Online AI") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ChipRow("Service", AiProvider.entries, provider, { it.label }) {
                    provider = it
                    baseUrl = it.baseUrl
                    model = it.model
                }
                OutlinedTextField(
                    value = key,
                    onValueChange = { key = it },
                    label = { Text(if (current.hasKey && sameService) "API key (saved, type to change)" else "API key") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text("Model") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(autoCorrect = false),
                    modifier = Modifier.fillMaxWidth()
                )
                if (provider == AiProvider.CUSTOM) {
                    OutlinedTextField(
                        value = baseUrl,
                        onValueChange = { baseUrl = it },
                        label = { Text("Address (OpenAI format)") },
                        placeholder = { Text("https://…/v1") },
                        isError = baseUrl.isNotEmpty() && !urlValid,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Text(
                    "When the app does not understand you, it sends this service: your sentence, your plans for the next 14 days, " +
                        "this month's spending by category, your budget and the milk bill. " +
                        "It never sends names of rentees or single expenses." +
                        if (provider == AiProvider.GEMINI) " With a free Gemini key, Google may use this to improve its products." else "",
                    style = MaterialTheme.typography.bodySmall
                )
                Text("The key is stored encrypted on this phone and is not part of backups.", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(
                enabled = hasKey && urlValid && model.isNotBlank(),
                onClick = {
                    onSave(
                        AiSettings(enabled = true, provider = provider, baseUrl = baseUrl.trim(), model = model.trim()),
                        key.trim().ifEmpty { null }
                    )
                }
            ) { Text("Turn on") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
