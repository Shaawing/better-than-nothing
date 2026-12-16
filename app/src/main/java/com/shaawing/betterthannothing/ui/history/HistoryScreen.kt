package com.shaawing.betterthannothing.ui.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.IconButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import com.shaawing.betterthannothing.data.LogKind
import java.time.LocalDate
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shaawing.betterthannothing.R
import com.shaawing.betterthannothing.data.HistoryDay
import com.shaawing.betterthannothing.data.LogEntry
import com.shaawing.betterthannothing.data.TrophyMetal
import com.shaawing.betterthannothing.ui.HistoryUiState
import com.shaawing.betterthannothing.ui.components.DinerCard
import com.shaawing.betterthannothing.ui.components.DinerLabel
import com.shaawing.betterthannothing.ui.components.KindSticker
import com.shaawing.betterthannothing.ui.components.LoggedTrophy
import com.shaawing.betterthannothing.ui.components.TrophyStyle
import com.shaawing.betterthannothing.ui.theme.Diner
import com.shaawing.betterthannothing.ui.theme.DinerDimens
import com.shaawing.betterthannothing.units.UnitPreferences
import com.shaawing.betterthannothing.data.WorkoutCatalog
import com.shaawing.betterthannothing.data.burnKj
import com.shaawing.betterthannothing.ui.log.workoutDetail
import com.shaawing.betterthannothing.units.formatEnergy
import com.shaawing.betterthannothing.units.formatRoughEnergy
import com.shaawing.betterthannothing.units.formatApproxEnergy
import com.shaawing.betterthannothing.units.formatHistoryDay
import com.shaawing.betterthannothing.units.formatTime
import com.shaawing.betterthannothing.units.formatWeight

/** Every entry, newest first, grouped by day. Tap to edit; swipe left to delete (with Undo). */
@Composable
fun HistoryScreen(
    state: HistoryUiState,
    onEdit: (LogEntry) -> Unit,
    onDelete: (LogEntry) -> Unit,
    /** Log something against a date (backfill), from the day's + button. */
    onAdd: (LocalDate, LogKind) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Diner.colors
    val t = Diner.type
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = DinerDimens.screenPadding, end = DinerDimens.screenPadding, top = 24.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                DinerLabel("Last ${com.shaawing.betterthannothing.ui.HistoryViewModel.DAYS} days")
                Text("History", style = t.screenTitle, color = c.ink)
                Text(
                    "Misclick? Tap an entry to fix it, or swipe it left to delete. Forgot something? Tap + on any day.",
                    style = t.bodySmall,
                    color = c.textBodyMuted,
                )
            }
        }
        items(state.days, key = { it.date.toEpochDay() }) { day ->
            DaySection(day, state, onEdit, onDelete, onAdd)
        }
    }
}

@Composable
private fun DaySection(
    day: HistoryDay,
    state: HistoryUiState,
    onEdit: (LogEntry) -> Unit,
    onDelete: (LogEntry) -> Unit,
    onAdd: (LocalDate, LogKind) -> Unit,
) {
    val c = Diner.colors
    val t = Diner.type
    val isToday = day.date == state.today
    val dayName = formatHistoryDay(day.date, state.today)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val empty = day.entries.isEmpty()
            LoggedTrophy(
                style = when {
                    !empty -> TrophyStyle.Earned
                    isToday -> TrophyStyle.Pending
                    else -> TrophyStyle.Missed
                },
                kinds = day.kinds,
                trophySize = 28.dp,
                stickerSize = 12.dp,
            )
            Column(Modifier.weight(1f)) {
                Text(dayName, style = t.cardTitle, color = c.ink)
                Text(
                    when {
                        !empty -> "${day.entries.size} ${if (day.entries.size == 1) "log" else "logs"} · ${TrophyMetal.of(day.kinds)?.label} trophy"
                        isToday -> "Nothing yet · trophy up for grabs"
                        else -> "Nothing logged · missed trophy"
                    },
                    style = t.caption,
                    color = c.textMuted,
                )
            }
            day.energyKj?.let {
                Text("${formatEnergy(it, state.units.energy)} ${state.units.energy.symbol}", style = t.bodyStrong, color = c.ink)
            }
            AddToDayButton(dayName) { kind -> onAdd(day.date, kind) }
        }
        if (day.entries.isEmpty()) return@Column
        DinerCard(
            Modifier.fillMaxWidth(),
            radius = DinerDimens.smallCardRadius,
            contentPadding = PaddingValues(0.dp),
        ) {
            day.entries.forEachIndexed { i, entry ->
                key(entry.key) {
                    SwipeToDeleteRow(entry, state.units, state.todaySummary.weightKg, onEdit, onDelete)
                }
                if (i < day.entries.lastIndex) {
                    Box(Modifier.fillMaxWidth().height(1.dp).background(c.track))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeToDeleteRow(
    entry: LogEntry,
    units: UnitPreferences,
    /** Latest weigh-in, for workouts' rough burn. */
    weightKg: Double?,
    onEdit: (LogEntry) -> Unit,
    onDelete: (LogEntry) -> Unit,
) {
    val c = Diner.colors
    val dismiss = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onDelete(entry)
                true
            } else {
                false
            }
        },
        positionalThreshold = { width -> width * 0.4f },
    )
    SwipeToDismissBox(
        state = dismiss,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            Row(
                Modifier
                    .fillMaxSize()
                    .background(c.ketchupStrong)
                    .padding(end = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(painterResource(R.drawable.ic_delete), contentDescription = null, tint = c.onKetchup, modifier = Modifier.size(20.dp))
                Text("Delete", style = Diner.type.bodyStrong, color = c.onKetchup)
            }
        },
    ) {
        EntryRow(entry, units, weightKg, onClick = { onEdit(entry) }, onDelete = { onDelete(entry) })
    }
}

@Composable
private fun EntryRow(entry: LogEntry, units: UnitPreferences, weightKg: Double?, onClick: () -> Unit, onDelete: () -> Unit) {
    val c = Diner.colors
    val t = Diner.type
    val (title, detail) = describe(entry, units, weightKg)
    Row(
        Modifier
            .fillMaxWidth()
            .background(c.surface) // opaque, so the red delete strip only shows while swiping
            .clickable(onClickLabel = "Edit", onClick = onClick)
            .heightIn(min = 60.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .semantics {
                // Swipe isn't available to everyone: offer delete as an accessibility action too.
                customActions = listOf(CustomAccessibilityAction("Delete") { onDelete(); true })
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        KindSticker(entry.kind, 32.dp)
        Column(Modifier.weight(1f)) {
            Text(title, style = t.bodyStrong, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(detail, style = t.bodySmall, color = c.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(formatTime(entry.loggedAt), style = t.caption, color = c.textMuted)
    }
}

/** "+" on a day header: pick what to log against that date. */
@Composable
private fun AddToDayButton(dayName: String, onPick: (LogKind) -> Unit) {
    val c = Diner.colors
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(
            onClick = { open = true },
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(c.surface)
                .border(DinerDimens.outline, c.ink, CircleShape)
                .semantics { contentDescription = "Log something for $dayName" },
        ) {
            Text("+", style = Diner.type.sectionTitle, color = c.ink)
        }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            containerColor = c.surface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(DinerDimens.outline, c.ink),
        ) {
            Text(
                "LOG FOR ${dayName.uppercase()}",
                style = Diner.type.label,
                color = c.textMuted,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            )
            LogKind.entries.forEach { kind ->
                DropdownMenuItem(
                    text = { Text(kind.label, style = Diner.type.bodyStrong, color = c.ink) },
                    leadingIcon = { KindSticker(kind, 28.dp) },
                    onClick = {
                        open = false
                        onPick(kind)
                    },
                )
            }
        }
    }
}

/** Title and one-line detail for an entry, in the user's units. */
private fun describe(entry: LogEntry, units: UnitPreferences, weightKg: Double?): Pair<String, String> = when (entry) {
    is LogEntry.Food -> {
        val e = entry.entry
        val title = e.meal.label + (e.note?.let { " · $it" } ?: "")
        val energy = e.energyKj?.let { "${formatEnergy(it, units.energy)} ${units.energy.symbol}" }
        val detail = when {
            energy == null -> "No number. Still counts."
            e.isEstimate -> "~${formatRoughEnergy(e.energyKj!!, units.energy)} ${units.energy.symbol} · ${e.roughSize?.label ?: "guess"}"
            else -> energy
        }
        title to detail
    }
    is LogEntry.Weight -> "Weigh-in" to "${formatWeight(entry.entry.weightKg, units.weight)} ${units.weight.symbol}"
    is LogEntry.Workout -> {
        val w = entry.entry
        val ex = WorkoutCatalog.byId(w.exerciseId)
        val parts = listOfNotNull(
            workoutDetail(ex, w.sets, w.reps, w.loadKg, w.durationMinutes, units.weight) ?: "No time logged",
            weightKg?.let { "~${formatApproxEnergy(w.burnKj(it), units.energy)} ${units.energy.symbol}" },
        )
        w.name to parts.joinToString(" · ")
    }
}
