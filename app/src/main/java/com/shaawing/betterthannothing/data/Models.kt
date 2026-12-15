package com.shaawing.betterthannothing.data

import java.time.LocalDate

/** All energy values are kJ, all weights kg (canonical metric). */
data class Meal(val name: String, val energyKj: Double)

data class WorkoutSummary(val name: String, val minutes: Int, val exercises: Int)

data class TodaySummary(
    val date: LocalDate,
    val targetKj: Double,
    val meals: List<Meal>,
    val weightKg: Double?,
    val weightWeekDeltaKg: Double?,
    val recentWeightsKg: List<Double>,
    val workout: WorkoutSummary?,
) {
    val consumedKj: Double get() = meals.sumOf { it.energyKj }

    /** Any log at all earns today's participation trophy. */
    val anythingLogged: Boolean get() = meals.isNotEmpty() || weightKg != null || workout != null
}

data class DayLog(val date: LocalDate, val logged: Boolean)

data class ProgressSummary(
    val days: List<DayLog>,
    val weightsKg: List<Double>,
    val averageEnergyKj: Double,
    val workoutCount: Int,
) {
    val loggedCount: Int get() = days.count { it.logged }
    val streak: Int get() = currentStreak(days.map { it.logged })
}

enum class LogKind(val label: String) { Food("Food"), Weight("Weight"), Workout("Workout") }

/** Consecutive logged days, counting back from the most recent day. */
fun currentStreak(loggedOldestFirst: List<Boolean>): Int =
    loggedOldestFirst.asReversed().takeWhile { it }.size
