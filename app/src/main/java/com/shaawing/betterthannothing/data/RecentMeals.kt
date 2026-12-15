package com.shaawing.betterthannothing.data

import com.shaawing.betterthannothing.data.db.FoodEntry
import com.shaawing.betterthannothing.data.db.RoughSize
import java.time.LocalTime

const val RECENT_MEALS_LIMIT = 6

/** A previously logged, named meal that can be repeated in one tap. */
data class RecentMeal(
    val note: String,
    val energyKj: Double,
    val isEstimate: Boolean,
    val roughSize: RoughSize?,
)

/**
 * Distinct named meals from [entries] (any order), newest first, at most [limit].
 * Notes are compared trimmed and case-insensitively; the newest entry wins.
 */
fun recentMeals(entries: List<FoodEntry>, limit: Int = RECENT_MEALS_LIMIT): List<RecentMeal> =
    entries
        .sortedByDescending { it.loggedAt }
        .mapNotNull { e ->
            val note = e.note?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            val kj = e.energyKj ?: e.roughSize?.estimateKj ?: return@mapNotNull null
            RecentMeal(note, kj, e.isEstimate, e.roughSize)
        }
        .distinctBy { it.note.lowercase() }
        .take(limit)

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
