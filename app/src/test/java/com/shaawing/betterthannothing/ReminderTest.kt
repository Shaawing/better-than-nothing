package com.shaawing.betterthannothing

import com.shaawing.betterthannothing.reminder.REMINDER_BASE_LINES
import com.shaawing.betterthannothing.reminder.formatReminderTime
import com.shaawing.betterthannothing.reminder.nextReminderTrigger
import com.shaawing.betterthannothing.reminder.reminderCopy
import com.shaawing.betterthannothing.reminder.reminderStreakLines
import com.shaawing.betterthannothing.reminder.stepReminderMinute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class ReminderTest {
    private val zone = ZoneId.of("Australia/Sydney")
    private fun at(y: Int, mo: Int, d: Int, h: Int, mi: Int) = ZonedDateTime.of(y, mo, d, h, mi, 0, 0, zone)
    private val sevenThirty = 19 * 60 + 30

    @Test fun triggersTodayWhenStillAhead() {
        assertEquals(at(2026, 12, 15, 19, 30), nextReminderTrigger(at(2026, 12, 15, 9, 0), sevenThirty))
    }

    @Test fun triggersTomorrowWhenPassedOrExactlyNow() {
        assertEquals(at(2026, 12, 16, 19, 30), nextReminderTrigger(at(2026, 12, 15, 20, 0), sevenThirty))
        assertEquals(at(2026, 12, 16, 19, 30), nextReminderTrigger(at(2026, 12, 15, 19, 30), sevenThirty))
    }

    @Test fun rollsOverMonthAndMidnightTime() {
        assertEquals(at(2027, 1, 1, 0, 0), nextReminderTrigger(at(2026, 12, 31, 23, 59), 0))
    }

    @Test fun stepsWrapAroundMidnight() {
        assertEquals(20 * 60, stepReminderMinute(sevenThirty, 1))
        assertEquals(0, stepReminderMinute(23 * 60 + 30, 1))
        assertEquals(23 * 60 + 30, stepReminderMinute(0, -1))
    }

    @Test fun formatsTimesTheAussieWay() {
        assertEquals("7:30 pm", formatReminderTime(sevenThirty))
        assertEquals("12:00 am", formatReminderTime(0))
        assertEquals("12:30 pm", formatReminderTime(12 * 60 + 30))
        assertEquals("9:00 am", formatReminderTime(9 * 60))
    }

    @Test fun copyIsStablePerDayAndOnlyMentionsStreakWhenTwoOrMore() {
        val day = LocalDate.of(2026, 12, 15)
        assertEquals(reminderCopy(day, 0), reminderCopy(day, 0))
        for (offset in 0L..40L) {
            assertTrue(reminderCopy(day.plusDays(offset), 0) in REMINDER_BASE_LINES)
            assertTrue(reminderCopy(day.plusDays(offset), 1) in REMINDER_BASE_LINES)
        }
        val withStreak = (0L..40L).map { reminderCopy(day.plusDays(it), 4) }
        assertTrue(withStreak.any { it in reminderStreakLines(4) })
    }

    @Test fun copyNeverThreatens() {
        val banned = listOf("lose", "lost", "break", "broke", "fail", "don't", "miss", "last chance")
        val all = REMINDER_BASE_LINES + reminderStreakLines(9)
        all.forEach { c -> banned.forEach { b -> assertFalse("$c", (c.title + " " + c.text).lowercase().contains(b)) } }
    }
}
