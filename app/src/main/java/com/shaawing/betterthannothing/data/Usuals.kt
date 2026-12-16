package com.shaawing.betterthannothing.data

import com.shaawing.betterthannothing.data.db.Favourite
import com.shaawing.betterthannothing.data.db.FoodEntry
import com.shaawing.betterthannothing.data.db.RoughSize
import com.shaawing.betterthannothing.data.db.WorkoutEntry
import java.time.Instant
import java.time.LocalTime

/** How many recents each Recent tab shows. */
const val RECENT_MEALS_LIMIT = 5
const val RECENT_WORKOUTS_LIMIT = 5

/**
 * "Your usuals" for the quick-log sheets: recent and starred meals (one tap logs) and workouts
 * (one tap fills in the form). Favourites are A to Z; recents are newest first.
 */
data class Usuals(
    val recentMeals: List<RecentMeal> = emptyList(),
    val favouriteMeals: List<RecentMeal> = emptyList(),
    val recentWorkouts: List<RecentWorkout> = emptyList(),
    val favouriteWorkouts: List<RecentWorkout> = emptyList(),
) {
    fun isFavourite(meal: RecentMeal) = favouriteMeals.any { it.key == meal.key }
    fun isFavourite(workout: RecentWorkout) = favouriteWorkouts.any { it.key == workout.key }
}

/** Names match case-insensitively and ignoring surrounding spaces ("Pad thai " = "pad thai"). */
fun favouriteKey(name: String): String = name.trim().lowercase()

/** A previously logged, named meal that can be repeated in one tap. */
data class RecentMeal(
    val note: String,
    val energyKj: Double,
    val isEstimate: Boolean,
    val roughSize: RoughSize?,
) {
    val key get() = favouriteKey(note)
}

/** A previously logged workout: tapping it fills in the form (name, duration, exercise details). */
data class RecentWorkout(
    val name: String,
    val durationMinutes: Int?,
    val exerciseId: String? = null,
    val sets: Int? = null,
    val reps: Int? = null,
    val loadKg: Double? = null,
) {
    val key get() = favouriteKey(name)

    fun toLog() = WorkoutLog(name, durationMinutes, exerciseId, sets, reps, loadKg)
}

/**
 * Distinct named meals from [entries] (any order), newest first, at most [limit].
 * Notes are compared trimmed and case-insensitively; the newest entry wins.
 */
fun recentMeals(entries: List<FoodEntry>, limit: Int = RECENT_MEALS_LIMIT): List<RecentMeal> =
    entries
        .sortedByDescending { it.loggedAt }
        .mapNotNull { it.asRecentMeal() }
        .distinctBy { it.key }
        .take(limit)

/** Distinct workouts by name (trimmed, case-insensitive), newest first; the newest duration wins. */
fun recentWorkouts(entries: List<WorkoutEntry>, limit: Int = RECENT_WORKOUTS_LIMIT): List<RecentWorkout> =
    entries
        .sortedByDescending { it.loggedAt }
        .mapNotNull { it.asRecentWorkout() }
        .distinctBy { it.key }
        .take(limit)

fun RecentMeal.toFavourite(at: Instant) = Favourite(
    kind = LogKind.Food, key = key, name = note.trim(),
    energyKj = energyKj, isEstimate = isEstimate, roughSize = roughSize, starredAt = at,
)

fun RecentWorkout.toFavourite(at: Instant) = Favourite(
    kind = LogKind.Workout, key = key, name = name.trim(), durationMinutes = durationMinutes, starredAt = at,
    exerciseId = exerciseId, sets = sets, reps = reps, loadKg = loadKg,
)

/** Null if a food favourite somehow has no energy (food is never logged without it). */
fun Favourite.toMeal(): RecentMeal? = energyKj?.let { RecentMeal(name, it, isEstimate, roughSize) }

fun Favourite.toWorkout() = RecentWorkout(name, durationMinutes, exerciseId, sets, reps, loadKg)

/** A History entry as something that can be starred: named meals and any workout. */
fun FoodEntry.asRecentMeal(): RecentMeal? {
    val name = note?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val kj = energyKj ?: roughSize?.estimateKj ?: return null
    return RecentMeal(name, kj, isEstimate, roughSize)
}

fun WorkoutEntry.asRecentWorkout(): RecentWorkout? =
    name.trim().takeIf { it.isNotEmpty() }?.let { RecentWorkout(it, durationMinutes, exerciseId, sets, reps, loadKg) }

const val TIME_STEP_MINUTES = 15

/**
 * Moves [time] one [TIME_STEP_MINUTES] step earlier or later ([direction] -1 or +1), snapping to
 * the quarter-hour grid. Clamps at 00:00 and 23:45 rather than wrapping past midnight.
 */
fun stepTime(time: LocalTime, direction: Int): LocalTime {
    val minutes = time.hour * 60 + time.minute
    val onGrid = minutes % TIME_STEP_MINUTES == 0 && time.second == 0 && time.nano == 0
    val snapped = when {
        direction > 0 -> (minutes / TIME_STEP_MINUTES + 1) * TIME_STEP_MINUTES
        onGrid -> minutes - TIME_STEP_MINUTES
        else -> (minutes / TIME_STEP_MINUTES) * TIME_STEP_MINUTES
    }
    val last = 24 * 60 - TIME_STEP_MINUTES
    return LocalTime.of(0, 0).plusMinutes(snapped.coerceIn(0, last).toLong())
}
