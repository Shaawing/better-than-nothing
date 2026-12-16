package com.shaawing.betterthannothing.units

import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong

val AuLocale: Locale = Locale.forLanguageTag("en-AU")

private val dayHeaderFormat = DateTimeFormatter.ofPattern("EEEE · d MMM", AuLocale)
private val shortDateFormat = DateTimeFormatter.ofPattern("d MMM", AuLocale)

/** Energy as a whole number with AU grouping, e.g. "6,860". */
fun formatEnergy(kj: Double, unit: EnergyUnit): String =
    NumberFormat.getIntegerInstance(AuLocale).format(unit.fromKj(kj).roundToLong())

/** Weight to one decimal place, e.g. "82.7". */
/** Snaps to the energy stepper's grid: 100 kJ or 25 kcal. */
fun snapEnergyKj(kj: Double, unit: EnergyUnit): Double {
    val step = if (unit == EnergyUnit.KJ) 100.0 else 25.0
    return unit.toKj((unit.fromKj(kj) / step).roundToInt() * step)
}

/** A rough-guess size, rounded to 100 kJ / 50 kcal ("~600 kcal", not "~598"). */
fun formatRoughEnergy(kj: Double, unit: EnergyUnit): String {
    val step = if (unit == EnergyUnit.KJ) 100.0 else 50.0
    return formatEnergy(unit.toKj((unit.fromKj(kj) / step).roundToInt() * step), unit)
}

/** A rough figure, rounded to 50 kJ / 10 kcal so it doesn't look more precise than it is ("1,050"). */
fun formatApproxEnergy(kj: Double, unit: EnergyUnit): String {
    val step = if (unit == EnergyUnit.KJ) 50.0 else 10.0
    return formatEnergy(unit.toKj((unit.fromKj(kj) / step).roundToInt() * step), unit)
}

fun formatWeight(kg: Double, unit: WeightUnit): String =
    String.format(AuLocale, "%.1f", unit.fromKg(kg))

/** Signed weight change to one decimal place, using a true minus sign, e.g. "−0.2". */
fun formatWeightDelta(kg: Double, unit: WeightUnit): String {
    val value = unit.fromKg(kg)
    val magnitude = String.format(AuLocale, "%.1f", abs(value))
    return when {
        magnitude == "0.0" -> "±0.0"
        value < 0 -> "−$magnitude"
        else -> "+$magnitude"
    }
}

/** e.g. "Tuesday · 15 Dec" */
fun formatDayHeader(date: LocalDate): String = date.format(dayHeaderFormat)

/** "Tue 15 Dec" this year, "15 Dec 2025" before that (long lists that go back years). */
fun formatDateMaybeYear(date: LocalDate, today: LocalDate): String =
    if (date.year == today.year) date.format(historyDayFormat) else date.format(longDateFormat)

private val longDateFormat = DateTimeFormatter.ofPattern("d MMM yyyy", AuLocale)

/** e.g. "15 Dec" */
fun formatShortDate(date: LocalDate): String = date.format(shortDateFormat)

private val historyDayFormat = DateTimeFormatter.ofPattern("EEE d MMM", AuLocale)
private val timeFormat = DateTimeFormatter.ofPattern("h:mm a", AuLocale)

/** "Today", "Yesterday", or e.g. "Mon 14 Dec". */
fun formatHistoryDay(date: LocalDate, today: LocalDate): String = when (date) {
    today -> "Today"
    today.minusDays(1) -> "Yesterday"
    else -> date.format(historyDayFormat)
}

/** Local time of day, e.g. "12:30 pm". */
fun formatTime(instant: Instant, zone: ZoneId = ZoneId.systemDefault()): String =
    instant.atZone(zone).format(timeFormat).lowercase(AuLocale)

/** A wall-clock time, e.g. "6:30 pm". */
fun formatTime(time: java.time.LocalTime): String = time.format(timeFormat).lowercase(AuLocale)

/** "178 cm" or "5′10″". */
fun formatHeight(cm: Double, unit: HeightUnit): String = when (unit) {
    HeightUnit.CM -> "${cm.roundToInt()} cm"
    HeightUnit.FT_IN -> cmToFeetInches(cm).let { (ft, inch) -> "$ft′$inch″" }
}
