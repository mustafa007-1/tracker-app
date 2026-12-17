package com.tracker.app.ui.assistant

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tracker.app.assistant.AiException
import com.tracker.app.assistant.AiSettings
import com.tracker.app.assistant.Answers
import com.tracker.app.assistant.Command
import com.tracker.app.assistant.CommandParser
import com.tracker.app.assistant.ExpenseProposal
import com.tracker.app.assistant.OnlineAi
import com.tracker.app.assistant.Proposal
import com.tracker.app.assistant.ReminderProposal
import com.tracker.app.assistant.SkipMilkProposal
import com.tracker.app.assistant.Snapshot
import com.tracker.app.data.Expense
import com.tracker.app.data.MilkCalculator
import com.tracker.app.data.Reminder
import com.tracker.app.data.TrackerRepository
import com.tracker.app.notification.ReminderAlarms
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class CardStatus { OPEN, SAVED, DISMISSED }

data class ProposalCard(val proposal: Proposal, val status: CardStatus = CardStatus.OPEN)

data class ChatMessage(
    val id: Int,
    val text: String,
    val fromUser: Boolean = false,
    val cards: List<ProposalCard> = emptyList(),
    /** Set if the app answered by itself and the AI model could be asked the same. */
    val askAi: String? = null,
    val usedAi: Boolean = false
)

data class ChatState(val messages: List<ChatMessage> = emptyList(), val thinking: Boolean = false)

class AssistantViewModel(private val repository: TrackerRepository, private val alarms: ReminderAlarms) : ViewModel() {

    private val _chat = MutableStateFlow(ChatState(listOf(ChatMessage(0, "Salam! What can I do for you?\n\n" + Answers.HELP))))
    val chat: StateFlow<ChatState> = _chat.asStateFlow()

    val ai: StateFlow<AiSettings> = repository.prefs.aiSettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AiSettings())

    /**
     * The app first tries to understand the text by itself: that is instant and nothing leaves the
     * phone. The AI model is only asked if that fails, and only if the user has switched it on.
     */
    fun send(text: String) {
        val question = text.trim().take(1000)
        if (question.isEmpty() || _chat.value.thinking) return
        add(ChatMessage(0, question, fromUser = true))
        viewModelScope.launch {
            val snapshot = repository.snapshot()
            val command = CommandParser.parse(question, snapshot.now)
            val aiReady = repository.prefs.aiSettings.first().ready
            if (command == Command.Unknown && aiReady) {
                askModel(question, snapshot)
            } else {
                val proposal = (command as? Command.Propose)?.proposal?.takeIf {
                    it !is SkipMilkProposal || MilkCalculator.isMilkDay(it.date, snapshot.milkPlans)
                }
                add(
                    ChatMessage(
                        0,
                        Answers.answer(command, snapshot),
                        cards = listOfNotNull(proposal).map { ProposalCard(it) },
                        askAi = question.takeIf { aiReady && command != Command.Help }
                    )
                )
            }
        }
    }

    /** "Not what I meant": gives the same sentence to the AI model. */
    fun askAi(message: ChatMessage) {
        val question = message.askAi ?: return
        if (_chat.value.thinking) return
        change(message.id) { m ->
            m.copy(askAi = null, cards = m.cards.map { if (it.status == CardStatus.OPEN) it.copy(status = CardStatus.DISMISSED) else it })
        }
        viewModelScope.launch { askModel(question, repository.snapshot()) }
    }

    private suspend fun askModel(question: String, snapshot: Snapshot) {
        _chat.update { it.copy(thinking = true) }
        val answer = try {
            val settings = repository.prefs.aiSettings.first()
            val key = repository.prefs.aiKey() ?: throw AiException("The AI key can't be read. Enter it again in Settings.")
            val reply = withContext(Dispatchers.IO) { OnlineAi.ask(settings, key, question, snapshot) }
            ChatMessage(0, reply.text, cards = reply.proposals.map { ProposalCard(it) }, usedAi = true)
        } catch (e: AiException) {
            ChatMessage(0, e.message ?: Answers.UNKNOWN)
        } catch (e: java.net.MalformedURLException) {
            ChatMessage(0, "The address of the AI service is not valid. Check it in Settings.")
        }
        _chat.update { it.copy(thinking = false) }
        add(answer)
    }

    fun save(messageId: Int, index: Int) {
        val card = _chat.value.messages.firstOrNull { it.id == messageId }?.cards?.getOrNull(index) ?: return
        if (card.status != CardStatus.OPEN) return // a second tap
        setStatus(messageId, index, CardStatus.SAVED)
        viewModelScope.launch {
            when (val p = card.proposal) {
                is ReminderProposal -> alarms.change { repository.saveReminder(p.toReminder()) }
                is ExpenseProposal -> repository.saveExpense(p.toExpense())
                is SkipMilkProposal -> repository.markSkipped(p.date)
            }
        }
    }

    fun dismiss(messageId: Int, index: Int) = setStatus(messageId, index, CardStatus.DISMISSED)

    fun replace(messageId: Int, index: Int, proposal: Proposal) = change(messageId) { m ->
        m.copy(cards = m.cards.mapIndexed { i, c -> if (i == index) c.copy(proposal = proposal) else c })
    }

    private fun setStatus(messageId: Int, index: Int, status: CardStatus) = change(messageId) { m ->
        m.copy(cards = m.cards.mapIndexed { i, c -> if (i == index) c.copy(status = status) else c })
    }

    private fun change(id: Int, edit: (ChatMessage) -> ChatMessage) =
        _chat.update { state -> state.copy(messages = state.messages.map { if (it.id == id) edit(it) else it }) }

    private fun add(message: ChatMessage) =
        _chat.update { it.copy(messages = it.messages + message.copy(id = (it.messages.lastOrNull()?.id ?: -1) + 1)) }
}

fun ReminderProposal.toReminder() = Reminder(
    title = title,
    startEpochDay = date.toEpochDay(),
    minuteOfDay = minuteOfDay,
    durationMinutes = durationMinutes,
    repeat = repeat
)

fun ExpenseProposal.toExpense() = Expense(amount = amount, category = category, note = note, epochDay = date.toEpochDay())
