package com.shaawing.betterthannothing.data

import com.shaawing.betterthannothing.units.KJ_PER_KCAL
import java.time.LocalDate
import kotlin.math.max

/*
 * A personal energy estimate from "About you": Mifflin-St Jeor resting burn × an activity
 * factor, plus a goal adjustment. It's a starting point, not a prescription, and is only ever
 * *suggested* (Settings › "Use this"). All enums are stored by name: never rename a constant.
 */

/** Only used to pick the formula's constant. */
enum class Sex(val label: String, val mifflinOffsetKcal: Double) {
    FEMALE("Female", -161.0),
    MALE("Male", 5.0),
}

enum class ActivityLevel(val label: String, val hint: String, val factor: Double) {
    SITTING("Mostly sitting", "Desk job, not much exercise.", 1.2),
    LIGHT("Lightly active", "On your feet a bit, or 1–3 workouts a week.", 1.375),
    ACTIVE("Active", "3–5 workouts a week.", 1.55),
    VERY("Very active", "Hard training most days.", 1.725),
    FULL_SEND("Full send", "Physical job plus training, or twice a day.", 1.9),
}

/** Daily adjustments are round kcal amounts (the default unit). */
enum class EnergyGoal(val label: String, val hint: String, adjustKcal: Double) {
    LOSE("Lose weight", "Under maintenance: about half a kilo a week.", -500.0),
    LOSE_GENTLY("Lose a little", "A smaller deficit: slow and steady.", -250.0),
    TONE_UP("Tone up", "A small deficit: trim a bit of fat, keep the muscle.", -150.0),
    MAINTAIN("Maintain", "Stay roughly where you are.", 0.0),
    EAT_BETTER("Just eat better", "Same amount, better stuff. Maintenance.", 0.0),
    FUEL_TRAINING("Fuel my training", "A bit extra for sport or an event.", 150.0),
    BUILD_MUSCLE("Build muscle", "A small surplus to lift with.", 250.0),
    GAIN("Gain weight", "Over maintenance: about half a kilo a week.", 500.0);

    val adjustKj: Double = adjustKcal * KJ_PER_KCAL
}

/** What the user told us. Everything is optional until they fill it in. Height is canonical cm. */
data class Profile(
    val heightCm: Double? = null,
    val birthYear: Int? = null,
    val sex: Sex? = null,
    val activity: ActivityLevel? = null,
    val goal: EnergyGoal = EnergyGoal.MAINTAIN,
) {
    val isComplete get() = heightCm != null && birthYear != null && sex != null && activity != null

    /** Age this year (may be one high before the birthday, which barely moves the estimate). */
    fun age(today: LocalDate): Int? = birthYear?.let { today.year - it }
}

val HEIGHT_RANGE_CM = 100.0..250.0
const val MIN_AGE = 13
const val MAX_AGE = 100

/** Never suggest eating below this (1,200 kcal), whatever the goal. */
const val ENERGY_ESTIMATE_FLOOR_KJ = 1_200 * KJ_PER_KCAL

data class EnergyEstimate(
    /** Resting burn (BMR). */
    val restingKj: Double,
    /** Resting × activity: roughly what keeps weight steady. */
    val maintenanceKj: Double,
    /** Maintenance + goal, floored. The suggested target (the UI snaps it to the stepper's grid). */
    val targetKj: Double,
    /** True when the goal would have gone below the floor (resting burn or 1,200 kcal). */
    val floored: Boolean,
    val age: Int,
    /** Exercise the activity level budgets per day: maintenance above "Mostly sitting". */
    val usualExerciseKj: Double,
)

/** Null until the profile is complete and there's a weigh-in. */
fun estimateEnergy(profile: Profile, weightKg: Double?, today: LocalDate): EnergyEstimate? {
    if (!profile.isComplete || weightKg == null) return null
    val heightCm = profile.heightCm ?: return null
    val sex = profile.sex ?: return null
    val activity = profile.activity ?: return null
    val age = profile.age(today)?.coerceIn(MIN_AGE, MAX_AGE) ?: return null

    val restingKcal = 10 * weightKg + 6.25 * heightCm - 5 * age + sex.mifflinOffsetKcal
    val restingKj = restingKcal * KJ_PER_KCAL
    val maintenanceKj = restingKj * activity.factor
    val wanted = maintenanceKj + profile.goal.adjustKj
    val floor = max(restingKj, ENERGY_ESTIMATE_FLOOR_KJ)
    val target = max(wanted, floor)
    return EnergyEstimate(
        restingKj = restingKj,
        maintenanceKj = maintenanceKj,
        targetKj = target,
        floored = wanted < floor,
        age = age,
        usualExerciseKj = restingKj * (activity.factor - ActivityLevel.SITTING.factor),
    )
}
