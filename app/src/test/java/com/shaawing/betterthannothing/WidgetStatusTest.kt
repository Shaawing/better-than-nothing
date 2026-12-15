package com.shaawing.betterthannothing

import com.shaawing.betterthannothing.data.LogKind
import com.shaawing.betterthannothing.data.TodaySummary
import com.shaawing.betterthannothing.widget.QuickLogIntent
import com.shaawing.betterthannothing.widget.buildWidgetStatus
import com.shaawing.betterthannothing.widget.nextMidnightRefreshMillis
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class WidgetStatusTest {
    private fun summary(streak: Int, vararg kinds: LogKind) = TodaySummary(
        date = LocalDate.of(2026, 12, 15), targetKj = 8_700.0, meals = emptyList(), weightKg = null,
        weightWeekDeltaKg = null, recentWeightsKg = emptyList(), workout = null, streak = streak,
        loggedKinds = kinds.toSet(),
    )

    @Test fun nothingLoggedIsWarmAndNoGuilt() {
        val s = buildWidgetStatus(summary(0))
        assertEquals("Nothing yet. One tap counts.", s.compact)
        assertEquals("A rough guess is plenty.", s.detail)
    }

    @Test fun nothingLoggedMentionsStreakWhenTwoOrMore() {
        assertTrue(buildWidgetStatus(summary(5)).detail.contains("5-day streak"))
        assertEquals("A rough guess is plenty.", buildWidgetStatus(summary(1)).detail)
    }

    @Test fun loggedShowsBadgeLineAndStreak() {
        val s = buildWidgetStatus(summary(4, LogKind.Food, LogKind.Workout))
        assertEquals("Even better than nothing", s.headline)
        assertEquals("TODAY · 2 OF 3 · 4-day streak", s.detail)
        assertEquals("Even better than nothing · 4-day streak", s.compact)
        assertEquals("Better than most!", buildWidgetStatus(summary(1, *LogKind.entries.toTypedArray())).headline)
    }

    @Test fun midnightRefreshIsJustAfterNextLocalMidnight() {
        val zone = ZoneId.of("Australia/Melbourne")
        val now = ZonedDateTime.of(2026, 12, 15, 23, 30, 0, 0, zone)
        val expected = ZonedDateTime.of(2026, 12, 16, 0, 1, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals(expected, nextMidnightRefreshMillis(now))
    }

    @Test fun kindNamesParse() {
        assertEquals(LogKind.Weight, QuickLogIntent.kindFromName("Weight"))
        assertNull(QuickLogIntent.kindFromName("Sleep"))
        assertNull(QuickLogIntent.kindFromName(null))
    }
}
