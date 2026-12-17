package com.tracker.app.assistant

import com.tracker.app.data.ExpenseCategory
import com.tracker.app.data.Reminder
import com.tracker.app.data.Rentee
import com.tracker.app.data.Repeat
import com.tracker.app.data.Spending
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate

class OnlineAiTest {

    private val today = LocalDate.of(2026, 12, 17)

    private fun body(content: String) =
        JSONObject().put("choices", JSONArray().put(JSONObject().put("message", JSONObject().put("content", content)))).toString()

    private fun read(content: String) = OnlineAi.read(body(content), today)

    @Test
    fun readsProposals() {
        val reply = read(
            """```json
            {"reply": "Theek hai!", "actions": [
              {"type": "reminder", "title": "Doctor", "date": "2026-12-20", "time": "17:30", "minutes": 45, "repeat": "weekly"},
              {"type": "reminder", "title": "Trip", "date": "2026-12-25", "time": null},
              {"type": "expense", "amount": 450, "category": "FOOD", "note": "Lunch", "date": "2026-12-16"}]}
            ```"""
        )
        assertEquals("Theek hai!", reply.text)
        assertEquals(
            listOf(
                ReminderProposal("Doctor", LocalDate.of(2026, 12, 20), 1050, 45, Repeat.WEEKLY),
                ReminderProposal("Trip", LocalDate.of(2026, 12, 25)),
                ExpenseProposal(450.0, ExpenseCategory.FOOD, "Lunch", LocalDate.of(2026, 12, 16))
            ),
            reply.proposals
        )
    }

    @Test
    fun dropsProposalsThatMakeNoSense() {
        val reply = read(
            """{"reply": "Ok", "actions": [
              {"type": "reminder", "title": "", "date": "2026-12-20"},
              {"type": "reminder", "title": "x", "date": "2026-02-31"},
              {"type": "reminder", "title": "x", "date": "2026-12-20", "time": "25:00"},
              {"type": "reminder", "title": "x", "date": "9999-01-01"},
              {"type": "expense", "amount": -5, "date": "2026-12-16"},
              {"type": "expense", "amount": "NaN", "date": "2026-12-16"},
              {"type": "expense", "amount": 5, "date": "2027-12-16"},
              {"type": "delete_everything"}]}"""
        )
        assertTrue(reply.proposals.isEmpty())
        assertTrue(reply.text.contains("8 suggestions were not usable"))
    }

    @Test
    fun plainTextIsStillAnAnswer() = assertEquals(AiReply("Paris.", emptyList()), read("Paris."))

    @Test
    fun theModelGetsNoNamesOfRenteesAndNoSingleExpenses() {
        val text = OnlineAi.instructions(
            Snapshot(
                now = today.atTime(10, 0),
                reminders = listOf(Reminder(title = "Dentist", startEpochDay = today.toEpochDay(), minuteOfDay = 900)),
                spending = listOf(Spending("Secret gift", "Family", 900.0, today)),
                rentees = listOf(Rentee(1, "Ahmed", 20000.0, lastResetMonth = "2026-12"))
            )
        )
        assertTrue(text.contains("- 2026-12-17 15:00: Dentist"))
        assertTrue(text.contains("Family 900.0"))
        assertFalse(text.contains("Ahmed") || text.contains("Secret gift"))
    }

    private class FakeConnection(private val status: Int, private val answer: String, private val offline: Boolean = false) :
        HttpURLConnection(URL("https://example.com")) {
        val sent = ByteArrayOutputStream()
        val headers = mutableMapOf<String, String>()
        override fun connect() = Unit
        override fun disconnect() = Unit
        override fun usingProxy() = false
        override fun setRequestProperty(key: String, value: String) { headers[key] = value }
        override fun getOutputStream() = if (offline) throw IOException("no network") else sent
        override fun getInputStream() = ByteArrayInputStream(answer.toByteArray())
        override fun getResponseCode() = status
    }

    @Test
    fun sendsTheKeyAndReadsTheAnswer() {
        val connection = FakeConnection(200, body("""{"reply": "Hi"}"""))
        val request = OnlineAi.request("some-model", "hello", Snapshot(today.atTime(10, 0)))
        assertEquals("Hi", OnlineAi.send(connection, "key123", request, today).text)
        assertEquals("Bearer key123", connection.headers["Authorization"])
        val json = JSONObject(connection.sent.toString())
        assertEquals("some-model", json.getString("model"))
        assertEquals("hello", json.getJSONArray("messages").getJSONObject(1).getString("content"))
    }

    @Test
    fun problemsGetAClearMessage() {
        fun message(status: Int, offline: Boolean = false, answer: String = "") =
            assertThrows(AiException::class.java) { OnlineAi.send(FakeConnection(status, answer, offline), "k", "{}", today) }.message!!
        assertTrue(message(401).contains("refused your key"))
        assertTrue(message(404).contains("model name"))
        assertTrue(message(429).contains("too many requests"))
        assertTrue(message(500).contains("Try again later"))
        assertTrue(message(200, offline = true).contains("internet connection"))
        assertTrue(message(200, answer = "<html>").contains("can't read"))
    }

    @Test
    fun theKeyIsNeverSentUnencrypted() {
        val settings = AiSettings(enabled = true, baseUrl = "http://example.com/v1", model = "m", hasKey = true)
        assertThrows(AiException::class.java) { OnlineAi.ask(settings, "k", "hello", Snapshot(today.atTime(10, 0))) }
    }
}
