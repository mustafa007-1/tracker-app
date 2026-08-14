package com.tracker.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "rentees")
data class Rentee(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val monthlyRent: Double,
    val currentMonthPaid: Boolean = false,
    val pendingPrevious: Double = 0.0,
    // "yyyy-MM" of the last month for which we did the rollover check.
    val lastResetMonth: String
) {
    val totalPending: Double
        get() = pendingPrevious + if (currentMonthPaid) 0.0 else monthlyRent
}
