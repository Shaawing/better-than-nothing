package com.shaawing.betterthannothing.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.shaawing.betterthannothing.data.LogKind
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

/*
 * Canonical storage units: energy in kJ, weight in kg, durations in minutes.
 * `day` is the local calendar day the entry belongs to (indexed for per-day queries);
 * `loggedAt` is the exact moment it was logged.
 * Room stores enums by name, so never rename an enum constant without a migration.
 */

enum class MealSlot(val label: String, /** Used as the time when backfilling a past day. */ val typicalTime: LocalTime) {
    BREKKIE("Brekkie", LocalTime.of(8, 0)),
    LUNCH("Lunch", LocalTime.of(12, 30)),
    DINNER("Dinner", LocalTime.of(18, 30)),
    SNACKS("Snacks", LocalTime.of(15, 0));

    companion object {
        /** Best guess from the time of day, so the user never has to pick. */
        fun forTime(time: LocalTime): MealSlot = when (time.hour) {
            in 4..10 -> BREKKIE
            in 11..14 -> LUNCH
            in 17..21 -> DINNER
            else -> SNACKS
        }
    }
}

/** Rough-guess food sizes. Estimates are deliberately round numbers. */
/**
 * Rough-guess food sizes. Every guess has an estimate, so no food entry is ever missing
 * from the energy totals. Estimates are deliberately round numbers. Stored by name: labels
 * and numbers can change, constant names can't (UNKNOWN is the "A lot, idk" option).
 */
enum class RoughSize(val label: String, val estimateKj: Double, /** Guidance shown on the button. Code only, not stored. */ val example: String) {
    SNACK("Small", 600.0, "A banana or a flat white"),
    MEAL("Medium", 2_500.0, "2 eggs on toast and an OJ"),
    BIG("Large", 4_000.0, "Burger, chips and a soft drink"),
    UNKNOWN("A lot, idk", 5_500.0, "Half a pizza, a beer, regrets"),
}

@Entity(tableName = "food_entries", indices = [Index("day")])
data class FoodEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val day: LocalDate,
    val loggedAt: Instant,
    val meal: MealSlot,
    /** kJ. Null when unknown ("ate a lot, idk"): it still counts as a log. */
    val energyKj: Double?,
    /** True when [energyKj] came from a [RoughSize] guess rather than a typed number. */
    val isEstimate: Boolean = false,
    val roughSize: RoughSize? = null,
    val note: String? = null,
)

@Entity(tableName = "weight_entries", indices = [Index("day")])
data class WeightEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val day: LocalDate,
    val loggedAt: Instant,
    val weightKg: Double,
)

@Entity(tableName = "workout_entries", indices = [Index("day")])
data class WorkoutEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val day: LocalDate,
    val loggedAt: Instant,
    val name: String,
    val durationMinutes: Int? = null,
    val note: String? = null,
    /** v4: a `WorkoutCatalog` exercise id (stable, never renamed); null for free-typed workouts. */
    val exerciseId: String? = null,
    /** v4: strength details. [reps] is seconds for holds (e.g. plank). [loadKg] null = bodyweight. */
    val sets: Int? = null,
    val reps: Int? = null,
    val loadKg: Double? = null,
)

/**
 * A starred meal or workout. It's a snapshot of the values when it was starred, so it survives
 * the original entry being edited or deleted. One per (kind, key), where key is the lowercased,
 * trimmed name. Only Food and Workout are used. [kind] is stored by name: never rename a
 * `LogKind` constant without a migration.
 */
@Entity(tableName = "favourites", indices = [Index(value = ["kind", "key"], unique = true)])
data class Favourite(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kind: LogKind,
    val key: String,
    val name: String,
    /** Food only: kJ, plus the guess flag/size, as for [FoodEntry]. */
    val energyKj: Double? = null,
    val isEstimate: Boolean = false,
    val roughSize: RoughSize? = null,
    /** Workout only. */
    val durationMinutes: Int? = null,
    val starredAt: Instant,
    /** v4, workout only: as for [WorkoutEntry]. */
    val exerciseId: String? = null,
    val sets: Int? = null,
    val reps: Int? = null,
    val loadKg: Double? = null,
)
