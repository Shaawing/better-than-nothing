package com.shaawing.betterthannothing.data

import com.shaawing.betterthannothing.data.db.WorkoutEntry
import com.shaawing.betterthannothing.units.KJ_PER_KCAL
import java.time.LocalDate
import kotlin.math.max
import kotlin.math.roundToInt

/*
 * Rough energy burned by logged workouts, and how it tops up the day's target.
 *
 * The chosen activity level already budgets "usual" exercise into the target. A day's logged
 * workouts only ever *add* what goes beyond that budget: logging a workout never lowers the
 * target (that would make logging cost you something).
 */

/** Typical METs by keyword (Compendium of Physical Activities, rounded). First match wins. */
private val MetsByKeyword: List<Pair<List<String>, Double>> = listOf(
    listOf("walk", "stroll") to 3.5,
    listOf("yoga", "stretch", "pilates", "mobility") to 3.0,
    listOf("hike", "bushwalk") to 6.0,
    listOf("jog") to 7.0,
    listOf("run", "sprint", "parkrun") to 9.8,
    listOf("cycl", "bike", "ride", "spin") to 7.5,
    listOf("swim", "laps") to 7.0,
    listOf("row") to 7.0,
    listOf("hiit", "circuit", "crossfit", "bootcamp", "boxing") to 8.0,
    listOf("climb", "boulder") to 8.0,
    listOf("dance", "zumba") to 5.0,
    listOf("tennis", "footy", "football", "soccer", "basketball", "netball", "squash", "rugby", "cricket", "sport") to 7.0,
    listOf("gym", "weights", "lift", "push", "pull", "legs", "upper", "lower", "chest", "back", "arms", "shoulders", "squat", "deadlift", "bench") to 5.0,
)

/** Anything we don't recognise counts as moderate effort. */
const val DEFAULT_MET = 5.0

/** A workout logged without a duration counts as this long. */
const val DEFAULT_WORKOUT_MINUTES = 30

/** MET for a free-text workout name, matched on the start of each word ("Long run", "Cycling"). */
fun metFor(name: String): Double {
    val words = name.lowercase().split(Regex("[^a-z]+")).filter { it.isNotEmpty() }
    return MetsByKeyword.firstOrNull { (keys, _) -> words.any { w -> keys.any { w.startsWith(it) } } }?.second ?: DEFAULT_MET
}

/**
 * Energy burned *above resting* (resting is already in maintenance), in kJ. A catalogue
 * exercise uses its Compendium MET and, for sets × reps, an estimated time; anything else is
 * matched by name and counts [minutes] (30 if not given).
 */
fun workoutBurnKj(
    name: String,
    minutes: Int?,
    weightKg: Double,
    exerciseId: String? = null,
    sets: Int? = null,
    reps: Int? = null,
): Double {
    val exercise = WorkoutCatalog.byId(exerciseId)
    val met = exercise?.met ?: metFor(name)
    val mins = exercise?.estimatedMinutes(sets, reps, minutes) ?: (minutes ?: DEFAULT_WORKOUT_MINUTES).toDouble()
    return (met - 1.0) * weightKg * (mins / 60.0) * KJ_PER_KCAL
}

fun WorkoutEntry.burnKj(weightKg: Double) = workoutBurnKj(name, durationMinutes, weightKg, exerciseId, sets, reps)

fun WorkoutLog.burnKj(weightKg: Double) = workoutBurnKj(name, minutes, weightKg, exerciseId, sets, reps)

data class WorkoutEnergy(
    /** Everything logged today burned (rough). */
    val burnedKj: Double,
    /** Exercise the activity level already budgets per day; null without a complete profile. */
    val usualKj: Double?,
    /** What's added to today's target: burned beyond usual, rounded to 50 kcal, never negative. */
    val bonusKj: Double,
)

/** Null when there are no workouts or no weigh-in to work from. */
fun workoutEnergy(workouts: List<WorkoutEntry>, profile: Profile, weightKg: Double?, today: LocalDate): WorkoutEnergy? {
    if (workouts.isEmpty() || weightKg == null) return null
    val burned = workouts.sumOf { it.burnKj(weightKg) }
    // Without a profile there's no activity level to compare against, so the target is left alone.
    val usual = estimateEnergy(profile, weightKg, today)?.usualExerciseKj
    val step = 50 * KJ_PER_KCAL
    val bonus = if (usual == null) 0.0 else (max(0.0, burned - usual) / step).roundToInt() * step
    return WorkoutEnergy(burned, usual, bonus)
}
