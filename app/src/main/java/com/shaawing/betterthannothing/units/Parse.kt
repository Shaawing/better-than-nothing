package com.shaawing.betterthannothing.units

/** Sensible bounds for typed values (canonical units). Outside these is almost certainly a typo. */
val ENERGY_ENTRY_RANGE_KJ = 1.0..40_000.0
val WEIGHT_ENTRY_RANGE_KG = 20.0..400.0

/**
 * Parses a positive number typed by the user: "1500", "1,500", " 82.7 ".
 * Returns null for anything else (blank, zero, negative, junk).
 */
fun parsePositiveNumber(input: String): Double? =
    input.replace(",", "").replace(" ", "").trim()
        .toDoubleOrNull()
        ?.takeIf { it.isFinite() && it > 0 }

/** Shows a number for editing: "82.7", "1500" (no grouping, no trailing ".0"). */
fun editableNumber(value: Double, decimals: Int): String {
    val text = String.format(java.util.Locale.ROOT, "%.${decimals}f", value)
    return if (decimals > 0) text.trimEnd('0').trimEnd('.') else text
}
