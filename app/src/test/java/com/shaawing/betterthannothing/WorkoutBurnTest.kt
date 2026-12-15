package com.shaawing.betterthannothing

import com.shaawing.betterthannothing.data.ActivityLevel
import com.shaawing.betterthannothing.data.DEFAULT_MET
import com.shaawing.betterthannothing.data.Profile
import com.shaawing.betterthannothing.data.Sex
import com.shaawing.betterthannothing.data.TodayData
import com.shaawing.betterthannothing.data.buildTodaySummary
import com.shaawing.betterthannothing.data.db.WeightEntry
import com.shaawing.betterthannothing.data.db.WorkoutEntry
import com.shaawing.betterthannothing.data.metFor
import com.shaawing.betterthannothing.data.workoutBurnKj
import com.shaawing.betterthannothing.data.workoutEnergy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class WorkoutBurnTest {
    private val today = LocalDate.of(2026, 12, 16)
    private val me = Profile(heightCm = 178.0, birthYear = 1992, sex = Sex.MALE, activity = ActivityLevel.LIGHT)

    private fun workout(name: String, minutes: Int?) =
        WorkoutEntry(day = today, loggedAt = Instant.EPOCH, name = name, durationMinutes = minutes)

    @Test
    fun matchesKeywordsAtTheStartOfWords() {
        assertEquals(9.8, metFor("Long run"), 0.0)
        assertEquals(7.5, metFor("Cycling to work"), 0.0)
        assertEquals(5.0, metFor("Push day"), 0.0)
        assertEquals(3.5, metFor("Walk"), 0.0)
        assertEquals(DEFAULT_MET, metFor("Brunch"), 0.0) // "run" inside a word doesn't count
        assertEquals(DEFAULT_MET, metFor("Something new"), 0.0)
    }

    @Test
    fun burnIsAboveRestingAndDefaultsToThirtyMinutes() {
        // (9.8 − 1) × 82.9 kg × 1 h = 729.5 kcal = 3,052 kJ.
        assertEquals(3_052.4, workoutBurnKj("Run", 60, 82.9), 0.5)
        assertEquals(workoutBurnKj("Gym", 30, 80.0), workoutBurnKj("Gym", null, 80.0), 0.0)
    }

    @Test
    fun onlyAddsWhatGoesBeyondTheUsualExercise() {
        // Lightly active budgets ~1,300 kJ/day of exercise for this profile.
        val yoga = workoutEnergy(listOf(workout("Yoga", 30)), me, 82.9, today)!!
        assertEquals(0.0, yoga.bonusKj, 0.0) // covered: never lowers the target
        val run = workoutEnergy(listOf(workout("Run", 60)), me, 82.9, today)!!
        assertTrue(run.usualKj!! in 1_250.0..1_350.0)
        assertEquals(400 * 4.184, run.bonusKj, 0.01) // 3,052 − 1,301 kJ = 419 kcal, rounded to 50 kcal
    }

    @Test
    fun noProfileOrWeighInMeansNoTopUp() {
        assertEquals(0.0, workoutEnergy(listOf(workout("Run", 60)), Profile(), 82.9, today)!!.bonusKj, 0.0)
        assertNull(workoutEnergy(listOf(workout("Run", 60)), me, null, today))
        assertNull(workoutEnergy(emptyList(), me, 82.9, today))
    }

    @Test
    fun todaySummaryAddsTheBonusToTheTarget() {
        val data = TodayData(
            date = today,
            food = emptyList(),
            workouts = listOf(workout("Run", 60)),
            recentWeightsNewestFirst = listOf(WeightEntry(day = today, loggedAt = Instant.EPOCH, weightKg = 82.9)),
            loggedDays = setOf(today),
        )
        val summary = buildTodaySummary(data, 10_200.0, me)
        assertEquals(400 * 4.184, summary.workoutBonusKj, 0.01)
        assertEquals(10_200.0 + 400 * 4.184, summary.targetKj, 0.01)
        assertEquals(3_052.4, summary.workout!!.burnedKj!!, 0.5)
        // Without a profile, the target is exactly what was set.
        assertEquals(10_200.0, buildTodaySummary(data, 10_200.0).targetKj, 0.0)
    }
}
