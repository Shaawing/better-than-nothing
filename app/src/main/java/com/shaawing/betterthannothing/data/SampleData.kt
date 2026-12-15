package com.shaawing.betterthannothing.data

import com.shaawing.betterthannothing.data.db.FoodEntry
import com.shaawing.betterthannothing.data.db.MealSlot
import com.shaawing.betterthannothing.data.db.RoughSize
import com.shaawing.betterthannothing.data.db.WeightEntry
import com.shaawing.betterthannothing.data.db.WorkoutEntry
import com.shaawing.betterthannothing.data.settings.DEFAULT_ENERGY_TARGET_KJ
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * Two weeks of believable logs ending on a given day. Used by Settings ›
 * "Fill with sample data" and by Compose previews. Today matches the Diner mockup.
 */
object SampleData {

    data class Entries(
        val food: List<FoodEntry>,
        val weights: List<WeightEntry>,
        val workouts: List<WorkoutEntry>,
    )

    /** Oldest first; '0' days have no logs at all (missed trophies). */
    private const val LOGGED_PATTERN = "11011101101111"

    private val weightsKg = listOf(
        84.4, 84.3, 84.2, 84.3, 83.9, 83.8, 83.9,
        83.5, 83.4, 83.5, 83.1, 83.0, 82.9, 82.7,
    )

    private val workoutDays = mapOf(
        // Keys are indexes into LOGGED_PATTERN and must be '1' days.
        1 to ("Pull day" to 40), 4 to ("Legs" to 50), 7 to ("Run" to 30),
        8 to ("Push day" to 45), 11 to ("Pull day" to null), 13 to ("Push day" to 45),
    )

    /** [includeToday] = false leaves today unlogged (streak at risk), to try the first-log moment. */
    fun entries(today: LocalDate, zone: ZoneId = ZoneId.systemDefault(), includeToday: Boolean = true): Entries {
        val food = mutableListOf<FoodEntry>()
        val weights = mutableListOf<WeightEntry>()
        val workouts = mutableListOf<WorkoutEntry>()
        val lastIndex = LOGGED_PATTERN.lastIndex

        LOGGED_PATTERN.forEachIndexed { i, flag ->
            if (flag != '1' || (i == lastIndex && !includeToday)) return@forEachIndexed
            val day = today.minusDays((lastIndex - i).toLong())
            fun at(hour: Int, minute: Int = 0) = day.atTime(LocalTime.of(hour, minute)).atZone(zone).toInstant()

            // Skip a few weigh-ins so the shelf shows a mix of bronze, silver and gold.
            if (i !in setOf(1, 4, 10)) {
                weights += WeightEntry(day = day, loggedAt = at(7, 5), weightKg = weightsKg[i])
            }

            if (i == lastIndex) {
                // Today: matches the mockup (6,860 kJ so far, no dinner yet).
                food += FoodEntry(day = day, loggedAt = at(8), meal = MealSlot.BREKKIE, energyKj = 1_760.0)
                food += FoodEntry(day = day, loggedAt = at(12, 30), meal = MealSlot.LUNCH, energyKj = 3_260.0)
                food += FoodEntry(day = day, loggedAt = at(15), meal = MealSlot.SNACKS, energyKj = 1_840.0)
            } else {
                val wobble = ((i * 37) % 9 - 4) * 120.0
                food += FoodEntry(day = day, loggedAt = at(8), meal = MealSlot.BREKKIE, energyKj = 1_800.0 + wobble)
                food += FoodEntry(day = day, loggedAt = at(12, 30), meal = MealSlot.LUNCH, energyKj = 2_900.0)
                if (i == 5) {
                    // A rough guess, to show it still counts.
                    food += FoodEntry(
                        day = day,
                        loggedAt = at(19),
                        meal = MealSlot.DINNER,
                        energyKj = RoughSize.UNKNOWN.estimateKj,
                        isEstimate = true,
                        roughSize = RoughSize.UNKNOWN,
                    )
                } else {
                    food += FoodEntry(day = day, loggedAt = at(19), meal = MealSlot.DINNER, energyKj = 3_400.0 - wobble)
                }
            }

            workoutDays[i]?.let { (name, minutes) ->
                workouts += WorkoutEntry(day = day, loggedAt = at(17, 30), name = name, durationMinutes = minutes)
            }
        }
        return Entries(food, weights, workouts)
    }

    // --- Preview helpers ---

    fun todaySummary(today: LocalDate = LocalDate.now()): TodaySummary {
        val e = entries(today)
        return buildTodaySummary(
            todayDataOf(
                date = today,
                food = e.food.filter { it.day == today },
                workouts = e.workouts.filter { it.day == today },
                weightsNewestFirst = e.weights.sortedByDescending { it.loggedAt },
                loggedDays = (e.food.map { it.day } + e.weights.map { it.day } + e.workouts.map { it.day }).toSet(),
            ),
            targetKj = DEFAULT_ENERGY_TARGET_KJ,
        )
    }

    fun progressSummary(today: LocalDate = LocalDate.now()): ProgressSummary {
        val e = entries(today)
        return buildProgressSummary(today, 14, LogWindow(today.minusDays(13), today, e.food, e.weights, e.workouts))
    }
}
