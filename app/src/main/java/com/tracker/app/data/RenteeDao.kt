package com.tracker.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RenteeDao {

    @Query("SELECT * FROM rentees ORDER BY name ASC")
    fun observeAll(): Flow<List<Rentee>>

    @Query("SELECT * FROM rentees ORDER BY name ASC")
    suspend fun getAllOnce(): List<Rentee>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rentee: Rentee): Long

    @Update
    suspend fun update(rentee: Rentee)

    @Delete
    suspend fun delete(rentee: Rentee)
}
