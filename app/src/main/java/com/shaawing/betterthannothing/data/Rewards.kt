package com.shaawing.betterthannothing.data

import java.time.LocalDate
import kotlin.random.Random

/** Streak lengths that earn a special trophy and their own celebration copy. */
val STREAK_MILESTONES = listOf(3, 7, 14, 30, 50, 100, 200, 365)

fun isMilestone(streak: Int): Boolean = streak in STREAK_MILESTONES

/**
 * Consecutive logged days ending today. If today isn't logged yet the streak
 * counts through yesterday instead, because the day isn't over.
 */
fun streakAsOf(today: LocalDate, loggedDays: Set<LocalDate>): Int =
    runEndingOn(if (today in loggedDays) today else today.minusDays(1), loggedDays)

/** Length of the logged run ending exactly on [day]: 0 if [day] itself isn't logged. */
fun runEndingOn(day: LocalDate, loggedDays: Set<LocalDate>): Int {
    var d = day
    var n = 0
    while (d in loggedDays) {
        n++
        d = d.minusDays(1)
    }
    return n
}

data class RewardCopy(val title: String, val line: String)

private val Quips = listOf(
    "Participation: excellent.",
    "Low bar. Cleared.",
    "Technically counts. It counts!",
    "Better than nothing. Literally.",
    "Your trophy shelf thanks you.",
    "Nobody saw that, but well done.",
    "The bar was on the floor. You stepped over it.",
    "Showing up is the whole trick.",
)

private val MilestoneLines = mapOf(
    3 to "Three days. That's a pattern.",
    7 to "A whole week. Who even are you?",
    14 to "Two weeks straight. Suspiciously consistent.",
    30 to "Thirty days. This is a lifestyle now.",
    50 to "Fifty days. Okay, show-off.",
    100 to "One hundred days. Frame this.",
    200 to "Two hundred days. Legend behaviour.",
    365 to "A full year. Better than nothing, every single day.",
)

/** Streak levels; each one looks more impressive than the last. */
enum class StreakTier(val minDays: Int) {
    None(0),
    Spark(1),
    Flame(3),
    Blaze(7),
    Bonfire(14),
    Inferno(30),
    Legend(100);

    companion object {
        fun of(streak: Int): StreakTier = entries.last { streak >= it.minDays }
    }
}

private val NothingYetTitles = listOf(
    "Your trophy is having a lie-down.",
    "Nothing logged. Bold strategy.",
    "The couch is winning. For now.",
    "Zero logs. Technically very efficient.",
)

/** Copy for Today before anything is logged. Stable for the whole day (no flicker on recomposition). */
fun nothingYetCopy(date: LocalDate, streak: Int): RewardCopy = RewardCopy(
    title = NothingYetTitles[Math.floorMod(date.toEpochDay(), NothingYetTitles.size.toLong()).toInt()],
    line = if (streak >= 2) {
        "Your $streak-day streak is watching nervously. Log literally anything."
    } else {
        "Log literally anything to wake it up. A guess counts."
    },
)

/** Trophy metal by how many kinds of thing were logged: bronze 1, silver 2, gold all 3. */
enum class TrophyMetal(val label: String) {
    Bronze("Bronze"),
    Silver("Silver"),
    Gold("Gold");

    companion object {
        fun of(kinds: Set<LogKind>): TrophyMetal? = when (kinds.size) {
            0 -> null
            1 -> Bronze
            2 -> Silver
            else -> Gold
        }
    }
}

/** Today badge headline: gets more encouraging with each kind of thing logged (food, weight, workout). */
fun todayBadgeLine(kindsLogged: Int): String = when (kindsLogged) {
    0 -> "Nothing yet"
    1 -> "Better than nothing"
    2 -> "Even better than nothing"
    else -> "Better than most!"
}

/** Copy for when a later log upgrades today's trophy (bronze → silver → gold). */
fun upgradeCopy(kinds: Set<LogKind>): RewardCopy {
    val metal = TrophyMetal.of(kinds) ?: TrophyMetal.Bronze
    val line = when (kinds) {
        setOf(LogKind.Food, LogKind.Workout) -> "Ate and moved. Look at you."
        setOf(LogKind.Food, LogKind.Weight) -> "Fed and weighed. Very thorough."
        setOf(LogKind.Weight, LogKind.Workout) -> "Weighed and worked out. Suspiciously organised."
        else -> "Food, workout and a weigh-in. The full set."
    }
    return RewardCopy("${metal.label} trophy!", line)
}

/** Copy for the first-log-of-the-day celebration. */
fun rewardCopy(streak: Int, random: Random = Random.Default): RewardCopy =
    if (isMilestone(streak)) {
        RewardCopy("$streak-day streak!", MilestoneLines.getValue(streak))
    } else {
        RewardCopy("Trophy earned!", Quips.random(random))
    }
