package com.shaawing.betterthannothing.ui.progress

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.shaawing.betterthannothing.data.ProgressSummary
import com.shaawing.betterthannothing.data.SampleData
import com.shaawing.betterthannothing.ui.components.DinerCard
import com.shaawing.betterthannothing.ui.components.DinerLabel
import com.shaawing.betterthannothing.ui.components.DinerPill
import com.shaawing.betterthannothing.ui.components.StatTile
import com.shaawing.betterthannothing.ui.components.TrophyShelf
import com.shaawing.betterthannothing.ui.components.WeightChart
import com.shaawing.betterthannothing.ui.theme.BetterThanNothingTheme
import com.shaawing.betterthannothing.ui.theme.Diner
import com.shaawing.betterthannothing.ui.theme.DinerDimens
import com.shaawing.betterthannothing.units.UnitPreferences
import com.shaawing.betterthannothing.units.formatEnergy
import com.shaawing.betterthannothing.units.formatShortDate
import com.shaawing.betterthannothing.units.formatWeight
import com.shaawing.betterthannothing.units.formatWeightDelta

@Composable
fun ProgressScreen(summary: ProgressSummary, units: UnitPreferences, modifier: Modifier = Modifier) {
    val c = Diner.colors
    val t = Diner.type
    val weightUnit = units.weight
    val chartValues = remember(summary.weights, weightUnit) { summary.weights.map { weightUnit.fromKg(it.weightKg) } }
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = DinerDimens.screenPadding)
            .padding(top = 24.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(DinerDimens.sectionGap),
    ) {
        Column {
            DinerLabel("Last ${summary.days.size} days")
            Text("Progress", style = t.screenTitle, color = c.ink)
        }

        DinerCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp)) {
            Text("Weigh Better Than Nothing", style = t.cardTitle, color = c.ink)
            Spacer(Modifier.height(8.dp))
            if (summary.weights.isNotEmpty()) {
                val first = summary.weights.first()
                val last = summary.weights.last()
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "${formatWeight(last.weightKg, weightUnit)} ${weightUnit.symbol}",
                        style = t.heroLarge,
                        color = c.ink,
                        modifier = Modifier.alignByBaseline(),
                    )
                    if (summary.weights.size > 1) {
                        Text(
                            "${formatWeightDelta(last.weightKg - first.weightKg, weightUnit)} ${weightUnit.symbol} since ${formatShortDate(first.date)}",
                            style = t.bodySmall.copy(fontWeight = t.bodyStrong.fontWeight),
                            color = c.mintStrong,
                            modifier = Modifier.alignByBaseline(),
                        )
                    }
                }
                if (summary.weights.size > 1) {
                    Spacer(Modifier.height(8.dp))
                    WeightChart(chartValues)
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(formatShortDate(first.date), style = t.caption, color = c.textMuted)
                        Text(formatShortDate(last.date), style = t.caption, color = c.textMuted)
                    }
                } else {
                    Text("One weigh-in so far. The chart shows up after two.", style = t.bodySmall, color = c.textBodyMuted)
                }
            } else {
                Text("No weigh-ins yet. One is better than nothing.", style = t.bodySmall, color = c.textBodyMuted)
            }
        }

        DinerCard(
            Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Trophy shelf", style = t.cardTitle, color = c.ink)
                DinerPill(if (summary.streak > 0) "${summary.streak}-day streak" else "No streak yet")
            }
            TrophyShelf(summary.days)
            Text(
                "${summary.loggedCount} of ${summary.days.size} days logged. Participation: excellent.",
                style = t.bodySmall,
                color = c.textBodyMuted,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val avg = summary.averageEnergyKj
            StatTile(
                "Avg energy",
                if (avg != null) "${formatEnergy(avg, units.energy)} ${units.energy.symbol}" else "—",
                Modifier.weight(1f),
            )
            StatTile("Workouts", summary.workoutCount.toString(), Modifier.weight(1f))
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFBF3E4, widthDp = 390, heightDp = 844)
@Composable
private fun ProgressPreview() {
    BetterThanNothingTheme {
        ProgressScreen(SampleData.progressSummary(), UnitPreferences())
    }
}
