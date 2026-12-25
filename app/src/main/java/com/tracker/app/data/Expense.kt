package com.tracker.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.time.YearMonth

/** [words] are matched in the assistant's text, in English and Roman Urdu. */
enum class ExpenseCategory(val label: String, vararg val words: String) {
    FOOD("Food", "food", "lunch", "dinner", "breakfast", "nashta", "khana", "khaana", "chai", "tea", "coffee", "biryani",
        "burger", "pizza", "restaurant", "hotel", "snack", "snacks", "samosa", "roti", "naan", "shawarma"),
    GROCERIES("Groceries", "grocery", "groceries", "sabzi", "vegetables", "fruit", "fruits", "phal", "atta", "aata", "chawal", "rice",
        "cheeni", "sugar", "ghee", "oil", "anda", "ande", "eggs", "milk", "doodh", "dahi", "chicken", "meat", "gosht", "ration", "rashan"),
    TRANSPORT("Transport", "petrol", "fuel", "diesel", "cng", "uber", "careem", "indrive", "yango", "taxi", "rickshaw", "bus",
        "metro", "fare", "parking", "toll", "car", "gari", "gaari", "bike", "mechanic", "transport"),
    BILLS("Bills", "bill", "bills", "bijli", "electricity", "gas", "pani", "water", "internet", "wifi", "mobile", "recharge",
        "package", "easyload", "rent", "kiraya", "subscription", "netflix"),
    SHOPPING("Shopping", "shopping", "clothes", "kapre", "kapray", "shoes", "joote", "jootay", "shirt", "laptop", "phone",
        "charger", "headphones", "amazon", "daraz"),
    HEALTH("Health", "medicine", "dawai", "dawa", "dawaai", "doctor", "hospital", "clinic", "pharmacy", "gym", "health", "checkup"),
    EDUCATION("Education", "fee", "fees", "university", "uni", "college", "school", "book", "books", "kitab", "course", "printing",
        "print", "photocopy", "education", "stationery"),
    FAMILY("Family", "family", "gift", "gifts", "tohfa", "eid", "eidi", "wedding", "shadi", "birthday", "kids", "ammi", "abbu"),
    OTHER("Other");

    companion object {
        /** The first category with a word from [text], or null. */
        fun find(text: String): ExpenseCategory? {
            val inText = text.lowercase().split(Regex("[^a-z0-9]+")).toSet()
            return entries.firstOrNull { c -> c.words.any { it in inText } }
        }
    }
}

@Entity(tableName = "expenses")
data class Expense(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val amount: Double,
    val category: ExpenseCategory,
    val note: String,
    val epochDay: Long
)

/** Money that went out, whether typed in as an expense or paid as a milk or garage bill. */
data class Spending(val label: String, val category: String, val amount: Double, val day: LocalDate, val expense: Expense? = null)

data class CategoryTotal(val category: String, val amount: Double)

object MoneyMath {

    /** Expenses plus the milk and garage payments, newest first. So a bill never has to be typed twice. */
    fun spending(expenses: List<Expense>, payments: List<Payment>): List<Spending> {
        val typed = expenses.map {
            Spending(it.note.ifBlank { it.category.label }, it.category.label, it.amount, LocalDate.ofEpochDay(it.epochDay), it)
        }
        val bills = payments.filter { it.category != Payment.CATEGORY_RENT }.map {
            val category = if (it.category == Payment.CATEGORY_MILK) "Milk" else "Garage"
            Spending(it.label, category, it.amount, LocalDate.ofEpochDay(it.paidOnEpochDay))
        }
        return (typed + bills).sortedByDescending { it.day }
    }

    fun between(spending: List<Spending>, from: LocalDate, to: LocalDate): List<Spending> =
        spending.filter { !it.day.isBefore(from) && !it.day.isAfter(to) }

    fun byCategory(spending: List<Spending>): List<CategoryTotal> =
        spending.groupBy { it.category }
            .map { (category, items) -> CategoryTotal(category, items.sumOf { it.amount }) }
            .sortedByDescending { it.amount }

    /**
     * What the month adds up to if spending goes on like this. Null without spending and in the first week: too early to say.
     */
    fun forecast(spentThisMonth: Double, today: LocalDate): Double? =
        if (today.dayOfMonth < 8 || spentThisMonth <= 0) null else spentThisMonth / today.dayOfMonth * YearMonth.from(today).lengthOfMonth()
}
