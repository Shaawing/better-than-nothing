package com.shaawing.betterthannothing.ui.progress

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.shaawing.betterthannothing.R
import com.shaawing.betterthannothing.data.WeightRange
import com.shaawing.betterthannothing.data.db.WeightEntry
import com.shaawing.betterthannothing.data.weightRangeView
import com.shaawing.betterthannothing.ui.WeightHistoryUiState
import com.shaawing.betterthannothing.ui.components.DinerButton
import com.shaawing.betterthannothing.ui.components.DinerCard
import com.shaawing.betterthannothing.ui.components.DinerLabel
import com.shaawing.betterthannothing.ui.components.DinerSegmented
import com.shaawing.betterthannothing.ui.components.StatTile
import com.shaawing.betterthannothing.ui.components.WeightHistoryChart
import com.shaawing.betterthannothing.ui.theme.Diner
import com.shaawing.betterthannothing.ui.theme.DinerDimens
import com.shaawing.betterthannothing.units.formatDateMaybeYear
import com.shaawing.betterthannothing.units.formatShortDate
import com.shaawing.betterthannothing.units.formatTime
import com.shaawing.betterthannothing.units.formatWeight
import com.shaawing.betterthannothing.units.formatWeightDelta
import kotlin.math.ceil
import kotlin.math.floor

/**
 * Every weigh-in ever: a time-scaled chart (1M / 3M / 6M / 1Y / All; tap or drag to read a point),
 * the range's change, lowest and highest, a Log weight button, then the full list (tap to edit).
 */
@Composable
fun WeightHistoryScreen(
    state: WeightHistoryUiState,
    onBack: () -> Unit,
    onLogWeight: () -> Unit,
    onEdit: (WeightEntry) -> Unit,
) {
    val c = Diner.colors
    val t = Diner.type
    val unit = state.units.weight
    var range by rememberSaveable { mutableStateOf(WeightRange.ALL) }
    var selected by remember(range, state.points) { mutableStateOf<Int?>(null) }
    val view = remember(state.points, range, state.today) { weightRangeView(state.points, range, state.today) }
    val values = remember(view, unit) { view.points.map { unit.fromKg(it.weightKg) } }
    // Round the y-axis out to whole units so its labels are tidy.
    val yRange = remember(values) {
        if (values.isEmpty()) 0.0 to 1.0 else {
            val pad = ((values.max() - values.min()) * 0.15).coerceAtLeast(0.5)
            floor(values.min() - pad) to ceil(values.max() + pad)
        }
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = DinerDimens.screenPadding, end = DinerDimens.screenPadding, top = 12.dp, bottom = 24.dp),
    ) {
        // Sections are spaced individually so the weigh-in rows can sit flush as one list.
        val gap = Modifier.padding(bottom = DinerDimens.sectionGap)
        item(key = "header") {
            Row(gap, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(painterResource(R.drawable.ic_back), contentDescription = "Back", tint = c.ink)
                }
                Column {
                    DinerLabel(
                        state.points.firstOrNull()?.let { "Since ${formatDateMaybeYear(it.date, state.today)}" } ?: "All time",
                    )
                    Text("Weight history", style = t.screenTitle, color = c.ink)
                }
            }
        }

        item(key = "range") {
            DinerSegmented(
                options = WeightRange.entries.map { it to it.label },
                selected = range,
                onSelect = { range = it },
                segmentWidth = 62.dp,
                modifier = gap,
            )
        }

        item(key = "chart") {
            DinerCard(gap.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp)) {
                val pick = selected?.let { view.points.getOrNull(it) } ?: view.points.lastOrNull()
                if (pick == null) {
                    Text("No weigh-ins yet. One is better than nothing.", style = t.bodySmall, color = c.textBodyMuted)
                } else {
                    // The readout follows your finger; otherwise it's the latest and the range's change.
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("${formatWeight(pick.weightKg, unit)} ${unit.symbol}", style = t.heroLarge, color = c.ink, modifier = Modifier.alignByBaseline())
                        val sub = if (selected != null) {
                            formatDateMaybeYear(pick.date, state.today)
                        } else {
                            view.changeKg?.let { "${formatWeightDelta(it, unit)} ${unit.symbol} since ${formatShortDate(view.from)}" } ?: "Latest"
                        }
                        Text(sub, style = t.bodySmall.copy(fontWeight = t.bodyStrong.fontWeight), color = c.mintStrong, modifier = Modifier.alignByBaseline())
                    }
                    Spacer(Modifier.height(12.dp))
                    Row {
                        Column(Modifier.height(180.dp).padding(end = 8.dp), verticalArrangement = Arrangement.SpaceBetween) {
                            listOf(yRange.second, (yRange.first + yRange.second) / 2, yRange.first).forEach {
                                Text(String.format(java.util.Locale.ROOT, if (it % 1.0 == 0.0) "%.0f" else "%.1f", it), style = t.caption, color = c.textMuted)
                            }
                        }
                        WeightHistoryChart(
                            points = view.points,
                            from = view.from,
                            to = view.to,
                            values = values,
                            selected = selected,
                            onSelect = { selected = it },
                            yRange = yRange,
                            modifier = Modifier.weight(1f).height(180.dp),
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth().padding(start = 28.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        val mid = view.from.plusDays((view.to.toEpochDay() - view.from.toEpochDay()) / 2)
                        listOf(view.from, mid, view.to).forEach { Text(formatShortDate(it), style = t.caption, color = c.textMuted) }
                    }
                    if (view.points.size > 1) {
                        Spacer(Modifier.height(4.dp))
                        Text("Tap or drag the chart to read a day.", style = t.caption, color = c.textMuted)
                    }
                }
            }
        }

        if (view.points.isNotEmpty()) {
            item(key = "stats") {
                Row(gap, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile("Lowest", view.lowest?.let { "${formatWeight(it.weightKg, unit)}" } ?: "—", Modifier.weight(1f))
                    StatTile("Highest", view.highest?.let { "${formatWeight(it.weightKg, unit)}" } ?: "—", Modifier.weight(1f))
                    StatTile("Logged", "${view.points.size}", Modifier.weight(1f))
                }
            }
        }

        item(key = "log") {
            DinerButton("Log weight", onClick = onLogWeight, container = c.mustard, contentColor = c.onAccent, modifier = gap.fillMaxWidth())
        }

        if (state.entriesNewestFirst.isNotEmpty()) {
            item(key = "listLabel") { DinerLabel("Every weigh-in · tap to edit", modifier = Modifier.padding(bottom = 8.dp)) }
            val entries = state.entriesNewestFirst
            itemsIndexed(entries, key = { _, e -> e.id }) { i, e ->
                val first = i == 0
                val last = i == entries.lastIndex
                val shape = RoundedCornerShape(
                    topStart = if (first) 20.dp else 0.dp, topEnd = if (first) 20.dp else 0.dp,
                    bottomStart = if (last) 20.dp else 0.dp, bottomEnd = if (last) 20.dp else 0.dp,
                )
                // The weigh-in before this one (the list is newest first), for the change.
                val previous = entries.getOrNull(i + 1)
                Column(Modifier.clip(shape).background(c.surface)) {
                    if (!first) Box(Modifier.fillMaxWidth().height(1.dp).background(c.track))
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable(onClickLabel = "Edit") { onEdit(e) }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(formatDateMaybeYear(e.day, state.today), style = t.bodyStrong, color = c.ink)
                            Text(formatTime(e.loggedAt), style = t.caption, color = c.textMuted)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("${formatWeight(e.weightKg, unit)} ${unit.symbol}", style = t.bodyStrong, color = c.ink)
                            previous?.let {
                                // Neutral either way: no green for down, no red for up.
                                Text(formatWeightDelta(e.weightKg - it.weightKg, unit), style = t.caption, color = c.textMuted)
                            }
                        }
                    }
                }
            }
        }
    }
}
