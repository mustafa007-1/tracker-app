package com.tracker.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * One entry in the payment history.
 *
 * [category] is one of [CATEGORY_MILK], [CATEGORY_RENT], [CATEGORY_GARAGE].
 * [refId] is the rentee id for rent payments, 0 otherwise.
 * [month] ("yyyy-MM") is set for "this month's rent" payments so un-toggling can remove it.
 * [periodStartEpochDay]/[periodEndEpochDay] are set for milk payments so they can be undone.
 */
@Entity(tableName = "payments")
data class Payment(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val category: String,
    val refId: Long = 0,
    val label: String,
    val amount: Double,
    val paidOnEpochDay: Long,
    val month: String? = null,
    val periodStartEpochDay: Long? = null,
    val periodEndEpochDay: Long? = null
) {
    companion object {
        const val CATEGORY_MILK = "milk"
        const val CATEGORY_RENT = "rent"
        const val CATEGORY_GARAGE = "garage"
    }
}
