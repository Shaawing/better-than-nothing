package com.shaawing.betterthannothing.ui.log

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shaawing.betterthannothing.R
import com.shaawing.betterthannothing.data.LogEntry
import com.shaawing.betterthannothing.data.LogKind
import com.shaawing.betterthannothing.data.db.FoodEntry
import com.shaawing.betterthannothing.data.db.WorkoutEntry
import com.shaawing.betterthannothing.data.db.MealSlot
import com.shaawing.betterthannothing.data.db.RoughSize
import com.shaawing.betterthannothing.ui.components.DinerButton
import com.shaawing.betterthannothing.ui.components.DinerChip
import com.shaawing.betterthannothing.ui.components.DinerLabel
import com.shaawing.betterthannothing.ui.components.DinerTextField
import com.shaawing.betterthannothing.ui.components.ShadowButton
import com.shaawing.betterthannothing.ui.theme.Diner
import com.shaawing.betterthannothing.ui.theme.DinerDimens
import com.shaawing.betterthannothing.units.ENERGY_ENTRY_RANGE_KJ
import com.shaawing.betterthannothing.units.UnitPreferences
import com.shaawing.betterthannothing.units.WEIGHT_ENTRY_RANGE_KG
import com.shaawing.betterthannothing.units.editableNumber
import com.shaawing.betterthannothing.units.formatEnergy
import com.shaawing.betterthannothing.units.parsePositiveNumber
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import com.shaawing.betterthannothing.data.RecentMeal
import com.shaawing.betterthannothing.data.stepTime
import com.shaawing.betterthannothing.units.formatHistoryDay
import com.shaawing.betterthannothing.units.formatTime
import java.time.ZoneId

/** Callbacks for saving. All values are canonical (kJ, kg). */
class QuickLogActions(
    val logFood: (energyKj: Double?, rough: RoughSize?, meal: MealSlot, note: String?) -> Unit,
    val logWeight: (kg: Double) -> Unit,
    val logWorkout: (name: String, minutes: Int?) -> Unit,
)

/**
 * Edit-mode saves: the same values as [QuickLogActions] plus the new day/time, which is null
 * when "When" wasn't changed (so the entry's exact timestamp is left alone).
 */
class EditActions(
    val saveFood: (energyKj: Double?, rough: RoughSize?, meal: MealSlot, note: String?, at: LocalDateTime?) -> Unit,
    val saveWeight: (kg: Double, at: LocalDateTime?) -> Unit,
    val saveWorkout: (name: String, minutes: Int?, at: LocalDateTime?) -> Unit,
)

private val DefaultWorkoutIdeas = listOf("Walk", "Run", "Gym", "Push day", "Pull day", "Legs")
private val DurationChoices = listOf(15, 30, 45, 60, 90)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickLogSheet(
    kind: LogKind,
    units: UnitPreferences,
    lastWeightKg: Double?,
    recentWorkoutNames: List<String>,
    recentMeals: List<RecentMeal>,
    actions: QuickLogActions,
    onDismiss: () -> Unit,
    /** Set to edit an existing entry instead of logging a new one: fields start filled in. */
    editing: LogEntry? = null,
    /** Saves for edit mode (with the "When" stepper values). Required when [editing] is set. */
    editActions: EditActions? = null,
    /** Shown as "Delete this entry" when editing. */
    onDelete: (() -> Unit)? = null,
    /** Backfilling from History: shown under the title, e.g. "For Mon 14 Dec". */
    forDateLabel: String? = null,
) {
    val c = Diner.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current

    // Edit mode: the entry's current day and time, which the "When" section can change.
    val originalAt = remember(editing) {
        editing?.let { it.loggedAt.atZone(ZoneId.systemDefault()).toLocalDateTime().withSecond(0).withNano(0) }
    }
    var whenAt by rememberSaveable(editing) { mutableStateOf(originalAt?.toString()) }
    val newAt: LocalDateTime? = whenAt?.let(LocalDateTime::parse)?.takeIf { it != originalAt }

    // Save, buzz, then slide the sheet away before removing it.
    fun done(save: () -> Unit) {
        save()
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = c.background,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 12.dp, bottom = 4.dp)
                    .size(width = 44.dp, height = 5.dp)
                    .clip(CircleShape)
                    .background(c.dashed),
            )
        },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = DinerDimens.screenPadding)
                .padding(top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (forDateLabel != null) {
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(c.mustard)
                        .border(DinerDimens.outline, c.ink, CircleShape)
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Text("For $forDateLabel", style = Diner.type.captionStrong, color = c.onAccent)
                }
            }
            // Edit mode: "When" sits right under the title, above Save.
            val header: @Composable () -> Unit = {
                whenAt?.let(LocalDateTime::parse)?.let { current -> WhenSection(current) { whenAt = it.toString() } }
            }
            when (kind) {
                LogKind.Food -> FoodContent(units, (editing as? LogEntry.Food)?.entry, recentMeals, header) { kj, rough, meal, note ->
                    done { if (editActions != null && editing != null) editActions.saveFood(kj, rough, meal, note, newAt) else actions.logFood(kj, rough, meal, note) }
                }
                LogKind.Weight -> {
                    val edited = (editing as? LogEntry.Weight)?.entry
                    WeightContent(units, edited?.weightKg ?: lastWeightKg, isEdit = edited != null, header = header) { kg ->
                        done { if (editActions != null && editing != null) editActions.saveWeight(kg, newAt) else actions.logWeight(kg) }
                    }
                }
                LogKind.Workout -> WorkoutContent(recentWorkoutNames, (editing as? LogEntry.Workout)?.entry, header) { name, minutes ->
                    done { if (editActions != null && editing != null) editActions.saveWorkout(name, minutes, newAt) else actions.logWorkout(name, minutes) }
                }
            }
            if (editing != null && onDelete != null) {
                TextButton(
                    onClick = { done(onDelete) },
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) {
                    Icon(painterResource(R.drawable.ic_delete), contentDescription = null, tint = c.ketchupStrong, modifier = Modifier.size(18.dp))
                    Text("  Delete this entry", style = Diner.type.bodyStrong, color = c.ketchupStrong)
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Food

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FoodContent(
    units: UnitPreferences,
    initial: FoodEntry?,
    recentMeals: List<RecentMeal>,
    header: @Composable () -> Unit,
    onLog: (energyKj: Double?, rough: RoughSize?, meal: MealSlot, note: String?) -> Unit,
) {
    val c = Diner.colors
    val t = Diner.type
    val energyUnit = units.energy
    val isEdit = initial != null
    // A typed number is prefilled; a rough guess shows as the placeholder (blank = keep the guess).
    val typedBefore = initial?.energyKj?.takeIf { !initial.isEstimate }
    var meal by rememberSaveable { mutableStateOf(initial?.meal ?: MealSlot.forTime(LocalTime.now())) }
    var amount by rememberSaveable { mutableStateOf(typedBefore?.let { editableNumber(energyUnit.fromKj(it), 0) } ?: "") }
    var note by rememberSaveable { mutableStateOf(initial?.note ?: "") }
    var showError by rememberSaveable { mutableStateOf(false) }

    val typedKj = parsePositiveNumber(amount)?.let(energyUnit::toKj)?.takeIf { it in ENERGY_ENTRY_RANGE_KJ }
    fun submitTyped() {
        when {
            typedKj != null -> onLog(typedKj, null, meal, note)
            isEdit && amount.isBlank() -> onLog(null, initial?.roughSize, meal, note) // keep the guess / "idk"
            else -> showError = true
        }
    }

    Text(if (isEdit) "Edit food" else "Log food", style = t.sectionTitle.copy(fontSize = 24.sp, lineHeight = 30.sp), color = c.ink)
    header()

    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        MealSlot.entries.forEach { slot ->
            DinerChip(
                slot.label,
                selected = meal == slot,
                onClick = { meal = slot },
                modifier = Modifier.weight(1f),
                horizontalPadding = 4.dp,
            )
        }
    }

    if (!isEdit && recentMeals.isNotEmpty()) {
        DinerLabel("Recent · one tap")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            recentMeals.forEach { m ->
                val name = if (m.note.length > 22) m.note.take(21).trimEnd() + "…" else m.note
                DinerChip(
                    "$name · ${formatEnergy(m.energyKj, energyUnit)} ${energyUnit.symbol}",
                    selected = false,
                    // Same energy, guess flag and size as before, on the meal chip picked above.
                    onClick = { if (m.isEstimate && m.roughSize != null) onLog(null, m.roughSize, meal, m.note) else onLog(m.energyKj, null, meal, m.note) },
                )
            }
        }
    }

    DinerLabel("Quick guess · one tap")
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        RoughSize.entries.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { size ->
                    val estimate = size.estimateKj
                    val lazyOption = size == RoughSize.UNKNOWN // highlighted: the no-effort choice
                    ShadowButton(
                        onClick = { onLog(null, size, meal, note) },
                        container = if (lazyOption) c.mustard else c.surface,
                        contentColor = if (lazyOption) c.onAccent else c.ink,
                        modifier = Modifier.weight(1f).height(100.dp + DinerDimens.buttonShadow),
                    ) {
                        Column(
                            Modifier.padding(horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            val ink = if (lazyOption) c.onAccent else c.ink
                            val muted = if (lazyOption) c.onAccent else c.textBodyMuted
                            Text(size.label, style = t.bodyStrong, color = ink)
                            Text(
                                "~${formatEnergy(estimate, energyUnit)} ${energyUnit.symbol}",
                                style = t.captionStrong,
                                color = ink,
                            )
                            Text(size.example, style = t.caption, color = muted, textAlign = TextAlign.Center, maxLines = 2)
                        }
                    }
                }
            }
        }
    }

    DinerLabel("Or type it")
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
        DinerTextField(
            value = amount,
            onValueChange = { amount = it; showError = false },
            label = "Energy in ${energyUnit.symbol}",
            placeholder = initial?.energyKj?.takeIf { initial.isEstimate }?.let { "~${formatEnergy(it, energyUnit)}" }
                ?: if (isEdit && initial?.energyKj == null) "?" else "0",
            suffix = energyUnit.symbol,
            textStyle = t.number,
            isError = showError,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submitTyped() }),
            modifier = Modifier.weight(1f),
        )
        DinerButton(if (isEdit) "Save" else "Log it", onClick = ::submitTyped, modifier = Modifier.width(110.dp))
    }
    if (showError) {
        Text("That number looks off. Try something like 2,500.", style = t.bodySmall, color = c.ketchupStrong)
    }
    DinerTextField(
        value = note,
        onValueChange = { note = it },
        label = "Note (optional)",
        placeholder = "Note (optional), e.g. pad thai",
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier = Modifier.fillMaxWidth(),
    )
}

// ---------------------------------------------------------------- When (edit mode)

/** "When" for edit mode: ‹ Mon 14 Dec › over ‹ 6:30 pm ›. The date stops at today; time clamps within the day. */
@Composable
private fun WhenSection(at: LocalDateTime, onChange: (LocalDateTime) -> Unit) {
    val c = Diner.colors
    val today = LocalDate.now()
    val date = at.toLocalDate()
    DinerLabel("When")
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        WhenStepper(
            text = formatHistoryDay(date, today),
            decreaseLabel = "Earlier day",
            increaseLabel = "Later day",
            canIncrease = date < today,
            onStep = { dir -> onChange(at.withDate(date.plusDays(dir.toLong()).coerceAtMost(today))) },
            modifier = Modifier.fillMaxWidth(),
        )
        WhenStepper(
            text = formatTime(at.toLocalTime()),
            decreaseLabel = "Earlier time",
            increaseLabel = "Later time",
            canIncrease = true,
            onStep = { dir -> onChange(at.withTime(stepTime(at.toLocalTime(), dir))) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private fun LocalDateTime.withDate(date: LocalDate): LocalDateTime = LocalDateTime.of(date, toLocalTime())
private fun LocalDateTime.withTime(time: LocalTime): LocalDateTime = LocalDateTime.of(toLocalDate(), time)

@Composable
private fun WhenStepper(
    text: String,
    decreaseLabel: String,
    increaseLabel: String,
    canIncrease: Boolean,
    onStep: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Diner.colors
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        WhenArrow("‹", decreaseLabel, true) { onStep(-1) }
        Text(text, style = Diner.type.bodyStrong, color = c.ink, maxLines = 1, textAlign = TextAlign.Center)
        WhenArrow("›", increaseLabel, canIncrease) { onStep(+1) }
    }
}

@Composable
private fun WhenArrow(symbol: String, description: String, enabled: Boolean, onClick: () -> Unit) {
    val c = Diner.colors
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(c.surface)
            .border(DinerDimens.outline, if (enabled) c.ink else c.dashed, CircleShape)
            .semantics { contentDescription = description },
    ) {
        Text(symbol, style = Diner.type.sectionTitle.copy(fontSize = 24.sp), color = if (enabled) c.ink else c.dashed)
    }
}

// ---------------------------------------------------------------- Weight

@Composable
private fun WeightContent(units: UnitPreferences, lastWeightKg: Double?, isEdit: Boolean, header: @Composable () -> Unit, onLog: (kg: Double) -> Unit) {
    val c = Diner.colors
    val t = Diner.type
    val unit = units.weight
    var text by rememberSaveable {
        mutableStateOf(lastWeightKg?.let { editableNumber(unit.fromKg(it), 1) } ?: "")
    }
    var showError by rememberSaveable { mutableStateOf(false) }

    val kg = parsePositiveNumber(text)?.let(unit::toKg)?.takeIf { it in WEIGHT_ENTRY_RANGE_KG }
    fun nudge(delta: Double) {
        val current = parsePositiveNumber(text) ?: return
        text = editableNumber((current + delta).coerceAtLeast(0.1), 1)
        showError = false
    }
    fun submit() {
        if (kg != null) onLog(kg) else showError = true
    }

    Text(if (isEdit) "Edit weight" else "Log weight", style = t.sectionTitle.copy(fontSize = 24.sp, lineHeight = 30.sp), color = c.ink)
    header()
    Text(
        when {
            isEdit -> "Fix the number and save."
            lastWeightKg != null -> "Starts at your last weigh-in. Nudge it and go."
            else -> "Just the number. No judgement."
        },
        style = t.bodySmall,
        color = c.textBodyMuted,
    )

    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RoundStepButton("−", "Decrease by 0.1") { nudge(-0.1) }
        DinerTextField(
            value = text,
            onValueChange = { text = it; showError = false },
            label = "Weight in ${unit.symbol}",
            placeholder = "0.0",
            suffix = unit.symbol,
            textStyle = t.heroLarge.copy(textAlign = TextAlign.Center),
            isError = showError,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submit() }),
            modifier = Modifier.weight(1f),
        )
        RoundStepButton("+", "Increase by 0.1") { nudge(+0.1) }
    }
    if (showError) {
        Text("That doesn't look like a weight. Check the number?", style = t.bodySmall, color = c.ketchupStrong)
    }
    DinerButton(if (isEdit) "Save" else "Log it", onClick = ::submit, container = c.mustard, contentColor = c.onAccent, modifier = Modifier.fillMaxWidth())
}

@Composable
private fun RoundStepButton(symbol: String, description: String, onClick: () -> Unit) {
    val c = Diner.colors
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(52.dp)
            .clip(CircleShape)
            .background(c.surface)
            .border(DinerDimens.outline, c.ink, CircleShape)
            .semantics { contentDescription = description },
    ) {
        Text(symbol, style = Diner.type.sectionTitle.copy(fontSize = 26.sp), color = c.ink)
    }
}

// ---------------------------------------------------------------- Workout

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorkoutContent(recentNames: List<String>, initial: WorkoutEntry?, header: @Composable () -> Unit, onLog: (name: String, minutes: Int?) -> Unit) {
    val c = Diner.colors
    val t = Diner.type
    val isEdit = initial != null
    var name by rememberSaveable { mutableStateOf(initial?.name ?: "") }
    var minutes by rememberSaveable { mutableStateOf(initial?.durationMinutes) }
    // Keep an odd duration (e.g. 40) choosable when editing.
    val durations = remember { (DurationChoices + listOfNotNull(initial?.durationMinutes)).distinct().sorted() }
    val ideas = remember(recentNames) {
        (recentNames + DefaultWorkoutIdeas).distinctBy { it.lowercase() }.take(8)
    }

    Text(if (isEdit) "Edit workout" else "Log workout", style = t.sectionTitle.copy(fontSize = 24.sp, lineHeight = 30.sp), color = c.ink)
    header()

    DinerTextField(
        value = name,
        onValueChange = { name = it },
        label = "Workout name",
        placeholder = "What did you do?",
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
        modifier = Modifier.fillMaxWidth(),
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ideas.forEach { idea ->
            DinerChip(idea, selected = name.equals(idea, ignoreCase = true), onClick = { name = idea })
        }
    }

    DinerLabel("How long? · optional")
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        durations.forEach { m ->
            DinerChip(
                "$m",
                selected = minutes == m,
                onClick = { minutes = if (minutes == m) null else m },
                modifier = Modifier.weight(1f),
            )
        }
    }
    Text("minutes", style = t.caption, color = c.textMuted, modifier = Modifier.padding(start = 4.dp))

    DinerButton(
        if (isEdit) "Save" else "Log it",
        onClick = { onLog(name.trim().ifEmpty { "Workout" }, minutes) },
        container = c.mint,
        contentColor = c.onAccent,
        modifier = Modifier.fillMaxWidth(),
    )
}
