package com.shaawing.betterthannothing.data.db

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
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

    /** Newest first, regardless of how long ago (the latest weigh-in may be weeks old). */
    @Query("SELECT * FROM weight_entries WHERE day <= :upTo ORDER BY day DESC, loggedAt DESC LIMIT :limit")
    fun recentWeights(upTo: LocalDate, limit: Int): Flow<List<WeightEntry>>
}

@Database(
    entities = [FoodEntry::class, WeightEntry::class, WorkoutEntry::class],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class BtnDatabase : RoomDatabase() {
    abstract fun logDao(): LogDao

    companion object {
        fun create(context: Context): BtnDatabase =
            Room.databaseBuilder(context, BtnDatabase::class.java, "better-than-nothing.db").build()
    }
}
