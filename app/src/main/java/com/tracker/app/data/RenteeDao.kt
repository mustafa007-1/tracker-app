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

    @Query("SELECT * FROM rentees ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<Rentee>>

    @Query("SELECT * FROM rentees ORDER BY name COLLATE NOCASE ASC")
    suspend fun getAllOnce(): List<Rentee>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rentee: Rentee): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(rentees: List<Rentee>)

    @Update
    suspend fun update(rentee: Rentee)

    @Query("SELECT * FROM rentees WHERE id = :id")
    suspend fun get(id: Long): Rentee?

    /** Changes only what the edit dialog shows, so a payment or a new month in between isn't lost. */
    @Query("UPDATE rentees SET name = :name, monthlyRent = :monthlyRent, pendingPrevious = :pendingPrevious WHERE id = :id")
    suspend fun updateDetails(id: Long, name: String, monthlyRent: Double, pendingPrevious: Double)

    @Delete
    suspend fun delete(rentee: Rentee)

    @Query("DELETE FROM rentees")
    suspend fun deleteAll()
}
