package com.tracker.app.data

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

/** Used until another symbol is chosen in the settings. */
const val DEFAULT_CURRENCY = "Rs "

/** Largest amount that can be typed in. Protects against slips such as an extra row of zeros. */
const val MAX_AMOUNT = 1_000_000_000.0

/** Reads a typed amount. Returns null for anything that isn't a normal number from 0 to [MAX_AMOUNT]. */
fun parseAmount(text: String): Double? {
    val clean = text.trim()
    if (!Regex("""\d+(\.\d*)?|\.\d+""").matches(clean)) return null // no "NaN", "1e9" or "1,500"
    return clean.toDoubleOrNull()?.takeIf { it <= MAX_AMOUNT }
}

/** "2.0" -> "2", "1.25" -> "1.25", "0.333" -> "0.33". Always with a point and normal digits. */
fun plainNumber(value: Double): String =
    BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()

fun formatMoney(amount: Double, symbol: String): String {
    val body = if (amount == Math.round(amount).toDouble()) {
        String.format(Locale.US, "%,d", Math.round(amount))
    } else {
        String.format(Locale.US, "%,.2f", amount)
    }
    return "$symbol$body"
}
