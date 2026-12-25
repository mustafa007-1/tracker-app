package com.tracker.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.tracker.app.data.DEFAULT_CURRENCY
import com.tracker.app.data.Agenda
import com.tracker.app.data.GarageState
import com.tracker.app.data.MilkCalculator
import com.tracker.app.data.MilkPlan
import com.tracker.app.data.Reminder
import com.tracker.app.data.Rentee
import com.tracker.app.data.Repeat
import com.tracker.app.data.formatMoney
import com.tracker.app.ui.theme.TrackerTheme
import com.tracker.app.ui.today.TodayActions
import com.tracker.app.ui.today.TodayContent
import com.tracker.app.ui.today.progressText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class, qualifiers = "w411dp-h891dp")
class TodayScreenTest {

    @get:Rule
    val screen = createComposeRule()

    private val today = LocalDate.of(2026, 12, 25)
    private val log = mutableListOf<String>()
    private val actions = TodayActions(
        ask = { log += "ask" },
        money = { log += "money" },
        bills = { log += "bills" },
        save = { log += "save ${it.id} ${it.title}" },
        delete = { log += "delete $it" },
        setDone = { id, day, done -> log += "done $id $day $done" },
        setMilkTaken = { day, taken -> log += "milk $day $taken" }
    )

    private fun reminder(id: Long, title: String, inDays: Long, minute: Int? = 17 * 60, repeat: Repeat = Repeat.NONE, doneInDays: Long? = null) =
        Reminder(id, title, today.plusDays(inDays).toEpochDay(), minute, repeat = repeat, doneThroughEpochDay = doneInDays?.let { today.plusDays(it).toEpochDay() })

    private fun show(vararg reminders: Reminder, change: PlanState.() -> PlanState = { this }) =
        screen.setContent {
            TrackerTheme { TodayContent(PlanState(today = today, reminders = reminders.toList(), loading = false).change(), actions) }
        }

    private fun hold(title: String) = screen.onNodeWithText(title).performTouchInput { longClick() }

    @Test
    fun `the circle marks today's reminder as done`() {
        show(reminder(1, "Dawai", 0), reminder(2, "Gym", 0, doneInDays = 0))
        screen.onNodeWithText("Friday, 25 December · 1 to do").assertIsDisplayed()
        screen.onNodeWithContentDescription("Done: Gym").assertIsOn()
        screen.onNodeWithContentDescription("Done: Dawai").assertIsOff().performClick()
        assertEquals(listOf("done 1 $today true"), log)
    }

    @Test
    fun `finishing an overdue reminder can be undone`() {
        show(reminder(1, "Bijli ka bill", -2))
        screen.onNodeWithText("Overdue").assertIsDisplayed()
        screen.onNodeWithContentDescription("Done: Bijli ka bill").performClick()
        screen.onNodeWithText("Undo").performClick()
        screen.waitForIdle()
        val day = today.minusDays(2)
        assertEquals(listOf("done 1 $day true", "done 1 $day false"), log)
    }

    @Test
    fun `a deleted reminder can be brought back`() {
        show(reminder(7, "Meeting", 0))
        hold("Meeting")
        screen.onNodeWithText("Delete").performClick()
        screen.onNodeWithText("Undo").performClick()
        screen.waitForIdle()
        assertEquals(listOf("delete 7", "save 7 Meeting"), log)
    }

    @Test
    fun `a later day can only be finished early if it does not repeat`() {
        show(reminder(1, "Fees", 1), reminder(2, "Tuition", 2, repeat = Repeat.WEEKLY))
        hold("Tuition")
        screen.onNodeWithText("Mark as done").assertDoesNotExist()
        screen.onNodeWithText("Edit").performClick()
        screen.onNodeWithText("Edit reminder").assertIsDisplayed()
        screen.onNodeWithText("Cancel").performClick()
        hold("Fees")
        screen.onNodeWithText("Mark as done").performClick()
        assertEquals(listOf("done 1 ${today.plusDays(1)} true"), log)
    }

    @Test
    fun `milk is asked on milk days only`() {
        val plans = listOf(MilkPlan(fromEpochDay = today.toEpochDay(), anchorEpochDay = today.toEpochDay(), pricePerLiter = 200.0, litersPerVisit = 2.0))
        show { copy(milk = MilkCalculator.summarize(today, plans, today.minusDays(1), emptySet())) }
        screen.onNodeWithText("Haan").assertIsSelected().performClick() // already the answer
        screen.onNodeWithText("Nahi").performClick()
        assertEquals(listOf("milk $today false"), log)
    }

    @Test
    fun `an empty day says what to do, and hides settled bills`() {
        show()
        screen.onNodeWithText("Nothing planned").assertIsDisplayed()
        screen.onNodeWithText("Friday, 25 December").assertIsDisplayed()
        screen.onNodeWithText("Aaj doodh laya?").assertDoesNotExist()
        screen.onNodeWithText("Bills to pay").assertDoesNotExist()
        screen.onNodeWithText("Rent to collect").assertDoesNotExist()
        screen.onNodeWithContentDescription("Ask the assistant").performClick()
        screen.onNodeWithContentDescription("Add reminder").performClick()
        screen.onNodeWithText("New reminder").assertIsDisplayed()
        assertEquals(listOf("ask"), log)
    }

    @Test
    fun `open bills and rent lead to their screens`() {
        show { copy(garage = GarageState(rent = 5000.0), rentees = listOf(Rentee(1, "Ahmed", 20000.0, lastResetMonth = "2026-12"))) }
        screen.onNodeWithText("Rs 5,000").assertIsDisplayed()
        screen.onNodeWithText("Bills to pay").performClick()
        screen.onNodeWithText("1 of 1 rentees").performClick()
        screen.onNodeWithText("Spent this month").performClick()
        assertEquals(listOf("bills", "bills", "money"), log)
    }

    @Test
    fun `next days shows each reminder once and skips daily ones`() {
        val items = Agenda.upcoming(
            today,
            listOf(
                reminder(1, "Gym", -5, repeat = Repeat.DAILY),
                reminder(2, "New course", 2, repeat = Repeat.DAILY),
                reminder(3, "Tuition", 1, repeat = Repeat.WEEKLY),
                reminder(4, "Fees", 7),
                reminder(5, "Too far", 8),
                reminder(6, "Finished early", 1, doneInDays = 1)
            )
        )
        assertEquals(listOf("Tuition" to 1L, "New course" to 2L, "Fees" to 7L), items.map { it.title to it.day.toEpochDay() - today.toEpochDay() })
    }

    @Test
    fun `short texts`() {
        assertEquals("3 to do", progressText(open = 3, planned = 2))
        assertEquals("All done", progressText(open = 0, planned = 2))
        assertNull(progressText(open = 0, planned = 0))
        assertEquals("Rs 1,200", formatMoney(1200.0, DEFAULT_CURRENCY))
    }
}
