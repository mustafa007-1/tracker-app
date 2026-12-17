package com.tracker.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ReminderDao {

    @Query("SELECT * FROM reminders ORDER BY startEpochDay, minuteOfDay, id")
    fun observeAll(): Flow<List<Reminder>>

    @Query("SELECT * FROM reminders ORDER BY startEpochDay, minuteOfDay, id")
    suspend fun getAll(): List<Reminder>

    @Query("SELECT * FROM reminders WHERE id = :id")
    suspend fun get(id: Long): Reminder?

    /** Adds a new reminder (id 0) or replaces the one with the same id. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(reminder: Reminder): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(reminders: List<Reminder>)

    @Query("UPDATE reminders SET doneThroughEpochDay = :epochDay, snoozedUntilMillis = NULL WHERE id = :id")
    suspend fun setDoneThrough(id: Long, epochDay: Long?)

    @Query("UPDATE reminders SET snoozedUntilMillis = :millis WHERE id = :id")
    suspend fun setSnooze(id: Long, millis: Long?)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM reminders")
    suspend fun deleteAll()
}
