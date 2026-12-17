package com.tracker.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [SkippedDay::class, Rentee::class, Payment::class, MilkPlan::class, Reminder::class, Expense::class],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun skippedDayDao(): SkippedDayDao
    abstract fun renteeDao(): RenteeDao
    abstract fun paymentDao(): PaymentDao
    abstract fun milkPlanDao(): MilkPlanDao
    abstract fun reminderDao(): ReminderDao
    abstract fun expenseDao(): ExpenseDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        /** v1 -> v2: adds the payment history table. Existing data is untouched. */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `payments` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`category` TEXT NOT NULL, " +
                        "`refId` INTEGER NOT NULL, " +
                        "`label` TEXT NOT NULL, " +
                        "`amount` REAL NOT NULL, " +
                        "`paidOnEpochDay` INTEGER NOT NULL, " +
                        "`month` TEXT, " +
                        "`periodStartEpochDay` INTEGER, " +
                        "`periodEndEpochDay` INTEGER)"
                )
            }
        }

        /**
         * v2 -> v3: adds milk plans, reminders and expenses. The milk price and schedule used so far are in DataStore, so
         * TrackerRepository copies them into the first plan when the app starts.
         */
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `milk_plans` (" +
                        "`fromEpochDay` INTEGER NOT NULL, " +
                        "`anchorEpochDay` INTEGER NOT NULL, " +
                        "`pricePerLiter` REAL NOT NULL, " +
                        "`litersPerVisit` REAL NOT NULL, " +
                        "PRIMARY KEY(`fromEpochDay`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `reminders` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`title` TEXT NOT NULL, " +
                        "`startEpochDay` INTEGER NOT NULL, " +
                        "`minuteOfDay` INTEGER, " +
                        "`durationMinutes` INTEGER NOT NULL, " +
                        "`repeat` TEXT NOT NULL, " +
                        "`doneThroughEpochDay` INTEGER, " +
                        "`snoozedUntilMillis` INTEGER)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `expenses` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`amount` REAL NOT NULL, " +
                        "`category` TEXT NOT NULL, " +
                        "`note` TEXT NOT NULL, " +
                        "`epochDay` INTEGER NOT NULL)"
                )
            }
        }

        val MIGRATIONS = arrayOf(MIGRATION_1_2, MIGRATION_2_3)

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "tracker.db"
                ).addMigrations(*MIGRATIONS)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
