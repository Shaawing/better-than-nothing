package com.shaawing.betterthannothing

import com.shaawing.betterthannothing.data.ActivityLevel
import com.shaawing.betterthannothing.data.EnergyGoal
import com.shaawing.betterthannothing.data.Profile
import com.shaawing.betterthannothing.data.Sex
import com.shaawing.betterthannothing.data.estimateEnergy
import com.shaawing.betterthannothing.units.EnergyUnit
import com.shaawing.betterthannothing.units.HeightUnit
import com.shaawing.betterthannothing.units.formatRoughEnergy
import com.shaawing.betterthannothing.units.snapEnergyKj
import com.shaawing.betterthannothing.units.cmToFeetInches
import com.shaawing.betterthannothing.units.feetInchesToCm
import com.shaawing.betterthannothing.units.formatHeight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class EnergyEstimateTest {
    private val today = LocalDate.of(2026, 12, 16)
    private val me = Profile(heightCm = 178.0, birthYear = 1992, sex = Sex.MALE, activity = ActivityLevel.LIGHT)

    @Test
    fun mifflinStJeorTimesActivity() {
        // BMR = 10×82.9 + 6.25×178 − 5×34 + 5 = 1,776.5 kcal = 7,432.9 kJ; × 1.375 = 10,220 kJ.
        val e = estimateEnergy(me, 82.9, today)!!
        assertEquals(34, e.age)
        assertEquals(7_432.9, e.restingKj, 0.1)
        assertEquals(10_220.2, e.maintenanceKj, 0.1)
        assertEquals(10_220.2, e.targetKj, 0.1) // the UI snaps it to 100 kJ / 25 kcal
        assertFalse(e.floored)
    }

    @Test
    fun goalsAdjustTheTarget() {
        val maintenance = estimateEnergy(me, 82.9, today)!!.targetKj
        assertEquals(maintenance - 500 * 4.184, estimateEnergy(me.copy(goal = EnergyGoal.LOSE), 82.9, today)!!.targetKj, 0.01)
        assertEquals(maintenance + 250 * 4.184, estimateEnergy(me.copy(goal = EnergyGoal.BUILD_MUSCLE), 82.9, today)!!.targetKj, 0.01)
        assertEquals(maintenance, estimateEnergy(me.copy(goal = EnergyGoal.EAT_BETTER), 82.9, today)!!.targetKj, 0.0)
    }

    @Test
    fun femaleConstantIs166KcalLower() {
        val male = estimateEnergy(me, 70.0, today)!!.restingKj
        val female = estimateEnergy(me.copy(sex = Sex.FEMALE), 70.0, today)!!.restingKj
        assertEquals(166 * 4.184, male - female, 0.01)
    }

    @Test
    fun snapsToTheStepperGridInEitherUnit() {
        assertEquals(10_200.0, snapEnergyKj(10_220.2, EnergyUnit.KJ), 0.0)
        assertEquals(2_450 * 4.184, snapEnergyKj(10_220.2, EnergyUnit.KCAL), 0.01) // 2,442.7 kcal → 2,450
        assertEquals("600", formatRoughEnergy(2_500.0, EnergyUnit.KCAL)) // 597.5 kcal
        assertEquals("1,300", formatRoughEnergy(5_500.0, EnergyUnit.KCAL)) // 1,314.5 kcal
    }

    @Test
    fun neverSuggestsBelowRestingBurn() {
        val small = Profile(heightCm = 150.0, birthYear = 1960, sex = Sex.FEMALE, activity = ActivityLevel.SITTING, goal = EnergyGoal.LOSE)
        val e = estimateEnergy(small, 50.0, today)!!
        assertTrue(e.floored)
        assertTrue(e.targetKj >= e.restingKj - 50)
        assertTrue(e.targetKj >= 1_200 * 4.184)
    }

    @Test
    fun needsACompleteProfileAndAWeighIn() {
        assertNull(estimateEnergy(me, null, today))
        assertNull(estimateEnergy(me.copy(activity = null), 80.0, today))
        assertNull(estimateEnergy(Profile(), 80.0, today))
    }

    @Test
    fun feetAndInches() {
        assertEquals(5 to 10, cmToFeetInches(178.0))
        assertEquals(177.8, feetInchesToCm(5, 10), 0.01)
        assertEquals("5′10″", formatHeight(178.0, HeightUnit.FT_IN))
        assertEquals("178 cm", formatHeight(177.8, HeightUnit.CM))
    }
}
