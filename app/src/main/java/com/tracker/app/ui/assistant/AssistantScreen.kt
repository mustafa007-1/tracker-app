package com.tracker.app.ui.assistant

import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.tracker.app.assistant.ExpenseProposal
import com.tracker.app.assistant.Proposal
import com.tracker.app.assistant.ReminderProposal
import com.tracker.app.assistant.SkipMilkProposal
import com.tracker.app.assistant.clockText
import com.tracker.app.assistant.dayName
import com.tracker.app.data.Repeat
import com.tracker.app.ui.components.ExpenseDialog
import com.tracker.app.ui.components.GroupSurface
import com.tracker.app.ui.components.Hairline
import com.tracker.app.ui.components.ReminderDialog
import com.tracker.app.ui.components.RowIcon
import com.tracker.app.ui.components.TextStart
import com.tracker.app.ui.components.durationText
import com.tracker.app.ui.components.formatDay
import com.tracker.app.ui.components.money
import java.time.LocalDate

private val suggestions = listOf("What's on today?", "Is hafte ka plan", "How much did I spend this month?", "Am I free tomorrow?", "Doodh ka hisab")

private data class Editing(val messageId: Int, val index: Int, val proposal: Proposal)

@Composable
fun AssistantScreen(viewModel: AssistantViewModel) {
    val chat by viewModel.chat.collectAsState()
    val ai by viewModel.ai.collectAsState()
    val context = LocalContext.current
    var input by rememberSaveable { mutableStateOf("") }
    var editing by remember { mutableStateOf<Editing?>(null) }
    val list = rememberLazyListState()

    LaunchedEffect(chat.messages.size, chat.thinking) { list.animateScrollToItem(chat.messages.size) }

    fun send(text: String) {
        viewModel.send(text)
        input = ""
    }

    // The phone's own speech input. It writes into the text field, so mistakes can be corrected.
    val speech = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { input = it }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp)) {
            Text("Assistant", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.semantics { heading() })
            Text(
                if (ai.ready) "Works on this phone. Asks ${ai.provider.label} only if it does not understand you." else "Works offline, on this phone.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        LazyColumn(
            state = list,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(chat.messages, key = { it.id }) { message ->
                Bubble(message)
                message.cards.forEachIndexed { index, card ->
                    ProposalView(
                        card,
                        onSave = { viewModel.save(message.id, index) },
                        onEdit = { editing = Editing(message.id, index, card.proposal) },
                        onDismiss = { viewModel.dismiss(message.id, index) }
                    )
                }
                if (message.askAi != null && message.cards.none { it.status == CardStatus.SAVED }) {
                    TextButton(onClick = { viewModel.askAi(message) }) { Text("Not what I meant, ask ${ai.provider.label}") }
                }
            }
            item { if (chat.thinking) LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
        }
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            suggestions.forEach {
                SuggestionChip(
                    onClick = { send(it) },
                    label = { Text(it, style = MaterialTheme.typography.bodyMedium) },
                    shape = CircleShape,
                    colors = SuggestionChipDefaults.suggestionChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        labelColor = MaterialTheme.colorScheme.onSurface
                    ),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Type here") },
                singleLine = true,
                shape = CircleShape,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                trailingIcon = {
                    IconButton(onClick = {
                        try {
                            speech.launch(
                                Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            )
                        } catch (e: ActivityNotFoundException) {
                            Toast.makeText(context, "This phone has no speech input", Toast.LENGTH_SHORT).show()
                        }
                    }) { Icon(Icons.Rounded.Mic, contentDescription = "Speak", tint = MaterialTheme.colorScheme.primary) }
                },
                // An English keyboard turns "shaam 5 baje dawai" into "Shawn 5 bake Dawson". Older keyboards only
                // respect autoCorrect = false in a field with a single line.
                keyboardOptions = KeyboardOptions(autoCorrect = false, capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { send(input) }),
                modifier = Modifier.weight(1f)
            )
            FilledIconButton(onClick = { send(input) }, enabled = input.isNotBlank() && !chat.thinking, modifier = Modifier.size(52.dp)) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
            }
        }
    }

    editing?.let { e ->
        when (val p = e.proposal) {
            is ReminderProposal -> ReminderDialog(
                initial = p.toReminder(),
                onDismiss = { editing = null },
                onSave = {
                    viewModel.replace(e.messageId, e.index, ReminderProposal(it.title, it.startDay, it.minuteOfDay, it.durationMinutes, it.repeat))
                    viewModel.save(e.messageId, e.index)
                    editing = null
                }
            )
            is ExpenseProposal -> ExpenseDialog(
                initial = p.toExpense(),
                onDismiss = { editing = null },
                onSave = {
                    viewModel.replace(e.messageId, e.index, ExpenseProposal(it.amount, it.category, it.note, LocalDate.ofEpochDay(it.epochDay)))
                    viewModel.save(e.messageId, e.index)
                    editing = null
                }
            )
            is SkipMilkProposal -> Unit
        }
    }
}

@Composable
private fun Bubble(message: ChatMessage) {
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (message.fromUser) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Surface(
            color = if (message.fromUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
            // The corner next to the speaker is sharper, like in every chat.
            shape = RoundedCornerShape(18.dp, 18.dp, if (message.fromUser) 6.dp else 18.dp, if (message.fromUser) 18.dp else 6.dp),
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Text(message.text, style = MaterialTheme.typography.bodyLarge)
                if (message.usedAi) Text("Written by AI, may be wrong", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

/** What the assistant understood. Nothing is stored before Save. */
@Composable
private fun ProposalView(card: ProposalCard, onSave: () -> Unit, onEdit: () -> Unit, onDismiss: () -> Unit) {
    if (card.status == CardStatus.DISMISSED) return
    val today = LocalDate.now()
    // Relative and exact, so a wrong day is easy to notice.
    fun dayText(day: LocalDate) = "${dayName(day, today).replaceFirstChar(Char::uppercase)} (${formatDay(day)})"
    val (icon, title, lines) = when (val p = card.proposal) {
        is ReminderProposal -> Triple(
            Icons.Outlined.Notifications,
            p.title,
            listOf(
                dayText(p.date),
                listOfNotNull(
                    p.minuteOfDay?.let(::clockText) ?: "All day",
                    p.durationMinutes.takeIf { it > 0 }?.let(::durationText),
                    p.repeat.takeIf { it != Repeat.NONE }?.label
                ).joinToString(" · ")
            )
        )
        is ExpenseProposal -> Triple(
            Icons.Outlined.AccountBalanceWallet,
            money(p.amount),
            listOf(listOf(p.note, p.category.label).filter { it.isNotBlank() }.joinToString(" · "), dayText(p.date))
        )
        is SkipMilkProposal -> Triple(Icons.Outlined.WaterDrop, "No milk", listOf(formatDay(p.date)))
    }
    GroupSurface(modifier = Modifier.padding(top = 8.dp)) {
        Row(modifier = Modifier.padding(top = 14.dp, end = 16.dp, bottom = 14.dp)) {
            RowIcon(icon)
            Column {
                Text(title, style = MaterialTheme.typography.titleLarge)
                lines.forEach { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp)) }
            }
        }
        Hairline(Modifier.padding(start = TextStart))
        if (card.status == CardStatus.SAVED) {
            Text(
                "Saved ✓",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = TextStart, top = 12.dp, bottom = 12.dp)
            )
        } else {
            Row(
                modifier = Modifier.padding(start = TextStart, top = 8.dp, end = 8.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Button(onClick = onSave) { Text("Save") }
                if (card.proposal !is SkipMilkProposal) TextButton(onClick = onEdit) { Text("Change") }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    }
}
