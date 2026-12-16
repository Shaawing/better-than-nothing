@file:OptIn(ExperimentalLayoutApi::class)

package com.shaawing.betterthannothing.ui.today

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import com.shaawing.betterthannothing.ui.components.StreakBadge
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.shaawing.betterthannothing.R
import com.shaawing.betterthannothing.data.LogKind
import com.shaawing.betterthannothing.data.MealTotal
import com.shaawing.betterthannothing.data.SampleData
import com.shaawing.betterthannothing.data.TodaySummary
import com.shaawing.betterthannothing.data.WorkoutSummary
import com.shaawing.betterthannothing.data.buildTodaySummary
import com.shaawing.betterthannothing.data.settings.DEFAULT_ENERGY_TARGET_KJ
import com.shaawing.betterthannothing.data.todayDataOf
import com.shaawing.betterthannothing.units.EnergyUnit
import java.time.LocalDate
import com.shaawing.betterthannothing.ui.components.TodayBadge
import com.shaawing.betterthannothing.ui.components.DashedHintCard
import com.shaawing.betterthannothing.ui.components.DinerCard
import androidx.compose.material3.TextButton
import com.shaawing.betterthannothing.ui.components.DinerButton
import com.shaawing.betterthannothing.ui.components.DinerLabel
import com.shaawing.betterthannothing.ui.components.EnergyPlate
import com.shaawing.betterthannothing.ui.components.QuickLogButton
import com.shaawing.betterthannothing.ui.components.Sparkline
import com.shaawing.betterthannothing.ui.theme.BetterThanNothingTheme
import com.shaawing.betterthannothing.ui.theme.Diner
import com.shaawing.betterthannothing.ui.theme.DinerDimens
import com.shaawing.betterthannothing.units.UnitPreferences
import com.shaawing.betterthannothing.units.formatDayHeader
import com.shaawing.betterthannothing.units.formatEnergy
import com.shaawing.betterthannothing.units.formatApproxEnergy
import com.shaawing.betterthannothing.units.formatWeight
import com.shaawing.betterthannothing.units.formatWeightDelta

/** What a tap on Today can open. */
enum class TodayTarget { Food, Weight, Workout, Trophies }

@Composable
fun TodayScreen(
    summary: TodaySummary,
    units: UnitPreferences,
    onLog: (LogKind) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    /** Tapping a summary card or the badge opens what it's about (food, weight, workouts, trophies). */
    onOpen: (TodayTarget) -> Unit = {},
    /** Increments on every successful log; drives the badge wiggle. */
    logPulse: Int = 0,
    /** Shown once: offer to set up "About you" for a personal energy target. */
    showProfileNudge: Boolean = false,
    /** true = "Sure" (go to Settings), false = "Nah". Either way it's not shown again. */
    onProfileNudge: (setUp: Boolean) -> Unit = {},
) {
    val c = Diner.colors
    val t = Diner.type
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = DinerDimens.screenPadding)
            .padding(top = 12.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(DinerDimens.sectionGap),
    ) {
        // Header: date + title, settings on the right.
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                DinerLabel(formatDayHeader(summary.date))
                Text("Today", style = t.screenTitle, color = c.ink)
            }
            IconButton(onClick = onOpenSettings) {
                Icon(painterResource(R.drawable.ic_settings), contentDescription = "Settings", tint = c.ink)
            }
        }

        // Badges: today's trophy and the streak (faded while today is still unlogged).
        if (summary.anythingLogged || summary.streak > 0) {
            val wiggle = remember { Animatable(0f) }
            LaunchedEffect(logPulse) {
                if (logPulse > 0) {
                    wiggle.animateTo(0f, keyframes {
                        durationMillis = 500
                        -8f at 80
                        7f at 180
                        -4f at 290
                        2f at 390
                    })
                }
            }
            // Logged today: one combined badge (trophy + streak). Not yet: just the streak, faded.
            if (summary.anythingLogged) {
                var shown by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) { shown = true }
                AnimatedVisibility(
                    visible = shown,
                    enter = scaleIn(spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium)) + fadeIn(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                ) {
                    TodayBadge(
                        kinds = summary.loggedKinds,
                        streak = summary.streak,
                        modifier = Modifier
                            .graphicsLayer { rotationZ = wiggle.value }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null, // the ticket's own shape; a square ripple looks wrong
                                onClickLabel = "See the trophy shelf",
                            ) { onOpen(TodayTarget.Trophies) },
                    )
                }
            } else {
                StreakBadge(
                    streak = summary.streak,
                    atRisk = true,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClickLabel = "See the trophy shelf",
                        ) { onOpen(TodayTarget.Trophies) },
                )
            }
        }

        // Before the first log, the empty energy plate is swapped for something funnier.
        Crossfade(targetState = summary.anythingLogged, animationSpec = tween(250), label = "energyCard") { logged ->
            if (logged) EnergyCard(summary, units, onClick = { onOpen(TodayTarget.Food) }) else NothingYetCard(summary)
        }

        Row(
            Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val smallCard = Modifier
                .weight(1f)
                .fillMaxHeight()
            DinerCard(
                modifier = smallCard,
                radius = DinerDimens.smallCardRadius,
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                onClick = { onOpen(TodayTarget.Weight) },
                onClickLabel = "See progress",
            ) {
                DinerLabel("Weight")
                val weight = summary.weightKg
                Text(
                    text = if (weight != null) "${formatWeight(weight, units.weight)} ${units.weight.symbol}" else "—",
                    style = t.number,
                    color = c.ink,
                )
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val delta = summary.weightWeekDeltaKg
                    Text(
                        text = when {
                            delta != null -> "${formatWeightDelta(delta, units.weight)} ${units.weight.symbol}/wk"
                            weight != null -> "No trend yet"
                            else -> "Not logged yet"
                        },
                        style = t.captionStrong,
                        color = if (delta != null) c.mintStrong else c.textMuted,
                    )
                    Sparkline(summary.recentWeightsKg, color = c.mintStrong)
                }
            }
            DinerCard(
                modifier = smallCard,
                radius = DinerDimens.smallCardRadius,
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                onClick = { onOpen(TodayTarget.Workout) },
                onClickLabel = "See today's workouts",
            ) {
                DinerLabel("Workout")
                val workout = summary.workout
                Text(
                    text = workout?.name ?: "Rest day?",
                    style = t.number,
                    color = c.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = workoutSubtitle(workout, units.energy),
                    style = t.captionStrong.copy(fontWeight = t.caption.fontWeight),
                    color = c.textMuted,
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Log something", style = t.sectionTitle, color = c.ink)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickLogButton("Food", R.drawable.ic_food, c.ketchupStrong, c.onKetchup, { onLog(LogKind.Food) }, Modifier.weight(1f))
                QuickLogButton("Weight", R.drawable.ic_scale, c.mustard, c.onAccent, { onLog(LogKind.Weight) }, Modifier.weight(1f))
                QuickLogButton("Workout", R.drawable.ic_dumbbell, c.mint, c.onAccent, { onLog(LogKind.Workout) }, Modifier.weight(1f))
            }
        }

        if (showProfileNudge) ProfileNudgeCard(onProfileNudge)

        DashedHintCard(
            text = "Rough guesses count. Log “ate a lot, idk” and today’s trophy is still yours.",
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Today's energy plate and per-meal totals. Also heads the "Today's food" page (no [onClick] there). */
@Composable
internal fun EnergyCard(summary: TodaySummary, units: UnitPreferences, onClick: (() -> Unit)? = null) {
    val c = Diner.colors
    val t = Diner.type
    val unit = units.energy
    val consumed = summary.consumedKj
    val remaining = summary.targetKj - consumed
    DinerCard(Modifier.fillMaxWidth(), onClick = onClick, onClickLabel = onClick?.let { "See today's food" }) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            EnergyPlate(
                consumed = formatEnergy(consumed, unit),
                target = "of ${formatEnergy(summary.targetKj, unit)} ${unit.symbol}",
                progress = (consumed / summary.targetKj).toFloat(),
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DinerLabel("Energy")
                // Number and unit on separate lines so it fits narrow (360dp) phones.
                // Going over is shown neutrally (no red, no guilt).
                Column {
                    Text(
                        text = formatEnergy(kotlin.math.abs(remaining), unit),
                        style = t.number,
                        color = if (remaining >= 0) c.ketchupStrong else c.ink,
                    )
                    Text(
                        text = if (remaining >= 0) "${unit.symbol} left" else "${unit.symbol} over",
                        style = t.captionStrong,
                        color = c.textMuted,
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (summary.meals.isEmpty()) {
                        Text("Nothing yet", style = t.bodySmall, color = c.textMuted)
                    }
                    summary.meals.forEach { meal ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(meal.slot.label, style = t.bodySmall, color = c.ink)
                            Text(mealEnergyText(meal, unit), style = t.bodySmall.copy(fontWeight = t.bodyStrong.fontWeight), color = c.ink)
                        }
                    }
                    if (summary.workoutBonusKj > 0) {
                        // A bigger-than-usual workout day tops up the target (never lowers it).
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Workout", style = t.bodySmall, color = c.mintStrong)
                            Text("+${formatEnergy(summary.workoutBonusKj, unit)}", style = t.bodySmall.copy(fontWeight = t.bodyStrong.fontWeight), color = c.mintStrong)
                        }
                    }
                }
            }
        }
    }
}

/** "1,760", "?" when only unknown entries, "1,760+" when some are unknown. */
private fun mealEnergyText(meal: MealTotal, unit: EnergyUnit): String = when {
    meal.hasUnknown && meal.energyKj == 0.0 -> "?"
    meal.hasUnknown -> "${formatEnergy(meal.energyKj, unit)}+"
    else -> formatEnergy(meal.energyKj, unit)
}

private fun workoutSubtitle(workout: WorkoutSummary?, unit: EnergyUnit): String {
    if (workout == null) return "Counts if you say so"
    val parts = buildList {
        if (workout.count > 1) add("${workout.count} workouts")
        workout.totalMinutes?.let { add("$it min") }
        workout.burnedKj?.let { add("~${formatApproxEnergy(it, unit)} ${unit.symbol}") }
    }
    return parts.joinToString(" · ").ifEmpty { "Done. Nice." }
}

@Preview(showBackground = true, backgroundColor = 0xFFFBF3E4, widthDp = 360, heightDp = 760)
@Composable
private fun TodayPreview() {
    BetterThanNothingTheme {
        TodayScreen(SampleData.todaySummary(), UnitPreferences(), onLog = {}, onOpenSettings = {})
    }
}

@Preview(name = "Empty day", showBackground = true, backgroundColor = 0xFFFBF3E4, widthDp = 360, heightDp = 760)
@Composable
private fun TodayEmptyPreview() {
    BetterThanNothingTheme {
        TodayScreen(
            buildTodaySummary(todayDataOf(LocalDate.now()), DEFAULT_ENERGY_TARGET_KJ),
            UnitPreferences(),
            onLog = {},
            onOpenSettings = {},
        )
    }
}

/** One-time offer of a personal energy target. Easy to say no to. */
@Composable
private fun ProfileNudgeCard(onAnswer: (setUp: Boolean) -> Unit) {
    val c = Diner.colors
    val t = Diner.type
    DinerCard(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Want a target that fits you?", style = t.cardTitle, color = c.ink)
        Text(
            "Height, age and a couple of taps, and we'll estimate your daily energy. Thirty seconds, tops.",
            style = t.bodySmall,
            color = c.textBodyMuted,
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DinerButton("Sure", onClick = { onAnswer(true) }, container = c.mustard, contentColor = c.onAccent, modifier = Modifier.weight(1f))
            TextButton(onClick = { onAnswer(false) }, modifier = Modifier.weight(1f)) {
                Text("Nah, I'm good", style = t.bodyStrong, color = c.ink)
            }
        }
    }
}
