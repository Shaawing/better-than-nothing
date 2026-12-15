package com.shaawing.betterthannothing.units

import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

val AuLocale: Locale = Locale.forLanguageTag("en-AU")

private val dayHeaderFormat = DateTimeFormatter.ofPattern("EEEE · d MMM", AuLocale)
private val shortDateFormat = DateTimeFormatter.ofPattern("d MMM", AuLocale)

/** Energy as a whole number with AU grouping, e.g. "6,860". */
fun formatEnergy(kj: Double, unit: EnergyUnit): String =
    NumberFormat.getIntegerInstance(AuLocale).format(unit.fromKj(kj).roundToLong())

/** Weight to one decimal place, e.g. "82.7". */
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
