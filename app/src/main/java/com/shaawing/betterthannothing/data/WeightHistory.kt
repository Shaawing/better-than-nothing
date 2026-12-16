package com.shaawing.betterthannothing.data

import com.shaawing.betterthannothing.data.db.WeightEntry
import java.time.LocalDate

/** Time scales for the weight history chart. */
enum class WeightRange(val label: String, val months: Long?) {
    MONTH("1M", 1),
    QUARTER("3M", 3),
    HALF("6M", 6),
    YEAR("1Y", 12),
    ALL("All", null),
}

/** What the weight history shows for one range. Points are one per day (that day's latest), oldest first. */
data class WeightRangeView(
    /** The chart's time axis: from the range start (never before the first weigh-in) to today. */
    val from: LocalDate,
    val to: LocalDate,
    val points: List<WeightPoint>,
    /** Latest minus first in the range; null with fewer than two weigh-ins. */
    val changeKg: Double?,
    val lowest: WeightPoint?,
    val highest: WeightPoint?,
)

fun weightRangeView(all: List<WeightPoint>, range: WeightRange, today: LocalDate): WeightRangeView {
    val earliest = all.firstOrNull()?.date ?: today
    val from = range.months?.let { maxOf(today.minusMonths(it), earliest) } ?: earliest
    val points = all.filter { it.date in from..today }
    return WeightRangeView(
        from = from,
        to = today,
        points = points,
        changeKg = if (points.size >= 2) points.last().weightKg - points.first().weightKg else null,
        lowest = points.minByOrNull { it.weightKg },
        highest = points.maxByOrNull { it.weightKg },
    )
}

/** All weigh-ins as one point per day, oldest first. */
fun weightPoints(entries: List<WeightEntry>): List<WeightPoint> = latestPerDay(entries)
