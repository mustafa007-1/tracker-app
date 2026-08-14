package com.tracker.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SkippedDayDao {

    @Query("SELECT * FROM skipped_days ORDER BY epochDay DESC")
    fun observeAll(): Flow<List<SkippedDay>>

    @Query("SELECT * FROM skipped_days WHERE epochDay = :epochDay LIMIT 1")
    suspend fun getByDay(epochDay: Long): SkippedDay?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(day: SkippedDay)

    @Query("DELETE FROM skipped_days WHERE epochDay = :epochDay")
    suspend fun deleteByDay(epochDay: Long)

    @Delete
    suspend fun delete(day: SkippedDay)

    @Query("SELECT * FROM skipped_days WHERE epochDay BETWEEN :fromDay AND :toDay ORDER BY epochDay DESC")
    suspend fun getBetween(fromDay: Long, toDay: Long): List<SkippedDay>
}
