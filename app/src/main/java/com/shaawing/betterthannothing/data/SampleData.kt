package com.shaawing.betterthannothing.data

import java.time.LocalDate

/** Mock data for the UI until Room storage is wired up. */
object SampleData {

    private val twoWeeksOfWeightsKg = listOf(
        84.4, 84.3, 84.2, 84.3, 83.9, 83.8, 83.9,
        83.5, 83.4, 83.5, 83.1, 83.0, 82.9, 82.7,
    )

    private const val LOGGED_PATTERN = "11011101101111"

    fun today(date: LocalDate = LocalDate.now()) = TodaySummary(
        date = date,
        targetKj = 9_200.0,
        meals = listOf(
            Meal("Brekkie", 1_760.0),
            Meal("Lunch", 3_260.0),
            Meal("Snacks", 1_840.0),
        ),
        weightKg = twoWeeksOfWeightsKg.last(),
        weightWeekDeltaKg = twoWeeksOfWeightsKg.last() - twoWeeksOfWeightsKg[twoWeeksOfWeightsKg.size - 8],
        recentWeightsKg = twoWeeksOfWeightsKg.takeLast(7),
        workout = WorkoutSummary(name = "Push day", minutes = 45, exercises = 6),
    )

    fun progress(today: LocalDate = LocalDate.now()) = ProgressSummary(
        days = LOGGED_PATTERN.mapIndexed { i, c ->
            DayLog(date = today.minusDays((LOGGED_PATTERN.length - 1 - i).toLong()), logged = c == '1')
        },
        weightsKg = twoWeeksOfWeightsKg,
        averageEnergyKj = 8_290.0,
        workoutCount = 6,
    )
}
