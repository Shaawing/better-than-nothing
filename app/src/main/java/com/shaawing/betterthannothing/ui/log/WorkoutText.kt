package com.shaawing.betterthannothing.ui.log

import com.shaawing.betterthannothing.data.Exercise
import com.shaawing.betterthannothing.data.ExerciseKind
import com.shaawing.betterthannothing.units.WeightUnit
import com.shaawing.betterthannothing.units.editableNumber

/** A load in the user's unit without a pointless ".0": "40 kg", "42.5 kg". */
internal fun formatLoad(kg: Double, unit: WeightUnit): String = "${editableNumber(unit.fromKg(kg), 1)} ${unit.symbol}"

/**
 * One-line summary of a workout's details: "3 × 10 · 40 kg", "3 × 30 s", "45 min", "3 × 10 · Bodyweight".
 * [exercise] is null for custom workouts, which only have a duration (null result = nothing to say).
 */
internal fun workoutDetail(
    exercise: Exercise?,
    sets: Int?,
    reps: Int?,
    loadKg: Double?,
    minutes: Int?,
    weightUnit: WeightUnit,
): String? {
    val timed = minutes?.let { "$it min" }
    if (exercise == null) return timed
    return when (exercise.kind) {
        ExerciseKind.TIMED -> timed
        ExerciseKind.HOLD -> if (sets != null && reps != null) {
            listOfNotNull("$sets × $reps s", loadKg?.takeIf { exercise.usesLoad && it > 0.0 }?.let { formatLoad(it, weightUnit) }).joinToString(" · ")
        } else {
            timed
        }
        ExerciseKind.SETS_REPS -> {
            if (sets == null || reps == null) return timed
            val load = when {
                !exercise.usesLoad -> null
                loadKg == null || loadKg <= 0.0 -> "Bodyweight"
                else -> formatLoad(loadKg, weightUnit)
            }
            listOfNotNull("$sets × $reps", load).joinToString(" · ")
        }
    }
}
