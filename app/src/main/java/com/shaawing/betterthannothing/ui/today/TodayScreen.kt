package com.shaawing.betterthannothing.ui.today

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
import com.shaawing.betterthannothing.ui.components.BetterThanNothingBadge
import com.shaawing.betterthannothing.ui.components.DashedHintCard
import com.shaawing.betterthannothing.ui.components.DinerCard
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
import com.shaawing.betterthannothing.units.formatWeight
import com.shaawing.betterthannothing.units.formatWeightDelta

@Composable
fun TodayScreen(
    summary: TodaySummary,
    units: UnitPreferences,
    onLog: (LogKind) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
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
        // Header: date + title on the left; settings and the badge on the right.
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                DinerLabel(formatDayHeader(summary.date))
                Text("Today", style = t.screenTitle, color = c.ink)
            }
            Column(horizontalAlignment = Alignment.End) {
                IconButton(onClick = onOpenSettings) {
                    Icon(painterResource(R.drawable.ic_settings), contentDescription = "Settings", tint = c.ink)
                }
                if (summary.anythingLogged) {
                    BetterThanNothingBadge(Modifier.padding(bottom = 4.dp))
                }
            }
        }

        EnergyCard(summary, units)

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
                    text = workoutSubtitle(workout),
                    style = t.captionStrong.copy(fontWeight = t.caption.fontWeight),
                    color = c.textMuted,
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Log something", style = t.sectionTitle, color = c.ink)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickLogButton("Food", R.drawable.ic_food, c.ketchupStrong, c.onKetchup, { onLog(LogKind.Food) }, Modifier.weight(1f))
                QuickLogButton("Weight", R.drawable.ic_scale, c.mustard, c.ink, { onLog(LogKind.Weight) }, Modifier.weight(1f))
                QuickLogButton("Workout", R.drawable.ic_dumbbell, c.mint, c.ink, { onLog(LogKind.Workout) }, Modifier.weight(1f))
            }
        }

        DashedHintCard(
            text = "Rough guesses count. Log “ate a lot, idk” and today’s trophy is still yours.",
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun EnergyCard(summary: TodaySummary, units: UnitPreferences) {
    val c = Diner.colors
    val t = Diner.type
    val unit = units.energy
    val consumed = summary.consumedKj
    val remaining = summary.targetKj - consumed
    DinerCard(Modifier.fillMaxWidth()) {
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

private fun workoutSubtitle(workout: WorkoutSummary?): String {
    if (workout == null) return "Counts if you say so"
    val parts = buildList {
        if (workout.count > 1) add("${workout.count} workouts")
        workout.totalMinutes?.let { add("$it min") }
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
