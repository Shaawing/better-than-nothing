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
import java.time.LocalTime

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

/** How many entries to scan when de-duplicating recent meals and workouts. */
private const val RECENT_SCAN = 80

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

    /**
     * When an entry happened. Today (or no [day]) = right now. A past day (backfilling from
     * History) = that day at [usualTime], so it sorts sensibly among the day's entries.
     */
    private fun stamp(day: LocalDate?, usualTime: LocalTime): Pair<LocalDate, Instant> {
        val now = Instant.now(clock)
        val today = now.atZone(clock.zone).toLocalDate()
        if (day == null || !day.isBefore(today)) return today to now
        return day to day.atTime(usualTime).atZone(clock.zone).toInstant()
    }

    suspend fun logFood(
        energyKj: Double?,
        roughSize: RoughSize? = null,
        meal: MealSlot? = null,
        note: String? = null,
        day: LocalDate? = null,
    ): Long {
        val slot = meal ?: MealSlot.forTime(Instant.now(clock).atZone(clock.zone).toLocalTime())
        val (onDay, at) = stamp(day, slot.typicalTime)
        return dao.insertFood(
            FoodEntry(
                day = onDay,
                loggedAt = at,
                meal = slot,
                energyKj = energyKj ?: roughSize?.estimateKj,
                isEstimate = energyKj == null && roughSize != null,
                roughSize = roughSize,
                note = note?.takeIf { it.isNotBlank() },
            ),
        )
    }

    suspend fun logWeight(weightKg: Double, day: LocalDate? = null): Long {
        val (onDay, at) = stamp(day, LocalTime.of(7, 30))
        return dao.insertWeight(WeightEntry(day = onDay, loggedAt = at, weightKg = weightKg))
    }

    suspend fun logWorkout(name: String, durationMinutes: Int? = null, note: String? = null, day: LocalDate? = null): Long =
        logWorkout(WorkoutLog(name, durationMinutes), note, day)

    suspend fun logWorkout(log: WorkoutLog, note: String? = null, day: LocalDate? = null): Long {
        val (onDay, at) = stamp(day, LocalTime.of(17, 30))
        return dao.insertWorkout(
            WorkoutEntry(
                day = onDay,
                loggedAt = at,
                name = log.name.trim(),
                durationMinutes = log.minutes,
                note = note?.takeIf { it.isNotBlank() },
                exerciseId = log.exerciseId,
                sets = log.sets,
                reps = log.reps,
                loadKg = log.loadKg,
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

    /** Every weigh-in ever, oldest first. */
    fun observeAllWeights(): Flow<List<WeightEntry>> = dao.allWeights()

    /** The most recent weigh-in, however old (for the energy estimate). */
    fun observeLatestWeightKg(): Flow<Double?> =
        dao.recentWeights(upTo = LocalDate.now(clock), limit = 1).map { it.firstOrNull()?.weightKg }

    // --- Your usuals (recent + starred meals and workouts) ---

    fun observeUsuals(): Flow<Usuals> =
        combine(
            dao.recentFoodWithNotes(RECENT_SCAN).map { recentMeals(it) },
            dao.favourites(LogKind.Food.name).map { list -> list.mapNotNull { it.toMeal() } },
            dao.recentWorkouts(RECENT_SCAN).map { recentWorkouts(it) },
            dao.favourites(LogKind.Workout.name).map { list -> list.map { it.toWorkout() } },
        ) { recentMeals, favouriteMeals, recentWorkouts, favouriteWorkouts ->
            Usuals(recentMeals, favouriteMeals, recentWorkouts, favouriteWorkouts)
        }

    /** Stars (snapshotting its values) or unstars a meal, matched by name. */
    suspend fun setFavourite(meal: RecentMeal, starred: Boolean) =
        if (starred) dao.upsertFavourite(meal.toFavourite(Instant.now(clock)))
        else dao.deleteFavourite(LogKind.Food.name, meal.key)

    suspend fun setFavourite(workout: RecentWorkout, starred: Boolean) =
        if (starred) dao.upsertFavourite(workout.toFavourite(Instant.now(clock)))
        else dao.deleteFavourite(LogKind.Workout.name, workout.key)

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
