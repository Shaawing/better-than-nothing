package com.shaawing.betterthannothing

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shaawing.betterthannothing.data.LogEntry
import com.shaawing.betterthannothing.data.LogKind
import com.shaawing.betterthannothing.data.LogRepository
import com.shaawing.betterthannothing.data.RecentMeal
import com.shaawing.betterthannothing.data.RecentWorkout
import com.shaawing.betterthannothing.data.db.BtnDatabase
import com.shaawing.betterthannothing.data.db.MealSlot
import com.shaawing.betterthannothing.data.db.RoughSize
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Runs on the phone against an in-memory database (never the real app's data). */
@RunWith(AndroidJUnit4::class)
class LogRepositoryTest {
    private val zone = ZoneId.of("Australia/Sydney")
    private val today = LocalDate.of(2026, 12, 15)

    private lateinit var db: BtnDatabase

    private fun repoAt(hour: Int): LogRepository {
        val instant: Instant = today.atTime(hour, 0).atZone(zone).toInstant()
        return LogRepository(db, Clock.fixed(instant, zone))
    }

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, BtnDatabase::class.java).build()
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun loggedEntriesComeBackForTheirDay() = runTest {
        val repo = repoAt(hour = 8)
        repo.logFood(energyKj = 1_500.0)
        repo.logWeight(82.4)
        repo.logWorkout("  Push day ", durationMinutes = 45)

        val data = repo.observeToday(today).first()
        assertEquals(1, data.food.size)
        assertEquals(MealSlot.BREKKIE, data.food.single().meal) // picked from the time of day
        assertEquals(82.4, data.recentWeightsNewestFirst.single().weightKg, 0.0)
        assertEquals("Push day", data.workouts.single().name) // trimmed

        assertTrue(repo.observeToday(today.plusDays(1)).first().food.isEmpty())
    }

    @Test
    fun everyRoughGuessStoresAnEstimate() = runTest {
        val repo = repoAt(hour = 19)
        repo.logFood(energyKj = null, roughSize = RoughSize.MEAL)
        repo.logFood(energyKj = null, roughSize = RoughSize.UNKNOWN)

        val food = repo.observeToday(today).first().food
        assertEquals(2_500.0, food[0].energyKj!!, 0.0)
        assertTrue(food[0].isEstimate)
        assertEquals(MealSlot.DINNER, food[0].meal)
        assertEquals(5_500.0, food[1].energyKj!!, 0.0) // "A lot, idk" still counts toward energy
        assertTrue(food[1].isEstimate)
    }

    @Test
    fun undoDeletesJustThatEntry() = runTest {
        val repo = repoAt(hour = 12)
        val keep = repo.logFood(energyKj = 1_000.0)
        val oops = repo.logFood(energyKj = 9_999.0)
        repo.delete(LogKind.Food, oops)

        val food = repo.observeToday(today).first().food
        assertEquals(listOf(keep), food.map { it.id })
    }

    @Test
    fun editsSaveAndDeletesCanBeUndoneExactly() = runTest {
        val repo = repoAt(hour = 12)
        repo.logFood(energyKj = 9_999.0, note = "oops")
        val original = repo.observeToday(today).first().food.single()

        repo.update(LogEntry.Food(original.copy(energyKj = 999.0, note = null)))
        val edited = repo.observeToday(today).first().food.single()
        assertEquals(999.0, edited.energyKj!!, 0.0)
        assertNull(edited.note)
        assertEquals(original.id, edited.id)

        repo.delete(LogEntry.Food(edited))
        assertTrue(repo.observeToday(today).first().food.isEmpty())
        repo.restore(LogEntry.Food(edited))
        assertEquals(edited, repo.observeToday(today).first().food.single()) // same id, same everything
    }

    @Test
    fun backfilledEntriesLandOnTheirDayAtASensibleTime() = runTest {
        val repo = repoAt(hour = 20)
        val past = today.minusDays(3)
        repo.logFood(energyKj = 2_000.0, meal = MealSlot.LUNCH, day = past)
        repo.logWeight(81.0, day = past)
        repo.logWorkout("Run", day = today) // today still means "now"

        val food = repo.observeToday(past).first().food.single()
        assertEquals(past, food.day)
        assertEquals(java.time.LocalTime.of(12, 30), food.loggedAt.atZone(zone).toLocalTime())
        val weight = repo.observeWindow(past, past).first().weights.single()
        assertEquals(java.time.LocalTime.of(7, 30), weight.loggedAt.atZone(zone).toLocalTime())
        val run = repo.observeToday(today).first().workouts.single()
        assertEquals(java.time.LocalTime.of(20, 0), run.loggedAt.atZone(zone).toLocalTime())
    }

    @Test
    fun recentWorkoutsAreDistinctAndNewestFirst() = runTest {
        repoAt(hour = 7).logWorkout("Run", 30)
        repoAt(hour = 9).logWorkout("Legs", 45)
        repoAt(hour = 18).logWorkout("Run", 20)

        val recent = repoAt(hour = 19).observeUsuals().first().recentWorkouts
        assertEquals(listOf(RecentWorkout("Run", 20), RecentWorkout("Legs", 45)), recent)
    }

    @Test
    fun favouritesStarReplaceAndUnstar() = runTest {
        val repo = repoAt(hour = 12)
        repo.setFavourite(RecentMeal("Pad thai", 3_000.0, false, null), starred = true)
        repo.setFavourite(RecentMeal("Laksa", 3_200.0, false, null), starred = true)
        // Starring the same name again replaces the snapshot rather than duplicating it.
        repo.setFavourite(RecentMeal("pad THAI", 3_400.0, false, null), starred = true)
        repo.setFavourite(RecentWorkout("Run", 30), starred = true)

        var usuals = repo.observeUsuals().first()
        assertEquals(listOf("Laksa", "pad THAI"), usuals.favouriteMeals.map { it.note }) // A to Z
        assertEquals(3_400.0, usuals.favouriteMeals[1].energyKj, 0.0)
        assertEquals(listOf(RecentWorkout("Run", 30)), usuals.favouriteWorkouts)

        repo.setFavourite(RecentMeal("Pad Thai", 0.0, false, null), starred = false)
        repo.setFavourite(RecentWorkout("run", null), starred = false)
        usuals = repo.observeUsuals().first()
        assertEquals(listOf("Laksa"), usuals.favouriteMeals.map { it.note })
        assertTrue(usuals.favouriteWorkouts.isEmpty())
    }

    @Test
    fun recentMealsAreNamedDistinctAndNewestFirst() = runTest {
        repoAt(hour = 7).logFood(2_100.0, note = "Eggs on toast")
        repoAt(hour = 8).logFood(null, RoughSize.MEAL, note = "Toasted sandwich")
        repoAt(hour = 9).logFood(900.0) // no note: never a recent meal
        repoAt(hour = 12).logFood(2_300.0, note = " eggs on toast ")

        val meals = repoAt(hour = 19).observeUsuals().first().recentMeals
        assertEquals(listOf("eggs on toast", "Toasted sandwich"), meals.map { it.note })
        assertEquals(2_300.0, meals[0].energyKj, 0.0)
        assertTrue(meals[1].isEstimate)
    }

    @Test
    fun sampleDataFillsTwoWeeksAndClearAllEmptiesIt() = runTest {
        val repo = repoAt(hour = 16)
        repo.replaceWithSampleData(today)

        val window = repo.observeWindow(today.minusDays(13), today).first()
        assertEquals(8, window.weights.size) // a few weigh-ins are skipped on purpose
        assertEquals(6, window.workouts.size)

        repo.clearAll()
        val empty = repo.observeWindow(today.minusDays(13), today).first()
        assertTrue(empty.food.isEmpty() && empty.weights.isEmpty() && empty.workouts.isEmpty())
    }
}
