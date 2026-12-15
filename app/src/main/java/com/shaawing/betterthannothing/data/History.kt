package com.shaawing.betterthannothing.data

import com.shaawing.betterthannothing.data.db.FoodEntry
import com.shaawing.betterthannothing.data.db.WeightEntry
import com.shaawing.betterthannothing.data.db.WorkoutEntry
import java.time.Instant
import java.time.LocalDate

/** Any one logged entry, for History (list, edit, delete, undo). */
sealed interface LogEntry {
    val id: Long
    val day: LocalDate
    val loggedAt: Instant
    val kind: LogKind

    data class Food(val entry: FoodEntry) : LogEntry {
        override val id get() = entry.id
        override val day get() = entry.day
        override val loggedAt get() = entry.loggedAt
        override val kind get() = LogKind.Food
    }

    data class Weight(val entry: WeightEntry) : LogEntry {
        override val id get() = entry.id
        override val day get() = entry.day
        override val loggedAt get() = entry.loggedAt
        override val kind get() = LogKind.Weight
    }

    data class Workout(val entry: WorkoutEntry) : LogEntry {
        override val id get() = entry.id
        override val day get() = entry.day
        override val loggedAt get() = entry.loggedAt
        override val kind get() = LogKind.Workout
    }

    /** Stable across kinds (ids are only unique per table). */
    val key: String get() = "${kind.name}-$id"
}

data class HistoryDay(
    val date: LocalDate,
    /** Newest first. */
    val entries: List<LogEntry>,
) {
    val kinds: Set<LogKind> get() = entries.map { it.kind }.toSet()

    /** Known food energy that day, or null if no food had a number. */
    val energyKj: Double?
        get() = entries.filterIsInstance<LogEntry.Food>()
            .mapNotNull { it.entry.energyKj }
            .takeIf { it.isNotEmpty() }
            ?.sum()
}

/** Days with any entry, newest day first, entries newest first. */
fun buildHistory(window: LogWindow): List<HistoryDay> {
    val all: List<LogEntry> =
        window.food.map(LogEntry::Food) + window.weights.map(LogEntry::Weight) + window.workouts.map(LogEntry::Workout)
    return all
        .groupBy { it.day }
        .map { (day, entries) -> HistoryDay(day, entries.sortedByDescending { it.loggedAt }) }
        .sortedByDescending { it.date }
}
