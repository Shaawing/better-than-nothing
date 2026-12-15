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

/**
 * Every day from [today] back to the earliest entry in the window (and at least [minDays] days),
 * newest first, with entries newest first. Empty days are included so they can be backfilled.
 */
fun buildHistory(window: LogWindow, today: LocalDate = window.to, minDays: Int = 7): List<HistoryDay> {
    val all: List<LogEntry> =
        window.food.map(LogEntry::Food) + window.weights.map(LogEntry::Weight) + window.workouts.map(LogEntry::Workout)
    val byDay = all.groupBy { it.day }
    val earliest = listOfNotNull(byDay.keys.minOrNull(), today.minusDays(minDays - 1L)).min()
        .coerceAtLeast(window.from)
    return generateSequence(today) { it.minusDays(1) }
        .takeWhile { !it.isBefore(earliest) }
        .map { day -> HistoryDay(day, byDay[day].orEmpty().sortedByDescending { it.loggedAt }) }
        .toList()
}
