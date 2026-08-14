package com.tracker.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A day on which milk was NOT taken.
 * [epochDay] = java.time.LocalDate.toEpochDay() so it sorts/compares trivially.
 */
@Entity(tableName = "skipped_days")
data class SkippedDay(
    @PrimaryKey
    val epochDay: Long,
    val note: String? = null
)
