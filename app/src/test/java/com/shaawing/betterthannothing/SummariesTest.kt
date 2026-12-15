package com.shaawing.betterthannothing

import com.shaawing.betterthannothing.data.LogWindow
import com.shaawing.betterthannothing.data.SampleData
import com.shaawing.betterthannothing.data.buildProgressSummary
import com.shaawing.betterthannothing.data.buildTodaySummary
import com.shaawing.betterthannothing.data.db.FoodEntry
import com.shaawing.betterthannothing.data.db.MealSlot
import com.shaawing.betterthannothing.data.db.WeightEntry
import com.shaawing.betterthannothing.data.db.WorkoutEntry
import com.shaawing.betterthannothing.data.todayDataOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

class SummariesTest {
    private val today = LocalDate.of(2026, 12, 15)
    private fun at(day: LocalDate, hour: Int) = day.atTime(LocalTime.of(hour, 0)).toInstant(ZoneOffset.UTC)

    private fun food(day: LocalDate, meal: MealSlot, kj: Double?, hour: Int = 12) =
        FoodEntry(day = day, loggedAt = at(day, hour), meal = meal, energyKj = kj)

    private fun weight(day: LocalDate, kg: Double, hour: Int = 7) =
        WeightEntry(day = day, loggedAt = at(day, hour), weightKg = kg)

    @Test
    fun emptyDayEarnsNoTrophy() {
        val s = buildTodaySummary(todayDataOf(today), targetKj = 8_700.0)
        assertFalse(s.anythingLogged)
        assertEquals(0.0, s.consumedKj, 0.0)
        assertNull(s.weightKg)
        assertNull(s.workout)
    }

    @Test
    fun unknownFoodStillCountsAsALog() {
        val s = buildTodaySummary(
            todayDataOf(today, food = listOf(food(today, MealSlot.DINNER, kj = null))),
            targetKj = 8_700.0,
        )
        assertTrue(s.anythingLogged)
        assertEquals(1, s.meals.size)
        assertTrue(s.meals.single().hasUnknown)
        assertEquals(0.0, s.consumedKj, 0.0)
    }

    @Test
    fun mealsAreGroupedInDayOrder() {
        val s = buildTodaySummary(
            todayDataOf(
                today,
                food = listOf(
                    food(today, MealSlot.SNACKS, 500.0, hour = 15),
                    food(today, MealSlot.BREKKIE, 1_200.0, hour = 8),
                    food(today, MealSlot.SNACKS, 300.0, hour = 16),
                ),
            ),
            targetKj = 8_700.0,
        )
        assertEquals(listOf(MealSlot.BREKKIE, MealSlot.SNACKS), s.meals.map { it.slot })
        assertEquals(800.0, s.meals.last().energyKj, 0.0)
        assertEquals(2_000.0, s.consumedKj, 0.0)
    }

    @Test
    fun oldWeighInShowsButDoesNotEarnTodaysTrophy() {
        val s = buildTodaySummary(
            todayDataOf(today, weightsNewestFirst = listOf(weight(today.minusDays(3), 80.0))),
            targetKj = 8_700.0,
        )
        assertEquals(80.0, s.weightKg!!, 0.0)
        assertFalse(s.anythingLogged)
        assertNull(s.weightWeekDeltaKg)
    }

    @Test
    fun weeklyDeltaComparesWithAWeekBeforeTheLatestWeighIn() {
        val weights = listOf(
            weight(today, 82.0),
            weight(today.minusDays(5), 82.5),
            weight(today.minusDays(8), 83.0),
            weight(today.minusDays(10), 84.0),
        )
        val s = buildTodaySummary(todayDataOf(today, weightsNewestFirst = weights), targetKj = 8_700.0)
        assertEquals(-1.0, s.weightWeekDeltaKg!!, 1e-9)
        assertEquals(listOf(84.0, 83.0, 82.5, 82.0), s.recentWeightsKg)
    }

    @Test
    fun workoutsAreSummarised() {
        val s = buildTodaySummary(
            todayDataOf(
                today,
                workouts = listOf(
                    WorkoutEntry(day = today, loggedAt = at(today, 7), name = "Run", durationMinutes = 30),
                    WorkoutEntry(day = today, loggedAt = at(today, 18), name = "Push day", durationMinutes = null),
                ),
            ),
            targetKj = 8_700.0,
        )
        val w = s.workout!!
        assertEquals("Push day", w.name)
        assertEquals(2, w.count)
        assertEquals(30, w.totalMinutes)
    }

    @Test
    fun progressMarksLoggedDaysAndAveragesOnlyKnownEnergy() {
        val from = today.minusDays(13)
        val window = LogWindow(
            from = from,
            to = today,
            food = listOf(
                food(today, MealSlot.LUNCH, 6_000.0),
                food(today.minusDays(1), MealSlot.LUNCH, 8_000.0),
                food(today.minusDays(2), MealSlot.DINNER, null),
            ),
            weights = listOf(weight(today.minusDays(5), 80.0, hour = 7), weight(today.minusDays(5), 79.8, hour = 20)),
            workouts = emptyList(),
        )
        val p = buildProgressSummary(today, 14, window)
        assertEquals(14, p.days.size)
        assertEquals(from, p.days.first().date)
        assertEquals(4, p.loggedCount)
        assertEquals(3, p.streak)
        assertEquals(7_000.0, p.averageEnergyKj!!, 0.0)
        assertEquals(1, p.weights.size)
        assertEquals(79.8, p.weights.single().weightKg, 0.0) // latest that day
    }

    @Test
    fun sampleDataMatchesTheMockup() {
        val s = SampleData.todaySummary(today)
        assertEquals(6_860.0, s.consumedKj, 0.0)
        assertEquals(82.7, s.weightKg!!, 0.0)
        assertEquals("Push day", s.workout!!.name)

        val p = SampleData.progressSummary(today)
        assertEquals(11, p.loggedCount)
        assertEquals(4, p.streak)
        assertEquals(6, p.workoutCount)
    }
}
