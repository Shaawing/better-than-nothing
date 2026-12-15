package com.shaawing.betterthannothing.data

import com.shaawing.betterthannothing.data.db.MealSlot
import java.time.LocalDate

/** UI-facing summaries. All energy values are kJ, all weights kg (canonical metric). */

data class MealTotal(
    val slot: MealSlot,
    /** Sum of the known (or estimated) energy for this meal. */
    val energyKj: Double,
    /** True if any entry in this meal had no energy at all ("ate a lot, idk"). */
    val hasUnknown: Boolean,
)

data class WorkoutSummary(
    /** Name of the most recent workout today. */
    val name: String,
    /** Total minutes across today's workouts, or null if none had a duration. */
    val totalMinutes: Int?,
    val count: Int,
)

data class TodaySummary(
    val date: LocalDate,
    val targetKj: Double,
    val meals: List<MealTotal>,
    /** Latest weigh-in, which may be from an earlier day. */
    val weightKg: Double?,
    /** Change versus the weigh-in about a week before the latest one. */
    val weightWeekDeltaKg: Double?,
    /** Up to 7 recent daily weights, oldest first, for the sparkline. */
    val recentWeightsKg: List<Double>,
    val workout: WorkoutSummary?,
    /** Any log at all earns today's participation trophy. */
    val anythingLogged: Boolean,
) {
    val consumedKj: Double get() = meals.sumOf { it.energyKj }
}

data class DayLog(val date: LocalDate, val logged: Boolean)

data class WeightPoint(val date: LocalDate, val weightKg: Double)

data class ProgressSummary(
    val days: List<DayLog>,
    /** One point per day that has a weigh-in (that day's latest), oldest first. */
    val weights: List<WeightPoint>,
    /** Average over days with any known food energy; null if there are none. */
    val averageEnergyKj: Double?,
    val workoutCount: Int,
) {
    val loggedCount: Int get() = days.count { it.logged }
    val streak: Int get() = currentStreak(days.map { it.logged })
}

enum class LogKind(val label: String) { Food("Food"), Weight("Weight"), Workout("Workout") }

/**
 * Consecutive logged days ending at the most recent day. If the most recent day
 * (today) isn't logged yet it doesn't break the streak, because the day isn't over.
 */
fun currentStreak(loggedOldestFirst: List<Boolean>): Int {
    val days = if (loggedOldestFirst.lastOrNull() == false) loggedOldestFirst.dropLast(1) else loggedOldestFirst
    return days.asReversed().takeWhile { it }.size
}
