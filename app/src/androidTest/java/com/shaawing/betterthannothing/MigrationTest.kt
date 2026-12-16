package com.shaawing.betterthannothing

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shaawing.betterthannothing.data.db.BtnDatabase
import com.shaawing.betterthannothing.data.db.MIGRATION_1_2
import com.shaawing.betterthannothing.data.db.MIGRATION_2_3
import com.shaawing.betterthannothing.data.db.MIGRATION_3_4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Real user data must survive every schema version: each migration gets a test here. */
@RunWith(AndroidJUnit4::class)
class MigrationTest {
    private val dbName = "migration-test.db"

    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), BtnDatabase::class.java)

    @Test
    fun v1ToV2FillsInMissingFoodEnergyAndLeavesTheRestAlone() {
        helper.createDatabase(dbName, 1).apply {
            // An old "ate a lot, idk" entry with no number…
            execSQL(
                "INSERT INTO food_entries (id, day, loggedAt, meal, energyKj, isEstimate, roughSize, note) " +
                    "VALUES (1, 20000, 0, 'DINNER', NULL, 0, 'UNKNOWN', NULL)",
            )
            // …one with no number and no rough size (sample data used to do this)…
            execSQL(
                "INSERT INTO food_entries (id, day, loggedAt, meal, energyKj, isEstimate, roughSize, note) " +
                    "VALUES (2, 20000, 1, 'DINNER', NULL, 0, NULL, 'Ate a lot, idk')",
            )
            // …and a normal typed entry that must not change.
            execSQL(
                "INSERT INTO food_entries (id, day, loggedAt, meal, energyKj, isEstimate, roughSize, note) " +
                    "VALUES (3, 20000, 2, 'LUNCH', 2000.0, 0, NULL, 'pad thai')",
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(dbName, 2, true, MIGRATION_1_2)

        db.query("SELECT id, energyKj, isEstimate, roughSize, note FROM food_entries ORDER BY id").use { c ->
            c.moveToNext()
            assertEquals(5500.0, c.getDouble(1), 0.0)
            assertEquals(1, c.getInt(2))
            assertEquals("UNKNOWN", c.getString(3))
            c.moveToNext()
            assertEquals(5500.0, c.getDouble(1), 0.0)
            assertEquals("UNKNOWN", c.getString(3))
            assertEquals("Ate a lot, idk", c.getString(4))
            c.moveToNext()
            assertEquals(2000.0, c.getDouble(1), 0.0)
            assertEquals(0, c.getInt(2))
            assertEquals(true, c.isNull(3))
            assertEquals("pad thai", c.getString(4))
        }
    }

    @Test
    fun v2ToV3AddsFavouritesAndKeepsEveryLog() {
        helper.createDatabase(dbName, 2).apply {
            execSQL(
                "INSERT INTO food_entries (id, day, loggedAt, meal, energyKj, isEstimate, roughSize, note) " +
                    "VALUES (1, 20000, 0, 'LUNCH', 2000.0, 0, NULL, 'pad thai')",
            )
            execSQL("INSERT INTO workout_entries (id, day, loggedAt, name, durationMinutes, note) VALUES (1, 20000, 0, 'Run', 30, NULL)")
            execSQL("INSERT INTO weight_entries (id, day, loggedAt, weightKg) VALUES (1, 20000, 0, 82.9)")
            close()
        }

        // Validates the new table and index against the v3 schema Room expects.
        val db = helper.runMigrationsAndValidate(dbName, 3, true, MIGRATION_2_3)

        db.query("SELECT (SELECT COUNT(*) FROM food_entries), (SELECT COUNT(*) FROM workout_entries), (SELECT COUNT(*) FROM weight_entries)").use { c ->
            c.moveToNext()
            assertEquals(listOf(1, 1, 1), listOf(c.getInt(0), c.getInt(1), c.getInt(2)))
        }
        db.execSQL("INSERT INTO favourites (kind, `key`, name, energyKj, isEstimate, starredAt) VALUES ('Food', 'pad thai', 'Pad thai', 2000.0, 0, 0)")
        db.query("SELECT name FROM favourites").use { c ->
            c.moveToNext()
            assertEquals("Pad thai", c.getString(0))
        }
    }

    @Test
    fun v3ToV4AddsWorkoutDetailsAndKeepsOldWorkouts() {
        helper.createDatabase(dbName, 3).apply {
            execSQL("INSERT INTO workout_entries (id, day, loggedAt, name, durationMinutes, note) VALUES (1, 20000, 0, 'Push day', 45, NULL)")
            execSQL("INSERT INTO favourites (kind, `key`, name, energyKj, isEstimate, durationMinutes, starredAt) VALUES ('Workout', 'run', 'Run', NULL, 0, 30, 0)")
            close()
        }

        val db = helper.runMigrationsAndValidate(dbName, 4, true, MIGRATION_3_4)

        db.query("SELECT name, durationMinutes, exerciseId, sets, reps, loadKg FROM workout_entries").use { c ->
            c.moveToNext()
            assertEquals("Push day", c.getString(0))
            assertEquals(45, c.getInt(1))
            assertEquals(listOf(true, true, true, true), (2..5).map { c.isNull(it) })
        }
        db.query("SELECT name, durationMinutes, exerciseId FROM favourites").use { c ->
            c.moveToNext()
            assertEquals("Run", c.getString(0))
            assertEquals(30, c.getInt(1))
            assertEquals(true, c.isNull(2))
        }
        db.execSQL("INSERT INTO workout_entries (day, loggedAt, name, exerciseId, sets, reps, loadKg) VALUES (20001, 1, 'Bench press', 'bench_press', 3, 8, 40.0)")
    }
}
