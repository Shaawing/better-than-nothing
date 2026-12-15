package com.shaawing.betterthannothing.reminder

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import com.shaawing.betterthannothing.units.formatTime

/** 7:30 pm. */
const val DEFAULT_REMINDER_MINUTE_OF_DAY = 19 * 60 + 30
const val REMINDER_STEP_MINUTES = 30
private const val MINUTES_PER_DAY = 24 * 60

/** Moves the reminder time by [steps] half-hours, wrapping around midnight. */
fun stepReminderMinute(minuteOfDay: Int, steps: Int): Int =
    Math.floorMod(minuteOfDay + steps * REMINDER_STEP_MINUTES, MINUTES_PER_DAY)

/** e.g. "7:30 pm", "12:00 am". */
fun formatReminderTime(minuteOfDay: Int): String {
    val m = Math.floorMod(minuteOfDay, MINUTES_PER_DAY)
    return formatTime(LocalTime.of(m / 60, m % 60))
}

/**
 * The next time the reminder should fire: today at [minuteOfDay] if that's still in the
 * future, otherwise the same time tomorrow.
 */
fun nextReminderTrigger(now: ZonedDateTime, minuteOfDay: Int): ZonedDateTime {
    val m = Math.floorMod(minuteOfDay, MINUTES_PER_DAY)
    val time = LocalTime.of(m / 60, m % 60)
    val today = now.toLocalDate().atTime(time).atZone(now.zone)
    return if (today.isAfter(now)) today else now.toLocalDate().plusDays(1).atTime(time).atZone(now.zone)
}

data class ReminderCopy(val title: String, val text: String)

val REMINDER_BASE_LINES = listOf(
    ReminderCopy("The trophy's napping", "The trophy's still napping on the couch."),
    ReminderCopy("Nothing logged yet", "A rough guess counts."),
    ReminderCopy("Ate something?", "'A lot, idk' is a valid answer."),
    ReminderCopy("One tap", "One tap and today's trophy is yours."),
    ReminderCopy("Better than nothing", "Participation is all we're asking. Gently."),
    ReminderCopy("Psst", "Today's trophy is going spare. No pressure."),
    ReminderCopy("Low effort welcome", "Log a snack, a weigh-in or a lap of the lounge room."),
    ReminderCopy("The couch is winning", "For now. One tap could change that."),
)

fun reminderStreakLines(streak: Int) = listOf(
    ReminderCopy("Still here for you", "Your $streak-day streak is keeping the couch warm."),
    ReminderCopy("Look at you", "$streak days of showing up. Today's trophy is waiting."),
)

/** A stable pick per day. Streak lines join the pool when the streak is 2 or more. No threats. */
fun reminderCopy(date: LocalDate, streak: Int): ReminderCopy {
    val pool = if (streak >= 2) REMINDER_BASE_LINES + reminderStreakLines(streak) else REMINDER_BASE_LINES
    return pool[Math.floorMod(date.toEpochDay(), pool.size.toLong()).toInt()]
}
