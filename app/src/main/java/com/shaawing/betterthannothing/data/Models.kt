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
    /** Rough energy burned by today's workouts (above resting); null without a weigh-in. */
    val burnedKj: Double? = null,
)

data class TodaySummary(
    val date: LocalDate,
    /** Today's target: the set target plus [workoutBonusKj]. */
    val targetKj: Double,
    val meals: List<MealTotal>,
    /** Latest weigh-in, which may be from an earlier day. */
    val weightKg: Double?,
    /** Change versus the weigh-in about a week before the latest one. */
    val weightWeekDeltaKg: Double?,
    /** Up to 7 recent daily weights, oldest first, for the sparkline. */
    val recentWeightsKg: List<Double>,
    val workout: WorkoutSummary?,
    /** Current streak; counts through yesterday while today is still unlogged. */
    val streak: Int,
    /** Which kinds of thing were logged today: decides the trophy's look. */
    val loggedKinds: Set<LogKind> = emptySet(),
    /** Added to the target for workouts beyond the activity level's usual exercise (0 if none). */
    val workoutBonusKj: Double = 0.0,
) {
    /** Any log at all earns today's participation trophy. */
    val anythingLogged: Boolean get() = loggedKinds.isNotEmpty()

    val consumedKj: Double get() = meals.sumOf { it.energyKj }
}

data class DayLog(
    val date: LocalDate,
    val logged: Boolean,
    val isToday: Boolean = false,
    /** Set when this day's run hit a streak milestone (3, 7, 14…): it gets a star. */
    val milestone: Int? = null,
    /** What was logged that day: decides the trophy's attachments and metal. */
    val kinds: Set<LogKind> = emptySet(),
)

data class WeightPoint(val date: LocalDate, val weightKg: Double)

data class ProgressSummary(
    val days: List<DayLog>,
    /** One point per day that has a weigh-in (that day's latest), oldest first. */
    val weights: List<WeightPoint>,
    /** Average over days with any known food energy; null if there are none. */
    val averageEnergyKj: Double?,
    val workoutCount: Int,
    /** Current streak from the full history, not just this window. */
    val streak: Int,
) {
    val loggedCount: Int get() = days.count { it.logged }
}

enum class LogKind(val label: String) { Food("Food"), Weight("Weight"), Workout("Workout") }
