package com.shaawing.betterthannothing.ui.today

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shaawing.betterthannothing.R
import com.shaawing.betterthannothing.data.LogEntry
import com.shaawing.betterthannothing.data.TodaySummary
import com.shaawing.betterthannothing.data.WorkoutCatalog
import com.shaawing.betterthannothing.data.burnKj
import com.shaawing.betterthannothing.data.db.MealSlot
import com.shaawing.betterthannothing.ui.components.DashedHintCard
import com.shaawing.betterthannothing.ui.components.DinerButton
import com.shaawing.betterthannothing.ui.components.DinerCard
import com.shaawing.betterthannothing.ui.components.DinerLabel
import com.shaawing.betterthannothing.ui.log.workoutDetail
import com.shaawing.betterthannothing.ui.theme.Diner
import com.shaawing.betterthannothing.ui.theme.DinerDimens
import com.shaawing.betterthannothing.units.UnitPreferences
import com.shaawing.betterthannothing.units.formatApproxEnergy
import com.shaawing.betterthannothing.units.formatDayHeader
import com.shaawing.betterthannothing.units.formatEnergy
import com.shaawing.betterthannothing.units.formatRoughEnergy
import com.shaawing.betterthannothing.units.formatTime

/*
 * Pages behind Today's cards: what was eaten today and today's workouts. Each has a button
 * that opens the log sheet right there, and every entry is tappable to edit (or delete).
 */

/** "Today's food": the energy plate, a Log food button, then entries grouped by meal. */
@Composable
fun TodayFoodScreen(
    summary: TodaySummary,
    entries: List<LogEntry.Food>,
    units: UnitPreferences,
    onBack: () -> Unit,
    onLog: () -> Unit,
    onEdit: (LogEntry) -> Unit,
) {
    val c = Diner.colors
    val t = Diner.type
    val unit = units.energy
    DetailPage(summary, "Today's food", onBack) {
        EnergyCard(summary, units)
        DinerButton("Log food", onClick = onLog, container = c.ketchupStrong, contentColor = c.onKetchup, modifier = Modifier.fillMaxWidth())

        if (entries.isEmpty()) {
            DashedHintCard("Nothing eaten yet. Or nothing logged, anyway. A rough guess counts.", Modifier.fillMaxWidth())
        }
        MealSlot.entries.forEach { slot ->
            val inMeal = entries.filter { it.entry.meal == slot }.sortedBy { it.entry.loggedAt }
            if (inMeal.isEmpty()) return@forEach
            val total = inMeal.sumOf { it.entry.energyKj ?: 0.0 }
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                DinerLabel(slot.label)
                DinerLabel("${formatEnergy(total, unit)} ${unit.symbol}")
            }
            EntryList {
                inMeal.forEachIndexed { i, food ->
                    val e = food.entry
                    val kj = e.energyKj
                    EntryRow(
                        first = i == 0,
                        title = e.note ?: e.roughSize?.let { "${it.label} (a guess)" } ?: "Food",
                        detail = when {
                            kj == null -> "No number. Still counts."
                            e.isEstimate -> "~${formatRoughEnergy(kj, unit)} ${unit.symbol}"
                            else -> "${formatEnergy(kj, unit)} ${unit.symbol}"
                        },
                        time = formatTime(e.loggedAt),
                        onClick = { onEdit(food) },
                    )
                }
            }
        }
    }
}

/** "Today's workouts": totals and how they move today's target, a Log workout button, then the list. */
@Composable
fun TodayWorkoutsScreen(
    summary: TodaySummary,
    entries: List<LogEntry.Workout>,
    units: UnitPreferences,
    onBack: () -> Unit,
    onLog: () -> Unit,
    onEdit: (LogEntry) -> Unit,
) {
    val c = Diner.colors
    val t = Diner.type
    val unit = units.energy
    val weightKg = summary.weightKg
    DetailPage(summary, "Today's workouts", onBack) {
        DinerCard(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val workout = summary.workout
            if (workout == null) {
                Text("Rest day?", style = t.number, color = c.ink)
                Text("Counts if you say so.", style = t.bodySmall, color = c.textBodyMuted)
            } else {
                Text(if (workout.count == 1) "1 workout" else "${workout.count} workouts", style = t.number, color = c.ink)
                val parts = listOfNotNull(
                    workout.totalMinutes?.let { "$it min" },
                    workout.burnedKj?.let { "~${formatApproxEnergy(it, unit)} ${unit.symbol} burned" },
                )
                if (parts.isNotEmpty()) Text(parts.joinToString(" · "), style = t.bodyStrong, color = c.textBodyMuted)
                when {
                    summary.workoutBonusKj > 0 -> Text(
                        "+${formatApproxEnergy(summary.workoutBonusKj, unit)} ${unit.symbol} added to today's target.",
                        style = t.bodySmall,
                        color = c.mintStrong,
                    )
                    workout.burnedKj != null -> Text(
                        "Covered by your usual activity level, so today's target stays put.",
                        style = t.bodySmall,
                        color = c.textBodyMuted,
                    )
                }
            }
        }
        DinerButton("Log workout", onClick = onLog, container = c.mint, contentColor = c.onAccent, modifier = Modifier.fillMaxWidth())

        if (entries.isNotEmpty()) {
            EntryList {
                entries.sortedBy { it.entry.loggedAt }.forEachIndexed { i, workout ->
                    val w = workout.entry
                    val parts = listOfNotNull(
                        workoutDetail(WorkoutCatalog.byId(w.exerciseId), w.sets, w.reps, w.loadKg, w.durationMinutes, units.weight),
                        weightKg?.let { "~${formatApproxEnergy(w.burnKj(it), unit)} ${unit.symbol}" },
                    )
                    EntryRow(
                        first = i == 0,
                        title = w.name,
                        detail = parts.joinToString(" · ").ifEmpty { "Done. Nice." },
                        time = formatTime(w.loggedAt),
                        onClick = { onEdit(workout) },
                    )
                }
            }
        }
    }
}

/** A Settings-style page: back arrow, date label and title, then the content. */
@Composable
private fun DetailPage(summary: TodaySummary, title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val c = Diner.colors
    val t = Diner.type
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = DinerDimens.screenPadding)
            .padding(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(DinerDimens.sectionGap),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(painterResource(R.drawable.ic_back), contentDescription = "Back", tint = c.ink)
            }
            Column {
                DinerLabel(formatDayHeader(summary.date))
                Text(title, style = t.screenTitle, color = c.ink)
            }
        }
        content()
    }
}

@Composable
private fun EntryList(content: @Composable ColumnScope.() -> Unit) {
    val c = Diner.colors
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(DinerDimens.smallCardRadius))
            .background(c.surface)
            .border(DinerDimens.outline, c.ink, RoundedCornerShape(DinerDimens.smallCardRadius)),
        content = content,
    )
}

@Composable
private fun EntryRow(first: Boolean, title: String, detail: String, time: String, onClick: () -> Unit) {
    val c = Diner.colors
    val t = Diner.type
    if (!first) Box(Modifier.fillMaxWidth().height(1.dp).background(c.track))
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clickable(onClickLabel = "Edit", onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = t.bodyStrong, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(detail, style = t.bodySmall, color = c.textBodyMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(time, style = t.caption, color = c.textMuted, modifier = Modifier.padding(start = 8.dp))
    }
}
