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

/** [profile] lets big workout days top up the target (see `workoutEnergy`). */
fun buildTodaySummary(data: TodayData, targetKj: Double, profile: Profile = Profile()): TodaySummary {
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

    val workoutEnergy = workoutEnergy(data.workouts, profile, latest?.weightKg, data.date)
    val workout = data.workouts.lastOrNull()?.let { last ->
        val minutes = data.workouts.mapNotNull { it.durationMinutes }
        WorkoutSummary(
            name = last.name,
            totalMinutes = minutes.takeIf { it.isNotEmpty() }?.sum(),
            count = data.workouts.size,
            burnedKj = workoutEnergy?.burnedKj,
        )
    }

    val weighedInToday = latest?.date == data.date
    return TodaySummary(
        date = data.date,
        targetKj = targetKj + (workoutEnergy?.bonusKj ?: 0.0),
        workoutBonusKj = workoutEnergy?.bonusKj ?: 0.0,
        meals = meals,
        weightKg = latest?.weightKg,
        weightWeekDeltaKg = if (latest != null && weekEarlier != null) latest.weightKg - weekEarlier.weightKg else null,
        recentWeightsKg = dailyWeights.takeLast(7).map { it.weightKg },
        workout = workout,
        streak = streakAsOf(data.date, data.loggedDays),
        loggedKinds = buildSet {
            if (data.food.isNotEmpty()) add(LogKind.Food)
            if (weighedInToday) add(LogKind.Weight)
            if (data.workouts.isNotEmpty()) add(LogKind.Workout)
        },
    )
}

/** [loggedDays] should reach back well before the window so streaks aren't truncated. */
fun buildProgressSummary(
    today: LocalDate,
    dayCount: Int,
    window: LogWindow,
    loggedDays: Set<LocalDate> = window.loggedDays(),
): ProgressSummary {
    val kindsByDay = window.kindsByDay()
    val days = (dayCount - 1 downTo 0).map { back ->
        val date = today.minusDays(back.toLong())
        val logged = date in loggedDays
        DayLog(
            date = date,
            logged = logged,
            isToday = date == today,
            milestone = if (logged) runEndingOn(date, loggedDays).takeIf(::isMilestone) else null,
            kinds = kindsByDay[date].orEmpty(),
        )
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
        streak = streakAsOf(today, loggedDays),
    )
}

/** What was logged on each day of this window. */
fun LogWindow.kindsByDay(): Map<LocalDate, Set<LogKind>> {
    val out = mutableMapOf<LocalDate, MutableSet<LogKind>>()
    food.forEach { out.getOrPut(it.day) { mutableSetOf() } += LogKind.Food }
    weights.forEach { out.getOrPut(it.day) { mutableSetOf() } += LogKind.Weight }
    workouts.forEach { out.getOrPut(it.day) { mutableSetOf() } += LogKind.Workout }
    return out
}

/** Days with any entry in this window. */
fun LogWindow.loggedDays(): Set<LocalDate> = buildSet {
    food.forEach { add(it.day) }
    weights.forEach { add(it.day) }
    workouts.forEach { add(it.day) }
}

/** The latest weigh-in for each day, oldest day first. */
internal fun latestPerDay(entries: List<WeightEntry>): List<WeightPoint> =
    entries
        .groupBy { it.day }
        .map { (day, sameDay) -> WeightPoint(day, sameDay.maxBy { it.loggedAt }.weightKg) }
        .sortedBy { it.date }

/** Convenience for previews and tests. Logged days default to the days of the given entries. */
fun todayDataOf(
    date: LocalDate,
    food: List<FoodEntry> = emptyList(),
    workouts: List<WorkoutEntry> = emptyList(),
    weightsNewestFirst: List<WeightEntry> = emptyList(),
    loggedDays: Set<LocalDate> = (food.map { it.day } + workouts.map { it.day } + weightsNewestFirst.map { it.day }).toSet(),
) = TodayData(date, food, workouts, weightsNewestFirst, loggedDays)
