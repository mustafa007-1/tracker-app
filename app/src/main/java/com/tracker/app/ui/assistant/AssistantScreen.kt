package com.tracker.app.ui.assistant

import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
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
import com.tracker.app.ui.components.ReminderDialog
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
            Text("Assistant", style = MaterialTheme.typography.headlineMedium)
            Text(
                if (ai.ready) "Works on this phone. Asks ${ai.provider.label} only if it does not understand you." else "Works offline, on this phone.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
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
            suggestions.forEach { SuggestionChip(onClick = { send(it) }, label = { Text(it) }) }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Type here") },
                singleLine = true,
                shape = RoundedCornerShape(28.dp),
                // An English keyboard turns "shaam 5 baje dawai" into "Shawn 5 bake Dawson". Older keyboards only
                // respect autoCorrect = false in a field with a single line.
                keyboardOptions = KeyboardOptions(autoCorrect = false, capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { send(input) }),
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = {
                try {
                    speech.launch(
                        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    )
                } catch (e: ActivityNotFoundException) {
                    Toast.makeText(context, "This phone has no speech input", Toast.LENGTH_SHORT).show()
                }
            }) { Icon(Icons.Filled.Mic, contentDescription = "Speak") }
            FilledIconButton(onClick = { send(input) }, enabled = input.isNotBlank() && !chat.thinking) {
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
            color = if (message.fromUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Text(message.text, style = MaterialTheme.typography.bodyLarge)
                if (message.usedAi) Text("Written by AI, may be wrong", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun ProposalView(card: ProposalCard, onSave: () -> Unit, onEdit: () -> Unit, onDismiss: () -> Unit) {
    if (card.status == CardStatus.DISMISSED) return
    val today = LocalDate.now()
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            when (val p = card.proposal) {
                is ReminderProposal -> {
                    Text(p.title, style = MaterialTheme.typography.titleLarge)
                    // Relative and exact, so a wrong day is easy to notice.
                    Text("${dayName(p.date, today).replaceFirstChar(Char::uppercase)} (${formatDay(p.date)})")
                    Text(
                        listOfNotNull(
                            p.minuteOfDay?.let(::clockText) ?: "All day",
                            p.durationMinutes.takeIf { it > 0 }?.let(::durationText),
                            p.repeat.takeIf { it != Repeat.NONE }?.label
                        ).joinToString(" · ")
                    )
                }
                is ExpenseProposal -> {
                    Text(money(p.amount), style = MaterialTheme.typography.titleLarge)
                    Text(listOf(p.note, p.category.label).filter { it.isNotBlank() }.joinToString(" · "))
                    Text("${dayName(p.date, today).replaceFirstChar(Char::uppercase)} (${formatDay(p.date)})")
                }
                is SkipMilkProposal -> {
                    Text("No milk", style = MaterialTheme.typography.titleLarge)
                    Text(formatDay(p.date))
                }
            }
            if (card.status == CardStatus.SAVED) {
                Text("Saved ✓", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 10.dp))
            } else {
                Row(modifier = Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Button(onClick = onSave) { Text("Save") }
                    if (card.proposal !is SkipMilkProposal) TextButton(onClick = onEdit) { Text("Change") }
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                }
            }
        }
    }
}
