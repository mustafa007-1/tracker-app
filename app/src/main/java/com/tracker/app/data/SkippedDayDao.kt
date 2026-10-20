package com.tracker.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SkippedDayDao {

    @Query("SELECT * FROM skipped_days ORDER BY epochDay DESC")
    fun observeAll(): Flow<List<SkippedDay>>

    @Query("SELECT * FROM skipped_days ORDER BY epochDay ASC")
    suspend fun getAll(): List<SkippedDay>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(day: SkippedDay)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(days: List<SkippedDay>)

    @Query("DELETE FROM skipped_days WHERE epochDay = :epochDay")
    suspend fun deleteByDay(epochDay: Long)

    @Query("DELETE FROM skipped_days")
    suspend fun deleteAll()
}
