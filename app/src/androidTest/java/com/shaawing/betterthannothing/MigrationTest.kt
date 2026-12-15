package com.shaawing.betterthannothing

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shaawing.betterthannothing.data.db.BtnDatabase
import com.shaawing.betterthannothing.data.db.MIGRATION_1_2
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
}
