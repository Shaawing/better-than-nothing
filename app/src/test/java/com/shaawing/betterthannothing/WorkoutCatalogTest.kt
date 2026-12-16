package com.shaawing.betterthannothing

import com.shaawing.betterthannothing.data.ExerciseCategory
import com.shaawing.betterthannothing.data.ExerciseKind
import com.shaawing.betterthannothing.data.WorkoutCatalog
import com.shaawing.betterthannothing.data.WorkoutLog
import com.shaawing.betterthannothing.data.burnKj
import com.shaawing.betterthannothing.data.estimatedMinutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The catalogue's ids are stored with workouts, and its numbers drive the energy maths. */
class WorkoutCatalogTest {
    private val all = WorkoutCatalog.all

    @Test
    fun idsAreUniqueAndStable() {
        assertEquals(all.size, all.map { it.id }.toSet().size)
        all.forEach { assertTrue(it.id, it.id.matches(Regex("[a-z0-9_]+"))) }
    }

    @Test
    fun everyCategoryHasExercises() {
        ExerciseCategory.entries.forEach { assertTrue(it.label, WorkoutCatalog.inCategory(it).isNotEmpty()) }
    }

    @Test
    fun valuesAreSensible() {
        all.forEach { e ->
            assertTrue("${e.id} MET ${e.met}", e.met in 1.5..16.0)
            assertTrue("${e.id} code", e.compendiumCode.matches(Regex("\\d{5}")))
            when (e.kind) {
                ExerciseKind.SETS_REPS, ExerciseKind.HOLD -> {
                    assertNotNull("${e.id} sets", e.defaultSets)
                    assertNotNull("${e.id} reps", e.defaultReps)
                }
                ExerciseKind.TIMED -> assertNotNull("${e.id} minutes", e.defaultMinutes)
            }
            e.defaultLoadKg?.let { assertTrue("${e.id} load", it in 1.0..300.0) }
        }
    }

    @Test
    fun everyExerciseHasAGroup() {
        all.forEach { assertTrue("${it.id} has no group", WorkoutCatalog.groupOf(it) != "Other") }
        assertEquals(listOf("Golf", "Racquet", "Team", "Outdoors", "Mind & body"), WorkoutCatalog.grouped(ExerciseCategory.SPORT).map { it.first })
    }

    @Test
    fun golfRoundsWhenWalked() {
        val eighteen = WorkoutCatalog.byId("golf_18_walk")!!
        val nine = WorkoutCatalog.byId("golf_9_walk")!!
        assertEquals(ExerciseKind.TIMED, eighteen.kind)
        assertTrue(eighteen.defaultMinutes!! in 180..300)
        assertTrue(nine.defaultMinutes!! in 90..150)
    }

    @Test
    fun setsAndRepsEstimateTimeIncludingRests() {
        val e = all.first { it.kind == ExerciseKind.SETS_REPS }
        val minutes = e.estimatedMinutes(3, 10, null)
        assertEquals(3 * (10 * e.secondsPerRep + e.restSeconds) / 60.0, minutes, 0.001)
        // A logged duration always wins.
        assertEquals(20.0, e.estimatedMinutes(3, 10, 20), 0.0)
        // Burn uses the exercise's MET, not a name match.
        val burn = WorkoutLog(e.name, exerciseId = e.id, sets = 3, reps = 10).burnKj(80.0)
        assertEquals((e.met - 1) * 80.0 * minutes / 60.0 * 4.184, burn, 0.01)
    }
}
