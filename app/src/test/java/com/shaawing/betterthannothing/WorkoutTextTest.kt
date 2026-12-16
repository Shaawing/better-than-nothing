package com.shaawing.betterthannothing

import com.shaawing.betterthannothing.data.Exercise
import com.shaawing.betterthannothing.data.ExerciseCategory
import com.shaawing.betterthannothing.data.ExerciseKind
import com.shaawing.betterthannothing.ui.log.workoutDetail
import com.shaawing.betterthannothing.units.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WorkoutTextTest {
    private val press = Exercise("t_press", "Press", ExerciseCategory.MACHINES, ExerciseKind.SETS_REPS, 5.0, "x", 3, 10, 40.0)
    private val pushUp = Exercise("t_pu", "Push-up", ExerciseCategory.BODYWEIGHT, ExerciseKind.SETS_REPS, 3.8, "x", 3, 10)
    private val plank = Exercise("t_plank", "Plank", ExerciseCategory.BODYWEIGHT, ExerciseKind.HOLD, 3.8, "x", 3, 30)
    private val run = Exercise("t_run", "Run", ExerciseCategory.CARDIO, ExerciseKind.TIMED, 9.0, "x", defaultMinutes = 30)

    @Test fun setsRepsWithLoad() = assertEquals("3 × 10 · 40 kg", workoutDetail(press, 3, 10, 40.0, null, WeightUnit.KG))
    @Test fun halfKiloLoad() = assertEquals("3 × 8 · 42.5 kg", workoutDetail(press, 3, 8, 42.5, null, WeightUnit.KG))
    @Test fun loadInPounds() = assertEquals("3 × 10 · 22 lb", workoutDetail(press, 3, 10, 10.0, null, WeightUnit.LB))
    @Test fun zeroLoadIsBodyweight() = assertEquals("3 × 10 · Bodyweight", workoutDetail(press, 3, 10, null, null, WeightUnit.KG))
    @Test fun noLoadExerciseHidesLoad() = assertEquals("3 × 10", workoutDetail(pushUp, 3, 10, null, null, WeightUnit.KG))
    @Test fun hold() = assertEquals("3 × 30 s", workoutDetail(plank, 3, 30, null, null, WeightUnit.KG))
    @Test fun weightedHold() = assertEquals(
        "3 × 40 s · 15 kg",
        workoutDetail(com.shaawing.betterthannothing.data.WorkoutCatalog.byId("farmers_carry"), 3, 40, 15.0, null, WeightUnit.KG),
    )
    @Test fun timed() = assertEquals("45 min", workoutDetail(run, null, null, null, 45, WeightUnit.KG))
    @Test fun customWithMinutes() = assertEquals("45 min", workoutDetail(null, null, null, null, 45, WeightUnit.KG))
    @Test fun customWithoutMinutes() = assertNull(workoutDetail(null, null, null, null, null, WeightUnit.KG))
}
