package com.shaawing.betterthannothing

import com.shaawing.betterthannothing.data.currentStreak
import com.shaawing.betterthannothing.units.DistanceUnit
import com.shaawing.betterthannothing.units.EnergyUnit
import com.shaawing.betterthannothing.units.HeightUnit
import com.shaawing.betterthannothing.units.UnitPreferences
import com.shaawing.betterthannothing.units.WeightUnit
import com.shaawing.betterthannothing.units.formatEnergy
import com.shaawing.betterthannothing.units.formatShortDate
import com.shaawing.betterthannothing.units.formatWeight
import com.shaawing.betterthannothing.units.formatWeightDelta
import org.junit.Assert.assertEquals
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
    fun streakCountsConsecutiveDaysEndingToday() {
        assertEquals(4, currentStreak(listOf(true, false, true, true, true, true)))
        assertEquals(0, currentStreak(emptyList()))
    }

    @Test
    fun unloggedTodayDoesNotBreakTheStreak() {
        // Today (last) isn't logged yet, but the day isn't over.
        assertEquals(2, currentStreak(listOf(false, true, true, false)))
        // Yesterday missed as well: streak is gone.
        assertEquals(0, currentStreak(listOf(true, true, false, false)))
    }
}
