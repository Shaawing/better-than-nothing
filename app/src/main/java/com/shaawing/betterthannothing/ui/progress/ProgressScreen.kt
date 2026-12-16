package com.shaawing.betterthannothing.ui.progress

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import com.shaawing.betterthannothing.data.LogKind
import com.shaawing.betterthannothing.data.TrophyMetal
import com.shaawing.betterthannothing.ui.components.KindSticker
import com.shaawing.betterthannothing.ui.components.LoggedTrophy
import com.shaawing.betterthannothing.ui.components.TrophyStyle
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import com.shaawing.betterthannothing.ui.components.DinerButton
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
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
import com.shaawing.betterthannothing.ui.components.StreakBadge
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

/** Where Progress should scroll to when opened from Today. */
enum class ProgressFocus { Weight, Trophies }

@Composable
fun ProgressScreen(
    summary: ProgressSummary,
    units: UnitPreferences,
    modifier: Modifier = Modifier,
    /** Arrived from Today: scroll to the weight chart or the trophy shelf, then [onFocusHandled]. */
    focus: ProgressFocus? = null,
    onFocusHandled: () -> Unit = {},
    onLogWeight: () -> Unit = {},
    onOpenWeightHistory: () -> Unit = {},
) {
    val c = Diner.colors
    val t = Diner.type
    val weightUnit = units.weight
    val chartValues = remember(summary.weights, weightUnit) { summary.weights.map { weightUnit.fromKg(it.weightKg) } }
    val scroll = rememberScrollState()
    var shelfY by remember { mutableIntStateOf(-1) }
    LaunchedEffect(focus) {
        when (focus) {
            ProgressFocus.Weight -> scroll.animateScrollTo(0)
            // Wait for the shelf to be laid out (first visit), then bring it to the top.
            ProgressFocus.Trophies -> withTimeoutOrNull(1_000) { snapshotFlow { shelfY }.first { it >= 0 } }?.let { scroll.animateScrollTo(it) }
            null -> return@LaunchedEffect
        }
        onFocusHandled()
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = DinerDimens.screenPadding)
            .padding(top = 24.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(DinerDimens.sectionGap),
    ) {
        Column {
            DinerLabel("Last ${summary.days.size} days")
            Text("Progress", style = t.screenTitle, color = c.ink)
        }

        DinerCard(
            Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
            onClick = onOpenWeightHistory,
            onClickLabel = "See all weigh-ins",
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Weigh Better Than Nothing", style = t.cardTitle, color = c.ink, modifier = Modifier.weight(1f))
                Text("All time ›", style = t.captionStrong, color = c.ketchupStrong)
            }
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
            Spacer(Modifier.height(14.dp))
            DinerButton("Log weight", onClick = onLogWeight, container = c.mustard, contentColor = c.onAccent, modifier = Modifier.fillMaxWidth())
        }

        DinerCard(
            Modifier
                .fillMaxWidth()
                .onGloballyPositioned { shelfY = it.positionInParent().y.toInt() },
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Trophy shelf", style = t.cardTitle, color = c.ink)
                if (summary.streak > 0) StreakBadge(summary.streak) else Text("No streak yet", style = t.captionStrong, color = c.textMuted)
            }
            TrophyShelf(summary.days)
            Text(
                "${summary.loggedCount} of ${summary.days.size} days logged. Participation: excellent.",
                style = t.bodySmall,
                color = c.textBodyMuted,
            )
            TrophyKey()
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

/** Explains the trophies: what each attachment means and bronze/silver/gold. */
@Composable
private fun TrophyKey() {
    val c = Diner.colors
    val t = Diner.type
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(c.surfaceAlt)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DinerLabel("Trophy key")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf(
                setOf(LogKind.Food) to "1 thing",
                setOf(LogKind.Food, LogKind.Workout) to "2 things",
                LogKind.entries.toSet() to "All 3",
            ).forEach { (kinds, label) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    LoggedTrophy(TrophyStyle.Earned, kinds, trophySize = 44.dp, stickerSize = 18.dp)
                    Text("${TrophyMetal.of(kinds)?.label}", style = t.captionStrong, color = c.ink)
                    Text(label, style = t.caption, color = c.textMuted, textAlign = TextAlign.Center)
                }
            }
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LogKind.entries.forEach { kind ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    KindSticker(kind, 22.dp)
                    Text(kind.label, style = t.captionStrong, color = c.ink)
                }
            }
        }
    }
}
