package com.shaawing.betterthannothing.data.db

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalDate

class Converters {
    @TypeConverter fun dayToEpochDay(day: LocalDate?): Long? = day?.toEpochDay()
    @TypeConverter fun epochDayToDay(value: Long?): LocalDate? = value?.let(LocalDate::ofEpochDay)
    @TypeConverter fun instantToMillis(instant: Instant?): Long? = instant?.toEpochMilli()
    @TypeConverter fun millisToInstant(value: Long?): Instant? = value?.let(Instant::ofEpochMilli)
}

@Dao
interface LogDao {
    @Insert suspend fun insertFood(entry: FoodEntry): Long
    @Insert suspend fun insertWeight(entry: WeightEntry): Long
    @Insert suspend fun insertWorkout(entry: WorkoutEntry): Long

    @Insert suspend fun insertFoods(entries: List<FoodEntry>)
    @Insert suspend fun insertWeights(entries: List<WeightEntry>)
    @Insert suspend fun insertWorkouts(entries: List<WorkoutEntry>)

    @Query("SELECT * FROM food_entries WHERE day BETWEEN :from AND :to ORDER BY loggedAt")
    fun foodBetween(from: LocalDate, to: LocalDate): Flow<List<FoodEntry>>

    @Query("SELECT * FROM weight_entries WHERE day BETWEEN :from AND :to ORDER BY loggedAt")
    fun weightsBetween(from: LocalDate, to: LocalDate): Flow<List<WeightEntry>>

    @Query("SELECT * FROM workout_entries WHERE day BETWEEN :from AND :to ORDER BY loggedAt")
    fun workoutsBetween(from: LocalDate, to: LocalDate): Flow<List<WorkoutEntry>>

    @Update suspend fun updateFood(entry: FoodEntry)
    @Update suspend fun updateWeight(entry: WeightEntry)
    @Update suspend fun updateWorkout(entry: WorkoutEntry)

    @Query("DELETE FROM food_entries WHERE id = :id") suspend fun deleteFood(id: Long)
    @Query("DELETE FROM weight_entries WHERE id = :id") suspend fun deleteWeight(id: Long)
    @Query("DELETE FROM workout_entries WHERE id = :id") suspend fun deleteWorkout(id: Long)

    /** Every day since [from] with at least one log of any kind (for streaks). */
    @Query(
        "SELECT day FROM food_entries WHERE day >= :from " +
            "UNION SELECT day FROM weight_entries WHERE day >= :from " +
            "UNION SELECT day FROM workout_entries WHERE day >= :from",
    )
    fun loggedDaysSince(from: LocalDate): Flow<List<LocalDate>>

    /** Newest workouts (the caller de-duplicates them by name into recent workouts). */
    @Query("SELECT * FROM workout_entries ORDER BY loggedAt DESC LIMIT :limit")
    fun recentWorkouts(limit: Int): Flow<List<WorkoutEntry>>

    /** Starred meals or workouts ([kind] is a `LogKind` name), A to Z. */
    @Query("SELECT * FROM favourites WHERE kind = :kind ORDER BY name COLLATE NOCASE")
    fun favourites(kind: String): Flow<List<Favourite>>

    /** Starring the same name again replaces the old snapshot (unique kind + key). */
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertFavourite(favourite: Favourite)

    @Query("DELETE FROM favourites WHERE kind = :kind AND `key` = :key") suspend fun deleteFavourite(kind: String, key: String)

    /** Newest food entries that have a note (the caller de-duplicates them into recent meals). */
    @Query("SELECT * FROM food_entries WHERE note IS NOT NULL AND TRIM(note) != '' ORDER BY loggedAt DESC LIMIT :limit")
    fun recentFoodWithNotes(limit: Int): Flow<List<FoodEntry>>

    /** Every weigh-in ever, oldest first (the weight history page). */
    @Query("SELECT * FROM weight_entries ORDER BY day, loggedAt")
    fun allWeights(): Flow<List<WeightEntry>>

    /** Newest first, regardless of how long ago (the latest weigh-in may be weeks old). */
    @Query("SELECT * FROM weight_entries WHERE day <= :upTo ORDER BY day DESC, loggedAt DESC LIMIT :limit")
    fun recentWeights(upTo: LocalDate, limit: Int): Flow<List<WeightEntry>>
}

/**
 * v1 → v2 (no schema change): food can no longer be logged without energy, so give old
 * "ate a lot, idk" entries the "A lot" estimate (5,500 kJ) and mark them as guesses.
 * The number is frozen here on purpose: migrations must not change when constants do.
 */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "UPDATE food_entries SET energyKj = 5500.0, isEstimate = 1, roughSize = COALESCE(roughSize, 'UNKNOWN') " +
                "WHERE energyKj IS NULL",
        )
    }
}

/** v2 → v3: adds the `favourites` table (starred meals and workouts). Existing data is untouched. */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `favourites` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `kind` TEXT NOT NULL, `key` TEXT NOT NULL, `name` TEXT NOT NULL, `energyKj` REAL, `isEstimate` INTEGER NOT NULL, `roughSize` TEXT, `durationMinutes` INTEGER, `starredAt` INTEGER NOT NULL)")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_favourites_kind_key` ON `favourites` (`kind`, `key`)")
    }
}

/** v3 → v4: workouts (and starred workouts) gain an exercise id and sets/reps/load. All nullable. */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        for (table in listOf("workout_entries", "favourites")) {
            db.execSQL("ALTER TABLE `$table` ADD COLUMN `exerciseId` TEXT")
            db.execSQL("ALTER TABLE `$table` ADD COLUMN `sets` INTEGER")
            db.execSQL("ALTER TABLE `$table` ADD COLUMN `reps` INTEGER")
            db.execSQL("ALTER TABLE `$table` ADD COLUMN `loadKg` REAL")
        }
    }
}

@Database(
    entities = [FoodEntry::class, WeightEntry::class, WorkoutEntry::class, Favourite::class],
    version = 4,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class BtnDatabase : RoomDatabase() {
    abstract fun logDao(): LogDao

    companion object {
        fun create(context: Context): BtnDatabase =
            Room.databaseBuilder(context, BtnDatabase::class.java, "better-than-nothing.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                .build()
    }
}
