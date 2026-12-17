package com.tracker.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface MilkPlanDao {

    @Query("SELECT * FROM milk_plans ORDER BY fromEpochDay ASC")
    fun observeAll(): Flow<List<MilkPlan>>

    @Query("SELECT * FROM milk_plans ORDER BY fromEpochDay ASC")
    suspend fun getAll(): List<MilkPlan>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(plans: List<MilkPlan>)

    @Query("DELETE FROM milk_plans")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(plans: List<MilkPlan>) {
        deleteAll()
        insertAll(plans)
    }
}
