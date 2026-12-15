package com.shaawing.betterthannothing.widget

import com.shaawing.betterthannothing.data.TodaySummary
import com.shaawing.betterthannothing.data.todayBadgeLine
import java.time.ZonedDateTime

/** Text for the widget's status area. Pure, so it's unit tested. */
data class WidgetStatus(
    /** One line, for short widgets (e.g. 4x1). */
    val compact: String,
    /** Headline for taller widgets. */
    val headline: String,
    /** Second line for taller widgets. */
    val detail: String,
)

fun buildWidgetStatus(summary: TodaySummary): WidgetStatus {
    val kinds = summary.loggedKinds.size
    return if (kinds == 0) {
        val streak = summary.streak
        WidgetStatus(
            compact = "Nothing yet. One tap counts.",
            headline = "Nothing yet. One tap counts.",
            detail = if (streak >= 2) "Your $streak-day streak is keeping the couch warm." else "A rough guess is plenty.",
        )
    } else {
        val line = todayBadgeLine(kinds)
        val streak = "${summary.streak}-day streak"
        WidgetStatus(
            compact = "$line · $streak",
            headline = line,
            detail = "TODAY · $kinds OF 3 · $streak",
        )
    }
}

/** Just after the next local midnight, so the widget rolls over to the new day. */
fun nextMidnightRefreshMillis(now: ZonedDateTime): Long =
    now.toLocalDate().plusDays(1).atStartOfDay(now.zone).plusMinutes(1).toInstant().toEpochMilli()
