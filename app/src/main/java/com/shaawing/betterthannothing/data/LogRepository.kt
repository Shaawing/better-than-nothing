package com.shaawing.betterthannothing.data

import androidx.room.withTransaction
import com.shaawing.betterthannothing.data.db.BtnDatabase
import com.shaawing.betterthannothing.data.db.FoodEntry
import com.shaawing.betterthannothing.data.db.MealSlot
import com.shaawing.betterthannothing.data.db.RoughSize
import com.shaawing.betterthannothing.data.db.WeightEntry
import com.shaawing.betterthannothing.data.db.WorkoutEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.Clock
import java.time.Instant
import java.time.LocalDate

/** Everything logged between two days (inclusive). */
data class LogWindow(
    val from: LocalDate,
    val to: LocalDate,
    val food: List<FoodEntry>,
    val weights: List<WeightEntry>,
    val workouts: List<WorkoutEntry>,
)

/** What the Today screen needs: today's entries, recent weigh-ins, and logged days for the streak. */
data class TodayData(
    val date: LocalDate,
    val food: List<FoodEntry>,
    val workouts: List<WorkoutEntry>,
    val recentWeightsNewestFirst: List<WeightEntry>,
    val loggedDays: Set<LocalDate>,
)

/** How far back streaks are counted. */
const val STREAK_LOOKBACK_DAYS = 400L

class LogRepository(
    private val db: BtnDatabase,
    private val clock: Clock = Clock.systemDefaultZone(),
) {
    private val dao = db.logDao()

    fun observeWindow(from: LocalDate, to: LocalDate): Flow<LogWindow> =
        combine(
            dao.foodBetween(from, to),
            dao.weightsBetween(from, to),
            dao.workoutsBetween(from, to),
        ) { food, weights, workouts -> LogWindow(from, to, food, weights, workouts) }

    fun observeToday(date: LocalDate): Flow<TodayData> =
        combine(
            dao.foodBetween(date, date),
            dao.workoutsBetween(date, date),
            dao.recentWeights(upTo = date, limit = 60),
            observeLoggedDays(date),
        ) { food, workouts, weights, days -> TodayData(date, food, workouts, weights, days) }

    /** Days with any log in the streak lookback window ending at [today]. */
    fun observeLoggedDays(today: LocalDate): Flow<Set<LocalDate>> =
        dao.loggedDaysSince(today.minusDays(STREAK_LOOKBACK_DAYS)).map { it.toSet() }

    // --- Logging (used by the quick-log flows) ---

    suspend fun logFood(
        energyKj: Double?,
        roughSize: RoughSize? = null,
        meal: MealSlot? = null,
        note: String? = null,
    ): Long {
        val now = Instant.now(clock)
        val local = now.atZone(clock.zone)
        return dao.insertFood(
            FoodEntry(
                day = local.toLocalDate(),
                loggedAt = now,
                meal = meal ?: MealSlot.forTime(local.toLocalTime()),
                energyKj = energyKj ?: roughSize?.estimateKj,
                isEstimate = energyKj == null && roughSize?.estimateKj != null,
                roughSize = roughSize,
                note = note?.takeIf { it.isNotBlank() },
            ),
        )
    }

    suspend fun logWeight(weightKg: Double): Long {
        val now = Instant.now(clock)
        return dao.insertWeight(WeightEntry(day = now.atZone(clock.zone).toLocalDate(), loggedAt = now, weightKg = weightKg))
    }

    suspend fun logWorkout(name: String, durationMinutes: Int? = null, note: String? = null): Long {
        val now = Instant.now(clock)
        return dao.insertWorkout(
            WorkoutEntry(
                day = now.atZone(clock.zone).toLocalDate(),
                loggedAt = now,
                name = name.trim(),
                durationMinutes = durationMinutes,
                note = note?.takeIf { it.isNotBlank() },
            ),
        )
    }

    /** Removes a just-logged entry (the snackbar's Undo). */
    suspend fun delete(kind: LogKind, id: Long) = when (kind) {
        LogKind.Food -> dao.deleteFood(id)
        LogKind.Weight -> dao.deleteWeight(id)
        LogKind.Workout -> dao.deleteWorkout(id)
    }

    // --- Editing (History) ---

    suspend fun update(entry: LogEntry) = when (entry) {
        is LogEntry.Food -> dao.updateFood(entry.entry)
        is LogEntry.Weight -> dao.updateWeight(entry.entry)
        is LogEntry.Workout -> dao.updateWorkout(entry.entry)
    }

    suspend fun delete(entry: LogEntry) = delete(entry.kind, entry.id)

    /** Puts a deleted entry back exactly as it was (same id): the Undo for a delete. */
    suspend fun restore(entry: LogEntry) {
        when (entry) {
            is LogEntry.Food -> dao.insertFood(entry.entry)
            is LogEntry.Weight -> dao.insertWeight(entry.entry)
            is LogEntry.Workout -> dao.insertWorkout(entry.entry)
        }
    }

    fun observeRecentWorkoutNames(limit: Int = 6): Flow<List<String>> = dao.recentWorkoutNames(limit)

    // --- Maintenance (Settings › Developer) ---

    suspend fun clearAll() = withContext(Dispatchers.IO) { db.clearAllTables() }

    /** Replaces everything with two weeks of sample logs ending today. */
    suspend fun replaceWithSampleData(today: LocalDate = LocalDate.now(clock), includeToday: Boolean = true) {
        val sample = SampleData.entries(today, clock.zone, includeToday)
        withContext(Dispatchers.IO) { db.clearAllTables() }
        db.withTransaction {
            dao.insertFoods(sample.food)
            dao.insertWeights(sample.weights)
            dao.insertWorkouts(sample.workouts)
        }
    }
}
