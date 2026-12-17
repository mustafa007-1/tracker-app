package com.tracker.app.data

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.tracker.app.assistant.AiProvider
import com.tracker.app.assistant.AiSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate

/** The real database and settings file, on the computer instead of a phone. */
@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class TrackerRepositoryTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private lateinit var db: AppDatabase
    private lateinit var repository: TrackerRepository
    private var today = LocalDate.of(2026, 12, 1)

    @Before
    fun open() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), AppDatabase::class.java).build()
        val store = PreferenceDataStoreFactory.create(scope = scope) { File(folder.root, "test.preferences_pb") }
        repository = TrackerRepository(db, PreferencesManager(store)) { today }
        repository.runStartupMaintenance()
        repository.setMilkRate(pricePerLiter = 200.0)
    }

    @After
    fun close() {
        db.close()
        scope.cancel()
    }

    private suspend fun bill() = repository.milkSummary.first().totalUnpaidAmount
    private suspend fun payments() = repository.payments.first()

    @Test
    fun aDoubleTapRecordsOnePayment() = runBlocking {
        repository.addRentee("Ahmed", 20000.0)
        val id = repository.rentees.first().single().id
        repository.prefs.setGarageRent(5000.0)
        (1..5).map { async(Dispatchers.IO) { repository.setRenteePaid(id, true) } }.awaitAll()
        (1..5).map { async(Dispatchers.IO) { repository.setGaragePaid(true) } }.awaitAll()
        (1..5).map { async(Dispatchers.IO) { repository.markMilkAsPaid() } }.awaitAll()
        assertEquals(listOf(400.0, 5000.0, 20000.0), payments().map { it.amount }.sorted())
        repository.setRenteePaid(id, false)
        repository.setGaragePaid(false)
        assertEquals(listOf(Payment.CATEGORY_MILK), payments().map { it.category })
    }

    @Test
    fun payingAndUndoingTheMilkBill() = runBlocking {
        today = LocalDate.of(2026, 12, 9) // Dec 1, 3, 5, 7, 9
        assertEquals(2000.0, bill(), 0.0)
        repository.markMilkAsPaid()
        assertEquals(0.0, bill(), 0.0)
        assertTrue(repository.undoLastMilkPayment())
        assertEquals(2000.0, bill(), 0.0)
        assertFalse(repository.undoLastMilkPayment())
    }

    @Test
    fun aNewPriceCountsFromToday() = runBlocking {
        today = LocalDate.of(2026, 12, 8) // 4 visits at 400
        repository.setMilkRate(pricePerLiter = 250.0)
        assertEquals(1600.0, bill(), 0.0)
        today = LocalDate.of(2026, 12, 9) // plus one at 500
        assertEquals(2100.0, bill(), 0.0)
        repository.setMilkRate(pricePerLiter = 300.0, alsoUnpaid = true)
        assertEquals(5 * 600.0, bill(), 0.0)
    }

    @Test
    fun aNewStartDayKeepsOrSkipsEarlierMilk() = runBlocking {
        today = LocalDate.of(2026, 12, 8)
        val newStart = LocalDate.of(2026, 12, 8)
        assertEquals(4, repository.unpaidMilkBefore(newStart).visits)
        repository.setMilkStartDate(newStart, keepEarlier = true)
        assertEquals(5 * 400.0, bill(), 0.0) // 4 earlier visits and today
        repository.setMilkStartDate(newStart, keepEarlier = false)
        assertEquals(400.0, bill(), 0.0)
        assertEquals(4, repository.milkSummary.first().unpaidSkippedDays.size)
    }

    @Test
    fun unpaidRentMovesToTheNextMonth() = runBlocking {
        repository.addRentee("Ahmed", 1000.0)
        repository.prefs.setGarageRent(500.0)
        today = LocalDate.of(2027, 2, 1)
        repository.runStartupMaintenance()
        repository.runStartupMaintenance() // must not count twice
        assertEquals(2000.0, repository.rentees.first().single().pendingPrevious, 0.0)
        assertEquals(1000.0, repository.garageState.first().pendingPrevious, 0.0)
    }

    @Test
    fun editingARenteeKeepsThePaymentStatus() = runBlocking {
        repository.addRentee("Ahmed", 1000.0)
        val shown = repository.rentees.first().single()
        repository.setRenteePaid(shown.id, true) // while the edit dialog is open
        repository.updateRentee(shown.id, "Ahmed Khan", 1200.0, 0.0)
        val saved = repository.rentees.first().single()
        assertEquals("Ahmed Khan", saved.name)
        assertTrue(saved.currentMonthPaid)
        assertEquals(1000.0, RentMath.collectedIn(java.time.YearMonth.of(2026, 12), payments()), 0.0)
    }

    @Test
    fun remindersCanBeDoneAndOpenedAgain() = runBlocking {
        repository.saveReminder(Reminder(title = "Gym", startEpochDay = today.toEpochDay(), repeat = Repeat.DAILY))
        val id = repository.allReminders().single().id
        repository.setReminderDone(id, today.plusDays(2), true)
        assertTrue(ReminderMath.isDone(repository.allReminders().single(), today.plusDays(2)))
        assertFalse(ReminderMath.isDone(repository.allReminders().single(), today.plusDays(3)))
        repository.setReminderDone(id, today.plusDays(2), false)
        assertFalse(ReminderMath.isDone(repository.allReminders().single(), today.plusDays(2)))
        assertTrue(ReminderMath.isDone(repository.allReminders().single(), today.plusDays(1)))
    }

    @Test
    fun backupAndRestore() = runBlocking {
        repository.addRentee("Ahmed", 1000.0)
        repository.saveReminder(Reminder(title = "Gym", startEpochDay = today.toEpochDay()))
        repository.saveExpense(Expense(amount = 450.0, category = ExpenseCategory.FOOD, note = "Lunch", epochDay = today.toEpochDay()))
        repository.prefs.setMonthlyBudget(30000.0)
        val file = repository.exportBackup()

        repository.deleteRentee(repository.rentees.first().single())
        repository.deleteReminder(repository.allReminders().single().id)
        repository.prefs.setMonthlyBudget(1.0)
        repository.setMilkRate(pricePerLiter = 999.0, alsoUnpaid = true)

        repository.importBackup(file)
        assertEquals("Ahmed", repository.rentees.first().single().name)
        assertEquals("Gym", repository.allReminders().single().title)
        assertEquals(450.0, repository.spending.first().single().amount, 0.0)
        assertEquals(30000.0, repository.prefs.monthlyBudget.first(), 0.0)
        assertEquals(400.0, bill(), 0.0)
    }

    @Test
    fun aDamagedBackupChangesNothing() = runBlocking {
        repository.addRentee("Ahmed", 1000.0)
        val damaged = repository.exportBackup().replace("\"notif_", "\"x_").replace("\"currentMonthPaid\": false", "\"currentMonthPaid\": \"maybe\"")
        assertThrows(IllegalArgumentException::class.java) { runBlocking { repository.importBackup(damaged) } }
        assertEquals("Ahmed", repository.rentees.first().single().name)
    }

    @Test
    fun phoneSettingsAreNotInTheBackupAndSurviveARestore() = runBlocking {
        repository.prefs.setAi(AiSettings(enabled = true, provider = AiProvider.GROQ, baseUrl = AiProvider.GROQ.baseUrl, model = "m"), newKey = "")
        val file = repository.exportBackup()
        assertFalse(file.contains("ai_"))
        repository.importBackup(file)
        assertEquals(AiProvider.GROQ, repository.prefs.aiSettings.first().provider)
    }
}
