package com.tracker.app.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Opens a database as the older app versions left it. Room compares every table with the code. */
@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class MigrationTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun oldDatabase(version: Int, name: String) {
        val file = context.getDatabasePath(name).apply { parentFile?.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            db.execSQL("CREATE TABLE `skipped_days` (`epochDay` INTEGER NOT NULL, `note` TEXT, PRIMARY KEY(`epochDay`))")
            db.execSQL(
                "CREATE TABLE `rentees` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `monthlyRent` REAL NOT NULL, " +
                    "`currentMonthPaid` INTEGER NOT NULL, `pendingPrevious` REAL NOT NULL, `lastResetMonth` TEXT NOT NULL)"
            )
            db.execSQL("INSERT INTO rentees VALUES (7, 'Ahmed', 20000, 1, 500, '2026-12')")
            db.execSQL("INSERT INTO skipped_days VALUES (20000, NULL)")
            if (version >= 2) {
                db.execSQL(
                    "CREATE TABLE `payments` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `category` TEXT NOT NULL, `refId` INTEGER NOT NULL, " +
                        "`label` TEXT NOT NULL, `amount` REAL NOT NULL, `paidOnEpochDay` INTEGER NOT NULL, `month` TEXT, " +
                        "`periodStartEpochDay` INTEGER, `periodEndEpochDay` INTEGER)"
                )
                db.execSQL("INSERT INTO payments VALUES (1, 'milk', 0, 'Milk', 480, 20000, NULL, 19990, 20000)")
            }
            db.version = version
        }
    }

    private fun openNew(version: Int) = runBlocking {
        val name = "old$version.db"
        oldDatabase(version, name)
        val db = Room.databaseBuilder(context, AppDatabase::class.java, name).addMigrations(*AppDatabase.MIGRATIONS).build()
        assertEquals(Rentee(7, "Ahmed", 20000.0, true, 500.0, "2026-12"), db.renteeDao().getAllOnce().single())
        assertEquals(20000L, db.skippedDayDao().getAll().single().epochDay)
        assertEquals(if (version >= 2) 1 else 0, db.paymentDao().getAll().size)
        db.reminderDao().save(Reminder(title = "x", startEpochDay = 1, repeat = Repeat.MONTHLY))
        db.expenseDao().save(Expense(amount = 1.0, category = ExpenseCategory.FOOD, note = "", epochDay = 1))
        assertEquals(Repeat.MONTHLY, db.reminderDao().getAll().single().repeat)
        assertEquals(ExpenseCategory.FOOD, db.expenseDao().getAll().single().category)
        db.close()
    }

    @Test
    fun fromVersion1() = openNew(1)

    @Test
    fun fromVersion2() = openNew(2)
}
