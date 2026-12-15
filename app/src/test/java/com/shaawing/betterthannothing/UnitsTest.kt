package com.shaawing.betterthannothing

import com.shaawing.betterthannothing.data.StreakTier
import com.shaawing.betterthannothing.data.isMilestone
import com.shaawing.betterthannothing.data.nothingYetCopy
import com.shaawing.betterthannothing.data.rewardCopy
import com.shaawing.betterthannothing.data.runEndingOn
import com.shaawing.betterthannothing.data.streakAsOf
import org.junit.Assert.assertTrue
import kotlin.random.Random
import com.shaawing.betterthannothing.units.DistanceUnit
import com.shaawing.betterthannothing.units.EnergyUnit
import com.shaawing.betterthannothing.units.HeightUnit
import com.shaawing.betterthannothing.units.UnitPreferences
import com.shaawing.betterthannothing.units.WeightUnit
import com.shaawing.betterthannothing.units.formatEnergy
import com.shaawing.betterthannothing.units.formatShortDate
import com.shaawing.betterthannothing.units.formatWeight
import com.shaawing.betterthannothing.units.formatWeightDelta
import com.shaawing.betterthannothing.units.editableNumber
import com.shaawing.betterthannothing.units.parsePositiveNumber
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class UnitsTest {

    @Test
    fun defaultsAreAustralianStandard() {
        val defaults = UnitPreferences()
        assertEquals(WeightUnit.KG, defaults.weight)
        assertEquals(EnergyUnit.KJ, defaults.energy)
        assertEquals(HeightUnit.CM, defaults.height)
        assertEquals(DistanceUnit.KM, defaults.distance)
    }

    @Test
    fun energyConvertsBetweenKilojoulesAndCalories() {
        assertEquals(1639.58, EnergyUnit.KCAL.fromKj(6860.0), 0.01)
        assertEquals(4184.0, EnergyUnit.KCAL.toKj(1000.0), 1e-9)
        assertEquals(6860.0, EnergyUnit.KCAL.toKj(EnergyUnit.KCAL.fromKj(6860.0)), 1e-9)
    }

    @Test
    fun weightRoundTripsThroughPounds() {
        assertEquals(182.32, WeightUnit.LB.fromKg(82.7), 0.01)
        assertEquals(82.7, WeightUnit.LB.toKg(WeightUnit.LB.fromKg(82.7)), 1e-9)
    }

    @Test
    fun formatsWithAustralianConventions() {
        assertEquals("6,860", formatEnergy(6860.0, EnergyUnit.KJ))
        assertEquals("1,640", formatEnergy(6860.0, EnergyUnit.KCAL))
        assertEquals("82.7", formatWeight(82.7, WeightUnit.KG))
        assertEquals("182.3", formatWeight(82.7, WeightUnit.LB))
        assertEquals("15 Dec", formatShortDate(LocalDate.of(2026, 12, 15)))
    }

    @Test
    fun formatsWeightDeltaWithSign() {
        assertEquals("−0.2", formatWeightDelta(-0.2, WeightUnit.KG))
        assertEquals("+1.5", formatWeightDelta(1.5, WeightUnit.KG))
        assertEquals("±0.0", formatWeightDelta(-0.01, WeightUnit.KG))
    }

    @Test
    fun parsesTypedNumbersLeniently() {
        assertEquals(1500.0, parsePositiveNumber("1,500")!!, 0.0)
        assertEquals(82.7, parsePositiveNumber(" 82.7 ")!!, 0.0)
        assertNull(parsePositiveNumber(""))
        assertNull(parsePositiveNumber("0"))
        assertNull(parsePositiveNumber("-3"))
        assertNull(parsePositiveNumber("abc"))
    }

    @Test
    fun editableNumbersDropTrailingZeros() {
        assertEquals("82.7", editableNumber(82.7, 1))
        assertEquals("83", editableNumber(83.0, 1))
        assertEquals("182.3", editableNumber(182.32, 1))
    }

    private val today = LocalDate.of(2026, 12, 15)
    private fun daysAgo(vararg n: Long) = n.map { today.minusDays(it) }.toSet()

    @Test
    fun streakCountsConsecutiveDaysEndingToday() {
        assertEquals(4, streakAsOf(today, daysAgo(0, 1, 2, 3, 5)))
        assertEquals(0, streakAsOf(today, emptySet()))
    }

    @Test
    fun unloggedTodayDoesNotBreakTheStreak() {
        // Today isn't logged yet, but the day isn't over.
        assertEquals(2, streakAsOf(today, daysAgo(1, 2, 4)))
        // Yesterday missed as well: streak is gone.
        assertEquals(0, streakAsOf(today, daysAgo(2, 3)))
    }

    @Test
    fun streaksAreNotCappedByAWindow() {
        assertEquals(45, streakAsOf(today, (0L until 45L).map { today.minusDays(it) }.toSet()))
    }

    @Test
    fun streakTiersEscalate() {
        assertEquals(StreakTier.None, StreakTier.of(0))
        assertEquals(StreakTier.Spark, StreakTier.of(2))
        assertEquals(StreakTier.Flame, StreakTier.of(3))
        assertEquals(StreakTier.Blaze, StreakTier.of(13))
        assertEquals(StreakTier.Bonfire, StreakTier.of(14))
        assertEquals(StreakTier.Inferno, StreakTier.of(99))
        assertEquals(StreakTier.Legend, StreakTier.of(365))
    }

    @Test
    fun nothingYetCopyIsStableForADayAndMentionsTheStreak() {
        assertEquals(nothingYetCopy(today, 0), nothingYetCopy(today, 0))
        assertTrue(nothingYetCopy(today, 5).line.contains("5-day streak"))
        assertTrue(!nothingYetCopy(today, 1).line.contains("streak"))
    }

    @Test
    fun milestonesGetTheirOwnCopy() {
        assertTrue(isMilestone(7))
        assertEquals("7-day streak!", rewardCopy(7).title)
        assertEquals("Trophy earned!", rewardCopy(5, Random(1)).title)
        assertEquals(0, runEndingOn(today, daysAgo(1, 2)))
        assertEquals(2, runEndingOn(today.minusDays(1), daysAgo(1, 2)))
    }
}
