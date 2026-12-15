package com.shaawing.betterthannothing

import com.shaawing.betterthannothing.data.LogKind
import com.shaawing.betterthannothing.data.TodaySummary
import com.shaawing.betterthannothing.data.db.FoodEntry
import com.shaawing.betterthannothing.data.db.MealSlot
import com.shaawing.betterthannothing.data.db.RoughSize
import com.shaawing.betterthannothing.data.recentMeals
import com.shaawing.betterthannothing.data.stepTime
import com.shaawing.betterthannothing.ui.loggedEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

class RecentMealsTest {
    private val day = LocalDate.of(2026, 12, 15)

    private fun food(minute: Long, note: String?, kj: Double = 1_000.0, rough: RoughSize? = null) = FoodEntry(
        day = day,
        loggedAt = Instant.ofEpochSecond(1_800_000_000L + minute * 60),
        meal = MealSlot.LUNCH,
        energyKj = kj,
        isEstimate = rough != null,
        roughSize = rough,
        note = note,
    )

    @Test
    fun dedupesByTrimmedCaseInsensitiveNoteKeepingNewest() {
        val result = recentMeals(
            listOf(
                food(1, "Eggs on toast", 2_100.0),
                food(5, " eggs on TOAST ", 2_400.0),
                food(3, "Pad thai", 3_000.0),
            ),
        )
        assertEquals(listOf("eggs on TOAST", "Pad thai"), result.map { it.note })
        assertEquals(2_400.0, result[0].energyKj, 0.0)
    }

    @Test
    fun skipsBlankNotesAndCapsAtLimitNewestFirst() {
        val entries = (1..10L).map { food(it, "Meal $it") } + food(20, null) + food(21, "   ")
        val result = recentMeals(entries, limit = 6)
        assertEquals(6, result.size)
        assertEquals("Meal 10", result.first().note)
        assertEquals("Meal 5", result.last().note)
    }

    @Test
    fun keepsRoughGuessFlags() {
        val m = recentMeals(listOf(food(1, "Servo pie", 2_500.0, RoughSize.MEAL))).single()
        assertTrue(m.isEstimate)
        assertEquals(RoughSize.MEAL, m.roughSize)
    }

    @Test
    fun stepTimeSnapsToQuarterHoursAndClamps() {
        assertEquals(LocalTime.of(18, 45), stepTime(LocalTime.of(18, 30), +1))
        assertEquals(LocalTime.of(18, 15), stepTime(LocalTime.of(18, 30), -1))
        assertEquals(LocalTime.of(18, 45), stepTime(LocalTime.of(18, 37), +1))
        assertEquals(LocalTime.of(18, 30), stepTime(LocalTime.of(18, 37), -1))
        assertEquals(LocalTime.of(23, 45), stepTime(LocalTime.of(23, 45), +1))
        assertEquals(LocalTime.of(23, 45), stepTime(LocalTime.of(23, 50), +1))
        assertEquals(LocalTime.of(0, 0), stepTime(LocalTime.of(0, 0), -1))
        assertEquals(LocalTime.of(0, 0), stepTime(LocalTime.of(0, 5), -1))
    }

    private fun summary(kinds: Set<LogKind>, streak: Int) =
        TodaySummary(day, 8_700.0, emptyList(), null, null, emptyList(), null, streak, kinds)

    @Test
    fun loggedEventFirstLogEarnsTrophyAndExtendsStreak() {
        val e = loggedEvent(LogKind.Food, 7, summary(emptySet(), streak = 3))
        assertTrue(e.earnedTrophy)
        assertEquals(4, e.streak)
        assertEquals(setOf(LogKind.Food), e.kindsToday)
        assertFalse(e.upgraded)
    }

    @Test
    fun loggedEventNewKindUpgradesAndSameKindDoesNot() {
        val up = loggedEvent(LogKind.Workout, 1, summary(setOf(LogKind.Food), streak = 2))
        assertTrue(up.upgraded)
        assertFalse(up.earnedTrophy)
        val same = loggedEvent(LogKind.Food, 2, summary(setOf(LogKind.Food), streak = 2))
        assertFalse(same.upgraded)
    }
}
