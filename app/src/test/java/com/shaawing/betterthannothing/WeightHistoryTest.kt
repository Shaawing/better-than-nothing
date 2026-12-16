package com.shaawing.betterthannothing

import com.shaawing.betterthannothing.data.WeightPoint
import com.shaawing.betterthannothing.data.WeightRange
import com.shaawing.betterthannothing.data.weightPoints
import com.shaawing.betterthannothing.data.weightRangeView
import com.shaawing.betterthannothing.data.db.WeightEntry
import com.shaawing.betterthannothing.units.formatDateMaybeYear
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class WeightHistoryTest {
    private val today = LocalDate.of(2026, 12, 16)
    private val all = listOf(
        WeightPoint(LocalDate.of(2025, 6, 1), 90.0),
        WeightPoint(LocalDate.of(2026, 3, 1), 86.0),
        WeightPoint(LocalDate.of(2026, 11, 20), 84.0),
        WeightPoint(LocalDate.of(2026, 12, 15), 82.9),
    )

    @Test
    fun allStartsAtTheFirstWeighIn() {
        val v = weightRangeView(all, WeightRange.ALL, today)
        assertEquals(LocalDate.of(2025, 6, 1), v.from)
        assertEquals(today, v.to)
        assertEquals(4, v.points.size)
        assertEquals(-7.1, v.changeKg!!, 1e-9)
        assertEquals(82.9, v.lowest!!.weightKg, 0.0)
        assertEquals(90.0, v.highest!!.weightKg, 0.0)
    }

    @Test
    fun rangesCutFromToday() {
        val month = weightRangeView(all, WeightRange.MONTH, today)
        assertEquals(LocalDate.of(2026, 11, 16), month.from)
        assertEquals(listOf(84.0, 82.9), month.points.map { it.weightKg })
        assertEquals(LocalDate.of(2025, 12, 16), weightRangeView(all, WeightRange.YEAR, today).from)
    }

    @Test
    fun aRangeNeverStartsBeforeTheFirstWeighIn() {
        val recent = listOf(WeightPoint(LocalDate.of(2026, 12, 10), 83.0))
        val v = weightRangeView(recent, WeightRange.YEAR, today)
        assertEquals(LocalDate.of(2026, 12, 10), v.from)
        assertNull(v.changeKg) // one weigh-in: nothing to compare
    }

    @Test
    fun onePointPerDayTheLatest() {
        val day = LocalDate.of(2026, 12, 1)
        val points = weightPoints(
            listOf(
                WeightEntry(day = day, loggedAt = Instant.ofEpochSecond(100), weightKg = 84.0),
                WeightEntry(day = day, loggedAt = Instant.ofEpochSecond(200), weightKg = 83.6),
            ),
        )
        assertEquals(listOf(83.6), points.map { it.weightKg })
    }

    @Test
    fun datesShowTheYearOnlyWhenItIsNotThisYear() {
        assertEquals("Tue 15 Dec", formatDateMaybeYear(LocalDate.of(2026, 12, 15), today))
        assertEquals("1 June 2025", formatDateMaybeYear(LocalDate.of(2025, 6, 1), today))
    }
}
