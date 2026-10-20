package com.tracker.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PaymentDao {

    @Query("SELECT * FROM payments ORDER BY paidOnEpochDay DESC, id DESC")
    fun observeAll(): Flow<List<Payment>>

    @Query("SELECT * FROM payments ORDER BY id ASC")
    suspend fun getAll(): List<Payment>

    @Query("SELECT * FROM payments WHERE category = :category ORDER BY id DESC LIMIT 1")
    suspend fun latest(category: String): Payment?

    @Query("SELECT COUNT(*) FROM payments WHERE category = :category")
    suspend fun count(category: String): Int

    @Insert
    suspend fun insert(payment: Payment): Long

    @Insert
    suspend fun insertAll(payments: List<Payment>)

    @Delete
    suspend fun delete(payment: Payment)

    @Query(
        "DELETE FROM payments WHERE id = (SELECT id FROM payments " +
            "WHERE category = :category AND refId = :refId AND month = :month ORDER BY id DESC LIMIT 1)"
    )
    suspend fun deleteLatestForMonth(category: String, refId: Long, month: String)

    @Query("DELETE FROM payments")
    suspend fun deleteAll()
}
