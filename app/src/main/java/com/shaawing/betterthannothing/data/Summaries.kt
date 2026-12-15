package com.shaawing.betterthannothing.data

import com.shaawing.betterthannothing.data.db.FoodEntry
import com.shaawing.betterthannothing.data.db.MealSlot
import com.shaawing.betterthannothing.data.db.WeightEntry
import com.shaawing.betterthannothing.data.db.WorkoutEntry
import java.time.LocalDate

/*
 * Pure functions turning stored entries into screen summaries.
 * Kept free of Android and Room so they're covered by plain JVM unit tests.
 */

fun buildTodaySummary(data: TodayData, targetKj: Double): TodaySummary {
    val meals = MealSlot.entries.mapNotNull { slot ->
        val entries = data.food.filter { it.meal == slot }
        if (entries.isEmpty()) {
            null
        } else {
            MealTotal(
                slot = slot,
                energyKj = entries.sumOf { it.energyKj ?: 0.0 },
                hasUnknown = entries.any { it.energyKj == null },
            )
        }
    }

    val dailyWeights = latestPerDay(data.recentWeightsNewestFirst) // oldest first
    val latest = dailyWeights.lastOrNull()
    val weekEarlier = latest?.let { l -> dailyWeights.lastOrNull { it.date <= l.date.minusDays(7) } }

    val workout = data.workouts.lastOrNull()?.let { last ->
        val minutes = data.workouts.mapNotNull { it.durationMinutes }
        WorkoutSummary(
            name = last.name,
            totalMinutes = minutes.takeIf { it.isNotEmpty() }?.sum(),
            count = data.workouts.size,
        )
    }

    val weighedInToday = latest?.date == data.date
    return TodaySummary(
        date = data.date,
        targetKj = targetKj,
        meals = meals,
        weightKg = latest?.weightKg,
        weightWeekDeltaKg = if (latest != null && weekEarlier != null) latest.weightKg - weekEarlier.weightKg else null,
        recentWeightsKg = dailyWeights.takeLast(7).map { it.weightKg },
        workout = workout,
        anythingLogged = data.food.isNotEmpty() || data.workouts.isNotEmpty() || weighedInToday,
    )
}

fun buildProgressSummary(today: LocalDate, dayCount: Int, window: LogWindow): ProgressSummary {
    val loggedDays = buildSet {
        window.food.forEach { add(it.day) }
        window.weights.forEach { add(it.day) }
        window.workouts.forEach { add(it.day) }
    }
    val days = (dayCount - 1 downTo 0).map { back ->
        val date = today.minusDays(back.toLong())
        DayLog(date, logged = date in loggedDays)
    }

    val energyByDay = window.food
        .filter { it.energyKj != null }
        .groupBy { it.day }
        .mapValues { (_, entries) -> entries.sumOf { it.energyKj ?: 0.0 } }

    return ProgressSummary(
        days = days,
        weights = latestPerDay(window.weights),
        averageEnergyKj = energyByDay.values.takeIf { it.isNotEmpty() }?.average(),
        workoutCount = window.workouts.size,
    )
}

/** The latest weigh-in for each day, oldest day first. */
internal fun latestPerDay(entries: List<WeightEntry>): List<WeightPoint> =
    entries
        .groupBy { it.day }
        .map { (day, sameDay) -> WeightPoint(day, sameDay.maxBy { it.loggedAt }.weightKg) }
        .sortedBy { it.date }

/** Convenience for previews and tests. */
fun todayDataOf(
    date: LocalDate,
    food: List<FoodEntry> = emptyList(),
    workouts: List<WorkoutEntry> = emptyList(),
    weightsNewestFirst: List<WeightEntry> = emptyList(),
) = TodayData(date, food, workouts, weightsNewestFirst)
